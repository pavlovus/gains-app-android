package com.pavlovus.gains.card

import com.pavlovus.gains.domain.FakeContext
import com.pavlovus.gains.domain.Readiness
import com.pavlovus.gains.domain.Surface
import com.pavlovus.gains.domain.SwitchKind
import com.pavlovus.gains.domain.SwitchOption
import com.pavlovus.gains.domain.WorkoutAction
import com.pavlovus.gains.domain.WorkoutItem
import com.pavlovus.gains.domain.WorkoutReducer
import com.pavlovus.gains.domain.sets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.concurrent.TimeUnit

class CardTextTest {

    private val day = TimeUnit.DAYS.toMillis(1)
    private val ctx = FakeContext(mapOf("incline-bench-press" to sets(40 to 8, 40 to 8), "pec-deck" to sets(45 to 12)), lastReadiness = Readiness.LOW)

    private fun workout(readiness: Readiness = Readiness.NORMAL) = WorkoutReducer.start(
        1, "Chest", readiness, listOf(WorkoutItem("incline-bench-press", 3)), nowMillis = 10 * day, ctx = ctx,
    )

    @Test
    fun `last time is a quiet reference with its date and readiness`() {
        val w = workout()
        assertEquals("Incline barbell press · Set 1 of 3", CardText.title(w, ctx))
        // FakeContext dates the press session at 1 s after the epoch.
        assertEquals("Last time, 10 days ago · low-energy day · 40 × 8 · 40 × 8", CardText.hint(w, ctx, nowMillis = 10 * day))
        assertNull(CardText.today(w))
    }

    @Test
    fun `today's sets are listed with check marks once logged`() {
        val w = WorkoutReducer.reduce(workout(), WorkoutAction.Log(1, Surface.CARD), ctx)
        assertEquals("Today  ✓ 40 × 8", CardText.today(w))
        assertEquals("✓ Log 40 × 8", CardText.logButton(w))
    }

    @Test
    fun `a suggestion shows its arithmetic and the low-energy rounding`() {
        val option = SwitchOption("cable-fly", SwitchKind.NEW)
        val w = listOf(WorkoutAction.OpenSwitch(listOf(option)), WorkoutAction.SwitchTo(option))
            .fold(workout(Readiness.LOW)) { s, a -> WorkoutReducer.reduce(s, a, ctx) }
        assertEquals(
            "New · ≈¼ of your pec deck fly (45 kg) per side · 11.25 → 10 kg, low-energy day, rounded down. Start here, adjust after set 1.",
            CardText.hint(w, ctx, 10 * day),
        )
        assertEquals("Cable fly · new, ≈10 kg", CardText.option(option, w, ctx))
    }

    @Test
    fun `switch options say why they are offered`() {
        val w = workout()
        assertEquals("Pec deck fly · last 45 × 12", CardText.option(SwitchOption("pec-deck", SwitchKind.SUBSTITUTE), w, ctx))
        assertEquals("Incline barbell press · in today's plan", CardText.option(SwitchOption("incline-bench-press", SwitchKind.IN_PLAN), w, ctx))
    }

    @Test
    fun `days ago counts calendar days`() {
        assertEquals("today", CardText.daysAgo(5 * day, 5 * day + 1000))
        assertEquals("yesterday", CardText.daysAgo(4 * day + day / 2, 5 * day + day / 2))
        assertEquals("5 days ago", CardText.daysAgo(day / 2, 5 * day + day / 2))
    }

    @Test
    fun `card commands survive the round trip through an intent action`() {
        listOf(CardCommand.Log, CardCommand.WeightUp, CardCommand.OpenSwitch, CardCommand.Pick(2), CardCommand.End)
            .forEach { assertEquals(it, CardCommand.parse(it.action)) }
        assertNull(CardCommand.parse("switch_pick_x"))
        assertNull(CardCommand.parse(null))
    }
}
