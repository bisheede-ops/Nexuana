package com.bisheed.nexuana.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bisheed.nexuana.core.permissions.AudioPermissionManager
import com.bisheed.nexuana.ui.viewmodel.SetupViewModel

@Composable
fun PermissionScreen(onGranted: () -> Unit) {
    val context = LocalContext.current
    var denied by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) onGranted() else denied = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(32.dp)
            .testTag("permission_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("Welcome to Nexuana", style = MaterialTheme.typography.headlineMedium)
        Text("Nexuana needs access to the audio files on this phone.", textAlign = TextAlign.Center)
        Button(onClick = { launcher.launch(AudioPermissionManager.permission) }) {
            Text("Allow access")
        }
        if (denied) {
            TextButton(onClick = { context.startActivity(AudioPermissionManager.appSettingsIntent(context)) }) {
                Text("Open app settings")
            }
        }
    }
}

/** Shows a folder key such as "primary:Music/" in readable form. */
fun folderLabel(key: String): String {
    val volume = key.substringBefore(':')
    val path = key.substringAfter(':').trimEnd('/').ifEmpty { "(all)" }
    return if (volume == "primary") path else "SD card: $path"
}

@Composable
fun FolderScreen(viewModel: SetupViewModel) {
    val folders by viewModel.folders.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) {
        if (it != null) viewModel.addFolder(it)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp)
            .testTag("folder_screen"),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Choose your music folders", style = MaterialTheme.typography.headlineSmall)
        Text("Nexuana scans these folders, including subfolders, for MP3 and OPUS files.")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        LazyColumn(Modifier.weight(1f)) {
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
        }
        OutlinedButton(onClick = { picker.launch(null) }, modifier = Modifier.fillMaxWidth()) {
            Text("Add folder")
        }
        Button(
            onClick = viewModel::finish,
            enabled = folders.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text("Continue")
        }
    }
}
