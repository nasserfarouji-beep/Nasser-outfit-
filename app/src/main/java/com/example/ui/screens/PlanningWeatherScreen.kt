package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.PlannedOutfitEntity
import com.example.data.network.WeatherSnapshot
import com.example.ui.i18n.LocalStrings
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PlanningWeatherScreen(
    cityDefault: String,
    useMetric: Boolean,
    weather: WeatherSnapshot?,
    weatherLoading: Boolean,
    weatherError: String?,
    plannedOutfits: List<PlannedOutfitEntity>,
    onRefreshWeather: (String) -> Unit,
    onApplyWeatherTo3D: () -> Unit,
    onAddPlan: (dateIso: String, title: String, summary: String, occasion: String) -> Unit,
    onToggleWorn: (PlannedOutfitEntity) -> Unit,
    onDeletePlan: (PlannedOutfitEntity) -> Unit
) {
    val s = LocalStrings.current
    var cityInput by remember(cityDefault) { mutableStateOf(cityDefault) }
    var showAddDialog by remember { mutableStateOf(false) }

    val todayIso = remember {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(s.planningTitle, style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.onBackground)
        }

        // Open-Meteo Weather Card + Attribution
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Filled.Cloud, null, tint = MaterialTheme.colorScheme.primary)
                            Text(s.weatherCardTitle, style = MaterialTheme.typography.titleMedium)
                        }
                        if (weather != null) {
                            Text(
                                text = weather.formatTemp(useMetric),
                                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = cityInput,
                            onValueChange = { cityInput = it },
                            label = { Text(s.cityInputLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("planning_city_input")
                        )
                        Button(
                            onClick = { onRefreshWeather(cityInput) },
                            enabled = !weatherLoading && cityInput.isNotBlank(),
                            modifier = Modifier.height(52.dp).testTag("planning_weather_refresh")
                        ) {
                            if (weatherLoading) {
                                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            } else {
                                Icon(Icons.Filled.Refresh, s.refreshWeather)
                            }
                        }
                    }

                    if (weather != null) {
                        Text(
                            text = "${weather.city} · ${weather.conditionLabel(s.language)} · ${weather.windKmh.toInt()} km/h",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${s.whatToWearToday} ${weather.recommendationText(s.language)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onApplyWeatherTo3D,
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.Person, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.tryIn3D)
                        }
                    } else if (weatherError != null) {
                        Text(s.weatherOffline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    } else {
                        Text(s.weatherPrompt, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    // Mandatory Open-Meteo attribution (§8.4)
                    Text(
                        text = s.weatherAttribution,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Scheduled Outfits Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.scheduledOutfits, style = MaterialTheme.typography.titleMedium)
                OutlinedButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.height(48.dp).testTag("planning_add_button")
                ) {
                    Icon(Icons.Filled.Add, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.actionAdd)
                }
            }
        }

        if (plannedOutfits.isEmpty()) {
            item {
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
                        Icon(Icons.Filled.CalendarMonth, null, tint = MaterialTheme.colorScheme.primary)
                        Text(s.noPlanYet, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        } else {
            items(plannedOutfits, key = { it.id }) { plan ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (plan.worn) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = plan.worn, onCheckedChange = { onToggleWorn(plan) })
                        Column(modifier = Modifier.weight(1f)) {
                            Text(plan.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${plan.dateIso}${if (plan.occasion.isNotBlank()) " · ${plan.occasion}" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (plan.itemSummary.isNotBlank()) {
                                Text(plan.itemSummary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (plan.worn) {
                            Icon(Icons.Filled.CheckCircle, s.wornTodayBtn, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onDeletePlan(plan) }) {
                            Icon(Icons.Filled.DeleteOutline, s.actionDelete, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var dateIso by remember { mutableStateOf(todayIso) }
        var summary by remember { mutableStateOf("") }
        var occasion by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(s.addPlanTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(s.addPlanTitle) }, singleLine = true)
                    OutlinedTextField(value = dateIso, onValueChange = { dateIso = it }, label = { Text("YYYY-MM-DD") }, singleLine = true)
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text(s.navWardrobe) }, singleLine = true)
                    OutlinedTextField(value = occasion, onValueChange = { occasion = it }, label = { Text("Occasion") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (title.isNotBlank()) {
                        onAddPlan(dateIso, title, summary, occasion)
                        showAddDialog = false
                    }
                }) { Text(s.actionSave) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(s.actionCancel) }
            }
        )
    }
}
