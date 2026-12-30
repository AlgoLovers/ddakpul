package com.ddakpul.math.presentation.print

import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import android.text.TextPaint
import com.ddakpul.math.domain.common.toPercentInt
import com.ddakpul.math.domain.model.LearningStats
import com.ddakpul.math.domain.model.MathArea

/** 리포트 PDF에 찍을 고정 문구 — 리소스 접근은 화면에서 끝내고 생성기는 순수 문자열만 받는다. */
data class ReportTexts(
    val title: String,
    val generatedOn: String,
    /** (라벨, 값) 4쌍 — 이미 지역화된 문자열. 푼 문제·정답률·현재 난이도·연속 학습. */
    val summary: List<Pair<String, String>>,
    val sectionAreaTitle: String,
    val sectionWeakTitle: String,
    val sectionMistakeTitle: String,
    val weakEmpty: String,
    val mistakeEmpty: String,
    /** 오답 해소율 격려 문구(있으면). 없으면 null. */
    val recoveryLine: String?,
    val areaLabels: Map<MathArea, String>,
    val footer: String,
)

/**
 * 부모용 학습 리포트 PDF 생성기. A4 세로로는 한 장이고, 작은 종이에서는 다음 장으로 이어진다. 화면의 리포트를 종이/파일로 남길 수 있게 한다
 * (안드로이드 인쇄 프레임워크의 'PDF로 저장' 경유). 외부 전송·네트워크 없음 — 온디바이스 완결.
 */
