package com.ddakpul.math.domain.usecase

import com.ddakpul.math.data.FakeLearnerPreferencesRepository
import com.ddakpul.math.data.FakeLearnerRepository
import com.ddakpul.math.data.FakeProblemFeedbackRepository
import com.ddakpul.math.data.FakeProblemRepository
import com.ddakpul.math.domain.common.AppError
import com.ddakpul.math.domain.common.AppResult
import com.ddakpul.math.domain.model.Difficulty
import com.ddakpul.math.domain.model.RecommendationReason
import com.ddakpul.math.domain.usecase.TestFixtures.attempt
import com.ddakpul.math.domain.usecase.TestFixtures.standardGroups
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test

class GetNextProblemUseCaseTest {
    private fun useCase(
        learner: FakeLearnerRepository,
        problems: FakeProblemRepository = FakeProblemRepository(standardGroups()),
        feedback: FakeProblemFeedbackRepository = FakeProblemFeedbackRepository(),
        preferences: FakeLearnerPreferencesRepository = FakeLearnerPreferencesRepository(),
    ) = GetNextProblemUseCase(
        getActiveGroups = GetActiveProblemGroupsUseCase(problems, feedback),
        learnerRepository = learner,
        preferencesRepository = preferences,
        recommend = RecommendNextProblemUseCase(),
        computeReviewQueue = ComputeReviewQueueUseCase(),
    )

    @Test
    fun emptyProblemBank_returnsFailure() =
        runTest {
            val useCase = useCase(FakeLearnerRepository(), FakeProblemRepository(emptyList()))

            val result = useCase(todaySolved = 0, zoneOffsetMillis = 0L, nowMillis = 0L)

            assertThat(result).isInstanceOf(AppResult.Failure::class.java)
            assertThat((result as AppResult.Failure).error).isEqualTo(AppError.EmptyProblemBank)
        }

    @Test
    fun noHistory_warmsUpOneLevelEasier_withoutChangingDifficulty() =
        runTest {
            val learner = FakeLearnerRepository(initialDifficulty = 3)

            val result = useCase(learner)(todaySolved = 0, zoneOffsetMillis = 0L, nowMillis = 0L)

            val rec = (result as AppResult.Success).data
            // 규칙0: 평생 첫 문제는 한 칸 쉽게(3 → 2) 내지만,
            assertThat(rec.reason).isEqualTo(RecommendationReason.WARMUP)
            assertThat(rec.targetDifficulty).isEqualTo(2)
            assertThat(rec.problem.difficulty).isEqualTo(2)
            // 고른 시작 난이도는 덮어쓰지 않는다.
            assertThat(learner.currentDifficulty).isEqualTo(3)
            assertThat(learner.setDifficultyCallCount).isEqualTo(0)
        }

    @Test
    fun warmupDone_startsAtChosenDifficulty_withoutChangingIt() =
        runTest {
            val learner = FakeLearnerRepository(initialDifficulty = 3)
            finishWarmup(learner)

            val result = useCase(learner)(todaySolved = 0, zoneOffsetMillis = 0L, nowMillis = 0L)

            val rec = (result as AppResult.Success).data
            // 워밍업 시도는 판정에서 빠지므로, 워밍업을 다 틀렸어도 강등·정체 없이 고른 난이도에서 시작한다.
            assertThat(rec.reason).isEqualTo(RecommendationReason.START)
            assertThat(rec.targetDifficulty).isEqualTo(3)
            assertThat(learner.setDifficultyCallCount).isEqualTo(0)
        }

    @Test
    fun promotion_persistsNewDifficulty() =
        runTest {
            val learner = FakeLearnerRepository(initialDifficulty = 3)
            finishWarmup(learner)
            // 최근 2연속 정답을 미리 기록해 승급 조건을 만든다.
            learner.recordAttempt(attempt("d3-1", true))
            learner.recordAttempt(attempt("d3-2", true))

            val result = useCase(learner)(todaySolved = 0, zoneOffsetMillis = 0L, nowMillis = 0L)

            assertThat((result as AppResult.Success).data.targetDifficulty).isEqualTo(4)
            assertThat(learner.currentDifficulty).isEqualTo(4)
            assertThat(learner.setDifficultyCallCount).isEqualTo(1)
        }

