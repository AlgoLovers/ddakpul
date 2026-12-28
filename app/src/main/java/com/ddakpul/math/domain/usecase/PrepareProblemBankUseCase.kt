package com.ddakpul.math.domain.usecase

import com.ddakpul.math.domain.repository.ProblemRepository
import javax.inject.Inject

/**
 * 문제은행을 미리 읽어 둔다. 첫 실행의 준비(문제 파일 읽기와 저장)를 소개 화면을 보는 동안 끝내,
 * 홈과 첫 문제가 기다림 없이 열리게 한다.
 */
class PrepareProblemBankUseCase
    @Inject
    constructor(
        private val problemRepository: ProblemRepository,
    ) {
        suspend operator fun invoke() {
            problemRepository.getAllGroups()
        }
    }
