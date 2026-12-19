package com.example.game.review

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * Integrates the official Google Play In-App Review API.
 * Strictly gated to >= 10 minutes of accumulated gameplay and never shown during active runs.
 */
object PlayReviewHelper {
    const val MIN_PLAYTIME_MS_FOR_REVIEW = 10L * 60L * 1000L

    fun maybeRequestInAppReview(
        activity: Activity?,
        totalTimePlayedMs: Long,
        alreadyRequested: Boolean,
        onReviewFlowAttempted: () -> Unit
    ) {
        if (activity == null || alreadyRequested || totalTimePlayedMs < MIN_PLAYTIME_MS_FOR_REVIEW) {
            return
        }
        try {
            val manager = ReviewManagerFactory.create(activity)
            val request = manager.requestReviewFlow()
            request.addOnCompleteListener { task ->
                if (task.isSuccessful) {
                    val reviewInfo = task.result
                    onReviewFlowAttempted()
                    manager.launchReviewFlow(activity, reviewInfo)
                }
            }
        } catch (_: Throwable) {
            // Gracefully no-op when Play Store services are unavailable; never show a fake dialog.
        }
    }
}
