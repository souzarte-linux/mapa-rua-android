package com.souzarte.maparua

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.souzarte.maparua.data.StreetStore
import com.souzarte.maparua.model.AppMode
import com.souzarte.maparua.model.NavTab
import com.souzarte.maparua.model.ResidenceSortOrder
import com.souzarte.maparua.ui.components.NavigationShell
import com.souzarte.maparua.ui.components.RoadTypeLegendModal
import com.souzarte.maparua.ui.screens.LoginScreen
import com.souzarte.maparua.ui.screens.MappedStreetsScreen
import com.souzarte.maparua.ui.screens.ResidenceFormScreen
import com.souzarte.maparua.ui.screens.SearchScreen
import com.souzarte.maparua.ui.screens.SettingsScreen
import com.souzarte.maparua.ui.screens.StreetDetailScreen
import com.souzarte.maparua.ui.screens.StreetFormScreen
import com.souzarte.maparua.ui.theme.MapaDeRuasTheme
import com.souzarte.maparua.ui.theme.Red600
import kotlinx.coroutines.launch

sealed interface ViewState {
    data object Buscar : ViewState
    data object Ruas : ViewState
    data object Ajustes : ViewState
    data class StreetDetail(val streetId: String, val returnTab: NavTab) : ViewState
    data class StreetForm(
        val streetId: String? = null,
        val prefillName: String? = null,
        val returnTab: NavTab = NavTab.BUSCAR
    ) : ViewState

    data class ResidenceForm(
        val streetId: String,
        val residenceId: String? = null,
        val prefillNumber: String? = null,
        val batchMode: Boolean = false,
        val returnTab: NavTab = NavTab.BUSCAR
    ) : ViewState
}

class MainActivity : ComponentActivity() {
    private lateinit var store: StreetStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        store = StreetStore(applicationContext)

        setContent {
            val settings by store.settings.collectAsState()
            val darkTheme = settings.theme == "dark"

            MapaDeRuasTheme(darkTheme = darkTheme) {
                MapaDeRuasApp(store = store, darkTheme = darkTheme)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::store.isInitialized) {
            store.syncIfIntervalElapsed()
        }
    }
}

