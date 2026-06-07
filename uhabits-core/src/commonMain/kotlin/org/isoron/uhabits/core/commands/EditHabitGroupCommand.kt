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
import org.isoron.uhabits.core.models.HabitGroupNotFoundException

data class EditHabitGroupCommand(
    val groupList: HabitGroupList,
    val groupId: Long,
    val modified: HabitGroup
) : Command {
    override fun run() {
        val group = groupList.getById(groupId) ?: throw HabitGroupNotFoundException()
        require(!groupList.wouldCreateCycle(group, modified.parentUUID)) {
            "a group cannot be moved inside one of its own descendants"
        }
        group.copyFrom(modified)
        groupList.update(group)
        group.observable.notifyListeners()
    }
}
