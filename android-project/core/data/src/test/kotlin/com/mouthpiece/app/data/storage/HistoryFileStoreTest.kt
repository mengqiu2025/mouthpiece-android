package com.mouthpiece.app.data.storage

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

/**
 * `HistoryFileStore` 的文件层回归测试。
 *
 * 用临时目录跑真实文件 IO（不依赖 Android / Robolectric，也不触发 org.json 解码）：
 * 重点验证「旧文件 rename 成 .bak」的备份轮转、首次写入无备份、tmp 清理、
 * 目录自动创建与 tryWrite 成功路径。
 *
 * 备份恢复（主文件损坏 → 用 .bak 恢复并回写主文件）依赖 org.json 解码，JVM 单测
 * 里解析不了，留待真机/模拟器验证。
 */
class HistoryFileStoreTest {

    private val dir: File = Files.createTempDirectory("history-file-store-test").toFile()

    @After
    fun tearDown() {
        dir.deleteRecursively()
    }

    private fun mainFile() = File(dir, HistoryFileStore.FILE_NAME)
    private fun backupFile() = File(dir, HistoryFileStore.BACKUP_NAME)
    private fun tmpFile() = File(dir, HistoryFileStore.TMP_NAME)

    @Test
    fun `首次写入生成主文件且不留备份与临时文件`() {
        HistoryFileStore(dir).write("[\"first\"]")

        assertEquals("[\"first\"]", mainFile().readText(Charsets.UTF_8))
        assertFalse(backupFile().exists())
        assertFalse(tmpFile().exists())
    }

    @Test
    fun `再次写入把上一次内容轮转成备份`() {
        val store = HistoryFileStore(dir)
        store.write("first")
        store.write("second")

        assertEquals("second", mainFile().readText(Charsets.UTF_8))
        // rename 备份生效：备份内容 = 上一次成功落盘的内容
        assertEquals("first", backupFile().readText(Charsets.UTF_8))
        assertFalse(tmpFile().exists())
    }

    @Test
    fun `连续写入时备份始终保留上一次的内容`() {
        val store = HistoryFileStore(dir)
        store.write("v1")
        store.write("v2")
        store.write("v3")

        assertEquals("v3", mainFile().readText(Charsets.UTF_8))
        assertEquals("v2", backupFile().readText(Charsets.UTF_8))
    }

    @Test
    fun `tryWrite 在锁空闲时写入并返回 true`() {
        val store = HistoryFileStore(dir)

        assertTrue(store.tryWrite("hello", 50L))
        assertEquals("hello", mainFile().readText(Charsets.UTF_8))
    }

    @Test
    fun `加载时会清理上次写入残留的临时文件`() {
        tmpFile().writeText("half written", Charsets.UTF_8)

        assertTrue(HistoryFileStore(dir).load().isEmpty())
        assertFalse(tmpFile().exists())
    }

    @Test
    fun `主文件与备份都不存在时加载为空列表`() {
        assertTrue(HistoryFileStore(dir).load().isEmpty())
    }

    @Test
    fun `目录不存在时写入会自动创建目录`() {
        val nested = File(dir, "nested/deeper")

        HistoryFileStore(nested).write("content")

        assertEquals("content", File(nested, HistoryFileStore.FILE_NAME).readText(Charsets.UTF_8))
    }
}
