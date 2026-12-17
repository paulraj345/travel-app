package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.Itinerary
import org.json.JSONObject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ItineraryDetailScreen(
    itinerary: Itinerary,
    onBack: () -> Unit
) {
    val daysList = remember(itinerary.dailyPlanJson) {
        val list = mutableListOf<Triple<Int, String, List<String>>>()
        try {
            if (itinerary.dailyPlanJson.isNotBlank()) {
                val jsonObj = JSONObject(itinerary.dailyPlanJson)
                val daysArray = jsonObj.optJSONArray("days")
                if (daysArray != null) {
                    for (i in 0 until daysArray.length()) {
                        val dayObj = daysArray.getJSONObject(i)
                        val dayNum = dayObj.optInt("dayNumber", i + 1)
                        val theme = dayObj.optString("theme", "Day $dayNum")
                        val actArray = dayObj.optJSONArray("activities")
                        val activities = mutableListOf<String>()
                        if (actArray != null) {
                            for (j in 0 until actArray.length()) {
                                activities.add(actArray.getString(j))
                            }
                        }
                        list.add(Triple(dayNum, theme, activities))
                    }
                }
            }
        } catch (e: Exception) {
            // fallback if not JSON
        }
        list
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(itinerary.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Destination: ${itinerary.destination}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = itinerary.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (daysList.isNotEmpty()) {
                items(daysList) { (dayNum, theme, activities) ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Day $dayNum: $theme",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            activities.forEach { activity ->
                                Text(
                                    text = "• $activity",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    Text(
                        text = itinerary.dailyPlanJson.ifBlank { "No detailed plan recorded." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}
