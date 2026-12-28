# RELEASE.md — 딱풀 릴리스 플레이북

릴리스에서 **실수가 나올 수 있는 지점을 시스템으로 없애기 위한** 문서. 실제 실행은
`/release` 스킬이 이 절차를 그대로 수행한다(수동으로 하면 빠뜨린다). 근거·조사 출처는 맨 아래.

---

## 1. 버저닝 철칙 (어기면 업로드 거부되거나 크래시)

버전은 **`version.properties` 한 파일에서만** 관리한다(build.gradle.kts는 이 파일을 읽을 뿐).

- **`VERSION_CODE`** — 단조증가 정수. **Play에 올리는 빌드마다 +1. 절대 재사용·하향 금지.**
  - 번호 공간은 **모든 트랙(내부·비공개·프로덕션)이 공유**한다. 트랙별 카운터가 아니다.
    → 비공개에 13을 썼으면 프로덕션은 14 이상이어야 한다. **중간 건너뜀(예: 10→13)은 무해.**
  - "새 업로드 = +1, 예외 없음"만 지키면 절대 안 꼬인다.
- **`VERSION_NAME`** — 사용자에게 보이는 SemVer. 기능=MINOR, 버그=PATCH.
  공개 출시 전엔 `0.x`, **첫 프로덕션 출시 때 `1.0`**. VERSION_CODE와 독립적으로 움직인다.

## 2. 릴리스 절차 (= `/release` 스킬이 자동 수행)

1. **사전 점검**: 브랜치 최신·트리 깨끗(`/wrap-up` 상태)·`./gradlew testDebugUnitTest` 그린.
2. **버전 올림**: `version.properties`의 `VERSION_CODE +1`, `VERSION_NAME`은 변경 성격대로.
3. **내부 CHANGELOG**: 지난 태그 이후 커밋에서 `CHANGELOG.md`에 이번 버전 섹션 추가(기술적·전체).
4. **스토어 문구**: `app/src/main/play/release-notes/{ko-KR,en-US}/default.txt` 갱신
   (혜택 중심·**각 500자 이내**·한국어 먼저 쓰고 영어로 — 영어가 먼저 한도를 넘는다).
5. **빌드**: `./gradlew :app:bundleRelease`.
6. **서명 검증(필수)**: AAB 서명 SHA1이 업로드 키와 일치해야 산출물로 인정.
   기대값 `7E:FA:C6:D9:6A:C0:BF:37:82:BE:D2:69:1E:65:FD:FF:BE:59:93:17` (CN=DdakPul).
   불일치면 업로드 금지 → 키스토어 위치부터 확인.
7. **아카이브(GitHub Release가 원장)**: 태그 `v<VERSION_NAME>`, 자산 = **AAB + `mapping.txt.gz`**.
   본문 = CHANGELOG 해당 섹션. (`.aab`/키스토어는 git 커밋 금지 — 릴리스 자산으로만.)
   **자산 파일명에 버전을 반드시 포함**: `ddakpul-v<버전>-release.aab` ·
   `ddakpul-v<버전>-mapping.txt.gz` (디버그 APK 릴리스도 `ddakpul-<태그>-debug.apk` 식).
   다운로드 파일명은 업로드한 파일의 실제 이름을 그대로 따르므로 **업로드 전에 `cp`로 개명**한다 —
   gh의 `파일#라벨` 문법은 릴리스 페이지 표시용일 뿐 다운로드 파일명을 바꾸지 못한다(v0.5.0 실수 사례).
8. **콘솔 업로드(사람)**: 아래 3의 목록대로 올리고, 스토어 문구 붙여넣고, 프로덕션은 단계적 출시.

## 3. 무엇을 어디에 올리나 (Play Console)

