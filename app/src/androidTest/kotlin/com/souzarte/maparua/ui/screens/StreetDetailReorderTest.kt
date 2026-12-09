package com.souzarte.maparua.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.souzarte.maparua.model.AccessType
import com.souzarte.maparua.model.AnomalyUnit
import com.souzarte.maparua.model.AppMode
import com.souzarte.maparua.model.PositionType
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.model.ResidenceSortOrder
import com.souzarte.maparua.model.RoadType
import com.souzarte.maparua.model.Street
import com.souzarte.maparua.ui.theme.MapaDeRuasTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class StreetDetailReorderTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleStreet(): Street = Street(
        id = "street-1",
        name = "Escadaria Teste",
        neighborhood = "Centro",
        city = "São Paulo",
        state = "SP",
        cepPrincipal = "01001-000",
        roadType = RoadType.ESCADA,
        accessTypes = listOf(AccessType.PEDESTRE),
        residences = listOf(
            // Tall card with anomaly + client + phone
            Residence(
                id = "r1",
                number = "99",
                position = PositionType.BAIXA,
                clientName = "Maria Silva",
                clientPhone = "11999998888",
                characteristic = "Portão azul",
                hasAnomaly = true,
                anomalyUnits = listOf(AnomalyUnit("a1", "Casa A", "99A")),
                createdAt = "2026-12-01T10:00:00Z"
            ),
            // Short quick-add card
            Residence(
                id = "r2",
                number = "25",
                position = PositionType.BAIXA,
                createdAt = "2026-12-01T10:01:00Z"
            ),
            // Medium card
            Residence(
                id = "r3",
                number = "125",
                position = PositionType.ALTA,
                characteristic = "Casa amarela no topo",
                createdAt = "2026-12-01T10:02:00Z"
            )
        )
    )

    @OptIn(ExperimentalTestApi::class)
    @Test
    fun editMode_dragSixDotsHandle_reordersAcrossVaryingHeightsAndPersists() {
        var streetState by mutableStateOf(sampleStreet())
        var committedOrder: List<String>? = null
        var resultingSortOrder: ResidenceSortOrder? = null

        composeRule.setContent {
            MapaDeRuasTheme(darkTheme = false) {
                StreetDetailScreen(
                    street = streetState,
                    mode = AppMode.EDICAO,
                    darkTheme = false,
                    onBack = {},
                    onOpenLegend = {},
                    onEditStreet = {},
                    onUpdateAccess = { _, _, _ -> },
                    onDeleteStreet = {},
                    onAddResidence = {},
                    onBatchAddResidences = {},
                    onEditResidence = {},
                    onDeleteResidence = {},
                    initialSortOrder = ResidenceSortOrder.CRESCENTE,
                    onSortOrderChange = { resultingSortOrder = it },
                    onReorderResidences = { orderedIds ->
                        committedOrder = orderedIds
                        val indexById = orderedIds.withIndex().associate { (i, id) -> id to i }
                        streetState = streetState.copy(
                            residences = streetState.residences
                                .map { it.copy(displayOrder = indexById[it.id]) }
                                .sortedBy { it.displayOrder ?: Int.MAX_VALUE }
                        )
                    }
                )
            }
        }

        // Scroll to the residence cards so r1, r2, r3 are visible
        composeRule.onNodeWithTag("residence_card_r2").performScrollTo()
        composeRule.onNodeWithTag("residence_card_r3").performScrollTo()
        composeRule.onNodeWithTag("residence_card_r1").performScrollTo()
        composeRule.onNodeWithTag("drag_handle_r1").assertIsDisplayed()

        val r1Bounds = composeRule.onNodeWithTag("residence_card_r1").fetchSemanticsNode().boundsInRoot
        val r3Bounds = composeRule.onNodeWithTag("residence_card_r3").fetchSemanticsNode().boundsInRoot
        val dragDistance = (r3Bounds.bottom - r1Bounds.center.y) + 60f

        // Drag immediately via the 6-dot handle (no long-press wait needed)
        composeRule.onNodeWithTag("drag_handle_r1").performTouchInput {
            down(center)
            val steps = 20
            val stepY = dragDistance / steps
            repeat(steps) {
                moveBy(Offset(0f, stepY), delayMillis = 16L)
            }
            up()
        }

        composeRule.waitForIdle()
        val committed = committedOrder
        assertNotNull("onReorderResidences should be called after 6-dot drag", committed)
        assertEquals("Dragging from numeric order should switch to manual order", ResidenceSortOrder.MANUAL, resultingSortOrder)
        assertTrue(
            "Expected r1 to move past r2, got $committed",
            committed!!.indexOf("r1") > committed.indexOf("r2")
        )

        // Verify persisted order remains stable after state update
        val r1After = composeRule.onNodeWithTag("residence_card_r1").fetchSemanticsNode().boundsInRoot
        val r2After = composeRule.onNodeWithTag("residence_card_r2").fetchSemanticsNode().boundsInRoot
        assertTrue("r1 should stay below r2 after reorder", r1After.top > r2After.top)
    }

    @Test
    fun editMode_longPressCardBody_reordersAndClickEditStillWorks() {
        var streetState by mutableStateOf(sampleStreet())
        var committedOrder: List<String>? = null
        var editedNumber: String? = null

        composeRule.setContent {
            MapaDeRuasTheme(darkTheme = false) {
                StreetDetailScreen(
                    street = streetState,
                    mode = AppMode.EDICAO,
                    darkTheme = false,
                    onBack = {},
                    onOpenLegend = {},
                    onEditStreet = {},
                    onUpdateAccess = { _, _, _ -> },
                    onDeleteStreet = {},
                    onAddResidence = {},
                    onBatchAddResidences = {},
                    onEditResidence = { editedNumber = it.number },
                    onDeleteResidence = {},
                    initialSortOrder = ResidenceSortOrder.BAIXO_PARA_CIMA,
                    onReorderResidences = { orderedIds ->
                        committedOrder = orderedIds
                        val indexById = orderedIds.withIndex().associate { (i, id) -> id to i }
                        streetState = streetState.copy(
                            residences = streetState.residences
                                .map { it.copy(displayOrder = indexById[it.id]) }
                                .sortedBy { it.displayOrder ?: Int.MAX_VALUE }
                        )
                    }
                )
            }
        }

        composeRule.onNodeWithTag("residence_card_r3").performScrollTo()
        composeRule.onNodeWithTag("residence_card_r1").performScrollTo()

        val r1Bounds = composeRule.onNodeWithTag("residence_card_r1").fetchSemanticsNode().boundsInRoot
        val r2Bounds = composeRule.onNodeWithTag("residence_card_r2").fetchSemanticsNode().boundsInRoot
        val dragDistance = (r2Bounds.center.y - r1Bounds.top) + 120f

        // Long-press near top text of r1 (not on phone/edit buttons) and drag down past r2
        composeRule.onNodeWithTag("residence_card_r1").performTouchInput {
            val startPoint = Offset(centerX, 30f)
            down(startPoint)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100L)
            val steps = 20
            val stepY = dragDistance / steps
            repeat(steps) {
                moveBy(Offset(0f, stepY), delayMillis = 16L)
            }
            up()
        }

        composeRule.waitForIdle()
        val committed = committedOrder
        assertNotNull("onReorderResidences should be called after long-press drag", committed)
        assertTrue(
            "Expected r1 to move past r2 after long-press drag, got $committed",
            committed!!.indexOf("r1") > committed.indexOf("r2")
        )

        // Verify clicking Editar still works normally
        composeRule.onNodeWithTag("residence_card_r2").performScrollTo()
        composeRule.onAllNodesWithText("Editar")[0].performClick()
        assertEquals("25", editedNumber)
        assertEquals("r2", committed.first())
    }
}
