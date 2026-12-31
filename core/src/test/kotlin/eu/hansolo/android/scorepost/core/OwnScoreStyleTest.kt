package eu.hansolo.android.scorepost.core

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class OwnScoreStyleTest {
    private val kind: PostKind = PostKind.HALFTIME
    private fun library(): Library = Library.empty().addLeague("L", "Test")

    private fun scores(library: Library): Pair<DrawItem.Label, DrawItem.Label> {
        val post: Post = PostComposer.compose(
            PostRequest(library, library.manifest.leagues.first(), kind, 42, 39, CanvasFormat.PORTRAIT_4X5) { 1.0 }
        ) { text, _, height -> text.length * height * 0.5 }
        val labels: List<DrawItem.Label> = post.items.filterIsInstance<DrawItem.Label>()
        return labels.first { it.text == "42" } to labels.first { it.text == "39" }
    }

    private fun Library.part(side: String, field: String, value: JsonPrimitive): Library =
        setPartLook("L", kind, side, field, value)

    @Test
    fun oneSideOutlinedTheOtherFilledWithGlow() {
        val styled: Library = library()
            .part("homeScore", "outlined", JsonPrimitive(true))
            .part("awayScore", "glowHex", JsonPrimitive("#FF0000"))
        val (home: DrawItem.Label, away: DrawItem.Label) = scores(styled)
        assertEquals(true, home.hollow)
        assertNull(home.glow)
        assertEquals(false, away.hollow)
        assertNotNull(away.glow)
    }

    @Test
    fun sizeFontBoxAndBorderAreSharedByBothScores() {
        val before: Pair<DrawItem.Label, DrawItem.Label> = scores(library())
        // What Android 0.44 stored per side is kept in the data but no longer used
        val after: Pair<DrawItem.Label, DrawItem.Label> = scores(library()
            .part("homeScore", "scale", JsonPrimitive(0.5))
            .part("homeScore", "border", JsonPrimitive(false))
            .part("homeScore", "fontName", JsonPrimitive("Other")))
        assertEquals(before, after)
    }

    @Test
    fun copyGivesBothTheSameStyle() {
        val styled: Library = library().part("homeScore", "outlined", JsonPrimitive(true))
        val (_: DrawItem.Label, away: DrawItem.Label) = scores(styled.copyScoreStyle("L", kind, true))
        assertEquals(true, away.hollow)
    }

    @Test
    fun oldScoreFieldsMoveToThePartStyles() {
        val old = JsonObject(mapOf(
            "awayScoreGlowHex" to JsonPrimitive("#FF0000"), "scoreGlowSize" to JsonPrimitive(1.5),
            "homeScoreFillHex" to JsonPrimitive("#00FF00"), "homeScoreOutlined" to JsonPrimitive(true),
            "awayScoreGradient" to JsonPrimitive(true)
        ))
        val moved: Node = Node(migratedScoreStyles(old))
        assertNull(moved.string("awayScoreGlowHex"))
        assertNull(moved.double("scoreGlowSize"))
        val away: Node = moved.child("parts").child("awayScore")
        assertEquals("#FF0000", away.string("glowHex"))
        assertEquals(1.5, away.double("glowSize")!!, 1e-9)
        assertEquals(0.4, away.double("gradient")!!, 1e-9)
        assertEquals("#00FF00", moved.child("parts").child("homeScore").string("fillHex"))
        assertEquals(true, moved.child("parts").child("homeScore").bool("outlined"))
        assertNull(migratedScoreStyles(moved.json!!))
    }

    @Test
    fun aTeamNameStartsFromTheSharedStyleAndThenStandsAlone() {
        val shared: Library = library().setItemValue("L", "names", "uppercase", JsonPrimitive(true))
        val own: Library = shared.setItemValue("L", "homeName", "shadow", JsonPrimitive(true))
        val setup: GameDaySettings = gameDaySettings(own.manifest.leagues.first())
        assertEquals(true, setup.style("homeName").uppercase)
        assertEquals(true, setup.style("homeName").shadow)
        assertEquals(false, setup.style("awayName").shadow)
        val cleared: Library = own.setItemValue("L", "homeName", "shadow", null).setItemValue("L", "homeName", "uppercase", null)
        assertEquals(false, gameDaySettings(cleared.manifest.leagues.first()).style("homeName").uppercase)
        assertEquals(true, gameDaySettings(cleared.manifest.leagues.first()).style("awayName").uppercase)
    }
}
