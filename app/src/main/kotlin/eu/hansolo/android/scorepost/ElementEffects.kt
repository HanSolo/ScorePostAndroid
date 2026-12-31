package eu.hansolo.android.scorepost

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import eu.hansolo.android.scorepost.core.Align
import eu.hansolo.android.scorepost.core.Effects
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.serialization.json.JsonPrimitive

/* Placement and effects that every text, logo, sponsor and score share. [set] stores one field; null removes it. */

private fun rounded(value: Double): JsonPrimitive = JsonPrimitive((value * 100).roundToInt() / 100.0)

/** Alignment, wrapping and box width (texts only) and the free rotation. */
@Composable
internal fun LayoutControls(fx: Effects, text: Boolean, wrappable: Boolean, set: (String, JsonPrimitive?) -> Unit) {
    if (text) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Align.LEFT to "Left", Align.CENTER to "Center", Align.RIGHT to "Right").forEach { (way: Align, label: String) ->
                FilterChip(selected = fx.align == way, label = { Text(label) },
                           onClick = { set("align", way.takeIf { it != Align.CENTER }?.let { JsonPrimitive(it.key) }) })
            }
        }
        if (wrappable) Toggle("Wrap into lines", fx.wrap) { set("wrap", if (it) JsonPrimitive(true) else null) }
        if ((wrappable && fx.wrap) || fx.align != Align.CENTER) {
            SizeSetting("Box width", fx.boxWidth ?: 1.0, 0.2f..2.0f, 1.0) { value: Double ->
                set("boxWidth", if (abs(value - 1.0) < 0.005) null else rounded(value))
            }
        }
    }
    AngleSetting("Tilt", fx.angle) { value: Double -> set("angle", if (abs(value) < 0.5) null else JsonPrimitive(value)) }
}

@Composable
internal fun GlowControls(fx: Effects, set: (String, JsonPrimitive?) -> Unit) {
    val glow: String? = fx.glowHex
    Toggle("Glow", glow != null) { on: Boolean -> set("glowHex", if (on) JsonPrimitive("#FFFFFF") else null) }
    if (glow != null) {
        ColorSetting("Glow color", glow, "White") { set("glowHex", JsonPrimitive(it ?: "#FFFFFF")) }
        SizeSetting("Glow size", fx.glowSize ?: 1.0, 0.3f..2.0f, 1.0) { set("glowSize", rounded(it)) }
        SizeSetting("Spread", fx.glowSpread ?: 1.0, 0.2f..2.0f, 1.0) { set("glowSpread", rounded(it)) }
        SizeSetting("Strength", fx.glowOpacity ?: 0.6, 0.1f..1.0f, 0.6) { set("glowOpacity", rounded(it)) }
    }
}

@Composable
internal fun GradientControls(fx: Effects, set: (String, JsonPrimitive?) -> Unit) {
    val gradient: Double? = fx.gradient
    Toggle("Gradient", gradient != null) { on: Boolean -> set("gradient", if (on) JsonPrimitive(0.4) else null) }
    if (gradient != null) SizeSetting("Gradient strength", gradient, 0.1f..0.8f, 0.4) { set("gradient", rounded(it)) }
}

/** The border along the shape of a logo or sponsor. */
@Composable
internal fun ImageBorderControls(on: Boolean, color: String?, width: Double?, set: (String, JsonPrimitive?) -> Unit) {
    Toggle("Border", on) { value: Boolean -> set("border", if (value) JsonPrimitive(true) else null) }
    if (on) {
        ColorSetting("Border color", color, "White") { value: String? -> set("strokeHex", value?.let { JsonPrimitive(it) }) }
        SizeSetting("Border width", width ?: 1.0, 0.2f..4.0f, 1.0) { value: Double ->
            set("borderWidth", if (abs(value - 1.0) < 0.005) null else rounded(value))
        }
    }
}
