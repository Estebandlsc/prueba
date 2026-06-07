/*
 * Copyright (C) 2016-2025 Álinson Santos Xavier <git@axavier.org>
 *
 * This file is part of Loop Habit Tracker.
 *
 * Loop Habit Tracker is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * Loop Habit Tracker is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License for
 * more details.
 *
 * You should have received a copy of the GNU General Public License along
 * with this program. If not, see <http://www.gnu.org/licenses/>.
 */
package org.isoron.uhabits.core.models.sqlite

import kotlinx.coroutines.test.runTest
import org.isoron.uhabits.core.BaseUnitTest
import org.isoron.uhabits.core.database.HabitGroupRepository
import org.isoron.uhabits.core.models.HabitGroup
import org.isoron.uhabits.core.models.HabitGroupList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SQLiteHabitGroupListTest : BaseUnitTest() {
    private lateinit var groupList: HabitGroupList
    private lateinit var repository: HabitGroupRepository
    private lateinit var workout: HabitGroup
    private lateinit var legDay: HabitGroup

    private suspend fun initDb() {
        val db = buildMemoryDatabase()
        val factory = SQLModelFactory(db)
        modelFactory = factory
        groupList = SQLiteHabitGroupList(factory)
        repository = factory.habitGroupRepository

        workout = factory.buildHabitGroup()
        workout.name = "Workout"
        groupList.add(workout)

        legDay = factory.buildHabitGroup()
        legDay.name = "Leg day"
        legDay.parentUUID = workout.uuid
        groupList.add(legDay)
    }

    private fun dbTest(block: suspend () -> Unit) = runTest { initDb(); block() }

    @Test
    fun testAdd_persistsToDatabase() = dbTest {
        val records = repository.findAll()
        assertEquals(2, records.size)

        val persistedLegDay = records.first { it.uuid == legDay.uuid }
        assertEquals("Leg day", persistedLegDay.name)
        assertEquals(workout.uuid, persistedLegDay.parentUUID)
        assertEquals(0, persistedLegDay.position)
    }

    @Test
    fun testReload_rebuildsFromDatabase() = dbTest {
        (groupList as SQLiteHabitGroupList).reload()
        assertEquals(workout, groupList.getByUUID(workout.uuid))
        assertEquals(legDay, groupList.getByUUID(legDay.uuid))
        assertEquals(listOf(legDay), groupList.getChildren(workout.uuid))
    }

    @Test
    fun testUpdate_persistsChanges() = dbTest {
        legDay.name = "Updated leg day"
        groupList.update(legDay)

        (groupList as SQLiteHabitGroupList).reload()
        val reloaded = groupList.getByUUID(legDay.uuid)
        assertEquals("Updated leg day", reloaded?.name)
    }

    @Test
    fun testRemove_deletesFromDatabase() = dbTest {
        groupList.remove(legDay)
        assertEquals(1, repository.findAll().size)
        assertNull(groupList.getByUUID(legDay.uuid))
    }
}
