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
        assertEquals("orig-1", spawned.spawnedFromId)
        assertEquals(LocalDateTime.of(2027, 1, 16, 10, 0), local(spawned.dueAt!!))
        assertEquals(2, dao.getAll().size)
        assertTrue(dao.getAll().first { it.id == "orig-1" }.isCompleted)

        // Undo must restore orig-1 to incomplete and delete spawned-1
        repo.undoComplete(recurring, spawned)
        val afterUndo = dao.getAll()
        assertEquals(1, afterUndo.size)
        assertEquals(recurring, afterUndo.single())
    }

    private fun recurringTask(id: String = "orig-1") = Task(
        id = id,
        title = "Water plants",
        category = "Home",
        dueAt = millis(LocalDateTime.of(2027, 1, 2, 10, 0)),
        hasDueTime = true,
        createdAt = 1000L,
        repeatFrequency = RepeatFrequency.WEEKLY,
        repeatInterval = 1,
    )

    @Test
    fun manualUncompleteRemovesIncompleteSpawnedNext() = runBlocking {
        val dao = FakeTaskDao()
        val repo = TaskRepository(dao)
        val recurring = recurringTask()
        repo.save(recurring)
        val spawned = repo.completeTask(
            recurring,
            now = recurring.dueAt!!,
            zone = utc,
            idGenerator = { "spawned-1" },
        )!!
        // Even if the spawned next was edited (title/date), it is still
        // the live next occurrence and uncompleting removes it.
        repo.save(spawned.copy(title = "Water plants (edited)"))

        val removed = repo.uncompleteTask(recurring.copy(isCompleted = true))

        assertEquals(listOf("spawned-1"), removed.map { it.id })
        assertEquals(listOf(recurring), dao.getAll())
    }

    @Test
    fun manualUncompleteAfterSpawnedCompletedLeavesHistory() = runBlocking {
        val dao = FakeTaskDao()
        val repo = TaskRepository(dao)
        val recurring = recurringTask()
        repo.save(recurring)
        val spawned = repo.completeTask(
            recurring,
            now = recurring.dueAt!!,
            zone = utc,
            idGenerator = { "spawned-1" },
        )!!
        // Series advances: completing the spawned next spawns its own next.
        val grandchild = repo.completeTask(
            spawned,
            now = spawned.dueAt!!,
            zone = utc,
            idGenerator = { "spawned-2" },
        )!!
        assertEquals("spawned-1", grandchild.spawnedFromId)

        val removed = repo.uncompleteTask(recurring.copy(isCompleted = true))

        // Completed history and the live grandchild stay; only the
        // original is uncompleted.
        assertTrue(removed.isEmpty())
        val all = dao.getAll().associateBy { it.id }
        assertEquals(3, all.size)
        assertFalse(all.getValue("orig-1").isCompleted)
        assertTrue(all.getValue("spawned-1").isCompleted)
        assertFalse(all.getValue("spawned-2").isCompleted)
    }

    @Test
    fun manualUncompleteWithSpawnedDeletedOrDetachedJustUncompletes() = runBlocking {
        val dao = FakeTaskDao()
        val repo = TaskRepository(dao)
        val recurring = recurringTask()
        repo.save(recurring)
        val spawned = repo.completeTask(
            recurring,
            now = recurring.dueAt!!,
            zone = utc,
            idGenerator = { "spawned-1" },
        )!!
        repo.delete(spawned.id)

        val removed = repo.uncompleteTask(recurring.copy(isCompleted = true))
        assertTrue(removed.isEmpty())
        assertEquals(listOf(recurring), dao.getAll())

        // Spawned next detached by turning its repeat off: it stays.
        val respawned = repo.completeTask(
            recurring,
            now = recurring.dueAt!!,
            zone = utc,
            idGenerator = { "spawned-2" },
        )!!
        repo.save(respawned.copy(repeatFrequency = RepeatFrequency.NONE))
        val removedDetached = repo.uncompleteTask(recurring.copy(isCompleted = true))
        assertTrue(removedDetached.isEmpty())
        assertEquals(setOf("orig-1", "spawned-2"), dao.getAll().map { it.id }.toSet())
        assertFalse(dao.getAll().first { it.id == "orig-1" }.isCompleted)
    }

    @Test
    fun completeUncompleteCompleteSpawnsExactlyOneNext() = runBlocking {
        val dao = FakeTaskDao()
        val repo = TaskRepository(dao)
        val recurring = recurringTask()
        repo.save(recurring)
        var counter = 0
        val ids = { "spawned-${++counter}" }

        repo.completeTask(recurring, now = recurring.dueAt!!, zone = utc, idGenerator = ids)
        repo.uncompleteTask(recurring.copy(isCompleted = true))
        val respawned = repo.completeTask(
            recurring,
            now = recurring.dueAt!!,
            zone = utc,
            idGenerator = ids,
        )

        assertNotNull(respawned)
        val live = dao.getAll().filter { !it.isCompleted }
        assertEquals(1, live.size)
        assertEquals(respawned!!.id, live.single().id)
        assertEquals("orig-1", live.single().spawnedFromId)
        assertEquals(2, dao.getAll().size)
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

    private fun spawnChain(start: Task, count: Int): List<Task> {
        val spawned = mutableListOf<Task>()
        var current = start
        repeat(count) { index ->
            val next = nextOccurrenceTask(
                completed = current,
                now = current.dueAt!!,
                zone = utc,
                newId = "spawned-${index + 1}",
            )!!
            spawned.add(next)
            current = next
        }
        return spawned
    }

    @Test
    fun monthlyAnchorSurvivesSpawnChainAcrossShortMonths() {
        val jan31 = Task(
            id = "rent",
            title = "Rent",
            dueAt = millis(LocalDateTime.of(2027, 1, 31, 0, 0)),
            hasDueTime = false,
            createdAt = 1000L,
            repeatFrequency = RepeatFrequency.MONTHLY,
            repeatInterval = 1,
            repeatAnchorDay = 31,
        )
        val chain = spawnChain(jan31, 6)
        assertEquals(
            listOf(
                LocalDate.of(2027, 2, 28),
                LocalDate.of(2027, 3, 31),
                LocalDate.of(2027, 4, 30),
                LocalDate.of(2027, 5, 31),
                LocalDate.of(2027, 6, 30),
                LocalDate.of(2027, 7, 31),
            ),
            chain.map { local(it.dueAt!!).toLocalDate() },
        )
        assertTrue(chain.all { it.repeatAnchorDay == 31 })
    }

    @Test
    fun yearlyAnchorRestoresFeb29InLeapYearsAcrossSpawnChain() {
        val feb29 = Task(
            id = "leap",
            title = "Leap day",
            dueAt = millis(LocalDateTime.of(2024, 2, 29, 9, 0)),
            hasDueTime = true,
            createdAt = 1000L,
            repeatFrequency = RepeatFrequency.YEARLY,
            repeatInterval = 1,
            repeatAnchorDay = 29,
        )
        val chain = spawnChain(feb29, 4)
        assertEquals(
            listOf(
                LocalDateTime.of(2025, 2, 28, 9, 0),
                LocalDateTime.of(2026, 2, 28, 9, 0),
                LocalDateTime.of(2027, 2, 28, 9, 0),
                LocalDateTime.of(2028, 2, 29, 9, 0),
            ),
            chain.map { local(it.dueAt!!) },
        )
        assertTrue(chain.all { it.repeatAnchorDay == 29 })
    }

    @Test
    fun lateCompletionStepsForwardKeepingAnchor() {
        // Feb 28 occurrence of a Jan 31 series, completed Apr 1:
        // Mar 31 is already past, so next is Apr 30 (anchor 31 clamped),
        // not Apr 28.
        val feb28 = Task(
            id = "rent",
            title = "Rent",
            dueAt = millis(LocalDateTime.of(2027, 2, 28, 0, 0)),
            hasDueTime = false,
            createdAt = 1000L,
            repeatFrequency = RepeatFrequency.MONTHLY,
            repeatInterval = 1,
            repeatAnchorDay = 31,
        )
        val late = nextOccurrenceTask(
            completed = feb28,
            now = millis(LocalDateTime.of(2027, 4, 1, 12, 0)),
            zone = utc,
            newId = "next",
        )!!
        assertEquals(LocalDate.of(2027, 4, 30), local(late.dueAt!!).toLocalDate())
        assertEquals(31, late.repeatAnchorDay)

        // Completed Mar 30 instead: Mar 31 is still ahead.
        val justInTime = nextOccurrenceTask(
            completed = feb28,
            now = millis(LocalDateTime.of(2027, 3, 30, 12, 0)),
            zone = utc,
            newId = "next",
        )!!
        assertEquals(LocalDate.of(2027, 3, 31), local(justInTime.dueAt!!).toLocalDate())
    }

    @Test
    fun nullAnchorDerivesFromCurrentDueDayAtSpawn() {
        // Pre-anchor Jan 31 task: derives 31, so Feb 28 -> Mar 31.
        val jan31NoAnchor = Task(
            id = "old-1",
            title = "Old monthly",
            dueAt = millis(LocalDateTime.of(2027, 1, 31, 0, 0)),
            hasDueTime = false,
            createdAt = 1000L,
            repeatFrequency = RepeatFrequency.MONTHLY,
            repeatInterval = 1,
            repeatAnchorDay = null,
        )
        val chain = spawnChain(jan31NoAnchor, 2)
        assertEquals(LocalDate.of(2027, 2, 28), local(chain[0].dueAt!!).toLocalDate())
        assertEquals(31, chain[0].repeatAnchorDay)
        assertEquals(LocalDate.of(2027, 3, 31), local(chain[1].dueAt!!).toLocalDate())

        // Pre-anchor task already clamped to Feb 28 can only derive 28.
        val feb28NoAnchor = jan31NoAnchor.copy(
            id = "old-2",
            dueAt = millis(LocalDateTime.of(2027, 2, 28, 0, 0)),
        )
        val derived = spawnChain(feb28NoAnchor, 1).single()
        assertEquals(LocalDate.of(2027, 3, 28), local(derived.dueAt!!).toLocalDate())
        assertEquals(28, derived.repeatAnchorDay)
    }

    @Test
    fun resolveAnchorPreservesOnEditAndReanchorsOnDueChange() {
        val feb28Due = millis(LocalDateTime.of(2027, 2, 28, 0, 0))
        val existing = Task(
            id = "rent",
            title = "Rent",
            dueAt = feb28Due,
            hasDueTime = false,
            createdAt = 1000L,
            repeatFrequency = RepeatFrequency.MONTHLY,
            repeatInterval = 1,
            repeatAnchorDay = 31,
            spawnedFromId = "jan-occurrence",
        )
        // Editing (title/interval) with the due date unchanged keeps 31.
        assertEquals(
            31,
            resolveRepeatAnchorDay(RepeatFrequency.MONTHLY, feb28Due, existing, utc),
        )
        // Moving the due date re-anchors to the new due day.
        assertEquals(
            15,
            resolveRepeatAnchorDay(
                RepeatFrequency.MONTHLY,
                millis(LocalDateTime.of(2027, 3, 15, 0, 0)),
                existing,
                utc,
            ),
        )
        // Daily/weekly/none store no anchor.
        assertNull(resolveRepeatAnchorDay(RepeatFrequency.WEEKLY, feb28Due, existing, utc))
        assertNull(resolveRepeatAnchorDay(RepeatFrequency.NONE, feb28Due, existing, utc))
        assertNull(resolveRepeatAnchorDay(RepeatFrequency.MONTHLY, null, existing, utc))
        // A brand-new monthly task anchors to its due day.
        assertEquals(
            31,
            resolveRepeatAnchorDay(
                RepeatFrequency.MONTHLY,
                millis(LocalDateTime.of(2027, 1, 31, 0, 0)),
                null,
                utc,
            ),
        )
    }

    private class FakeTaskDao : TaskDao {
        private val items = LinkedHashMap<String, Task>()
        private val flow = MutableStateFlow<List<Task>>(emptyList())

        override fun observeAll(): Flow<List<Task>> = flow

        override suspend fun getAll(): List<Task> = items.values.toList()

        override suspend fun getSpawnedFrom(spawnedFromId: String): List<Task> =
            items.values.filter { it.spawnedFromId == spawnedFromId }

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
