package com.ddakpul.math.presentation.print

import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.Executors

/**
 * PDF를 안드로이드 인쇄 프레임워크로 흘려보내는 어댑터(학습지·리포트 공용).
 * 인쇄 창에서 용지나 방향을 바꾸면 그 크기로 다시 만든다. 만드는 일은 화면이 멈추지 않게 뒤에서 한다.
 */
internal class PdfPrintAdapter(
    private val fileName: String,
    private val generatePdf: (Paper) -> PdfDocument,
) : PrintDocumentAdapter() {
    private val worker = Executors.newSingleThreadExecutor()
    private var paper = Paper.A4

    override fun onLayout(
        oldAttributes: PrintAttributes?,
        newAttributes: PrintAttributes?,
        cancellationSignal: CancellationSignal?,
        callback: LayoutResultCallback,
        extras: Bundle?,
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onLayoutCancelled()
            return
        }
        val media = newAttributes?.mediaSize
        paper = Paper.ofMils(media?.widthMils, media?.heightMils)
        val info =
            PrintDocumentInfo
                .Builder(fileName)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .build()
        callback.onLayoutFinished(info, true)
    }

    override fun onWrite(
        pages: Array<out PageRange>?,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback,
    ) {
        val target = paper
        worker.execute { write(target, destination, cancellationSignal, callback) }
    }

    override fun onFinish() {
        worker.shutdown()
    }

    private fun write(
        target: Paper,
        destination: ParcelFileDescriptor,
        cancellationSignal: CancellationSignal?,
        callback: WriteResultCallback,
    ) {
        if (cancellationSignal?.isCanceled == true) {
            callback.onWriteCancelled()
            return
        }
        val document = generatePdf(target)
        try {
            FileOutputStream(destination.fileDescriptor).use { output -> document.writeTo(output) }
            callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
        } catch (e: IOException) {
            callback.onWriteFailed(e.message)
        } finally {
            document.close()
        }
    }
}
