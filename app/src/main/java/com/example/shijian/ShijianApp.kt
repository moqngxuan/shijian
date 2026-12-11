package com.example.shijian

import android.app.Application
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

class ShijianApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    val database: AppDatabase by lazy {
        Room.databaseBuilder(this, AppDatabase::class.java, "shijian.db").build()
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

    /** 诗库是否加载完成 */
    val libraryReady get() = poemLibrary.isLoaded

    override fun onCreate() {
        super.onCreate()
        instance = this
        // 后台加载内置诗库（约 4 万首，3.6MB gzip）
        appScope.launch(Dispatchers.IO) {
            poemLibrary.loadBuiltIn()
        }
    }

    companion object {
        lateinit var instance: ShijianApp
            private set
    }
}
