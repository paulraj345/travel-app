package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class TravelRepository(context: Context) {
    private val databaseId = context.getString(R.string.firestore_database_id)
    private val firestore = FirebaseFirestore.getInstance(databaseId)

    private fun userItinerariesRef(userId: String) =
        firestore.collection("users").document(userId).collection("itineraries")

    private fun userAttractionsRef(userId: String) =
        firestore.collection("users").document(userId).collection("saved_attractions")

    fun observeItineraries(userId: String): Flow<List<Itinerary>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val subscription = userItinerariesRef(userId)
            .orderBy("createdAt", com.google.firebase.firestore.Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("TravelRepo", "Error observing itineraries", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Itinerary::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun addItinerary(
        userId: String,
        title: String,
        destination: String,
        startDate: String,
        endDate: String,
        notes: String,
        dailyPlanJson: String
    ): Result<Unit> {
        return try {
            if (userId.isBlank()) return Result.failure(Exception("User not authenticated"))
            val data = mapOf(
                "title" to title,
                "destination" to destination,
                "startDate" to startDate,
                "endDate" to endDate,
                "notes" to notes,
                "dailyPlanJson" to dailyPlanJson,
                "createdAt" to FieldValue.serverTimestamp()
            )
            userItinerariesRef(userId).add(data).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("TravelRepo", "Failed to add itinerary", e)
            Result.failure(e)
        }
    }

    suspend fun deleteItinerary(userId: String, itineraryId: String): Result<Unit> {
        return try {
            if (userId.isBlank()) return Result.failure(Exception("User not authenticated"))
            userItinerariesRef(userId).document(itineraryId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("TravelRepo", "Failed to delete itinerary", e)
            Result.failure(e)
        }
    }

    fun observeSavedAttractions(userId: String): Flow<List<Attraction>> = callbackFlow {
        if (userId.isBlank()) {
            trySend(emptyList())
            awaitClose {}
            return@callbackFlow
        }
        val subscription = userAttractionsRef(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("TravelRepo", "Error observing attractions", error)
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(Attraction::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { subscription.remove() }
    }

    suspend fun saveAttraction(
        userId: String,
        name: String,
        city: String,
        description: String,
        category: String,
        imageUrl: String,
        rating: Double
    ): Result<Unit> {
        return try {
            if (userId.isBlank()) return Result.failure(Exception("User not authenticated"))
            val data = mapOf(
                "name" to name,
                "city" to city,
                "description" to description,
                "category" to category,
                "imageUrl" to imageUrl,
                "rating" to rating,
                "savedAt" to FieldValue.serverTimestamp()
            )
            userAttractionsRef(userId).add(data).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("TravelRepo", "Failed to save attraction", e)
            Result.failure(e)
        }
    }

    suspend fun removeAttraction(userId: String, attractionId: String): Result<Unit> {
        return try {
            if (userId.isBlank()) return Result.failure(Exception("User not authenticated"))
            userAttractionsRef(userId).document(attractionId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("TravelRepo", "Failed to remove attraction", e)
            Result.failure(e)
        }
    }
}
