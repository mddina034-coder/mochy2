package com.mochi.music

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Presets = listOf(
    "Rojo" to 0xFFFA2D48.toInt(),
    "Rosa" to 0xFFFF4F8B.toInt(),
    "Naranja" to 0xFFFF9500.toInt(),
    "Verde" to 0xFF30D158.toInt(),
    "Azul" to 0xFF0A84FF.toInt(),
    "Violeta" to 0xFFBF5AF2.toInt(),
    "Blanco" to 0xFFF2F2F7.toInt()
)

@Composable
fun SettingsScreen(onBack: () -> Unit, onOpenStore: () -> Unit = {}) {
    val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(AppSettings.accent, it) } }
    var hue by remember { mutableFloatStateOf(hsv[0]) }
    var sat by remember { mutableFloatStateOf(hsv[1].coerceIn(0.2f, 0.95f)) }

    fun applyCustom() =
        AppSettings.updateAccent(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, 0.97f)))

    fun selectPreset(argb: Int) {
        val t = FloatArray(3)
        android.graphics.Color.colorToHSV(argb, t)
        hue = t[0]; sat = t[1].coerceIn(0.2f, 0.95f)
        AppSettings.updateAccent(argb)
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 120.dp)) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(Surface2).tap(onClick = onBack),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.ChevronLeft, "Volver", tint = PinkDeep, modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.height(12.dp))
            ScreenTitle("Ajustes")
        }

        Section("Apariencia")
        // Selector de modo
        Row(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(CardColor).padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            listOf("Negro AMOLED" to ThemeMode.AMOLED, "Oscuro" to ThemeMode.DARK, "Claro" to ThemeMode.LIGHT)
                .forEach { (label, m) ->
                    val sel = AppSettings.mode == m
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                            .background(if (sel) Surface2 else Color.Transparent)
                            .tap { AppSettings.updateMode(m) }.padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label, fontSize = 14.sp,
                            fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (sel) Cocoa else CocoaSoft
                        )
                    }
                }
        }
        Text(
            "AMOLED usa negro puro: los píxeles se apagan y ahorras batería.",
            Modifier.padding(horizontal = 24.dp, vertical = 8.dp), color = CocoaSoft, fontSize = 12.sp
        )

        Spacer(Modifier.height(12.dp))
        Section("Color de acento")
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Presets.forEach { (name, argb) ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.size(46.dp).clip(CircleShape).background(Color(argb))
                            .then(
                                if (AppSettings.accent == argb) Modifier.border(3.dp, Cocoa, CircleShape)
                                else Modifier
                            )
                            .tap { selectPreset(argb) }
                    )
                    Text(name, fontSize = 11.sp, color = CocoaSoft, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Column(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(CardColor).padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Color personalizado", Modifier.weight(1f), color = Cocoa, fontWeight = FontWeight.Medium)
                Box(Modifier.size(26.dp).clip(CircleShape).background(PinkDeep))
            }
            Text("Tono", fontSize = 12.sp, color = CocoaSoft, modifier = Modifier.padding(top = 8.dp))
            Slider(
                value = hue, onValueChange = { hue = it; applyCustom() }, valueRange = 0f..360f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White, activeTrackColor = PinkDeep, inactiveTrackColor = Surface2
                )
            )
            Text("Intensidad", fontSize = 12.sp, color = CocoaSoft)
            Slider(
                value = sat, onValueChange = { sat = it; applyCustom() }, valueRange = 0.2f..0.95f,
                colors = SliderDefaults.colors(
                    thumbColor = Color.White, activeTrackColor = PinkDeep, inactiveTrackColor = Surface2
                )
            )
        }

        Spacer(Modifier.height(24.dp))
        Section("Mochi Store")
        Row(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(CardColor).tap(onClick = onOpenStore).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Mochi Store", Modifier.weight(1f), color = Cocoa, fontWeight = FontWeight.SemiBold)
            Text("Buscar funciones y actualizaciones  ›", color = PinkDeep, fontSize = 12.sp)
        }
        Spacer(Modifier.height(18.dp))

        Section("Módulos")
        Column(
            Modifier.padding(horizontal = 20.dp).fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(CardColor)
        ) {
            ModuleRegistry.all.forEachIndexed { idx, m ->
                if (idx > 0) Box(Modifier.padding(start = 70.dp).fillMaxWidth().height(0.5.dp).background(Cocoa.copy(alpha = 0.12f)))
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Pink),
                        contentAlignment = Alignment.Center
                    ) { Icon(m.icon, null, tint = PinkDeep) }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.name, color = Cocoa, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Text(m.description, color = CocoaSoft, fontSize = 12.sp)
                    }
                    Spacer(Modifier.width(10.dp))
                    IosSwitch(AppSettings.isModuleEnabled(m)) { AppSettings.setModuleEnabled(m, it) }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String) {
    Text(
        title, Modifier.padding(start = 24.dp, bottom = 8.dp),
        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CocoaSoft, letterSpacing = 0.5.sp
    )
}
