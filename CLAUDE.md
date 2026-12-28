# CLAUDE.md — 딱풀(DdakPul) 프로젝트 헌법

**딱풀** — "딱 맞는 문제를 풀다". **전 연령 적응형 사고력 수학 학습 앱.**
문제를 풀면 정답 여부와 누적 실력으로 다음 문제를 자동 추천하고, 학습 리포트를 제공한다.

- **타깃**: 초등부터 성인까지 — 학년이 아니라 **사고력 난이도(1~N, 현재 상한 10)** 한 축.
  1=유아·초등 입문, 상위=경시·올림피아드급. **천장을 한 칸 올릴 때는 그 층을 4개 영역
  (수와연산·변화와관계·도형과측정·자료와가능성) 모두 채운다.**
- **문제 유형**: 연습장 펴고 5분 생각할 다단계 사고력 문제(퍼즐·추론·전략·조합). **계산 드릴 금지.**
- **사용자**: 학습자(아동~성인) + 보호자(리포트). 디바이스: 안드로이드 태블릿 우선(폰 대응).
- 패키지 `com.ddakpul.math` · 리포 github.com/AlgoLovers/ddakpul

## 핵심 원칙 (절대 위반 금지)

1. **런타임 AI 호출 비용 0원** — 추천은 순수 규칙 기반, 온디바이스 완결.
2. **문제는 사전 생성·앱 내장** — 실시간 생성 금지.
3. **오프라인 우선** — 네트워크 없이 핵심 기능 전부 동작.
4. **Domain 계층에 `android.*` import 금지** — 순수 Kotlin (상세: `.claude/rules/domain-purity.md`).
5. 의존성 방향: Presentation/Data → Domain. 역방향 금지.
6. **실행 코드(.so/dex)는 절대 런타임 다운로드 금지**(Play 정책) — 데이터 파일만 허용.
7. **무료 우선(2026-07 선회)** — 유료화 코드는 전면 제거된 상태(e53a1db). 결제 미연동
   상태에서 가격·구매 유도 UI 노출 금지. 재도입은 다운로드 임계 도달 후 별도 결정으로만.

## 기술 스택 · 구조

Kotlin · Jetpack Compose(M3) · Clean Architecture 3계층 + MVVM · Hilt · Room ·
WindowSizeClass 반응형 · minSdk 26 · JDK 17 · Gradle KTS + Version Catalog.

```
app/src/main/java/com/ddakpul/math/
├── core/ (designsystem·di + common: 프레임워크 유틸)
├── data/ (local Room·repository·mapper·time)
├── domain/ (model·repository IF·usecase·common·time — 순수 Kotlin ⭐)
└── presentation/ (solve·result·report·home·settings·… + ui/DdakPulApp.kt 내비)
```

도메인 모델(Problem·Attempt·LearnerState 등)은 `domain/model/`이 원전 — 여기 옮겨 적지 않는다.
**계층·경계 규약의 원전은 `docs/ARCHITECTURE.md`** — 아래는 매일 걸리는 것만 추린 요약이다.
문제은행: `ProblemCatalog.kt`(수제 135) + `assets/problems_generated*.json`(생성·한/영 918) — 총 1,053+.

## 추천 알고리즘 (그룹 단위 추천, 전부 순수 함수 + 단위 테스트)

0. 워밍업: 평생 첫 3문제(`WARMUP_PROBLEMS`)는 시작 난이도 −1에서 낸다. 저장 난이도는 그대로이고,
   워밍업 시도는 이후 승급·강등·정체 판정에 세지 않는다(첫날 성공 경험)
1. 연속 2정답 → 난이도 +1 그룹 / 2. 연속 2오답 → −1 그룹 / 3. 혼조 → 같은 난이도 유지
4. 정체(같은 난이도 N회 오답 누적 **+ 직전 시도 오답**) → 대표문제 해설 + 선수 개념 그룹으로.
   직전을 맞혔으면 회복 중 — 발동하지 않는다(옛 오답이 창에 남아 연속 정답 중 강등되는 사고 방지)
5. **같은 문제 하루 중복 금지**(오늘 낸 문제와 내용이 같은 문제까지 제외, 하드) + 그룹 내 최근에 안 푼 문제 우선 랜덤 ·
   그룹(영역) 선택은 **그날 가장 적게 낸 영역 우선**으로 4영역 균형(소프트). 은행이 얇으면 best-effort.
   / 6. `Difficulty.MIN~MAX`로 clamp
