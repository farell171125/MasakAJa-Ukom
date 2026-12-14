package com.example.masakaja

import android.app.Application
import com.example.masakaja.data.network.ApiClient

class MasakAjaApp : Application() {

    override fun onCreate() {
        super.onCreate()
        ApiClient.init(this)
    }
}
