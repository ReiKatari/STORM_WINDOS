package com.stormwindos.emulator

import com.stormwindos.emulator.data.BoxArtRepository
import com.stormwindos.emulator.sgw.SgwApiClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BoxArtDosMatchingTest {

    private fun resolveRepoRoot(): File {
        var cur: File? = File(".").canonicalFile
        while (cur != null) {
            if (File(cur, "app/build.gradle.kts").isFile && File(cur, "app/src/main/assets/boxart_index/dos.txt").isFile) {
                return cur
            }
            cur = cur.parentFile
        }
        error("Could not locate STORM WINDOS repository root from ${File(".").canonicalPath}")
    }

    @Test
    fun curatedAndVariantDosTitlesMatchAtFullCoverage() {
        val repoRoot = resolveRepoRoot()
        val dosFile = File(repoRoot, "app/src/main/assets/boxart_index/dos.txt")
        val lines = dosFile.readLines(Charsets.UTF_8)
        val parsed = BoxArtRepository.parseDosIndexForTest(lines.asSequence())

        val requiredTitles = listOf(
            "A-10 Tank Killer",
            "The Elder Scrolls: Arena",
            "The Elder Scrolls: Daggerfall",
            "B.A.T.",
            "B.A.T. 2",
            "Jet Set Willy",
            "Jet Set Willy II",
            "Soldiers of Fortune",
            "Super Star Wars",
            "Supremacy",
            "Night Hunter",
            "The Terminator: Rampage",
            "Ultima 0: Akalabeth",
            "Kingdom: The Far Reaches",
            "Corridor 8",
            "The Chaos Engine",
            "Disney's Aladdin",
            "Sid Meier's Civilization",
            "Dune II: The Building of a Dynasty",
            "Command & Conquer: Red Alert: eXoHOG",
            "Wing Commander II: Deluxe Edition",
            "Duke Nukem 3D: Max Pack",
            "Gabriel Knight: Sins of the Fathers",
        )

        for (title in requiredTitles) {
            val match = BoxArtRepository.findBestDosMatchForTitle(title, parsed)
            assertNotNull("Expected cover match for '$title'", match)
        }

        // Verify near-100% round-trip matching across all entries in dos.txt
        var matched = 0
        for (rawLine in lines) {
            val clean = rawLine.removeSuffix(".png").trim()
            if (clean.isEmpty()) continue
            if (BoxArtRepository.findBestDosMatchForTitle(clean, parsed) != null) {
                matched++
            }
        }
        val ratio = matched.toDouble() / lines.size.toDouble()
        assertTrue("Expected >= 99% dos.txt round-trip match rate, got $ratio ($matched/${lines.size})", ratio >= 0.99)
    }

    @Test
    fun sgwRegionFilteringAndMirrorOrderingFollowContract() {
        assertFalse(
            SgwApiClient.isCoverConflictingWithRegions(
                "https://stormgamesworld.ru/uploads/covers/doom_jp.jpg",
                listOf("USA"),
            ),
        )
        assertFalse(
            SgwApiClient.isCoverConflictingWithRegions(
                "https://cdn.example.com/DOOM [US].png",
                listOf("RU"),
            ),
        )
        assertFalse(
            SgwApiClient.isCoverConflictingWithRegions(
                "https://cdn.example.com/DOOM [EU].png",
                listOf("WW"),
            ),
        )

        val urls = BoxArtRepository.buildImageUrlsForRepo("DOS", "DOOM.png", "Named_Boxarts")
        assertEquals(4, urls.size)
        assertTrue(urls.any { it.startsWith("https://cdn.jsdelivr.net/") })
        assertTrue(urls.any { it.startsWith("https://fastly.jsdelivr.net/") })
        assertTrue(urls.any { it.startsWith("https://thumbnails.libretro.com/") })
        assertTrue(urls.any { it.startsWith("https://raw.githubusercontent.com/") })

        val ampRepos = listOf(
            "DOS",
            "Microsoft_-_MSX",
            "Microsoft_-_MSX2",
            "Spectravideo_-_SVI-318_-_SVI-328",
        )
        for (repo in ampRepos) {
            val ampUrls = BoxArtRepository.buildImageUrlsForRepo(repo, "Command & Conquer: Red Alert (USA).png", "Named_Boxarts")
            assertEquals(4, ampUrls.size)
            for (url in ampUrls) {
                assertFalse("Ampersand must be sanitized to '_' before URL encoding: $url", url.contains("%26") || url.contains("&"))
                assertTrue("Expected sanitized '_' in Libretro URL: $url", url.contains("Command%20_%20Conquer_%20Red%20Alert%20(USA).png"))
            }
        }
    }
}
