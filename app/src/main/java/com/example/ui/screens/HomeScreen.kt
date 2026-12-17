package com.example.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.Itinerary
import com.example.ui.viewmodel.TravelViewModel

@Composable
fun HomeScreen(
    viewModel: TravelViewModel,
    onSignedOut: () -> Unit
) {
    val navController = rememberNavController()
    var selectedItinerary by remember { mutableStateOf<Itinerary?>(null) }

    if (selectedItinerary != null) {
        ItineraryDetailScreen(
            itinerary = selectedItinerary!!,
            onBack = { selectedItinerary = null }
        )
        return
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                NavigationBarItem(
                    icon = { Icon(Icons.Default.Map, contentDescription = "Itineraries") },
                    label = { Text("Itineraries") },
                    selected = currentRoute == "itineraries",
                    onClick = {
                        if (currentRoute != "itineraries") {
                            navController.navigate("itineraries") {
                                popUpTo("itineraries") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Explore, contentDescription = "Discover") },
                    label = { Text("Discover") },
                    selected = currentRoute == "discover",
                    onClick = {
                        if (currentRoute != "discover") {
                            navController.navigate("discover") {
                                popUpTo("itineraries") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Bookmark, contentDescription = "Saved") },
                    label = { Text("Saved") },
                    selected = currentRoute == "saved",
                    onClick = {
                        if (currentRoute != "saved") {
                            navController.navigate("saved") {
                                popUpTo("itineraries") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                    label = { Text("Profile") },
                    selected = currentRoute == "profile",
                    onClick = {
                        if (currentRoute != "profile") {
                            navController.navigate("profile") {
                                popUpTo("itineraries") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "itineraries",
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            composable("itineraries") {
                ItinerariesScreen(
                    viewModel = viewModel,
                    onSelectItinerary = { itinerary -> selectedItinerary = itinerary }
                )
            }
            composable("discover") {
                DiscoverScreen(viewModel = viewModel)
            }
            composable("saved") {
                SavedScreen(viewModel = viewModel)
            }
            composable("profile") {
                ProfileScreen(onSignedOut = onSignedOut)
            }
        }
    }
}
