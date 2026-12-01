package com.yadavjii.vidplus.data

import android.content.Context

class VidPlayContainer(context: Context) {
    private val database = VidPlayDatabase.getInstance(
        context.applicationContext
    )

    val repository = VidPlayRepository(database)
}
