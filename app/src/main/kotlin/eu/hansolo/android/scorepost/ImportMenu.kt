package eu.hansolo.android.scorepost

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/** The two places pictures come from. Both allow several at once. */
internal class Importer(val fromPhotos: () -> Unit, val fromFiles: () -> Unit)

/** [onImport] gets the chosen files and whether they come from the gallery, where names say nothing. */
@Composable
internal fun rememberImporter(types: Array<String>, onImport: (List<Uri>, Boolean) -> Unit): Importer {
    val photos = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) onImport(uris, true)
    }
    val files = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isNotEmpty()) onImport(uris, false)
    }
    return Importer(
        fromPhotos = { photos.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        fromFiles  = { files.launch(types) }
    )
}

/** A button that asks where to import from, with room for [more] entries. */
@Composable
internal fun ImportMenu(label: String, importer: Importer, more: List<Pair<String, () -> Unit>> = emptyList()) {
    var open: Boolean by remember { mutableStateOf(false) }
    Box {
        TextButton(onClick = { open = true }) { Text(label) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            (listOf("From Photos" to importer.fromPhotos, "From Files" to importer.fromFiles) + more)
                .forEach { (entry: String, action: () -> Unit) ->
                    DropdownMenuItem(text = { Text(entry) }, onClick = { open = false; action() })
                }
        }
    }
}
