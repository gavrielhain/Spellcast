package com.spellcast.duel.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun PermissionDialog(title: String, body: String, primary: String, onPrimary: () -> Unit, secondary: String, onSecondary: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color(0xCC05020C)), contentAlignment = Alignment.Center) {
        Panel(Modifier.padding(24.dp).fillMaxWidth(), border = Palette.cyan) {
            Text(title, style = glowStyle(Palette.cyan, 24), modifier = Modifier.fillMaxWidth())
            VerticalSpace(12.dp)
            Text(body, color = Palette.text, fontSize = 16.sp)
            VerticalSpace(20.dp)
            MagicButton(primary, color = Palette.cyan, height = 56.dp, onClick = onPrimary)
            VerticalSpace(10.dp)
            MagicButton(secondary, color = Palette.violet, height = 50.dp, onClick = onSecondary)
        }
    }
}
