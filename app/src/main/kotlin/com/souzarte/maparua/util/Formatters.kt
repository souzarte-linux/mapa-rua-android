package com.souzarte.maparua.util

import com.souzarte.maparua.model.AccessSegment
import com.souzarte.maparua.model.AccessSegmentCondition
import com.souzarte.maparua.model.PositionType
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.model.ResidenceSortOrder
import com.souzarte.maparua.model.RoadType
import com.souzarte.maparua.model.Street
import java.net.URLEncoder
import java.text.Normalizer
import java.time.Instant
import java.util.UUID

data class BrazilianState(val uf: String, val name: String)

val BRAZILIAN_STATES = listOf(
    BrazilianState("AC", "Acre"),
    BrazilianState("AL", "Alagoas"),
    BrazilianState("AP", "Amapá"),
    BrazilianState("AM", "Amazonas"),
    BrazilianState("BA", "Bahia"),
    BrazilianState("CE", "Ceará"),
    BrazilianState("DF", "Distrito Federal"),
    BrazilianState("ES", "Espírito Santo"),
    BrazilianState("GO", "Goiás"),
    BrazilianState("MA", "Maranhão"),
    BrazilianState("MT", "Mato Grosso"),
    BrazilianState("MS", "Mato Grosso do Sul"),
    BrazilianState("MG", "Minas Gerais"),
    BrazilianState("PA", "Pará"),
    BrazilianState("PB", "Paraíba"),
    BrazilianState("PR", "Paraná"),
    BrazilianState("PE", "Pernambuco"),
    BrazilianState("PI", "Piauí"),
    BrazilianState("RJ", "Rio de Janeiro"),
    BrazilianState("RN", "Rio Grande do Norte"),
    BrazilianState("RS", "Rio Grande do Sul"),
    BrazilianState("RO", "Rondônia"),
    BrazilianState("RR", "Roraima"),
    BrazilianState("SC", "Santa Catarina"),
    BrazilianState("SP", "São Paulo"),
    BrazilianState("SE", "Sergipe"),
    BrazilianState("TO", "Tocantins")
)

val ACCESS_DESCRIPTION_PRESETS = listOf(
    "A partir da metade da rua",
    "Somente no início da rua",
    "Somente no final da rua",
    "Trecho estreito / sem saída"
)

val FLOOR_PRESETS = listOf("Térreo", "1º andar", "2º andar", "Fundos", "Sobreloja", "Casa B")

fun createId(): String = UUID.randomUUID().toString()

fun nowIso(): String = Instant.now().toString()

fun onlyDigits(value: String): String = value.filter { it.isDigit() }

fun formatCep(value: String): String {
    val digits = onlyDigits(value).take(8)
    return if (digits.length <= 5) digits else "${digits.substring(0, 5)}-${digits.substring(5)}"
}

data class MaskedInputResult(val text: String, val cursor: Int)

/**
 * Formats a CEP string while preserving the logical cursor position based on
 * how many digits appeared before the cursor in the unformatted input.
 */
fun formatCepWithCursor(text: String, cursor: Int): MaskedInputResult {
    val formatted = formatCep(text)
    if (formatted == text) {
        return MaskedInputResult(text, cursor.coerceIn(0, text.length))
    }
    val clampedCursor = cursor.coerceIn(0, text.length)
    val digitsBeforeCursor = text.substring(0, clampedCursor).count { it.isDigit() }
    return MaskedInputResult(formatted, cursorPositionAfterDigits(formatted, digitsBeforeCursor))
}

fun isLikelyCepInput(value: String): Boolean {
    val trimmed = value.trim()
    if (trimmed.isEmpty()) return false
    return trimmed.all { it.isDigit() || it == '-' }
}

fun applySmartSearchMask(value: String): String {
    if (value.isEmpty()) return ""
    return if (isLikelyCepInput(value)) formatCep(value) else value
}

/**
 * Applies smart CEP masking for search inputs while preserving cursor position.
 */