7. 재도전: 직전 1문제만 틀렸으면 같은 그룹의 **다른** 문제
8. 간격 복습: 숙달 그룹을 Leitner 박스(1·3·7·14·30일)로, 3문제마다 1복습 슬롯(난이도 불변 —
   복습 시도는 승급·강등·정체·재도전 판정에 세지 않는다)

**우선순위: 0(워밍업) > 4(정체) > 8(복습) > 1·2(승급/강등) > 7(재도전) > 3(유지)**
구현: `domain/usecase/RecommendNextProblemUseCase.kt`(+`ComputeReviewQueueUseCase.kt`).
규칙 변경 시 테스트·이 표·`docs/PEDAGOGY.md`(연구 근거)를 함께 갱신.

## 코딩 규칙

- 불변 우선(`val`), `!!` 금지, 매직값 금지(상수/enum), 생성자 주입만.
- ViewModel은 UseCase만 호출(Repository 직접 호출 금지). UI State = 단일 불변 객체 + `StateFlow`.
- Compose에 비즈니스 로직 금지, 상태는 호이스팅(컴포저블에 ViewModel을 통째로 넘기지 않는다).
  성공/실패는 `AppResult`+`AppError`(둘 다 `domain/common`).
- **시간은 주입한다** — `System.currentTimeMillis()`·`TimeZone.getDefault()`를 직접 부르는 곳은
  `data/time/SystemClock` 하나뿐이다. 화면·저장소는 `domain/time/Clock`을 주입받고, UseCase는
  시각을 파라미터로 받아 순수 함수로 남는다. 테스트는 `FakeClock`으로 시계를 앞으로 돌린다.
- **도메인 불변식은 도메인이 보증한다** — 예: 시도 시간 상한은 `RecordAttemptUseCase`가 clamp.
  화면에 맡기면 새 풀이 경로가 생길 때 조용히 빠진다.
- **계층 규칙은 `ArchitectureRulesTest`가 강제한다**(domain의 프레임워크·바깥 계층 무의존,
  화면의 data 직접 참조 금지, ViewModel의 저장소 직접 주입 금지, `!!` 금지). 어기면 테스트가 깨진다.
- Git: `main`(배포, PR+CI로만) / `develop`(통합) / `feature/*`.
  Conventional Commits(`feat|fix|refactor|test|docs|chore(scope): 한국어 요약`), 한 커밋 = 한 논리 변경.

## 하네스 (스킬·에이전트·훅·규칙)

- **스킬** `.claude/skills/`: `/wrap-up`(턴 종료 의식) · `/release`(전체 릴리스 오케스트레이션 —
  버전·CHANGELOG·태그까지, 규칙은 `docs/RELEASE.md`) · `/release-aab`(빌드+서명검증만 하는 하위
  절차) · `/emu-qa`(에뮬 스샷 QA 루프, 전용 AVD 사용) · `/gen-problems`(문제 생성 파이프라인).
  PC 없이 출시는 Actions의 `Release` 워크플로(내부 업로드·프로덕션 승급, 설정은 `docs/RELEASE.md` §7).
  반복 절차는 여기에 명문화한다.
- **에이전트** `.claude/agents/`: `problem-auditor`(문제 콘텐츠 감사, 읽기 전용 — 문제 추가·수정 후 필수) ·
  `pedagogy-researcher`(학습과학 리서치 브리프).
- **훅** (`.claude/settings.json` → `tools/claude/hooks/`): SessionStart가 git fetch+동기화 상태 주입,
  Stop이 더티 트리를 경고. 훅이 알려주는 상태를 무시하지 말 것.
- **경로 규칙** `.claude/rules/`: domain-purity(도메인 순수성) · problemgen(솔버 검증·이중언어 불변식).
- 대량 배치(문제 생산 등)는 진행 상태를 파일로 외재화하고, 솔버 검증이 있는 영역에서만 루프를 돌린다.

## 할 일 (GitHub 티켓)

- 할 일은 이슈에만 적는다. **지시를 받으면 `scripts/backlog.sh`로 보드를 먼저 본다.** 규칙은 `docs/backlog.md`.
- **시키지 않아도 `scripts/backlog.sh next`가 고른 일을 꺼내 진행한다**(2026-12-28 사용자). 브랜치 → 시험·에뮬 확인 →
  PR → CI 통과 → develop 머지 → 화면이 바뀌면 `확인 필요`, 아니면 `출시 대기`. 할 일이 남았으면 다음 티켓으로 간다.
