package dev.seabat.ramennote.domain.usecase

import dev.seabat.ramennote.data.repository.AreasRepositoryContract
import dev.seabat.ramennote.data.repository.LocalImageRepositoryContract
import dev.seabat.ramennote.domain.model.Area
import dev.seabat.ramennote.domain.model.RunStatus
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class UpdateAreaUseCaseTest {

    private val fakeAreas = FakeAreas()
    private val fakeImages = FakeLocalImage()
    private val useCase = UpdateAreaUseCase(fakeAreas, fakeImages)

    @Test
    fun `invoke - 前後に空白がある名前はtrimした名前でeditされる`() = runTest {
        fakeAreas.current = createArea("東京")

        val result = useCase(1, "  福岡  ")

        assertIs<RunStatus.Success<String>>(result)
        assertEquals("東京" to "福岡", fakeAreas.editedNames)
    }

    @Test
    fun `invoke - 重複チェックはtrimした名前で行われ、既存と一致すればErrorでeditされない`() = runTest {
        fakeAreas.current = createArea("東京")
        fakeAreas.other = createArea("福岡", id = 2)

        val result = useCase(1, "  福岡  ")

        assertIs<RunStatus.Error<String>>(result)
        assertEquals(listOf("福岡"), fakeAreas.loadedNames)
        assertEquals(null, fakeAreas.editedNames)
    }

    @Test
    fun `invoke - 画像変更なしで名前変更ありの場合はtrim後の名前でリネームされる`() = runTest {
        fakeAreas.current = createArea("東京")

        useCase(1, "  福岡  ")

        assertEquals(listOf("rename:東京->福岡"), fakeImages.calls)
    }

    @Test
    fun `invoke - 新画像ありの場合はtrim後の名前で保存し旧名の画像を削除する`() = runTest {
        fakeAreas.current = createArea("東京")
        fakeAreas.byNameAfterEdit = createArea("福岡")

        useCase(1, "  福岡  ", byteArrayOf(1))

        assertEquals(listOf("save:福岡", "delete:東京"), fakeImages.calls)
    }

    @Test
    fun `invoke - 空白を除くと現在の名前と同じ場合は名前変更なし扱いでリネームも削除もしない`() = runTest {
        fakeAreas.current = createArea("東京")

        useCase(1, " 東京 ")
        assertEquals(emptyList(), fakeImages.calls)

        useCase(1, " 東京 ", byteArrayOf(1))
        assertEquals(listOf("save:東京"), fakeImages.calls)
    }

    private fun createArea(name: String, id: Int = 1) = Area(
        areaId = id,
        name = name,
        count = 0,
        updatedDate = LocalDate(2026, 1, 1),
        sort = 1
    )

    private class FakeAreas : AreasRepositoryContract {
        var current: Area? = null

        // 重複チェックで見つかる別エリア
        var other: Area? = null

        // edit 後に load(name) で引けるエリア
        var byNameAfterEdit: Area? = null
        val loadedNames = mutableListOf<String>()
        var editedNames: Pair<String, String>? = null

        override suspend fun loadByAreaId(areaId: Int): Area? = current

        override suspend fun load(): List<Area> = emptyList()
        override suspend fun load(areaName: String): Area? {
            loadedNames += areaName
            return if (editedNames != null) byNameAfterEdit else other?.takeIf { it.name == areaName }
        }

        override suspend fun add(area: Area) = Unit
        override suspend fun edit(oldName: String, newName: String): RunStatus<String> {
            editedNames = oldName to newName
            return RunStatus.Success("")
        }

        override suspend fun edit(area: Area): RunStatus<String> = RunStatus.Success("")
        override suspend fun editAll(areas: List<Area>): RunStatus<String> = RunStatus.Success("")
        override suspend fun delete(areaName: String): RunStatus<String> = RunStatus.Success("")
    }

    private class FakeLocalImage : LocalImageRepositoryContract {
        val calls = mutableListOf<String>()

        override suspend fun save(imageBytes: ByteArray, name: String) {
            calls += "save:$name"
        }

        override suspend fun load(name: String): RunStatus<ByteArray> = RunStatus.Error("なし")
        override suspend fun getFilePath(name: String): String? = null
        override suspend fun rename(oldName: String, newName: String) {
            calls += "rename:$oldName->$newName"
        }

        override suspend fun delete(name: String) {
            calls += "delete:$name"
        }
    }
}
