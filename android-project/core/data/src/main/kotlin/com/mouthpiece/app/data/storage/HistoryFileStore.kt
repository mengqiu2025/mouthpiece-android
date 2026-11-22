package com.mouthpiece.app.data.storage

import com.mouthpiece.app.model.HistoryItem
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * `history.json` 的磁盘读写（纯 `java.io.File`，不依赖 Android API）。
 *
 * 从 [HistoryStore] 抽出的理由：原子写、备份轮转、临时文件清理、备份恢复都是
 * 「文件」这一件事；抽成独立类后，内存态 / 协程 / 防抖逻辑不必和文件细节混在
 * 同一个文件里。文件逻辑还能在普通 JVM 单测里用临时目录直接回归
 * （见 `HistoryFileStoreTest`），不必等真机。
 *
 * 文件约定（沿用原实现，不能改名）：
 * - 主文件 `history.json`
 * - 备份 `history.json.bak`：保存「上一次成功落盘」的内容
 * - 临时文件 `history.json.tmp`：写入中间态，正常路径不会留下
 *
 * 线程模型：内部用 [writeLock] 串行化写入；读取只发生在启动加载期
 * （[HistoryStore] 保证此时还没有任何并发落盘），所以读不加锁。
 */
class HistoryFileStore(private val dir: File) {

    private val file = File(dir, FILE_NAME)
    private val backup = File(dir, BACKUP_NAME)
    private val writeLock = ReentrantLock()

    // -----------------------------------------------------------------------
    // 读取
    // -----------------------------------------------------------------------

    /**
     * 读历史：先清掉上次写入中断残留的 `.tmp`，再读主文件；主文件读不出
     * （损坏 / 不存在）就回退到 `.bak`。
     */
    fun load(): List<HistoryItem> {
        // 清掉上次写入中断残留的临时文件
        runCatching { File(dir, TMP_NAME).delete() }

        val raw = runCatching {
            if (file.exists()) file.readText(Charsets.UTF_8) else null
        }.getOrNull() ?: return readBackup()

        return HistoryCodec.decodeOrNull(raw) ?: recoverFromBackup()
    }

    /** 主文件坏了 → 用备份恢复，并把备份内容写回主文件。 */
    private fun recoverFromBackup(): List<HistoryItem> {
        val fromBackup = readBackup()
        if (fromBackup.isNotEmpty()) {
            runCatching { write(HistoryCodec.encode(fromBackup)) }
        }
        return fromBackup
    }

    private fun readBackup(): List<HistoryItem> = runCatching {
        if (!backup.exists()) return@runCatching emptyList()
        HistoryCodec.decodeOrNull(backup.readText(Charsets.UTF_8)) ?: emptyList()
    }.getOrElse { emptyList() }

    // -----------------------------------------------------------------------
    // 写入
    // -----------------------------------------------------------------------

    /** 原子写（阻塞等锁）：临时文件 → 旧文件转备份 → 改名替换。 */
    fun write(content: String) {
        writeLock.withLock { writeAtomically(content) }
    }

    /**
     * 带超时的原子写，供 [HistoryStore.flush] 用。
     *
     * @return `false` = 超时没拿到写锁，本次一个字节都没写（调用方应保持待写状态）；
     *         `true`  = 拿到锁并执行过写入（写入异常被吞掉，与旧 flush 里
     *         `runCatching { writeAtomically(...) }` 的语义一致）
     */
    fun tryWrite(content: String, timeoutMs: Long): Boolean {
        val acquired = runCatching {
            writeLock.tryLock(timeoutMs, TimeUnit.MILLISECONDS)
        }.getOrDefault(false)
        // 拿不到锁就放弃 —— 防抖写入器稍后会处理，不要在这里阻塞
        if (!acquired) return false

        try {
            runCatching { writeAtomically(content) }
        } finally {
            writeLock.unlock()
        }
        return true
    }

    /**
     * 原子写：临时文件 → 旧文件转备份 → 改名替换；改名失败则回退直接覆盖写。
     *
     * 相比原实现的 IO 优化（等价性说明）：
     * - 原实现用 `copyTo(backup)` 复制旧主文件，每次落盘多一次「全量读 + 全量写」；
     *   现在改为把旧主文件 `renameTo(.bak)`，只更新目录项、不搬数据。
     * - 落盘后的可见状态等价：主文件 = 新内容，`.bak` = 上一次成功落盘的内容。
     * - 唯一区别是「旧主文件已移走、新主文件尚未就位」的瞬间主文件名短暂缺失；
     *   若此时进程被杀，下次启动会从 `.bak` 读回旧内容 —— 数据损失窗口与旧实现
     *   （主文件仍是旧内容、新内容丢失）相同。
     *
     * 失败回退：
     * - 旧文件转备份失败（如 `.bak` 删不掉、跨设备）→ 回退到旧实现的全量复制；
     *   两者都失败时保持旧 `.bak` 不动，主文件仍会被新内容替换。
     * - 临时文件改名失败（如目标被占用）→ 回退为直接覆盖写主文件，再清理临时文件。
     */
    private fun writeAtomically(content: String) {
        if (!dir.exists()) dir.mkdirs()

        val tmp = File(dir, TMP_NAME)
        tmp.writeText(content, Charsets.UTF_8)

        if (file.exists()) {
            // renameTo 的覆盖行为因平台而异：Linux 可原子覆盖已存在目标，Windows 不行。
            // 先尽力删掉旧备份，让「改名成备份」在两个平台都成立；删不掉就走下面的回退。
            runCatching { backup.delete() }
            if (!file.renameTo(backup)) {
                // 回退：旧实现的全量复制（保持主文件原位，备份内容仍然更新）
                runCatching { file.copyTo(backup, overwrite = true) }
            }
        }

        if (!tmp.renameTo(file)) {
            file.writeText(content, Charsets.UTF_8)
            runCatching { tmp.delete() }
        }
    }

    companion object {
        const val FILE_NAME = "history.json"
        const val BACKUP_NAME = "history.json.bak"
        const val TMP_NAME = "history.json.tmp"
    }
}
