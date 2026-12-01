package com.yadavjii.vidplus.ui.components

import android.net.Uri

object ThumbnailUrl {

    fun normalize(value: String?): String? {
        val raw = value?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: return null

        return try {
            val uri = Uri.parse(raw)

            if (
                (uri.scheme == "https" || uri.scheme == "http") &&
                !uri.host.isNullOrBlank()
            ) {
                raw
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }
}
