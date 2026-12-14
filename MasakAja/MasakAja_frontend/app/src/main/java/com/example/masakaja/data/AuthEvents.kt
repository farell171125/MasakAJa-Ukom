package com.example.masakaja.data

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow

/**
 * Event global ketika server mengembalikan 401 (token tidak valid/kadaluarsa).
 */
object AuthEvents {

    private val _unauthorized = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val unauthorized: SharedFlow<Unit> = _unauthorized

    fun notifyUnauthorized() {
        _unauthorized.tryEmit(Unit)
    }
}
