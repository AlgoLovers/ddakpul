package com.ddakpul.math.presentation.common.tts

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.OutputStream

/**
 * [part]에 남은 부분부터 이어받아, 예고된 길이를 모두 받았을 때만 [target]으로 이름을 바꾼다.
 * 중간에 멈추거나 끊기면 [part]를 남겨 다음에 이어받는다. 잘린 파일은 [target]이 되지 않는다.
 *
 * @param open 주어진 위치부터 원격 파일을 연다.
 * @param onProgress 이 파일에서 지금까지 받은 바이트.
 */
suspend fun downloadResumable(
    part: File,
    target: File,
    open: (offset: Long) -> RemoteFile,
    onProgress: (Long) -> Unit,
) {
    open(part.length()).use { remote ->
        val received = FileOutputStream(part, remote.offset > 0).use { copy(remote, it, onProgress) }
        if (remote.length >= 0 && received != remote.offset + remote.length) {
            throw IOException("incomplete: $received/${remote.offset + remote.length}")
        }
    }
    if (!part.renameTo(target)) throw IOException("rename failed: ${target.name}")
}

/** 취소를 확인하며 옮겨 적고, 이 파일에서 지금까지 받은 바이트를 돌려준다. */
private suspend fun copy(
    remote: RemoteFile,
    out: OutputStream,
    onProgress: (Long) -> Unit,
): Long {
    var received = remote.offset
    val buffer = ByteArray(BUFFER_SIZE)
    var read = remote.stream.read(buffer)
    while (read >= 0) {
        out.write(buffer, 0, read)
        received += read
        onProgress(received)
        currentCoroutineContext().ensureActive()
        read = remote.stream.read(buffer)
    }
    return received
}

private const val BUFFER_SIZE = 64 * 1024
