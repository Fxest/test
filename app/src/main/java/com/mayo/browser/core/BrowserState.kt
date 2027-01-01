package com.mayo.browser.core

data class Tab(
    val id: Int, val url: String = "", val title: String = "",
    val progress: Int = 0, val loading: Boolean = false,
    val canBack: Boolean = false, val canForward: Boolean = false,
    val crashed: Boolean = false,
)

data class BrowserState(
    val tabs: List<Tab> = listOf(Tab(0)), val selectedId: Int = 0, val nextId: Int = 1,
) {
    val current: Tab get() = tabs.first { it.id == selectedId }
    fun add() = copy(tabs = tabs + Tab(nextId), selectedId = nextId, nextId = nextId + 1)
    fun select(id: Int) = if (tabs.any { it.id == id }) copy(selectedId = id) else this
    fun update(id: Int, change: (Tab) -> Tab) =
        copy(tabs = tabs.map { if (it.id == id) change(it) else it })

    fun close(id: Int): BrowserState {
        val index = tabs.indexOfFirst { it.id == id }
        if (index < 0) return this
        val rest = tabs.filterNot { it.id == id }
        if (rest.isEmpty()) return copy(tabs = listOf(Tab(nextId)), selectedId = nextId, nextId = nextId + 1)
        val selected = if (id == selectedId) rest[minOf(index, rest.lastIndex)].id else selectedId
        return copy(tabs = rest, selectedId = selected)
    }
}
