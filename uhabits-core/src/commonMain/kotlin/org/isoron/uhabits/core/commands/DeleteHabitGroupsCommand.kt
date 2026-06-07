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

import org.isoron.uhabits.core.models.HabitGroup
import org.isoron.uhabits.core.models.HabitGroupList
import org.isoron.uhabits.core.models.HabitList

/**
 * Deletes the selected groups, together with every sub-group nested under
 * them (at any depth). Habits that belonged to one of the deleted groups are
 * not deleted: they simply become ungrouped.
 */
data class DeleteHabitGroupsCommand(
    val groupList: HabitGroupList,
    val habitList: HabitList,
    val selected: List<HabitGroup>
) : Command {
    override fun run() {
        val toDelete = LinkedHashSet<HabitGroup>()
        for (group in selected) {
            toDelete.add(group)
            group.uuid?.let { toDelete.addAll(groupList.getAllDescendants(it)) }
        }

        val deletedUUIDs = toDelete.mapNotNull { it.uuid }.toSet()
        val orphanedHabits = habitList.filter { it.groupUUID in deletedUUIDs }
        for (habit in orphanedHabits) habit.groupUUID = null
        if (orphanedHabits.isNotEmpty()) habitList.update(orphanedHabits)

        for (group in toDelete) groupList.remove(group)
    }
}
