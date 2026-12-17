package com.example.ui.viewmodel

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiTravelRepository
import com.example.data.Attraction
import com.example.data.Itinerary
import com.example.data.TravelRepository
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.json.JSONObject

sealed interface AiState {
    data object Idle : AiState
    data object Loading : AiState
    data class Success(val title: String, val summary: String, val rawJson: String) : AiState
    data class Error(val message: String) : AiState
}

class TravelViewModel(application: Application) : AndroidViewModel(application) {
    private val travelRepo = TravelRepository(application)
    private val aiRepo = AiTravelRepository()

    private val auth = Firebase.auth

    private val _currentUserId = MutableStateFlow(auth.currentUser?.uid ?: "")
    val currentUserId: StateFlow<String> = _currentUserId.asStateFlow()

    init {
        auth.addAuthStateListener { firebaseAuth ->
            _currentUserId.value = firebaseAuth.currentUser?.uid ?: ""
        }
    }

    val itineraries: StateFlow<List<Itinerary>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList())
            else travelRepo.observeItineraries(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedAttractions: StateFlow<List<Attraction>> = _currentUserId
        .flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList())
            else travelRepo.observeSavedAttractions(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _discoveredAttractions = MutableStateFlow<List<Attraction>>(emptyList())
    val discoveredAttractions: StateFlow<List<Attraction>> = _discoveredAttractions.asStateFlow()

    private val _aiItineraryState = MutableStateFlow<AiState>(AiState.Idle)
    val aiItineraryState: StateFlow<AiState> = _aiItineraryState.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    fun clearError() {
        _errorMessage.value = null
    }

    fun addItinerary(title: String, destination: String, startDate: String, endDate: String, notes: String, dailyPlanJson: String) {
        val uid = _currentUserId.value
        if (uid.isBlank()) return
        viewModelScope.launch {
            _isLoading.value = true
            val result = travelRepo.addItinerary(uid, title, destination, startDate, endDate, notes, dailyPlanJson)
            _isLoading.value = false
            if (result.isFailure) {
                _errorMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to save itinerary"
            }
        }
    }

    fun deleteItinerary(itineraryId: String) {
        val uid = _currentUserId.value
        if (uid.isBlank()) return
        viewModelScope.launch {
            travelRepo.deleteItinerary(uid, itineraryId)
        }
    }

    fun saveAttraction(attraction: Attraction) {
        val uid = _currentUserId.value
        if (uid.isBlank()) return
        viewModelScope.launch {
            travelRepo.saveAttraction(
                uid, attraction.name, attraction.city, attraction.description,
                attraction.category, attraction.imageUrl, attraction.rating
            )
        }
    }

    fun removeAttraction(attractionId: String) {
        val uid = _currentUserId.value
        if (uid.isBlank()) return
        viewModelScope.launch {
            travelRepo.removeAttraction(uid, attractionId)
        }
    }

    fun generateAiItinerary(destination: String, days: Int, travelStyle: String, budget: String) {
        viewModelScope.launch {
            _aiItineraryState.value = AiState.Loading
            val result = aiRepo.generateItineraryJson(destination, days, travelStyle, budget)
            if (result.isSuccess) {
                val jsonStr = result.getOrNull().orEmpty()
                try {
                    val jsonObj = JSONObject(jsonStr)
                    val title = jsonObj.optString("title", "$destination Trip")
                    val summary = jsonObj.optString("summary", "Custom AI Itinerary")
                    _aiItineraryState.value = AiState.Success(title, summary, jsonStr)
                } catch (e: Exception) {
                    _aiItineraryState.value = AiState.Error("Failed to parse AI response: ${e.localizedMessage}")
                }
            } else {
                _aiItineraryState.value = AiState.Error(result.exceptionOrNull()?.localizedMessage ?: "AI generation failed")
            }
        }
    }

    fun discoverAttractions(city: String, interests: String) {
        viewModelScope.launch {
            _isLoading.value = true
            val result = aiRepo.discoverAttractionsJson(city, interests)
            _isLoading.value = false
            if (result.isSuccess) {
                val jsonStr = result.getOrNull().orEmpty()
                try {
                    val jsonObj = JSONObject(jsonStr)
                    val array = jsonObj.getJSONArray("attractions")
                    val list = mutableListOf<Attraction>()
                    for (i in 0 until array.length()) {
                        val obj = array.getJSONObject(i)
                        list.add(
                            Attraction(
                                id = "ai_$i",
                                name = obj.optString("name", "Attraction"),
                                city = obj.optString("city", city),
                                description = obj.optString("description", ""),
                                category = obj.optString("category", "Sightseeing"),
                                rating = obj.optDouble("rating", 4.5)
                            )
                        )
                    }
                    _discoveredAttractions.value = list
                } catch (e: Exception) {
                    Log.e("TravelVM", "Failed to parse attractions JSON", e)
                    _errorMessage.value = "Failed to parse local attractions."
                }
            } else {
                _errorMessage.value = result.exceptionOrNull()?.localizedMessage ?: "Failed to discover attractions"
            }
        }
    }
}
