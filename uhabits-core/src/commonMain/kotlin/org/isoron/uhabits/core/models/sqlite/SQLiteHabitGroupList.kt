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

import me.tatarka.inject.annotations.Inject
import org.isoron.platform.Synchronized
import org.isoron.uhabits.core.database.HabitGroupData
import org.isoron.uhabits.core.database.HabitGroupRepository
import org.isoron.uhabits.core.models.HabitGroup
import org.isoron.uhabits.core.models.HabitGroupList
import org.isoron.uhabits.core.models.ModelFactory
import org.isoron.uhabits.core.models.PaletteColor
import org.isoron.uhabits.core.models.memory.MemoryHabitGroupList

/**
 * Implementation of a [HabitGroupList] that is backed by SQLite.
 */
@Inject
class SQLiteHabitGroupList(modelFactory: ModelFactory) : HabitGroupList() {
    private val repository: HabitGroupRepository = (modelFactory as SQLModelFactory).habitGroupRepository
    private val list: MemoryHabitGroupList = MemoryHabitGroupList()
    private var loaded = false

    private fun loadRecords() {
        if (loaded) return
        loaded = true
        list.removeAll()
        for (rec in repository.findAll()) {
            val g = HabitGroup()
            copyTo(rec, g)
            // MemoryHabitGroupList.add() reassigns the position based on the
            // number of siblings already loaded; restore the persisted value
            // afterwards so that data loaded from the database is preserved
            // exactly, even if it is temporarily inconsistent.
            val persistedPosition = g.position
            list.add(g)
            g.position = persistedPosition
        }
    }

    @Synchronized
    override fun add(group: HabitGroup) {
        loadRecords()
        require(list.indexOf(group) < 0) { "group already added" }
        group.position = getChildren(group.parentUUID).size
        val data = copyFrom(group)
        val id = repository.insert(data)
        group.id = id
        list.add(group)
        observable.notifyListeners()
    }

    @Synchronized
    override fun getById(id: Long): HabitGroup? {
        loadRecords()
        return list.getById(id)
    }

    @Synchronized
    override fun getByUUID(uuid: String?): HabitGroup? {
        loadRecords()
        return list.getByUUID(uuid)
    }

    @Synchronized
    override fun getByPosition(position: Int): HabitGroup {
        loadRecords()
        return list.getByPosition(position)
    }

    @Synchronized
    override fun indexOf(g: HabitGroup): Int {
        loadRecords()
        return list.indexOf(g)
    }

    @Synchronized
    override fun iterator(): Iterator<HabitGroup> {
        loadRecords()
        return list.iterator()
    }

    @Synchronized
    override fun remove(g: HabitGroup) {
        loadRecords()
        list.remove(g)
        repository.delete(g.id!!)
        rebuildOrder()
        observable.notifyListeners()
    }

    @Synchronized
    override fun removeAll() {
        list.removeAll()
        repository.execSQL("delete from HabitGroups")
        observable.notifyListeners()
    }

    @Synchronized
    override fun reorder(from: HabitGroup, to: HabitGroup) {
        loadRecords()
        list.reorder(from, to)
        for (g in getChildren(from.parentUUID)) repository.update(copyFrom(g))
        observable.notifyListeners()
    }

    @Synchronized
    override fun size(): Int {
        loadRecords()
        return list.size()
    }

    @Synchronized
    override fun update(groups: List<HabitGroup>) {
        loadRecords()
        for (g in groups) repository.update(copyFrom(g))
        observable.notifyListeners()
    }

    @Synchronized
    override fun resort() {
        loadRecords()
        list.resort()
        observable.notifyListeners()
    }

    @Synchronized
    private fun rebuildOrder() {
        val records = repository.findAll()
        for ((_, siblings) in records.groupBy { it.parentUUID }) {
            for ((pos, rec) in siblings.withIndex()) {
                if (rec.position != pos) {
                    rec.position = pos
                    repository.update(rec)
                }
            }
        }
    }

    @Synchronized
    fun reload() {
        loaded = false
    }

    companion object {
        fun copyFrom(group: HabitGroup): HabitGroupData {
            return HabitGroupData(
                id = group.id,
                uuid = group.uuid,
                name = group.name,
                description = group.description,
                color = group.color.paletteIndex,
                position = group.position,
                parentUUID = group.parentUUID
            )
        }

        fun copyTo(data: HabitGroupData, group: HabitGroup) {
            group.id = data.id
            group.uuid = data.uuid
            group.name = data.name
            group.description = data.description
            group.color = PaletteColor(data.color)
            group.position = data.position
            group.parentUUID = data.parentUUID
        }
    }
}
