package com.example.plantcare_f.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.plantcare_f.R
import com.example.plantcare_f.ui.Routes
import com.example.plantcare_f.ui.components.PcBackground
import com.example.plantcare_f.ui.components.PcButton
import com.example.plantcare_f.ui.components.VSpace
import com.example.plantcare_f.ui.theme.LeafGreen
import com.example.plantcare_f.ui.theme.LeafGreenLight
import com.example.plantcare_f.ui.theme.PeachBackground
import com.example.plantcare_f.ui.theme.SageBackground

/* SCR-00. Заставка. */
@Composable
fun SplashScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(PeachBackground, SageBackground, LeafGreenLight.copy(alpha = 0.6f)))),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(
                painter = painterResource(R.drawable.logo_pc),
                contentDescription = "Логотип PLANTCARE",
                modifier = Modifier.size(120.dp).clip(RoundedCornerShape(26.dp)),
            )
            VSpace(16)
            Text("PLANTCARE", style = MaterialTheme.typography.headlineLarge, color = LeafGreen)
        }
    }
}

/** SCR-01. Главное меню. */
@Composable
fun MenuScreen(onOpen: (String) -> Unit) {
    PcBackground {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            VSpace(40)
            Text("PLANTCARE", style = MaterialTheme.typography.headlineLarge, color = LeafGreen)
            VSpace(36)
            Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                PcButton("Добавить растение", { onOpen(Routes.ADD) }, Modifier.fillMaxWidth())
                PcButton("Библиотека", { onOpen(Routes.LIBRARY) }, Modifier.fillMaxWidth())
                PcButton("Компас", { onOpen(Routes.COMPASS) }, Modifier.fillMaxWidth())
                PcButton("Напоминания", { onOpen(Routes.REMINDERS) }, Modifier.fillMaxWidth())
            }
        }
    }
}
