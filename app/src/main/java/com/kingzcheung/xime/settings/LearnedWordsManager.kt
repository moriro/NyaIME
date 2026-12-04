package com.kingzcheung.xime.settings

import android.content.Context
import com.kingzcheung.xime.rime.RimeConfigHelper
import com.kingzcheung.xime.rime.RimeEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 读取与忘掉「自学习词库」条目的轻量仓库，供「设置 / 词库 / 自学习」表格使用。
 */
object LearnedWordsManager {
    suspend fun loadLearnedWords(context: Context): Result<List<DictEntry>> = withContext(Dispatchers.IO) {
        runCatching {
            DictionaryExportSources.userWords(context)
        }
    }

    suspend fun deleteLearnedWord(context: Context, entry: DictEntry): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            check(RimeConfigHelper.prepareEngine(context)) { "词库还没准备好" }
            val engine = RimeEngine.getInstance()
            check(engine.ensureSession(10_000L)) { "词库还没准备好" }
            val commits = (entry.weight ?: 1).coerceAtLeast(1)
            engine.unlearn("${entry.word}\t$commits")
        }
    }
}
