package dev.seabat.ramennote.data.repository

import dev.seabat.ramennote.data.datasource.LocalStorageDataSourceContract
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class LocalImageRepositoryTest {

    private val fakeDataSource = FakeLocalStorageDataSource()
    private val repository = LocalImageRepository(fakeDataSource)

    // --- toFileName ---

    @Test
    fun `toFileName - スラッシュとNULはアンダースコアに置き換わる`() {
        assertEquals("東京_渋谷", toFileName("東京/渋谷"))
        assertEquals("a_b", toFileName("a\u0000b"))
        assertEquals("_x_", toFileName("/x/"))
    }

    @Test
    fun `toFileName - それ以外の文字は変わらない`() {
        listOf("福岡", "a:b", "a\\b", "a b", " 福岡 ", "Tokyo-1", "").forEach {
            assertEquals(it, toFileName(it))
        }
    }

    // --- 各操作で同じ変換が使われる ---

    @Test
    fun `save・load・getFilePath・delete - 変換後の名前でDataSourceが呼ばれる`() = runTest {
        repository.save(byteArrayOf(1), "東京/渋谷")
        repository.load("東京/渋谷")
        repository.getFilePath("東京/渋谷")
        repository.delete("東京/渋谷")

        assertEquals(listOf("save:東京_渋谷", "load:東京_渋谷", "path:東京_渋谷", "delete:東京_渋谷"), fakeDataSource.calls)
    }

    @Test
    fun `rename - 旧名・新名とも変換後の名前でDataSourceが呼ばれる`() = runTest {
        repository.rename("a/b", "c/d")

        assertEquals(listOf("rename:a_b->c_d"), fakeDataSource.calls)
    }

    private class FakeLocalStorageDataSource : LocalStorageDataSourceContract {
        val calls = mutableListOf<String>()

        override suspend fun save(imageBytes: ByteArray, name: String) {
            calls += "save:$name"
        }

        override suspend fun load(name: String): ByteArray? {
            calls += "load:$name"
            return byteArrayOf(1)
        }

        override suspend fun getFilePath(name: String): String? {
            calls += "path:$name"
            return null
        }

        override suspend fun rename(oldName: String, newName: String) {
            calls += "rename:$oldName->$newName"
        }

        override suspend fun delete(name: String) {
            calls += "delete:$name"
        }
    }
}
