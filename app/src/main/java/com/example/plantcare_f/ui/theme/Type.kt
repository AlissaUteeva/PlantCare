package com.example.plantcare_f.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// На схеме шрифт с засечками. Пока используется системный Serif.
// Чтобы поставить свой шрифт: положите .ttf в res/font и замените FontFamily.Serif
// на FontFamily(Font(R.font.имя_файла)).
val AppFont = FontFamily.Serif

val Typography = Typography(
    headlineLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = 30.sp, letterSpacing = 3.sp),
    headlineMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = 24.sp, letterSpacing = 2.sp),
    titleLarge = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = 22.sp),
    titleMedium = TextStyle(fontFamily = AppFont, fontWeight = FontWeight.Normal, fontSize = 19.sp),
    bodyLarge = TextStyle(fontFamily = AppFont, fontSize = 17.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = AppFont, fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = AppFont, fontSize = 13.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = AppFont, fontSize = 17.sp),
    labelMedium = TextStyle(fontFamily = AppFont, fontSize = 14.sp),
)
