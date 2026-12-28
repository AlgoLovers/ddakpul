package com.ddakpul.math.core.designsystem.theme

import androidx.compose.ui.graphics.Color

// 딱풀 팔레트(2026-12, #70) — 흰 바탕에 검은 글자, 색은 쌓기나무가 낸다.
// 버튼은 파란 나무의 그늘진 면 하나로 통일한다. 그라데이션·색 번짐 그림자는 쓰지 않는다.

val WoodBlue = WoodTone(Color(0xFF8FC1F2), Color(0xFF4F93DB), Color(0xFF2F6FB5))
val WoodRed = WoodTone(Color(0xFFF7A79A), Color(0xFFE36B5A), Color(0xFFBE4A3B))
val WoodYellow = WoodTone(Color(0xFFFBE08A), Color(0xFFF0BF3A), Color(0xFFCB9A1C))
val WoodGreen = WoodTone(Color(0xFFA6DDB8), Color(0xFF5DB57C), Color(0xFF3C8F5B))
val WoodPlain = WoodTone(Color(0xFFF3D9A8), Color(0xFFD9AE6B), Color(0xFFC08F4A))

/** 문제 그림에서 나무의 모서리 — 개수를 세어야 하므로 라이트·다크 모두 진하게. */
val WoodInk = Color(0xFF5A3E1B)

/** 아직 쌓지 않은 자리. */
val WoodEmptyLight = WoodTone(Color(0xFFF3F3F3), Color(0xFFE4E4E4), Color(0xFFD6D6D6))
val WoodEmptyDark = WoodTone(Color(0xFF3D3D3D), Color(0xFF323232), Color(0xFF292929))

/** 탑을 아래부터 쌓는 색 차례. */
val WoodCycle = listOf(WoodBlue, WoodRed, WoodYellow, WoodGreen, WoodPlain)

// ── 역할 색: 파랑(누르는 것) · 초록(맞음) · 노랑(안내) · 빨강(틀림) ──
val Blue = Color(0xFF2F6FB5)
val BlueSoft = Color(0xFFE6F0FA)
val BlueDark = Color(0xFF173F6B)
val BlueLight = Color(0xFF8FC1F2)

val Green = Color(0xFF5DB57C)
val GreenSoft = Color(0xFFE5F4EA)
val GreenDark = Color(0xFF1E5A34)
val GreenLight = Color(0xFFA6DDB8)

val Yellow = Color(0xFFCB9A1C)
val YellowSoft = Color(0xFFFBF2D6)
val YellowDark = Color(0xFF6B4E00)
val YellowLight = Color(0xFFFBE08A)

val Red = Color(0xFFC4452F)
val RedSoft = Color(0xFFFBEAE6)
val RedDark = Color(0xFF7A2618)
val RedLight = Color(0xFFF7A79A)

/** 초록·노랑 위에 얹는 잉크 — 흰 글자는 본문 대비(4.5:1)에 못 미친다. */
val OnVividInk = Color(0xFF1C1C1C)

// ── 무채색 ──
val PaperLight = Color(0xFFFFFFFF)
val FillLight = Color(0xFFF4F4F4)
val LineLight = Color(0xFFE4E4E4)
val OutlineLight = Color(0xFFB8B8B8)
val InkLight = Color(0xFF1C1C1C)
val BodyLight = Color(0xFF636363)

val PaperDark = Color(0xFF141414)
val SheetDark = Color(0xFF1E1E1E)
val FillDark = Color(0xFF2A2A2A)
val LineDark = Color(0xFF353535)
val OutlineDark = Color(0xFF6E6E6E)
val InkDark = Color(0xFFEDEDED)
val BodyDark = Color(0xFFB3B3B3)
