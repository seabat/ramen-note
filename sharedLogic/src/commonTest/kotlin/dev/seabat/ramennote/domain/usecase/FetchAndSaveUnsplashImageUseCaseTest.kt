package dev.seabat.ramennote.domain.usecase

import dev.seabat.ramennote.data.repository.AreasRepositoryContract
import dev.seabat.ramennote.data.repository.LocalImageRepositoryContract
import dev.seabat.ramennote.data.repository.UnsplashImageRepositoryContract
import dev.seabat.ramennote.domain.model.Area
import dev.seabat.ramennote.domain.model.RunStatus
import dev.seabat.ramennote.domain.util.createTodayLocalDate
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

class FetchAndSaveUnsplashImageUseCaseTest {

    private val fakeUnsplash = FakeUnsplash()
    private val fakeLocalImage = FakeLocalImage()
    private val fakeAreas = FakeAreas()

    private val useCase = FetchAndSaveUnsplashImageUseCase(
        unsplashImageRepository = fakeUnsplash,
        localAreaImageRepository = fakeLocalImage,
        areasRepository = fakeAreas
    )

    @Test
    fun `invoke - queryが画像取得・画像保存ファイル名・エリア検索の全てに使われる`() = runTest {
        fakeAreas.existing = createArea("福岡")

        useCase("福岡")

        assertEquals("福岡", fakeUnsplash.fetchedQuery)
        assertEquals("福岡", fakeLocalImage.savedName)
        assertEquals("福岡", fakeAreas.loadedName)
    }

    @Test
    fun `invoke - 保存名で引けるエリアの更新日が本日に更新される`() = runTest {
        fakeAreas.existing = createArea("福岡")

        val result = useCase("福岡")

        assertIs<RunStatus.Success<ByteArray>>(result)
        assertEquals(createTodayLocalDate(), fakeAreas.editedArea?.updatedDate)
    }

    @Test
    fun `invoke - 画像取得に失敗した場合はErrorを返し保存も更新もしない`() = runTest {
        fakeUnsplash.result = RunStatus.Error("失敗")
        fakeAreas.existing = createArea("福岡")

        val result = useCase("福岡")

        assertIs<RunStatus.Error<ByteArray>>(result)
        assertNull(fakeLocalImage.savedName)
        assertNull(fakeAreas.editedArea)
    }

    private fun createArea(name: String) = Area(
        areaId = 1,
        name = name,
        count = 0,
        updatedDate = LocalDate(2026, 1, 1),
        sort = 1
    )

    private class FakeUnsplash : UnsplashImageRepositoryContract {
        var fetchedQuery: String? = null
        var result: RunStatus<ByteArray> = RunStatus.Success(byteArrayOf(1))

        override suspend fun fetch(query: String): RunStatus<ByteArray> {
            fetchedQuery = query
            return result
        }
    }

    private class FakeLocalImage : LocalImageRepositoryContract {
        var savedName: String? = null
        private var bytes: ByteArray = byteArrayOf()

        override suspend fun save(imageBytes: ByteArray, name: String) {
            savedName = name
            bytes = imageBytes
        }

        override suspend fun load(name: String): RunStatus<ByteArray> = RunStatus.Success(bytes)
        override suspend fun getFilePath(name: String): String? = null
        override suspend fun rename(oldName: String, newName: String) {}
        override suspend fun delete(name: String) {}
    }

    private class FakeAreas : AreasRepositoryContract {
        var existing: Area? = null
        var loadedName: String? = null
        var editedArea: Area? = null

        override suspend fun load(): List<Area> = emptyList()

        override suspend fun load(areaName: String): Area? {
            loadedName = areaName
            val area = existing ?: return null
            // 名前が一致するエリアだけを返す（本番の検索と同じ厳密照合）
            return if (area.name == areaName) area else null
        }

        override suspend fun add(area: Area) {}
        override suspend fun edit(oldName: String, newName: String): RunStatus<String> = RunStatus.Success("")
        override suspend fun edit(area: Area): RunStatus<String> {
            editedArea = area
            return RunStatus.Success("")
        }

        override suspend fun editAll(areas: List<Area>): RunStatus<String> = RunStatus.Success("")
        override suspend fun loadByAreaId(areaId: Int): Area? = null
        override suspend fun delete(areaName: String): RunStatus<String> = RunStatus.Success("")
    }
}
