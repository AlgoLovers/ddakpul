# DESIGN.md — 딱풀 디자인 헌법

> 근거 리서치(M3 색 시스템·Compose 테마 규율·아동 UX·QA 프로세스, 2026-07)와
> **실제 사고**(다크 모드 흰 배경 + 흰 글씨, 갤럭시 탭 전면 발생)에서 도출한 운영 규칙.
> 이 사고의 근본 원인은 색 감각이 아니라 **"루트를 칠하는 책임"과 "다크 검증 단계"가
> 프로세스에 없었던 것** — 그래서 규칙과 검증을 함께 명문화한다.

## 원칙

아동이 **혼자 읽고, 혼자 누를 수 있어야** 한다. 색은 취향이 아니라 **역할(role)** 이고,
모든 화면은 라이트·다크 두 벌이 **동시에** 완성되어야 한다.

## 모양 — 쌓기나무 하나로 (2026-12, #70)

앱의 모든 진행은 **쌓기나무**로 보여 준다. 문제 속 쌓기나무와 같은 그림이라 "한 문제 = 나무 하나"가 바로 읽힌다.
오늘 목표 = 탑(`BlockTower`), 풀이 진행·난이도 = 한 줄(`BlockRow`), 일주일·영역 = 기둥(`BlockColumn`).
고리·막대·알약 배지로 같은 것을 또 그리지 않는다. 시안은 `docs/design/v2-mockup.html?v=b`.
앱 아이콘과 스토어 그림도 같은 나무로 그린다(`tools/branding/blocks.py`, 색은 `Color.kt`와 같은 값).

- 한 화면에 채운 버튼은 하나(`PrimaryButton`). 나머지는 테두리 버튼이나 글자 버튼. 버튼·보기 모양은 `ButtonShape`,
  고르는 칩은 `ChoiceChip`.
- 화면 양옆 여백은 `SCREEN_PADDING`(24dp) 하나. 가장 중요한 값(정답·푼 수)은 본문보다 크게 쓴다.
- 아이가 읽는 글은 `Text` 대신 `WordText` — 한글 낱말이 줄 끝에서 갈라지지 않는다.
- 보기 네 개는 그림이 있어도 기본 글자 크기 폰에서 스크롤 없이 보이게 한다. 그림 둘레에 빈 곳을 두지 않는다.
- 정답·오답은 색에 더해 표시(체크·엑스)와 글로도 알린다.

**쓰지 않는다**(만들어 낸 티가 나는 것들):
- 그라데이션 버튼·배경, 그림자 카드
- 아이콘 대신 이모지
- 똑같이 생긴 둥근 카드를 줄줄이 쌓기, 큰 숫자판 네 칸
- "A · B · C"처럼 가운뎃점으로 이어 붙인 화면 문구
- 제목 바로 아래 뻔한 설명 한 줄
- 연한 색 안내 상자

## 하드 룰 (위반 = 버그)

1. **색 리터럴 격리** — `Color(0xFF…)`는 `core/designsystem/theme/`에만. 화면 코드는
   오직 `MaterialTheme.colorScheme.*`. (예외: 도형 렌더러처럼 콘텐츠 자체의 색)
2. **짝 규칙** — 배경이 `X`면 그 위 글자·아이콘은 반드시 `onX`. 임의 조합 금지.
   (사고 사례: 옅은 회색 배지 원 위 `Color.White` 글자 → 대비 미달)
3. **루트는 반드시 칠한다** — 화면 최상위는 `Scaffold` 또는 `Surface`. 맨 `Box/Column`
   루트 금지. MainActivity가 루트 Surface로 전 화면을 감싸지만, Dialog·새 창은 각자 책임.
   (사고 사례: 태블릿 레일 분기에 Scaffold 없음 → 흰 창 배경 + 다크 글씨)
4. **두 벌 동시 완성** — 새 색 역할은 light/dark 값이 **같은 커밋**에 들어온다.
   창 테마(`values/themes.xml` ↔ `values-night/themes.xml`)도 짝으로 관리.
5. **대비 숫자** — 본문 4.5:1, 큰 글자·아이콘 3:1 (WCAG AA). 새 색 짝 추가 시 확인.
6. **터치 타겟** — 최소 48dp. 아이가 누르는 핵심 액션(선택지·채점·다음 문제)은 56dp+ 와
   8dp+ 간격.
7. **타이포·간격 토큰만** — `MaterialTheme.typography.*`와 4dp 그리드. 임의 sp/dp 금지.
   fontScale 1.5에서 잘리면 버그.
8. **edge-to-edge** — 상태바 아이콘 대비를 라이트/다크 각각 확인. 인셋은 Scaffold가 소비
   (태블릿 레일 분기는 `systemBarsPadding()` — 기존 인셋 사고 참조).
