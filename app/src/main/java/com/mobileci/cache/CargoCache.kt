package com.mobileci.cache

import java.io.File

open class CargoCache {

    open fun getCachePath(): String {
        val termuxHome = System.getenv("HOME") ?: "/data/data/com.termux/files/home"
        val cargoDir = File(termuxHome, ".cargo/registry")
        if (cargoDir.exists()) return cargoDir.absolutePath

        val cargoHome = System.getenv("CARGO_HOME")
        if (cargoHome != null) return "$cargoHome/registry"

        val userHome = System.getProperty("user.home") ?: ""
        return "$userHome/.cargo/registry"
    }

    open fun getCacheSize(): Long {
        val dir = File(getCachePath())
        if (!dir.exists()) return 0L
        return dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    }

    open fun clear(): Boolean {
        return try {
            val dir = File(getCachePath())
            if (dir.exists()) dir.deleteRecursively() else true
        } catch (e: Exception) {
            false
        }
    }
}