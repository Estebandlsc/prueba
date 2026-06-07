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
package org.isoron.uhabits.core.database.migrations

import kotlinx.coroutines.test.runTest
import org.isoron.platform.io.Database
import org.isoron.platform.io.query
import org.isoron.platform.io.run
import org.isoron.uhabits.core.BaseUnitTest
import kotlin.test.Test
import kotlin.test.assertEquals

class Version26Test : BaseUnitTest() {

    private lateinit var db: Database

    private fun dbTest(block: suspend () -> Unit) = runTest {
        db = buildMemoryDatabase()
        block()
    }

    @Test
    fun testMigrateTo26CreatesHabitGroupsTable() = dbTest {
        var count = -1
        db.query("select count(*) from HabitGroups") { stmt ->
            count = stmt.getInt(0)
        }
        assertEquals(0, count)
    }

    @Test
    fun testMigrateTo26AddsGroupUUIDColumnToHabits() = dbTest {
        db.query("select group_uuid from Habits") {}
    }

    @Test
    fun testMigrateTo26AllowsInsertingNestedGroups() = dbTest {
        db.run(
            "insert into HabitGroups(uuid, name, position, parent_uuid) " +
                "values ('parent-uuid', 'Workout', 0, null)"
        )
        db.run(
            "insert into HabitGroups(uuid, name, position, parent_uuid) " +
                "values ('child-uuid', 'Leg day', 0, 'parent-uuid')"
        )

        var childParent: String? = null
        db.query("select parent_uuid from HabitGroups where uuid = 'child-uuid'") { stmt ->
            childParent = stmt.getTextOrNull(0)
        }
        assertEquals("parent-uuid", childParent)
    }
}
