package dev.seabat.ramennote.domain.usecase

import dev.seabat.ramennote.domain.model.RunStatus

interface AddAreaUseCaseContract {
    /**
     * エリアを登録する
     *
     * エリア名は前後の空白を除いて（trim して）保存する。同名のエリアがすでにある場合は登録しない。
     *
     * @param areaName 入力されたエリア名（前後に空白を含んでよい）
     * @return 成功時は [RunStatus.Success]。data は保存したエリア名（trim 済み）で、
     *   画像の保存名・エリアの検索キーにはこの値を使うこと。同名のエリアがある場合は [RunStatus.Error]
     */
    suspend operator fun invoke(areaName: String): RunStatus<String>
}
