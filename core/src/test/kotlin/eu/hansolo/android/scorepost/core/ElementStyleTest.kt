package eu.hansolo.android.scorepost.core

import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElementStyleTest {
    private val measurer = TextMeasurer { text, _, size -> text.length * size * 0.5 }
    private fun library(): Library = Library.empty().addLeague("L", "Test")

    private fun Library.post(kind: PostKind): Post = PostComposer.compose(
        PostRequest(this, manifest.leagues.first(), kind, 42, 39, CanvasFormat.PORTRAIT_4X5) { 1.0 }, measurer
    )

    private fun Post.labels(): List<DrawItem.Label> = items.flatMap { it.flattened() }.filterIsInstance<DrawItem.Label>()

    private fun Library.title(field: String, value: JsonPrimitive): Library =
        setPartLook("L", PostKind.HALFTIME, "title", field, value)

    @Test
    fun aTiltedElementIsRotatedAroundItsFrameAndSoIsItsSelectionFrame() {
        val post: Post = library().title("angle", JsonPrimitive(30.0)).post(PostKind.HALFTIME)
        val tilted: DrawItem.Tilted = post.items.filterIsInstance<DrawItem.Tilted>().single()
        assertEquals(30.0, tilted.degrees, 1e-9)
        assertEquals(30.0, post.movables.single { it.name == "title" }.angle, 1e-9)
    }

    @Test
    fun alignGlowAndGradientReachTheLabel() {
        val label: DrawItem.Label = library()
            .title("align", JsonPrimitive("left"))
            .title("glowHex", JsonPrimitive("#FF0000"))
            .title("gradient", JsonPrimitive(0.4))
            .post(PostKind.HALFTIME).labels().single { it.text == "HALFTIME" }
        assertEquals(Align.LEFT, label.align)
        assertNotNull(label.glow)
        assertNotNull(label.shade)
    }

    @Test
    fun aNarrowTextBoxWrapsAndKeepsTheFontSize() {
        val base: Library = library().setTitle("L", PostKind.HALFTIME, "ONE TWO THREE FOUR")
        val plain: Post = base.post(PostKind.HALFTIME)
        val wrapped: Post = base.title("wrap", JsonPrimitive(true)).title("boxWidth", JsonPrimitive(0.4)).post(PostKind.HALFTIME)
        val label: DrawItem.Label = wrapped.labels().single { "ONE" in it.text }
        assertTrue("\n" in label.text)
        assertEquals("ONE TWO THREE FOUR", label.text.replace("\n", " "))
        val before: Box = plain.movables.single { it.name == "title" }.box
        val after: Box = wrapped.movables.single { it.name == "title" }.box
        assertTrue(after.width < before.width)
        assertTrue(after.height > before.height)
        assertEquals(before.midX, after.midX, 1e-6)
    }

    @Test
    fun gameDayTextsTakeTheSameSettings() {
        val post: Post = library()
            .setItemValue("L", "title", "angle", JsonPrimitive(-10.0))
            .setItemValue("L", "title", "gradient", JsonPrimitive(0.5))
            .post(PostKind.GAME_DAY)
        assertEquals(-10.0, post.items.filterIsInstance<DrawItem.Tilted>().single().degrees, 1e-9)
        assertEquals(-10.0, post.movables.single { it.name == "title" }.angle, 1e-9)
        assertTrue(post.labels().any { it.shade != null })
    }

    @Test
    fun aBorderFollowsALogoOnlyWhenSwitchedOn() {
        val look = Node(null)
        assertNull(PostComposer.imageItem(Box(0.0, 0.0, 100.0, 200.0), "a", look).borderColor)
        val bordered = Node(kotlinx.serialization.json.JsonObject(mapOf("border" to JsonPrimitive(true))))
        val picture: DrawItem.Picture = PostComposer.imageItem(Box(0.0, 0.0, 100.0, 200.0), "a", bordered)
        assertEquals("#FFFFFF", picture.borderColor)
        assertEquals(3.0, picture.borderRadius, 1e-9)
    }

    @Test
    fun savedLooksAndGroupsAreSettingsOfTheLeagueAndTravelInAPackage() {
        val look: SavedLook = library().captureLook("L", PostKind.GAME_DAY, "Mine", "00000000-0000-0000-0000-000000000001")!!
        val lib: Library = library().setSavedLooks("L", listOf(look))
            .setItemGroups("L", PostKind.HALFTIME, listOf(listOf("title", "homeLogo|horizontal")))
        val keys: Set<String> = lib.manifest.leagues.first().settings.keys
        assertTrue(SAVED_LOOKS in keys && ITEM_GROUPS in keys)
        assertEquals("Mine", lib.savedLooks("L").single().name)
        assertEquals(listOf(listOf("homeLogo", "title")), lib.itemGroups("L", PostKind.HALFTIME).map { it.sorted() })
        // iOS needs these, or it drops the whole list
        assertNotNull(lib.savedLooks("L").single().look["mask"])
        val chosen: Set<String> = Selection("title").effective(lib.itemGroups("L", PostKind.HALFTIME),
                                                              listOf("title", "homeLogo|horizontal", "number"))
        assertEquals(setOf("title", "homeLogo|horizontal"), chosen)
    }
}
