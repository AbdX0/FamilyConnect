package com.usd.familyconnect.data.repository

import com.usd.familyconnect.data.model.Presence
import kotlinx.coroutines.flow.Flow

/**
 * Interface defining operations for managing and observing user presence.
 */
interface PresenceRepository {
    suspend fun setOnline(userId: String): Result<Unit>
    suspend fun setOffline(userId: String): Result<Unit>
    suspend fun updateDeviceToken(userId: String, token: String): Result<Unit>
    suspend fun updateCallingStatus(userId: String, callId: String): Result<Unit>
    suspend fun clearCallingStatus(userId: String): Result<Unit>
    fun observePresence(userId: String): Flow<Presence?>
    fun observeAllPresence(): Flow<List<Presence>>
}
