package com.souzarte.maparua.util

import com.souzarte.maparua.model.PositionType
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.model.ResidenceSortOrder
import org.junit.Assert.assertEquals
import org.junit.Test

class ResidenceSortTest {

    private fun res(
        id: String,
        number: String,
        createdAt: String = "",
        displayOrder: Int? = null,
        position: PositionType? = null
    ) = Residence(
        id = id,
        number = number,
        position = position,
        createdAt = createdAt,
        displayOrder = displayOrder
    )

    @Test
    fun sortResidences_supportsAllFourModes() {
        val registered = listOf(
            res("r1", "99", "2026-01-01T10:00:00Z", position = PositionType.BAIXA),
            res("r2", "25", "2026-01-01T10:01:00Z", position = PositionType.BAIXA),
            res("r3", "125", "2026-01-01T10:02:00Z", position = PositionType.BAIXA)
        )

        assertEquals(
            listOf("25", "99", "125"),
            sortResidences(registered, ResidenceSortOrder.CRESCENTE).map { it.number }
        )
        assertEquals(
            listOf("125", "99", "25"),
            sortResidences(registered, ResidenceSortOrder.DECRESCENTE).map { it.number }
        )
        assertEquals(
            listOf("99", "25", "125"),
            sortResidences(registered, ResidenceSortOrder.BAIXO_PARA_CIMA).map { it.number }
        )
        assertEquals(
            listOf("125", "25", "99"),
            sortResidences(registered, ResidenceSortOrder.CIMA_PARA_BAIXO).map { it.number }
        )
    }

    @Test
    fun sortResidences_groupsByPositionThenRegistrationSequence() {
        // Registered out of physical section order: ALTA first, then MEIO, then BAIXA, then unpositioned
        val registered = listOf(
            res("r1", "100", "2026-01-01T10:00:00Z", position = PositionType.ALTA),
            res("r2", "50", "2026-01-01T10:01:00Z", position = PositionType.MEIO),
            res("r3", "99", "2026-01-01T10:02:00Z", position = PositionType.BAIXA),
            res("r4", "25", "2026-01-01T10:03:00Z", position = PositionType.BAIXA),
            res("r5", "125", "2026-01-01T10:04:00Z", position = PositionType.BAIXA),
            res("r6", "10", "2026-01-01T10:05:00Z", position = null)
        )

        assertEquals(
            listOf("99", "25", "125", "50", "100", "10"),
            sortResidences(registered, ResidenceSortOrder.BAIXO_PARA_CIMA).map { it.number }
        )
        assertEquals(
            listOf("100", "50", "125", "25", "99", "10"),
            sortResidences(registered, ResidenceSortOrder.CIMA_PARA_BAIXO).map { it.number }
        )
    }

    @Test
    fun sortResidences_respectsManualDisplayOrderAcrossPositions() {
        val reordered = listOf(
            res("r1", "99", "2026-01-01T10:00:00Z", displayOrder = 1, position = PositionType.BAIXA),
            res("r2", "100", "2026-01-01T10:01:00Z", displayOrder = 0, position = PositionType.ALTA),
            res("r3", "50", "2026-01-01T10:02:00Z", displayOrder = 2, position = PositionType.MEIO)
        )

        assertEquals(
            listOf("100", "99", "50"),
            sortResidences(reordered, ResidenceSortOrder.BAIXO_PARA_CIMA).map { it.number }
        )
        assertEquals(
            listOf("50", "99", "100"),
            sortResidences(reordered, ResidenceSortOrder.CIMA_PARA_BAIXO).map { it.number }
        )
    }

    @Test
    fun applyResidenceOrder_usesDisplayOrderThenCreatedAt() {
        val remote = listOf(
            res("r3", "125", "2026-01-01T10:02:00Z"),
            res("r1", "99", "2026-01-01T10:00:00Z"),
            res("r2", "25", "2026-01-01T10:01:00Z")
        )
        assertEquals(listOf("99", "25", "125"), applyResidenceOrder(remote).map { it.number })

        val reordered = listOf(
            res("r1", "99", "2026-01-01T10:00:00Z", displayOrder = 1),
            res("r2", "25", "2026-01-01T10:01:00Z", displayOrder = 2),
            res("r3", "125", "2026-01-01T10:02:00Z", displayOrder = 0)
        )
        assertEquals(listOf("125", "99", "25"), applyResidenceOrder(reordered).map { it.number })

        val withNew = reordered + res("r4", "10", "2026-01-01T10:05:00Z", displayOrder = null)
        assertEquals(listOf("125", "99", "25", "10"), applyResidenceOrder(withNew).map { it.number })
    }
}
