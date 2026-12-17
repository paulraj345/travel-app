package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class Itinerary(
    @DocumentId
    val id: String = "",
    val title: String = "",
    val destination: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val notes: String = "",
    val dailyPlanJson: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Attraction(
    @DocumentId
    val id: String = "",
    val name: String = "",
    val city: String = "",
    val description: String = "",
    val category: String = "Sightseeing",
    val imageUrl: String = "",
    val rating: Double = 4.5,
    val savedAt: Timestamp? = null
)
