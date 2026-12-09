package com.souzarte.maparua.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.souzarte.maparua.model.AccessScope
import com.souzarte.maparua.model.AppMode
import com.souzarte.maparua.model.NumberingDirection
import com.souzarte.maparua.model.PositionType
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.model.Street
import com.souzarte.maparua.ui.theme.Amber100
import com.souzarte.maparua.ui.theme.Amber400
import com.souzarte.maparua.ui.theme.Amber500
import com.souzarte.maparua.ui.theme.Amber800
import com.souzarte.maparua.ui.theme.Amber950
import com.souzarte.maparua.ui.theme.Emerald400
import com.souzarte.maparua.ui.theme.Emerald700
import com.souzarte.maparua.ui.theme.Emerald800
import com.souzarte.maparua.ui.theme.Slate950
import com.souzarte.maparua.util.buildTelUri
import com.souzarte.maparua.util.buildWhatsAppUri
import com.souzarte.maparua.util.findNearestResidences
import com.souzarte.maparua.util.formatAccessSegmentCondition
import com.souzarte.maparua.util.formatAnomalySummary
import com.souzarte.maparua.util.getEffectiveNumberRange
import com.souzarte.maparua.util.getPositionLabel

@Composable
fun PositionArrowIcon(position: PositionType, tint: Color, sizeDp: Int = 18) {
    val icon = when (position) {
        PositionType.BAIXA -> Icons.Default.ArrowDownward
        PositionType.ALTA -> Icons.Default.ArrowUpward
        PositionType.MEIO -> Icons.AutoMirrored.Filled.CompareArrows
    }
    Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(sizeDp.dp))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuickResultCard(
    street: Street,
    houseQuery: String,
    matchedResidence: Residence?,
    mode: AppMode,
    darkTheme: Boolean,
    onOpenStreet: (String) -> Unit,
    onOpenLegend: () -> Unit,
    onAddMissingResidence: (String, String) -> Unit
) {
    val context = LocalContext.current
    val borderColor = if (darkTheme) Amber400 else Slate950

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(2.dp, borderColor, RoundedCornerShape(24.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (matchedResidence == null) {
                val nearest = findNearestResidences(street, houseQuery)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Resultado rápido · Número ainda não cadastrado",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (darkTheme) Amber400 else Amber800
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = street.name,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${street.neighborhood} · ${street.city}/${street.state} · ${street.cepPrincipal}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            .clickable { onOpenLegend() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = street.roadType.emoji, fontSize = 28.sp)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Número buscado",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Nº $houseQuery",
                                fontSize = 22.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = (if (street.numberingDirection == NumberingDirection.BAIXA_ALTA)
                                "Baixa 🔽 → Alta 🔼" else "Alta 🔼 → Baixa 🔽") +
                                if (street.startReference.isNotBlank()) " · ${street.startReference}" else "",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Faixa da rua: ${getEffectiveNumberRange(street)}",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (nearest.lower != null || nearest.higher != null) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Referência de vizinhos já mapeados:",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    nearest.lower?.let { low ->
                                        val pos = low.position?.let { " (${getPositionLabel(it, street.roadType)})" } ?: ""
                                        Text(
                                            text = "Antes: Nº ${low.number}$pos",
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    nearest.higher?.let { high ->
                                        val pos = high.position?.let { " (${getPositionLabel(it, street.roadType)})" } ?: ""
                                        Text(
                                            text = "Depois: Nº ${high.number}$pos",
                                            fontSize = 12.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onOpenStreet(street.id) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("Ver rua", fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                    if (mode == AppMode.EDICAO) {
                        Button(
                            onClick = { onAddMissingResidence(street.id, houseQuery) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Amber500,
                                contentColor = Slate950
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Cadastrar nº $houseQuery", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            } else {
                val anomalySummary = formatAnomalySummary(matchedResidence)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Resultado rápido · Entrega direta",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (darkTheme) Emerald400 else Emerald800
                        )
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Nº ${matchedResidence.number}",
                                fontSize = 32.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            matchedResidence.position?.let { pos ->
                                val posColor = if (darkTheme) Amber400 else Amber800
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    PositionArrowIcon(pos, posColor, 18)
                                    Text(
                                        text = getPositionLabel(pos, street.roadType),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = posColor
                                    )
                                }
                            }
                        }
                        Text(
                            text = street.name,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${street.neighborhood} · ${street.cepPrincipal}" +
                                (street.cepSecundario?.let { " / $it" } ?: ""),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                            .clickable { onOpenLegend() },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(text = street.roadType.emoji, fontSize = 28.sp)
                        Icon(
                            Icons.Default.Info,
                            contentDescription = "Legenda",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                if (matchedResidence.hasAnomaly) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (darkTheme) Amber950 else Amber100,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(2.dp, Amber500, RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = if (darkTheme) Amber400 else Amber800,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "⚠️ Atenção: anomalia de numeração",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (darkTheme) Amber100 else Slate950
                                )
                            }
                            if (anomalySummary.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = anomalySummary,
                                    fontSize = 15.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (darkTheme) Amber100 else Slate950
                                )
                            }
                        }
                    }
                }

                if (!matchedResidence.characteristic.isNullOrBlank() ||
                    !matchedResidence.reference.isNullOrBlank() ||
                    !matchedResidence.clientName.isNullOrBlank() ||
                    !matchedResidence.clientPhone.isNullOrBlank()
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            matchedResidence.characteristic?.takeIf { it.isNotBlank() }?.let { char ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(
                                        Icons.Default.Home,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Característica da casa",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = char,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            matchedResidence.reference?.takeIf { it.isNotBlank() }?.let { ref ->
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(
                                        Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "Ponto de referência / observação",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = ref,
                                            fontSize = 14.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                            if (!matchedResidence.clientName.isNullOrBlank() || !matchedResidence.clientPhone.isNullOrBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        matchedResidence.clientName?.takeIf { it.isNotBlank() }?.let {
                                            Text(
                                                text = it,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                        matchedResidence.clientPhone?.takeIf { it.isNotBlank() }?.let {
                                            Text(
                                                text = it,
                                                fontSize = 13.sp,
                                                fontFamily = FontFamily.Monospace,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Call / WhatsApp buttons
                matchedResidence.clientPhone?.takeIf { it.isNotBlank() }?.let { phone ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse(buildTelUri(phone)))
                                context.startActivity(intent)
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Ligar", fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                val uri = buildWhatsAppUri(phone, street.name, matchedResidence.number)
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(uri)))
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Emerald700,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" WhatsApp", fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Access types summary
                if (street.accessTypes.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        street.accessTypes.forEach { type ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "${type.emoji} ${type.shortLabel}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    if (street.accessScope == AccessScope.EM_PARTES && street.accessSegments.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            street.accessSegments.forEach { seg ->
                                Text(
                                    text = "• ${formatAccessSegmentCondition(seg)}: " +
                                        seg.accessTypes.joinToString(" · ") { "${it.emoji} ${it.shortLabel}" },
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Direction bar & Ver rua completa
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (street.numberingDirection == NumberingDirection.BAIXA_ALTA) "Baixa 🔽" else "Alta 🔼",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (street.numberingDirection == NumberingDirection.BAIXA_ALTA) "Alta 🔼" else "Baixa 🔽",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "Ver rua completa ›",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (darkTheme) Amber400 else Slate950,
                        modifier = Modifier.clickable { onOpenStreet(street.id) }
                    )
                }
            }
        }
    }
}
