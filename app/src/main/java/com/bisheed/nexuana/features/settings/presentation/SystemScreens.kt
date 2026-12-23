@file:OptIn(ExperimentalMaterial3Api::class)

package com.bisheed.nexuana.features.settings.presentation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bisheed.nexuana.features.home.presentation.folderLabel

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val viewModel: SettingsViewModel = viewModel()
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
        if (it != null) viewModel.addFolder(it)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back") }
                },
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding)) {
            item { ListItem(headlineContent = { Text("Music folders") }) }
            items(folders.sorted(), key = { it }) { folder ->
                ListItem(
                    headlineContent = { Text(folderLabel(folder)) },
                    leadingContent = { Icon(Icons.Default.Folder, null) },
                    trailingContent = {
                        IconButton(onClick = { viewModel.removeFolder(folder) }) {
                            Icon(Icons.Default.Close, "Remove folder")
                        }
                    },
                )
            }
            item {
                ListItem(
                    modifier = Modifier.clickable { picker.launch(null) },
                    leadingContent = { Icon(Icons.Default.Add, null) },
                    headlineContent = { Text("Add folder") },
                )
            }
            item {
                ListItem(
                    modifier = Modifier.clickable(onClick = viewModel::rescan),
                    leadingContent = { Icon(Icons.Default.Refresh, null) },
                    headlineContent = { Text("Rescan library") },
                    supportingContent = message?.let { text -> { Text(text) } },
                )
            }
        }
    }
}
