package dev.seabat.ramennote.ui.screens.note.addarea

import dev.seabat.ramennote.domain.model.RunStatus
import dev.seabat.ramennote.domain.usecase.AddAreaUseCaseContract
import dev.seabat.ramennote.domain.usecase.FetchAndSaveUnsplashImageUseCaseContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class AddAreaViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val fakeAddAreaUseCase = FakeAddAreaUseCase()
    private val fakeFetchUnsplashImageUseCase = FakeFetchAndSaveUnsplashImageUseCase()

    private lateinit var viewModel: AddAreaViewModel

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        viewModel = AddAreaViewModel(
            addAreaUseCase = fakeAddAreaUseCase,
            fetchUnsplashImageUseCase = fakeFetchUnsplashImageUseCase
        )
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // --- addState 初期状態 ---

    @Test
    fun `addState - 初期状態はIdle`() {
        assertIs<RunStatus.Idle<ByteArray>>(viewModel.addState.value)
    }

    // --- addArea ---

    @Test
    fun `addArea - 成功時にaddStateがSuccessになる`() = runTest {
        val imageBytes = byteArrayOf(1, 2, 3)
        fakeAddAreaUseCase.result = RunStatus.Success("東京")
        fakeFetchUnsplashImageUseCase.result = RunStatus.Success(imageBytes)

        viewModel.addArea("東京")

        val state = viewModel.addState.value
        assertIs<RunStatus.Success<ByteArray>>(state)
        assertEquals(imageBytes, state.data)
    }

    @Test
    fun `addArea - addAreaUseCaseが正しいエリア名で呼ばれる`() = runTest {
        fakeAddAreaUseCase.result = RunStatus.Success("大阪")
        fakeFetchUnsplashImageUseCase.result = RunStatus.Success(byteArrayOf())

        viewModel.addArea("大阪")

        assertEquals("大阪", fakeAddAreaUseCase.invokedAreaName)
    }

    @Test
    fun `addArea - 入力値がそのままUseCaseに渡される`() = runTest {
        // 前後スペースのトリムは AddAreaUseCase の責務のため、ViewModel は素通しする
        fakeAddAreaUseCase.result = RunStatus.Success("福岡")
        fakeFetchUnsplashImageUseCase.result = RunStatus.Success(byteArrayOf())

        viewModel.addArea("  福岡  ")

        assertEquals("  福岡  ", fakeAddAreaUseCase.invokedAreaName)
    }

    @Test
    fun `addArea - fetchUnsplashImageUseCaseがErrorを返した場合でも、登録は成功しているためaddStateはSuccessになる`() = runTest {
        fakeAddAreaUseCase.result = RunStatus.Success("京都")
        fakeFetchUnsplashImageUseCase.result = RunStatus.Error("画像取得失敗")

        viewModel.addArea("京都")

        assertIs<RunStatus.Success<ByteArray>>(viewModel.addState.value)
    }

    @Test
    fun `addArea - fetchUnsplashImageUseCaseに正しいクエリが渡される`() = runTest {
        fakeAddAreaUseCase.result = RunStatus.Success("北海道")
        fakeFetchUnsplashImageUseCase.result = RunStatus.Success(byteArrayOf())

        viewModel.addArea("北海道")

        assertEquals("北海道", fakeFetchUnsplashImageUseCase.invokedQuery)
    }

    @Test
    fun `addArea - 画像取得には入力値ではなくUseCaseが返した保存名（トリム済み）が渡される`() = runTest {
        fakeAddAreaUseCase.result = RunStatus.Success("福岡")
        fakeFetchUnsplashImageUseCase.result = RunStatus.Success(byteArrayOf())

        viewModel.addArea("  福岡  ")

        assertEquals("福岡", fakeFetchUnsplashImageUseCase.invokedQuery)
    }

    @Test
    fun `addArea - AddAreaUseCaseがErrorの場合は画像取得を呼ばない`() = runTest {
        fakeAddAreaUseCase.result = RunStatus.Error("すでに同じエリア名が登録されています")

        viewModel.addArea("福岡")

        assertEquals(null, fakeFetchUnsplashImageUseCase.invokedQuery)
        assertIs<RunStatus.Error<ByteArray>>(viewModel.addState.value)
    }

    // --- 多重実行ガード（AC-6） ---

    @Test
    fun `addArea - Loading中の再呼び出しは弾かれ、登録も画像取得も1回だけ`() = runTest {
        val gate = CompletableDeferred<Unit>()
        fakeAddAreaUseCase.result = RunStatus.Success("福岡")
        fakeAddAreaUseCase.gate = gate
        fakeFetchUnsplashImageUseCase.result = RunStatus.Success(byteArrayOf())

        viewModel.addArea("福岡")
        assertIs<RunStatus.Loading<ByteArray>>(viewModel.addState.value)
        viewModel.addArea("福岡")
        viewModel.addArea("福岡")
        gate.complete(Unit)

        assertEquals(1, fakeAddAreaUseCase.invokeCount)
        assertEquals(1, fakeFetchUnsplashImageUseCase.invokeCount)
        assertIs<RunStatus.Success<ByteArray>>(viewModel.addState.value)
    }

    @Test
    fun `addArea - Success後の再呼び出しは弾かれ、登録も画像取得も1回だけ`() = runTest {
        fakeAddAreaUseCase.result = RunStatus.Success("福岡")
        fakeFetchUnsplashImageUseCase.result = RunStatus.Success(byteArrayOf())

        viewModel.addArea("福岡")
        viewModel.addArea("福岡")

        assertEquals(1, fakeAddAreaUseCase.invokeCount)
        assertEquals(1, fakeFetchUnsplashImageUseCase.invokeCount)
    }

    @Test
    fun `addArea - Error後は再実行できる`() = runTest {
        fakeAddAreaUseCase.result = RunStatus.Error("すでに同じエリア名が登録されています")
        viewModel.addArea("福岡")
        assertIs<RunStatus.Error<ByteArray>>(viewModel.addState.value)

        fakeAddAreaUseCase.result = RunStatus.Success("福岡")
        fakeFetchUnsplashImageUseCase.result = RunStatus.Success(byteArrayOf())
        viewModel.addArea("福岡")

        assertEquals(2, fakeAddAreaUseCase.invokeCount)
        assertIs<RunStatus.Success<ByteArray>>(viewModel.addState.value)
    }

    // --- フェイク実装 ---

    private class FakeAddAreaUseCase : AddAreaUseCaseContract {
        var invokedAreaName: String? = null
        var result: RunStatus<String> = RunStatus.Success("")
        var invokeCount = 0
        // 設定すると complete されるまで invoke が中断する（Loading 中の状態を作るため）
        var gate: CompletableDeferred<Unit>? = null

        override suspend fun invoke(areaName: String): RunStatus<String> {
            invokeCount++
            invokedAreaName = areaName
            gate?.await()
            return result
        }
    }

    private class FakeFetchAndSaveUnsplashImageUseCase : FetchAndSaveUnsplashImageUseCaseContract {
        var invokedQuery: String? = null
        var invokeCount = 0
        var result: RunStatus<ByteArray> = RunStatus.Idle()

        override suspend fun invoke(query: String): RunStatus<ByteArray> {
            invokeCount++
            invokedQuery = query
            return result
        }
    }
}
