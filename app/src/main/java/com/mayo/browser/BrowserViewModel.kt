package com.mayo.browser

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import com.mayo.browser.core.*
import kotlinx.coroutines.flow.*
import org.mozilla.geckoview.*
import org.mozilla.geckoview.GeckoSession.*

private object Engine {
    private var runtime: GeckoRuntime? = null
    fun get(context: Context) =
        runtime ?: GeckoRuntime.create(context.applicationContext).also { runtime = it }
}

class BrowserViewModel(app: Application) : AndroidViewModel(app) {
    private val _state = MutableStateFlow(BrowserState())
    val state = _state.asStateFlow()
    private val sessions = HashMap<Int, GeckoSession>()

    private fun edit(id: Int, change: (Tab) -> Tab) = _state.update { it.update(id, change) }

    fun session(id: Int): GeckoSession = sessions[id] ?: create(id).also { s ->
        s.open(Engine.get(getApplication()))
        state.value.tabs.firstOrNull { it.id == id }?.url?.takeIf { it.isNotEmpty() }?.let { s.loadUri(it) }
    }

    private fun create(id: Int) = GeckoSession().also { s ->
        sessions[id] = s
        s.navigationDelegate = object : NavigationDelegate {
            override fun onLocationChange(
                session: GeckoSession, url: String?,
                perms: MutableList<PermissionDelegate.ContentPermission>, hasUserGesture: Boolean,
            ) { if (url != null && url != "about:blank") edit(id) { it.copy(url = url) } }
            override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) =
                edit(id) { it.copy(canBack = canGoBack) }
            override fun onCanGoForward(session: GeckoSession, canGoForward: Boolean) =
                edit(id) { it.copy(canForward = canGoForward) }
            override fun onNewSession(session: GeckoSession, uri: String): GeckoResult<GeckoSession> {
                _state.update { it.add() }
                val newId = state.value.selectedId
                edit(newId) { it.copy(url = uri) }
                return GeckoResult.fromValue(create(newId)) // Gecko yang membuka sesi ini
            }
        }
        s.progressDelegate = object : ProgressDelegate {
            override fun onPageStart(session: GeckoSession, url: String) =
                edit(id) { it.copy(loading = true, progress = 0) }
            override fun onPageStop(session: GeckoSession, success: Boolean) =
                edit(id) { it.copy(loading = false) }
            override fun onProgressChange(session: GeckoSession, progress: Int) =
                edit(id) { it.copy(progress = progress) }
        }
        s.contentDelegate = object : ContentDelegate {
            override fun onTitleChange(session: GeckoSession, title: String?) =
                edit(id) { it.copy(title = title.orEmpty()) }
            override fun onCrash(session: GeckoSession) = lost(id)
            override fun onKill(session: GeckoSession) = lost(id)
        }
    }

    private fun drop(id: Int) { sessions.remove(id)?.close() }
    private fun lost(id: Int) { drop(id); edit(id) { it.copy(crashed = true, loading = false) } }
    private fun activate() = sessions.forEach { (id, s) -> s.setActive(id == state.value.selectedId) }

    fun go(input: String) {
        val url = UrlInput.resolve(input) ?: return
        val id = state.value.selectedId
        edit(id) { it.copy(url = url, crashed = false) }
        sessions[id]?.loadUri(url) ?: session(id)
    }
    fun restore() = edit(state.value.selectedId) { it.copy(crashed = false) }
    fun back() { sessions[state.value.selectedId]?.goBack() }
    fun forward() { sessions[state.value.selectedId]?.goForward() }
    fun reloadOrStop() {
        val tab = state.value.current
        sessions[tab.id]?.let { if (tab.loading) it.stop() else it.reload() }
    }
    fun home() {
        val id = state.value.selectedId
        drop(id)
        edit(id) { Tab(id) }
    }
    fun newTab() { _state.update { it.add() }; activate() }
    fun select(id: Int) { _state.update { it.select(id) }; activate() }
    fun close(id: Int) { drop(id); _state.update { it.close(id) }; activate() }

    override fun onCleared() { sessions.values.forEach { it.close() }; sessions.clear() }
}
