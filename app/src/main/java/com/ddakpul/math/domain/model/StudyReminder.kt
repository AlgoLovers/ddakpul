package com.ddakpul.math.domain.model

/**
 * 학습 알림 설정. 기본은 꺼짐 — 부모가 켜고 시각을 고른다. 하루 한 번만 울린다.
 *
 * @property minuteOfDay 로컬 자정부터 센 분(19:00 = 1140).
 * @property promptAnswered 홈의 "알림 받을까요?" 안내에 이미 답했는지(켰든 거절했든). 한 번 답하면 다시 묻지 않는다.
 */
data class ReminderSettings(
    val enabled: Boolean = false,
    val minuteOfDay: Int = StudyReminders.DEFAULT_MINUTE_OF_DAY,
    val promptAnswered: Boolean = false,
)

object StudyReminders {
    private const val MINUTES_PER_HOUR = 60

    /** 기본 알림 시각 저녁 7시 — 하교·저녁 식사 뒤, 부모가 함께 있을 가능성이 높은 시간대. */
    const val DEFAULT_MINUTE_OF_DAY = 19 * MINUTES_PER_HOUR

    /** 하루의 분. [ReminderSettings.minuteOfDay]의 유효 범위는 0 until 이 값. */
    const val MINUTES_PER_DAY = 24 * MINUTES_PER_HOUR
}

/** 알림이 울릴 시각에 무엇을 보여 줄지 — 도메인이 정하고 화면 계층이 문구로 옮긴다. */
sealed interface ReminderDecision {
    /** 보내지 않는다(알림 꺼짐, 또는 오늘 목표를 이미 채움). */
    data object Skip : ReminderDecision

    /** 오늘 아직 한 문제도 안 풀었다. [variant]번째 시작 문구를 쓴다. */
    data class Start(
        val goal: Int,
        val variant: Int,
    ) : ReminderDecision

    /** 오늘 조금 풀었지만 목표까지 [remaining]문제 남았다. */
    data class Continue(
        val remaining: Int,
        val variant: Int,
    ) : ReminderDecision
}
