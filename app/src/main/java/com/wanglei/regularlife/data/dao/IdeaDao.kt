package com.wanglei.regularlife.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.wanglei.regularlife.data.entity.Idea
import kotlinx.coroutines.flow.Flow

@Dao
interface IdeaDao {

    @Query("SELECT * FROM ideas WHERE archived = 0 ORDER BY pinned DESC, createdAt DESC")
    fun observeActive(): Flow<List<Idea>>

    @Query("SELECT * FROM ideas WHERE archived = 1 ORDER BY createdAt DESC")
    fun observeArchived(): Flow<List<Idea>>

    @Query("SELECT * FROM ideas WHERE id = :id")
    suspend fun findById(id: Long): Idea?

    @Insert
    suspend fun insert(idea: Idea): Long

    @Update
    suspend fun update(idea: Idea)

    @Delete
    suspend fun delete(idea: Idea)

    @Query("DELETE FROM ideas WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE ideas SET pinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("UPDATE ideas SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: Long, archived: Boolean)

    @Query("UPDATE ideas SET tags = :tags WHERE id = :id")
    suspend fun updateTags(id: Long, tags: String)
}
