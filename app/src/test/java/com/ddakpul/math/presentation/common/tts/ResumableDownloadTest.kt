package com.ddakpul.math.presentation.common.tts

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class ResumableDownloadTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val content = ByteArray(200_000) { (it % 251).toByte() }
    private lateinit var part: File
    private lateinit var target: File

    @Before
    fun setUp() {
        part = File(folder.root, "voice.bin.part")
        target = File(folder.root, "voice.bin")
    }

    private fun serve(offset: Long) = RemoteFile(offset, content.size - offset, content.inputStream(offset.toInt(), content.size - offset.toInt()))

    @Test
    fun `처음부터 받아 완성한다`() =
        runTest {
            downloadResumable(part, target, ::serve) {}

            assertThat(target.readBytes()).isEqualTo(content)
            assertThat(part.exists()).isFalse()
        }

    @Test
    fun `받다 만 곳부터 이어받는다`() =
        runTest {
            part.writeBytes(content.copyOf(70_000))
            var asked = -1L
            val progress = mutableListOf<Long>()

            downloadResumable(part, target, {
                asked = it
                serve(it)
            }) { progress += it }

            assertThat(asked).isEqualTo(70_000)
            assertThat(progress.first()).isGreaterThan(70_000)
            assertThat(target.readBytes()).isEqualTo(content)
        }

    @Test
    fun `서버가 이어받기를 무시하면 처음부터 다시 쓴다`() =
        runTest {
            part.writeBytes(ByteArray(70_000) { 1 })

            downloadResumable(part, target, { serve(0) }) {}

            assertThat(target.readBytes()).isEqualTo(content)
        }

    @Test
    fun `중간에 끊기면 완성하지 않고 받은 만큼 남긴다`() {
        assertThrows(IOException::class.java) {
            runTest {
                downloadResumable(part, target, { RemoteFile(0, content.size.toLong(), content.inputStream(0, 90_000)) }) {}
            }
        }

        assertThat(target.exists()).isFalse()
        assertThat(part.length()).isEqualTo(90_000)
    }

    @Test
    fun `멈추면 곧바로 그치고 받은 만큼 남긴다`() =
        runTest {
            var job: Job? = null
            job =
                launch {
                    downloadResumable(part, target, ::serve) { job?.cancel(CancellationException("pause")) }
                }
            job.join()

            assertThat(target.exists()).isFalse()
            assertThat(part.length()).isGreaterThan(0)
            assertThat(part.length()).isLessThan(content.size.toLong())
        }
}
