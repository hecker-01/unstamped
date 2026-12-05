package com.unstamped.app.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.provider.Settings
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import com.unstamped.app.Filter
import com.unstamped.app.MediaItem
import com.unstamped.app.MediaKind
import com.unstamped.app.Phase
import com.unstamped.app.UnstampedViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val PERMISSIONS = arrayOf(
    Manifest.permission.READ_MEDIA_IMAGES,
    Manifest.permission.READ_MEDIA_VIDEO,
    Manifest.permission.ACCESS_MEDIA_LOCATION,
)

private enum class Access { None, Partial, Full }

@Composable
fun UnstampedApp(vm: UnstampedViewModel, resumeTick: Int) {
    val context = LocalContext.current
    fun current(): Access {
        val granted = PERMISSIONS.count {
            context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
        }
        return when (granted) {
            0 -> Access.None
            PERMISSIONS.size -> Access.Full
            else -> Access.Partial
        }
    }
    var access by remember(resumeTick) { mutableStateOf(current()) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { access = current() }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface, contentColor = MaterialTheme.colorScheme.onSurface) {
      Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        if (access != Access.Full) {
            PermissionScreen(
                partial = access == Access.Partial,
                onRequest = { permissionLauncher.launch(PERMISSIONS) },
                onSettings = {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                },
            )
        } else {
            vm.startIfIdle()
            val state by vm.state.collectAsState()
            when (state.phase) {
                Phase.Idle -> ProgressScreen("Looking for folders")
                Phase.Folders -> FolderScreen(vm)
                Phase.Scanning -> ProgressScreen("Scanned ${state.scannedCount} files")
                Phase.Moving -> ProgressScreen("Moving files")
                Phase.Preview -> PreviewScreen(vm)
                Phase.Result -> ResultScreen(vm)
            }
        }
    }
      }
}

@Composable
private fun PermissionScreen(partial: Boolean, onRequest: () -> Unit, onSettings: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Unstamped needs access to your photos and videos to find files that have no metadata.",
            style = MaterialTheme.typography.bodyLarge,
        )
        if (partial) {
            Text(
                "Partial access is not enough. Allow access to all photos and videos, including location data.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 16.dp),
            )
        }
        Button(onClick = onRequest, modifier = Modifier.padding(top = 24.dp)) { Text("Grant access") }
        if (partial) {
            OutlinedButton(onClick = onSettings, modifier = Modifier.padding(top = 8.dp)) { Text("Open settings") }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProgressScreen(label: String) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LoadingIndicator()
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 16.dp))
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PreviewScreen(vm: UnstampedViewModel) {
    val state by vm.state.collectAsState()
    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result -> vm.onConsent(result.resultCode == android.app.Activity.RESULT_OK) }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                "${state.items.size} without metadata, ${state.skipped} skipped",
                style = MaterialTheme.typography.titleMedium,
            )
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = vm::selectAll) { Text("Select all") }
                OutlinedButton(onClick = vm::clear) { Text("Clear") }
            }
            ButtonGroup(
                overflowIndicator = { menuState -> ButtonGroupDefaults.OverflowIndicator(menuState) },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Filter.entries.forEach { f ->
                    toggleableItem(
                        checked = state.filter == f,
                        label = f.name,
                        onCheckedChange = { vm.setFilter(f) },
                    )
                }
            }
        }
        if (state.visible.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("Nothing matches. Every file here has metadata.", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(110.dp),
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(state.visible, key = { it.key }) { item ->
                    Thumbnail(item, checked = item.key in state.selected, onToggle = { vm.toggle(item) })
                }
            }
        }
        val n = state.selectedVisible.size
        Button(
            onClick = {
                vm.prepareMove()?.let { consentLauncher.launch(IntentSenderRequest.Builder(it).build()) }
            },
            enabled = n > 0,
            modifier = Modifier.fillMaxWidth().padding(16.dp),
        ) { Text("Move $n to ${state.destinationName}") }
    }
}

