package com.wanglei.regularlife.ui.ideas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wanglei.regularlife.ReminderApp
import com.wanglei.regularlife.data.entity.Idea
import com.wanglei.regularlife.data.repository.IdeaRepository
import com.wanglei.regularlife.util.IdeaTagger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class IdeasViewModel(app: Application) : AndroidViewModel(app) {

    private val repo: IdeaRepository = (app as ReminderApp).ideaRepository

    val ideas: StateFlow<List<Idea>> = repo.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(content: String, existing: Idea? = null) = viewModelScope.launch(Dispatchers.IO) {
        val trimmed = content.trim()
        if (trimmed.isBlank()) return@launch
        if (existing == null) {
            val tags = IdeaTagger.suggestTags(trimmed).joinToString(",")
            repo.insert(Idea(content = trimmed, tags = tags))
        } else {
            // 编辑路径：保留既有 tags，由用户在 chip UI 上手动增删
            repo.update(existing.copy(content = trimmed))
        }
    }

    fun updateTags(id: Long, tags: List<String>) = viewModelScope.launch(Dispatchers.IO) {
        repo.updateTags(id, tags.joinToString(","))
    }

    fun togglePin(idea: Idea) = viewModelScope.launch(Dispatchers.IO) {
        repo.setPinned(idea.id, !idea.pinned)
    }

    fun archive(idea: Idea) = viewModelScope.launch(Dispatchers.IO) {
        repo.setArchived(idea.id, true)
    }

    fun delete(idea: Idea) = viewModelScope.launch(Dispatchers.IO) {
        repo.deleteById(idea.id)
    }
}
