package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.core.preferences.UserSettings
import com.example.domain.model.BettingSlip
import com.example.domain.model.PredictionRecord
import com.example.domain.model.RiskLevel
import com.example.domain.model.SelectionSettlement
import com.example.domain.model.SlipSelection
import com.example.domain.model.SlipTier
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Cloud Firestore sync repository targeting the provisioned named database ID.
 * Always requires an authenticated Google user UID; guests remain local-only in Room.
 */
class FirestoreSyncRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth get() = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Google Sign-In required for Firestore cloud sync.")
        }
        return uid
    }

    private fun sanitizeDocId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120).ifBlank { "doc_default" }

    fun observePredictions(expectedUid: String): Flow<List<PredictionRecord>> = flow {
        if (expectedUid.isBlank()) return@flow
        val path = "users/$expectedUid/predictions"
        emitAll(
            db.collection("users").document(expectedUid).collection("predictions")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> doc.toPredictionRecord() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSlips(expectedUid: String): Flow<List<BettingSlip>> = flow {
        if (expectedUid.isBlank()) return@flow
        val path = "users/$expectedUid/slips"
        emitAll(
            db.collection("users").document(expectedUid).collection("slips")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc -> doc.toBettingSlip() }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == expectedUid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun upsertPrediction(pred: PredictionRecord): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "guest"}/predictions"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(pred.id)
            val docRef = db.collection("users").document(uid).collection("predictions").document(docId)
            docPath = docRef.path

            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "fixtureId" to sanitizeDocId(pred.fixtureId),
                    "homeTeam" to pred.homeTeam.take(120),
                    "awayTeam" to pred.awayTeam.take(120),
                    "leagueName" to pred.leagueName.take(120),
                    "marketKey" to pred.marketKey.take(64),
                    "marketName" to pred.marketName.take(120),
                    "selectionKey" to pred.selectionKey.take(64),
                    "selectionLabel" to pred.selectionLabel.take(120),
                    "originalProbability" to pred.originalProbability.coerceIn(0.0, 1.0),
                    "fairOdds" to pred.fairOdds.coerceIn(1.0, 1000.0),
                    "originalOdds" to pred.originalOdds?.takeIf { it in 1.0..1000.0 },
                    "originalEv" to pred.originalEv?.takeIf { it in -10.0..100.0 },
                    "predictionConfidence" to pred.predictionConfidence.coerceIn(0, 100),
                    "dataConfidence" to pred.dataConfidence.coerceIn(0, 100),
                    "dataSources" to pred.dataSources.take(240),
                    "modelVersion" to pred.modelVersion.take(80),
                    "settlement" to pred.settlement.name,
                    "kickoffUtc" to pred.kickoffUtc.coerceAtLeast(1L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val existingSettlement = snap.getString("settlement") ?: "PENDING"
                if (existingSettlement == "PENDING" && pred.settlement != SelectionSettlement.PENDING) {
                    docRef.update(
                        mapOf(
                            "settlement" to pred.settlement.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePendingPrediction(predId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "guest"}/predictions/$predId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("predictions").document(sanitizeDocId(predId))
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun upsertSlip(slip: BettingSlip): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "guest"}/slips"
        return try {
            val uid = requireUserId()
            val docId = sanitizeDocId(slip.id)
            val docRef = db.collection("users").document(uid).collection("slips").document(docId)
            docPath = docRef.path

            val selectionMaps = slip.selections.take(10).map { s ->
                mapOf(
                    "fixtureId" to s.fixtureId,
                    "homeTeam" to s.homeTeam,
                    "awayTeam" to s.awayTeam,
                    "leagueName" to s.leagueName,
                    "kickoffUtc" to s.kickoffUtc,
                    "marketKey" to s.marketKey,
                    "marketName" to s.marketName,
                    "selectionKey" to s.selectionKey,
                    "selectionLabel" to s.selectionLabel,
                    "estimatedProbability" to s.estimatedProbability,
                    "oddsUsed" to s.oddsUsed,
                    "isFairOddsOnly" to s.isFairOddsOnly,
                    "predictionConfidence" to s.predictionConfidence,
                    "dataConfidence" to s.dataConfidence,
                    "riskLevel" to s.riskLevel.name,
                    "rationale" to s.rationale,
                    "settlement" to s.settlement.name
                )
            }

            val snap = docRef.get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to slip.dateKey.take(32),
                    "tier" to slip.tier.name,
                    "version" to slip.version.coerceIn(1, 1000),
                    "combinedOdds" to slip.combinedOdds?.takeIf { it in 1.0..100000.0 },
                    "combinedProbability" to slip.combinedProbability?.takeIf { it in 0.0..1.0 },
                    "simulation" to slip.isSimulation,
                    "noBet" to slip.isNoBet,
                    "tracked" to slip.isTracked,
                    "simulatedStake" to slip.simulatedStake.coerceIn(0.0, 1000000.0),
                    "simulatedProfitLoss" to slip.simulatedProfitLoss?.takeIf { it in -1000000.0..10000000.0 },
                    "earliestKickoffUtc" to (slip.selections.minOfOrNull { it.kickoffUtc } ?: slip.createdAtUtc).coerceAtLeast(0L),
                    "selections" to selectionMaps,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "tracked" to slip.isTracked,
                    "selections" to selectionMaps,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                slip.simulatedProfitLoss?.takeIf { it in -1000000.0..10000000.0 }?.let {
                    updates["simulatedProfitLoss"] = it
                }
                docRef.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSlip(slipId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "guest"}/slips/$slipId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("slips").document(sanitizeDocId(slipId))
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncPreferences(settings: UserSettings): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "guest"}/preferences/main"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("preferences").document("main")
            docPath = docRef.path
            val snap = docRef.get().await()
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "languageCode" to settings.language.code,
                        "themeMode" to settings.themeMode.name,
                        "oddsFormat" to settings.oddsFormat.name,
                        "fontScale" to settings.fontScale.toDouble().coerceIn(0.8, 1.5),
                        "useEnglishDigits" to settings.useEnglishDigits,
                        "timezoneId" to settings.timezoneId.take(80).ifBlank { "AUTO" },
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    ),
                    SetOptions.merge()
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "languageCode" to settings.language.code,
                        "themeMode" to settings.themeMode.name,
                        "oddsFormat" to settings.oddsFormat.name,
                        "fontScale" to settings.fontScale.toDouble().coerceIn(0.8, 1.5),
                        "useEnglishDigits" to settings.useEnglishDigits,
                        "timezoneId" to settings.timezoneId.take(80).ifBlank { "AUTO" },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private fun DocumentSnapshot.toPredictionRecord(): PredictionRecord? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val fixtureId = data["fixtureId"] as? String ?: return null
        val settlementRaw = data["settlement"] as? String ?: "PENDING"
        val settlement = enumValues<SelectionSettlement>().firstOrNull { it.name == settlementRaw }
            ?: SelectionSettlement.PENDING
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return PredictionRecord(
            id = id,
            fixtureId = fixtureId,
            homeTeam = data["homeTeam"] as? String ?: "",
            awayTeam = data["awayTeam"] as? String ?: "",
            leagueName = data["leagueName"] as? String ?: "",
            marketKey = data["marketKey"] as? String ?: "",
            marketName = data["marketName"] as? String ?: "",
            selectionKey = data["selectionKey"] as? String ?: "",
            selectionLabel = data["selectionLabel"] as? String ?: "",
            originalProbability = (data["originalProbability"] as? Number)?.toDouble() ?: 0.5,
            originalOdds = (data["originalOdds"] as? Number)?.toDouble(),
            fairOdds = (data["fairOdds"] as? Number)?.toDouble() ?: 2.0,
            originalEv = (data["originalEv"] as? Number)?.toDouble(),
            predictionConfidence = (data["predictionConfidence"] as? Number)?.toInt() ?: 50,
            dataConfidence = (data["dataConfidence"] as? Number)?.toInt() ?: 50,
            dataSources = data["dataSources"] as? String ?: "Cloud",
            modelVersion = data["modelVersion"] as? String ?: "DC-Poisson-MC-v2.1",
            aiExplanation = null,
            settlement = settlement,
            createdAtUtc = createdTs?.toDate()?.time ?: System.currentTimeMillis(),
            kickoffUtc = (data["kickoffUtc"] as? Number)?.toLong() ?: System.currentTimeMillis()
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toBettingSlip(): BettingSlip? {
        val data = getData(DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) ?: return null
        val tierRaw = data["tier"] as? String ?: "NORMAL"
        val tier = enumValues<SlipTier>().firstOrNull { it.name == tierRaw } ?: SlipTier.NORMAL
        val createdTs = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val updatedTs = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        val rawSelections = (data["selections"] as? List<*>)?.mapNotNull { it as? Map<String, Any?> }.orEmpty()
        val selections = rawSelections.map { m ->
            val riskRaw = m["riskLevel"] as? String ?: "MEDIUM"
            val setRaw = m["settlement"] as? String ?: "PENDING"
            SlipSelection(
                fixtureId = m["fixtureId"] as? String ?: "",
                homeTeam = m["homeTeam"] as? String ?: "",
                awayTeam = m["awayTeam"] as? String ?: "",
                leagueName = m["leagueName"] as? String ?: "",
                kickoffUtc = (m["kickoffUtc"] as? Number)?.toLong() ?: 0L,
                marketKey = m["marketKey"] as? String ?: "",
                marketName = m["marketName"] as? String ?: "",
                selectionKey = m["selectionKey"] as? String ?: "",
                selectionLabel = m["selectionLabel"] as? String ?: "",
                estimatedProbability = (m["estimatedProbability"] as? Number)?.toDouble() ?: 0.5,
                oddsUsed = (m["oddsUsed"] as? Number)?.toDouble() ?: 1.5,
                isFairOddsOnly = m["isFairOddsOnly"] as? Boolean ?: true,
                expectedValue = (m["expectedValue"] as? Number)?.toDouble(),
                predictionConfidence = (m["predictionConfidence"] as? Number)?.toInt() ?: 50,
                dataConfidence = (m["dataConfidence"] as? Number)?.toInt() ?: 50,
                riskLevel = enumValues<RiskLevel>().firstOrNull { it.name == riskRaw } ?: RiskLevel.MEDIUM,
                rationale = m["rationale"] as? String ?: "",
                settlement = enumValues<SelectionSettlement>().firstOrNull { it.name == setRaw } ?: SelectionSettlement.PENDING
            )
        }
        return BettingSlip(
            id = id,
            dateKey = data["dateKey"] as? String ?: "",
            tier = tier,
            version = (data["version"] as? Number)?.toInt() ?: 1,
            selections = selections,
            combinedOdds = (data["combinedOdds"] as? Number)?.toDouble(),
            combinedProbability = (data["combinedProbability"] as? Number)?.toDouble(),
            isSimulation = data["simulation"] as? Boolean ?: true,
            isNoBet = data["noBet"] as? Boolean ?: false,
            noBetReason = null,
            correlationWarning = null,
            versionNote = null,
            createdAtUtc = createdTs?.toDate()?.time ?: System.currentTimeMillis(),
            updatedAtUtc = updatedTs?.toDate()?.time ?: System.currentTimeMillis(),
            simulatedStake = (data["simulatedStake"] as? Number)?.toDouble() ?: 10.0,
            simulatedProfitLoss = (data["simulatedProfitLoss"] as? Number)?.toDouble(),
            isTracked = data["tracked"] as? Boolean ?: false,
            trackedAtUtc = updatedTs?.toDate()?.time
        )
    }
}
