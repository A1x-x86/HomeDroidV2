package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.InsertDriveFile
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.FileRoot
import com.example.data.SharedFileItem
import com.example.storage.LocalStorageManager
import com.example.ui.HomeDroidUiState
import com.example.ui.TextEditorState
import com.example.ui.theme.MonoFontFamily
import java.io.File
import java.net.URLEncoder

@Composable
fun FilesScreen(
  uiState: HomeDroidUiState,
  onSelectRoot: (FileRoot) -> Unit,
  onOpenDir: (String) -> Unit,
  onGoUp: () -> Unit,
  onImportUri: (android.net.Uri) -> Unit,
  onCreateFolder: (String) -> Unit,
  onCreateTextFile: (String, String) -> Unit,
  onDeleteItem: (SharedFileItem) -> Unit,
  onOpenEditor: (SharedFileItem) -> Unit,
  onSaveEditor: (String) -> Unit,
  onCloseEditor: () -> Unit,
  resolveActualFile: (String) -> File?,
  onShowToast: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val port = if (uiState.server.isRunning) uiState.server.port else uiState.configuredPort

  val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) onImportUri(uri)
  }

  var showNewFolder by remember { mutableStateOf(false) }
  var showNewFile by remember { mutableStateOf(false) }

  if (uiState.editorState != null) {
    FileTextEditorView(
      state = uiState.editorState,
      onSave = onSaveEditor,
      onClose = onCloseEditor,
    )
    return
  }

  if (uiState.currentDir.isNotEmpty()) {
    BackHandler { onGoUp() }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .widthIn(max = 680.dp)
        .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
      // Root Selector Chips
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FileRoot.entries.forEach { root ->
          FilterChip(
            selected = uiState.fileRoot == root,
            onClick = { onSelectRoot(root) },
            label = { Text(root.label) },
            modifier = Modifier.testTag("file_root_${root.folderName}"),
          )
        }
      }

      Spacer(Modifier.height(8.dp))

      // Breadcrumb + Actions
      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          if (uiState.currentDir.isNotEmpty()) {
            IconButton(onClick = onGoUp) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
            }
          }
          Text(
            text = "/${uiState.fileRoot.folderName}${if (uiState.currentDir.isNotEmpty()) "/${uiState.currentDir}" else ""}",
            style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
              .weight(1f)
              .padding(horizontal = if (uiState.currentDir.isEmpty()) 10.dp else 2.dp),
          )
          IconButton(
            onClick = { showNewFolder = true },
            modifier = Modifier.testTag("new_folder_button"),
          ) {
            Icon(Icons.Filled.CreateNewFolder, contentDescription = stringResource(R.string.cd_new_folder))
          }
          IconButton(
            onClick = { showNewFile = true },
            modifier = Modifier.testTag("new_file_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = stringResource(R.string.cd_new_file))
          }
          IconButton(
            onClick = { docPicker.launch(arrayOf("*/*")) },
            modifier = Modifier.testTag("import_file_button"),
          ) {
            Icon(
              Icons.Filled.UploadFile,
              contentDescription = stringResource(R.string.cd_import_file),
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }

      Spacer(Modifier.height(10.dp))

      if (uiState.files.isEmpty()) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .weight(1f),
          contentAlignment = Alignment.Center,
        ) {
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
              imageVector = Icons.Filled.Folder,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
              modifier = Modifier.size(48.dp),
            )
            Spacer(Modifier.height(8.dp))
            Text(
              text = "Folder is empty",
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(4.dp))
            Text(
              text = "Tap the upload icon to import files without broad permissions",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
            )
          }
        }
      } else {
        LazyColumn(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(8.dp),
          contentPadding = PaddingValues(bottom = 16.dp),
        ) {
          items(uiState.files, key = { it.relativePath }) { item ->
            FileRowCard(
              item = item,
              onClick = {
                if (item.isDirectory) onOpenDir(item.relativePath)
                else if (item.isTextEditable) onOpenEditor(item)
                else onShowToast("Share or download via http://${uiState.vitals.ipAddress}:$port${uiState.fileRoot.urlPrefix}/${item.relativePath}")
              },
              onCopyUrl = {
                val encoded = item.relativePath.split("/").joinToString("/") { URLEncoder.encode(it, "UTF-8").replace("+", "%20") }
                val url = "http://${uiState.vitals.ipAddress}:$port${uiState.fileRoot.urlPrefix}/$encoded"
                clipboard.setText(AnnotatedString(url))
                onShowToast("Copied LAN URL")
              },
              onShare = {
                val file = resolveActualFile(item.relativePath)
                if (file != null && file.exists() && file.isFile) {
                  runCatching {
                    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    val send = Intent(Intent.ACTION_SEND).apply {
                      type = LocalStorageManager.mimeTypeFor(file.name)
                      putExtra(Intent.EXTRA_STREAM, uri)
                      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(send, "Share ${item.name}"))
                  }.onFailure {
                    onShowToast("Could not share file")
                  }
                }
              },
              onDelete = { onDeleteItem(item) },
            )
          }
        }
      }
    }
  }

  if (showNewFolder) {
    var name by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { showNewFolder = false },
      title = { Text("Create Folder") },
      text = {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("Folder name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(onClick = {
          if (name.isNotBlank()) {
            onCreateFolder(name)
            showNewFolder = false
          }
        }) { Text("Create") }
      },
      dismissButton = { TextButton(onClick = { showNewFolder = false }) { Text("Cancel") } },
    )
  }

  if (showNewFile) {
    val defaultName = if (uiState.fileRoot == FileRoot.WWW) "page.html" else "note.txt"
    var name by remember { mutableStateOf(defaultName) }
    AlertDialog(
      onDismissRequest = { showNewFile = false },
      title = { Text("Create Text / HTML File") },
      text = {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("File name") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(onClick = {
          if (name.isNotBlank()) {
            val initial = if (name.endsWith(".html", ignoreCase = true)) {
              "<!DOCTYPE html>\n<html><body><h1>Hello from Homedroid</h1></body></html>"
            } else ""
            onCreateTextFile(name, initial)
            showNewFile = false
          }
        }) { Text("Create & Edit") }
      },
      dismissButton = { TextButton(onClick = { showNewFile = false }) { Text("Cancel") } },
    )
  }
}

