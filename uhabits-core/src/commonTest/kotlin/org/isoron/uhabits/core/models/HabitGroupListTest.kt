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
package org.isoron.uhabits.core.models

import org.isoron.uhabits.core.BaseUnitTest
import org.isoron.uhabits.core.models.memory.MemoryHabitGroupList
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Builds the following hierarchy:
 *
 * Workout (root, grandparent)
 *   └── Leg day (parent)
 *         ├── Squats (child)
 *         └── Lunges (child)
 *   └── Arm day (parent)
 * Reading (root)
 */
class HabitGroupListTest : BaseUnitTest() {
    private lateinit var groupList: HabitGroupList
    private lateinit var workout: HabitGroup
    private lateinit var legDay: HabitGroup
    private lateinit var armDay: HabitGroup
    private lateinit var squats: HabitGroup
    private lateinit var lunges: HabitGroup
    private lateinit var reading: HabitGroup

    @BeforeTest
    override fun setUp() {
        super.setUp()
        groupList = MemoryHabitGroupList()

        workout = HabitGroup(name = "Workout")
        groupList.add(workout)

        legDay = HabitGroup(name = "Leg day", parentUUID = workout.uuid)
        groupList.add(legDay)

        armDay = HabitGroup(name = "Arm day", parentUUID = workout.uuid)
        groupList.add(armDay)

        squats = HabitGroup(name = "Squats", parentUUID = legDay.uuid)
        groupList.add(squats)

        lunges = HabitGroup(name = "Lunges", parentUUID = legDay.uuid)
        groupList.add(lunges)

        reading = HabitGroup(name = "Reading")
        groupList.add(reading)
    }

    @Test
    fun testSize() {
        assertEquals(6, groupList.size())
    }

    @Test
    fun testAdd_assignsPositionAmongSiblings() {
        assertEquals(0, workout.position)
        assertEquals(1, reading.position)
        assertEquals(0, legDay.position)
        assertEquals(1, armDay.position)
        assertEquals(0, squats.position)
        assertEquals(1, lunges.position)
    }

    @Test
    fun testAdd_withDuplicate() {
        assertFailsWith<IllegalArgumentException> {
            groupList.add(workout)
        }
    }

    @Test
    fun testGetById() {
        assertEquals(workout, groupList.getById(workout.id!!))
        assertNull(groupList.getById(99999L))
    }

    @Test
    fun testGetByUUID() {
        assertEquals(legDay, groupList.getByUUID(legDay.uuid))
        assertNull(groupList.getByUUID("does-not-exist"))
    }

    @Test
    fun testGetChildren_rootGroups() {
        val roots = groupList.getChildren(null)
        assertEquals(listOf(workout, reading), roots)
    }

    @Test
    fun testGetChildren_nestedGroups() {
        assertEquals(listOf(legDay, armDay), groupList.getChildren(workout.uuid))
        assertEquals(listOf(squats, lunges), groupList.getChildren(legDay.uuid))
        assertEquals(emptyList(), groupList.getChildren(squats.uuid))
    }

    @Test
    fun testGetAllDescendants() {
        val descendants = groupList.getAllDescendants(workout.uuid!!)
        assertEquals(setOf(legDay, armDay, squats, lunges), descendants.toSet())
        assertEquals(4, descendants.size)

        assertEquals(listOf(squats, lunges), groupList.getAllDescendants(legDay.uuid!!))
        assertEquals(emptyList(), groupList.getAllDescendants(reading.uuid!!))
    }

    @Test
    fun testIsSameOrDescendantOf() {
        // squats is nested under legDay, which is nested under workout
        assertTrue(groupList.isSameOrDescendantOf(squats.uuid, workout.uuid!!))
        assertTrue(groupList.isSameOrDescendantOf(squats.uuid, legDay.uuid!!))
        assertTrue(groupList.isSameOrDescendantOf(squats.uuid, squats.uuid!!))
        assertFalse(groupList.isSameOrDescendantOf(workout.uuid, squats.uuid!!))
        assertFalse(groupList.isSameOrDescendantOf(reading.uuid, workout.uuid!!))
    }

    @Test
    fun testWouldCreateCycle() {
        // moving Workout under one of its own descendants should be rejected
        assertTrue(groupList.wouldCreateCycle(workout, legDay.uuid))
        assertTrue(groupList.wouldCreateCycle(workout, squats.uuid))
        // a group cannot become its own parent
        assertTrue(groupList.wouldCreateCycle(legDay, legDay.uuid))
        // moving Squats under Arm day is fine: no cycle
        assertFalse(groupList.wouldCreateCycle(squats, armDay.uuid))
        // clearing the parent (move to root) never creates a cycle
        assertFalse(groupList.wouldCreateCycle(legDay, null))
    }

    @Test
    fun testRemove() {
        groupList.remove(squats)
        assertEquals(5, groupList.size())
        assertNull(groupList.getByUUID(squats.uuid))
        assertEquals(listOf(lunges), groupList.getChildren(legDay.uuid))
    }

    @Test
    fun testReorder_withinSameParent() {
        groupList.reorder(armDay, legDay)
        assertEquals(listOf(armDay, legDay), groupList.getChildren(workout.uuid))
        assertEquals(0, armDay.position)
        assertEquals(1, legDay.position)
    }

    @Test
    fun testReorder_requiresSameParent() {
        assertFailsWith<IllegalArgumentException> {
            groupList.reorder(squats, armDay)
        }
    }
}
