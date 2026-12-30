package com.ddakpul.math.presentation.privacy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ddakpul.math.R
import com.ddakpul.math.core.designsystem.component.TitledText
import com.ddakpul.math.core.designsystem.component.WordText

private val CONTENT_MAX_WIDTH = 560.dp

/**
 * 개인정보·데이터 안전 안내 화면. 스토어(키즈 카테고리) 요건이자, "광고 없음·데이터 기기 안"이라는
 * 신뢰 메시지를 그대로 보여주는 자리. 온디바이스·무서버 구조를 사실 그대로 적는다.
 */
@Composable
fun PrivacyScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = CONTENT_MAX_WIDTH).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WordText(
                    text = stringResource(R.string.privacy_title),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                TextButton(onClick = onBack) { WordText(stringResource(R.string.privacy_back)) }
            }

            WordText(
                text = stringResource(R.string.privacy_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TitledText(stringResource(R.string.privacy_item1_title), stringResource(R.string.privacy_item1_body))
            TitledText(stringResource(R.string.privacy_item2_title), stringResource(R.string.privacy_item2_body))
            TitledText(stringResource(R.string.privacy_item3_title), stringResource(R.string.privacy_item3_body))
            TitledText(stringResource(R.string.privacy_item4_title), stringResource(R.string.privacy_item4_body))
            TitledText(stringResource(R.string.privacy_item5_title), stringResource(R.string.privacy_item5_body))

            WordText(
                text = stringResource(R.string.privacy_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
