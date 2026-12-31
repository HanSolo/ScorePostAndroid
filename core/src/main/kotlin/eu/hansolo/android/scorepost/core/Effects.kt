package eu.hansolo.android.scorepost.core

import java.util.Base64
import kotlin.math.max
import kotlin.math.min
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/*
 * What every element of a post can have since iOS "branch work" steps 1 to 8: free rotation, glow, gradient,
 * alignment, a text box that wraps into lines and, for logos and sponsors, a border along their shape.
 */

/** Where a text sits in its frame. */
enum class Align(val key: String) {
    LEFT("left"), CENTER("center"), RIGHT("right");

    companion object {
        fun of(key: String?): Align = entries.find { it.key == key } ?: CENTER
    }
}

data class Effects(
    val angle       : Double  = 0.0,
    val glowHex     : String? = null,
    val glowSize    : Double? = null,
    val glowSpread  : Double? = null,
    val glowOpacity : Double? = null,
    val gradient    : Double? = null,
    val align       : Align   = Align.CENTER,
    val wrap        : Boolean = false,
    val boxWidth    : Double? = null
) {
    /** [radius] is the glow radius at size 100 %, in canvas pixels. */
    fun glow(radius: Double): DrawItem.Glow? = glowHex?.let { hex: String ->
        DrawItem.Glow(hex, radius * (glowSize ?: 1.0), (glowSpread ?: 1.0).coerceIn(0.2, 2.0), (glowOpacity ?: 0.6).coerceIn(0.05, 1.0))
    }

    companion object {
        internal fun of(node: Node): Effects = Effects(
            node.double("angle") ?: 0.0, node.string("glowHex"), node.double("glowSize"), node.double("glowSpread"),
            node.double("glowOpacity"), node.double("gradient"), Align.of(node.string("align")), node.bool("wrap") == true,
            node.double("boxWidth")
        )

        internal fun of(item: ItemStyle): Effects = Effects(
            item.angle, item.glowHex, item.glowSize, item.glowSpread, item.glowOpacity, item.gradient,
            Align.of(item.align), item.wrap, item.boxWidth
        )
    }
}

/** Glow and gradient on the items of one text; [size] is its font size. */
internal fun List<DrawItem>.styledWith(fx: Effects, size: Double): List<DrawItem> {
    val glow: DrawItem.Glow? = fx.glow(size * 0.07)
    return map { item: DrawItem ->
        when (item) {
            is DrawItem.Label -> item.copy(
                glow  = glow,
                shade = fx.gradient?.takeIf { !item.hollow }?.let { DrawItem.Shade.of(item.color, it) }
            )
            is DrawItem.Plate  -> item.copy(glow = glow)
            is DrawItem.Icon   -> item.copy(glow = glow)
            is DrawItem.Turned -> item.copy(items = item.items.styledWith(fx, size))
            else               -> item
        }
    }
}

/** Rotates everything of one element around the center of its frame. */
internal fun List<DrawItem>.tilted(frame: Box, degrees: Double): List<DrawItem> =
    if (degrees == 0.0 || isEmpty()) this else listOf(DrawItem.Tilted(frame.midX, frame.midY, degrees, this))

/** Every item, also those inside a rotated group. */
fun DrawItem.flattened(): List<DrawItem> = when (this) {
    is DrawItem.Turned -> items.flatMap { it.flattened() }
    is DrawItem.Tilted -> items.flatMap { it.flattened() }
    else               -> listOf(this)
}

/** The lines of a text in a box of [width]; new lines in the text always start a new line. */
internal fun wrapLines(text: String, font: String, size: Double, tracking: Double, width: Double,
                       measurer: TextMeasurer): List<String> {
    fun wide(line: String): Double = measurer.width(line, font, size) + tracking * size * line.length
    val result: MutableList<String> = mutableListOf()
    for (paragraph: String in text.split("\n")) {
        var line = ""
        for (word: String in paragraph.split(" ").filter { it.isNotEmpty() }) {
            val joined: String = if (line.isEmpty()) word else "$line $word"
            if (wide(joined) <= width) {
                line = joined
                continue
            }
            if (line.isNotEmpty()) result.add(line)
            line = word
            // A word wider than the box is broken between letters
            while (line.length > 1 && wide(line) > width) {
                var cut: Int = line.length - 1
                while (cut > 1 && wide(line.substring(0, cut)) > width) cut--
                result.add(line.substring(0, cut))
                line = line.substring(cut)
            }
        }
        result.add(line)
    }
    return result.ifEmpty { listOf("") }
}

/** A frame after the box width and the wrapping of a text; [lines] is null for a text in one line. */
internal data class Framed(val box: Box, val fontScale: Double, val lines: List<String>?)

