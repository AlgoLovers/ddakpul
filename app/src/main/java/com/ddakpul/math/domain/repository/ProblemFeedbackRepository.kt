package com.ddakpul.math.domain.repository

import com.ddakpul.math.domain.model.ExcludedProblem
import kotlinx.coroutines.flow.Flow

/** 문제에 대한 사용자 피드백(제외 표시) 저장소. */
interface ProblemFeedbackRepository {
    suspend fun exclude(
        problemId: String,
        reason: String?,
        timestampMillis: Long,
    )

    /** 제외를 풀어 다시 출제될 수 있게 한다. 제외한 적이 없으면 아무 일도 하지 않는다. */
    suspend fun restore(problemId: String)

    /** 제외를 모두 푼다(학습 기록 초기화). */
    suspend fun restoreAll()

    /** 추천·학습지에서 걸러낼 제외 문제 ID 집합. */
    suspend fun getExcludedIds(): Set<String>

    /** 내보내기용 전체 제외 목록(제외 시각 오름차순). */
    suspend fun getAllExclusions(): List<ExcludedProblem>

    /** 설정 화면에 보여줄 제외 문제 수 스트림. */
    fun observeExcludedCount(): Flow<Int>
}
