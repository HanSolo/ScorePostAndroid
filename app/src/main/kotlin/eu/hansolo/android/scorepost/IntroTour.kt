package eu.hansolo.android.scorepost

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val STEPS: List<Pair<String, String>> = listOf(
    "1. Add your teams" to
        "In the Library (⚙ Settings), import the team logos (from Photos or Files). Sponsors, overlays and icons live there too.",
    "2. Photo, teams and score" to
        "In Quick mode, choose a photo (also RAW from your camera folder), pick the two teams in Match and type the " +
        "score. Drag the preview to move the photo, pinch to zoom.",
    "3. Set the look once" to
        "Switch to Design at the top. There you arrange the logos and texts, choose fonts and colors, and on Game Day " +
        "tap a text in the preview to style it. The look is saved for the team.",
    "4. Save and post" to
        "Tap Save. The image goes to Pictures/ScorePost, ready to post. During a game you only need Quick mode."
)

/** One page shown on the first start, and again on request. */
@Composable
fun IntroTour(onDone: () -> Unit) {
    Dialog(onDismissRequest = onDone,
           properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = false)) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().padding(24.dp)) {
                Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                       verticalArrangement = Arrangement.spacedBy(20.dp)) {
                    Text("How ScorePost works", style = MaterialTheme.typography.headlineMedium)
                    STEPS.forEach { (title: String, text: String) ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(title, style = MaterialTheme.typography.titleMedium)
                            Text(text, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Text("You can open this tour again in the Library (⚙ Settings) under About.", style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) { Text("Got it") }
            }
        }
    }
}
