package com.ddakpul.math.core.common

import android.app.Activity
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * 구글 플레이의 후기 창을 부탁하고, 기다리지 않고 [onDone]으로 원래 가려던 곳에 간다.
 * 실제로 띄울지와 얼마나 자주 띄울지는 플레이가 정하고 결과도 알려 주지 않는다.
 * 별점을 고르게 하거나 미리 묻는 화면은 정책 위반이라 두지 않는다.
 */
fun Activity.requestInAppReview(onDone: () -> Unit) {
    val manager = ReviewManagerFactory.create(this)
    manager.requestReviewFlow().addOnCompleteListener { request ->
        if (!request.isSuccessful || isFinishing) return@addOnCompleteListener
        manager.launchReviewFlow(this, request.result)
    }
    onDone()
}
