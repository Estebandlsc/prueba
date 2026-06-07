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

import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

/**
 * A named container that groups [Habit]s (and other [HabitGroup]s) together.
 *
 * Groups can be nested to an arbitrary depth by setting [parentUUID] to the
 * UUID of another group, which makes it possible to build routines such as
 * "Workout" (grandparent) > "Leg day" (parent) > "Squats" (habit).
 */
@OptIn(ExperimentalUuidApi::class)
data class HabitGroup(
    var color: PaletteColor = PaletteColor(8),
    var description: String = "",
    var id: Long? = null,
    var name: String = "",
    var position: Int = 0,
    var parentUUID: String? = null,
    var uuid: String? = null
) {
    init {
        if (uuid == null) this.uuid = Uuid.random().toHexString()
    }

    var observable = ModelObservable()

    val isRootGroup: Boolean
        get() = parentUUID == null

    fun copyFrom(other: HabitGroup) {
        this.color = other.color
        this.description = other.description
        // this.id should not be copied
        this.name = other.name
        this.position = other.position
        this.parentUUID = other.parentUUID
        this.uuid = other.uuid
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is HabitGroup) return false

        if (color != other.color) return false
        if (description != other.description) return false
        if (id != other.id) return false
        if (name != other.name) return false
        if (position != other.position) return false
        if (parentUUID != other.parentUUID) return false
        if (uuid != other.uuid) return false

        return true
    }

    override fun hashCode(): Int {
        var result = color.hashCode()
        result = 31 * result + description.hashCode()
        result = 31 * result + (id?.hashCode() ?: 0)
        result = 31 * result + name.hashCode()
        result = 31 * result + position
        result = 31 * result + (parentUUID?.hashCode() ?: 0)
        result = 31 * result + (uuid?.hashCode() ?: 0)
        return result
    }
}