internal class ReportPdfGenerator(
    private val paper: Paper,
    private val stats: LearningStats,
    private val texts: ReportTexts,
) {
    private val titlePaint =
        TextPaint().apply {
            textSize = 20f
            isFakeBoldText = true
            color = Color.BLACK
            isAntiAlias = true
        }
    private val metaPaint =
        TextPaint().apply {
            textSize = 10f
            color = Color.GRAY
            isAntiAlias = true
        }
    private val sectionPaint =
        TextPaint().apply {
            textSize = 13f
            isFakeBoldText = true
            color = Color.DKGRAY
            isAntiAlias = true
        }
    private val labelPaint =
        TextPaint().apply {
            textSize = 10f
            color = Color.GRAY
            isAntiAlias = true
        }
    private val valuePaint =
        TextPaint().apply {
            textSize = 17f
            isFakeBoldText = true
            color = Color.BLACK
            isAntiAlias = true
        }
    private val bodyPaint =
        TextPaint().apply {
            textSize = 12f
            color = Color.BLACK
            isAntiAlias = true
        }
    private val dividerPaint =
        Paint().apply {
            strokeWidth = 1f
            color = Color.LTGRAY
        }
    private val barBgPaint =
        Paint().apply {
            style = Paint.Style.FILL
            color = Color.rgb(0xEC, 0xEF, 0xF4)
            isAntiAlias = true
        }
    private val barFgPaint =
        Paint().apply {
            style = Paint.Style.FILL
            color = Color.rgb(0x4C, 0x6E, 0xF5)
            isAntiAlias = true
        }

    private val flow = PageFlow(paper, texts.footer, metaPaint)

    fun generate(): PdfDocument {
        drawHeader()
        drawSummary()
        drawAreaSection()
        drawWeakSection()
        drawMistakeSection()
        return flow.finish()
    }

    private fun drawHeader() {
        val baseline = flow.y + titlePaint.textSize
        flow.canvas.drawText(texts.title, paper.margin, baseline, titlePaint)
        flow.canvas.drawText(texts.generatedOn, paper.right - metaPaint.measureText(texts.generatedOn), baseline, metaPaint)
        flow.y += titlePaint.textSize + 12f
        flow.canvas.drawLine(paper.margin, flow.y, paper.right, flow.y, dividerPaint)
        flow.y += 22f
    }

    private fun drawSummary() {
        val items = texts.summary
        if (items.isEmpty()) return
        val colWidth = paper.contentWidth / items.size
        items.forEachIndexed { i, (label, value) ->
            val x = paper.margin + colWidth * i
            flow.canvas.drawText(label, x, flow.y, labelPaint)
            flow.canvas.drawText(value, x, flow.y + valuePaint.textSize + 4f, valuePaint)
        }
        flow.y += valuePaint.textSize + 30f
    }

    private fun drawAreaSection() {
        drawSectionTitle(texts.sectionAreaTitle)
        val rows =
            MathArea.entries.map { area ->
                val stat = stats.areaStats.firstOrNull { it.area == area }
                val accuracy = stat?.accuracy ?: 0f
                val value = if (stat == null || stat.solved == 0) "-" else "${accuracy.toPercentInt()}% (${stat.correct}/${stat.solved})"
                Triple(texts.areaLabels[area] ?: area.name, value, accuracy)
            }
        // 이름과 수의 자리는 실제 글 길이에 맞춘다 — 고정 폭이면 긴 영어 이름이 막대를 덮는다.
        val barX = paper.margin + rows.maxOf { bodyPaint.measureText(it.first) } + 12f
        val statX = paper.right - rows.maxOf { labelPaint.measureText(it.second) }
        val barWidth = statX - 8f - barX
        rows.forEach { (label, value, accuracy) ->
            flow.ensure(AREA_ROW_HEIGHT)
            val baseline = flow.y + bodyPaint.textSize
            flow.canvas.drawText(label, paper.margin, baseline, bodyPaint)
            flow.canvas.drawRoundRect(RectF(barX, flow.y + 3f, barX + barWidth, flow.y + 15f), 4f, 4f, barBgPaint)
            if (accuracy > 0f) {
                flow.canvas.drawRoundRect(RectF(barX, flow.y + 3f, barX + barWidth * accuracy, flow.y + 15f), 4f, 4f, barFgPaint)
            }
            flow.canvas.drawText(value, statX, baseline, labelPaint)
            flow.y += AREA_ROW_HEIGHT
        }
        flow.y += 12f
    }

    private fun drawWeakSection() {
        drawSectionTitle(texts.sectionWeakTitle)
        val weak =
            stats.conceptStats
                .filter { it.solved >= MIN_CONCEPT_SOLVED }
                .sortedBy { it.accuracy }
                .take(MAX_WEAK)
        if (weak.isEmpty()) flow.text(texts.weakEmpty, labelPaint)
        weak.forEach { c ->
            flow.text("• ${c.concept} — ${c.accuracy.toPercentInt()}% (${c.correct}/${c.solved})", bodyPaint)
        }
        flow.y += 16f
    }

    private fun drawMistakeSection() {
        drawSectionTitle(texts.sectionMistakeTitle)
        val mistakes = stats.recentMistakes.take(MAX_MISTAKES)
        if (mistakes.isEmpty()) flow.text(texts.mistakeEmpty, labelPaint)
        // 어떤 문제였는지 떠올릴 만큼만 — 전체 글은 앱의 오답 노트에 있다.
        mistakes.forEach { p -> flow.text(ellipsize("• ${p.statement.replace('\n', ' ')}", paper.contentWidth - 1f, bodyPaint), bodyPaint) }
        texts.recoveryLine?.let {
            flow.y += 6f
            flow.text(it, metaPaint)
        }
    }

    /** 제목만 장 끝에 남지 않게 다음 한 줄까지 자리를 본다. */
    private fun drawSectionTitle(title: String) {
        flow.ensure(sectionPaint.textSize + 10f + AREA_ROW_HEIGHT)
        flow.canvas.drawText(title, paper.margin, flow.y + sectionPaint.textSize, sectionPaint)
        flow.y += sectionPaint.textSize + 10f
    }

    /** 한 줄에 안 들어가면 말줄임(…) 처리. */
    private fun ellipsize(
        text: String,
        maxWidth: Float,
        paint: TextPaint,
    ): String {
        if (paint.measureText(text) <= maxWidth) return text
        val ellipsis = "…"
        var end = text.length
        while (end > 0 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--
        }
        return text.substring(0, end).trimEnd() + ellipsis
    }

    private companion object {
        const val AREA_ROW_HEIGHT = 24f
        const val MIN_CONCEPT_SOLVED = 2
        const val MAX_WEAK = 3
        const val MAX_MISTAKES = 6
    }
}
