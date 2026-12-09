package com.souzarte.maparua.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.souzarte.maparua.model.AppSettings
import com.souzarte.maparua.model.AppUser
import com.souzarte.maparua.model.SyncState
import com.souzarte.maparua.ui.theme.Amber400
import com.souzarte.maparua.ui.theme.Amber500
import com.souzarte.maparua.ui.theme.Emerald400
import com.souzarte.maparua.ui.theme.Emerald700
import com.souzarte.maparua.ui.theme.Red400
import com.souzarte.maparua.ui.theme.Red700
import com.souzarte.maparua.ui.theme.Slate950
import com.souzarte.maparua.util.BRAZILIAN_STATES
import java.time.LocalDate

@Composable
fun SettingsScreen(
    currentUser: AppUser?,
    settings: AppSettings,
    syncState: SyncState,
    pendingSyncCount: Int,
    lastSyncedAt: String,
    streetsCount: Int,
    darkTheme: Boolean,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onManualSync: () -> Unit,
    onExportBackup: () -> String,
    onImportBackup: (String) -> Result<Int>,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var cityDraft by remember(settings.defaultCity) { mutableStateOf(settings.defaultCity) }
    var stateDraft by remember(settings.defaultState) { mutableStateOf(settings.defaultState) }
    var ufDropdownExpanded by remember { mutableStateOf(false) }
    var savedNotice by remember { mutableStateOf(false) }
    var backupMessage by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var importJsonDraft by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching {
            val jsonStr = onExportBackup()
            context.contentResolver.openOutputStream(uri)?.use { output ->
                output.write(jsonStr.toByteArray(Charsets.UTF_8))
            } ?: error("Não foi possível abrir o arquivo para gravação.")
        }.onSuccess {
            backupMessage = "Backup exportado com sucesso."
        }.onFailure { err ->
            backupMessage = "Erro ao exportar: ${err.message ?: "falha desconhecida"}"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column {
            Text(
                text = "Ajustes",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "Conta, região padrão do ViaCEP, tema de contraste e sincronização Supabase.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // User Account Card
        currentUser?.let { user ->
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Amber500),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = Slate950)
                        }
                        Column {
                            Text(
                                text = user.displayName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "@${user.username} · Conectado ao Supabase",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onLogout,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Logout,
                            contentDescription = null,
                            tint = if (darkTheme) Red400 else Red700,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            " Sair",
                            fontWeight = FontWeight.Bold,
                            color = if (darkTheme) Red400 else Red700
                        )
                    }
                }
            }
        }

        // Default City / State
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Região padrão (ViaCEP)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Usada automaticamente ao digitar o nome de uma rua no cadastro.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = cityDraft,
                    onValueChange = {
                        cityDraft = it
                        savedNotice = false
                    },
                    label = { Text("Cidade padrão") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = BRAZILIAN_STATES.find { it.uf == stateDraft }?.let { "${it.uf} — ${it.name}" } ?: stateDraft,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Estado padrão (UF)") },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { ufDropdownExpanded = true }
                    )
                    DropdownMenu(
                        expanded = ufDropdownExpanded,
                        onDismissRequest = { ufDropdownExpanded = false }
                    ) {
                        BRAZILIAN_STATES.forEach { st ->
                            DropdownMenuItem(
                                text = { Text("${st.uf} — ${st.name}") },
                                onClick = {
                                    stateDraft = st.uf
                                    savedNotice = false
                                    ufDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onUpdateSettings {
                            it.copy(
                                defaultCity = cityDraft.trim().ifEmpty { "São Paulo" },
                                defaultState = stateDraft
                            )
                        }
                        savedNotice = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (savedNotice) " Região salva!" else " Salvar região padrão",
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }

        // Theme Switcher
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Aparência e legibilidade",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Use o tema claro de alto contraste sob luz do sol ou o tema escuro em entregas noturnas.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val isLight = settings.theme != "dark"
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isLight) Amber400 else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                2.dp,
                                if (isLight) Slate950 else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(theme = "light") } },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.LightMode,
                            contentDescription = null,
                            tint = if (isLight) Slate950 else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            " Tema claro",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = if (isLight) Slate950 else MaterialTheme.colorScheme.onSurface
                        )
                    }

                    val isDark = settings.theme == "dark"
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isDark) Slate950 else MaterialTheme.colorScheme.surfaceVariant)
                            .border(
                                2.dp,
                                if (isDark) Amber400 else MaterialTheme.colorScheme.outline,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { onUpdateSettings { it.copy(theme = "dark") } },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Default.DarkMode,
                            contentDescription = null,
                            tint = if (isDark) Amber400 else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            " Tema escuro",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = if (isDark) Amber400 else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Sync & Backup Card
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (syncState == SyncState.OFFLINE) Icons.Default.CloudOff else Icons.Default.Cloud,
                        contentDescription = null,
                        tint = if (syncState == SyncState.OFFLINE) Amber500 else if (darkTheme) Emerald400 else Emerald700,
                        modifier = Modifier.size(26.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Sincronização Supabase e offline",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = when (syncState) {
                                SyncState.OFFLINE -> "Modo Offline · $pendingSyncCount alteração(ões) aguardando conexão"
                                SyncState.SINCRONIZANDO -> "Sincronizando com o Supabase..."
                                SyncState.SINCRONIZADO -> "Sincronizado · $streetsCount ruas compartilhadas"
                            },
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedButton(
                    onClick = onManualSync,
                    enabled = syncState != SyncState.OFFLINE && syncState != SyncState.SINCRONIZANDO,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Sincronizar agora", fontWeight = FontWeight.ExtraBold)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val date = LocalDate.now().toString()
                            exportLauncher.launch("mapa-de-ruas-backup-$date.json")
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Exportar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showImportDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(46.dp)
                    ) {
                        Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(" Importar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                backupMessage?.let { msg ->
                    Text(
                        text = msg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (darkTheme) Emerald400 else Emerald700
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showImportDialog) {
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            title = { Text("Importar backup JSON", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = importJsonDraft,
                    onValueChange = { importJsonDraft = it },
                    label = { Text("Cole o JSON exportado") },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val res = onImportBackup(importJsonDraft)
                        backupMessage = res.fold(
                            onSuccess = { count -> "Backup importado: $count ruas enviadas para o Supabase." },
                            onFailure = { err -> "Erro ao importar: ${err.message}" }
                        )
                        showImportDialog = false
                        importJsonDraft = ""
                    }
                ) {
                    Text("Importar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}
