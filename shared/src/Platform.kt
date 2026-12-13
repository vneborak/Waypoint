package com.vlad.neborak.waypoint

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
