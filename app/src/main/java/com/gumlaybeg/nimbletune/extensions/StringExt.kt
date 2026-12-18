package com.gumlaybeg.nimbletune.extensions

import androidx.sqlite.db.SimpleSQLiteQuery
import java.net.InetSocketAddress
import java.net.InetSocketAddress.createUnresolved

inline fun <reified T : Enum<T>> String?.toEnum(defaultValue: T): T =
    if (this == null) defaultValue
    else try {
        enumValueOf(this)
    } catch (e: IllegalArgumentException) {
        defaultValue
    }

fun String.toSQLiteQuery(): SimpleSQLiteQuery = SimpleSQLiteQuery(this)

fun String.toInetSocketAddressOrNull(): InetSocketAddress? {
    val cleaned = trim()
        .removePrefix("http://")
        .removePrefix("https://")
        .removePrefix("socks5://")
        .removePrefix("socks4://")
        .removePrefix("socks://")
        .substringBefore('/')
        .trim()
    if (cleaned.isEmpty()) return null

    val host: String
    val portStr: String
    if (cleaned.startsWith("[")) {
        val closeBracket = cleaned.indexOf(']')
        if (closeBracket <= 1 || closeBracket + 1 >= cleaned.length || cleaned[closeBracket + 1] != ':') {
            return null
        }
        host = cleaned.substring(1, closeBracket).trim()
        portStr = cleaned.substring(closeBracket + 2).trim()
    } else {
        val colonIdx = cleaned.lastIndexOf(':')
        if (colonIdx <= 0 || colonIdx >= cleaned.length - 1) return null
        host = cleaned.substring(0, colonIdx).trim()
        portStr = cleaned.substring(colonIdx + 1).trim()
    }

    if (host.isEmpty()) return null
    val port = portStr.toIntOrNull() ?: return null
    if (port !in 1..65535) return null
    return createUnresolved(host, port)
}

fun String.toInetSocketAddress(): InetSocketAddress =
    toInetSocketAddressOrNull()
        ?: throw IllegalArgumentException("Invalid proxy address: $this")