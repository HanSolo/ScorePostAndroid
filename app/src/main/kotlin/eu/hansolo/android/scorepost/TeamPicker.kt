package eu.hansolo.android.scorepost

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import eu.hansolo.android.scorepost.core.Library
import eu.hansolo.android.scorepost.core.TeamEntry
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A button that opens the teams of the league, searchable by name and city. */
@Composable
internal fun TeamChoice(title: String, teams: List<TeamEntry>, model: LibraryViewModel, library: Library,
                        onChoose: (String?) -> Unit) {
    var open: Boolean by remember { mutableStateOf(false) }
    var search: String by remember { mutableStateOf("") }
    OutlinedButton(onClick = { search = ""; open = true }) { Text(title, maxLines = 1) }
    if (!open) return
    val found: List<TeamEntry> = teams.filter {
        search.isEmpty() || it.name.contains(search, ignoreCase = true) || it.city.contains(search, ignoreCase = true)
    }
    fun choose(id: String?) {
        onChoose(id)
        open = false
    }
    Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { open = false }) { Text("Cancel") }
                OutlinedTextField(value = search, onValueChange = { search = it }, label = { Text("Search") }, singleLine = true,
                                  keyboardOptions = KeyboardOptions(autoCorrectEnabled = false), modifier = Modifier.fillMaxWidth())
                if (teams.isEmpty()) Text("No teams yet. Import logos or add a team in the Library (⚙ Settings).")
                LazyColumn(Modifier.weight(1f)) {
                    item { TextButton(onClick = { choose(null) }) { Text("No team") } }
                    items(found, key = { it.id }) { team: TeamEntry ->
                        Row(Modifier.fillMaxWidth().clickable { choose(team.id) }.heightIn(min = 56.dp).padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            val file: File? = library.fileName(team.logo)?.let(model::logoFile)
                            val logo: ImageBitmap? by produceState<ImageBitmap?>(null, file) {
                                value = withContext(Dispatchers.IO) { file?.let { BitmapFactory.decodeFile(it.path)?.asImageBitmap() } }
                            }
                            Box(Modifier.size(40.dp)) { logo?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) } }
                            Column {
                                Text(team.name, style = MaterialTheme.typography.titleMedium)
                                Text(team.city, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
