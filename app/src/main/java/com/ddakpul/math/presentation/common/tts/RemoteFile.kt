package com.ddakpul.math.presentation.common.tts

import java.io.InputStream

/**
 * 열린 원격 파일. [offset]은 서버가 실제로 보내기 시작한 위치(이어받기를 무시하면 0),
 * [length]는 앞으로 올 바이트 수(모르면 음수).
 */
class RemoteFile(
    val offset: Long,
    val length: Long,
    val stream: InputStream,
    private val onClose: () -> Unit = {},
) : AutoCloseable {
    override fun close() {
        stream.use { onClose() }
    }
}
