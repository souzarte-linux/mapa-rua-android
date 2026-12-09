package com.souzarte.maparua.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.souzarte.maparua.model.AccessScope
import com.souzarte.maparua.model.AccessSegment
import com.souzarte.maparua.model.AccessSegmentCondition
import com.souzarte.maparua.model.AccessType
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.ui.theme.Amber400
import com.souzarte.maparua.ui.theme.Amber500
import com.souzarte.maparua.ui.theme.Red700
import com.souzarte.maparua.ui.theme.Slate950
import com.souzarte.maparua.util.ACCESS_DESCRIPTION_PRESETS
import com.souzarte.maparua.util.compareHouseNumbers
import com.souzarte.maparua.util.createId

@Composable
fun AccessTypeEditor(
    accessTypes: List<AccessType>,
    accessScope: AccessScope,
    accessSegments: List<AccessSegment>,
    residences: List<Residence> = emptyList(),
    onChange: (List<AccessType>, AccessScope, List<AccessSegment>) -> Unit
) {
    val sortedResidences = residences.sortedWith { a, b -> compareHouseNumbers(a.number, b.number) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            text = "Selecione um ou mais tipos de acesso permitidos na rua:",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AccessType.entries.forEach { item ->
                val active = accessTypes.contains(item)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(84.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (active) Amber400
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                        .border(
                            width = 2.dp,
                            color = if (active) Slate950 else MaterialTheme.colorScheme.outline,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            val nextTypes = if (active) accessTypes - item else accessTypes + item
                            onChange(nextTypes, accessScope, accessSegments)
                        }
                        .padding(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = item.emoji, fontSize = 22.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = item.label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center,
                        lineHeight = 14.sp,
                        color = if (active) Slate950 else MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (accessTypes.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Este acesso se aplica a toda a rua ou em partes?",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            AccessScope.TODA_RUA to "Toda a rua",
                            AccessScope.EM_PARTES to "Em partes da rua"
                        ).forEach { (scopeOpt, label) ->
                            val selected = accessScope == scopeOpt
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surface
                                    )
                                    .border(
                                        2.dp,
                                        if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        if (scopeOpt == AccessScope.EM_PARTES && accessSegments.isEmpty()) {
                                            val initialSeg = AccessSegment(
                                                id = createId(),
                                                accessTypes = listOf(accessTypes.firstOrNull() ?: AccessType.PEDESTRE),
                                                conditionType = AccessSegmentCondition.A_PARTIR_NUMERO
                                            )
                                            onChange(accessTypes, scopeOpt, listOf(initialSeg))
                                        } else {
                                            onChange(accessTypes, scopeOpt, accessSegments)
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    if (accessScope == AccessScope.EM_PARTES) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Trechos de acesso (${accessSegments.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f)
                            )
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Amber500)
                                    .clickable {
                                        val newSeg = AccessSegment(
                                            id = createId(),
                                            accessTypes = listOf(accessTypes.firstOrNull() ?: AccessType.PEDESTRE),
                                            conditionType = AccessSegmentCondition.A_PARTIR_NUMERO
                                        )
                                        onChange(accessTypes, accessScope, accessSegments + newSeg)
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Add,
                                    contentDescription = null,
                                    tint = Slate950,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Trecho",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Slate950,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        accessSegments.forEachIndexed { index, seg ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(14.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Trecho ${index + 1}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (accessSegments.size > 1) {
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .clickable {
                                                        onChange(
                                                            accessTypes,
                                                            accessScope,
                                                            accessSegments.filterNot { it.id == seg.id }
                                                        )
                                                    }
                                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Delete,
                                                    contentDescription = "Remover trecho",
                                                    tint = Red700,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = "Remover",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Red700
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Acesso neste trecho:",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AccessType.entries.forEach { item ->
                                            val selected = seg.accessTypes.contains(item)
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (selected) Amber400
                                                        else MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                                    .border(
                                                        1.dp,
                                                        if (selected) Slate950 else MaterialTheme.colorScheme.outline,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                    .clickable {
                                                        val next = if (selected) seg.accessTypes - item else seg.accessTypes + item
                                                        if (next.isNotEmpty()) {
                                                            onChange(
                                                                accessTypes,
                                                                accessScope,
                                                                accessSegments.map {
                                                                    if (it.id == seg.id) it.copy(accessTypes = next) else it
                                                                }
                                                            )
                                                        }
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = "${item.emoji} ${item.shortLabel}",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) Slate950 else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = "Onde começa ou termina:",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AccessSegmentCondition.entries.forEach { cond ->
                                            val selected = seg.conditionType == cond
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(
                                                        if (selected) MaterialTheme.colorScheme.primary
                                                        else MaterialTheme.colorScheme.surfaceVariant
                                                    )
                                                    .clickable {
                                                        onChange(
                                                            accessTypes,
                                                            accessScope,
                                                            accessSegments.map {
                                                                if (it.id == seg.id) it.copy(conditionType = cond) else it
                                                            }
                                                        )
                                                    }
                                                    .padding(horizontal = 10.dp, vertical = 7.dp)
                                            ) {
                                                Text(
                                                    text = cond.label,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                                    else MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }

                                    if (seg.conditionType == AccessSegmentCondition.DESCRICAO) {
                                        OutlinedTextField(
                                            value = seg.description ?: "",
                                            onValueChange = { valStr ->
                                                onChange(
                                                    accessTypes,
                                                    accessScope,
                                                    accessSegments.map {
                                                        if (it.id == seg.id) it.copy(description = valStr) else it
                                                    }
                                                )
                                            },
                                            label = { Text("Descrição do trecho") },
                                            placeholder = { Text("Ex.: A partir da metade da rua") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            ACCESS_DESCRIPTION_PRESETS.forEach { preset ->
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                                        .clickable {
                                                            onChange(
                                                                accessTypes,
                                                                accessScope,
                                                                accessSegments.map {
                                                                    if (it.id == seg.id) it.copy(description = preset) else it
                                                                }
                                                            )
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                                ) {
                                                    Text(
                                                        text = preset,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        OutlinedTextField(
                                            value = seg.referenceNumber ?: "",
                                            onValueChange = { valStr ->
                                                onChange(
                                                    accessTypes,
                                                    accessScope,
                                                    accessSegments.map {
                                                        if (it.id == seg.id) it.copy(referenceNumber = valStr) else it
                                                    }
                                                )
                                            },
                                            label = { Text("Número de referência") },
                                            placeholder = { Text("Ex.: 318") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                        if (sortedResidences.isNotEmpty()) {
                                            Row(
                                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                sortedResidences.forEach { res ->
                                                    Box(
                                                        modifier = Modifier
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .background(MaterialTheme.colorScheme.surfaceVariant)
                                                            .border(
                                                                1.dp,
                                                                MaterialTheme.colorScheme.outline,
                                                                RoundedCornerShape(8.dp)
                                                            )
                                                            .clickable {
                                                                onChange(
                                                                    accessTypes,
                                                                    accessScope,
                                                                    accessSegments.map {
                                                                        if (it.id == seg.id) it.copy(referenceNumber = res.number) else it
                                                                    }
                                                                )
                                                            }
                                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                                    ) {
                                                        Text(
                                                            text = "Nº ${res.number}",
                                                            fontSize = 11.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onSurface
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
                }
            }
        }
    }
}
