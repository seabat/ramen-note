package dev.seabat.ramennote.domain.usecase

import dev.seabat.ramennote.data.repository.AreasRepositoryContract
import dev.seabat.ramennote.data.repository.LocalImageRepositoryContract
import dev.seabat.ramennote.domain.model.RunStatus
import dev.seabat.ramennote.domain.util.createTodayLocalDate

class UpdateAreaUseCase(
    private val areasRepository: AreasRepositoryContract,
    private val localAreaImageRepository: LocalImageRepositoryContract
) : UpdateAreaUseCaseContract {
    override suspend fun invoke(areaId: Int, newName: String, byteArray: ByteArray?): RunStatus<String> {
        // 登録時（AddAreaUseCase）と同じく前後の空白を除いた名前で保存する。
        // 重複チェック・画像の保存/削除/リネームもすべてこの名前で行う
        val trimmedName = newName.trim()
        val oldName =
            areasRepository.loadByAreaId(areaId)?.name
                ?: return RunStatus.Error("エリアが見つかりません")

        // 同じ名前のエリアがすでに登録されていないかチェック（自分自身は除く）
        if (oldName != trimmedName && areasRepository.load(trimmedName) != null) {
            return RunStatus.Error("すでに同じエリア名が登録されています")
        }

        val result = areasRepository.edit(oldName, trimmedName)
        return if (result is RunStatus.Success) {
            try {
                if (byteArray != null) {
                    // 新画像を trimmedName で保存し updatedDate を更新
                    localAreaImageRepository.save(byteArray, trimmedName)
                    areasRepository.load(trimmedName)?.let { area ->
                        areasRepository.edit(area.copy(updatedDate = createTodayLocalDate()))
                    }
                    // 名前が変わった場合は旧ファイルを削除
                    if (oldName != trimmedName) {
                        localAreaImageRepository.delete(oldName)
                    }
                } else if (oldName != trimmedName) {
                    // 画像変更なし・名前変更あり: ファイルをリネーム
                    localAreaImageRepository.rename(oldName, trimmedName)
                }
                RunStatus.Success("")
            } catch (e: Exception) {
                RunStatus.Error("${e.message}")
            }
        } else {
            result
        }
    }
}
