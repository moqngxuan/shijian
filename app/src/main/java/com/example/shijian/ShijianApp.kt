package com.example.shijian

import android.app.Application
import androidx.room.Room
import com.example.shijian.data.AppDatabase
import com.example.shijian.data.CloudPoetService
import com.example.shijian.data.PoemCatalog
import com.example.shijian.data.PoetryRepository
import com.example.shijian.data.SettingsStore
import com.example.shijian.domain.PoemGenerator
import com.example.shijian.domain.PoemMatcher
import com.example.shijian.domain.SceneExtractor

class ShijianApp : Application() {

    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            this,
            AppDatabase::class.java,
            "shijian.db"
        ).build()
    }

    val settingsStore: SettingsStore by lazy { SettingsStore(this) }

    val poemGenerator: PoemGenerator by lazy {
        PoemGenerator(
            catalog = PoemCatalog(),
            extractor = SceneExtractor(),
            matcher = PoemMatcher(),
            cloud = CloudPoetService(settingsStore)
        )
    }

    val repository: PoetryRepository by lazy {
        PoetryRepository(database, poemGenerator, settingsStore)
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: ShijianApp
            private set
    }
}
