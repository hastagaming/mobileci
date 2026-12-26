package com.mobileci.cache

import java.io.File

open class GradleCache {

    open fun getCachePath(): String {
        // Check Termux home first
        val termuxHome = System.getenv("HOME") ?: "/data/data/com.termux/files/home"
        val gradleDir = File(termuxHome, ".gradle/caches")
        if (gradleDir.exists()) return gradleDir.absolutePath

        // Fallback to standard Android home
        val userHome = System.getProperty("user.home") ?: ""
        return "$userHome/.gradle/caches"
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