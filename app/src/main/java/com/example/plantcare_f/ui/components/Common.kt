package com.example.plantcare_f.ui.components

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.plantcare_f.R
import com.example.plantcare_f.ui.theme.ButtonFill
import com.example.plantcare_f.ui.theme.CardFillLight
import com.example.plantcare_f.ui.theme.CreamBackground
import com.example.plantcare_f.ui.theme.LeafGreen
import com.example.plantcare_f.ui.theme.SageBackground
import com.example.plantcare_f.ui.theme.Tan
import com.example.plantcare_f.ui.theme.TextBrown
import com.example.plantcare_f.ui.theme.TextBrownSoft
import com.example.plantcare_f.ui.theme.TextHint
import androidx.compose.foundation.layout.heightIn

/* Фон всех экранов. */
@Composable
fun PcBackground(content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(SageBackground, CreamBackground, CreamBackground),
                )
            )
            .safeDrawingPadding(),
        content = content,
    )
}

/* Заголовок экрана: стрелка «назад», PLANTCARE и название раздела. */
@Composable
fun PcHeader(subtitle: String?, onBack: (() -> Unit)?) {
    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
        if (onBack != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(ButtonFill)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_back),
                    contentDescription = "Назад",
                    tint = TextBrown,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("PLANTCARE", style = MaterialTheme.typography.headlineMedium, color = LeafGreen)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.titleMedium, color = TextBrownSoft)
            }
        }
    }
}

/* Скруглённая бежевая кнопка. */
@Composable
fun PcButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    large: Boolean = false,
    fill: Color = ButtonFill,
) {
    Box(
        modifier = modifier
            .heightIn(min = if (large) 64.dp else 58.dp)
            .clip(RoundedCornerShape(percent = 50)) // полностью круглые края
            .background(if (enabled) fill else fill.copy(alpha = 0.45f))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = if (large) 18.dp else 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = if (large) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium, // текст крупнее
            color = if (enabled) TextBrown else TextBrown.copy(alpha = 0.4f),
            textAlign = TextAlign.Center,
        )
    }
}

/* Полупрозрачная бежевая карточка. */
@Composable
fun PcCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    fill: Color = CardFillLight,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(fill)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(14.dp),
        content = content,
    )
}

/* Поле ввода в стиле схемы: подпись сверху, скруглённая плашка, подсказка внутри. */
@Composable
fun PcTextField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft)
        Spacer(Modifier.height(4.dp))
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            minLines = if (singleLine) 1 else 3,
            keyboardOptions = keyboardOptions,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextBrown),
            cursorBrush = SolidColor(TextBrown),
            modifier = Modifier.fillMaxWidth(),
            decorationBox = { inner ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(ButtonFill.copy(alpha = 0.75f))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    if (value.isEmpty()) {
                        Text(placeholder, style = MaterialTheme.typography.bodyLarge, color = TextHint)
                    }
                    inner()
                }
            },
        )
    }
}

/* Выбор одного варианта из нескольких (свет, тип напоминания). */
@Composable
fun <T> PcChips(options: List<T>, selected: T?, label: (T) -> String, onSelect: (T) -> Unit) {
    // Простой перенос по строкам по 2 чипа, чтобы не тянуть FlowRow.
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        options.chunked(2).forEach { rowItems ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                rowItems.forEach { option ->
                    val isSelected = option == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) Tan else ButtonFill.copy(alpha = 0.7f))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) TextBrown.copy(alpha = 0.4f) else Color.Transparent,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable { onSelect(option) }
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label(option), style = MaterialTheme.typography.bodyMedium, color = TextBrown, textAlign = TextAlign.Center)
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/**
 * Квадратик под фото растения.
 * [image] — имя файла из поля "image" в plants.json; файл кладётся в app/src/main/assets/plants/.
 * Пока картинок нет, показывается листик, МОМЕНТ ДЛЯ БУДУЩИХ ОБНОВЛЕНИЙ.
 */
@Composable
fun PlantPhoto(size: Int, modifier: Modifier = Modifier, image: String? = null) {
    val context = LocalContext.current
    val bitmap = remember(image) {
        image?.let { name ->
            runCatching {
                context.assets.open("plants/$name").use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
            }.getOrNull()
        }
    }
    Box(
        modifier = modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size / 4).dp))
            .background(Tan),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(bitmap = bitmap, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            Icon(
                painter = painterResource(R.drawable.ic_leaf),
                contentDescription = null,
                tint = CreamBackground.copy(alpha = 0.9f),
                modifier = Modifier.size((size * 0.55f).dp),
            )
        }
    }
}


@Composable
fun PcDialog(
    title: String,
    text: String? = null,
    confirm: String = "ОК",
    onConfirm: () -> Unit,
    dismiss: String? = null,
    onDismiss: () -> Unit = onConfirm,
    content: (@Composable () -> Unit)? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CreamBackground,
        shape = RoundedCornerShape(26.dp),
        title = {
            Text(title, style = MaterialTheme.typography.titleLarge, color = TextBrown, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        },
        text = if (text == null && content == null) null else {
            {
                Column {
                    if (text != null) Text(text, style = MaterialTheme.typography.bodyLarge, color = TextBrownSoft)
                    if (content != null) {
                        if (text != null) Spacer(Modifier.height(12.dp))
                        content()
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirm, style = MaterialTheme.typography.labelLarge, color = TextBrown)
            }
        },
        dismissButton = if (dismiss == null) null else {
            {
                TextButton(onClick = onDismiss) {
                    Text(dismiss, style = MaterialTheme.typography.labelLarge, color = TextBrownSoft)
                }
            }
        },
    )
}

/** Пара «подпись: значение» в карточке растения. */
@Composable
fun InfoRow(label: String, value: String) {
    if (value.isBlank()) return
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextBrownSoft)
        Text(value, style = MaterialTheme.typography.bodyLarge, color = TextBrown)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = TextBrown, modifier = modifier.padding(top = 8.dp, bottom = 4.dp))
}

@Composable
fun HSpace(dp: Int) = Spacer(Modifier.width(dp.dp))

@Composable
fun VSpace(dp: Int) = Spacer(Modifier.height(dp.dp))
