package com.souzarte.maparua.util

import com.souzarte.maparua.model.PositionType
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.model.ResidenceSortOrder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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
    fun sortResidences_supportsAllFiveModes() {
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
        assertEquals(
            listOf("99", "25", "125"),
            sortResidences(registered, ResidenceSortOrder.MANUAL).map { it.number }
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
    fun directionalOrdersUseStreetPositionAndManualOrderIsIndependent() {
        val reordered = listOf(
            res("r1", "99", "2026-01-01T10:00:00Z", displayOrder = 1, position = PositionType.BAIXA),
            res("r2", "100", "2026-01-01T10:01:00Z", displayOrder = 0, position = PositionType.ALTA),
            res("r3", "50", "2026-01-01T10:02:00Z", displayOrder = 2, position = PositionType.MEIO)
        )

        assertEquals(
            listOf("99", "50", "100"),
            sortResidences(reordered, ResidenceSortOrder.BAIXO_PARA_CIMA).map { it.number }
        )
        assertEquals(
            listOf("100", "50", "99"),
            sortResidences(reordered, ResidenceSortOrder.CIMA_PARA_BAIXO).map { it.number }
        )
        assertEquals(
            listOf("100", "99", "50"),
            sortResidences(reordered, ResidenceSortOrder.MANUAL).map { it.number }
        )
    }

    @Test
    fun computeDragSwap_compensatesForVaryingCardHeightsAndPreventsStaleDoubleSwap() {
        // Card r1 (height 400) above card r2 (height 150) with 20px gap
        val slots = listOf(
            DragSlot(id = "r1", listIndex = 4, offset = 100, size = 400),
            DragSlot(id = "r2", listIndex = 5, offset = 520, size = 150)
        )
        // r2 midpoint = 520 + 75 = 595. Dragging r1 down by 310 -> centerY = 100 + 310 + 200 = 610 > 595
        val swapDown = computeDragSwap(
            draggedId = "r1",
            currentOrderIds = listOf("r1", "r2"),
            visibleSlots = slots,
            draggingOffsetY = 310f
        )
        assertNotNull(swapDown)
        assertEquals(0, swapDown?.fromIndex)
        assertEquals(1, swapDown?.toIndex)
        // After swap, r2 is at [100..250], r1 will be at [520 + 150 - 400 = 270..670] -> delta = 100 - 270 = -170
        assertEquals(-170f, swapDown?.offsetDelta ?: 0f, 0.01f)

        // While layoutInfo is still stale (slots still [r1, r2], currentOrderIds already [r2, r1]), must return null
        val staleCheck = computeDragSwap(
            draggedId = "r1",
            currentOrderIds = listOf("r2", "r1"),
            visibleSlots = slots,
            draggingOffsetY = 140f
        )
        assertNull(staleCheck)

        // After layout catches up: r2 [100..250], r1 [270..670]. Dragging r1 back up by -310 -> centerY = 270 - 310 + 200 = 160 < 175
        val updatedSlots = listOf(
            DragSlot(id = "r2", listIndex = 4, offset = 100, size = 150),
            DragSlot(id = "r1", listIndex = 5, offset = 270, size = 400)
        )
        val swapUp = computeDragSwap(
            draggedId = "r1",
            currentOrderIds = listOf("r2", "r1"),
            visibleSlots = updatedSlots,
            draggingOffsetY = -310f
        )
        assertNotNull(swapUp)
        assertEquals(1, swapUp?.fromIndex)
        assertEquals(0, swapUp?.toIndex)
        // r1 lands at r2's top offset 100 -> delta = 270 - 100 = +170
        assertEquals(170f, swapUp?.offsetDelta ?: 0f, 0.01f)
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
