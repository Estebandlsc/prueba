package org.isoron.uhabits.core.database

import org.isoron.platform.io.Database
import org.isoron.platform.io.PreparedStatement
import org.isoron.platform.io.StepResult
import org.isoron.platform.io.queryLong
import org.isoron.platform.io.run

data class HabitGroupData(
    var id: Long? = null,
    var uuid: String? = null,
    var name: String = "",
    var description: String = "",
    var color: Int = 0,
    var position: Int = 0,
    var parentUUID: String? = null
)

class HabitGroupRepository(private val db: Database) {
    private val findAllStmt by lazy {
        db.prepareStatement(
            """SELECT id, uuid, name, description, color, position, parent_uuid
               FROM HabitGroups ORDER BY parent_uuid, position"""
        )
    }

    private val insertStmt by lazy {
        db.prepareStatement(
            """INSERT INTO HabitGroups(uuid, name, description, color, position, parent_uuid)
               VALUES (?, ?, ?, ?, ?, ?)"""
        )
    }

    private val insertWithIdStmt by lazy {
        db.prepareStatement(
            """INSERT INTO HabitGroups(id, uuid, name, description, color, position, parent_uuid)
               VALUES (?, ?, ?, ?, ?, ?, ?)"""
        )
    }

    private val updateStmt by lazy {
        db.prepareStatement(
            """UPDATE HabitGroups SET uuid=?, name=?, description=?, color=?,
               position=?, parent_uuid=? WHERE id=?"""
        )
    }

    private val deleteStmt by lazy {
        db.prepareStatement("DELETE FROM HabitGroups WHERE id = ?")
    }

    fun findAll(): List<HabitGroupData> {
        findAllStmt.reset()
        val results = mutableListOf<HabitGroupData>()
        while (findAllStmt.step() == StepResult.ROW) {
            results.add(readRow(findAllStmt))
        }
        return results
    }

    fun insert(data: HabitGroupData): Long {
        if (data.id != null) {
            insertWithIdStmt.reset()
            insertWithIdStmt.bindLong(1, data.id!!)
            bindForInsert(insertWithIdStmt, data, offset = 1)
            insertWithIdStmt.step()
            return data.id!!
        }
        insertStmt.reset()
        bindForInsert(insertStmt, data)
        insertStmt.step()
        return db.queryLong("SELECT last_insert_rowid()")
    }

    fun update(data: HabitGroupData) {
        updateStmt.reset()
        bindForInsert(updateStmt, data)
        updateStmt.bindLong(7, data.id!!)
        updateStmt.step()
    }

    fun delete(id: Long) {
        deleteStmt.reset()
        deleteStmt.bindLong(1, id)
        deleteStmt.step()
    }

    fun execSQL(sql: String) = db.run(sql)

    fun execSQL(sql: String, bind: PreparedStatement.() -> Unit) = db.run(sql, bind)

    private fun bindForInsert(stmt: PreparedStatement, data: HabitGroupData, offset: Int = 0) {
        val o = offset
        if (data.uuid != null) stmt.bindText(1 + o, data.uuid!!) else stmt.bindNull(1 + o)
        stmt.bindText(2 + o, data.name)
        stmt.bindText(3 + o, data.description)
        stmt.bindInt(4 + o, data.color)
        stmt.bindInt(5 + o, data.position)
        if (data.parentUUID != null) stmt.bindText(6 + o, data.parentUUID!!) else stmt.bindNull(6 + o)
    }

    private fun readRow(stmt: PreparedStatement): HabitGroupData {
        return HabitGroupData(
            id = stmt.getLong(0),
            uuid = stmt.getTextOrNull(1),
            name = stmt.getText(2),
            description = stmt.getText(3),
            color = stmt.getInt(4),
            position = stmt.getInt(5),
            parentUUID = stmt.getTextOrNull(6)
        )
    }
}
