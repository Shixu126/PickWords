package com.shixu.pickwords.domain

import kotlin.math.max

object StudyLimits {

    fun remaining(limit: Int, usedToday: Int): Int {
        if (limit <= 0) return 0
        return max(0, limit - max(0, usedToday))
    }

    fun isNewLimitReached(limit: Int, learnedToday: Int): Boolean =
        remaining(limit, learnedToday) == 0

    fun isReviewLimitReached(limit: Int, reviewedToday: Int): Boolean =
        remaining(limit, reviewedToday) == 0

    fun newProgress(limit: Int, learnedToday: Int): Float {
        if (limit <= 0) return 1f
        return (learnedToday.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    }

    fun reviewProgress(limit: Int, reviewedToday: Int): Float {
        if (limit <= 0) return 1f
        return (reviewedToday.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
    }
}
