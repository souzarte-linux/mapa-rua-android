package com.souzarte.maparua.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldLabelPosition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.souzarte.maparua.data.ViaCepService
import com.souzarte.maparua.model.AccessScope
import com.souzarte.maparua.model.AccessSegment
import com.souzarte.maparua.model.AccessType
import com.souzarte.maparua.model.AppSettings
import com.souzarte.maparua.model.GroupedViaCepSuggestion
import com.souzarte.maparua.model.NumberingDirection
import com.souzarte.maparua.model.RoadType
import com.souzarte.maparua.model.Street
import com.souzarte.maparua.ui.components.AccessTypeEditor
import com.souzarte.maparua.ui.components.rememberMaskedTextFieldValue
import com.souzarte.maparua.ui.theme.Amber100
import com.souzarte.maparua.ui.theme.Amber400
import com.souzarte.maparua.ui.theme.Amber500
import com.souzarte.maparua.ui.theme.Amber800
import com.souzarte.maparua.ui.theme.Amber950
import com.souzarte.maparua.ui.theme.Emerald400
import com.souzarte.maparua.ui.theme.Emerald700
import com.souzarte.maparua.ui.theme.Red50
import com.souzarte.maparua.ui.theme.Red700
import com.souzarte.maparua.ui.theme.Slate950
import com.souzarte.maparua.util.BRAZILIAN_STATES
import com.souzarte.maparua.util.formatCep
import com.souzarte.maparua.util.formatCepWithCursor
import com.souzarte.maparua.util.onlyDigits
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun StreetFormScreen(
    initialStreet: Street?,
    prefillName: String = "",
    settings: AppSettings,
    viaCepService: ViaCepService,
    isOnline: Boolean,
    darkTheme: Boolean,
    onSave: (Street) -> Unit,
    onCancel: () -> Unit
) {
    val isEditing = initialStreet != null
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf(initialStreet?.name ?: prefillName) }
    var neighborhood by remember { mutableStateOf(initialStreet?.neighborhood ?: "") }
    var city by remember { mutableStateOf(initialStreet?.city ?: settings.defaultCity) }
    var stateUf by remember { mutableStateOf(initialStreet?.state ?: settings.defaultState) }
    var cepPrincipal by remember { mutableStateOf(initialStreet?.cepPrincipal ?: "") }
    var cepSecundario by remember { mutableStateOf(initialStreet?.cepSecundario ?: "") }
    var viaCepVerified by remember { mutableStateOf(initialStreet?.viaCepVerified ?: false) }
    var roadType by remember { mutableStateOf(initialStreet?.roadType ?: RoadType.PLANO) }
    var accessTypes by remember { mutableStateOf(initialStreet?.accessTypes ?: emptyList()) }
    var accessScope by remember { mutableStateOf(initialStreet?.accessScope ?: AccessScope.TODA_RUA) }
    var accessSegments by remember { mutableStateOf(initialStreet?.accessSegments ?: emptyList()) }
    var numberingDirection by remember {
        mutableStateOf(initialStreet?.numberingDirection ?: NumberingDirection.BAIXA_ALTA)
    }
    var startReference by remember { mutableStateOf(initialStreet?.startReference ?: "") }
    var endReference by remember { mutableStateOf(initialStreet?.endReference ?: "") }
    val numberRangeMinState = rememberTextFieldState(initialStreet?.numberRangeMin ?: "")
    val numberRangeMaxState = rememberTextFieldState(initialStreet?.numberRangeMax ?: "")
    var notes by remember { mutableStateOf(initialStreet?.notes ?: "") }

    var showLocationOverride by remember { mutableStateOf(false) }
    var ufDropdownExpanded by remember { mutableStateOf(false) }
    var suggestions by remember { mutableStateOf<List<GroupedViaCepSuggestion>>(emptyList()) }
    var loadingSuggestions by remember { mutableStateOf(false) }
    var offlineLookupNote by remember { mutableStateOf(false) }
    var showSuggestionsDropdown by remember { mutableStateOf(false) }
    var selectedMultiCepGroup by remember { mutableStateOf<GroupedViaCepSuggestion?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var skipNextLookup by remember { mutableStateOf(isEditing) }

    LaunchedEffect(name, city, stateUf) {
        if (skipNextLookup) {
            skipNextLookup = false
            return@LaunchedEffect
        }
        val trimmed = name.trim()
        if (trimmed.length < 3) {
            suggestions = emptyList()
            showSuggestionsDropdown = false
            offlineLookupNote = false
            return@LaunchedEffect
        }
        delay(350)
        loadingSuggestions = true
        offlineLookupNote = false
        val result = viaCepService.searchByStreet(stateUf, city, trimmed, isOnline)
        suggestions = result.suggestions
        offlineLookupNote = result.offlineError
        showSuggestionsDropdown = true
        loadingSuggestions = false
    }

    fun handleSelectSuggestion(group: GroupedViaCepSuggestion) {
        skipNextLookup = true
        name = group.logradouro
        neighborhood = group.bairro
        city = group.localidade
        stateUf = group.uf
        viaCepVerified = true
        showSuggestionsDropdown = false
        if (group.ceps.size == 1) {
            cepPrincipal = group.ceps.first().cep
            selectedMultiCepGroup = null
        } else {
            cepPrincipal = group.ceps.first().cep
            cepSecundario = group.ceps.getOrNull(1)?.cep ?: ""
            selectedMultiCepGroup = group
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = onCancel,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(44.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                Text(" Voltar", fontWeight = FontWeight.Bold)
            }
            Text(
                text = if (isEditing) "Editar rua" else "Mapear nova rua",
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (errorMessage != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Red50)
                    .border(1.dp, Red700, RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = Red700)
                Text(errorMessage!!, color = Red700, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        // Section 1: Identification & ViaCEP
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Identif. da via",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                            .clickable { showLocationOverride = !showLocationOverride }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(14.dp))
                        Text(
                            text = "$city/$stateUf · Trocar",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (showLocationOverride) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = { Text("Cidade") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(2f)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                OutlinedTextField(
                                    value = stateUf,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("UF") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { ufDropdownExpanded = true }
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
                                                stateUf = st.uf
                                                ufDropdownExpanded = false
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        viaCepVerified = false
                        selectedMultiCepGroup = null
                    },
                    label = { Text("Nome da rua *") },
                    placeholder = { Text("Digite a partir de 3 letras (ex.: Augusta)") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (loadingSuggestions) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // ViaCEP status
                if (viaCepVerified) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (darkTheme) Emerald400 else Emerald700,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Padronizado pelo ViaCEP",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (darkTheme) Emerald400 else Emerald700
                        )
                    }
                } else if (name.trim().length >= 3) {
                    Text(
                        text = "Fora do padrão ViaCEP (salvamento manual permitido)",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (darkTheme) Amber400 else Amber800
                    )
                } else {
                    Text(
                        text = "Busca automática no ViaCEP para $city/$stateUf a partir de 3 letras.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Suggestions dropdown
                if (showSuggestionsDropdown) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, Slate950, RoundedCornerShape(16.dp))
                    ) {
                        Column {
                            if (suggestions.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Sugestões ViaCEP (${suggestions.size})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Usar nome digitado",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        textDecoration = TextDecoration.Underline,
                                        modifier = Modifier.clickable { showSuggestionsDropdown = false }
                                    )
                                }
                                suggestions.take(6).forEachIndexed { idx, item ->
                                    if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { handleSelectSuggestion(item) }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.logradouro,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${item.bairro} · ${item.localidade}/${item.uf}",
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = item.ceps.first().cep,
                                                fontSize = 12.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (item.ceps.size > 1) {
                                                Text(
                                                    text = "+${item.ceps.size - 1} CEPs",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Amber800
                                                )
                                            }
                                        }
                                    }
                                }
                            } else if (!loadingSuggestions) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = if (offlineLookupNote) "Sem internet para consultar o ViaCEP agora."
                                        else "Nenhuma rua encontrada no ViaCEP em $city/$stateUf.",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Você pode continuar e salvar com o nome digitado manualmente.",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Multi-CEP selector
                selectedMultiCepGroup?.takeIf { it.ceps.size > 1 }?.let { group ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (darkTheme) Amber950 else Amber100,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, Amber500, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Esta rua possui ${group.ceps.size} CEPs no ViaCEP",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            group.ceps.forEach { entry ->
                                val isPrincipal = cepPrincipal == entry.cep
                                val isSecundario = cepSecundario == entry.cep
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.cep,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        if (entry.complemento.isNotBlank()) {
                                            Text(
                                                text = entry.complemento,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isPrincipal) Slate950
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                )
                                                .clickable {
                                                    cepPrincipal = entry.cep
                                                    if (cepSecundario == entry.cep) cepSecundario = ""
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = if (isPrincipal) "✓ Principal" else "Principal",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isPrincipal) Amber400 else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(
                                                    if (isSecundario) Amber500
                                                    else MaterialTheme.colorScheme.surfaceVariant
                                                )
                                                .clickable(enabled = !isPrincipal) {
                                                    cepSecundario = if (isSecundario) "" else entry.cep
                                                }
                                                .padding(horizontal = 8.dp, vertical = 6.dp)
                                        ) {
                                            Text(
                                                text = if (isSecundario) "✓ Sec." else "Secundário",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSecundario) Slate950 else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // CEPs
                val (cepPrincipalFieldValue, onCepPrincipalFieldChange) = rememberMaskedTextFieldValue(
                    value = cepPrincipal,
                    onValueChange = { formatted ->
                        cepPrincipal = formatted
                        val digits = onlyDigits(formatted)
                        if (digits.length == 8 && name.isBlank()) {
                            scope.launch {
                                loadingSuggestions = true
                                val res = viaCepService.searchByCep(digits, isOnline)
                                res.suggestion?.let { sug ->
                                    skipNextLookup = true
                                    name = sug.logradouro
                                    neighborhood = sug.bairro
                                    city = sug.localidade
                                    stateUf = sug.uf
                                    viaCepVerified = true
                                }
                                loadingSuggestions = false
                            }
                        }
                    },
                    mask = ::formatCepWithCursor
                )
                val (cepSecundarioFieldValue, onCepSecundarioFieldChange) = rememberMaskedTextFieldValue(
                    value = cepSecundario,
                    onValueChange = { cepSecundario = it },
                    mask = ::formatCepWithCursor
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = cepPrincipalFieldValue,
                        onValueChange = onCepPrincipalFieldChange,
                        label = {
                            Text(
                                text = "CEP principal",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        placeholder = {
                            Text(
                                text = "00000-000",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cepSecundarioFieldValue,
                        onValueChange = onCepSecundarioFieldChange,
                        label = {
                            Text(
                                text = "CEP secundário",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        placeholder = {
                            Text(
                                text = "Opcional",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = neighborhood,
                    onValueChange = { neighborhood = it },
                    label = { Text("Bairro") },
                    placeholder = { Text("Ex.: Consolação") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Section 2: Road Type
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Tipo de via",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RoadType.entries.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowItems.forEach { item ->
                                val selected = roadType == item
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(if (selected) Amber400 else MaterialTheme.colorScheme.surfaceVariant)
                                        .border(
                                            2.dp,
                                            if (selected) Slate950 else MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(16.dp)
                                        )
                                        .clickable { roadType = item }
                                        .padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(text = item.emoji, fontSize = 26.sp)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = item.label,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (selected) Slate950 else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Section 3: Access Type
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Tipo de acesso",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                AccessTypeEditor(
                    accessTypes = accessTypes,
                    accessScope = accessScope,
                    accessSegments = accessSegments,
                    residences = initialStreet?.residences ?: emptyList(),
                    onChange = { types, scopeVal, segs ->
                        accessTypes = types
                        accessScope = scopeVal
                        accessSegments = segs
                    }
                )
            }
        }

        // Section 4: Numbering & References
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Numeração e referências",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        NumberingDirection.BAIXA_ALTA to "Baixa 🔽 → Alta 🔼",
                        NumberingDirection.ALTA_BAIXA to "Alta 🔼 → Baixa 🔽"
                    ).forEach { (dir, label) ->
                        val selected = numberingDirection == dir
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .border(
                                    2.dp,
                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { numberingDirection = dir },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = startReference,
                    onValueChange = { startReference = it },
                    label = { Text("Onde começa a numeração") },
                    placeholder = { Text("Ex.: começa na Av. Paulista") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = endReference,
                    onValueChange = { endReference = it },
                    label = { Text("Onde termina (opcional)") },
                    placeholder = { Text("Ex.: termina na Rua da Consolação") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        "Nº inicial (opc.)" to numberRangeMinState,
                        "Nº final (opc.)" to numberRangeMaxState
                    ).forEach { (fieldLabel, fieldState) ->
                        OutlinedTextField(
                            state = fieldState,
                            label = {
                                Text(
                                    text = fieldLabel,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            labelPosition = TextFieldLabelPosition.Attached(alwaysMinimize = true),
                            placeholder = {
                                Text(
                                    text = "Ex. 10",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            lineLimits = TextFieldLineLimits.SingleLine,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Observações gerais da rua") },
                    placeholder = { Text("Ex.: Lado par fica à direita subindo...") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Button(
            onClick = {
                if (name.isBlank()) {
                    errorMessage = "Informe o nome da rua para salvar."
                    return@Button
                }
                errorMessage = null
                onSave(
                    Street(
                        id = initialStreet?.id ?: "",
                        name = name.trim(),
                        neighborhood = neighborhood.trim().ifEmpty { "Bairro não informado" },
                        city = city.trim().ifEmpty { settings.defaultCity },
                        state = stateUf.trim().uppercase().ifEmpty { settings.defaultState },
                        cepPrincipal = formatCep(cepPrincipal),
                        cepSecundario = cepSecundario.trim().takeIf { it.isNotEmpty() }?.let { formatCep(it) },
                        viaCepVerified = viaCepVerified,
                        roadType = roadType,
                        accessTypes = accessTypes,
                        accessScope = if (accessTypes.isNotEmpty()) accessScope else AccessScope.TODA_RUA,
                        accessSegments = if (accessTypes.isNotEmpty() && accessScope == AccessScope.EM_PARTES) {
                            accessSegments.map { seg ->
                                seg.copy(
                                    referenceNumber = seg.referenceNumber?.trim()?.ifEmpty { null },
                                    description = seg.description?.trim()?.ifEmpty { null }
                                )
                            }
                        } else emptyList(),
                        numberingDirection = numberingDirection,
                        startReference = startReference.trim(),
                        endReference = endReference.trim().ifEmpty { null },
                        numberRangeMin = numberRangeMinState.text.toString().trim().ifEmpty { null },
                        numberRangeMax = numberRangeMaxState.text.toString().trim().ifEmpty { null },
                        notes = notes.trim().ifEmpty { null }
                    )
                )
            },
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Amber500,
                contentColor = Slate950
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
        ) {
            Icon(Icons.Default.Check, contentDescription = null)
            Text(
                text = if (isEditing) " Salvar alterações da rua" else " Salvar rua mapeada",
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}
