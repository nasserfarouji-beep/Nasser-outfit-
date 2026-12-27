package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.HairStyle
import com.example.data.model.MannequinConfig
import com.example.data.model.MannequinProfile
import com.example.data.model.SkinTone
import com.example.data.model.StudioBackground
import com.example.data.model.StyleTag
import com.example.ui.components.Mannequin3DController
import com.example.ui.components.Mannequin3DWebView
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalStrings
import com.example.ui.theme.AppThemeMode

/**
 * 9-step interactive onboarding (§5):
 * 0 language → 1 features → 2 profile & age (live mannequin) → 3 appearance →
 * 4 styles → 5 theme & background → 6 weather (optional) → 7 summary → 8 quick tour.
 */
@Composable
fun OnboardingScreen(
    language: AppLanguage,
    themeMode: AppThemeMode,
    mannequin: MannequinConfig,
    favoriteStylesCsv: String,
    weatherCity: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onUpdateMannequin: ((MannequinConfig) -> MannequinConfig) -> Unit,
    onSaveFavoriteStyles: (String) -> Unit,
    onSaveWeatherCity: (String) -> Unit,
    onFinish: () -> Unit
) {
    val s = LocalStrings.current
    var step by remember { mutableIntStateOf(0) }
    val totalSteps = 9
    var cityInput by remember(weatherCity) { mutableStateOf(weatherCity) }
    var selectedStyles by remember(favoriteStylesCsv) {
        mutableStateOf(favoriteStylesCsv.split(",").filter { it.isNotBlank() }.toSet())
    }
    val previewController = remember { Mannequin3DController() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp)
    ) {
        // Progress + Skip
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${step + 1} / $totalSteps",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            TextButton(
                onClick = onFinish,
                modifier = Modifier.testTag("onboarding_skip_button")
            ) { Text(s.actionSkip) }
        }
        LinearProgressIndicator(
            progress = { (step + 1).toFloat() / totalSteps.toFloat() },
            color = MaterialTheme.colorScheme.primary,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(999.dp))
        )
        Spacer(Modifier.height(18.dp))

        // Main Step Content
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            when (step) {
                0 -> {
                    Text(s.obLangTitle, style = MaterialTheme.typography.headlineLarge)
                    Text(s.obLangDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    AppLanguage.entries.forEach { lang ->
                        val sel = language == lang
                        Surface(
                            onClick = { onSelectLanguage(lang) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (sel) 2.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth().height(60.dp).testTag("ob_lang_${lang.code}")
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(lang.nativeLabel, style = MaterialTheme.typography.titleMedium)
                                if (sel) Icon(Icons.Filled.Check, null, tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
                1 -> {
                    Text(s.obFeaturesTitle, style = MaterialTheme.typography.headlineLarge)
                    Text(s.obFeaturesDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FeatureCard(Icons.Filled.Person, s.obFeature1)
                    FeatureCard(Icons.Filled.Checkroom, s.obFeature2)
                    FeatureCard(Icons.Filled.AutoAwesome, s.obFeature3)
                }
                2 -> {
                    Text(s.obProfileTitle, style = MaterialTheme.typography.headlineLarge)
                    Text(s.obProfileDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        Mannequin3DWebView(
                            config = mannequin,
                            garments = emptyList(),
                            controller = previewController,
                            autoRotate = true,
                            onSnapshot = {},
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MannequinProfile.entries) { p ->
                            FilterChip(
                                selected = mannequin.profile == p,
                                onClick = {
                                    onUpdateMannequin {
                                        it.copy(profile = p, hairStyleId = HairStyle.forProfile(p).first().id)
                                    }
                                },
                                label = { Text(p.label(s)) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
                3 -> {
                    Text(s.obLookTitle, style = MaterialTheme.typography.headlineLarge)
                    Text(s.obLookDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(s.skinTone, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(SkinTone.entries) { tone ->
                            val sel = mannequin.skinTone == tone
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(Color(android.graphics.Color.parseColor(tone.hex)))
                                    .border(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline, CircleShape)
                                    .clickable { onUpdateMannequin { it.copy(skinTone = tone) } }
                            )
                        }
                    }
                    Text(s.hairstyle, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HairStyle.forProfile(mannequin.profile)) { hs ->
                            FilterChip(
                                selected = mannequin.resolvedHairStyle == hs,
                                onClick = { onUpdateMannequin { it.copy(hairStyleId = hs.id) } },
                                label = { Text(hs.label(language)) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                    Text("${s.heightAdjust}: ${mannequin.effectiveHeightCm} cm", style = MaterialTheme.typography.titleSmall)
                    Slider(
                        value = mannequin.heightScale,
                        onValueChange = { v -> onUpdateMannequin { it.copy(heightScale = v) } },
                        valueRange = 0.90f..1.10f
                    )
                }
                4 -> {
                    Text(s.obStylesTitle, style = MaterialTheme.typography.headlineLarge)
                    Text(s.obStylesDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    StyleTag.assignableStyles.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            row.forEach { st ->
                                val sel = st.id in selectedStyles
                                FilterChip(
                                    selected = sel,
                                    onClick = {
                                        val next = if (sel) selectedStyles - st.id else selectedStyles + st.id
                                        selectedStyles = next
                                        onSaveFavoriteStyles(next.joinToString(","))
                                    },
                                    label = { Text(st.label, maxLines = 1) },
                                    modifier = Modifier.weight(1f).height(48.dp)
                                )
                            }
                        }
                    }
                }
                5 -> {
                    Text(s.obThemeTitle, style = MaterialTheme.typography.headlineLarge)
                    Text(s.obThemeDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(AppThemeMode.entries) { mode ->
                            val sel = mode == themeMode
                            Surface(
                                onClick = { onSelectTheme(mode) },
                                shape = RoundedCornerShape(16.dp),
                                color = mode.previewSurface,
                                border = BorderStroke(if (sel) 3.dp else 1.dp, if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                                modifier = Modifier.width(120.dp).height(76.dp)
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.SpaceBetween) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Box(Modifier.size(14.dp).clip(CircleShape).background(mode.previewPrimary))
                                        Box(Modifier.size(14.dp).clip(CircleShape).background(mode.previewSecondary))
                                    }
                                    Text(
                                        mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = mode.previewText
                                    )
                                }
                            }
                        }
                    }
                    Text(s.backgroundTitle, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(StudioBackground.STUDIO_DARK, StudioBackground.STUDIO_LIGHT, StudioBackground.RIAD, StudioBackground.RUNWAY, StudioBackground.NEON_NIGHT, StudioBackground.BEACH)) { bg ->
                            FilterChip(
                                selected = mannequin.background == bg,
                                onClick = { onUpdateMannequin { it.copy(background = bg) } },
                                label = { Text(bg.label(s)) },
                                modifier = Modifier.height(48.dp)
                            )
                        }
                    }
                }
                6 -> {
                    Text(s.obWeatherTitle, style = MaterialTheme.typography.headlineLarge)
                    Text(s.obWeatherDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedTextField(
                        value = cityInput,
                        onValueChange = { cityInput = it },
                        label = { Text(s.cityInputLabel) },
                        leadingIcon = { Icon(Icons.Filled.Cloud, null) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(s.weatherAttribution, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                7 -> {
                    Text(s.obSummaryTitle, style = MaterialTheme.typography.headlineLarge)
                    Text(s.obSummaryDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    SummaryRow(s.languageSection, language.nativeLabel)
                    SummaryRow(s.profileTitle, "${mannequin.profile.label(s)} · ${mannequin.effectiveHeightCm} cm")
                    SummaryRow(s.themeSection, themeMode.name)
                    SummaryRow(s.backgroundTitle, mannequin.background.label(s))
                    SummaryRow(s.weatherCardTitle, cityInput.ifBlank { "—" })
                }
                8 -> {
                    Text(s.obTourTitle, style = MaterialTheme.typography.headlineLarge)
                    Text(s.obTourDesc, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FeatureCard(Icons.Filled.Person, "${s.navDressing} · ${s.navWardrobe} · ${s.navLooks} · ${s.navPlanning} · ${s.navMore}")
                    FeatureCard(Icons.Filled.AutoAwesome, s.quickBubbleHint)
                }
            }
        }

        // Bottom Back / Next
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step -= 1 },
                    modifier = Modifier.weight(1f).height(52.dp).testTag("onboarding_back_button")
                ) { Text(s.actionBack) }
            }
            Button(
                onClick = {
                    if (step == 6 && cityInput.isNotBlank()) onSaveWeatherCity(cityInput)
                    if (step < totalSteps - 1) step += 1 else onFinish()
                },
                modifier = Modifier.weight(1f).height(52.dp).testTag("onboarding_next_button")
            ) {
                Text(if (step == totalSteps - 1) s.obStartBtn else s.actionNext)
            }
        }
    }
}

@Composable
private fun FeatureCard(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
