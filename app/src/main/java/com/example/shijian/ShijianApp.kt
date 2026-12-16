package com.example.shijian

import android.app.Application
import android.util.Log
import androidx.room.Room
import com.example.shijian.data.AppDatabase
import com.example.shijian.data.CloudPoetService
import com.example.shijian.data.PoemLibrary
import com.example.shijian.data.PoetryRepository
import com.example.shijian.data.SettingsStore
import com.example.shijian.domain.MetricsValidator
import com.example.shijian.domain.PoemGenerator
import com.example.shijian.domain.PoemMatcher
import com.example.shijian.domain.SceneExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ShijianApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase by lazy {
        try {
            Room.databaseBuilder(this, AppDatabase::class.java, "shijian.db")
                .fallbackToDestructiveMigration()   // 旧版覆盖安装时结构变化 -> 重建，避免启动即崩
                .build()
        } catch (t: Throwable) {
            // 极端情况下数据库文件损坏：删库重建一次
            Log.e(TAG, "database build failed, retry after delete", t)
            runCatching { deleteDatabase("shijian.db") }
            Room.databaseBuilder(this, AppDatabase::class.java, "shijian.db")
                .fallbackToDestructiveMigration()
                .build()
        }
    }

    val settingsStore: SettingsStore by lazy { SettingsStore(this) }

    val poemLibrary: PoemLibrary by lazy { PoemLibrary(this) }
    val metricsValidator: MetricsValidator by lazy { MetricsValidator(this) }

    val poemGenerator: PoemGenerator by lazy {
        PoemGenerator(
            library = poemLibrary,
            extractor = SceneExtractor(),
            matcher = PoemMatcher(),
            cloud = CloudPoetService(settingsStore),
            validator = metricsValidator
        )
    }

    val repository: PoetryRepository by lazy {
        PoetryRepository(database, poemGenerator, settingsStore, poemLibrary, cacheDir)
    }

    val libraryReady get() = poemLibrary.isLoaded

    override fun onCreate() {
        super.onCreate()
        instance = this
        installCrashHandler()
        // 后台加载内置诗库；任何异常都被吞掉，绝不让启动崩溃
        appScope.launch {
            try {
                // 若此前下载过全量库且文件仍在，优先加载它；否则加载内置精选
                val cached = repository.fullCatalogFile()
                if (cached != null) {
                    poemLibrary.loadFromFile(cached, "全量诗库")
                } else {
                    poemLibrary.loadBuiltIn()
                }
                Log.i(TAG, "诗库加载完成：${poemLibrary.poems.size} 首")
            } catch (t: Throwable) {
                Log.e(TAG, "诗库加载失败，使用内置降级诗库", t)
                runCatching { poemLibrary.loadBuiltIn() }
                runCatching { poemLibrary.loadFallback() }
            }
        }
    }

    /** 全局崩溃捕获：写堆栈到文件，供下次启动展示，便于定位 */
    private fun installCrashHandler() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            try {
                val sw = java.io.StringWriter()
                throwable.printStackTrace(java.io.PrintWriter(sw))
                val text = buildString {
                    append("时间：").append(nowText()).append('\n')
                    append("线程：").append(thread.name).append('\n')
                    append(sw.toString())
                }
                FileWriter(File(filesDir, CRASH_LOG_FILE), false).use { it.write(text) }
                Log.e(TAG, "未捕获异常已写入 $CRASH_LOG_FILE", throwable)
            } catch (_: Throwable) {
            }
            // 交给系统默认处理（仍会闪退，但日志已留存）；若无默认处理器则退出
            if (previous != null) {
                previous.uncaughtException(thread, throwable)
            } else {
                android.os.Process.killProcess(android.os.Process.myPid())
                kotlin.system.exitProcess(1)
            }
        }
    }

    /** 读取上次崩溃日志并清空 */
    fun consumeCrashReport(): String? {
        val f = File(filesDir, CRASH_LOG_FILE)
        if (!f.exists()) return null
        return try {
            val text = f.readText()
            runCatching { f.delete() }
            text
        } catch (_: Throwable) {
            null
        }
    }

    private fun nowText(): String =
        SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())

    companion object {
        const val TAG = "ShijianApp"
        const val CRASH_LOG_FILE = "crash_report.txt"
        lateinit var instance: ShijianApp
            private set
    }
}
