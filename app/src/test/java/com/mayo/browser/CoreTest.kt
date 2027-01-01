package com.mayo.browser

import com.mayo.browser.core.*
import org.junit.Assert.*
import org.junit.Test

class CoreTest {
    @Test fun urlInput() {
        assertNull(UrlInput.resolve("  "))
        assertEquals("https://example.com/a?b=1", UrlInput.resolve("example.com/a?b=1"))
        assertEquals("http://x.id", UrlInput.resolve("http://x.id"))
        assertEquals("https://localhost:8080", UrlInput.resolve("localhost:8080"))
        assertEquals("https://duckduckgo.com/?q=resep+mayo", UrlInput.resolve("resep mayo"))
        assertTrue(UrlInput.resolve("javascript:alert(1)")!!.startsWith("https://duckduckgo.com"))
    }
    @Test fun tabs() {
        val three = BrowserState().add().add()
        assertEquals(2, three.selectedId)
        assertEquals(1, three.close(2).selectedId)
        assertEquals(2, three.close(0).selectedId)
        assertEquals(2, three.select(1).close(1).selectedId)
        val last = BrowserState().close(0)
        assertEquals(1, last.tabs.size)
        assertEquals(1, last.selectedId)
        assertEquals(three, three.close(99))
    }
}
