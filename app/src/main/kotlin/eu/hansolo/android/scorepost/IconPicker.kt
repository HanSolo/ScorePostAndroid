package eu.hansolo.android.scorepost

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import eu.hansolo.android.scorepost.core.Box as CoreBox
import eu.hansolo.android.scorepost.core.IconArt
import eu.hansolo.android.scorepost.core.IconEntry
import eu.hansolo.android.scorepost.core.Library
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * All icons at a glance, in the groups of the iOS app, then the own ones.
 * [current] is a symbol name, "icon:<id>" or empty.
 */
@Composable
fun IconPicker(model: LibraryViewModel, library: Library, current: String, keepsColors: Boolean,
               onPick: (String) -> Unit, onKeepsColors: (Boolean) -> Unit, onClose: () -> Unit) {
    val importer: Importer = rememberImporter(arrayOf("image/*")) { uris: List<Uri>, fromPhotos: Boolean ->
        model.importIcons(uris, fromPhotos)
    }
    val own: List<IconEntry> = library.manifest.icons.orEmpty().sortedBy { it.name.lowercase() }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.padding(12.dp)) {
                TextButton(onClick = onClose) { Text("Close") }
                LazyVerticalGrid(GridCells.Adaptive(58.dp), Modifier.weight(1f),
                                 horizontalArrangement = Arrangement.spacedBy(8.dp),
                                 verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        TextButton(onClick = { onPick(""); onClose() }) { Text(if (current.isEmpty()) "No icon ✓" else "No icon") }
                    }
                    IconArt.groups.forEach { group ->
                        item(span = { GridItemSpan(maxLineSpan) }) { Text(group.title, style = MaterialTheme.typography.titleSmall) }
                        items(group.choices) { (symbol: String, label: String) ->
                            IconCell(label, symbol == current, { onPick(symbol); onClose() }) {
                                val color: Int = MaterialTheme.colorScheme.onSurface.toArgb()
                                Canvas(Modifier.size(34.dp)) {
                                    drawIntoCanvas { canvas ->
                                        PostRenderer.drawShapes(canvas.nativeCanvas, symbol,
                                                                CoreBox(0.0, 0.0, size.width.toDouble(), size.height.toDouble()), color)
                                    }
                                }
                            }
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) { Text("My icons", style = MaterialTheme.typography.titleSmall) }
                    items(own, key = { it.id }) { icon: IconEntry ->
                        val id = "icon:${icon.id}"
                        IconCell(icon.name, id.equals(current, ignoreCase = true), { onPick(id); onClose() }) {
                            OwnIcon(library.fileName(icon.file)?.let(model::logoFile), keepsColors)
                        }
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Column {
                            if (own.isEmpty()) {
                                Text("Import a PNG with a transparent background. It takes the color of the text unless you " +
                                     "keep its own colors.", style = MaterialTheme.typography.bodySmall)
                            } else {
                                Toggle("Keep the colors of my icons", keepsColors, onKeepsColors)
                            }
                            ImportMenu("Import icon...", importer)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IconCell(label: String, selected: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val back = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.size(58.dp).background(back, MaterialTheme.shapes.small).clickable(onClick = onClick)
            .semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        content()
    }
}

@Composable
private fun OwnIcon(file: File?, keepsColors: Boolean) {
    val bitmap: ImageBitmap? by produceState<ImageBitmap?>(null, file) {
        value = withContext(Dispatchers.IO) { file?.let { BitmapFactory.decodeFile(it.path)?.asImageBitmap() } }
    }
    bitmap?.let {
        Image(it, contentDescription = null, modifier = Modifier.size(40.dp),
              colorFilter = if (keepsColors) null else ColorFilter.tint(MaterialTheme.colorScheme.onSurface))
    }
}
