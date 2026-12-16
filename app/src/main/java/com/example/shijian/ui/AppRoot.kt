package com.example.shijian.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.example.shijian.R
import com.example.shijian.ui.screens.HomeScreen
import com.example.shijian.ui.screens.NotesScreen
import com.example.shijian.ui.screens.PoemScreen
import com.example.shijian.ui.screens.SettingsScreen

@Composable
fun AppRoot(viewModel: MainViewModel) {
    val state by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    LaunchedEffect(state.message) {
        if (state.message.isNotBlank()) {
            snackbarHostState.showSnackbar(state.message)
            viewModel.clearMessage()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    icon = { Icon(Icons.Default.Home, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_today)) }
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    icon = { Icon(Icons.Default.AutoStories, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_poem)) }
                )
                NavigationBarItem(
                    selected = tab == 2,
                    onClick = { tab = 2 },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_notes)) }
                )
                NavigationBarItem(
                    selected = tab == 3,
                    onClick = { tab = 3 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                    label = { Text(stringResource(R.string.tab_settings)) }
                )
            }
        }
    ) { padding ->
        Modifier.padding(padding).let { modifier ->
            when (tab) {
                0 -> HomeScreen(
                    state = state,
                    onEncounterChange = viewModel::onEncounterChange,
                    onScreenMinutesChange = viewModel::onScreenMinutesChange,
                    onSave = viewModel::saveEntry,
                    onGenerate = viewModel::generate,
                    modifier = modifier
                )
                1 -> PoemScreen(
                    result = state.result,
                    history = state.history,
                    isGenerating = state.isGenerating,
                    onGenerate = viewModel::generate,
                    modifier = modifier
                )
                2 -> NotesScreen(
                    notes = state.notes,
                    onAdd = viewModel::addNote,
                    onDelete = viewModel::deleteNote,
                    modifier = modifier
                )
                else -> SettingsScreen(
                    settings = state.settings,
                    onSave = viewModel::updateSettings,
                    libraryLabel = state.libraryLabel,
                    librarySize = state.librarySize,
                    downloading = state.downloading,
                    downloadProgressMB = state.downloadProgressMB,
                    fullDownloaded = state.fullDownloaded,
                    onDownloadFull = viewModel::downloadFullCatalog,
                    modifier = modifier
                )
            }
        }
    }
}