    @Test
    fun reviewSlot_servesDueReview_withoutPersistingDifficulty() =
        runTest {
            val learner = FakeLearnerRepository(initialDifficulty = 3)
            finishWarmup(learner)
            // 10일차에 d2 그룹 숙달(연속 2정답) → 만기 11일차.
            learner.recordAttempt(attempt("d2-1", true, timestamp = DAY * 10))
            learner.recordAttempt(attempt("d2-2", true, timestamp = DAY * 10 + HOUR))

            // 12일차, 오늘 이미 2문제 풀어 3번째가 복습 슬롯.
            val result =
                useCase(learner)(todaySolved = 2, zoneOffsetMillis = 0L, nowMillis = DAY * 12)

            val recommendation = (result as AppResult.Success).data
            assertThat(recommendation.reason).isEqualTo(RecommendationReason.REVIEW)
            assertThat(recommendation.group.id).isEqualTo("g-2")
            // 복습은 현재 난이도를 바꾸지 않는다.
            assertThat(recommendation.targetDifficulty).isEqualTo(3)
            assertThat(learner.setDifficultyCallCount).isEqualTo(0)
        }

    @Test
    fun excludedProblem_isNeverRecommended() =
        runTest {
            val learner = FakeLearnerRepository(initialDifficulty = 3)
            finishWarmup(learner)
            val feedback = FakeProblemFeedbackRepository()
            // 난이도 3 그룹의 문제 3개 중 2개를 제외하면 남은 1개만 나올 수 있다.
            feedback.exclude("d3-1", reason = null, timestampMillis = 0L)
            feedback.exclude("d3-2", reason = null, timestampMillis = 1L)

            repeat(20) {
                val result =
                    useCase(learner, feedback = feedback)(
                        todaySolved = 0,
                        zoneOffsetMillis = 0L,
                        nowMillis = 0L,
                    )
                val recommended = (result as AppResult.Success).data.problem
                assertThat(recommended.id).isEqualTo("d3-3")
            }
        }

    @Test
    fun allProblemsExcluded_returnsEmptyProblemBank() =
        runTest {
            val learner = FakeLearnerRepository(initialDifficulty = 3)
            val feedback = FakeProblemFeedbackRepository()
            standardGroups().flatMap { it.problems }.forEachIndexed { index, problem ->
                feedback.exclude(problem.id, reason = null, timestampMillis = index.toLong())
            }

            val result =
                useCase(learner, feedback = feedback)(
                    todaySolved = 0,
                    zoneOffsetMillis = 0L,
                    nowMillis = 0L,
                )

            assertThat(result).isInstanceOf(AppResult.Failure::class.java)
            assertThat((result as AppResult.Failure).error).isEqualTo(AppError.EmptyProblemBank)
        }

    @Test
    fun lockedLevels_areCappedAtDefaultOpenMax() =
        runTest {
            // '상위 난이도 열기' 꺼짐(기본) + 상한에서 2연속 정답 → 추천기는 상한+1로 올리려 한다.
            val learner = FakeLearnerRepository(initialDifficulty = Difficulty.DEFAULT_OPEN_MAX)
            finishWarmup(learner)
            learner.recordAttempt(attempt("d${Difficulty.DEFAULT_OPEN_MAX}-1", true))
            learner.recordAttempt(attempt("d${Difficulty.DEFAULT_OPEN_MAX}-2", true))

            val result = useCase(learner)(todaySolved = 0, zoneOffsetMillis = 0L, nowMillis = 0L)

            val rec = (result as AppResult.Success).data
            // 상한 위로 승급하지 않고 기본 상한에 고정되며, 상한 위 문제는 애초에 나오지 않는다.
            assertThat(rec.targetDifficulty).isEqualTo(Difficulty.DEFAULT_OPEN_MAX)
            assertThat(rec.problem.difficulty).isAtMost(Difficulty.DEFAULT_OPEN_MAX)
            // 상한에 그대로 머무르므로 난이도 저장은 일어나지 않는다.
            assertThat(learner.setDifficultyCallCount).isEqualTo(0)
        }

