package io.appfactory.inkform.platform

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory

class PlatformInAppReviewHelper : InAppReviewHelper {
    override fun requestReviewIfEligible(activity: Activity) {
        if (activity.isFinishing || activity.isDestroyed) return
        val reviewManager = ReviewManagerFactory.create(activity)
        reviewManager.requestReviewFlow().addOnCompleteListener { task ->
            if (task.isSuccessful && !activity.isFinishing && !activity.isDestroyed) {
                reviewManager.launchReviewFlow(activity, task.result)
            }
        }
    }
}
