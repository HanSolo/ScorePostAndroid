package eu.hansolo.android.scorepost.core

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
    fun oneSideOutlinedTheOtherFilledWithGlowAndItsOwnBorder() {
        val styled: Library = library()
            .setTextFlag("L", kind, "homeScoreOutlined", true)
            .setTextString("L", kind, "awayScoreGlowHex", "#FF0000")
            .part("awayScore", "border", JsonPrimitive(true))
            .part("awayScore", "strokeHex", JsonPrimitive("#00FF00"))
            .part("awayScore", "borderWidth", JsonPrimitive(2.0))
            .part("homeScore", "border", JsonPrimitive(false))
        val (home: DrawItem.Label, away: DrawItem.Label) = scores(styled)
        assertEquals(true, home.hollow)
        assertNull(home.glow)
        assertNull(home.outlineColor)
        assertEquals(false, away.hollow)
        assertNotNull(away.glow)
        assertEquals("#00FF00", away.outlineColor)
        assertEquals(2.0, away.outline / away.size / (home.outline / home.size), 1e-9)
    }

    @Test
    fun aSizeChangesOnlyItsOwnSide() {
        val before: Pair<DrawItem.Label, DrawItem.Label> = scores(library())
        val after: Pair<DrawItem.Label, DrawItem.Label> = scores(library().part("homeScore", "scale", JsonPrimitive(0.5)))
        assertEquals(before.second.size, after.second.size, 1e-9)
        assertEquals(true, after.first.size < before.first.size * 0.8)
    }

    @Test
    fun copyGivesBothTheSameStyle() {
        val styled: Library = library().setTextFlag("L", kind, "homeScoreOutlined", true)
            .part("homeScore", "scale", JsonPrimitive(0.5))
        val (home: DrawItem.Label, away: DrawItem.Label) = scores(styled.copyScoreStyle("L", kind, true))
        assertEquals(true, away.hollow)
        assertEquals(home.size, away.size, 1e-9)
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