    @Test
    fun unlockAllLevels_promotesPastDefaultOpenMax() =
        runTest {
            // '상위 난이도 열기' 켜짐 + 상한에서 2연속 정답 → 상한 위로 승급한다.
            val learner = FakeLearnerRepository(initialDifficulty = Difficulty.DEFAULT_OPEN_MAX)
            finishWarmup(learner)
            val preferences = FakeLearnerPreferencesRepository(unlockAllLevels = true)
            learner.recordAttempt(attempt("d${Difficulty.DEFAULT_OPEN_MAX}-1", true))
            learner.recordAttempt(attempt("d${Difficulty.DEFAULT_OPEN_MAX}-2", true))

            val result = useCase(learner, preferences = preferences)(todaySolved = 0, zoneOffsetMillis = 0L, nowMillis = 0L)

            val rec = (result as AppResult.Success).data
            val promoted = Difficulty.DEFAULT_OPEN_MAX + 1
            assertThat(rec.targetDifficulty).isEqualTo(promoted)
            assertThat(learner.currentDifficulty).isEqualTo(promoted)
            assertThat(learner.setDifficultyCallCount).isEqualTo(1)
        }

    @Test
    fun scheduledReviews_neverChangeDifficulty() =
        runTest {
            // 복습 슬롯에서 쉬운 문제를 이어 맞히거나 틀려도 승급·강등하지 않는다(규칙8: 난이도 불변).
            listOf(true, false).forEach { correct ->
                val learner = FakeLearnerRepository(initialDifficulty = 3)
                finishWarmup(learner)
                repeat(3) { learner.recordAttempt(attempt("d1-1", correct, scheduledReview = true)) }

                useCase(learner)(todaySolved = 0, zoneOffsetMillis = 0L, nowMillis = 0L)

                assertThat(learner.currentDifficulty).isEqualTo(3)
                assertThat(learner.setDifficultyCallCount).isEqualTo(0)
            }
        }

    @Test
    fun scheduledReviewBetweenCorrectAnswers_doesNotBreakPromotion() =
        runTest {
            val learner = FakeLearnerRepository(initialDifficulty = 3)
            finishWarmup(learner)
            learner.recordAttempt(attempt("d3-1", true))
            learner.recordAttempt(attempt("d1-1", false, scheduledReview = true))
            learner.recordAttempt(attempt("d3-2", true))

            useCase(learner)(todaySolved = 0, zoneOffsetMillis = 0L, nowMillis = 0L)

            // 사이에 낀 복습을 틀려도 본 문제 2연속 정답은 그대로 승급이다.
            assertThat(learner.currentDifficulty).isEqualTo(4)
        }

    @Test
    fun scheduledReview_doesNotLetWarmupIntoScoring() =
        runTest {
            val learner = FakeLearnerRepository(initialDifficulty = 3)
            finishWarmup(learner)
            // 복습까지 평생 시도로 세면 워밍업 오답 2개가 판정에 섞여 강등된다.
            repeat(2) { learner.recordAttempt(attempt("d1-1", true, scheduledReview = true)) }

            useCase(learner)(todaySolved = 0, zoneOffsetMillis = 0L, nowMillis = 0L)

            assertThat(learner.currentDifficulty).isEqualTo(3)
        }

    // 평생 첫 [RecommendationRules.WARMUP_PROBLEMS]문제(규칙0 워밍업)를 이미 지난 학습자로 만든다.
    // 워밍업 시도는 판정에서 빠지므로 결과가 무엇이든 이후 규칙에 영향을 주지 않는다 — 일부러 오답으로 둔다.
    private suspend fun finishWarmup(learner: FakeLearnerRepository) {
        repeat(RecommendationRules.WARMUP_PROBLEMS) { learner.recordAttempt(attempt("d1-1", false, timestamp = 0L)) }
    }

    private companion object {
        const val HOUR = 3_600_000L
        const val DAY = 86_400_000L
    }
}
