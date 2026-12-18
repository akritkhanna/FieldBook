package com.example.fieldbook

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform
