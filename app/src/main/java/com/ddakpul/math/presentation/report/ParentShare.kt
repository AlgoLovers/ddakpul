package com.ddakpul.math.presentation.report

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ddakpul.math.R
import com.ddakpul.math.core.designsystem.component.ButtonShape
import com.ddakpul.math.core.designsystem.component.Section
import com.ddakpul.math.core.designsystem.component.WordText
import com.ddakpul.math.domain.model.MathArea
import com.ddakpul.math.domain.model.ParentTalk
import com.ddakpul.math.domain.model.WeeklySummary
import com.ddakpul.math.presentation.common.ParentGateDialog

/** 주간 요약을 자연스러운 한 문단으로 조립한다(화면과 공유 문구가 같은 문장을 쓴다). */
internal fun WeeklySummary.paragraph(context: Context): String {
    if (solved == 0) return context.getString(R.string.weekly_none)
    return buildString {
        append(context.getString(R.string.weekly_base, studyDays, solved, accuracyPercent))
        deltaPercentPoint?.let { delta ->
            if (delta > 0) {
                append(' ')
                append(context.getString(R.string.weekly_delta_up, delta))
            } else if (delta < 0) {
                append(' ')
                append(context.getString(R.string.weekly_delta_down, -delta))
            }
        }
        weakConcept?.let { concept ->
            append(' ')
            append(context.getString(R.string.weekly_weak, concept))
        }
    }
}

/** 영역별 질문 목록에서 이번 주 질문을 고른다 — 주가 바뀌면 다음 질문. */
internal fun ParentTalk.question(context: Context): String {
    val arrayRes =
        when (area) {
            MathArea.NUMBER_OPERATION -> R.array.talk_number_operation
            MathArea.CHANGE_RELATION -> R.array.talk_change_relation
            MathArea.SHAPE_MEASUREMENT -> R.array.talk_shape_measurement
            MathArea.DATA_POSSIBILITY -> R.array.talk_data_possibility
        }
    val questions = context.resources.getStringArray(arrayRes)
    return questions[Math.floorMod(week, questions.size.toLong()).toInt()]
}

/**
 * 가족에게 보낼 요약 문구. 숫자 요약 + 이번 주 대화 질문 + 앱 소개 한 줄.
 * 아이 이름·문제 내용 같은 학습 기록 원본은 넣지 않는다 — 부모가 직접 고른 앱으로 보내는 글이다.
 */
internal fun buildParentShareText(
    context: Context,
    summary: WeeklySummary?,
    talk: ParentTalk?,
): String =
    buildString {
        appendLine(context.getString(R.string.share_summary_header))
        summary?.let { appendLine(it.paragraph(context)) }
        talk?.let {
            appendLine()
            appendLine(context.getString(R.string.share_summary_talk_label))
            appendLine(it.question(context))
            appendLine(context.getString(R.string.report_talk_hint))
        }
        appendLine()
        append(context.getString(R.string.share_summary_footer))
    }

/**
 * "이번 주 아이와 나눠 볼 질문" 카드 + 요약 보내기. 보내기는 바깥 앱으로 나가는 동작이라
 * 부모 확인 게이트를 거친다(아이가 혼자 메신저로 보내지 않게).
 */
@Composable
internal fun ParentTalkCard(
    talk: ParentTalk,
    summary: WeeklySummary?,
) {
    val context = LocalContext.current
    var showGate by rememberSaveable { mutableStateOf(false) }
    Section(title = stringResource(R.string.report_talk_title)) {
        WordText(text = talk.question(context), style = MaterialTheme.typography.bodyLarge)
        WordText(
            text = stringResource(R.string.report_talk_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedButton(shape = ButtonShape, onClick = { showGate = true }) {
            Icon(imageVector = Icons.Filled.Share, contentDescription = null)
            WordText(
                text = stringResource(R.string.report_share_button),
                modifier = Modifier.padding(start = 6.dp),
            )
        }
    }
    if (showGate) {
        ParentGateDialog(
            onVerified = {
                showGate = false
                val send =
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, buildParentShareText(context, summary, talk))
                    }
                runCatching {
                    context.startActivity(Intent.createChooser(send, context.getString(R.string.report_share_chooser)))
                }
            },
            onDismiss = { showGate = false },
        )
    }
}
