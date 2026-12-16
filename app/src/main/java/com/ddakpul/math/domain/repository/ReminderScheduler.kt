package com.ddakpul.math.domain.repository

/**
 * 다음 학습 알림을 OS에 예약하는 포트. 구현(알람 매니저)은 바깥 계층에 있고,
 * 도메인은 "언제 울릴지"만 정한다 — 시각 계산을 단위 테스트할 수 있게 하려는 분리.
 */
interface ReminderScheduler {
    /** [triggerAtMillis](epoch ms) 즈음 한 번 울리도록 예약한다. 이전 예약은 대체된다. */
    fun scheduleAt(triggerAtMillis: Long)

    fun cancel()
}