@Composable
fun MapaDeRuasApp(store: StreetStore, darkTheme: Boolean) {
    val authInitialized by store.authInitialized.collectAsState()
    val currentUser by store.currentUser.collectAsState()
    val streets by store.streets.collectAsState()
    val settings by store.settings.collectAsState()
    val isOnline by store.isOnline.collectAsState()
    val syncState by store.syncState.collectAsState()
    val pendingSyncCount by store.pendingSyncCount.collectAsState()
    val lastSyncedAt by store.lastSyncedAt.collectAsState()

    if (!authInitialized) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        return
    }

    if (currentUser == null) {
        LoginScreen(
            onLogin = { u, p -> store.login(u, p) },
            onRegister = { u, p, d -> store.register(u, p, d) }
        )
        return
    }

    var mode by remember { mutableStateOf(AppMode.EXIBICAO) }
    var view by remember { mutableStateOf<ViewState>(ViewState.Buscar) }
    var streetQuery by remember { mutableStateOf("") }
    var houseQuery by remember { mutableStateOf("") }
    var legendOpen by remember { mutableStateOf(false) }
    var pendingDeleteStreetId by remember { mutableStateOf<String?>(null) }
    var streetSortOrders by remember { mutableStateOf<Map<String, ResidenceSortOrder>>(emptyMap()) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showToast(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    val activeTab: NavTab = when (val v = view) {
        ViewState.Buscar -> NavTab.BUSCAR
        ViewState.Ruas -> NavTab.RUAS
        ViewState.Ajustes -> NavTab.AJUSTES
        is ViewState.StreetForm -> if (v.streetId == null) NavTab.ADICIONAR else v.returnTab
        is ViewState.StreetDetail -> v.returnTab
        is ViewState.ResidenceForm -> v.returnTab
    }

    BackHandler(enabled = view != ViewState.Buscar) {
        view = when (val v = view) {
            is ViewState.ResidenceForm -> ViewState.StreetDetail(v.streetId, v.returnTab)
            is ViewState.StreetForm -> if (v.streetId != null) {
                ViewState.StreetDetail(v.streetId, v.returnTab)
            } else {
                if (v.returnTab == NavTab.RUAS) ViewState.Ruas else ViewState.Buscar
            }
            is ViewState.StreetDetail -> if (v.returnTab == NavTab.RUAS) ViewState.Ruas else ViewState.Buscar
            ViewState.Ruas, ViewState.Ajustes -> ViewState.Buscar
            ViewState.Buscar -> ViewState.Buscar
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        NavigationShell(
            activeTab = activeTab,
            mode = mode,
            syncState = syncState,
            pendingSyncCount = pendingSyncCount,
            darkTheme = darkTheme,
            onSelectTab = { tab ->
                when (tab) {
                    NavTab.BUSCAR -> view = ViewState.Buscar
                    NavTab.RUAS -> view = ViewState.Ruas
                    NavTab.AJUSTES -> view = ViewState.Ajustes
                    NavTab.ADICIONAR -> {
                        mode = AppMode.EDICAO
                        view = ViewState.StreetForm(
                            returnTab = if (activeTab == NavTab.RUAS) NavTab.RUAS else NavTab.BUSCAR
                        )
                    }
                }
            },
            onChangeMode = { nextMode ->
                mode = nextMode
                if (nextMode == AppMode.EXIBICAO) {
                    when (val v = view) {
                        is ViewState.StreetForm -> {
                            view = if (v.streetId != null) {
                                ViewState.StreetDetail(v.streetId, v.returnTab)
                            } else {
                                if (v.returnTab == NavTab.RUAS) ViewState.Ruas else ViewState.Buscar
                            }
                        }
                        is ViewState.ResidenceForm -> {
                            view = ViewState.StreetDetail(v.streetId, v.returnTab)
                        }
                        else -> Unit
                    }
                }
            }
        ) {
            when (val v = view) {
                ViewState.Buscar -> {
                    SearchScreen(
                        streets = streets,
                        mode = mode,
                        darkTheme = darkTheme,
                        streetQuery = streetQuery,
                        houseQuery = houseQuery,
                        onStreetQueryChange = { streetQuery = it },
                        onHouseQueryChange = { houseQuery = it },
                        onOpenStreet = { id -> view = ViewState.StreetDetail(id, NavTab.BUSCAR) },
                        onCreateStreet = { prefill ->
                            mode = AppMode.EDICAO
                            view = ViewState.StreetForm(prefillName = prefill, returnTab = NavTab.BUSCAR)
                        },
                        onEditStreet = { id ->
                            mode = AppMode.EDICAO
                            view = ViewState.StreetForm(streetId = id, returnTab = NavTab.BUSCAR)
                        },
                        onDeleteStreet = { id -> pendingDeleteStreetId = id },
                        onAddMissingResidence = { streetId, houseNum ->
                            mode = AppMode.EDICAO
                            view = ViewState.ResidenceForm(
                                streetId = streetId,
                                prefillNumber = houseNum,
                                returnTab = NavTab.BUSCAR
                            )
                        },
                        onOpenLegend = { legendOpen = true }
                    )
                }

                ViewState.Ruas -> {
                    MappedStreetsScreen(
                        streets = streets,
                        mode = mode,
                        darkTheme = darkTheme,
                        onOpenStreet = { id -> view = ViewState.StreetDetail(id, NavTab.RUAS) },
                        onCreateStreet = {
                            mode = AppMode.EDICAO
                            view = ViewState.StreetForm(returnTab = NavTab.RUAS)
                        },
                        onEditStreet = { id ->
                            mode = AppMode.EDICAO
                            view = ViewState.StreetForm(streetId = id, returnTab = NavTab.RUAS)
                        },
                        onDeleteStreet = { id -> pendingDeleteStreetId = id }
                    )
                }

                ViewState.Ajustes -> {
                    SettingsScreen(
                        currentUser = currentUser,
                        settings = settings,
                        syncState = syncState,
                        pendingSyncCount = pendingSyncCount,
                        lastSyncedAt = lastSyncedAt,
                        streetsCount = streets.size,
                        darkTheme = darkTheme,
                        onUpdateSettings = { store.updateSettings(it) },
                        onManualSync = {
                            store.triggerManualSync()
                            showToast("Sincronização solicitada.")
                        },
                        onExportBackup = { store.exportBackupJson() },
                        onImportBackup = { store.importBackupJson(it) },
                        onLogout = { store.logout() }
                    )
                }

                is ViewState.StreetDetail -> {
                    val street = streets.find { it.id == v.streetId }
                    if (street == null) {
                        view = if (v.returnTab == NavTab.RUAS) ViewState.Ruas else ViewState.Buscar
                    } else {
                        StreetDetailScreen(
                            street = street,
                            mode = mode,
                            darkTheme = darkTheme,
                            onBack = {
                                view = if (v.returnTab == NavTab.RUAS) ViewState.Ruas else ViewState.Buscar
                            },
                            onOpenLegend = { legendOpen = true },
                            onEditStreet = {
                                mode = AppMode.EDICAO
                                view = ViewState.StreetForm(streetId = street.id, returnTab = v.returnTab)
                            },
                            onUpdateAccess = { types, scopeVal, segs ->
                                store.updateStreet(
                                    street.id,
                                    street.copy(
                                        accessTypes = types,
                                        accessScope = scopeVal,
                                        accessSegments = segs
                                    )
                                )
                                showToast("Tipo de acesso atualizado.")
                            },
                            onDeleteStreet = {
                                store.deleteStreet(street.id)
                                showToast("Rua \"${street.name}\" excluída.")
                                view = if (v.returnTab == NavTab.RUAS) ViewState.Ruas else ViewState.Buscar
                            },
                            onAddResidence = {
                                view = ViewState.ResidenceForm(streetId = street.id, returnTab = v.returnTab)
                            },
                            onBatchAddResidences = {
                                view = ViewState.ResidenceForm(
                                    streetId = street.id,
                                    batchMode = true,
                                    returnTab = v.returnTab
                                )
                            },
                            onEditResidence = { res ->
                                view = ViewState.ResidenceForm(
                                    streetId = street.id,
                                    residenceId = res.id,
                                    returnTab = v.returnTab
                                )
                            },
                            onDeleteResidence = { resId ->
                                store.deleteResidence(street.id, resId)
                                showToast("Residência removida.")
                            },
                            onReorderResidences = { orderedIds ->
                                store.reorderResidences(street.id, orderedIds)
                            },
                            initialSortOrder = streetSortOrders[street.id] ?: ResidenceSortOrder.CRESCENTE,
                            onSortOrderChange = { nextOrder ->
                                streetSortOrders = streetSortOrders + (street.id to nextOrder)
                            }
                        )
                    }
                }

                is ViewState.StreetForm -> {
                    val initialStreet = v.streetId?.let { id -> streets.find { it.id == id } }
                    StreetFormScreen(
                        initialStreet = initialStreet,
                        prefillName = v.prefillName ?: "",
                        settings = settings,
                        viaCepService = store.viaCep,
                        isOnline = isOnline,
                        darkTheme = darkTheme,
                        onSave = { savedStreet ->
                            if (v.streetId != null) {
                                store.updateStreet(v.streetId, savedStreet)
                                showToast("Rua atualizada.")
                                view = ViewState.StreetDetail(v.streetId, v.returnTab)
                            } else {
                                val created = store.addStreet(savedStreet)
                                showToast("Rua mapeada com sucesso!")
                                view = ViewState.StreetDetail(created.id, v.returnTab)
                            }
                        },
                        onCancel = {
                            view = if (v.streetId != null) {
                                ViewState.StreetDetail(v.streetId, v.returnTab)
                            } else {
                                if (v.returnTab == NavTab.RUAS) ViewState.Ruas else ViewState.Buscar
                            }
                        }
                    )
                }

                is ViewState.ResidenceForm -> {
                    val street = streets.find { it.id == v.streetId }
                    if (street == null) {
                        view = ViewState.Buscar
                    } else {
                        val initialRes = v.residenceId?.let { id -> street.residences.find { it.id == id } }
                        ResidenceFormScreen(
                            street = street,
                            initialResidence = initialRes,
                            prefillNumber = v.prefillNumber ?: "",
                            initialBatchMode = v.batchMode,
                            darkTheme = darkTheme,
                            onSaveSingle = { res ->
                                if (v.residenceId != null) {
                                    store.updateResidence(street.id, v.residenceId, res)
                                    showToast("Residência nº ${res.number} atualizada.")
                                } else {
                                    store.addResidence(street.id, res)
                                    showToast("Residência nº ${res.number} salva!")
                                }
                                view = ViewState.StreetDetail(street.id, v.returnTab)
                            },
                            onQuickBatchSave = { num, pos, characteristic ->
                                store.quickAddResidence(street.id, num, pos, characteristic)
                            },
                            onUndoBatchItem = { resId ->
                                store.deleteResidence(street.id, resId)
                            },
                            onCancel = {
                                view = ViewState.StreetDetail(street.id, v.returnTab)
                            }
                        )
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 78.dp, start = 16.dp, end = 16.dp)
        )
    }

    RoadTypeLegendModal(
        open = legendOpen,
        onClose = { legendOpen = false }
    )

    pendingDeleteStreetId?.let { delId ->
        val target = streets.find { it.id == delId }
        if (target != null) {
            AlertDialog(
                onDismissRequest = { pendingDeleteStreetId = null },
                title = { Text("Excluir \"${target.name}\"?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Todas as ${target.residences.size} residências cadastradas nesta rua também serão removidas."
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            store.deleteStreet(delId)
                            pendingDeleteStreetId = null
                            showToast("Rua \"${target.name}\" excluída.")
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Red600, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Excluir", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { pendingDeleteStreetId = null }) {
                        Text("Cancelar", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    }
}
