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
package org.isoron.uhabits.core.commands

import org.isoron.uhabits.core.BaseUnitTest
import org.isoron.uhabits.core.models.HabitGroup
import org.isoron.uhabits.core.models.HabitGroupList
import org.isoron.uhabits.core.models.HabitGroupNotFoundException
import org.isoron.uhabits.core.models.memory.MemoryHabitGroupList
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HabitGroupCommandsTest : BaseUnitTest() {
    private lateinit var groupList: HabitGroupList

    @BeforeTest
    override fun setUp() {
        super.setUp()
        groupList = MemoryHabitGroupList()
    }

    @Test
    fun testCreateHabitGroupCommand() {
        val model = HabitGroup(name = "Workout", description = "Daily routine")
        CreateHabitGroupCommand(modelFactory, groupList, model).run()

        assertEquals(1, groupList.size())
        val created = groupList.getByUUID(model.uuid)
        assertEquals("Workout", created?.name)
        assertEquals("Daily routine", created?.description)
    }

    @Test
    fun testCreateHabitGroupCommand_rejectsSelfParent() {
        val model = HabitGroup(name = "Workout")
        model.parentUUID = model.uuid

        assertFailsWith<IllegalArgumentException> {
            CreateHabitGroupCommand(modelFactory, groupList, model).run()
        }
    }

    @Test
    fun testEditHabitGroupCommand() {
        val workout = HabitGroup(name = "Workout")
        groupList.add(workout)

        val modified = HabitGroup(name = "Morning workout", description = "New description")
        EditHabitGroupCommand(groupList, workout.id!!, modified).run()

        assertEquals("Morning workout", workout.name)
        assertEquals("New description", workout.description)
    }

    @Test
    fun testEditHabitGroupCommand_habitGroupNotFound() {
        assertFailsWith<HabitGroupNotFoundException> {
            EditHabitGroupCommand(groupList, 999L, HabitGroup()).run()
        }
    }

    @Test
    fun testEditHabitGroupCommand_rejectsCycle() {
        val workout = HabitGroup(name = "Workout")
        groupList.add(workout)
        val legDay = HabitGroup(name = "Leg day", parentUUID = workout.uuid)
        groupList.add(legDay)

        // Try to make "Workout" a child of its own descendant "Leg day"
        val modified = HabitGroup()
        modified.copyFrom(workout)
        modified.parentUUID = legDay.uuid

        assertFailsWith<IllegalArgumentException> {
            EditHabitGroupCommand(groupList, workout.id!!, modified).run()
        }
    }

    @Test
    fun testDeleteHabitGroupsCommand_removesDescendantsAndUngroupsHabits() {
        val workout = HabitGroup(name = "Workout")
        groupList.add(workout)
        val legDay = HabitGroup(name = "Leg day", parentUUID = workout.uuid)
        groupList.add(legDay)
        val squats = HabitGroup(name = "Squats", parentUUID = legDay.uuid)
        groupList.add(squats)

        val habit = fixtures.createEmptyHabit()
        habitList.add(habit)
        habit.groupUUID = legDay.uuid
        habitList.update(habit)

        DeleteHabitGroupsCommand(groupList, habitList, listOf(workout)).run()

        assertEquals(0, groupList.size())
        assertNull(groupList.getByUUID(workout.uuid))
        assertNull(groupList.getByUUID(legDay.uuid))
        assertNull(groupList.getByUUID(squats.uuid))
        assertTrue(habit.groupUUID == null)
    }
}
