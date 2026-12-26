package com.mobileci.build

import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RetryManager @Inject constructor() {

    fun shouldRetry(currentRetryCount: Int, maxRetries: Int): Boolean {
        return maxRetries > 0 && currentRetryCount < maxRetries
    }

    fun getRetryDelayMs(retryCount: Int): Long {
        // Exponential backoff: 2^retryCount * 1000ms, capped at 30s
        val delayMs = minOf(Math.pow(2.0, retryCount.toDouble()).toLong() * 1000L, 30_000L)
        return delayMs
    }

    fun getRemainingRetries(currentRetryCount: Int, maxRetries: Int): Int {
        return maxOf(0, maxRetries - currentRetryCount)
    }

    fun isRetryExhausted(currentRetryCount: Int, maxRetries: Int): Boolean {
        return maxRetries > 0 && currentRetryCount >= maxRetries
    }
}