fun applySmartSearchMaskWithCursor(text: String, cursor: Int): MaskedInputResult {
    if (text.isEmpty() || !isLikelyCepInput(text)) {
        return MaskedInputResult(text, cursor.coerceIn(0, text.length))
    }
    return formatCepWithCursor(text, cursor)
}

private fun cursorPositionAfterDigits(formatted: String, targetDigits: Int): Int {
    if (targetDigits <= 0) return 0
    var count = 0
    for (i in formatted.indices) {
        if (formatted[i].isDigit()) {
            count++
            if (count == targetDigits) {
                return i + 1
            }
        }
    }
    return formatted.length
}

fun formatPhone(value: String): String {
    val digits = onlyDigits(value).take(11)
    return when {
        digits.isEmpty() -> ""
        digits.length <= 2 -> "($digits"
        digits.length <= 6 -> "(${digits.substring(0, 2)}) ${digits.substring(2)}"
        digits.length <= 10 -> "(${digits.substring(0, 2)}) ${digits.substring(2, 6)}-${digits.substring(6)}"
        else -> "(${digits.substring(0, 2)}) ${digits.substring(2, 7)}-${digits.substring(7)}"
    }
}

fun buildTelUri(phone: String): String = "tel:${onlyDigits(phone)}"

fun buildWhatsAppUri(phone: String, streetName: String? = null, houseNumber: String? = null): String {
    val digits = onlyDigits(phone)
    val fullNumber = if (digits.startsWith("55") && digits.length >= 12) digits else "55$digits"
    return if (!streetName.isNullOrBlank() && !houseNumber.isNullOrBlank()) {
        val text = URLEncoder.encode(
            "Olá! Estou fazendo uma entrega no endereço $streetName, nº $houseNumber.",
            "UTF-8"
        )
        "https://wa.me/$fullNumber?text=$text"
    } else {
        "https://wa.me/$fullNumber"
    }
}

fun getPositionLabel(position: PositionType, roadType: RoadType): String {
    val isSteep = roadType == RoadType.LADEIRA || roadType == RoadType.ESCADA
    return when (position) {
        PositionType.BAIXA -> if (isSteep) "Embaixo" else "Parte baixa"
        PositionType.MEIO -> if (isSteep) "No meio" else "Meio"
        PositionType.ALTA -> if (isSteep) "Em cima" else "Parte alta"
    }
}

data class PositionOption(val value: PositionType, val label: String, val shortArrow: String)

fun getPositionOptions(roadType: RoadType): List<PositionOption> {
    val isSteep = roadType == RoadType.LADEIRA || roadType == RoadType.ESCADA
    return listOf(
        PositionOption(PositionType.BAIXA, if (isSteep) "Embaixo" else "Parte baixa", "↓"),
        PositionOption(PositionType.MEIO, if (isSteep) "No meio" else "Meio", "↔"),
        PositionOption(PositionType.ALTA, if (isSteep) "Em cima" else "Parte alta", "↑")
    )
}

fun parseHouseNumberValue(num: String): Int {
    val match = Regex("\\d+").find(num.trim())
    return match?.value?.toIntOrNull() ?: Int.MAX_VALUE
}

fun compareHouseNumbers(a: String, b: String): Int {
    val na = parseHouseNumberValue(a)
    val nb = parseHouseNumberValue(b)
    if (na != nb) return na - nb
    return a.compareTo(b, ignoreCase = true)
}

fun formatAnomalySummary(residence: Residence): String {
    if (!residence.hasAnomaly || residence.anomalyUnits.isEmpty()) return ""
    return residence.anomalyUnits
        .filter { it.label.isNotBlank() || it.number.isNotBlank() }
        .joinToString(" | ") { u ->
            "${u.label.trim().ifEmpty { "Unidade" }}: ${u.number.trim().ifEmpty { "?" }}"
        }
}

