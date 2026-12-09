package com.souzarte.maparua.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.souzarte.maparua.model.AppSettings
import com.souzarte.maparua.model.AppUser
import com.souzarte.maparua.model.PositionType
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.model.Street
import com.souzarte.maparua.model.SyncState
import com.souzarte.maparua.util.applyResidenceOrder
import com.souzarte.maparua.util.createId
import com.souzarte.maparua.util.nowIso
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

private val Context.dataStore by preferencesDataStore(name = "mapa_ruas_prefs")

@Serializable
sealed class PendingOp {
    @Serializable
    data class UpsertStreet(val street: Street, val updatedBy: String?) : PendingOp()

    @Serializable
    data class DeleteStreet(val streetId: String) : PendingOp()

    @Serializable
    data class UpsertResidence(
        val streetId: String,
        val residence: Residence,
        val updatedBy: String?
    ) : PendingOp()

    @Serializable
    data class DeleteResidence(val residenceId: String) : PendingOp()
}

class StreetStore(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        isLenient = true
    }

    val httpClient = HttpClient(OkHttp) {
        install(ContentNegotiation) {
            json(json)
        }
        install(WebSockets)
    }

    val supabase = SupabaseClient(httpClient, json)
    val viaCep = ViaCepService(context, httpClient, json)

    private val streetsCacheFile = File(context.filesDir, "streets_cache_v1.json")
    private val pendingOpsFile = File(context.filesDir, "pending_ops_v1.json")

    private val KEY_USER = stringPreferencesKey("auth_user_json")
    private val KEY_SETTINGS = stringPreferencesKey("app_settings_json")
    private val KEY_LAST_SYNC = stringPreferencesKey("last_sync_iso")

    private val _currentUser = MutableStateFlow<AppUser?>(null)
    val currentUser: StateFlow<AppUser?> = _currentUser.asStateFlow()

    private val _authInitialized = MutableStateFlow(false)
    val authInitialized: StateFlow<Boolean> = _authInitialized.asStateFlow()

    private val _streets = MutableStateFlow<List<Street>>(loadCachedStreets())
    val streets: StateFlow<List<Street>> = _streets.asStateFlow()

    private val _settings = MutableStateFlow(SeedData.DEFAULT_SETTINGS)
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _isOnline = MutableStateFlow(checkIsOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _pendingOps = MutableStateFlow<List<PendingOp>>(loadPendingOps())
    private val _pendingSyncCount = MutableStateFlow(_pendingOps.value.size)
    val pendingSyncCount: StateFlow<Int> = _pendingSyncCount.asStateFlow()

    private val _isSyncing = MutableStateFlow(false)
    private val syncMutex = Mutex()
    private var resyncRequested = false
    private var lastSyncCompletedAtMs = 0L

    private val _lastSyncedAt = MutableStateFlow(nowIso())
    val lastSyncedAt: StateFlow<String> = _lastSyncedAt.asStateFlow()

    private val _syncState = MutableStateFlow(
        if (_isOnline.value) SyncState.SINCRONIZADO else SyncState.OFFLINE
    )
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    init {
        observeNetwork()
        scope.launch {
            val prefs = context.dataStore.data.first()
            prefs[KEY_USER]?.let { raw ->
                runCatching { json.decodeFromString<AppUser>(raw) }.getOrNull()?.let {
                    _currentUser.value = it
                }
            }
            prefs[KEY_SETTINGS]?.let { raw ->
                runCatching { json.decodeFromString<AppSettings>(raw) }.getOrNull()?.let {
                    _settings.value = it
                }
            }
            prefs[KEY_LAST_SYNC]?.let { _lastSyncedAt.value = it }
            _authInitialized.value = true

            if (_currentUser.value != null && _isOnline.value) {
                syncWithSupabase()
            }
        }

        // Realtime subscription for multi-phone live updates
        scope.launch {
            supabase.listenRealtimeChanges(scope) {
                if (_currentUser.value != null && _isOnline.value && !_isSyncing.value) {
                    scope.launch { pullFromSupabase() }
                }
            }
        }

        startPeriodicSync()
    }

    private fun startPeriodicSync() {
        scope.launch {
            while (isActive) {
                delay(SYNC_INTERVAL_MS)
                if (_currentUser.value != null && _isOnline.value) {
                    syncWithSupabase()
                }
            }
        }
    }

    fun syncIfIntervalElapsed() {
        if (_currentUser.value == null || !_isOnline.value) return
        val elapsed = System.currentTimeMillis() - lastSyncCompletedAtMs
        if (lastSyncCompletedAtMs == 0L || elapsed >= SYNC_INTERVAL_MS) {
            scope.launch { syncWithSupabase() }
        }
    }

    companion object {
        private const val SYNC_INTERVAL_MS = 10L * 60L * 1000L
    }

    private fun updateSyncState() {
        _syncState.value = when {
            !_isOnline.value -> SyncState.OFFLINE
            _isSyncing.value -> SyncState.SINCRONIZANDO
            else -> SyncState.SINCRONIZADO
        }
    }

    private fun checkIsOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun observeNetwork() {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        cm.registerNetworkCallback(
            request,
            object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    scope.launch {
                        _isOnline.value = true
                        updateSyncState()
                        if (_currentUser.value != null) {
                            syncWithSupabase()
                        }
                    }
                }

                override fun onLost(network: Network) {
                    scope.launch {
                        _isOnline.value = checkIsOnline()
                        updateSyncState()
                    }
                }
            }
        )
    }

    private fun loadCachedStreets(): List<Street> {
        return try {
            if (!streetsCacheFile.exists()) SeedData.SEED_STREETS
            else json.decodeFromString<List<Street>>(streetsCacheFile.readText())
        } catch (_: Exception) {
            SeedData.SEED_STREETS
        }
    }

    private fun saveCachedStreets(list: List<Street>) {
        scope.launch(Dispatchers.IO) {
            runCatching { streetsCacheFile.writeText(json.encodeToString(list)) }
        }
    }

    private fun loadPendingOps(): List<PendingOp> {
        return try {
            if (!pendingOpsFile.exists()) emptyList()
            else json.decodeFromString<List<PendingOp>>(pendingOpsFile.readText())
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun savePendingOps(ops: List<PendingOp>) {
        _pendingOps.value = ops
        _pendingSyncCount.value = ops.size
        scope.launch(Dispatchers.IO) {
            runCatching { pendingOpsFile.writeText(json.encodeToString(ops)) }
        }
    }

    suspend fun login(username: String, password: String): Result<AppUser> {
        return runCatching {
            val user = supabase.loginUser(username, password)
            _currentUser.value = user
            context.dataStore.edit { it[KEY_USER] = json.encodeToString(user) }
            syncWithSupabase()
            user
        }
    }

    suspend fun register(username: String, password: String, displayName: String?): Result<AppUser> {
        return runCatching {
            val user = supabase.registerUser(username, password, displayName)
            _currentUser.value = user
            context.dataStore.edit { it[KEY_USER] = json.encodeToString(user) }
            syncWithSupabase()
            user
        }
    }

    fun logout() {
        scope.launch {
            _currentUser.value = null
            context.dataStore.edit { it.remove(KEY_USER) }
        }
    }

    fun updateSettings(partial: (AppSettings) -> AppSettings) {
        val next = partial(_settings.value)
        _settings.value = next
        scope.launch {
            context.dataStore.edit { it[KEY_SETTINGS] = json.encodeToString(next) }
        }
    }

    fun triggerManualSync() {
        if (!_isOnline.value || _isSyncing.value) return
        scope.launch { syncWithSupabase() }
    }

    private suspend fun syncWithSupabase() {
        if (!_isOnline.value || _currentUser.value == null) return
        if (syncMutex.isLocked) {
            resyncRequested = true
            return
        }
        syncMutex.withLock {
            _isSyncing.value = true
            updateSyncState()
            try {
                do {
                    resyncRequested = false
                    // 1. Flush pending offline/local mutations
                    val ops = _pendingOps.value.toList()
                    val remaining = mutableListOf<PendingOp>()
                    for ((index, op) in ops.withIndex()) {
                        val res = runCatching {
                            when (op) {
                                is PendingOp.UpsertStreet -> supabase.upsertStreet(op.street, op.updatedBy)
                                is PendingOp.DeleteStreet -> supabase.deleteStreet(op.streetId)
                                is PendingOp.UpsertResidence ->
                                    supabase.upsertResidence(op.streetId, op.residence, op.updatedBy)
                                is PendingOp.DeleteResidence -> supabase.deleteResidence(op.residenceId)
                            }
                        }
                        if (res.isFailure) {
                            remaining.addAll(ops.subList(index, ops.size))
                            break
                        }
                    }
                    savePendingOps(remaining)

                    // 2. Pull latest shared data from Supabase
                    if (remaining.isEmpty()) {
                        pullFromSupabase()
                    }
                    lastSyncCompletedAtMs = System.currentTimeMillis()
                } while (resyncRequested && _isOnline.value && _currentUser.value != null)
            } finally {
                _isSyncing.value = false
                updateSyncState()
            }
        }
    }

    private suspend fun pullFromSupabase() {
        runCatching {
            val remote = supabase.fetchAllStreets().map { street ->
                street.copy(residences = applyResidenceOrder(street.residences))
            }
            if (_pendingOps.value.isNotEmpty()) {
                resyncRequested = true
                return@runCatching
            }
            _streets.value = remote
            saveCachedStreets(remote)
            val ts = nowIso()
            _lastSyncedAt.value = ts
            context.dataStore.edit { it[KEY_LAST_SYNC] = ts }
        }
    }

    private fun enqueueOrExecute(op: PendingOp) {
        enqueueBatchOrExecute(listOf(op))
    }

    private fun enqueueBatchOrExecute(ops: List<PendingOp>) {
        if (ops.isEmpty()) return
        savePendingOps(_pendingOps.value + ops)
        if (!_isOnline.value || _currentUser.value == null) {
            updateSyncState()
            return
        }
        scope.launch { syncWithSupabase() }
    }

    fun addStreet(draft: Street): Street {
        val ts = nowIso()
        val actor = _currentUser.value?.username
        val newStreet = draft.copy(
            id = createId(),
            residences = emptyList(),
            updatedBy = actor,
            createdAt = ts,
            updatedAt = ts
        )
        val next = listOf(newStreet) + _streets.value
        _streets.value = next
        saveCachedStreets(next)
        enqueueOrExecute(PendingOp.UpsertStreet(newStreet, actor))
        return newStreet
    }

    fun updateStreet(streetId: String, updated: Street) {
        val ts = nowIso()
        val actor = _currentUser.value?.username
        var saved: Street? = null
        val next = _streets.value.map { s ->
            if (s.id == streetId) {
                updated.copy(
                    id = s.id,
                    residences = s.residences,
                    updatedBy = actor,
                    createdAt = s.createdAt,
                    updatedAt = ts
                ).also { saved = it }
            } else s
        }
        _streets.value = next
        saveCachedStreets(next)
        saved?.let { enqueueOrExecute(PendingOp.UpsertStreet(it, actor)) }
    }

    fun deleteStreet(streetId: String) {
        val next = _streets.value.filterNot { it.id == streetId }
        _streets.value = next
        saveCachedStreets(next)
        enqueueOrExecute(PendingOp.DeleteStreet(streetId))
    }

    fun addResidence(streetId: String, draft: Residence): Residence {
        val ts = nowIso()
        val actor = _currentUser.value?.username
        val newRes = draft.copy(
            id = createId(),
            updatedBy = actor,
            createdAt = ts,
            updatedAt = ts
        )
        val next = _streets.value.map { s ->
            if (s.id == streetId) {
                s.copy(residences = s.residences + newRes, updatedAt = ts, updatedBy = actor)
            } else s
        }
        _streets.value = next
        saveCachedStreets(next)
        enqueueOrExecute(PendingOp.UpsertResidence(streetId, newRes, actor))
        return newRes
    }

    fun quickAddResidence(
        streetId: String,
        number: String,
        position: PositionType?,
        characteristic: String? = null
    ): Residence {
        return addResidence(
            streetId,
            Residence(
                id = "",
                number = number.trim(),
                position = position,
                characteristic = characteristic?.trim()?.ifEmpty { null },
                hasAnomaly = false,
                anomalyUnits = emptyList()
            )
        )
    }

    fun updateResidence(streetId: String, residenceId: String, updated: Residence) {
        val ts = nowIso()
        val actor = _currentUser.value?.username
        var saved: Residence? = null
        val next = _streets.value.map { s ->
            if (s.id == streetId) {
                s.copy(
                    updatedAt = ts,
                    updatedBy = actor,
                    residences = s.residences.map { r ->
                        if (r.id == residenceId) {
                            updated.copy(
                                id = r.id,
                                displayOrder = updated.displayOrder ?: r.displayOrder,
                                updatedBy = actor,
                                createdAt = r.createdAt,
                                updatedAt = ts
                            ).also { saved = it }
                        } else r
                    }
                )
            } else s
        }
        _streets.value = next
        saveCachedStreets(next)
        saved?.let { enqueueOrExecute(PendingOp.UpsertResidence(streetId, it, actor)) }
    }

    fun deleteResidence(streetId: String, residenceId: String) {
        val ts = nowIso()
        val next = _streets.value.map { s ->
            if (s.id == streetId) {
                s.copy(
                    updatedAt = ts,
                    residences = s.residences.filterNot { it.id == residenceId }
                )
            } else s
        }
        _streets.value = next
        saveCachedStreets(next)
        enqueueOrExecute(PendingOp.DeleteResidence(residenceId))
    }

    fun reorderResidences(streetId: String, orderedResidenceIds: List<String>) {
        val ts = nowIso()
        val actor = _currentUser.value?.username
        val indexById = orderedResidenceIds.withIndex().associate { (index, id) -> id to index }
        val changedOps = mutableListOf<PendingOp>()

        val next = _streets.value.map { s ->
            if (s.id == streetId) {
                val updatedResidences = applyResidenceOrder(
                    s.residences.map { r ->
                        val newOrder = indexById[r.id]
                        if (newOrder != null && newOrder != r.displayOrder) {
                            val updated = r.copy(
                                displayOrder = newOrder,
                                updatedBy = actor,
                                updatedAt = ts
                            )
                            changedOps.add(PendingOp.UpsertResidence(streetId, updated, actor))
                            updated
                        } else r
                    }
                )
                s.copy(residences = updatedResidences, updatedAt = ts, updatedBy = actor)
            } else s
        }
        _streets.value = next
        saveCachedStreets(next)
        enqueueBatchOrExecute(changedOps)
    }

    fun exportBackupJson(): String {
        return json.encodeToString(_streets.value)
    }

    fun importBackupJson(rawJson: String): Result<Int> {
        return runCatching {
            val imported = json.decodeFromString<List<Street>>(rawJson)
            _streets.value = imported
            saveCachedStreets(imported)
            val actor = _currentUser.value?.username
            imported.forEach { st ->
                enqueueOrExecute(PendingOp.UpsertStreet(st, actor))
                st.residences.forEach { res ->
                    enqueueOrExecute(PendingOp.UpsertResidence(st.id, res, actor))
                }
            }
            imported.size
        }
    }

    fun resetToSeedData() {
        _streets.value = SeedData.SEED_STREETS
        saveCachedStreets(SeedData.SEED_STREETS)
    }
}
