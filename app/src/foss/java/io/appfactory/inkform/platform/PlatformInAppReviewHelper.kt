package io.appfactory.inkform.platform

import android.app.Activity

class PlatformInAppReviewHelper : InAppReviewHelper {
    override fun requestReviewIfEligible(activity: Activity) {
        // No-op in FOSS flavor (zero Play Services).
    }
}