fun formatAccessSegmentCondition(segment: AccessSegment): String {
    return when (segment.conditionType) {
        AccessSegmentCondition.A_PARTIR_NUMERO -> {
            val num = segment.referenceNumber?.trim()
            if (!num.isNullOrEmpty()) "A partir do nº $num" else "A partir de número não informado"
        }
        AccessSegmentCondition.ATE_NUMERO -> {
            val num = segment.referenceNumber?.trim()
            if (!num.isNullOrEmpty()) "Até o nº $num" else "Até número não informado"
        }
        AccessSegmentCondition.DESCRICAO -> {
            segment.description?.trim()?.ifEmpty { null } ?: "Trecho específico"
        }
    }
}

fun normalizeText(str: String): String {
    val decomposed = Normalizer.normalize(str, Normalizer.Form.NFD)
    return decomposed.replace(Regex("[\\p{InCombiningDiacriticalMarks}]"), "")
        .lowercase()
        .trim()
}

fun streetMatchesCep(street: Street, queryDigits: String): Boolean {
    if (queryDigits.isEmpty()) return false
    val p = onlyDigits(street.cepPrincipal)
    val s = street.cepSecundario?.let { onlyDigits(it) } ?: ""
    return p.contains(queryDigits) || (s.isNotEmpty() && s.contains(queryDigits))
}

fun streetExactCepMatch(street: Street, queryDigits: String): Boolean {
    if (queryDigits.length != 8) return false
    val p = onlyDigits(street.cepPrincipal)
    val s = street.cepSecundario?.let { onlyDigits(it) } ?: ""
    return p == queryDigits || (s.isNotEmpty() && s == queryDigits)
}

fun residenceMatchesNumber(residence: Residence, query: String): Boolean {
    val q = normalizeText(query)
    if (q.isEmpty()) return false
    if (normalizeText(residence.number) == q) return true
    if (residence.hasAnomaly) {
        return residence.anomalyUnits.any { normalizeText(it.number) == q }
    }
    return false
}

fun getEffectiveNumberRange(street: Street): String {
    val minExplicit = street.numberRangeMin?.trim()
    val maxExplicit = street.numberRangeMax?.trim()
    if (!minExplicit.isNullOrEmpty() && !maxExplicit.isNullOrEmpty()) {
        return "$minExplicit–$maxExplicit"
    }
    if (street.residences.isEmpty()) {
        return minExplicit?.let { "$it+" } ?: "Sem faixa"
    }
    val sorted = street.residences.sortedWith { a, b -> compareHouseNumbers(a.number, b.number) }
    val first = minExplicit?.ifEmpty { null } ?: sorted.first().number
    val last = maxExplicit?.ifEmpty { null } ?: sorted.last().number
    return if (first == last) first else "$first–$last"
}

data class NearestResidences(val lower: Residence?, val higher: Residence?)

fun findNearestResidences(street: Street, targetNum: String): NearestResidences {
    val target = parseHouseNumberValue(targetNum)
    if (target == Int.MAX_VALUE || street.residences.isEmpty()) {
        return NearestResidences(null, null)
    }
    val sorted = street.residences.sortedWith { a, b -> compareHouseNumbers(a.number, b.number) }
    var lower: Residence? = null
    var higher: Residence? = null
    for (r in sorted) {
        val v = parseHouseNumberValue(r.number)
        if (v < target) lower = r
        if (v > target && higher == null) higher = r
    }
    return NearestResidences(lower, higher)
}

/**
 * Sorts a street's residences according to the selected [ResidenceSortOrder].
 *
 * - [ResidenceSortOrder.CRESCENTE] / [ResidenceSortOrder.DECRESCENTE]: numeric order by house number.
 * - [ResidenceSortOrder.BAIXO_PARA_CIMA] / [ResidenceSortOrder.CIMA_PARA_BAIXO]:
 *   if the street has any custom `displayOrder`, respects `applyResidenceOrder` (and its reverse)
 *   so manual drag-and-drop adjustments across any cards are preserved; otherwise groups by
 *   street position (`BAIXA` -> `MEIO` -> `ALTA` -> unpositioned) and registration sequence.
 */