| 파일 | 위치 | 콘솔 위치 |
|---|---|---|
| `app-release.aab` | GitHub Release 자산 | 트랙 → 앱 번들 |
| `icon-512.png` (512²) | `docs/store/` | 등록정보 → 앱 아이콘 |
| `feature-1024x500.png` | `docs/store/` | 등록정보 → 그래픽 이미지 |
| `ss1~5.png` (1080×1920) | `docs/store/marketing/` | 등록정보 → 휴대전화 |
| `tab1~3.png` (2160×1215) | `docs/store/marketing/` | 등록정보 → 7·10인치 태블릿 |
| ko/en 스토어 문구 | `app/src/main/play/release-notes/` | 출시 → 새로운 기능 |

`mapping.txt`는 AAB에 자동 포함돼 Play가 알아서 쓴다. GitHub 아카이브는 오프라인 retrace·타 크래시리포터 대비 보험.

## 4. Play 트랙 전략

`내부 테스트(빠른 QA) → 비공개 테스트(개인계정 필수 게이트: 테스터 12명 × 14일 연속) → 프로덕션`.
프로덕션은 **단계적 출시**(예: 5%→20%→50%→100%)로, 각 단계에서 크래시/vitals 확인, 이상 시
**롤아웃 중단(Halt)**. 트랙이 여럿이면 Play는 사용자에게 **가장 높은 versionCode**를 제공한다.

## 5. 알려진 잔여 경고 (전부 비차단·무해 — 없애려 애쓰지 말 것)

- **네이티브 디버그 심볼 없음**: TTS(sherpa-onnx) 등 서드파티 native가 **stripped로 배포**돼 심볼이
  없다. `debugSymbolLevel`로도 못 넣는다. 딱풀 본체는 순수 Kotlin이라 크래시는 항상 해독됨 → 무해.
- **"AGP 9.0으로 업그레이드" 권고**: AGP 정식 9.0 출시 전이라 지금은 불가. 정보성.

## 6. 나중에 (릴리스가 잦아지면 승격)

- **CI 먼저**(푸시마다 빌드+테스트+detekt) → 이후 **CD**(Gradle Play Publisher로 트랙 자동 업로드).
  키스토어는 base64 GitHub Secret. 지금은 수동 업로드가 정상 스테디스테이트.
- CHANGELOG 완전 자동화가 필요해지면 **git-cliff**(단일 바이너리) 또는 **release-please**(PR→태그→릴리스).
  현재는 `/release` 스킬(클로드)이 그 역할을 하니 불필요.

## 7. 자동 출시 (GitHub Actions `Release` 워크플로)

키스토어·Play 권한을 GitHub 시크릿에 두면, 사람이 PC에서 빌드하지 않아도 **Actions 탭 → Release →
Run workflow**로 출시할 수 있다(클로드도 `gh api`로 실행 가능). 업로드는 구글 공식 클라이언트로
Play Developer API를 직접 부른다(`tools/release/play_upload.py`) — 서드파티 액션·플러그인 없음.

- `upload-internal`: 현재 ref를 테스트 → 서명 빌드 → **업로드 키 SHA1 검증**(불일치면 중단) →
  내부 테스트 트랙에 출시. AAB·mapping은 워크플로 산출물로 남는다. **VERSION_CODE를 먼저 +1** 해 둘 것.
- `promote-production`: 이미 내부에 올린 `VERSION_CODE`를 프로덕션에 단계적 출시(`user_fraction`, 기본 0.2).
  같은 빌드를 다시 만들지 않으므로 내부에서 확인한 그 바이너리가 그대로 나간다.

### 최초 설정 (사람이 한 번)

