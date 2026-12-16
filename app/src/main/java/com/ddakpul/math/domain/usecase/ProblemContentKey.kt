package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.model.DissectionPuzzle
import com.ddakpul.math.domain.model.Problem
import com.ddakpul.math.domain.model.ProblemFigure
import com.ddakpul.math.domain.model.ProblemGroup

/**
 * 아이 눈에 "같은 문제"인지 가르는 내용 키. id가 달라도 문장(공백 정규화)·그림·보기 묶음·격자가
 * 모두 같으면 같은 문제다. 보기 순서만 섞인 문항도 같은 문제로 본다.
 *
 * 왜 필요한가: 생성 문제은행에는 id만 다르고 화면에 보이는 내용이 똑같은 문항이 있다 — 예를 들어
 * 영어 뱅크의 gen-htorder-1·2·3(이름이 A·B·C·D로 통일돼 세 문항이 글자 하나까지 같음)과
 * gen-choose2-2·4. id만으로 중복을 막으면 이런 문항이 한 학습지·한 날에 함께 나온다(2026-12 제보).
 */
internal data class ProblemContentKey(
    val statement: String,
    val figure: ProblemFigure?,
    val choices: List<String>,
    val dissection: DissectionPuzzle?,
)

private val WHITESPACE = Regex("\\s+")

internal fun Problem.contentKey(): ProblemContentKey =
    ProblemContentKey(
        statement = statement.trim().replace(WHITESPACE, " "),
        figure = figure,
        choices = choices.map { it.trim() }.sorted(),
        dissection = dissection,
    )

/**
 * [ids]에 든 문제와 내용이 같은 문제의 id까지 모두 더한 집합을 돌려준다.
 * "오늘 낸 문제 제외" 같은 id 기반 규칙을 내용 기준으로 넓힐 때 쓴다.
 */
internal fun List<ProblemGroup>.withSameContentIds(ids: Set<String>): Set<String> {
    if (ids.isEmpty()) return ids
    val all = flatMap { it.problems }
    val keys = all.filter { it.id in ids }.mapTo(mutableSetOf()) { it.contentKey() }
    if (keys.isEmpty()) return ids
    return ids + all.filter { it.contentKey() in keys }.map { it.id }
}