@Composable
private fun FileRowCard(
  item: SharedFileItem,
  onClick: () -> Unit,
  onCopyUrl: () -> Unit,
  onShare: () -> Unit,
  onDelete: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(15.dp))
      .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(15.dp))
      .clickable(onClick = onClick),
    shape = RoundedCornerShape(15.dp),
    color = MaterialTheme.colorScheme.surface,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(38.dp)
          .clip(RoundedCornerShape(11.dp))
          .background(
            if (item.isDirectory) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant
          ),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = when {
            item.isDirectory -> Icons.Filled.Folder
            item.isTextEditable -> Icons.Filled.Description
            else -> Icons.AutoMirrored.Filled.InsertDriveFile
          },
          contentDescription = null,
          tint = if (item.isDirectory) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = item.name,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (item.isDirectory) "${item.sizeBytes} items" else LocalStorageManager.formatBytes(item.sizeBytes),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      if (!item.isDirectory) {
        IconButton(onClick = onCopyUrl) {
          Icon(
            imageVector = Icons.Filled.ContentCopy,
            contentDescription = stringResource(R.string.cd_copy_url),
            modifier = Modifier.size(18.dp),
          )
        }
        IconButton(onClick = onShare) {
          Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = stringResource(R.string.cd_download),
            modifier = Modifier.size(18.dp),
          )
        }
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Filled.DeleteOutline,
          contentDescription = stringResource(R.string.cd_delete),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

@Composable
private fun FileTextEditorView(
  state: TextEditorState,
  onSave: (String) -> Unit,
  onClose: () -> Unit,
) {
  BackHandler { onClose() }
  var content by remember(state.relativePath) { mutableStateOf(state.content) }

  Column(
    modifier = Modifier
      .fillMaxSize()
      .padding(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
        IconButton(onClick = onClose) {
          Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.cd_back))
        }
        Column {
          Text(
            text = state.fileName,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = "/${state.root.folderName}/${state.relativePath}",
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      Spacer(Modifier.width(8.dp))
      Button(
        onClick = { onSave(content) },
        modifier = Modifier.testTag("save_editor_button"),
      ) {
        Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text("Save")
      }
    }

    Spacer(Modifier.height(10.dp))

    OutlinedTextField(
      value = content,
      onValueChange = { content = it },
      modifier = Modifier
        .fillMaxWidth()
        .weight(1f)
        .testTag("file_editor_input"),
      textStyle = TextStyle(fontFamily = MonoFontFamily, fontSize = 13.sp, lineHeight = 19.sp),
      shape = RoundedCornerShape(16.dp),
    )

    Spacer(Modifier.height(8.dp))
    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
      OutlinedButton(onClick = onClose) { Text("Close") }
    }
  }
}
