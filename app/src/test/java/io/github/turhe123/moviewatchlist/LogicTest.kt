package io.github.turhe123.moviewatchlist

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LogicTest {
    private fun listOfOne(): List<Item> = WatchLogic.add(emptyList(), "Alien", false, "", 1L).items

    @Test fun add_stores_trimmed_title_type_and_note() {
        val r = WatchLogic.add(emptyList(), "  Severance ", true, " from Sam ", 5L)
        assertNull(r.error)
        val i = r.items.single()
        assertEquals("Severance", i.title)
        assertTrue(i.isShow)
        assertEquals("from Sam", i.note)
        assertTrue(!i.watched)
    }

    @Test fun add_rejects_empty_and_blank_titles() {
        assertEquals(AddError.EmptyTitle, WatchLogic.add(emptyList(), "", false, "", 1L).error)
        assertEquals(AddError.EmptyTitle, WatchLogic.add(emptyList(), "   \n", false, "", 1L).error)
    }

    @Test fun add_rejects_duplicate_ignoring_case() {
        val r = WatchLogic.add(listOfOne(), " alien ", false, "", 2L)
        assertEquals(AddError.Duplicate, r.error)
        assertEquals(1, r.items.size)
    }

    @Test fun add_caps_huge_title_and_note() {
        val r = WatchLogic.add(emptyList(), "x".repeat(10_000), false, "n".repeat(10_000), 1L)
        assertEquals(WatchLogic.MAX_TITLE, r.items.single().title.length)
        assertEquals(WatchLogic.MAX_NOTE, r.items.single().note.length)
    }

    @Test fun ids_are_unique() {
        var l = listOfOne()
        l = WatchLogic.add(l, "Heat", false, "", 2L).items
        assertEquals(2, l.map { it.id }.toSet().size)
    }

    @Test fun mark_watched_sets_rating_and_date() {
        val l = listOfOne()
        val w = WatchLogic.markWatched(l, l[0].id, 4, 99L).single()
        assertTrue(w.watched); assertEquals(4, w.rating); assertEquals(99L, w.watchedAt)
    }

    @Test fun mark_watched_clamps_rating() {
        val l = listOfOne()
        assertEquals(0, WatchLogic.markWatched(l, l[0].id, -3, 1L).single().rating)
        assertEquals(5, WatchLogic.markWatched(l, l[0].id, Int.MAX_VALUE, 1L).single().rating)
    }

    @Test fun mark_watched_unknown_id_changes_nothing() {
        val l = listOfOne()
        assertEquals(l, WatchLogic.markWatched(l, 12345L, 3, 1L))
    }

    @Test fun unwatch_moves_back_and_clears_rating() {
        val l = listOfOne()
        val w = WatchLogic.markWatched(l, l[0].id, 5, 9L)
        val back = WatchLogic.unwatch(w, l[0].id).single()
        assertTrue(!back.watched); assertEquals(0, back.rating); assertEquals(0L, back.watchedAt)
    }

    @Test fun delete_removes_only_that_item() {
        var l = listOfOne()
        l = WatchLogic.add(l, "Heat", false, "", 2L).items
        val d = WatchLogic.delete(l, l[0].id)
        assertEquals(listOf("Heat"), d.map { it.title })
    }

    @Test fun visible_filters_by_tab_and_partial_case_insensitive_query() {
        var l = listOfOne()
        l = WatchLogic.add(l, "Aliens", false, "", 2L).items
        l = WatchLogic.add(l, "Heat", false, "", 3L).items
        l = WatchLogic.markWatched(l, l[2].id, 3, 4L)
        assertEquals(listOf("Alien", "Aliens"), WatchLogic.visible(l, false, " ALIEN ").map { it.title })
        assertEquals(listOf("Heat"), WatchLogic.visible(l, true, "").map { it.title })
        assertTrue(WatchLogic.visible(l, false, "zzz").isEmpty())
    }

    @Test fun pick_returns_null_for_empty_and_handles_odd_seeds() {
        assertNull(WatchLogic.pick(emptyList(), 3))
        val l = listOfOne()
        assertNotNull(WatchLogic.pick(l, Int.MIN_VALUE))
        assertNotNull(WatchLogic.pick(l, -7))
        assertEquals("Alien", WatchLogic.pick(l, Int.MAX_VALUE)!!.title)
    }

    @Test fun pick_avoids_previous_when_there_is_a_choice() {
        var l = listOfOne()
        l = WatchLogic.add(l, "Heat", false, "", 2L).items
        for (s in -5..5) assertNotEquals(l[0].id, WatchLogic.pick(l, s, l[0].id)!!.id)
        val one = listOfOne()
        assertEquals(one[0].id, WatchLogic.pick(one, 1, one[0].id)!!.id)
    }

    @Test fun encode_decode_round_trips_awkward_text() {
        var l = WatchLogic.add(emptyList(), "A\tB\\C", true, "line1\nline2|x", 1L).items
        l = WatchLogic.markWatched(l, l[0].id, 4, 77L)
        assertEquals(l, WatchLogic.decode(WatchLogic.encode(l)))
    }

    @Test fun decode_ignores_malformed_input() {
        assertTrue(WatchLogic.decode("").isEmpty())
        assertTrue(WatchLogic.decode("garbage\n\nnot\tenough\n1\tx\tq\tz\tw\tv\tu").isEmpty())
    }
}
