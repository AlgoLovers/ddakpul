package com.ddakpul.math

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.windowsizeclass.ExperimentalMaterial3WindowSizeClassApi
import androidx.compose.material3.windowsizeclass.calculateWindowSizeClass
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.ddakpul.math.core.common.LocaleManagerCompat
import com.ddakpul.math.core.designsystem.theme.DdakPulTheme
import com.ddakpul.math.presentation.onboarding.OnboardingViewModel
import com.ddakpul.math.ui.AppRoot
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val onboardingViewModel: OnboardingViewModel by viewModels()

    // 앱 안에서 고른 언어(한국어/English)를 액티비티 리소스에 입힌다 — 시스템 언어와 무관하게.
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleManagerCompat.wrap(newBase))
    }

    @OptIn(ExperimentalMaterial3WindowSizeClassApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        // 소개를 보일지 홈을 보일지 정해질 때까지 시작 화면을 유지한다 — 그 사이가 빈 화면이었다.
        splash.setKeepOnScreenCondition { onboardingViewModel.onboardingComplete.value == null }
        enableEdgeToEdge()
        setContent {
            DdakPulTheme {
                // 루트 배경을 테마로 항상 칠한다 — 안 칠하면 다크 모드에서 밝은 창 배경 위에
                // 다크 팔레트의 밝은 글씨가 올라가 안 보이는 사고가 난다(태블릿 레일 분기에서 실제 발생).
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val windowSizeClass = calculateWindowSizeClass(this)
                    AppRoot(windowSizeClass = windowSizeClass, onboardingViewModel = onboardingViewModel)
                }
            }
        }
    }
}
