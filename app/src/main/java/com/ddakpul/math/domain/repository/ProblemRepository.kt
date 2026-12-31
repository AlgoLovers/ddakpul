package com.ddakpul.math.domain.repository

import com.ddakpul.math.domain.model.Problem
import com.ddakpul.math.domain.model.ProblemGroup

/**
 * 내장 문제은행에 대한 단일 진실 공급원. 구현체(Room + 시딩)는 data 계층에 있고,
 * domain은 이 인터페이스에만 의존한다.
 */
interface ProblemRepository {
    /** 추천 단위인 그룹으로 묶어 전체 문제를 돌려준다. */
    suspend fun getAllGroups(): List<ProblemGroup>

    suspend fun getProblem(id: String): Problem?

    /**
     * 앱에는 있지만 내지 않는 문제 — 지금 언어로 보여 줄 수 없거나(영어에서의 한국어 전용 문제),
     * 같은 문제가 또 있어 한쪽만 내는 경우.
     * 화면에 내면 안 되고, 이미 푼 기록을 영역·난이도별로 셀 때만 쓴다.
     */
    suspend fun getHiddenProblems(): List<Problem>
}