1. **서비스 계정**: [Play Developer API 시작하기](https://developers.google.com/android-publisher/getting_started)
   대로 Google Cloud 프로젝트에서 API를 켜고 서비스 계정 + JSON 키를 만든다.
2. **Play Console → 사용자 및 권한**에서 그 서비스 계정 이메일을 초대하고, 딱풀 앱에 대해
   "프로덕션·테스트 트랙에 출시" 권한만 준다(관리자 권한 불필요).
3. **GitHub 저장소 → Settings → Secrets and variables → Actions**에 아래 5개를 넣는다
   ([방법](https://docs.github.com/en/actions/how-tos/write-workflows/choose-what-workflows-do/use-secrets?tool=webui)).

| 시크릿 | 값 |
|---|---|
| `UPLOAD_KEYSTORE_BASE64` | 업로드 키스토어 파일을 base64로 인코딩한 한 줄 (`base64 -w0 ddakpul-upload.keystore`, 맥은 `base64 -i ddakpul-upload.keystore`) |
| `UPLOAD_KEYSTORE_PASSWORD` | `keystore.properties`의 `storePassword` |
| `UPLOAD_KEY_ALIAS` | `keyAlias` |
| `UPLOAD_KEY_PASSWORD` | `keyPassword` |
| `PLAY_SERVICE_ACCOUNT_JSON` | 1번 JSON 키 파일 내용 전체 |

**PC에서는 3번을 한 번에**: 1번 JSON을 받은 뒤 열쇠가 있는 원래 폴더에서 `python3 scripts/setup-release.py`를
사람이 직접 실행한다. 업로드 키 지문을 확인하고 시크릿 5개를 넣은 다음, 2번에서 초대할 이메일을 알려 준다.
값은 화면에 찍지 않는다.

#### PC 없이 휴대폰만으로 설정할 때

`base64` 변환을 휴대폰에서 하기 어렵기 때문에, 키스토어는 **구글 드라이브의 백업 파일을 서비스 계정과
공유**해서 넘길 수 있다. 이때 `UPLOAD_KEYSTORE_BASE64` 대신 `UPLOAD_KEYSTORE_DRIVE_FILE_ID`를 넣는다.

1. 위 1·2번과 같이 서비스 계정을 만들고 Play Console에 초대한다. 같은 Cloud 프로젝트에서
   **Google Drive API**도 켠다. 받은 JSON 파일 내용 전체를 `PLAY_SERVICE_ACCOUNT_JSON`에 넣는다.
2. 드라이브 앱에서 키스토어 파일(`ddakpul-upload.keystore`)을 서비스 계정 이메일에 **뷰어**로 공유한다.
3. 그 파일의 링크에서 `/d/`와 `/view` 사이 문자열(파일 ID)을 `UPLOAD_KEYSTORE_DRIVE_FILE_ID`에 넣는다.
4. 비밀번호 3개(`UPLOAD_KEYSTORE_PASSWORD`·`UPLOAD_KEY_ALIAS`·`UPLOAD_KEY_PASSWORD`)는 드라이브의
   `keystore.properties`를 열어 그대로 넣는다.

워크플로는 `tools/release/drive_fetch.py`로 그 파일만 읽기 전용으로 받는다(서비스 계정 키가 새면
키스토어도 함께 노출되므로, JSON 키는 이 용도로만 쓰고 필요 없어지면 Cloud 콘솔에서 지운다).

시크릿 값은 로그에 가려지고(포크 PR에는 전달되지 않음), 워크플로는 수동 실행(쓰기 권한자)뿐이다.
키스토어 원본·구글 드라이브 백업은 그대로 사람이 관리한다.

---

### 근거 / 참고
- Android 공식 버저닝: https://developer.android.com/studio/publish/versioning
- versionCode는 트랙 공유(사례): https://github.com/fastlane/fastlane/issues/6791
- Keep a Changelog: https://keepachangelog.com/ko/1.1.0/ · SemVer: https://semver.org/lang/ko/
- Play 단계적 출시: https://support.google.com/googleplay/android-developer/answer/6346149
- 크래시 역난독화(버전별·소급불가): https://support.google.com/googleplay/android-developer/answer/9848633
- Gradle Play Publisher: https://github.com/Triple-T/gradle-play-publisher
