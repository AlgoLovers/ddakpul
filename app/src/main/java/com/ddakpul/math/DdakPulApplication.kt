package com.ddakpul.math

import android.app.Application
import android.content.Context
import com.ddakpul.math.core.common.LocaleManagerCompat
import dagger.hilt.android.HiltAndroidApp
import java.io.File
import kotlin.concurrent.thread

@HiltAndroidApp
class DdakPulApplication : Application() {
    // 앱 컨텍스트에도 저장된 언어를 입힌다 — @ApplicationContext로 문제은행을 읽는
    // AssetProblemSource가 올바른 언어의 리소스를 보게 하려면 여기가 진입점이다.
    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(LocaleManagerCompat.wrap(base))
    }

    override fun onCreate() {
        super.onCreate()
        thread(name = "remove-old-voice") { removeOldVoiceData() }
    }

    /** 읽어주기를 뺀 1.1.1 이전에 받아 둔 음성 모델(최대 약 95MB)과 그 설정을 지운다. */
    private fun removeOldVoiceData() {
        File(filesDir, "tts").takeIf { it.exists() }?.deleteRecursively()
        deleteSharedPreferences("ddakpul_speech")
    }
}