- 먼저 묻는 일: 스토어에 올리기, 글 게시, 돈·약관·계정·열쇠, main 머지, 다른 저장소 고치기.
- 창이 켜져 있으면 `scripts/wait-answer.sh`를 뒤에서 켜 두고(한 창만), 새 답이 오면 `take`부터 한다.
- 시작·끝·막힘이 생기면 그 자리에서 카드를 옮긴다. 답을 기다리는 일은 `결정 필요`·`확인 필요`로 옮기고 다음 티켓을 한다.
- 커밋·PR에 `(#번호)`를 쓰고 `Closes`·`Fixes`는 쓰지 않는다. 티켓 댓글은 `scripts/backlog.sh say`로만 쓴다.
- ⚠️ **저장소가 공개라 티켓도 공개다** — Play Console 수치·개인 정보·공개 전 사업 계획은 적지 않는다.

## 세션 조율 (터미널 + 텔레그램 상주 세션이 한 리포 공유)

- **턴 끝 = 깨끗한 트리**: `/wrap-up`으로 spotless→detekt→커밋→푸시까지. (미커밋 잔류로 6파일 충돌 전례.)
- 시작 시 SessionStart 훅이 fetch·동기화 상태를 알려준다 — 뒤처졌으면 pull부터.
- **무거운 다중 파일 작업은 한 창구에서.** 두 세션이 동시에 편집해야 하면 한쪽은
  **git worktree로 격리**(`.claude/worktrees/`는 gitignore, 필요한 로컬 파일은 `.worktreeinclude` —
  키스토어는 절대 포함 금지).
- **커밋 금지**: `keystore.properties`, `*.keystore`(업로드 키 — 잃으면 업데이트 불가), `.aab`/`.apk`.
  권한 deny로도 막혀 있음. 백업은 사람이 관리(구글 드라이브, 2026-07 완료).
- **큰 빌드 파일(.aab/.apk)은 텔레그램 첨부로 보내지 않는다.** 텔레그램 봇 파일 한계는 **50MB**이고,
  49.7MB AAB를 전송하려다 업로드가 물려 상주 세션이 5시간 먹통 된 전례가 있다(2026-07-21).
  대신 **GitHub 릴리스에 올려 다운로드 링크로 전달**한다. **자산 파일명에 반드시 버전을 넣는다**
  (`ddakpul-v<버전>-release.aab`, `ddakpul-<태그>-debug.apk` 식) — gh의 `파일#라벨` 문법은 표시용일 뿐
  **다운로드 파일명을 바꾸지 못하므로**, 업로드 전에 `cp`로 파일명을 바꿔서 올린다:
  `cp app-release.aab ddakpul-v0.5.0-release.aab && gh release create <tag> ddakpul-v0.5.0-release.aab --title "<제목>" --notes "<메모>" --prerelease`
  (이후 갱신은 `gh release upload <tag> <file> --clobber`). 링크만 텔레그램으로 보낸다.

## 작업 방식

- **수직 슬라이스**(한 기능 관통) 단위로 진행, 단계마다 커밋.
- Domain UseCase는 반드시 단위 테스트 동반 — 특히 추천 규칙 0~8은 규칙별 테스트 필수.
- UI 변경은 `/emu-qa`로 스크린샷 자가 검증 — **라이트/다크 둘 다**(테마 규칙: `docs/DESIGN.md`).
- 새 학습 기능은 `pedagogy-researcher`로 근거 조사 후 설계(근거 대장: `docs/PEDAGOGY.md`).
- 구조·경계 규약은 `docs/ARCHITECTURE.md`, 출시 실무는 `docs/FIRST_LAUNCH_PLAYBOOK.md`,
  릴리스 절차는 `docs/RELEASE.md`, 방향은 `docs/ROADMAP.md`, 피드백 대장은 `docs/FEEDBACK_LOG.md`.
- ⚠️ `docs/`는 GitHub Pages로 서빙된다 — 공개용은 `privacy.md`·`videos/`·`licenses/`뿐이고
  나머지는 `docs/_config.yml`의 exclude가 막는다. **새 내부 문서를 추가하면 exclude에도 추가.**
