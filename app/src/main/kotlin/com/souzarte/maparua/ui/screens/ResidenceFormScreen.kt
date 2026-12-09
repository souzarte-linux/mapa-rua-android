package com.souzarte.maparua.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.souzarte.maparua.model.AnomalyUnit
import com.souzarte.maparua.model.PositionType
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.model.Street
import com.souzarte.maparua.ui.components.PositionArrowIcon
import com.souzarte.maparua.ui.theme.Amber100
import com.souzarte.maparua.ui.theme.Amber400
import com.souzarte.maparua.ui.theme.Amber500
import com.souzarte.maparua.ui.theme.Amber950
import com.souzarte.maparua.ui.theme.Emerald700
import com.souzarte.maparua.ui.theme.Red50
import com.souzarte.maparua.ui.theme.Red700
import com.souzarte.maparua.ui.theme.Slate950
import com.souzarte.maparua.util.FLOOR_PRESETS
import com.souzarte.maparua.util.createId
import com.souzarte.maparua.util.formatPhone
import com.souzarte.maparua.util.getPositionLabel
import com.souzarte.maparua.util.getPositionOptions

@Composable
fun ResidenceFormScreen(
    street: Street,
    initialResidence: Residence?,
    prefillNumber: String = "",
    initialBatchMode: Boolean = false,
    darkTheme: Boolean,
    onSaveSingle: (Residence) -> Unit,
    onQuickBatchSave: (String, PositionType?, String?) -> Residence,
    onUndoBatchItem: (String) -> Unit,
    onCancel: () -> Unit
) {
    val isEditing = initialResidence != null
    var isBatchTab by remember { mutableStateOf(!isEditing && initialBatchMode) }

    // Complete form state
    var number by remember { mutableStateOf(initialResidence?.number ?: prefillNumber) }
    var clientName by remember { mutableStateOf(initialResidence?.clientName ?: "") }
    var clientPhone by remember { mutableStateOf(initialResidence?.clientPhone ?: "") }
    var position by remember { mutableStateOf(initialResidence?.position) }
    var characteristic by remember { mutableStateOf(initialResidence?.characteristic ?: "") }
    var reference by remember { mutableStateOf(initialResidence?.reference ?: "") }
    var hasAnomaly by remember { mutableStateOf(initialResidence?.hasAnomaly ?: false) }
    var anomalyUnits by remember {
        mutableStateOf(
            if (initialResidence?.anomalyUnits?.isNotEmpty() == true) {
                initialResidence.anomalyUnits
            } else {
                listOf(
                    AnomalyUnit(createId(), "Térreo", prefillNumber),
                    AnomalyUnit(createId(), "1º andar", "")
                )
            }
        )
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Batch form state
    var batchNumber by remember { mutableStateOf("") }
    var batchCharacteristic by remember { mutableStateOf("") }
    var batchPosition by remember { mutableStateOf<PositionType?>(null) }
    var keepBatchPosition by remember { mutableStateOf(true) }
    var batchAdded by remember { mutableStateOf<List<Residence>>(emptyList()) }
    var batchFlash by remember { mutableStateOf<String?>(null) }
    var showPositionModal by remember { mutableStateOf(false) }
    var positionModalForBatch by remember { mutableStateOf(true) }
    var modalSelectedPosition by remember { mutableStateOf<PositionType?>(null) }
    var modalKeepPosition by remember { mutableStateOf(true) }

    val positionOptions = remember(street.roadType) { getPositionOptions(street.roadType) }
    val scrollState = rememberScrollState()
    val batchNumberFocusRequester = remember { FocusRequester() }
    val completeNumberFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val density = LocalDensity.current
    val isImeVisible = WindowInsets.ime.getBottom(density) > 0
    var modeSwitcherBottomPx by remember { mutableIntStateOf(0) }

    LaunchedEffect(isBatchTab, isEditing) {
        if (isBatchTab && !isEditing) {
            batchNumberFocusRequester.requestFocus()
        } else {
            completeNumberFocusRequester.requestFocus()
        }
        keyboardController?.show()
    }

    LaunchedEffect(isImeVisible, isBatchTab) {
        if (isImeVisible && isBatchTab && !isEditing && modeSwitcherBottomPx > 0) {
            scrollState.animateScrollTo(modeSwitcherBottomPx)
        }
    }

    fun saveBatchWithPosition(chosenPosition: PositionType?) {
        val trimmed = batchNumber.trim()
        if (trimmed.isEmpty()) return
        val created = onQuickBatchSave(
            trimmed,
            chosenPosition,
            batchCharacteristic.trim().ifEmpty { null }
        )
        batchAdded = listOf(created) + batchAdded
        batchNumber = ""
        batchCharacteristic = ""
        batchPosition = if (keepBatchPosition) chosenPosition else null
        batchFlash = "Nº ${created.number} salvo!"
        batchNumberFocusRequester.requestFocus()
        keyboardController?.show()
    }

    fun submitBatch() {
        val trimmed = batchNumber.trim()
        if (trimmed.isEmpty()) {
            batchNumberFocusRequester.requestFocus()
            keyboardController?.show()
            return
        }
        if (batchPosition == null) {
            positionModalForBatch = true
            modalSelectedPosition = null
            modalKeepPosition = keepBatchPosition
            showPositionModal = true
            return
        }
        saveBatchWithPosition(batchPosition)
    }

    fun saveSingleWithPosition(chosenPosition: PositionType?) {
        if (number.isBlank()) {
            errorMessage = "Informe o número da residência."
            completeNumberFocusRequester.requestFocus()
            keyboardController?.show()
            return
        }
        errorMessage = null
        val cleanedUnits = if (hasAnomaly) {
            anomalyUnits.filter { it.label.isNotBlank() || it.number.isNotBlank() }
        } else emptyList()
        onSaveSingle(
            Residence(
                id = initialResidence?.id ?: "",
                number = number.trim(),
                position = chosenPosition,
                clientName = clientName.trim().ifEmpty { null },
                clientPhone = clientPhone.trim().ifEmpty { null },
                characteristic = characteristic.trim().ifEmpty { null },
                reference = reference.trim().ifEmpty { null },
                hasAnomaly = hasAnomaly,
                anomalyUnits = cleanedUnits
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                Text(" Voltar à rua", fontWeight = FontWeight.Bold)
            }
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.weight(1f).padding(start = 10.dp)
            ) {
                Text(
                    text = street.name,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${street.roadType.emoji} ${street.neighborhood}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Mode Switcher: Cadastro completo vs Rápido em lote
        if (!isEditing) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        val spacingPx = with(density) { 14.dp.roundToPx() }
                        modeSwitcherBottomPx = (coords.positionInParent().y + coords.size.height + spacingPx).toInt()
                    }
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (!isBatchTab) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable { isBatchTab = false },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Cadastro completo",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (!isBatchTab) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isBatchTab) Amber400 else Color.Transparent)
                        .clickable { isBatchTab = true },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Bolt,
                        contentDescription = null,
                        tint = if (isBatchTab) Slate950 else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = " Rápido em lote",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isBatchTab) Slate950 else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (isBatchTab && !isEditing) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Cadastro rápido em lote",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "Digite o número e toque em Salvar para cadastrar vários imóveis em sequência.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (batchFlash != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Emerald700)
                                .padding(10.dp)
                        ) {
                            Text(
                                text = "✓ $batchFlash",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = batchNumber,
                            onValueChange = { batchNumber = it },
                            label = {
                                Text(
                                    text = "Número da casa",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            placeholder = {
                                Text(
                                    text = "Ex.: 120, 122-A",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { submitBatch() }),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(batchNumberFocusRequester)
                        )

                        Button(
                            onClick = { submitBatch() },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Salvar e próximo",
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    HouseCharacteristicField(
                        value = batchCharacteristic,
                        onValueChange = { batchCharacteristic = it }
                    )

                    Text(
                        text = "Posição na rua (opcional):",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        positionOptions.forEach { opt ->
                            val selected = batchPosition == opt.value
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) Amber400
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        1.dp,
                                        if (selected) Slate950 else MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        batchPosition = if (selected) null else opt.value
                                    },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PositionArrowIcon(
                                    opt.value,
                                    if (selected) Slate950 else MaterialTheme.colorScheme.onSurface,
                                    14
                                )
                                Text(
                                    text = " ${opt.label}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Slate950 else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { keepBatchPosition = !keepBatchPosition }
                    ) {
                        Checkbox(checked = keepBatchPosition, onCheckedChange = { keepBatchPosition = it })
                        Text(
                            text = "Manter posição selecionada para os próximos",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (batchAdded.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Adicionados nesta sessão (${batchAdded.size})",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        batchAdded.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Nº ${item.number}" + (item.position?.let { " · ${getPositionLabel(it, street.roadType)}" } ?: ""),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                                IconButton(
                                    onClick = {
                                        onUndoBatchItem(item.id)
                                        batchAdded = batchAdded.filterNot { it.id == item.id }
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Desfazer", tint = Red700)
                                }
                            }
                        }
                    }
                }
            }
        } else {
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

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = number,
                        onValueChange = { number = it },
                        label = { Text("Número da residência *") },
                        placeholder = { Text("Ex.: 120, 120-B, S/N") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(completeNumberFocusRequester)
                    )

                    Text(
                        text = "Posição na rua (opcional)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        positionOptions.forEach { opt ->
                            val selected = position == opt.value
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) Amber400
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        2.dp,
                                        if (selected) Slate950 else MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        position = if (selected) null else opt.value
                                    },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PositionArrowIcon(
                                    opt.value,
                                    if (selected) Slate950 else MaterialTheme.colorScheme.onSurface,
                                    14
                                )
                                Text(
                                    text = " ${opt.label}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Slate950 else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = clientName,
                        onValueChange = { clientName = it },
                        label = { Text("Nome do cliente / local (opcional)") },
                        placeholder = { Text("Ex.: Carlos Eduardo") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = clientPhone,
                        onValueChange = { clientPhone = formatPhone(it) },
                        label = { Text("Telefone / WhatsApp (opcional)") },
                        placeholder = { Text("(11) 99999-9999") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    HouseCharacteristicField(
                        value = characteristic,
                        onValueChange = { characteristic = it }
                    )

                    OutlinedTextField(
                        value = reference,
                        onValueChange = { reference = it },
                        label = { Text("Ponto de referência / observação") },
                        placeholder = { Text("Ex.: Ao lado da padaria; interfone 2") },
                        minLines = 2,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Anomaly Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        if (hasAnomaly) 2.dp else 1.dp,
                        if (hasAnomaly) Amber500 else MaterialTheme.colorScheme.outline,
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Warning, contentDescription = null, tint = Amber500)
                            Column {
                                Text(
                                    text = "Anomalia de numeração",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "Mais de um número no mesmo terreno ou fora de ordem",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = hasAnomaly,
                            onCheckedChange = { checked ->
                                hasAnomaly = checked
                                if (checked && anomalyUnits.isNotEmpty() && anomalyUnits.first().number.isBlank() && number.isNotBlank()) {
                                    anomalyUnits = anomalyUnits.mapIndexed { idx, u ->
                                        if (idx == 0) u.copy(number = number.trim()) else u
                                    }
                                }
                            }
                        )
                    }

                    if (hasAnomaly) {
                        anomalyUnits.forEach { unit ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = unit.label,
                                    onValueChange = { valStr ->
                                        anomalyUnits = anomalyUnits.map {
                                            if (it.id == unit.id) it.copy(label = valStr) else it
                                        }
                                    },
                                    label = { Text("Local") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1.4f)
                                )
                                OutlinedTextField(
                                    value = unit.number,
                                    onValueChange = { valStr ->
                                        anomalyUnits = anomalyUnits.map {
                                            if (it.id == unit.id) it.copy(number = valStr) else it
                                        }
                                    },
                                    label = { Text("Nº") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        anomalyUnits = anomalyUnits.filterNot { it.id == unit.id }
                                    }
                                ) {
                                    Icon(Icons.Default.Delete, contentDescription = "Remover", tint = Red700)
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val nextLabel = FLOOR_PRESETS.getOrElse(anomalyUnits.size) { "${anomalyUnits.size}º andar" }
                                anomalyUnits = anomalyUnits + AnomalyUnit(createId(), nextLabel, "")
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Adicionar unidade", fontWeight = FontWeight.Bold)
                        }

                        val preview = anomalyUnits
                            .filter { it.label.isNotBlank() || it.number.isNotBlank() }
                            .joinToString(" | ") { "${it.label.ifBlank { "Unidade" }}: ${it.number.ifBlank { "?" }}" }
                        if (preview.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (darkTheme) Amber950 else Amber100)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = preview,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (darkTheme) Amber100 else Slate950
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (number.isBlank()) {
                        errorMessage = "Informe o número da residência."
                        completeNumberFocusRequester.requestFocus()
                        keyboardController?.show()
                        return@Button
                    }
                    errorMessage = null
                    if (position == null) {
                        positionModalForBatch = false
                        modalSelectedPosition = null
                        modalKeepPosition = keepBatchPosition
                        showPositionModal = true
                        return@Button
                    }
                    saveSingleWithPosition(position)
                },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Amber500, contentColor = Slate950),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                Icon(Icons.Default.Check, contentDescription = null)
                Text(
                    text = if (isEditing) " Salvar alterações" else " Salvar residência",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp
                )
            }
        }

        Spacer(Modifier.height(16.dp))
    }

    if (showPositionModal) {
        val modalNumber = if (positionModalForBatch) batchNumber.trim() else number.trim()
        AlertDialog(
            onDismissRequest = {
                showPositionModal = false
                if (positionModalForBatch) {
                    batchNumberFocusRequester.requestFocus()
                } else {
                    completeNumberFocusRequester.requestFocus()
                }
                keyboardController?.show()
            },
            title = {
                Text(
                    text = "Posição da residência",
                    fontWeight = FontWeight.ExtraBold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Escolha a posição na rua para o nº $modalNumber:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        positionOptions.forEach { opt ->
                            val selected = modalSelectedPosition == opt.value
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) Amber400
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        if (selected) 2.dp else 1.dp,
                                        if (selected) Slate950 else MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable { modalSelectedPosition = opt.value },
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PositionArrowIcon(
                                    opt.value,
                                    if (selected) Slate950 else MaterialTheme.colorScheme.onSurface,
                                    14
                                )
                                Text(
                                    text = " ${opt.label}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Slate950 else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { modalKeepPosition = !modalKeepPosition }
                    ) {
                        Checkbox(
                            checked = modalKeepPosition,
                            onCheckedChange = { modalKeepPosition = it }
                        )
                        Text(
                            text = "Manter posição selecionada para os próximos",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val chosen = modalSelectedPosition ?: return@Button
                        keepBatchPosition = modalKeepPosition
                        showPositionModal = false
                        if (positionModalForBatch) {
                            saveBatchWithPosition(chosen)
                        } else {
                            position = if (modalKeepPosition) chosen else null
                            if (modalKeepPosition) {
                                batchPosition = chosen
                            }
                            saveSingleWithPosition(chosen)
                        }
                    },
                    enabled = modalSelectedPosition != null,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Amber500,
                        contentColor = Slate950
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Confirmar", fontWeight = FontWeight.ExtraBold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPositionModal = false
                        if (positionModalForBatch) {
                            batchNumberFocusRequester.requestFocus()
                        } else {
                            completeNumberFocusRequester.requestFocus()
                        }
                        keyboardController?.show()
                    }
                ) {
                    Text("Cancelar", fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun HouseCharacteristicField(
    value: String,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text("Característica da casa") },
        placeholder = { Text("Ex.: Portão azul de ferro, sobrado") },
        minLines = 2,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    )
}
