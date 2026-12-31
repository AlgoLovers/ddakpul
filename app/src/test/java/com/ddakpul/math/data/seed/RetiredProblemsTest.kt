package com.ddakpul.math.data.seed

import com.ddakpul.math.data.local.seed.ProblemCatalog
import com.ddakpul.math.data.local.seed.RetiredProblems
import com.ddakpul.math.data.local.seed.parseAssetProblems
import com.ddakpul.math.domain.model.Difficulty
import com.ddakpul.math.domain.model.MathArea
import com.ddakpul.math.domain.model.Problem
import com.google.common.truth.Truth.assertThat
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.File

/** 겹쳐서 멈춘 문제 목록과, 멈춘 뒤 실제로 내는 은행(수제 + 생성)의 무결성 검사. */
class RetiredProblemsTest {
    private val generated = parseAssetProblems(File("src/main/assets/problems_generated.json").readText())
    private val all = ProblemCatalog.problems + generated
    private val offered = all.filterNot { it in RetiredProblems }

    @Test
    fun retiredAndReplacementIdsExist_andReplacementIsStillOffered() {
        val ids = all.mapTo(mutableSetOf()) { it.id }
        val offeredIds = offered.mapTo(mutableSetOf()) { it.id }
        RetiredProblems.replacementById.forEach { (retired, replacement) ->
            assertWithMessage("멈춘 문제").that(ids).contains(retired)
            assertWithMessage("$retired 대신 낼 문제").that(offeredIds).contains(replacement)
        }
    }

    @Test
    fun offeredGroupsAreConsistent_andBigEnough() {
        // 규칙5(최근에 안 푼 문제 중 랜덤)가 의미 있으려면 그룹당 최소 3문항. 수제 문제는 생성 그룹에 들어가기도 한다.
        // 영어에서는 수제 문제를 내지 않으므로 생성 문제만으로도 성립해야 한다.
        listOf(offered, offered - ProblemCatalog.problems.toSet()).forEach { bank ->
            bank.groupBy { it.groupId }.forEach { (groupId, inGroup) ->
                assertWithMessage(groupId).that(inGroup.size).isAtLeast(3)
                assertWithMessage(groupId).that(inGroup.map { it.difficulty to it.area }.distinct()).hasSize(1)
            }
        }
    }

    @Test
    fun everyDifficultyStillCoversEveryArea_withTwoOrMoreGroups() {
        (offered - ProblemCatalog.problems.toSet()).let { englishBank ->
            for (difficulty in Difficulty.MIN..Difficulty.MAX) {
                MathArea.entries.forEach { area ->
                    val groups = englishBank.filter { it.difficulty == difficulty && it.area == area }.map { it.groupId }.distinct()
                    assertWithMessage("난이도 $difficulty $area").that(groups.size).isAtLeast(2)
                }
            }
        }
    }

    @Test
    fun handMadeProblemsDoNotRepeatGeneratedOnes_withTheSameNumbersAndAnswer() {
        // 수제와 생성이 서로를 모른 채 같은 문제를 갖던 일의 재발 방지. 이야기를 바꿔 쓴 것까지는 못 잡으므로
        // 새 문제를 넣을 때는 problem-auditor 검수도 함께 받는다.
        val repeats =
            offered.filter { it in ProblemCatalog.problems }.flatMap { hand ->
                generated
                    .filterNot { it in RetiredProblems }
                    .filter { it.area == hand.area && it.answerText() == hand.answerText() && similarity(it.statement, hand.statement) >= SAME_STORY }
                    .map { "${hand.id} = ${it.id}" }
            }
        assertThat(repeats).isEmpty()
    }

    private fun Problem.answerText() = choices[answer.correctChoiceIndex].replace(" ", "")

    @Test
    fun differentGroupsDoNotShareAProblem_withTheSameNumbersAndAnswer() {
        val byShape =
            offered.groupBy { problem ->
                Triple(
                    NUMBER
                        .findAll(problem.statement)
                        .map { it.value }
                        .sorted()
                        .toList(),
                    problem.figure,
                    problem.answerText().filter { it.isDigit() },
                )
            }
        val repeats =
            byShape.filterKeys { (numbers, _, answer) -> numbers.isNotEmpty() && answer.isNotEmpty() }.values.flatMap { same ->
                same.flatMapIndexed { index, a ->
                    same
                        .drop(index + 1)
                        .filter { b -> a.groupId != b.groupId && similarity(a.statement, b.statement) >= SAME_NUMBERS_STORY }
                        .map { b -> "${a.id} = ${b.id}" }
                }
            }
        assertThat(repeats).isEmpty()
    }

    /** 두 글자씩 끊은 조각이 겹치는 비율(0~1). */
    private fun similarity(
        a: String,
        b: String,
    ): Double {
        val left = a.filterNot { it.isWhitespace() }.windowed(2).toSet()
        val right = b.filterNot { it.isWhitespace() }.windowed(2).toSet()
        return left.intersect(right).size.toDouble() / left.union(right).size
    }

    private companion object {
        const val SAME_STORY = 0.5

        /** 숫자·그림·정답이 모두 같을 때는 문장이 덜 닮아도 같은 문제로 본다. */
        const val SAME_NUMBERS_STORY = 0.35
        val NUMBER = Regex("\\d+")
    }
}
