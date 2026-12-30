package eu.hansolo.android.scorepost

import android.content.Context
import android.graphics.Typeface
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.hansolo.android.scorepost.core.FontName
import eu.hansolo.android.scorepost.core.Library
import java.io.File

internal data class ListedFont(val label: String, val family: FontFamily?)

/** The fonts of the library screen, each shown in its own face. */
internal data class FontList(val builtIn: List<ListedFont> = emptyList(), val own: Map<String, ListedFont> = emptyMap(),
                             val licenses: String = "") {
    companion object {
        /** Reads files; call off the main thread. A file that cannot be read is listed without a preview. */
        fun load(context: Context, library: Library?, file: (String) -> File): FontList {
            val builtIn: List<ListedFont> = context.assets.list("fonts").orEmpty().filter { it.endsWith(".ttf") }.sorted()
                .map { name: String ->
                    val data: ByteArray = context.assets.open("fonts/$name").use { it.readBytes() }
                    ListedFont(FontName.postScript(data) ?: name.removeSuffix(".ttf"),
                               FontFamily(Typeface.createFromAsset(context.assets, "fonts/$name")))
                }
            val own: Map<String, ListedFont> = library?.manifest?.fonts.orEmpty().associate { entry ->
                val stored: File? = library?.fileName(entry.file)?.let(file)?.takeIf { it.isFile }
                val face: Typeface? = stored?.let { runCatching { Typeface.createFromFile(it) }.getOrNull() }
                val name: String? = stored?.let { runCatching { FontName.postScript(it.readBytes()) }.getOrNull() }
                entry.fileName to ListedFont(name ?: entry.fileName, face?.let { FontFamily(it) })
            }
            val licenses: String = runCatching {
                context.assets.open("fonts/FontLicenses.txt").bufferedReader().use { it.readText() }
            }.getOrDefault("")
            return FontList(builtIn, own, licenses)
        }
    }
}

@Composable
internal fun FontPreview(font: ListedFont) {
    Text(font.label, Modifier.padding(vertical = 8.dp), fontFamily = font.family, fontSize = 22.sp)
}
