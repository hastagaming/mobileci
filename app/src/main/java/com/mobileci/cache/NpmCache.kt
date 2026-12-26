package com.mobileci.cache

import java.io.File

open class NpmCache {

    open fun getCachePath(): String {
        val termuxHome = System.getenv("HOME") ?: "/data/data/com.termux/files/home"
        val npmDir = File(termuxHome, ".npm")
        if (npmDir.exists()) return npmDir.absolutePath

        val userHome = System.getProperty("user.home") ?: ""
        return "$userHome/.npm"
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