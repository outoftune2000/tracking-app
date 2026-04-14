package com.tunes.track_app

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform