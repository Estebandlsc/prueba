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

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class HabitGroupTest {
    @Test
    fun testConstructor_assignsRandomUUID() {
        val g1 = HabitGroup()
        val g2 = HabitGroup()
        assertNotNull(g1.uuid)
        assertNotNull(g2.uuid)
        assertNotEquals(g1.uuid, g2.uuid)
    }

    @Test
    fun testConstructor_keepsProvidedUUID() {
        val group = HabitGroup(uuid = "my-uuid")
        assertEquals("my-uuid", group.uuid)
    }

    @Test
    fun testIsRootGroup() {
        val root = HabitGroup(name = "Workout")
        val child = HabitGroup(name = "Leg day", parentUUID = root.uuid)
        assertTrue(root.isRootGroup)
        assertNull(root.parentUUID)
        assertTrue(!child.isRootGroup)
        assertEquals(root.uuid, child.parentUUID)
    }

    @Test
    fun testCopyFrom() {
        val original = HabitGroup(
            name = "Workout",
            description = "Daily exercise routine",
            color = PaletteColor(5),
            position = 2,
            parentUUID = "parent-uuid"
        )
        val copy = HabitGroup(id = 100L)
        copy.copyFrom(original)

        assertEquals(original.name, copy.name)
        assertEquals(original.description, copy.description)
        assertEquals(original.color, copy.color)
        assertEquals(original.position, copy.position)
        assertEquals(original.parentUUID, copy.parentUUID)
        assertEquals(original.uuid, copy.uuid)
        // id should not be copied
        assertEquals(100L, copy.id)
    }

    @Test
    fun testEqualsAndHashCode() {
        val g1 = HabitGroup(name = "Workout", uuid = "uuid-1")
        val g2 = HabitGroup(name = "Workout", uuid = "uuid-1")
        val g3 = HabitGroup(name = "Reading", uuid = "uuid-2")

        assertEquals(g1, g2)
        assertEquals(g1.hashCode(), g2.hashCode())
        assertNotEquals(g1, g3)
    }
}
