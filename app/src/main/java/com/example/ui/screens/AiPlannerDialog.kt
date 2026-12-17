package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.viewmodel.AiState
import com.example.ui.viewmodel.TravelViewModel

@Composable
fun AiPlannerDialog(
    viewModel: TravelViewModel,
    onDismiss: () -> Unit
) {
    var destination by remember { mutableStateOf("") }
    var days by remember { mutableStateOf("3") }
    var travelStyle by remember { mutableStateOf("Relaxed Sightseeing") }
    var budget by remember { mutableStateOf("Moderate") }

    val aiState by viewModel.aiItineraryState.collectAsState()

    LaunchedEffect(aiState) {
        if (aiState is AiState.Success) {
            val success = aiState as AiState.Success
            viewModel.addItinerary(
                title = success.title,
                destination = destination.ifBlank { "Destination" },
                startDate = "Upcoming",
                endDate = "$days Days",
                notes = success.summary,
                dailyPlanJson = success.rawJson
            )
            onDismiss()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("AI Itinerary Generator") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = destination,
                    onValueChange = { destination = it },
                    label = { Text("Destination (e.g. Kyoto, Paris)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = days,
                    onValueChange = { days = it },
                    label = { Text("Number of Days") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = travelStyle,
                    onValueChange = { travelStyle = it },
                    label = { Text("Travel Style (e.g. Foodie, Adventure)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = budget,
                    onValueChange = { budget = it },
                    label = { Text("Budget (e.g. Budget, Luxury, Moderate)") },
                    modifier = Modifier.fillMaxWidth()
                )

                if (aiState is AiState.Loading) {
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    Text("AI is crafting your custom itinerary...", style = MaterialTheme.typography.bodySmall)
                }

                if (aiState is AiState.Error) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = (aiState as AiState.Error).message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val d = days.toIntOrNull() ?: 3
                    viewModel.generateAiItinerary(destination, d, travelStyle, budget)
                },
                enabled = destination.isNotBlank() && aiState !is AiState.Loading
            ) {
                Text("Generate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
