package com.example.shijian.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.shijian.ShijianApp
import com.example.shijian.data.GenerationSettings
import com.example.shijian.data.PoemHistory
import com.example.shijian.data.ReadingNote
import com.example.shijian.domain.DualPoemResult
import com.example.shijian.service.OverlayService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MainUiState(
    val encounter: String = "",
    val screenMinutes: Int = 0,
    val notes: List<ReadingNote> = emptyList(),
    val history: List<PoemHistory> = emptyList(),
    val result: DualPoemResult? = null,
    val settings: GenerationSettings = GenerationSettings(),
    val isGenerating: Boolean = false,
    val message: String = "",
    val librarySize: Int = 0,
    val libraryLabel: String = "",
    val libraryReady: Boolean = false,
    val downloading: Boolean = false,
    val downloadProgressMB: Int = 0,
    val fullDownloaded: Boolean = false
)

class MainViewModel : ViewModel() {
    private val app = ShijianApp.instance
    private val repo = app.repository

    private val _uiState = MutableStateFlow(MainUiState(settings = repo.settings()))
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        refreshLibraryState()
        val today = today()
        repo.todayEntry(today).onEach { entry ->
            _uiState.value = _uiState.value.copy(
                encounter = entry?.encounter.orEmpty(),
                screenMinutes = entry?.screenMinutes ?: 0
            )
        }.launchIn(viewModelScope)

        repo.allNotes().onEach { notes ->
            _uiState.value = _uiState.value.copy(notes = notes)
        }.launchIn(viewModelScope)

        repo.recentHistory().onEach { history ->
            _uiState.value = _uiState.value.copy(history = history)
        }.launchIn(viewModelScope)
    }

    fun onEncounterChange(value: String) {
        _uiState.value = _uiState.value.copy(encounter = value)
    }

    fun onScreenMinutesChange(value: String) {
        _uiState.value = _uiState.value.copy(screenMinutes = value.toIntOrNull()?.coerceAtLeast(0) ?: 0)
    }

    fun saveEntry() {
        viewModelScope.launch {
            repo.saveEntry(today(), _uiState.value.encounter, _uiState.value.screenMinutes)
            _uiState.value = _uiState.value.copy(message = "今日记录已保存")
        }
    }

    fun addNote(book: String, content: String) {
        if (book.isBlank() || content.isBlank()) {
            _uiState.value = _uiState.value.copy(message = "书名和感悟都填一下")
            return
        }
        viewModelScope.launch {
            repo.addNote(book.trim(), content.trim())
            _uiState.value = _uiState.value.copy(message = "读书笔记已收好")
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch {
            repo.deleteNote(id)
            _uiState.value = _uiState.value.copy(message = "已删除这条笔记")
        }
    }

    fun generate() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isGenerating = true, message = "正在为你翻找与写下今日诗句…")
            try {
                val result = repo.generate(today())
                repo.saveResult(today(), result)
                _uiState.value = _uiState.value.copy(
                    result = result,
                    isGenerating = false,
                    message = "诗笺已生成"
                )
                OverlayService.refresh(app.applicationContext)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isGenerating = false,
                    message = "生成失败：${e.message ?: "未知错误"}"
                )
            }
        }
    }

    fun updateSettings(settings: GenerationSettings) {
        repo.saveSettings(settings)
        _uiState.value = _uiState.value.copy(settings = settings)
        if (settings.overlayEnabled) {
            OverlayService.start(app.applicationContext)
        } else {
            OverlayService.stop(app.applicationContext)
        }
    }

    fun clearMessage() {
        _uiState.value = _uiState.value.copy(message = "")
    }

    private fun refreshLibraryState() {
        _uiState.value = _uiState.value.copy(
            librarySize = repo.librarySize,
            libraryLabel = repo.libraryLabel,
            libraryReady = repo.libraryReady,
            fullDownloaded = repo.fullCatalogDownloaded
        )
    }

    /** 下载并切换到全量诗库（约 28 万首） */
    fun downloadFullCatalog() {
        if (_uiState.value.downloading) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                downloading = true, downloadProgressMB = 0, message = "正在下载全量诗库…"
            )
            val result = repo.loadFullCatalog { mb ->
                _uiState.value = _uiState.value.copy(downloadProgressMB = mb)
            }
            result.fold(
                onSuccess = { count ->
                    refreshLibraryState()
                    _uiState.value = _uiState.value.copy(
                        downloading = false, message = "全量诗库已就绪，共 $count 首"
                    )
                },
                onFailure = { e ->
                    _uiState.value = _uiState.value.copy(
                        downloading = false, message = "下载失败：${e.message ?: "未知错误"}"
                    )
                }
            )
        }
    }

    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
}
