package com.thoriiiq.rakit.domain.runtime

import com.thoriiiq.rakit.domain.model.ActionBlock
import com.thoriiiq.rakit.domain.model.ActionFlow
import com.thoriiiq.rakit.domain.model.ColumnDefinition
import com.thoriiiq.rakit.domain.model.Condition
import com.thoriiiq.rakit.domain.model.DataTableDefinition
import com.thoriiiq.rakit.domain.model.DataValue
import com.thoriiiq.rakit.domain.model.DisplayComponent
import com.thoriiiq.rakit.domain.model.FlowTrigger
import com.thoriiiq.rakit.domain.model.MiniAppDefinition
import com.thoriiiq.rakit.domain.model.ValueExpression
import com.thoriiiq.rakit.domain.model.ValueType
import java.math.BigDecimal
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniAppEngineTest {
    private val fixedClock = Clock.fixed(
        Instant.parse("2026-12-08T00:00:00Z"),
        ZoneOffset.UTC,
    )

    @Test
    fun executesGenericFlowAndReturnsStepTrace() {
        val definition = definition(
            blocks = listOf(
                ActionBlock.InsertRow(
                    tableId = "entries",
                    values = mapOf(
                        "date" to ValueExpression.Today,
                        "amount" to ValueExpression.Add(
                            number(12),
                            number(8),
                        ),
                    ),
                ),
                ActionBlock.SetVariable("entryCount", ValueExpression.CountRows("entries")),
                ActionBlock.SetVariable("total", ValueExpression.Sum("entries", "amount")),
                ActionBlock.If(
                    condition = Condition.GreaterThan(
                        ValueExpression.Variable("total"),
                        number(10),
                    ),
                    thenBlocks = listOf(
                        ActionBlock.SetVariable("average", ValueExpression.Average("entries", "amount")),
                    ),
                ),
            ),
        )

        val result = MiniAppEngine(clock = fixedClock).run(definition, "add-entry")

        assertTrue("Expected a successful run, got $result", result is MiniAppRunResult.Success)
        val success = result as MiniAppRunResult.Success
        assertEquals(1, success.state.rowsByTable.getValue("entries").size)
        assertEquals(
            DataValue.Date(LocalDate.of(2026, 12, 8)),
            success.state.rowsByTable.getValue("entries").single().getValue("date"),
        )
        assertEquals(DataValue.Number(BigDecimal("20")), success.state.variables["total"])
        assertEquals(DataValue.Number(BigDecimal("20.00000000")), success.state.variables["average"])
        assertEquals(5, success.steps.size)
        assertEquals("flows.add-entry[3].then[0]", success.steps.last().path)
    }

    @Test
    fun rejectsMismatchedColumnTypeBeforeExecuting() {
        val definition = definition(
            blocks = listOf(
                ActionBlock.InsertRow(
                    tableId = "entries",
                    values = mapOf(
                        "date" to ValueExpression.Today,
                        "amount" to ValueExpression.Literal(DataValue.Text("not a number")),
                    ),
                ),
            ),
        )

        val result = MiniAppEngine(clock = fixedClock).run(definition, "add-entry")

        assertTrue(result is MiniAppRunResult.Failure)
        val failure = result as MiniAppRunResult.Failure
        assertTrue(failure.error is MiniAppRuntimeError.InvalidDefinition)
        assertTrue(failure.state.rowsByTable.isEmpty())
    }

    @Test
    fun stopsExecutionWhenStepBudgetIsExceeded() {
        val definition = definition(
            blocks = listOf(
                ActionBlock.SetVariable("first", number(1)),
                ActionBlock.SetVariable("second", number(2)),
            ),
        )

        val result = MiniAppEngine(
            clock = fixedClock,
            limits = ExecutionLimits(maxSteps = 1),
        ).run(
            definition,
            "add-entry",
            initialState = MiniAppRuntimeState(
                variables = mapOf("kept" to DataValue.Text("value")),
            ),
        )

        assertTrue(result is MiniAppRunResult.Failure)
        val failure = result as MiniAppRunResult.Failure
        assertEquals(MiniAppRuntimeError.StepLimitExceeded, failure.error)
        assertEquals(1, failure.steps.size)
        assertEquals(mapOf("kept" to DataValue.Text("value")), failure.state.variables)
    }

    @Test
    fun dateDifferenceUsesInjectedClockAndSignedDayCount() {
        val definition = definition(
            blocks = listOf(
                ActionBlock.SetVariable(
                    "days",
                    ValueExpression.DaysBetween(
                        ValueExpression.Literal(DataValue.Date(LocalDate.of(2026, 12, 1))),
                        ValueExpression.Today,
                    ),
                ),
            ),
        )

        val result = MiniAppEngine(clock = fixedClock).run(definition, "add-entry")

        assertTrue(result is MiniAppRunResult.Success)
        assertEquals(
            DataValue.Number(BigDecimal("7")),
            (result as MiniAppRunResult.Success).state.variables["days"],
        )
    }

    @Test
    fun averageOfEmptyTableFailsExplicitly() {
        val definition = definition(
            blocks = listOf(
                ActionBlock.SetVariable("average", ValueExpression.Average("entries", "amount")),
            ),
        )

        val result = MiniAppEngine(clock = fixedClock).run(definition, "add-entry")

        assertTrue(result is MiniAppRunResult.Failure)
        val failure = result as MiniAppRunResult.Failure
        assertEquals(MiniAppRuntimeError.EmptyAverage("entries", "amount"), failure.error)
        assertTrue(failure.state.variables.isEmpty())
    }

    private fun definition(blocks: List<ActionBlock>) = MiniAppDefinition(
        schemaVersion = 1,
        id = "test-app",
        name = "Test app",
        tables = listOf(
            DataTableDefinition(
                id = "entries",
                name = "Entries",
                columns = listOf(
                    ColumnDefinition("date", "Date", ValueType.DATE, required = true),
                    ColumnDefinition("amount", "Amount", ValueType.NUMBER, required = true),
                    ColumnDefinition("note", "Note", ValueType.TEXT),
                ),
            ),
        ),
        display = listOf(
            DisplayComponent.Metric(
                id = "total",
                label = "Total",
                value = ValueExpression.Sum("entries", "amount"),
            ),
        ),
        flows = listOf(
            ActionFlow(
                id = "add-entry",
                name = "Add entry",
                trigger = FlowTrigger.BUTTON,
                blocks = blocks,
            ),
        ),
    )

    private fun number(value: Long) =
        ValueExpression.Literal(DataValue.Number(BigDecimal.valueOf(value)))
}
