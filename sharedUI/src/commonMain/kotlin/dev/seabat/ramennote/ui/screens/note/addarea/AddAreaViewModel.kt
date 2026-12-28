package dev.seabat.ramennote.ui.screens.note.addarea

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.seabat.ramennote.domain.model.RunStatus
import dev.seabat.ramennote.domain.usecase.AddAreaUseCaseContract
import dev.seabat.ramennote.domain.usecase.FetchAndSaveUnsplashImageUseCaseContract
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class AddAreaViewModel(
    private val addAreaUseCase: AddAreaUseCaseContract,
    private val fetchUnsplashImageUseCase: FetchAndSaveUnsplashImageUseCaseContract
) : ViewModel(),
    AddAreaViewModelContract {
    private val _addState: MutableStateFlow<RunStatus<ByteArray>> =
        MutableStateFlow(RunStatus.Idle())
    override val addState: StateFlow<RunStatus<ByteArray>> = _addState.asStateFlow()

    override fun addArea(area: String) {
        // 登録ボタンの連打による多重登録・多重の画像取得を防ぐため、実行中・登録完了後の再呼び出しは弾く
        // （Success 後は画面が閉じるまでの間に再タップされても再登録しない）
        val currentState = _addState.value
        if (currentState is RunStatus.Loading || currentState is RunStatus.Success) return
        // launch 内ではなく呼び出し時点で Loading にし、直後の再呼び出しも確実にガードする
        _addState.value = RunStatus.Loading()
        viewModelScope.launch {
            when (val result = addAreaUseCase(area)) {
                is RunStatus.Success -> {
                    // エリア登録成功後に Unsplash から画像を取得する。
                    // 画像ファイル名・更新日の検索キーを保存名と一致させるため、入力値ではなく保存名（trim 済み）を使う
                    val savedName = requireNotNull(result.data) { "Success の data は null でない想定" }
                    _addState.value =
                        when (val imageResult = fetchUnsplashImageUseCase(savedName)) {
                            // 画像の取得に失敗してもエリア登録は成功しているため、エラーは表示せず成功として画面を閉じる
                            // （エリアカードは画像なしで表示される）。画面は data を参照しないため空の配列を渡す
                            is RunStatus.Error -> RunStatus.Success(byteArrayOf())
                            else -> imageResult
                        }
                }
                is RunStatus.Error -> {
                    _addState.value = RunStatus.Error(result.message ?: "エリアの登録に失敗しました")
                }
                else -> Unit
            }
        }
    }
}