fun sortResidences(
    residences: List<Residence>,
    sortOrder: ResidenceSortOrder
): List<Residence> = when (sortOrder) {
    ResidenceSortOrder.CRESCENTE ->
        residences.sortedWith { a, b -> compareHouseNumbers(a.number, b.number) }
    ResidenceSortOrder.DECRESCENTE ->
        residences.sortedWith { a, b -> compareHouseNumbers(a.number, b.number) }.reversed()
    ResidenceSortOrder.BAIXO_PARA_CIMA -> {
        if (residences.any { it.displayOrder != null }) {
            applyResidenceOrder(residences)
        } else {
            val rank = { pos: PositionType? ->
                when (pos) {
                    PositionType.BAIXA -> 0
                    PositionType.MEIO -> 1
                    PositionType.ALTA -> 2
                    null -> 3
                }
            }
            residences.sortedWith(
                compareBy<Residence> { rank(it.position) }
                    .thenBy { it.createdAt }
            )
        }
    }
    ResidenceSortOrder.CIMA_PARA_BAIXO -> {
        if (residences.any { it.displayOrder != null }) {
            applyResidenceOrder(residences).reversed()
        } else {
            val rank = { pos: PositionType? ->
                when (pos) {
                    PositionType.ALTA -> 0
                    PositionType.MEIO -> 1
                    PositionType.BAIXA -> 2
                    null -> 3
                }
            }
            residences.sortedBy { it.createdAt }.reversed().sortedBy { rank(it.position) }
        }
    }
}

/**
 * Orders residences deterministically by `displayOrder` (when set) and then by registration
 * timestamp (`createdAt`), so explicitly ordered items appear first and newly added items
 * appear at the end in registration order.
 */
fun applyResidenceOrder(residences: List<Residence>): List<Residence> {
    return residences.sortedWith(
        compareBy<Residence> { it.displayOrder ?: Int.MAX_VALUE }
            .thenBy { it.createdAt }
    )
}

data class DragSlot(
    val id: String,
    val listIndex: Int,
    val offset: Int,
    val size: Int
)

data class DragSwapResult(
    val fromIndex: Int,
    val toIndex: Int,
    val offsetDelta: Float
)

/**
 * Computes whether the dragged card has crossed a neighbor's midpoint and returns the
 * target swap indices together with the height-compensated visual offset adjustment.
 */
fun computeDragSwap(
    draggedId: String,
    currentOrderIds: List<String>,
    visibleSlots: List<DragSlot>,
    draggingOffsetY: Float
): DragSwapResult? {
    val visibleIdSet = visibleSlots.map { it.id }.toSet()
    val expectedOrder = currentOrderIds.filter { it in visibleIdSet }
    if (visibleSlots.map { it.id } != expectedOrder) return null

    val draggedSlot = visibleSlots.find { it.id == draggedId } ?: return null
    val fromIndex = currentOrderIds.indexOf(draggedId)
    if (fromIndex == -1) return null

    val draggedCenterY = draggedSlot.offset + draggingOffsetY + draggedSlot.size / 2f
    val targetSlot = visibleSlots.firstOrNull { slot ->
        slot.id != draggedId && (
            (draggingOffsetY > 0f && slot.listIndex > draggedSlot.listIndex &&
                draggedCenterY > slot.offset + slot.size / 2f) ||
            (draggingOffsetY < 0f && slot.listIndex < draggedSlot.listIndex &&
                draggedCenterY < slot.offset + slot.size / 2f)
        )
    } ?: return null

    val toIndex = currentOrderIds.indexOf(targetSlot.id)
    if (toIndex == -1 || toIndex == fromIndex) return null

    val newDraggedOffset = if (toIndex > fromIndex) {
        targetSlot.offset + targetSlot.size - draggedSlot.size
    } else {
        targetSlot.offset
    }
    val offsetDelta = (draggedSlot.offset - newDraggedOffset).toFloat()
    return DragSwapResult(fromIndex = fromIndex, toIndex = toIndex, offsetDelta = offsetDelta)
}