/** The frame stays centered on the same point. Not for texts turned by quarters. */
internal fun framed(slot: Slot, fx: Effects, canWrap: Boolean, text: String, font: String, tracking: Double,
                    format: CanvasFormat, measurer: TextMeasurer): Framed {
    if (fx.boxWidth == null && !fx.wrap) return Framed(slot.box, slot.fontScale, null)
    var box: Box = slot.box
    var scale: Double = slot.fontScale
    val factor: Double = (fx.boxWidth ?: 1.0).coerceIn(0.2, 3.0)
    val width: Double = max(min(box.width * factor, 2 * min(box.midX, format.width - box.midX)), 0.05 * format.width)
    var lines: List<String>? = null
    if (fx.wrap && canWrap) {
        val size: Double = box.height * scale
        val wrapped: List<String> = wrapLines(text, font, size, tracking, width, measurer)
        val height: Double = max(wrapped.size * measurer.lineHeight(font, size), 1.0)
        box = Box(box.x, box.midY - height / 2, box.width, height)
        scale = size / height
        lines = wrapped
    }
    return Framed(Box(box.midX - width / 2, box.y, width, box.height), scale, lines)
}

/* ---------------------------------------------------------------- scores of older versions */

/**
 * Before iOS step 5 (Android before 0.46) color, box color, filled or outlined, glow and gradient of a score were
 * fields of the text style. They now belong to the part style of that score. Returns null if there is nothing to move.
 */
internal fun migratedScoreStyles(text: JsonObject): JsonObject? {
    val old: List<String> = listOf("home", "away").flatMap { side: String ->
        listOf("ScoreFillHex", "ScoreBoxHex", "ScoreOutlined", "ScoreGlowHex", "ScoreGradient").map { "$side$it" }
    } + listOf("scoreGlowSize", "scoreGlowSpread", "scoreGlowOpacity", "scoreGradientAmount")
    val parts: MutableMap<String, JsonElement> = (text["parts"] as? JsonObject).orEmpty().toMutableMap()
    val android: Boolean = listOf("homeScore", "awayScore").any { (parts[it] as? JsonObject)?.containsKey("gradientAmount") == true }
    if (old.none { it in text } && !android) return null
    val node = Node(text)
    for (side: String in listOf("home", "away")) {
        val key = "${side}Score"
        val part: MutableMap<String, JsonElement> = (parts[key] as? JsonObject).orEmpty().toMutableMap()
        fun take(field: String, value: JsonElement?) { if (value != null && field !in part) part[field] = value }
        take("fillHex", text["${side}ScoreFillHex"])
        take("boxHex", text["${side}ScoreBoxHex"])
        if (node.bool("${side}ScoreOutlined") == true) take("outlined", JsonPrimitive(true))
        text["${side}ScoreGlowHex"]?.let { hex: JsonElement ->
            take("glowHex", hex)
            take("glowSize", text["scoreGlowSize"])
            take("glowSpread", text["scoreGlowSpread"])
            take("glowOpacity", text["scoreGlowOpacity"])
        }
        // Android 0.44 kept an own gradient amount with the score
        val amount: JsonElement? = part.remove("gradientAmount")
        if (node.bool("${side}ScoreGradient") == true) take("gradient", amount ?: text["scoreGradientAmount"] ?: JsonPrimitive(0.4))
        if (part.isNotEmpty()) parts[key] = JsonObject(part)
    }
    val result: MutableMap<String, JsonElement> = text.filterKeys { it !in old }.toMutableMap()
    if (parts.isEmpty()) result.remove("parts") else result["parts"] = JsonObject(parts)
    return JsonObject(result)
}

/** A look with the score styles at their new place. */
internal fun migratedLook(look: JsonObject): JsonObject {
    val text: JsonObject = look["text"] as? JsonObject ?: return look
    val moved: JsonObject = migratedScoreStyles(text) ?: return look
    return JsonObject(look + ("text" to moved))
}

/** The stored looks of a league (base64 JSON), with old score styles moved. */
internal fun migratedLooks(base64: String): String {
    val looks: JsonObject = try {
        Json.parseToJsonElement(Base64.getDecoder().decode(base64).decodeToString()) as JsonObject
    } catch (e: Exception) {
        return base64
    }
    val moved: JsonObject = JsonObject(looks.mapValues { (_, value) -> if (value is JsonObject) migratedLook(value) else value })
    return if (moved == looks) base64 else Base64.getEncoder().encodeToString(moved.toString().encodeToByteArray())
}

/** The effects of one element, for its controls. [part] is the key of the text, logo, sponsor or score. */
fun elementEffects(league: LeagueEntry, kind: PostKind, part: String): Effects =
    if (kind == PostKind.GAME_DAY) Effects.of(gameDaySettings(league).style(part))
    else Effects.of(lookNode(league, kind).child("text").child("parts").child(part))