9. **제조사 강제 다크 차단** — 앱이 다크를 직접 처리하므로 `forceDarkAllowed=false` 유지.

## 현행 팔레트 (역할 → 값)

**원전은 `core/designsystem/theme/Color.kt`·`Theme.kt`다 — 값을 여기 옮겨 적지 않는다**
(도메인 모델을 CLAUDE.md가 옮겨 적지 않는 것과 같은 이유: 요약이 낡으면 거짓말이 된다.
실제로 라벤더→뉴트럴 개편 때 이 절의 hex가 한 달간 틀린 채 남았던 전례, 2026-08 감사).
역할 구조만 요약하면:
- 바탕은 흰 종이 / 다크는 거의 검정. 구역은 카드가 아니라 화면 끝까지 닿는 **옅은 띠**로 나눈다(`Section`).
- Primary 파랑(누르는 것) / Secondary 초록(정답) / Tertiary 노랑 / Error 빨강(오답 표시·지우기)
- 나무색(`WoodTone`)은 윗면·왼면·오른면 세 색이 한 벌. 영역색도 이 나무색을 쓴다(`woodTone()`).

## QA 매트릭스 (UI 변경 시)

| 축 | 값 |
|---|---|
| 테마 | **light / dark (둘 다 필수)** |
| 기기 | phone / tablet (레이아웃 분기가 다르면 둘 다) |
| 폰트 | 1.0 / (릴리스 전) 1.5 |

- 실행: `/emu-qa` 스킬 — 다크 전환은 `adb shell cmd uimode night yes|no`.
- 핵심 화면: 홈 · 풀이 · 결과 · 리포트 · 설정.
- 릴리스 전: Accessibility Scanner 1회(대비·타겟 크기).

## 디자인 도구 (2026-07 리서치 → 채택/보류)

리서치 2건(디자인 QA 하네스 · 세련된 룩 리소스)에서 도출. AI 에이전트로 Compose 앱을
개발할 때 쓰이는 도구들 중 딱풀(솔로·프리런치)에 맞는 것만 채택.

**적용됨**
- **compose-lints**(slackhq, `lintChecks`) — 모디파이어 재사용·하드코딩 파라미터·불안정 컬렉션 등
  위험 패턴을 Lint에서 잡는 가드레일. `abortOnError=false`로 릴리스는 안 막고 표시만.
- **폰 기본 글꼴** — 예전에는 쓰는 글자만 추린 Pretendard를 넣었는데, 새 문구의 글자가 빠져 한 문장에 두 글꼴이
  섞여 보였다(2026-12 감사: 한글 147자 누락). 앱에 글꼴을 넣지 않는다.
- **@Preview** — 디자인 시스템 컴포넌트에 라이트/다크 미리보기(`ComponentPreviews.kt`). Android Studio
  디자인 반복 + 스크린샷 테스트의 전제조건.

**출시 후 도입 후보 (지금은 미적용)**
- **스크린샷 회귀 테스트** — Paparazzi(JVM·CI에 에뮬 불필요) 또는 Google 공식 Compose Preview
  Screenshot Testing. `@Preview`가 이미 있어 붙이면 라이트/다크×폰트스케일이 자동 회귀 테스트가 됨.
  ⚠️ 현재 AGP 8.11이 최신이라 서드파티 플러그인 버전 정합에 주의 — 한 번에 집중해서 붙일 것.
  ComposablePreviewScanner(sergio-sastre)로 프리뷰→테스트 자동 수집 결합이 표준.
- **Compose 접근성 체크** — 테스트에서 `composeTestRule.enableAccessibilityChecks()`(대비·48dp 터치·라벨).
- **M3 Expressive**(셰이프 모핑·스프링 모션) — material3 1.5.0 정식화 후. 지금은 alpha·실험 API라 보류.
- **제외**: 무거운 서드파티 UI 킷 통째 채택(버전 종속·방치 리스크), Google Relay(2025 종료).

## do / don't 박제 (실사고)

- ❌ 태블릿 레일 `Row`에 배경 없이 화면 배치 → 다크 모드에서 흰 창 배경 노출 (2026-07 실사고)
- ❌ `parent="Theme.Material.Light"` 단독 + values-night 없음 → 창 배경이 항상 흰색
- ✅ 루트 `Surface(color = colorScheme.background)` + values-night 창 테마 짝
- ❌ 배지 원(`outlineVariant`) 위 `Color.White` 글자 → 라이트에서 안 보임
- ✅ 상태별로 짝 색: 옅은 배경이면 `onSurfaceVariant`, 진한 배경이면 White
