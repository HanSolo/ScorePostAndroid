package eu.hansolo.android.scorepost

import androidx.compose.runtime.key
import androidx.compose.foundation.Canvas
import kotlin.math.max
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import eu.hansolo.android.scorepost.core.Orientation
import eu.hansolo.android.scorepost.core.PostComposer

private val AREA: Color = Color(0xFFFF9500)

private val Orientation.label: String
    get() = when (this) {
        Orientation.HORIZONTAL     -> "Horizontal bottom"
        Orientation.HORIZONTAL_TOP -> "Horizontal top"
        Orientation.VERTICAL_LEFT  -> "Vertical left"
        Orientation.VERTICAL_RIGHT -> "Vertical right"
    }

/** Name, format, arrangement and content box of an imported overlay. */
@Composable
fun OverlayDialog(initial: OverlayDraft, onSave: (OverlayDraft) -> Unit, onClose: () -> Unit) {
    var draft: OverlayDraft by remember(initial) { mutableStateOf(initial) }

    /** The area found in a new overlay; without one, the usual area of the format and arrangement. */
    fun area(of: OverlayDraft): List<Double> =
        if (of.opaque != null) of.detected(of.orientation).box
        else PostComposer.defaultContentBox(of.format, of.orientation)

    /** A new arrangement looks for the area again, as on iOS. */
    fun change(orientation: Orientation) {
        draft = draft.detected(orientation)
    }

    /** As on iOS: dragging inside moves the area, dragging its lower right corner resizes it. */
    fun dragBox(resize: Boolean, dx: Double, dy: Double) {
        val (x: Double, y: Double, width: Double, height: Double) = draft.box
        draft = draft.copy(box = if (resize) {
            listOf(x, y, (width + dx).coerceIn(0.08, max(0.08, 1.0 - x)), (height + dy).coerceIn(0.05, max(0.05, 1.0 - y)))
        } else {
            listOf((x + dx).coerceIn(0.0, max(0.0, 1.0 - width)), (y + dy).coerceIn(0.0, max(0.0, 1.0 - height)), width, height)
        })
    }

    AlertDialog(
        onDismissRequest = onClose,
        title            = { Text(if (initial.data == null) "Edit overlay" else "New overlay") },
        text             = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val image = remember(draft.preview) { draft.preview.asImageBitmap() }
                val resizing: BooleanArray = remember { booleanArrayOf(false, false) }
                Canvas(
                    Modifier.height(300.dp).aspectRatio(draft.format.width.toFloat() / draft.format.height)
                        .align(Alignment.CenterHorizontally).background(Color(0xFF3A4556))
                        .pointerInput(draft.format) {
                            detectDragGestures(
                                onDragStart = { start: Offset ->
                                    val box: List<Double> = draft.box
                                    val corner = Offset(((box[0] + box[2]) * size.width).toFloat(),
                                                        ((box[1] + box[3]) * size.height).toFloat())
                                    val x: Double = start.x / size.width.toDouble()
                                    val y: Double = start.y / size.height.toDouble()
                                    resizing[0] = (start - corner).getDistance() <= 28.dp.toPx()
                                    resizing[1] = resizing[0] || (x in box[0]..(box[0] + box[2]) && y in box[1]..(box[1] + box[3]))
                                },
                                onDrag = { change, amount ->
                                    if (resizing[1]) {
                                        change.consume()
                                        dragBox(resizing[0], amount.x / size.width.toDouble(), amount.y / size.height.toDouble())
                                    }
                                }
                            )
                        }
                ) {
                    drawImage(image, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
                    // Where logos and scores will land
                    val dashed = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 3.dp.toPx()))
                    PostComposer.contentOutlines(draft.format, draft.orientation, draft.box).forEach { (_, slot: List<Double>) ->
                        drawRect(color   = Color.White.copy(alpha = 0.9f),
                                 topLeft = Offset((slot[0] * size.width).toFloat(), (slot[1] * size.height).toFloat()),
                                 size    = Size((slot[2] * size.width).toFloat(), (slot[3] * size.height).toFloat()),
                                 style   = Stroke(1.5.dp.toPx(), pathEffect = dashed))
                    }
                    val box: List<Double> = draft.box
                    val topLeft = Offset((box[0] * size.width).toFloat(), (box[1] * size.height).toFloat())
                    val extent = Size((box[2] * size.width).toFloat(), (box[3] * size.height).toFloat())
                    drawRect(color = AREA.copy(alpha = 0.10f), topLeft = topLeft, size = extent)
                    drawRect(color = AREA, topLeft = topLeft, size = extent, style = Stroke(3.dp.toPx()))
                    val corner = Offset(topLeft.x + extent.width, topLeft.y + extent.height)
                    drawCircle(Color.White, 11.dp.toPx(), corner)
                    drawCircle(AREA, 9.dp.toPx(), corner)
                }
                OutlinedTextField(value = draft.name, onValueChange = { draft = draft.copy(name = it) }, label = { Text("Name") },
                                  singleLine = true, keyboardOptions = KeyboardOptions(autoCorrectEnabled = false))
                // The format follows from the size of the image
                Text("Format: ${draft.format.label}")
                Choice(draft.orientation.label, Orientation.entries.map { it.key to it.label }) { key: String ->
                    Orientation.of(key)?.let { change(it) }
                }
                Text("Logos and scores are placed inside the orange box. Drag the box to move it, drag the dot to resize " +
                     "it. Dashed outlines show where the logos and scores will land.")
                TextButton(onClick = { draft = draft.copy(box = area(draft)) }) { Text("Detect box") }
            }
        },
        confirmButton    = {
            TextButton(onClick = { onSave(draft.copy(name = draft.name.trim())) }, enabled = draft.name.isNotBlank()) { Text("Save") }
        },
        dismissButton    = { TextButton(onClick = onClose) { Text("Cancel") } }
    )
}
