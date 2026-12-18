package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelNumber: Int,
    val sector: Int,
    val unlocked: Boolean,
    val bestStars: Int = 0,
    val primaryCompleted: Boolean = false,
    val sideOneCompleted: Boolean = false,
    val sideTwoCompleted: Boolean = false,
    val bestScore: Int = 0,
    val bestFuelPercent: Int = 0,
    val fastestTimeSec: Float = 0f,
    val touchdownCount: Int = 0
)

@Entity(tableName = "player_profile")
data class PlayerProfileEntity(
    @PrimaryKey val id: Int = 1,
    val credits: Int = 250,
    val thrusterLevel: Int = 1,
    val fuelTankLevel: Int = 1,
    val hullGearLevel: Int = 1,
    val rcsGyroLevel: Int = 1,
    val magnetLevel: Int = 1,
    val stabilizerLevel: Int = 0,
    val equippedLivery: String = "APOLLO_BONE",
    val unlockedLiveriesCsv: String = "APOLLO_BONE",
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    val showTrajectory: Boolean = true,
    val leftHandedControls: Boolean = false,
    val bestEndlessScore: Int = 0,
    val bestEndlessStreak: Int = 0,
    val lastPlayedLevel: Int = 1
)

@Entity(tableName = "endless_runs")
data class EndlessRunEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long = System.currentTimeMillis(),
    val streakReached: Int,
    val totalScore: Int,
    val highestTier: Int,
    val bestLandingGrade: String,
    val liveryId: String
)

@Entity(tableName = "realistic_progress")
data class RealisticProgressEntity(
    @PrimaryKey val contractId: Int,
    val unlocked: Boolean,
    val completed: Boolean = false,
    val bestStars: Int = 0,
    val bonusOneCompleted: Boolean = false,
    val bonusTwoCompleted: Boolean = false,
    val bestDeltaVLeft: Int = 0,
    val fastestTimeSec: Float = 0f
)
