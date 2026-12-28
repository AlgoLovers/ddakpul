package com.ddakpul.math.presentation.print

import android.graphics.Canvas
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.ddakpul.math.core.designsystem.component.keepWordsTogether

/** 위에서 아래로 써 내려가다 종이가 모자라면 다음 장으로 넘기는 PDF 쓰기 도구. */
internal class PageFlow(
    private val paper: Paper,
    private val footer: String,
    private val footerPaint: TextPaint,
) {
    private val doc = PdfDocument()
    private var pageNumber = 0
    private var page = startPage()

    val canvas: Canvas get() = page.canvas

    /** 다음에 그릴 자리. 그린 만큼 부르는 쪽이 내린다. */
    var y = paper.margin

    /** 빈 장 하나에 들어가는 높이. */
    val pageCapacity: Float = paper.bottom - paper.margin

    /** 이 장에 남은 높이. */
    val remaining: Float get() = paper.bottom - y

    fun newPage() {
        finishPage()
        page = startPage()
        y = paper.margin
    }

    /** [height]만큼 남지 않았으면 다음 장으로 넘긴다. 이미 장의 맨 위라면 넘겨도 같으므로 그대로 둔다. */
    fun ensure(height: Float) {
        if (y + height > paper.bottom && y > paper.margin) newPage()
    }

    /** 글을 쓰고 [y]를 내린다. 한 장에 다 못 들어가면 줄 사이에서 끊어 다음 장에 잇는다. */
    fun text(
        text: String,
        paint: TextPaint,
        indent: Float = 0f,
    ) {
        val layout = textLayout(text, paint, indent)
        var line = 0
        while (line < layout.lineCount) {
            ensure((layout.getLineBottom(line) - layout.getLineTop(line)).toFloat())
            val top = layout.getLineTop(line)
            var end = line + 1
            while (end < layout.lineCount && y + layout.getLineBottom(end) - top <= paper.bottom) end++
            val height = layout.getLineTop(end) - top
            val checkpoint = canvas.save()
            canvas.translate(paper.margin + indent, y)
            canvas.clipRect(0f, 0f, layout.width.toFloat(), height.toFloat())
            canvas.translate(0f, -top.toFloat())
            layout.draw(canvas)
            canvas.restoreToCount(checkpoint)
            y += height
            line = end
        }
    }

    fun textHeight(
        text: String,
        paint: TextPaint,
        indent: Float = 0f,
    ): Float = textLayout(text, paint, indent).height.toFloat()

    fun finish(): PdfDocument {
        finishPage()
        return doc
    }

    private fun textLayout(
        text: String,
        paint: TextPaint,
        indent: Float,
    ): StaticLayout {
        val words = keepWordsTogether(text)
        return StaticLayout.Builder
            .obtain(words, 0, words.length, paint, (paper.contentWidth - indent).toInt())
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, LINE_SPACING)
            .build()
    }

    private fun startPage(): PdfDocument.Page {
        pageNumber++
        val info = PdfDocument.PageInfo.Builder(paper.widthPt, paper.heightPt, pageNumber).create()
        return doc.startPage(info).also { it.canvas.scale(paper.scale, paper.scale) }
    }

    private fun finishPage() {
        val label = "$footer · $pageNumber"
        val x = (paper.width - footerPaint.measureText(label)) / 2f
        canvas.drawText(label, x, paper.height - paper.margin / 2f, footerPaint)
        doc.finishPage(page)
    }

    private companion object {
        const val LINE_SPACING = 1.35f
    }
}
