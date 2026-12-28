package dev.seabat.ramennote.data.repository

import dev.seabat.ramennote.data.datasource.LocalStorageDataSourceContract
import dev.seabat.ramennote.domain.model.RunStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext

/**
 * 画像をローカルストレージに保存・読み込みする
 *
 * 名前（エリア名など）はそのままファイル名に使われるため、ファイル名に使えない文字は
 * [toFileName] で置き換えてから DataSource に渡す。保存・読み込み・パス取得・リネーム・削除の
 * すべてで同じ変換を使うことで、同じ名前は常に同じファイルを指す。
 */
class LocalImageRepository(
    private val localStorageDataSource: LocalStorageDataSourceContract
) : LocalImageRepositoryContract {
    override suspend fun save(imageBytes: ByteArray, name: String) {
        withContext(Dispatchers.IO) {
            localStorageDataSource.save(imageBytes, toFileName(name))
        }
    }

    override suspend fun load(name: String): RunStatus<ByteArray> =
        withContext(Dispatchers.IO) {
            when (val image = localStorageDataSource.load(toFileName(name))) {
                null -> RunStatus.Error("画像がありません")
                else -> RunStatus.Success(image)
            }
        }

    override suspend fun getFilePath(name: String): String? =
        withContext(Dispatchers.IO) {
            localStorageDataSource.getFilePath(toFileName(name))
        }

    override suspend fun rename(oldName: String, newName: String) {
        withContext(Dispatchers.IO) {
            localStorageDataSource.rename(toFileName(oldName), toFileName(newName))
        }
    }

    override suspend fun delete(name: String) {
        withContext(Dispatchers.IO) {
            localStorageDataSource.delete(toFileName(name))
        }
    }
}

/** ファイル名に使えない文字の置き換え先 */
private const val INVALID_FILE_NAME_CHAR_REPLACEMENT = "_"

/**
 * Android（ext4）・iOS（APFS）の両方でファイル名に使えない文字。
 * `/` はパス区切りとして解釈され、存在しないディレクトリへの書き込みになって保存に失敗する。
 * NUL はパス文字列の終端として扱われる。
 * これ以外の文字（`:` `\` 等）は両プラットフォームで保存できるため置き換えない
 * （置き換えると、その文字を含む名前で保存済みの既存画像が読めなくなるため）。
 */
private val INVALID_FILE_NAME_CHARS = Regex("[/\\u0000]")

/**
 * 名前をファイル名に変換する。ファイル名に使えない文字だけを置き換え、それ以外はそのまま使う
 * （該当文字を含まない既存の名前は、変換前と同じファイル名になる）
 */
internal fun toFileName(name: String): String = name.replace(INVALID_FILE_NAME_CHARS, INVALID_FILE_NAME_CHAR_REPLACEMENT)
