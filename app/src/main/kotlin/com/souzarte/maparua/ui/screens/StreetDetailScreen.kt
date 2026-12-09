package com.souzarte.maparua.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.souzarte.maparua.model.AccessScope
import com.souzarte.maparua.model.AccessSegment
import com.souzarte.maparua.model.AccessType
import com.souzarte.maparua.model.AppMode
import com.souzarte.maparua.model.NumberingDirection
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.model.ResidenceSortOrder
import com.souzarte.maparua.model.Street
import com.souzarte.maparua.ui.components.AccessEditModal
import com.souzarte.maparua.ui.components.PositionArrowIcon
import com.souzarte.maparua.ui.theme.Amber100
import com.souzarte.maparua.ui.theme.Amber400
import com.souzarte.maparua.ui.theme.Amber500
import com.souzarte.maparua.ui.theme.Amber800
import com.souzarte.maparua.ui.theme.Amber950
import com.souzarte.maparua.ui.theme.Emerald700
import com.souzarte.maparua.ui.theme.Red400
import com.souzarte.maparua.ui.theme.Red50
import com.souzarte.maparua.ui.theme.Red600
import com.souzarte.maparua.ui.theme.Red700
import com.souzarte.maparua.ui.theme.Red950
import com.souzarte.maparua.ui.theme.Slate950
import com.souzarte.maparua.util.DragSlot
import com.souzarte.maparua.util.buildTelUri
import com.souzarte.maparua.util.buildWhatsAppUri
import com.souzarte.maparua.util.computeDragSwap
import com.souzarte.maparua.util.formatAccessSegmentCondition
import com.souzarte.maparua.util.formatAnomalySummary
import com.souzarte.maparua.util.getEffectiveNumberRange
import com.souzarte.maparua.util.getPositionLabel
import com.souzarte.maparua.util.sortResidences
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StreetDetailScreen(
    street: Street,
    mode: AppMode,
    darkTheme: Boolean,
    onBack: () -> Unit,
    onOpenLegend: () -> Unit,
    onEditStreet: () -> Unit,
    onUpdateAccess: (List<AccessType>, AccessScope, List<AccessSegment>) -> Unit,
    onDeleteStreet: () -> Unit,
    onAddResidence: () -> Unit,
    onBatchAddResidences: () -> Unit,
    onEditResidence: (Residence) -> Unit,
    onDeleteResidence: (String) -> Unit,
    onReorderResidences: (List<String>) -> Unit = {},
    initialSortOrder: ResidenceSortOrder = ResidenceSortOrder.CRESCENTE,
    onSortOrderChange: (ResidenceSortOrder) -> Unit = {}
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var sortOrder by remember(street.id, initialSortOrder) { mutableStateOf(initialSortOrder) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var highlightedId by remember { mutableStateOf<String?>(null) }
    var confirmDeleteStreet by remember { mutableStateOf(false) }
    var accessModalOpen by remember { mutableStateOf(false) }

    val sortedResidences = remember(street.residences, sortOrder) {
        sortResidences(street.residences, sortOrder)
    }
    var displayedResidences by remember { mutableStateOf(sortedResidences) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var draggingOffsetY by remember { mutableFloatStateOf(0f) }
    var autoScrollVelocity by remember { mutableFloatStateOf(0f) }
    var lastPointerRootY by remember { mutableFloatStateOf(0f) }

    var containerCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val handleCoordsInRoot = remember { mutableStateMapOf<String, LayoutCoordinates>() }
    val cardCoordsInRoot = remember { mutableStateMapOf<String, LayoutCoordinates>() }
    val blockedBoundsInRoot = remember { mutableStateMapOf<String, Rect>() }

    LaunchedEffect(sortedResidences, draggingId) {
        if (draggingId == null) {
            displayedResidences = sortedResidences
        }
    }

    val canReorder = displayedResidences.size > 1

    val latestSortOrder by rememberUpdatedState(sortOrder)
    val latestOnReorder by rememberUpdatedState(onReorderResidences)
    val latestOnSortOrderChange by rememberUpdatedState(onSortOrderChange)
    val latestSorted by rememberUpdatedState(sortedResidences)

    val checkAndApplySwap: () -> Unit = {
        val id = draggingId
        if (id != null) {
            val currentList = displayedResidences
            val residenceIds = currentList.map { it.id }.toSet()
            val visibleSlots = listState.layoutInfo.visibleItemsInfo.mapNotNull { info ->
                val keyStr = info.key as? String ?: return@mapNotNull null
                if (keyStr !in residenceIds) return@mapNotNull null
                DragSlot(id = keyStr, listIndex = info.index, offset = info.offset, size = info.size)
            }
            val swap = computeDragSwap(
                draggedId = id,
                currentOrderIds = currentList.map { it.id },
                visibleSlots = visibleSlots,
                draggingOffsetY = draggingOffsetY
            )
            if (swap != null) {
                val mutable = currentList.toMutableList()
                val moved = mutable.removeAt(swap.fromIndex)
                mutable.add(swap.toIndex, moved)
                displayedResidences = mutable
                draggingOffsetY += swap.offsetDelta
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    LaunchedEffect(draggingId) {
        val activeId = draggingId ?: return@LaunchedEffect
        while (isActive && draggingId == activeId) {
            val velocity = autoScrollVelocity
            if (velocity != 0f) {
                val consumed = listState.scrollBy(velocity)
                if (consumed != 0f) {
                    draggingOffsetY += consumed
                    checkAndApplySwap()
                }
            }
            delay(16L)
        }
    }

    val beginDrag: (String, Float) -> Unit = { id, startRootY ->
        draggingId = id
        draggingOffsetY = 0f
        autoScrollVelocity = 0f
        lastPointerRootY = startRootY
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val updateDrag: (Float) -> Unit = { currentRootY ->
        val deltaY = currentRootY - lastPointerRootY
        lastPointerRootY = currentRootY
        draggingOffsetY += deltaY
        checkAndApplySwap()

        val coords = containerCoords
        if (coords != null && coords.isAttached) {
            val topInRoot = coords.boundsInRoot().top
            val height = coords.size.height.toFloat()
            val localY = currentRootY - topInRoot
            val edgePx = with(density) { 64.dp.toPx() }
            autoScrollVelocity = when {
                localY < edgePx -> -18f
                localY > height - edgePx -> 18f
                else -> 0f
            }
        }
    }

    val finishDrag: () -> Unit = {
        autoScrollVelocity = 0f
        if (draggingId != null) {
            val orderChanged = displayedResidences.map { it.id } != latestSorted.map { it.id }
            if (orderChanged) {
                val resultingSortOrder = ResidenceSortOrder.MANUAL
                if (resultingSortOrder != latestSortOrder) {
                    sortOrder = resultingSortOrder
                    latestOnSortOrderChange(resultingSortOrder)
                }
                val committed = displayedResidences.map { it.id }
                latestOnReorder(committed)
            } else {
                displayedResidences = latestSorted
            }
            draggingId = null
            draggingOffsetY = 0f
        }
    }

    val cancelDrag: () -> Unit = {
        autoScrollVelocity = 0f
        draggingId = null
        draggingOffsetY = 0f
        displayedResidences = latestSorted
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { containerCoords = it }
    ) {
        LazyColumn(
            state = listState,
            userScrollEnabled = draggingId == null,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
        // Top Action Row
        item(key = "top_actions") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onBack,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(44.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Voltar", fontWeight = FontWeight.Bold)
                }

                if (mode == AppMode.EDICAO) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onEditStreet,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(44.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(" Editar rua", fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (darkTheme) Red950 else Red50)
                                .border(1.dp, if (darkTheme) Red700 else Red400, RoundedCornerShape(12.dp))
                                .clickable { confirmDeleteStreet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Excluir rua",
                                tint = if (darkTheme) Red400 else Red700,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Delete confirmation inline banner
        if (confirmDeleteStreet && mode == AppMode.EDICAO) {
            item(key = "delete_confirm") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (darkTheme) Red950 else Red50,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(2.dp, Red600, RoundedCornerShape(16.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Excluir \"${street.name}\" e todas as ${street.residences.size} residências cadastradas?",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (darkTheme) Red50 else Red950
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = onDeleteStreet,
                                colors = ButtonDefaults.buttonColors(containerColor = Red600, contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Text("Confirmar exclusão", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            OutlinedButton(
                                onClick = { confirmDeleteStreet = false },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Text("Cancelar", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }

        // Street Header Card
        item(key = "street_header") {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = street.name,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${street.neighborhood} · ${street.city}/${street.state}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "CEP principal: ${street.cepPrincipal.ifBlank { "Não informado" }}" +
                                    (street.cepSecundario?.let { " · Secundário: $it" } ?: ""),
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (!street.viaCepVerified) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = "Fora do padrão ViaCEP",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (darkTheme) Amber400 else Amber800
                                )
                            }
                        }

                        Spacer(Modifier.width(12.dp))

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                    .clickable { onOpenLegend() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = street.roadType.emoji, fontSize = 32.sp)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.clickable { onOpenLegend() },
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Default.HelpOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Legenda",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textDecoration = TextDecoration.Underline,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Visual Numbering Direction Bar
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Sentido da numeração",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (street.numberingDirection == NumberingDirection.BAIXA_ALTA) "Baixa 🔽" else "Alta 🔼",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(Amber500)
                                )
                                Icon(
                                    Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    tint = if (darkTheme) Amber400 else Amber800,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (street.numberingDirection == NumberingDirection.BAIXA_ALTA) "Alta 🔼" else "Baixa 🔽",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Text(
                                text = "Início: ${street.startReference.ifBlank { "Referência não informada" }}",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            street.endReference?.takeIf { it.isNotBlank() }?.let { end ->
                                Text(
                                    text = "Fim: $end",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Access Type Info Block
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Tipo de acesso",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    softWrap = false
                                )

                                if (mode == AppMode.EDICAO) {
                                    Row(
                                        modifier = Modifier
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                            .clickable { accessModalOpen = true }
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Text(
                                            text = "Editar acesso",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            if (street.accessTypes.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .height(30.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(MaterialTheme.colorScheme.surface)
                                        .padding(horizontal = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (street.accessScope == AccessScope.EM_PARTES) "Em partes da rua" else "Toda a rua",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            if (street.accessTypes.isEmpty()) {
                                Text(
                                    text = "Tipo de acesso não informado.",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.Start),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    street.accessTypes.forEach { type ->
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.surface)
                                                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${type.emoji} ${type.label}",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }

                            if (street.accessScope == AccessScope.EM_PARTES && street.accessSegments.isNotEmpty()) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                                street.accessSegments.forEach { seg ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.surface)
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = formatAccessSegmentCondition(seg),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = seg.accessTypes.joinToString(" ") { "${it.emoji} ${it.shortLabel}" },
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (darkTheme) Amber400 else Slate950
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Numbering Range & Quick Jump Strip
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Faixa de num.: ${getEffectiveNumberRange(street)}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        Text(
                            text = "${street.residences.size} cadastrado${if (street.residences.size == 1) "" else "s"}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    if (displayedResidences.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            displayedResidences.forEachIndexed { idx, res ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            if (res.hasAnomaly) {
                                                if (darkTheme) Amber950 else Amber100
                                            } else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                        .border(
                                            1.dp,
                                            if (res.hasAnomaly) Amber500 else MaterialTheme.colorScheme.outline,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            highlightedId = res.id
                                            scope.launch {
                                                // Scroll to the residence card
                                                val headerOffset = if (mode == AppMode.EDICAO) 4 else 3
                                                listState.animateScrollToItem(headerOffset + idx)
                                                delay(2000)
                                                if (highlightedId == res.id) highlightedId = null
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = if (res.hasAnomaly) "⚠️ ${res.number}" else res.number,
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (res.hasAnomaly && darkTheme) Amber400 else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }

                    // General Notes
                    street.notes?.takeIf { it.isNotBlank() }?.let { notes ->
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Observações gerais da rua",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = notes,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Edit mode residence actions
        if (mode == AppMode.EDICAO) {
            item(key = "edit_actions") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onAddResidence,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Amber500,
                            contentColor = Slate950
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Text(" Adicionar residência", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                    Button(
                        onClick = onBatchAddResidences,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = Amber400)
                        Text(" Cadastro rápido em lote", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }
        }

        // Residences Header
        item(key = "residences_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Residências (${street.residences.size})",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (street.residences.size > 1) {
                    Box {
                        OutlinedButton(
                            onClick = { sortMenuExpanded = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text(
                                text = " Ordem: ${sortOrder.shortLabel}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            ResidenceSortOrder.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option.label,
                                            fontWeight = if (option == sortOrder) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    trailingIcon = if (option == sortOrder) {
                                        {
                                            Icon(
                                                Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp),
                                                tint = Amber500
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        sortOrder = option
                                        onSortOrderChange(option)
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }
            }
            if (canReorder) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Arraste os seis pontinhos ou segure o card para ajustar a sequência. Ao soltar, a lista muda para Ordem manual.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (displayedResidences.isEmpty()) {
            item(key = "empty_residences") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.Home,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Nenhuma residência cadastrada nesta rua",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (mode == AppMode.EDICAO)
                                "Use \"Adicionar residência\" ou \"Cadastro rápido em lote\" acima."
                            else
                                "Ative o modo Edição no topo para começar a mapear os números.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            itemsIndexed(displayedResidences, key = { _, r -> r.id }) { _, res ->
                DisposableEffect(res.id) {
                    onDispose {
                        handleCoordsInRoot.remove(res.id)
                        cardCoordsInRoot.remove(res.id)
                        blockedBoundsInRoot.remove("phone_${res.id}")
                        blockedBoundsInRoot.remove("actions_${res.id}")
                    }
                }
                val isDragging = draggingId == res.id
                val isHighlighted = highlightedId == res.id
                val anomalySummary = formatAnomalySummary(res)
                val borderColor = when {
                    isDragging -> Amber500
                    isHighlighted -> Amber500
                    res.hasAnomaly -> Amber500.copy(alpha = 0.8f)
                    else -> MaterialTheme.colorScheme.outline
                }
                val borderWidth = if (isDragging || isHighlighted || res.hasAnomaly) 2.dp else 1.dp

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = if (isDragging) 8.dp else 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("residence_card_${res.id}")
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            if (isDragging) {
                                translationY = draggingOffsetY
                                scaleX = 1.02f
                                scaleY = 1.02f
                            }
                        }
                        .onGloballyPositioned { coords ->
                            if (draggingId == null && coords.isAttached) {
                                cardCoordsInRoot[res.id] = coords
                            }
                        }
                        .border(borderWidth, borderColor, RoundedCornerShape(18.dp))
                        .then(
                            if (canReorder) Modifier.pointerInput(res.id, canReorder) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    val coords = cardCoordsInRoot[res.id]
                                    val downRoot = if (coords != null && coords.isAttached) {
                                        coords.localToRoot(down.position)
                                    } else null
                                    val blocked = downRoot != null && (
                                        blockedBoundsInRoot["phone_${res.id}"]?.contains(downRoot) == true ||
                                            blockedBoundsInRoot["actions_${res.id}"]?.contains(downRoot) == true
                                        )
                                    if (!blocked && downRoot != null) {
                                        val longPress = awaitLongPressOrCancellation(down.id)
                                        if (longPress != null) {
                                            val startCoords = cardCoordsInRoot[res.id]
                                            val startRoot = if (startCoords != null && startCoords.isAttached) {
                                                startCoords.localToRoot(longPress.position)
                                            } else null
                                            if (startRoot != null) {
                                                beginDrag(res.id, startRoot.y)
                                                try {
                                                    while (true) {
                                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                        if (!change.pressed) {
                                                            change.consume()
                                                            finishDrag()
                                                            break
                                                        }
                                                        change.consume()
                                                        val currentCoords = cardCoordsInRoot[res.id]
                                                        if (currentCoords != null && currentCoords.isAttached) {
                                                            updateDrag(currentCoords.localToRoot(change.position).y)
                                                        }
                                                    }
                                                } catch (_: kotlinx.coroutines.CancellationException) {
                                                    cancelDrag()
                                                }
                                            }
                                        }
                                    }
                                }
                            } else Modifier
                        )
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (canReorder) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("drag_handle_${res.id}")
                                            .clip(RoundedCornerShape(10.dp))
                                            .onGloballyPositioned { coords ->
                                                if (draggingId == null && coords.isAttached) {
                                                    handleCoordsInRoot[res.id] = coords
                                                }
                                            }
                                            .then(
                                                if (canReorder) Modifier.pointerInput(res.id, canReorder) {
                                                    detectDragGestures(
                                                        onDragStart = { localPos ->
                                                            val coords = handleCoordsInRoot[res.id]
                                                            if (coords != null && coords.isAttached) {
                                                                beginDrag(res.id, coords.localToRoot(localPos).y)
                                                            }
                                                        },
                                                        onDrag = { change, _ ->
                                                            change.consume()
                                                            val coords = handleCoordsInRoot[res.id]
                                                            if (coords != null && coords.isAttached) {
                                                                updateDrag(coords.localToRoot(change.position).y)
                                                            }
                                                        },
                                                        onDragEnd = finishDrag,
                                                        onDragCancel = cancelDrag
                                                    )
                                                } else Modifier
                                            )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DragIndicator,
                                            contentDescription = "Arraste para reordenar",
                                            tint = if (isDragging) Amber500 else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "Nº ${res.number}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                res.position?.let { pos ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        PositionArrowIcon(pos, MaterialTheme.colorScheme.onSurfaceVariant, 16)
                                        Text(
                                            text = getPositionLabel(pos, street.roadType),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            if (res.hasAnomaly) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Amber400)
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Warning,
                                        contentDescription = null,
                                        tint = Slate950,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "⚠️ Anomalia",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Slate950,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        if (res.hasAnomaly && anomalySummary.isNotBlank()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (darkTheme) Amber950 else Amber100)
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = anomalySummary,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (darkTheme) Amber100 else Slate950
                                )
                            }
                        }

                        res.clientName?.takeIf { it.isNotBlank() }?.let { client ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = client + (res.clientPhone?.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        res.characteristic?.takeIf { it.isNotBlank() }?.let { char ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    Icons.Default.Home,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(text = char, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        res.reference?.takeIf { it.isNotBlank() }?.let { ref ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = ref,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        if (res.clientName.isNullOrBlank() &&
                            res.characteristic.isNullOrBlank() &&
                            res.reference.isNullOrBlank() &&
                            !res.hasAnomaly
                        ) {
                            Text(
                                text = "Cadastro rápido (somente numeração${if (res.position != null) " e posição" else ""})",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        res.clientPhone?.takeIf { it.isNotBlank() }?.let { phone ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        if (draggingId == null && coords.isAttached) {
                                            blockedBoundsInRoot["phone_${res.id}"] = coords.boundsInRoot()
                                        }
                                    },
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse(buildTelUri(phone))))
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" Ligar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = {
                                        val uri = buildWhatsAppUri(phone, street.name, res.number)
                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Emerald700, contentColor = Color.White),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                ) {
                                    Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Text(" WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        if (mode == AppMode.EDICAO) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .onGloballyPositioned { coords ->
                                        if (draggingId == null && coords.isAttached) {
                                            blockedBoundsInRoot["actions_${res.id}"] = coords.boundsInRoot()
                                        }
                                    },
                                horizontalArrangement = Arrangement.End
                            ) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onEditResidence(res) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Text("Editar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onDeleteResidence(res.id) }
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = if (darkTheme) Red400 else Red700,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        "Excluir",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (darkTheme) Red400 else Red700
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    AccessEditModal(
        open = accessModalOpen,
        street = street,
        onSave = onUpdateAccess,
        onClose = { accessModalOpen = false }
    )
}
