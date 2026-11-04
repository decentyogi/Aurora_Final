package com.example.web

import android.content.Context

object WebAssets {

    private var cachedIndexHtml: ByteArray? = null

    fun getIndexHtml(context: Context): ByteArray {
        cachedIndexHtml?.let { return it }
        return try {
            context.assets.open("web/index.html").use { input ->
                input.readBytes().also { cachedIndexHtml = it }
            }
        } catch (_: Exception) {
            "<html><body><h1>Aurora Music Server</h1></body></html>".toByteArray(Charsets.UTF_8)
        }
    }
}
