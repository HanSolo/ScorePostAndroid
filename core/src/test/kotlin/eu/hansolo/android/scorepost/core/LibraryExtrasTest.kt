package eu.hansolo.android.scorepost.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryExtrasTest {
    private fun library(): Library = Library.empty()
        .addLeague("A", "Alpha").addLeague("B", "Beta")
        .putTeam("A", "T1", "Home", "", "a.png")
        .putTeam("B", "T2", "Away", "", "b.png")
        .addSponsor("S", "Sponsor", "s.png")
        .addIcon("I", "Icon", "i.png")
        .addFont("x.ttf", "x.ttf")

    @Test fun exportHoldsOnlyWhatWasChosen() {
        val part: Library = library().only(setOf("B"), overlays = false, sponsors = false, fonts = true)
        assertEquals(listOf("Beta"), part.manifest.leagues.map { it.name })
        assertTrue(part.manifest.sponsors.isEmpty())
        assertNull(part.manifest.icons)
        assertEquals(setOf("b.png", "x.ttf"), part.files.toSet())
        assertEquals("b.png", part.fileName(part.manifest.leagues[0].teams[0].logo))
    }

    @Test fun iconsGoWithTheSponsors() {
        val part: Library = library().only(setOf("A"), overlays = true, sponsors = true, fonts = false)
        assertEquals(1, part.manifest.icons?.size)
        assertEquals(setOf("a.png", "s.png", "i.png"), part.files.toSet())
    }

    @Test fun namesComeFromTheFile() {
        assertEquals("TV Ibbenbueren", ImportNames.fromFile("TV_Ibbenbueren.png", "Team 1"))
        assertEquals("Rasta Dragons", ImportNames.fromFile("Rasta-Dragons", "Team 1"))
        assertEquals("Team 1", ImportNames.fromFile(null, "Team 1"))
        assertEquals("Team 6", ImportNames.numbered("Team", 3, 2))
    }

    @Test fun jpegCopiesOfRawFilesAreLeftOut() {
        val names: List<String> = listOf("a.NEF", "A.JPG", "b.jpg", "c.arw", "c2.jpg")
        assertEquals(listOf("a.NEF", "b.jpg", "c.arw", "c2.jpg"),
                     ImportNames.withoutRawCopies(names, { it }) { it.endsWith(".NEF") || it.endsWith(".arw") })
    }

    @Test fun everyOfferedIconHasItsOwnDrawing() {
        assertEquals(73, IconArt.choices.map { it.first }.toSet().size)
        val star: List<List<Double>> = IconArt.shapes("star.fill").map { it.points }
        IconArt.choices.filter { it.first != "star.fill" }.forEach { (name: String, _) ->
            assertTrue(name, IconArt.shapes(name).map { it.points } != star)
        }
    }

    @Test fun outlinesShowTwoLogosAndTwoScoresOnTheCanvas() {
        Orientation.entries.forEach { orientation: Orientation ->
            val box: List<Double> = PostComposer.defaultContentBox(CanvasFormat.PORTRAIT_4X5, orientation)
            val outlines = PostComposer.contentOutlines(CanvasFormat.PORTRAIT_4X5, orientation, box)
            assertEquals(2, outlines.count { it.first })
            assertEquals(2, outlines.count { !it.first })
            assertTrue(outlines.all { it.second[0] >= -0.01 && it.second[0] + it.second[2] <= 1.01 })
        }
    }
}
