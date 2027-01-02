package com.taskflow.app.core.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class RecurrenceTest {
    private val utc = ZoneId.of("UTC")
    private val auckland = ZoneId.of("Pacific/Auckland")

    private fun millis(dateTime: LocalDateTime, zone: ZoneId = utc): Long =
        ZonedDateTime.of(dateTime, zone).toInstant().toEpochMilli()

    private fun local(epochMillis: Long, zone: ZoneId = utc): LocalDateTime =
        Instant.ofEpochMilli(epochMillis).atZone(zone).toLocalDateTime()

    @Test
    fun advancesDailyWeeklyMonthlyYearlyWithIntervals() {
        val base = LocalDateTime.of(2027, 1, 10, 9, 30)
        val baseMs = millis(base)
        val nowMs = millis(base)

        assertEquals(
            LocalDateTime.of(2027, 1, 11, 9, 30),
            local(nextDueAt(baseMs, true, RepeatFrequency.DAILY, 1, nowMs, utc)!!),
        )
        assertEquals(
            LocalDateTime.of(2027, 1, 13, 9, 30),
            local(nextDueAt(baseMs, true, RepeatFrequency.DAILY, 3, nowMs, utc)!!),
        )
        assertEquals(
            LocalDateTime.of(2027, 1, 24, 9, 30),
            local(nextDueAt(baseMs, true, RepeatFrequency.WEEKLY, 2, nowMs, utc)!!),
        )
        assertEquals(
            LocalDateTime.of(2027, 3, 10, 9, 30),
            local(nextDueAt(baseMs, true, RepeatFrequency.MONTHLY, 2, nowMs, utc)!!),
        )
        assertEquals(
            LocalDateTime.of(2029, 1, 10, 9, 30),
            local(nextDueAt(baseMs, true, RepeatFrequency.YEARLY, 2, nowMs, utc)!!),
        )
        assertNull(nextDueAt(baseMs, true, RepeatFrequency.NONE, 1, nowMs, utc))
    }

    @Test
    fun monthEndClampsProperlyWithoutPermanentDrift() {
        val jan31 = LocalDateTime.of(2027, 1, 31, 0, 0)
        val jan31Ms = millis(jan31)

        // Normal on-time completion: Jan 31 -> Feb 28 (2027 is non-leap)
        assertEquals(
            LocalDate.of(2027, 2, 28),
            local(nextDueAt(jan31Ms, false, RepeatFrequency.MONTHLY, 1, jan31Ms, utc)!!).toLocalDate(),
        )

        // Leap year 2028: Jan 31 -> Feb 29
        val jan31Leap = LocalDateTime.of(2028, 1, 31, 0, 0)
        val jan31LeapMs = millis(jan31Leap)
        assertEquals(
            LocalDate.of(2028, 2, 29),
            local(nextDueAt(jan31LeapMs, false, RepeatFrequency.MONTHLY, 1, jan31LeapMs, utc)!!).toLocalDate(),
        )

        // Late completion skipping past Feb/Mar: anchor day 31 preserved -> Apr 30
        val nowApr5 = millis(LocalDateTime.of(2027, 4, 5, 12, 0))
        assertEquals(
            LocalDate.of(2027, 4, 30),
            local(nextDueAt(jan31Ms, false, RepeatFrequency.MONTHLY, 1, nowApr5, utc)!!).toLocalDate(),
        )

        // Late completion skipping past Apr -> May 31
        val nowMay10 = millis(LocalDateTime.of(2027, 5, 10, 12, 0))
        assertEquals(
            LocalDate.of(2027, 5, 31),
            local(nextDueAt(jan31Ms, false, RepeatFrequency.MONTHLY, 1, nowMay10, utc)!!).toLocalDate(),
        )
    }

    @Test
    fun leapYearYearlyRepeatClampsAndRestoresFeb29() {
        val feb29 = LocalDateTime.of(2024, 2, 29, 0, 0)
        val feb29Ms = millis(feb29)

        assertEquals(
            LocalDate.of(2025, 2, 28),
            local(nextDueAt(feb29Ms, false, RepeatFrequency.YEARLY, 1, feb29Ms, utc)!!).toLocalDate(),
        )
        assertEquals(
            LocalDate.of(2028, 2, 29),
            local(nextDueAt(feb29Ms, false, RepeatFrequency.YEARLY, 4, feb29Ms, utc)!!).toLocalDate(),
        )
    }

    @Test
    fun lateCompletionStepsForwardIntoFuture() {
        // Timed task due 2027-01-01 09:00 completed on 2027-01-05 10:00 -> next is 2027-01-06 09:00
        val timedDue = millis(LocalDateTime.of(2027, 1, 1, 9, 0))
        val timedNow = millis(LocalDateTime.of(2027, 1, 5, 10, 0))
        assertEquals(
            LocalDateTime.of(2027, 1, 6, 9, 0),
            local(nextDueAt(timedDue, true, RepeatFrequency.DAILY, 1, timedNow, utc)!!),
        )

        // Date-only task due 2027-01-01 completed on 2027-01-05 10:00 -> next is 2027-01-05 (not before today)
        val dateOnlyDue = millis(LocalDateTime.of(2027, 1, 1, 0, 0))
        assertEquals(
            LocalDateTime.of(2027, 1, 5, 0, 0),
            local(nextDueAt(dateOnlyDue, false, RepeatFrequency.DAILY, 1, timedNow, utc)!!),
        )
    }

    @Test
    fun dateOnlyStaysMidnightAndTimedPreservesWallClockAcrossDst() {
        // Pacific/Auckland DST ends first Sunday of April (2027-04-04 03:00 -> 02:00)
        val beforeFallBack = millis(LocalDateTime.of(2027, 4, 3, 9, 0), auckland)
        val afterFallBack = nextDueAt(
            dueAt = beforeFallBack,
            hasDueTime = true,
            frequency = RepeatFrequency.DAILY,
            interval = 1,
            now = beforeFallBack,
            zone = auckland,
        )!!
        assertEquals(LocalDateTime.of(2027, 4, 4, 9, 0), local(afterFallBack, auckland))

        val dateOnlyBefore = millis(LocalDateTime.of(2027, 4, 3, 0, 0), auckland)
        val dateOnlyAfter = nextDueAt(
            dueAt = dateOnlyBefore,
            hasDueTime = false,
            frequency = RepeatFrequency.DAILY,
            interval = 1,
            now = dateOnlyBefore,
            zone = auckland,
        )!!
        assertEquals(LocalTime.MIDNIGHT, local(dateOnlyAfter, auckland).toLocalTime())
        assertEquals(LocalDate.of(2027, 4, 4), local(dateOnlyAfter, auckland).toLocalDate())
    }

    @Test
    fun formatRepeatLabelHandlesSingularAndPlural() {
        assertEquals("None", formatRepeatLabel(RepeatFrequency.NONE, 1))
        assertEquals("Daily", formatRepeatLabel(RepeatFrequency.DAILY, 1))
        assertEquals("Every 3 days", formatRepeatLabel(RepeatFrequency.DAILY, 3))
        assertEquals("Weekly", formatRepeatLabel(RepeatFrequency.WEEKLY, 1))
        assertEquals("Every 2 weeks", formatRepeatLabel(RepeatFrequency.WEEKLY, 2))
        assertEquals("Monthly", formatRepeatLabel(RepeatFrequency.MONTHLY, 1))
        assertEquals("Every 6 months", formatRepeatLabel(RepeatFrequency.MONTHLY, 6))
        assertEquals("Yearly", formatRepeatLabel(RepeatFrequency.YEARLY, 1))
        assertEquals("Every 2 years", formatRepeatLabel(RepeatFrequency.YEARLY, 2))
    }

    @Test
    fun completeSpawnsNextAndUndoRemovesSpawnedOccurrence() = runBlocking {
        val dao = FakeTaskDao()
        val repo = TaskRepository(dao)
        val dueMs = millis(LocalDateTime.of(2027, 1, 2, 10, 0))
        val recurring = Task(
            id = "orig-1",
            title = "Water plants",
            description = "Balcony pots too",
            category = "Home",
            priority = Priority.MEDIUM,
            dueAt = dueMs,
            hasDueTime = true,
            isCompleted = false,
            createdAt = 1000L,
            repeatFrequency = RepeatFrequency.WEEKLY,
            repeatInterval = 2,
        )
        repo.save(recurring)

        val spawned = repo.completeTask(
            task = recurring,
            now = dueMs,
            zone = utc,
            idGenerator = { "spawned-1" },
        )

        assertNotNull(spawned)
        assertEquals("spawned-1", spawned!!.id)
        assertEquals("Water plants", spawned.title)
        assertEquals("Balcony pots too", spawned.description)
        assertEquals("Home", spawned.category)
        assertEquals(Priority.MEDIUM, spawned.priority)
        assertTrue(spawned.hasDueTime)
        assertFalse(spawned.isCompleted)
        assertEquals(RepeatFrequency.WEEKLY, spawned.repeatFrequency)
        assertEquals(2, spawned.repeatInterval)
        assertEquals(LocalDateTime.of(2027, 1, 16, 10, 0), local(spawned.dueAt!!))
        assertEquals(2, dao.getAll().size)
        assertTrue(dao.getAll().first { it.id == "orig-1" }.isCompleted)

        // Undo must restore orig-1 to incomplete and delete spawned-1
        repo.undoComplete(recurring, spawned)
        val afterUndo = dao.getAll()
        assertEquals(1, afterUndo.size)
        assertEquals(recurring, afterUndo.single())
    }

    @Test
    fun completeNonRecurringTaskDoesNotSpawn() = runBlocking {
        val dao = FakeTaskDao()
        val repo = TaskRepository(dao)
        val normal = Task(id = "n-1", title = "One-off", dueAt = millis(LocalDateTime.of(2027, 1, 2, 0, 0)))
        repo.save(normal)

        val spawned = repo.completeTask(normal, now = millis(LocalDateTime.of(2027, 1, 2, 9, 0)), zone = utc)
        assertNull(spawned)
        assertEquals(1, dao.getAll().size)
        assertTrue(dao.getAll().single().isCompleted)
    }

    private class FakeTaskDao : TaskDao {
        private val items = LinkedHashMap<String, Task>()
        private val flow = MutableStateFlow<List<Task>>(emptyList())

        override fun observeAll(): Flow<List<Task>> = flow

        override suspend fun getAll(): List<Task> = items.values.toList()

        override suspend fun upsert(task: Task) {
            items[task.id] = task
            flow.value = items.values.toList()
        }

        override suspend fun upsertAll(tasks: List<Task>) {
            tasks.forEach { items[it.id] = it }
            flow.value = items.values.toList()
        }

        override suspend fun deleteAll() {
            items.clear()
            flow.value = emptyList()
        }

        override suspend fun complete(id: String) {
            items[id]?.let { items[id] = it.copy(isCompleted = true) }
            flow.value = items.values.toList()
        }

        override suspend fun delete(id: String) {
            items.remove(id)
            flow.value = items.values.toList()
        }

        override suspend fun moveTasksToProject(source: String, destination: String) {
            items.replaceAll { _, task ->
                if (task.category == source) task.copy(category = destination) else task
            }
            flow.value = items.values.toList()
        }
    }
}