@Composable
private fun Thumbnail(item: MediaItem, checked: Boolean, onToggle: () -> Unit) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(null, item.key) {
        value = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.loadThumbnail(item.uri, Size(256, 256), null).asImageBitmap()
            } catch (e: Exception) {
                null
            }
        }
    }
    Box(Modifier.aspectRatio(1f).background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onToggle)) {
        bitmap?.let {
            Image(it, item.name, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
        if (item.kind == MediaKind.Video) {
            Icon(
                Icons.Rounded.Videocam,
                contentDescription = "Video",
                tint = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.align(Alignment.BottomStart).padding(6.dp).size(20.dp),
            )
        }
        Checkbox(checked = checked, onCheckedChange = { onToggle() }, modifier = Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun FolderScreen(vm: UnstampedViewModel) {
    val state by vm.state.collectAsState()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Choose a camera folder", style = MaterialTheme.typography.headlineSmall)
        Text(
            "Unstamped scans only the folder you pick.",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
        )
        if (state.folders.isEmpty()) {
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No photos or videos found in DCIM.", style = MaterialTheme.typography.bodyLarge)
            }
        } else {
            LazyColumn(Modifier.weight(1f)) {
                items(state.folders, key = { it.path }) { folder ->
                    Row(
                        Modifier.fillMaxWidth().clickable { vm.selectFolder(folder.path) }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = folder.path == state.folder, onClick = { vm.selectFolder(folder.path) })
                        Column(Modifier.padding(start = 8.dp)) {
                            Text("/${folder.path}", style = MaterialTheme.typography.bodyLarge)
                            Text(if (folder.count == 1) "1 file" else "${folder.count} files", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }
        Text("Move files to", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
        Text(
            "Photos and videos go to DCIM/${state.destinationName}.",
            style = MaterialTheme.typography.bodySmall,
        )
        OutlinedTextField(
            value = state.destination,
            onValueChange = vm::setDestination,
            label = { Text("Folder name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
        val names = state.folders.map { it.path.removePrefix("DCIM/").trimEnd('/') }.filter { '/' !in it }
        if (names.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                items(names, key = { it }) { name ->
                    SuggestionChip(onClick = { vm.setDestination(name) }, label = { Text(name) })
                }
            }
        }
        Button(
            onClick = vm::scan,
            enabled = state.folder != null,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        ) { Text("Scan this folder") }
    }
}

@Composable
private fun ResultScreen(vm: UnstampedViewModel) {
    val state by vm.state.collectAsState()
    val failedOutcomes = state.outcomes.filter { !it.success }
    val movedOutcomes = state.outcomes.filter { it.success }
    val allGood = state.failed == 0
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(
            Modifier.fillMaxWidth().padding(top = 24.dp, bottom = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                color = if (allGood) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
                contentColor = if (allGood) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer,
            ) {
                Icon(
                    if (allGood) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                    contentDescription = null,
                    modifier = Modifier.padding(20.dp).size(48.dp),
                )
            }
            Text(
                if (allGood) "All done" else "Done with problems",
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(top = 16.dp),
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Folder, null, Modifier.size(18.dp))
                    Text(
                        "DCIM/${state.destinationName}",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard(
                "Moved", state.moved, Icons.Rounded.Check,
                MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer,
                Modifier.weight(1f),
            )
            StatCard(
                "Failed", state.failed, Icons.Rounded.Close,
                if (state.failed > 0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                if (state.failed > 0) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                Modifier.weight(1f),
            )
        }
        Surface(
            modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
        ) {
            LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
                if (failedOutcomes.isNotEmpty()) {
                    item { SectionTitle("Failed", MaterialTheme.colorScheme.error) }
                    items(failedOutcomes, key = { "f" + it.item.key }) { FileRow(it.item, false) }
                }
                if (movedOutcomes.isNotEmpty()) {
                    item { SectionTitle("Moved", MaterialTheme.colorScheme.primary) }
                    items(movedOutcomes, key = { "m" + it.item.key }) { FileRow(it.item, true) }
                }
            }
        }
        Button(
            onClick = vm::loadFolders,
            modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp).height(56.dp),
        ) {
            Icon(Icons.Rounded.Refresh, null, Modifier.size(20.dp))
            Text("Scan again", modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun SectionTitle(text: String, color: androidx.compose.ui.graphics.Color) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = color,
        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
    )
}

@Composable
private fun StatCard(
    label: String,
    value: Int,
    icon: ImageVector,
    container: androidx.compose.ui.graphics.Color,
    content: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
) {
    Surface(modifier, shape = MaterialTheme.shapes.extraLarge, color = container, contentColor = content) {
        Column(Modifier.padding(20.dp)) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            Text(value.toString(), style = MaterialTheme.typography.displayMedium)
            Text(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun FileRow(item: MediaItem, ok: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            (if (item.kind == MediaKind.Image) Icons.Rounded.Image else Icons.Rounded.Videocam),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(22.dp),
        )
        Text(
            item.name,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
        )
        Icon(
            (if (ok) Icons.Rounded.Check else Icons.Rounded.Close),
            contentDescription = if (ok) "Moved" else "Failed",
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
        )
    }
}
