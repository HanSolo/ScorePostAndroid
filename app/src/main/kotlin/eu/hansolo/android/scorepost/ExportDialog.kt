package eu.hansolo.android.scorepost

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import eu.hansolo.android.scorepost.core.LeagueEntry
import eu.hansolo.android.scorepost.core.Library

/** What goes into a package. */
data class ExportChoice(val leagues: Set<String>, val overlays: Boolean, val sponsors: Boolean, val fonts: Boolean)

@Composable
fun ExportDialog(library: Library, onExport: (ExportChoice) -> Unit, onClose: () -> Unit) {
    val leagues: List<LeagueEntry> = library.manifest.leagues.sortedBy { it.sortOrder }
    var chosen: Set<String> by remember { mutableStateOf(leagues.map { it.id }.toSet()) }
    var overlays: Boolean by remember { mutableStateOf(true) }
    var sponsors: Boolean by remember { mutableStateOf(true) }
    var fonts: Boolean by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onClose,
        title            = { Text("Export") },
        text             = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Leagues", style = MaterialTheme.typography.titleSmall)
                leagues.forEach { league: LeagueEntry ->
                    Toggle(league.name, league.id in chosen) { on: Boolean ->
                        chosen = if (on) chosen + league.id else chosen - league.id
                    }
                }
                Text("With their teams and logos and all layouts: looks, text styles, positions, titles and Game Day setups.",
                     style = MaterialTheme.typography.bodySmall)
                Toggle("Overlays", overlays) { overlays = it }
                Toggle("Sponsor logos and icons", sponsors) { sponsors = it }
                Toggle("My fonts", fonts) { fonts = it }
                Text("Only fonts you imported yourself. Make sure their license allows you to copy them to your other devices.",
                     style = MaterialTheme.typography.bodySmall)
                Text("Photos, scores and the grid setting are not included.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton    = {
            TextButton(onClick = { onExport(ExportChoice(chosen, overlays, sponsors, fonts)) }, enabled = chosen.isNotEmpty()) {
                Text("Export")
            }
        },
        dismissButton    = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
