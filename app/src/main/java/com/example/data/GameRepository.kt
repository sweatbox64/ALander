package com.example.data

import com.example.domain.EndlessRunEntityMapper
import com.example.domain.LiveryId
import com.example.domain.UpgradeType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GameRepository(private val dao: GameDao) {
    val levels: Flow<List<LevelProgressEntity>> = dao.observeAllLevels()
    val profile: Flow<PlayerProfileEntity> = dao.observeProfile().map { it ?: PlayerProfileEntity() }
    val topEndlessRuns: Flow<List<EndlessRunEntity>> = dao.observeTopEndlessRuns()
    val realisticProgress: Flow<List<RealisticProgressEntity>> = dao.observeRealisticProgress()

    suspend fun ensureInitialized() {
        val currentProfile = dao.getProfileSnapshot()
        if (currentProfile == null) {
            dao.upsertProfile(PlayerProfileEntity())
        }
        val existingLevels = dao.getAllLevelsSnapshot()
        if (existingLevels.size < 50) {
            val map = existingLevels.associateBy { it.levelNumber }
            val fullList = (1..50).map { lvl ->
                map[lvl] ?: LevelProgressEntity(
                    levelNumber = lvl,
                    sector = ((lvl - 1) / 10) + 1,
                    unlocked = lvl == 1
                )
            }
            dao.upsertLevels(fullList)
        }
        val existingRealistic = dao.getRealisticProgressSnapshot()
        if (existingRealistic.size < 8) {
            val rMap = existingRealistic.associateBy { it.contractId }
            val fullRealistic = (1..8).map { id ->
                rMap[id] ?: RealisticProgressEntity(
                    contractId = id,
                    unlocked = id == 1
                )
            }
            dao.upsertRealisticProgressList(fullRealistic)
        }
    }

    suspend fun getProfile(): PlayerProfileEntity {
        ensureInitialized()
        return dao.getProfileSnapshot() ?: PlayerProfileEntity()
    }

    suspend fun recordCampaignCompletion(
        levelNumber: Int,
        sideOne: Boolean,
        sideTwo: Boolean,
        score: Int,
        fuelPercent: Int,
        timeSec: Float,
        baseCredits: Int
    ): Int {
        ensureInitialized()
        val current = dao.getLevel(levelNumber) ?: LevelProgressEntity(
            levelNumber = levelNumber,
            sector = ((levelNumber - 1) / 10) + 1,
            unlocked = true
        )
        val mergedSideOne = current.sideOneCompleted || sideOne
        val mergedSideTwo = current.sideTwoCompleted || sideTwo
        val newStars = 1 + (if (mergedSideOne) 1 else 0) + (if (mergedSideTwo) 1 else 0)
        val extraStarBonus = (newStars - current.bestStars).coerceAtLeast(0) * 65
        val firstClearBonus = if (!current.primaryCompleted) baseCredits else (baseCredits * 0.35f).toInt()
        val totalCreditsAwarded = firstClearBonus + extraStarBonus

        val updated = current.copy(
            unlocked = true,
            primaryCompleted = true,
            sideOneCompleted = mergedSideOne,
            sideTwoCompleted = mergedSideTwo,
            bestStars = maxOf(current.bestStars, newStars),
            bestScore = maxOf(current.bestScore, score),
            bestFuelPercent = maxOf(current.bestFuelPercent, fuelPercent),
            fastestTimeSec = if (current.fastestTimeSec <= 0f) timeSec else minOf(current.fastestTimeSec, timeSec),
            touchdownCount = current.touchdownCount + 1
        )
        dao.upsertLevel(updated)

        if (levelNumber < 50) {
            val next = dao.getLevel(levelNumber + 1) ?: LevelProgressEntity(
                levelNumber = levelNumber + 1,
                sector = (levelNumber / 10) + 1,
                unlocked = true
            )
            if (!next.unlocked) {
                dao.upsertLevel(next.copy(unlocked = true))
            }
        }

        val profile = dao.getProfileSnapshot() ?: PlayerProfileEntity()
        dao.upsertProfile(
            profile.copy(
                credits = profile.credits + totalCreditsAwarded,
                lastPlayedLevel = (levelNumber + 1).coerceAtMost(50)
            )
        )
        return totalCreditsAwarded
    }

    suspend fun recordEndlessDropCredit(creditsEarned: Int, streak: Int, totalScore: Int) {
        val profile = getProfile()
        dao.upsertProfile(
            profile.copy(
                credits = profile.credits + creditsEarned,
                bestEndlessStreak = maxOf(profile.bestEndlessStreak, streak),
                bestEndlessScore = maxOf(profile.bestEndlessScore, totalScore)
            )
        )
    }

    suspend fun logEndlessRun(
        streakReached: Int,
        totalScore: Int,
        bestGrade: String
    ) {
        if (streakReached <= 0 && totalScore <= 0) return
        val profile = getProfile()
        val tier = (streakReached / 3) + 1
        dao.insertEndlessRun(
            EndlessRunEntity(
                streakReached = streakReached,
                totalScore = totalScore,
                highestTier = tier,
                bestLandingGrade = bestGrade,
                liveryId = profile.equippedLivery
            )
        )
        dao.upsertProfile(
            profile.copy(
                bestEndlessStreak = maxOf(profile.bestEndlessStreak, streakReached),
                bestEndlessScore = maxOf(profile.bestEndlessScore, totalScore)
            )
        )
    }

    suspend fun purchaseUpgrade(type: UpgradeType): Boolean {
        val profile = getProfile()
        val currentLevel = when (type) {
            UpgradeType.THRUSTER -> profile.thrusterLevel
            UpgradeType.FUEL_TANK -> profile.fuelTankLevel
            UpgradeType.HULL_GEAR -> profile.hullGearLevel
            UpgradeType.RCS_GYRO -> profile.rcsGyroLevel
            UpgradeType.MAGNET -> profile.magnetLevel
            UpgradeType.STABILIZER -> profile.stabilizerLevel
        }
        val cost = type.costForNextLevel(currentLevel) ?: return false
        if (profile.credits < cost) return false
        val updated = when (type) {
            UpgradeType.THRUSTER -> profile.copy(credits = profile.credits - cost, thrusterLevel = currentLevel + 1)
            UpgradeType.FUEL_TANK -> profile.copy(credits = profile.credits - cost, fuelTankLevel = currentLevel + 1)
            UpgradeType.HULL_GEAR -> profile.copy(credits = profile.credits - cost, hullGearLevel = currentLevel + 1)
            UpgradeType.RCS_GYRO -> profile.copy(credits = profile.credits - cost, rcsGyroLevel = currentLevel + 1)
            UpgradeType.MAGNET -> profile.copy(credits = profile.credits - cost, magnetLevel = currentLevel + 1)
            UpgradeType.STABILIZER -> profile.copy(credits = profile.credits - cost, stabilizerLevel = currentLevel + 1)
        }
        dao.upsertProfile(updated)
        return true
    }

    suspend fun unlockOrEquipLivery(livery: LiveryId): Boolean {
        val profile = getProfile()
        val unlockedSet = EndlessRunEntityMapper.parseCsv(profile.unlockedLiveriesCsv).toMutableSet()
        if (unlockedSet.contains(livery.name)) {
            dao.upsertProfile(profile.copy(equippedLivery = livery.name))
            return true
        }
        if (profile.credits < livery.cost) return false
        unlockedSet.add(livery.name)
        dao.upsertProfile(
            profile.copy(
                credits = profile.credits - livery.cost,
                equippedLivery = livery.name,
                unlockedLiveriesCsv = unlockedSet.joinToString(",")
            )
        )
        return true
    }

    suspend fun updateSettings(
        soundEnabled: Boolean? = null,
        hapticsEnabled: Boolean? = null,
        showTrajectory: Boolean? = null,
        leftHandedControls: Boolean? = null
    ) {
        val profile = getProfile()
        dao.upsertProfile(
            profile.copy(
                soundEnabled = soundEnabled ?: profile.soundEnabled,
                hapticsEnabled = hapticsEnabled ?: profile.hapticsEnabled,
                showTrajectory = showTrajectory ?: profile.showTrajectory,
                leftHandedControls = leftHandedControls ?: profile.leftHandedControls
            )
        )
    }

    suspend fun recordRealisticContractCompletion(
        contractId: Int,
        bonusOne: Boolean,
        bonusTwo: Boolean,
        deltaVLeft: Int,
        timeSec: Float,
        baseCredits: Int
    ): Int {
        ensureInitialized()
        val current = dao.getRealisticContract(contractId) ?: RealisticProgressEntity(
            contractId = contractId,
            unlocked = true
        )
        val mergedOne = current.bonusOneCompleted || bonusOne
        val mergedTwo = current.bonusTwoCompleted || bonusTwo
        val newStars = 1 + (if (mergedOne) 1 else 0) + (if (mergedTwo) 1 else 0)
        val extraStarBonus = (newStars - current.bestStars).coerceAtLeast(0) * 90
        val clearCredits = if (!current.completed) baseCredits else (baseCredits * 0.4f).toInt()
        val totalAwarded = clearCredits + extraStarBonus

        dao.upsertRealisticProgress(
            current.copy(
                unlocked = true,
                completed = true,
                bestStars = maxOf(current.bestStars, newStars),
                bonusOneCompleted = mergedOne,
                bonusTwoCompleted = mergedTwo,
                bestDeltaVLeft = maxOf(current.bestDeltaVLeft, deltaVLeft),
                fastestTimeSec = if (current.fastestTimeSec <= 0f) timeSec else minOf(current.fastestTimeSec, timeSec)
            )
        )
        if (contractId < 8) {
            val next = dao.getRealisticContract(contractId + 1) ?: RealisticProgressEntity(
                contractId = contractId + 1,
                unlocked = true
            )
            if (!next.unlocked) {
                dao.upsertRealisticProgress(next.copy(unlocked = true))
            }
        }
        val profile = dao.getProfileSnapshot() ?: PlayerProfileEntity()
        dao.upsertProfile(profile.copy(credits = profile.credits + totalAwarded))
        return totalAwarded
    }

    suspend fun resetAllProgress() {
        dao.clearEndlessRuns()
        dao.clearLevels()
        dao.clearRealisticProgress()
        dao.clearProfile()
        ensureInitialized()
    }
}
