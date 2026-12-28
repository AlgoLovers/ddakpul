import java.io.FileInputStream
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.detekt)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// 업로드 키 정보는 gitignore된 keystore.properties에서만 읽는다(비밀번호를 저장소에 넣지 않기 위함).
// 이 파일이 없으면(CI 등) 릴리스 빌드는 디버그 키로 폴백해 빌드 자체는 통과한다.
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps =
    Properties().apply {
        if (keystorePropsFile.exists()) FileInputStream(keystorePropsFile).use { load(it) }
    }
val hasUploadKey = keystorePropsFile.exists()

// 버전은 version.properties 한 곳에서만 관리한다(여기 하드코딩 금지). 상세: docs/RELEASE.md.
val versionProps =
    Properties().apply {
        rootProject.file("version.properties").inputStream().use { load(it) }
    }

android {
    namespace = "com.ddakpul.math"
    compileSdk = 36

    lint {
        // compose-lints는 가드레일 — 위반은 보되 릴리스 빌드를 막지는 않는다(솔로·프리런치).
        // 성능 권고(불안정 컬렉션/리시버 등)는 출시 후 백로그. 진짜 문제는 리뷰에서 대응한다.
        warningsAsErrors = false
        abortOnError = false
        // 의존성 최신버전 안내는 소음이라 뺀다(업그레이드는 의도적으로 관리).
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion")
    }

    defaultConfig {
        applicationId = "com.ddakpul.math"
        minSdk = 26
        targetSdk = 36
        versionCode = versionProps.getProperty("VERSION_CODE").trim().toInt()
        versionName = versionProps.getProperty("VERSION_NAME").trim()

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (hasUploadKey) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            // R8: 코드 축소·난독화·최적화. keep 규칙은 proguard-rules.pro(직렬화 DTO).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            // .so에 심볼이 있으면 AAB에 포함(크래시 분석용). 단 현재 native는 전부 라이브러리에 딸린 prebuilt라
            // 이미 stripped → 실질 효과 없음. 심볼 포함 lib 추가 대비해 남겨둔다.
            ndk {
                debugSymbolLevel = "FULL"
            }
            // 업로드 키가 있으면 그것으로, 없으면(CI) 디버그 키로 서명해 빌드는 항상 통과.
            signingConfig =
                if (hasUploadKey) {
                    signingConfigs.getByName("release")
                } else {
                    signingConfigs.getByName("debug")
                }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    // 텔레그램 배달용 단일 ABI 빌드(-PabiSplit) — 봇 한도(50MB)를 넉넉히 지키려고 arm64만 담는다.
    // 평소 빌드에는 영향 없음 — CI의 배달 스텝만 이 속성을 켠다.
    if (project.hasProperty("abiSplit")) {
        splits {
            abi {
                isEnable = true
                reset()
                include("arm64-v8a")
                isUniversalApk = false
            }
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

detekt {
    buildUponDefaultConfig = true
    allRules = false
    config.setFrom(files("$rootDir/config/detekt/detekt.yml"))
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material3.window.size)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.ui)
    // 구글 플레이의 인앱 후기 창 — 하루 목표를 채운 뒤에만 부른다.
    implementation(libs.play.review)

    implementation(libs.hilt.android)
    implementation(libs.androidx.hilt.navigation.compose)
    ksp(libs.hilt.compiler)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.kotlinx.serialization.json)

    // Compose 디자인/안정성 린트 — 모디파이어 순서·하드코딩 파라미터·상태 안정성 등 위험 패턴을
    // Android Lint 단계에서 잡는다(런타임 비용 0, 코드 변경 불필요한 드롭인 가드레일).
    lintChecks(libs.compose.lints)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.truth)
    debugImplementation(libs.androidx.ui.tooling)
}
