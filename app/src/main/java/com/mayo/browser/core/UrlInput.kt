package com.mayo.browser.core

import java.net.URLEncoder

object UrlInput {
    private val web = Regex("^https?://\\S+$", RegexOption.IGNORE_CASE)
    private val host = Regex(
        "^(localhost|(\\d{1,3}\\.){3}\\d{1,3}|([\\p{L}\\p{N}-]+\\.)+\\p{L}{2,})(:\\d{1,5})?([/?#]\\S*)?$",
        RegexOption.IGNORE_CASE,
    )

    /** Teks selain http(s) atau nama host selalu jadi pencarian, termasuk javascript: dan file:. */
    fun resolve(input: String, search: String = "https://duckduckgo.com/?q="): String? {
        val text = input.trim()
        return when {
            text.isEmpty() -> null
            web.matches(text) -> text
            host.matches(text) -> "https://$text"
            else -> search + URLEncoder.encode(text, "UTF-8")
        }
    }
}
