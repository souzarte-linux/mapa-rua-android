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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.souzarte.maparua.model.AccessScope
import com.souzarte.maparua.model.AppMode
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.model.Street
import com.souzarte.maparua.ui.components.QuickResultCard
import com.souzarte.maparua.ui.components.rememberMaskedTextFieldValue
import com.souzarte.maparua.ui.theme.Amber100
import com.souzarte.maparua.ui.theme.Amber400
import com.souzarte.maparua.ui.theme.Amber500
import com.souzarte.maparua.ui.theme.Amber950
import com.souzarte.maparua.ui.theme.Red400
import com.souzarte.maparua.ui.theme.Red700
import com.souzarte.maparua.ui.theme.Slate950
import com.souzarte.maparua.util.applySmartSearchMaskWithCursor
import com.souzarte.maparua.util.getEffectiveNumberRange
import com.souzarte.maparua.util.isLikelyCepInput
import com.souzarte.maparua.util.normalizeText
import com.souzarte.maparua.util.onlyDigits
import com.souzarte.maparua.util.residenceMatchesNumber
import com.souzarte.maparua.util.streetExactCepMatch
import com.souzarte.maparua.util.streetMatchesCep

@Composable
fun SearchScreen(
    streets: List<Street>,
    mode: AppMode,
    darkTheme: Boolean,
    streetQuery: String,
    houseQuery: String,
    onStreetQueryChange: (String) -> Unit,
    onHouseQueryChange: (String) -> Unit,
    onOpenStreet: (String) -> Unit,
    onCreateStreet: (String?) -> Unit,
    onEditStreet: (String) -> Unit,
    onDeleteStreet: (String) -> Unit,
    onAddMissingResidence: (String, String) -> Unit,
    onOpenLegend: () -> Unit
) {
    val trimmedQuery = streetQuery.trim()
    val trimmedHouse = houseQuery.trim()
    val queryIsCep = isLikelyCepInput(trimmedQuery)
    val queryDigits = onlyDigits(trimmedQuery)
    val normalizedQuery = normalizeText(trimmedQuery)

    val filteredStreets = remember(streets, trimmedQuery, trimmedHouse) {
        if (trimmedQuery.isEmpty() && trimmedHouse.isEmpty()) {
            streets
        } else {
            streets.filter { street ->
                val streetOk = if (trimmedQuery.isNotEmpty()) {
                    if (queryIsCep) {
                        streetMatchesCep(street, queryDigits)
                    } else {
                        normalizeText(street.name).contains(normalizedQuery) ||
                            normalizeText(street.neighborhood).contains(normalizedQuery) ||
                            normalizeText(street.city).contains(normalizedQuery) ||
                            (queryDigits.length >= 3 && streetMatchesCep(street, queryDigits))
                    }
                } else true

                if (!streetOk) false
                else if (trimmedQuery.isEmpty() && trimmedHouse.isNotEmpty()) {
                    street.residences.any { residenceMatchesNumber(it, trimmedHouse) }
                } else true
            }
        }
    }

    val quickResult: Pair<Street, Residence?>? = remember(streets, filteredStreets, trimmedQuery, trimmedHouse) {
        if (trimmedHouse.isEmpty() || trimmedQuery.isEmpty()) return@remember null

        if (queryDigits.length == 8) {
            val exact = streets.find { streetExactCepMatch(it, queryDigits) }
            if (exact != null) {
                return@remember exact to exact.residences.find { residenceMatchesNumber(it, trimmedHouse) }
            }
        }

        if (filteredStreets.size == 1) {
            val st = filteredStreets.first()
            return@remember st to st.residences.find { residenceMatchesNumber(it, trimmedHouse) }
        }

        val withExactRes = filteredStreets.mapNotNull { st ->
            val match = st.residences.find { residenceMatchesNumber(it, trimmedHouse) }
            if (match != null) st to match else null
        }
        if (withExactRes.size == 1) return@remember withExactRes.first()

        null
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Sticky Search Panel
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val (streetQueryFieldValue, onStreetQueryFieldChange) = rememberMaskedTextFieldValue(
                    value = streetQuery,
                    onValueChange = onStreetQueryChange,
                    mask = ::applySmartSearchMaskWithCursor
                )
                OutlinedTextField(
                    value = streetQueryFieldValue,
                    onValueChange = onStreetQueryFieldChange,
                    placeholder = {
                        Text(
                            text = "CEP ou nome da rua",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (streetQuery.isNotEmpty()) {
                            IconButton(onClick = { onStreetQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpar busca")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = houseQuery,
                    onValueChange = onHouseQueryChange,
                    placeholder = { Text("Nº da casa (opcional)") },
                    leadingIcon = { Icon(Icons.Default.Tag, contentDescription = null) },
                    trailingIcon = {
                        if (houseQuery.isNotEmpty()) {
                            IconButton(onClick = { onHouseQueryChange("") }) {
                                Icon(Icons.Default.Close, contentDescription = "Limpar número")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (quickResult != null) {
                item(key = "quick_result") {
                    QuickResultCard(
                        street = quickResult.first,
                        houseQuery = trimmedHouse,
                        matchedResidence = quickResult.second,
                        mode = mode,
                        darkTheme = darkTheme,
                        onOpenStreet = onOpenStreet,
                        onOpenLegend = onOpenLegend,
                        onAddMissingResidence = onAddMissingResidence
                    )
                }
            }

            item(key = "list_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (trimmedQuery.isNotEmpty() || trimmedHouse.isNotEmpty())
                            "Resultados (${filteredStreets.size})"
                        else
                            "Ruas mapeadas (${streets.size})",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Legenda de vias",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        textDecoration = TextDecoration.Underline,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clickable { onOpenLegend() }
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    )
                }
            }

            if (filteredStreets.isEmpty()) {
                item(key = "empty_state") {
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
                                imageVector = Icons.Default.LocationOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Nenhuma rua encontrada",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Que tal mapeá-la agora para agilizar as próximas entregas?",
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(16.dp))
                            Button(
                                onClick = { onCreateStreet(if (queryIsCep) null else trimmedQuery) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Amber500,
                                    contentColor = Slate950
                                ),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Text(" Mapear rua agora", fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            } else {
                items(filteredStreets, key = { it.id }) { street ->
                    StreetListCard(
                        street = street,
                        mode = mode,
                        darkTheme = darkTheme,
                        onOpen = { onOpenStreet(street.id) },
                        onEdit = { onEditStreet(street.id) },
                        onDelete = { onDeleteStreet(street.id) }
                    )
                }
            }
        }
    }
}

@Composable
fun StreetListCard(
    street: Street,
    mode: AppMode,
    darkTheme: Boolean,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val anomalyCount = street.residences.count { it.hasAnomaly }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen() }
                    .padding(14.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = street.roadType.emoji, fontSize = 24.sp)
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = street.name,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${street.neighborhood} · ${street.city}/${street.state}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = buildString {
                            append(street.cepPrincipal.ifBlank { "Sem CEP" })
                            if (!street.cepSecundario.isNullOrBlank()) append(" / ${street.cepSecundario}")
                            append(" · Faixa ${getEffectiveNumberRange(street)}")
                            append(" · ${street.residences.size} casas")
                        },
                        fontSize = 12.sp,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (street.accessTypes.isNotEmpty()) {
                        val accessStr = street.accessTypes.joinToString(" · ") { "${it.emoji} ${it.shortLabel}" } +
                            if (street.accessScope == AccessScope.EM_PARTES) " (em partes)" else ""
                        Text(
                            text = accessStr,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    if (anomalyCount > 0) {
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (darkTheme) Amber950 else Amber100)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "⚠️ $anomalyCount anomalia${if (anomalyCount > 1) "s" else ""}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (darkTheme) Amber400 else Slate950
                            )
                        }
                    }
                }

                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (mode == AppMode.EDICAO) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onEdit() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Editar", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onDelete() }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            tint = if (darkTheme) Red400 else Red700,
                            modifier = Modifier.size(16.dp)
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
