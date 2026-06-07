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
package org.isoron.uhabits.core.models.memory

import org.isoron.platform.Synchronized
import org.isoron.uhabits.core.models.HabitGroup
import org.isoron.uhabits.core.models.HabitGroupList

/**
 * In-memory implementation of [HabitGroupList].
 */
open class MemoryHabitGroupList : HabitGroupList() {
    private val list = mutableListOf<HabitGroup>()

    @Synchronized
    @Throws(IllegalArgumentException::class)
    override fun add(group: HabitGroup) {
        require(!list.contains(group)) { "group already added" }
        val id = group.id
        if (id != null && getById(id) != null) throw RuntimeException("duplicate id")
        if (id == null) group.id = list.size.toLong()
        group.position = getChildren(group.parentUUID).size
        list.add(group)
        observable.notifyListeners()
    }

    @Synchronized
    override fun getById(id: Long): HabitGroup? {
        for (g in list) {
            checkNotNull(g.id)
            if (g.id == id) return g
        }
        return null
    }

    @Synchronized
    override fun getByUUID(uuid: String?): HabitGroup? {
        for (g in list) if (g.uuid == uuid) return g
        return null
    }

    @Synchronized
    override fun getByPosition(position: Int): HabitGroup {
        return list[position]
    }

    @Synchronized
    override fun indexOf(g: HabitGroup): Int {
        return list.indexOf(g)
    }

    @Synchronized
    override fun iterator(): Iterator<HabitGroup> {
        return list.toMutableList().iterator()
    }

    @Synchronized
    override fun remove(g: HabitGroup) {
        list.remove(g)
        observable.notifyListeners()
    }

    @Synchronized
    override fun reorder(from: HabitGroup, to: HabitGroup) {
        require(from.parentUUID == to.parentUUID) {
            "groups must share the same parent to be reordered"
        }
        require(indexOf(from) >= 0) { "list does not contain (from) group" }
        require(indexOf(to) >= 0) { "list does not contain (to) group" }
        val fromPos = from.position
        val toPos = to.position
        val siblings = getChildren(from.parentUUID)
        if (toPos < fromPos) {
            for (g in siblings) if (g.position in toPos until fromPos) g.position++
        } else {
            for (g in siblings) if (g.position in (fromPos + 1)..toPos) g.position--
        }
        from.position = toPos
        observable.notifyListeners()
    }

    @Synchronized
    override fun size(): Int {
        return list.size
    }

    @Synchronized
    override fun update(groups: List<HabitGroup>) {
        observable.notifyListeners()
    }

    @Synchronized
    override fun resort() {
        list.sortWith(compareBy({ it.parentUUID ?: "" }, { it.position }))
        observable.notifyListeners()
    }
}
