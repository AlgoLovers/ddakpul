package com.ddakpul.math.data.local.seed

import com.ddakpul.math.domain.model.Problem

/**
 * 더는 내지 않는 문제(#51) — 다른 그룹에 사실상 같은 문제가 있어 한쪽만 남긴다.
 *
 * 수제 카탈로그와 생성 은행이 서로를 모른 채 같은 문제를 다른 난이도로 들고 있어, 승급해도 같은 문제를
 * 다시 만났다(근거: docs/audits/audit-d345-report.md 2-D). 문제를 은행에서 지우지 않고 여기 적어 두는 까닭은
 * 이미 푼 기록을 영역·난이도별로 계속 세기 위해서다(ProblemRepository.getHiddenProblems).
 */
object RetiredProblems {
    /** 내지 않는 문제 id → 대신 남긴 같은 유형의 문제 id. */
    val replacementById: Map<String, String> =
        mapOf(
            // 수와 연산
            "deep4n-01" to "gen-crypt-2",
            "num5-01" to "gen-reverseop-1",
            "num5-02" to "gen-consec-1",
            "num5-03" to "gen-trinum-4",
            "num5-04" to "gen-reverseop-1",
            "master4-03" to "gen-sumprod-1",
            "num5-05" to "gen-sumdiff-1",
            "num5-07" to "gen-promise-1",
            "think3-01" to "gen-legs-1",
            "fracth3-04" to "gen-fracwhole-1",
            "gen-gauss-1" to "gen-trinum-4",
            "gen-sigma-1" to "gen-aliquot-2",
            "gen-sigma-2" to "gen-aliquot-2",
            "gen-sigma-3" to "gen-aliquot-2",
            "gen-sigma-4" to "gen-aliquot-2",
            "gen-maxprod-1" to "gen-areamax-1",
            "gen-maxprod-2" to "gen-areamax-1",
            "gen-maxprod-3" to "gen-areamax-1",
            "gen-maxprod-4" to "gen-areamax-1",
            "gen-weigh-1" to "gen-balance-2",
            "gen-weigh-2" to "gen-balance-2",
            "gen-weigh-3" to "gen-balance-2",
            "gen-weigh-4" to "gen-balance-2",
            // 변화와 관계
            "rel3-02" to "gen-geoseq-3",
            "relth3-03" to "gen-sumdiff-1",
            "gen-geonth-1" to "gen-geoseq-3",
            "gen-geonth-2" to "gen-geoseq-3",
            "gen-geonth-3" to "gen-geoseq-3",
            "gen-geonth-4" to "gen-geoseq-3",
            "eq5-02" to "gen-seq2-1",
            "relth3-01" to "gen-tree-1",
            "relth3-02" to "gen-dow-1",
            "lgen5-01" to "gen-trans-1",
            "lgen5-02" to "gen-subst-1",
            "lgen5-03" to "gen-dow-3",
            "rel4-06" to "gen-frog-1",
            "rel4-07" to "gen-gear-1",
            "deep3-04" to "gen-calweek-1",
            "deep4w-01" to "gen-work-1",
            "deep4w-02" to "gen-age-1",
            "deep4w-03" to "gen-log-1",
            "deep4w-04" to "gen-meet-1",
            "deep5r-01" to "gen-train-1",
            "deep5r-03" to "gen-age-2",
            "deep5r-04" to "gen-candle-1",
            // 도형과 측정
            "gen-gridhard-1" to "gen-gridtilt-2",
            "gen-gridhard-2" to "gen-gridtilt-1",
            "gen-gridhard-3" to "gen-gridtilt-1",
            "gen-gridhard-4" to "gen-gridtilt-4",
            "geoth3-04" to "gen-triangleangle-3",
            "geo2-02" to "gen-clockang-1",
            "geoth3-01" to "gen-gridsquares-2",
            "geoth3-02" to "gen-clockmin-1",
            "geoth3-03" to "gen-sqarea-3",
            "ggen5-01" to "gen-cube-1",
            "ggen5-02" to "gen-cube-1",
            "ggen5-03" to "gen-cube-4",
            "ggen5-04" to "gen-gridsquares-3",
            "deep3-03" to "gen-border-1",
            "deep4g-03" to "gen-foldcut-4",
            "deep4g-04" to "gen-lattice-2",
            "deep5l-04" to "gen-mirror-1",
            "gen-grid-1" to "gen-lattice-1",
            "gen-grid-2" to "gen-lattice-3",
            "gen-grid-3" to "gen-lattice-4",
            "gen-paintcube-1" to "gen-cube-1",
            "gen-paintcube-2" to "gen-cube-1",
            "gen-paintcube-3" to "gen-cube-1",
            "gen-paintcube-4" to "gen-cube-1",
            // 자료와 가능성
            "case2-01" to "gen-outfit-3",
            "data2-04" to "gen-dataread-1",
            "gen-cases-1" to "gen-coinflip-1",
            "gen-avgchg-1" to "gen-avgneed-1",
            "gen-avgchg-2" to "gen-avgneed-1",
            "gen-avgchg-3" to "gen-avgneed-1",
            "gen-avgchg-4" to "gen-avgneed-1",
            "gen-choose2-1" to "gen-league-1",
            "gen-choose2-2" to "gen-league-1",
            "gen-choose2-3" to "gen-league-1",
            "gen-choose2-4" to "gen-league-1",
            "data4-01" to "gen-avgneed-1",
            "data4-05" to "gen-missscore-1",
            "dmaster4-01" to "gen-knockout-1",
            "dmaster4-02" to "gen-league-1",
            "dmaster4-03" to "gen-dicesum-2",
            "dmaster4-04" to "gen-league-2",
            "deep5l-02" to "gen-balance-2",
            "deep5l-03" to "gen-stairs-1",
            "lgen5-04" to "gen-truthone-1",
            "gen-passcode-2" to "gen-coinflip-3",
            "gen-handshake-1" to "gen-league-2",
            "gen-handshake-2" to "gen-league-2",
            "gen-handshake-3" to "gen-league-2",
            "gen-handshake-4" to "gen-league-2",
        )

    operator fun contains(problem: Problem): Boolean = problem.id in replacementById
}
