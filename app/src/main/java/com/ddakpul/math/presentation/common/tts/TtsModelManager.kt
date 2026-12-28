package com.ddakpul.math.presentation.common.tts

import android.content.Context
import com.ddakpul.math.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton

/** 신경망 TTS 모델 다운로드 상태 — 진행바·재시도 UI가 이걸 관찰한다. */
sealed interface DownloadState {
    data object Idle : DownloadState

    data class Downloading(
        val done: Long,
        val total: Long,
    ) : DownloadState {
        val percent: Int get() = if (total > 0) ((done * 100 / total).toInt()).coerceIn(0, 100) else 0
    }

    /** 멈췄거나 끊겨서 일부만 받아 둔 상태 — 이어받거나 지울 수 있다. */
    data class Paused(
        val done: Long,
        val total: Long,
    ) : DownloadState

    data object Done : DownloadState

    data class Failed(
        val message: String,
    ) : DownloadState
}

/**
 * 신경망 TTS 모델을 런타임에 내려받아 기기 내부 저장소에 둔다(기본 APK 경량 유지, 받은 뒤 오프라인).
 * 여러 모델을 얹을 수 있는 구조 — [TtsModels]에 추가만 하면 된다.
 * 다운로드에는 INTERNET 권한이 필요하다(핵심 기능은 여전히 오프라인, 이 선택 기능만 1회 네트워크).
 */
@Singleton
class TtsModelManager
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) {
        private val _state = MutableStateFlow<DownloadState>(DownloadState.Idle)
        val state: StateFlow<DownloadState> = _state.asStateFlow()

        fun isDownloaded(model: TtsModel): Boolean = model.isDownloaded(context)

        /** 앞선 받기가 멈추는 중일 때 새 받기가 같은 파일을 함께 쓰지 않게 한다. */
        private val mutex = Mutex()

        /** 전에 받다 만 것이 있으면 이어받을 수 있음을 알린다(받는 중이면 건드리지 않는다). */
        fun refresh(model: TtsModel) {
            if (_state.value !is DownloadState.Downloading) _state.value = restingState(model)
        }

        /** 남은 부분만 받는다. 코루틴을 취소하면 멈추고, 받은 만큼은 남겨 다음에 이어받는다. */
        suspend fun download(model: TtsModel) =
            withContext(Dispatchers.IO) {
                mutex.withLock {
                    val dir = model.dir(context).apply { mkdirs() }
                    val total = model.totalBytes
                    val missing = total - receivedBytes(model)
                    _state.value = DownloadState.Downloading(total - missing, total)
                    if (dir.usableSpace < missing + SPACE_MARGIN_BYTES) {
                        val needMb = (missing + SPACE_MARGIN_BYTES) / BYTES_PER_MB
                        _state.value = DownloadState.Failed(context.getString(R.string.tts_error_no_space, needMb))
                        return@withLock
                    }
                    try {
                        model.files.forEach { fetch(model, it) }
                        _state.value = DownloadState.Done
                    } catch (e: CancellationException) {
                        _state.value = restingState(model)
                        throw e
                    } catch (_: IOException) {
                        // 멈추기를 누른 뒤 응답 없는 연결이 끊긴 것이면 오류가 아니라 멈춤이다.
                        _state.value =
                            if (isActive) DownloadState.Failed(context.getString(R.string.tts_error_network)) else restingState(model)
                    }
                }
            }

        private suspend fun fetch(
            model: TtsModel,
            file: ModelFile,
        ) {
            val dir = model.dir(context)
            val target = File(dir, file.name)
            if (target.length() > 0) return
            val part = partFile(dir, file)
            val before = receivedBytes(model) - part.length()
            downloadResumable(
                part = part,
                target = target,
                open = { offset -> openRemote(model.url(file), offset) },
                onProgress = { _state.value = DownloadState.Downloading(before + it, model.totalBytes) },
            )
        }

        private fun openRemote(
            url: String,
            offset: Long,
        ): RemoteFile {
            val conn =
                (URL(url).openConnection() as HttpURLConnection).apply {
                    connectTimeout = CONNECT_TIMEOUT
                    readTimeout = READ_TIMEOUT
                    instanceFollowRedirects = true
                    if (offset > 0) setRequestProperty("Range", "bytes=$offset-")
                }
            return when (val code = conn.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    RemoteFile(0, conn.contentLengthLong, conn.inputStream, conn::disconnect)
                }

                HttpURLConnection.HTTP_PARTIAL -> {
                    RemoteFile(offset, conn.contentLengthLong, conn.inputStream, conn::disconnect)
                }

                else -> {
                    conn.disconnect()
                    // 받아 둔 조각이 원본보다 길거나 이미 끝까지 받은 경우 — 처음부터 다시 받는다.
                    if (code == HTTP_RANGE_NOT_SATISFIABLE && offset > 0) return openRemote(url, 0)
                    throw IOException("HTTP $code")
                }
            }
        }

        private fun receivedBytes(model: TtsModel): Long {
            val dir = model.dir(context)
            return model.files.sumOf { File(dir, it.name).length() + partFile(dir, it).length() }
        }

        private fun restingState(model: TtsModel): DownloadState {
            val received = receivedBytes(model)
            return if (received > 0 && !isDownloaded(model)) DownloadState.Paused(received, model.totalBytes) else DownloadState.Idle
        }

        private fun partFile(
            dir: File,
            file: ModelFile,
        ) = File(dir, "${file.name}.part")

        fun delete(model: TtsModel) {
            model.dir(context).deleteRecursively()
            _state.value = DownloadState.Idle
        }

        private companion object {
            const val CONNECT_TIMEOUT = 30_000
            const val READ_TIMEOUT = 15_000
            const val HTTP_RANGE_NOT_SATISFIABLE = 416
            const val BYTES_PER_MB = 1_000_000L

            /** 받은 뒤에도 기기가 꽉 차지 않게 남겨 둘 여유. */
            const val SPACE_MARGIN_BYTES = 20 * BYTES_PER_MB
        }
    }
