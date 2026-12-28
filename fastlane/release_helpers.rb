# リリース自動化の lane（fastlane/Fastfile）から使う関数。
# App Store Connect・Play・ビルドには触れず、Fastfile の DSL（platform / lane）も含まないため、
# 受け入れテストなどで `bundle exec ruby` から直接読み込んで呼べる。
# 設計と手順は docs/release-automation.md を参照
require "fastlane_core"

# Play のリリースノートの文字数上限（言語ごと）
PLAY_RELEASE_NOTES_LIMIT = 500
# TestFlight の「テスト内容」の上限（UTF-8 のバイト数）。
# fastlane（pilot）はこれを超えると黙って切り詰めるため、lane でバイト数を数えて止める（日本語は1文字が約3バイト）
TESTFLIGHT_CHANGELOG_LIMIT_BYTES = 4000
RELEASE_NOTES_SECTION = "## App Store / Google Play 掲載文"
REPO_ROOT = File.expand_path("..", __dir__)
IOS_PROJECT = File.join(REPO_ROOT, "iosApp/iosApp.xcodeproj")
IOS_PBXPROJ = File.join(IOS_PROJECT, "project.pbxproj")

# metadata/release-notes/<versionName>.md から「App Store / Google Play 掲載文」節の本文を取り出す。
# Android と iOS の lane で共通に使う
def store_release_notes(version_name)
  path = File.join(REPO_ROOT, "metadata/release-notes/#{version_name}.md")
  FastlaneCore::UI.user_error!("リリースノートがありません: #{path}（versionName #{version_name} のノートを追加してください）") unless File.exist?(path)

  lines = File.readlines(path, chomp: true)
  start = lines.index { |line| line.strip == RELEASE_NOTES_SECTION }
  FastlaneCore::UI.user_error!("#{path} に「#{RELEASE_NOTES_SECTION}」節がありません") if start.nil?

  # 節見出しの次の行から、次の見出しの手前までを本文とする。
  # 見出しは「# の並び + 空白」で判定する（「#ラーメン」のようなハッシュタグの行で本文が切れないようにする）
  body = lines[(start + 1)..].take_while { |line| !line.match?(/\A#+\s/) }.join("\n").strip
  FastlaneCore::UI.user_error!("#{path} の「#{RELEASE_NOTES_SECTION}」節が空です") if body.empty?
  body
end

# androidApp/build.gradle.kts から versionName / versionCode を読む（increment-app-version スキルが更新する値）
def android_version
  gradle = File.read(File.join(REPO_ROOT, "androidApp/build.gradle.kts"))
  name = gradle[/versionName\s*=\s*"([^"]+)"/, 1]
  code = gradle[/versionCode\s*=\s*(\d+)/, 1]
  FastlaneCore::UI.user_error!("androidApp/build.gradle.kts から versionName / versionCode を読めませんでした") if name.nil? || code.nil?
  [name, code.to_i]
end

# project.pbxproj から MARKETING_VERSION / CURRENT_PROJECT_VERSION を読む（increment-app-version スキルが更新する値）。
# Debug と Release の両方に書かれているため、すべての値を集め、1種類でなければ止める
def ios_version(pbxproj_path = IOS_PBXPROJ)
  pbxproj = File.read(pbxproj_path)
  marketing = pbxproj.scan(/MARKETING_VERSION\s*=\s*"?([^";\s]+)"?\s*;/).flatten.uniq
  build = pbxproj.scan(/CURRENT_PROJECT_VERSION\s*=\s*"?([^";\s]+)"?\s*;/).flatten.uniq

  { "MARKETING_VERSION" => marketing, "CURRENT_PROJECT_VERSION" => build }.each do |key, values|
    FastlaneCore::UI.user_error!("#{pbxproj_path} から #{key} を読めませんでした") if values.empty?
    if values.size > 1
      FastlaneCore::UI.user_error!("#{pbxproj_path} の #{key} が構成によって食い違っています: #{values.join(' / ')}（Debug と Release を同じ値にしてください）")
    end
  end
  FastlaneCore::UI.user_error!("#{pbxproj_path} の CURRENT_PROJECT_VERSION が整数ではありません: #{build[0]}") unless build[0].match?(/\A\d+\z/)

  [marketing[0], build[0].to_i]
end

# iOS と Android のバージョンが一致しているか確かめる（リリースノートのファイル名を共有するため）
def verify_same_version!(ios, android)
  return if ios == android

  FastlaneCore::UI.user_error!("iOS と Android のバージョンが一致していません: iOS #{ios[0]} (#{ios[1]}) / Android #{android[0]} (#{android[1]})" \
                 "（increment-app-version スキルで両方を同じ値にしてください）")
end

# 今回のビルド番号が TestFlight の直近の番号より大きいか確かめる。
# latest は latest_testflight_build_number の値（そのバージョンで直近にアップロードしたビルドの番号）。
# そのバージョンのビルドがなければ 0 を渡す（ビルド番号は 1 以上なので、そのまま比べてよい）
def verify_new_build_number!(build, latest)
  return if build > latest

  FastlaneCore::UI.user_error!(
    "TestFlight に同じ番号が既にある、またはより大きい番号があります（今回 #{build} / TestFlight の直近の番号 #{latest}）。" \
    "このビルドをアップロード済みなら、App Store Connect でテスト内容の入力と内部テストグループへの配信を手で行ってください。" \
    "新しく上げるなら、increment-app-version スキルで番号を上げてください"
  )
end

# TestFlight の「テスト内容」に入れる文（リリースノートの掲載文）を返す
def testflight_changelog(version_name)
  notes = store_release_notes(version_name)
  if notes.bytesize > TESTFLIGHT_CHANGELOG_LIMIT_BYTES
    FastlaneCore::UI.user_error!("リリースノートが #{notes.bytesize} バイト（UTF-8）あり、TestFlight の上限 #{TESTFLIGHT_CHANGELOG_LIMIT_BYTES} バイトを超えています（日本語は1文字が約3バイト）")
  end
  notes
end

# ブロックの実行後（例外の場合も）に、ファイルをブロック前の内容へバイト単位で戻す。
# 署名の切替で書き換えた project.pbxproj を元に戻し、手元で lane を実行しても作業ツリーを汚さないために使う
def with_restored_file(path)
  original = File.binread(path)
  begin
    yield
  ensure
    File.binwrite(path, original)
  end
end
