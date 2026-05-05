package com.wanglei.regularlife.data.repository

import com.wanglei.regularlife.data.dao.IdeaDao
import com.wanglei.regularlife.data.entity.Idea
import kotlinx.coroutines.flow.Flow

class IdeaRepository(private val dao: IdeaDao) {

    fun observeActive(): Flow<List<Idea>> = dao.observeActive()

    fun observeArchived(): Flow<List<Idea>> = dao.observeArchived()

    suspend fun findById(id: Long): Idea? = dao.findById(id)

    suspend fun insert(idea: Idea): Long = dao.insert(idea)

    suspend fun update(idea: Idea) = dao.update(idea)

    suspend fun delete(idea: Idea) = dao.delete(idea)

    suspend fun deleteById(id: Long) = dao.deleteById(id)

    suspend fun setPinned(id: Long, pinned: Boolean) = dao.setPinned(id, pinned)

    suspend fun setArchived(id: Long, archived: Boolean) = dao.setArchived(id, archived)

    suspend fun updateTags(id: Long, tags: String) = dao.updateTags(id, tags)
}
