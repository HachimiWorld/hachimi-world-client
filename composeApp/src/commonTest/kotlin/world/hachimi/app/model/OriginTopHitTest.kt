package world.hachimi.app.model

import world.hachimi.app.api.module.OriginModule
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OriginTopHitTest {
    private fun artist(id: Long, name: String, canonical: String = name) =
        OriginModule.ArtistBrief(id = id, displayName = name, canonicalName = canonical, avatarUrl = null, status = 1, songCount = 0)

    private fun work(id: Long, title: String, canonical: String = title) =
        OriginModule.WorkBrief(
            id = id, displayTitle = title, canonicalTitle = canonical, releaseYear = null,
            referenceUrl = null, artists = emptyList(), status = 1, songCount = 0,
        )

    @Test
    fun matchesCanonicalTitleWhenDisplayTitleIsLocalised() {
        val hit = pickOriginTopHit("千本桜", listOf(work(5, "千本樱", "千本桜")), emptyList())
        assertEquals(OriginHit.Work(work(5, "千本樱", "千本桜")), hit)
    }

    @Test
    fun ignoresCaseSpacesAndPunctuation() {
        val w = work(2, "Tell Your World")
        assertEquals(OriginHit.Work(w), pickOriginTopHit("  tell-your world ", listOf(w), emptyList()))
    }

    @Test
    fun partialMatchIsNotATopHit() {
        assertNull(pickOriginTopHit("初音", emptyList(), listOf(artist(5, "初音ミク"))))
    }

    @Test
    fun workWinsOverArtistWithTheSameName() {
        val w = work(1, "livetune")
        val a = artist(2, "livetune")
        assertEquals(OriginHit.Work(w), pickOriginTopHit("livetune", listOf(w), listOf(a)))
    }

    @Test
    fun blankQueryHasNoTopHit() {
        assertNull(pickOriginTopHit(" ・ ", listOf(work(1, "・")), emptyList()))
    }
}
