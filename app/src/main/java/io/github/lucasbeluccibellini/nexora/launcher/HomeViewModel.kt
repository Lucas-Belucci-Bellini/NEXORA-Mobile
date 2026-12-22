package io.github.lucasbeluccibellini.nexora.launcher

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HomeState(
    val loading: Boolean = true,
    val apps: List<AppEntry> = emptyList(),
    val favoriteIds: List<String> = emptyList(),
    val drawerOpen: Boolean = false,
    val query: String = "",
) {
    /** Um app fixado que sumiu fica guardado: ele volta sozinho se for reinstalado. */
    val favorites: List<AppEntry> = favoriteIds.mapNotNull { id -> apps.find { it.id == id } }
    val results: List<AppEntry> = searchByLabel(apps, query) { it.label }
}

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppRepository(application)
    private val store = FavoritesStore(application)
    private val mutableState = MutableStateFlow(HomeState(favoriteIds = store.read()))
    val state: StateFlow<HomeState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.changes().onStart { emit(Unit) }.conflate().collect {
                val apps = withContext(Dispatchers.IO) { repository.load() }
                mutableState.update { it.copy(loading = false, apps = apps) }
            }
        }
    }

    fun openDrawer() = mutableState.update { it.copy(drawerOpen = true) }

    fun closeDrawer() = mutableState.update { it.copy(drawerOpen = false, query = "") }

    fun search(query: String) = mutableState.update { it.copy(query = query) }

    /** Devolve false quando a tela inicial já está cheia. */
    fun toggleFavorite(app: AppEntry): Boolean {
        val current = mutableState.value.favoriteIds
        // Apps desinstalados não podem ocupar vaga para sempre.
        val installed = mutableState.value.apps.map { it.id }.toSet()
        val base = if (current.size >= MAX_FAVORITES) current.filter { it in installed } else current
        val updated = toggleFavorite(base, app.id) ?: return false
        store.write(updated)
        mutableState.update { it.copy(favoriteIds = updated) }
        return true
    }

    fun open(app: AppEntry): Boolean = repository.open(app)

    fun openInfo(app: AppEntry): Boolean = repository.openInfo(app)
}
