package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.common.MILLIS_PER_DAY
import com.ddakpul.math.domain.model.ReminderSettings
import com.ddakpul.math.domain.model.StudyReminders
import com.ddakpul.math.domain.repository.ReminderScheduler
import com.ddakpul.math.domain.time.Clock

/*
 * 학습 알림의 시각 계산과 문구 순환 — 근거는 docs/PEDAGOGY.md §3.
 * - 하루 한 번만(고빈도 푸시는 주의 포화로 효과가 떨어진다, ISR 2024).
 * - 문구를 날마다 돌린다(같은 문구 반복은 효과 감소, Yancey & Settles KDD 2020).
 * - 오늘 목표를 이미 채웠으면 보내지 않는다(이미 한 아이를 재촉하지 않는다).
 * - 모든 판단은 기기 안에서 한다 — 서버·푸시 서비스 없음.
 */

private const val MILLIS_PER_MINUTE = 60_000L

/** 시각(분)을 [0, 하루) 범위로 맞춘다. */
internal fun normalizeMinuteOfDay(minuteOfDay: Int): Int = Math.floorMod(minuteOfDay, StudyReminders.MINUTES_PER_DAY)

/** [nowMillis] 이후 처음 오는 로컬 [minuteOfDay] 시각(epoch ms). 지금이 딱 그 시각이면 내일로 넘긴다. */
internal fun nextReminderMillis(
    nowMillis: Long,
    zoneOffsetMillis: Long,
    minuteOfDay: Int,
): Long {
    val localDayStart = epochDay(nowMillis, zoneOffsetMillis) * MILLIS_PER_DAY
    val candidate = localDayStart + normalizeMinuteOfDay(minuteOfDay) * MILLIS_PER_MINUTE - zoneOffsetMillis
    return if (candidate > nowMillis) candidate else candidate + MILLIS_PER_DAY
}

/** 날짜로 문구를 돌린다 — 문구가 2개 이상이면 연속된 날에는 항상 다른 문구가 나온다. */
internal fun rotatingVariant(
    day: Long,
    variantCount: Int,
): Int = if (variantCount <= 0) 0 else Math.floorMod(day, variantCount.toLong()).toInt()

/** 켜져 있으면 다음 시각으로 예약, 꺼져 있으면 예약 취소. */
internal fun applyReminderSchedule(
    settings: ReminderSettings,
    scheduler: ReminderScheduler,
    clock: Clock,
) {
    if (settings.enabled) {
        scheduler.scheduleAt(nextReminderMillis(clock.nowMillis(), clock.zoneOffsetMillis(), settings.minuteOfDay))
    } else {
        scheduler.cancel()
    }
}
