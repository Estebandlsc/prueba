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

/**
 * An ordered collection of [HabitGroup]s, organized as a forest of trees.
 *
 * Each group may have a parent group (identified by [HabitGroup.parentUUID]).
 * Groups without a parent are called root groups. Since a group's parent can
 * itself have a parent, and so on, groups can be nested to an arbitrary depth
 * (parent, grandparent, great-grandparent, ...).
 */
abstract class HabitGroupList : Iterable<HabitGroup> {
    open val observable: ModelObservable = ModelObservable()

    /**
     * Inserts a new group in the list.
     *
     * If the id of the group is null, the list will assign it a new id, which
     * is guaranteed to be unique in the scope of the list. If id is not null,
     * the caller should make sure that the list does not already contain
     * another group with same id, otherwise a RuntimeException will be thrown.
     *
     * @param group the group to be inserted
     * @throws IllegalArgumentException if the group is already on the list.
     */
    @Throws(IllegalArgumentException::class)
    abstract fun add(group: HabitGroup)

    /**
     * Returns the group with the specified id, or null if none exists.
     */
    abstract fun getById(id: Long): HabitGroup?

    /**
     * Returns the group with the specified UUID, or null if none exists.
     */
    abstract fun getByUUID(uuid: String?): HabitGroup?

    /**
     * Returns the group that occupies a certain position among its siblings.
     *
     * @throws IndexOutOfBoundsException when the position is invalid
     */
    abstract fun getByPosition(position: Int): HabitGroup

    /**
     * Returns the index of the given group in the list, or -1 if the list
     * does not contain the group.
     */
    abstract fun indexOf(g: HabitGroup): Int

    open val isEmpty: Boolean
        get() = size() == 0

    /**
     * Removes the given group from the list.
     *
     * Any direct children (sub-groups or habits) that reference this group
     * are not modified by this operation: callers are responsible for
     * reassigning or removing them first.
     *
     * If the given group is not in the list, does nothing.
     */
    abstract fun remove(g: HabitGroup)

    /**
     * Removes all the groups from the list.
     */
    open fun removeAll() {
        val copy = toList()
        for (g in copy) remove(g)
        observable.notifyListeners()
    }

    /**
     * Changes the position of a group among its siblings (groups that share
     * the same parent).
     *
     * @param from the group that should be moved
     * @param to   the group that currently occupies the desired position
     * @throws IllegalArgumentException if [from] and [to] do not share the
     * same parent
     */
    abstract fun reorder(from: HabitGroup, to: HabitGroup)

    /**
     * Returns the number of groups in this list.
     */
    abstract fun size(): Int

    /**
     * Notifies the list that the given groups have been modified. Depending
     * on the implementation, this might trigger a write to disk.
     */
    abstract fun update(groups: List<HabitGroup>)

    open fun update(group: HabitGroup) {
        update(listOf(group))
    }

    abstract fun resort()

    /**
     * Returns the direct children of the group with the given UUID, ordered
     * by position. If [parentUUID] is null, returns the root groups (groups
     * that do not have a parent).
     */
    fun getChildren(parentUUID: String?): List<HabitGroup> {
        return filter { it.parentUUID == parentUUID }.sortedBy { it.position }
    }

    /**
     * Returns every group nested under the group with the given UUID, at any
     * depth (children, grandchildren, great-grandchildren, ...).
     */
    fun getAllDescendants(uuid: String): List<HabitGroup> {
        val result = mutableListOf<HabitGroup>()
        val pending = ArrayDeque(getChildren(uuid))
        while (pending.isNotEmpty()) {
            val group = pending.removeFirst()
            result.add(group)
            pending.addAll(getChildren(group.uuid))
        }
        return result
    }

    /**
     * Returns true if the group identified by [uuid] is the same group as, or
     * is nested (at any depth) under, the group identified by [ancestorUUID].
     */
    fun isSameOrDescendantOf(uuid: String?, ancestorUUID: String): Boolean {
        var current = uuid
        while (current != null) {
            if (current == ancestorUUID) return true
            current = getByUUID(current)?.parentUUID
        }
        return false
    }

    /**
     * Returns true if assigning [newParentUUID] as the parent of [group]
     * would create a cycle in the group hierarchy (that is, if [group] would
     * become its own ancestor).
     */
    fun wouldCreateCycle(group: HabitGroup, newParentUUID: String?): Boolean {
        if (newParentUUID == null) return false
        val groupUUID = group.uuid ?: return false
        return isSameOrDescendantOf(newParentUUID, groupUUID)
    }
}
