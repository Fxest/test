package com.mayo.browser

import android.os.Bundle
import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import org.mozilla.geckoview.GeckoView

class MainActivity : ComponentActivity() {
    private val vm: BrowserViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                Surface(Modifier.fillMaxSize()) { BrowserScreen(vm) }
            }
        }
    }
}

@Composable
private fun BrowserScreen(vm: BrowserViewModel) {
    val state by vm.state.collectAsState()
    val tab = state.current
    var showTabs by remember { mutableStateOf(false) }
    var text by remember(tab.id, tab.url) { mutableStateOf(tab.url) }
    val focus = LocalFocusManager.current

    BackHandler(showTabs || tab.canBack || tab.url.isNotEmpty()) {
        when { showTabs -> showTabs = false; tab.canBack -> vm.back(); else -> vm.home() }
    }

    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                showTabs -> LazyColumn(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(state.tabs, key = { it.id }) { item ->
                        Row(
                            Modifier.fillMaxWidth().glass().clickable { vm.select(item.id); showTabs = false }.padding(start = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(item.title.ifEmpty { item.url.ifEmpty { "Beranda" } }, Modifier.weight(1f), maxLines = 1)
                            TextButton({ vm.close(item.id) }) { Text("✕") }
                        }
                    }
                    item { Button({ vm.newTab(); showTabs = false }) { Text("+ Tab baru") } }
                }
                tab.crashed -> Button({ vm.restore() }, Modifier.align(Alignment.Center)) { Text("Tab berhenti. Muat ulang") }
                tab.url.isEmpty() -> Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Mayo Browser", style = MaterialTheme.typography.headlineMedium)
                    listOf("DuckDuckGo" to "duckduckgo.com", "Wikipedia" to "id.wikipedia.org", "YouTube" to "m.youtube.com")
                        .forEach { (name, url) ->
                            Text(name, Modifier.padding(top = 12.dp).glass().clickable { vm.go(url) }.padding(horizontal = 32.dp, vertical = 14.dp))
                        }
                }
                else -> AndroidView(
                    factory = { GeckoView(it) },
                    modifier = Modifier.fillMaxSize(),
                    update = { view ->
                        val session = vm.session(tab.id)
                        if (view.session !== session) { view.releaseSession(); view.setSession(session) }
                    },
                    onRelease = { it.releaseSession() },
                )
            }
        }
        if (tab.loading) LinearProgressIndicator({ tab.progress / 100f }, Modifier.fillMaxWidth())
        Column(Modifier.padding(8.dp).glass().padding(8.dp)) {
            OutlinedTextField(
                text, { text = it }, Modifier.fillMaxWidth(), singleLine = true,
                placeholder = { Text("Cari atau ketik alamat") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(onGo = { showTabs = false; vm.go(text); focus.clearFocus() }),
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                TextButton({ vm.back() }, enabled = tab.canBack) { Text("‹") }
                TextButton({ vm.forward() }, enabled = tab.canForward) { Text("›") }
                TextButton({ vm.reloadOrStop() }, enabled = tab.url.isNotEmpty()) { Text(if (tab.loading) "✕" else "↻") }
                TextButton({ showTabs = false; vm.home() }) { Text("⌂") }
                TextButton({ showTabs = !showTabs }) { Text("Tab ${state.tabs.size}") }
            }
        }
    }
}
