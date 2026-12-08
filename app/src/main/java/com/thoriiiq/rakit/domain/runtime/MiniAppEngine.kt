package com.thoriiiq.rakit.domain.runtime

import com.thoriiiq.rakit.domain.model.ActionBlock
import com.thoriiiq.rakit.domain.model.Condition
import com.thoriiiq.rakit.domain.model.DataTableDefinition
import com.thoriiiq.rakit.domain.model.DataValue
import com.thoriiiq.rakit.domain.model.MiniAppDefinition
import com.thoriiiq.rakit.domain.model.MiniAppValidator
import com.thoriiiq.rakit.domain.model.ValidationIssue
import com.thoriiiq.rakit.domain.model.ValueExpression
import com.thoriiiq.rakit.domain.model.ValueType
import java.math.BigDecimal
import java.time.Clock
import java.time.temporal.ChronoUnit

data class MiniAppRuntimeState(
    val variables: Map<String, DataValue> = emptyMap(),
    val rowsByTable: Map<String, List<Map<String, DataValue>>> = emptyMap(),
)

data class ExecutionStep(
    val path: String,
    val output: DataValue,
)

data class ExecutionLimits(
    val maxSteps: Int = 1_000,
    val maxNestingDepth: Int = 8,
)

sealed interface MiniAppRunResult {
    data class Success(
        val state: MiniAppRuntimeState,
        val steps: List<ExecutionStep>,
    ) : MiniAppRunResult

    data class Failure(
        val error: MiniAppRuntimeError,
        val state: MiniAppRuntimeState,
        val steps: List<ExecutionStep>,
    ) : MiniAppRunResult
}

sealed interface MiniAppRuntimeError {
    data class InvalidDefinition(val issues: List<ValidationIssue>) : MiniAppRuntimeError
    data class FlowNotFound(val flowId: String) : MiniAppRuntimeError
    data class MissingVariable(val name: String) : MiniAppRuntimeError
    data class MissingTable(val tableId: String) : MiniAppRuntimeError
    data class MissingColumn(val tableId: String, val columnId: String) : MiniAppRuntimeError
    data class TypeMismatch(val expected: ValueType, val actual: ValueType) : MiniAppRuntimeError
    data class MissingRequiredValue(val tableId: String, val columnId: String) : MiniAppRuntimeError
    data class EmptyAverage(val tableId: String, val columnId: String) : MiniAppRuntimeError
    data object StepLimitExceeded : MiniAppRuntimeError
    data object NestingLimitExceeded : MiniAppRuntimeError
}

class MiniAppEngine(
    private val clock: Clock = Clock.systemDefaultZone(),
    private val limits: ExecutionLimits = ExecutionLimits(),
) {
    fun run(
        definition: MiniAppDefinition,
        flowId: String,
        initialState: MiniAppRuntimeState = MiniAppRuntimeState(),
    ): MiniAppRunResult {
        val issues = MiniAppValidator.validate(definition)
        if (issues.isNotEmpty()) {
            return MiniAppRunResult.Failure(
                MiniAppRuntimeError.InvalidDefinition(issues),
                initialState,
                emptyList(),
            )
        }
        val flow = definition.flows.firstOrNull { it.id == flowId }
            ?: return MiniAppRunResult.Failure(
                MiniAppRuntimeError.FlowNotFound(flowId),
                initialState,
                emptyList(),
            )
        val stateError = validateState(definition, initialState)
        if (stateError != null) {
            return MiniAppRunResult.Failure(stateError, initialState, emptyList())
        }
        if (limits.maxSteps <= 0) {
            return MiniAppRunResult.Failure(
                MiniAppRuntimeError.StepLimitExceeded,
                initialState,
                emptyList(),
            )
        }
        if (limits.maxNestingDepth < 0) {
            return MiniAppRunResult.Failure(
                MiniAppRuntimeError.NestingLimitExceeded,
                initialState,
                emptyList(),
            )
        }

        val execution = Execution(initialState, definition.tables)
        val error = execution.executeBlocks(flow.blocks, "flows.$flowId", depth = 0)
        return if (error == null) {
            MiniAppRunResult.Success(execution.state, execution.steps)
        } else {
            MiniAppRunResult.Failure(error, initialState, execution.steps)
        }
    }

    private fun validateState(
        definition: MiniAppDefinition,
        state: MiniAppRuntimeState,
    ): MiniAppRuntimeError? {
        val tables = definition.tables.associateBy { it.id }
        state.rowsByTable.forEach { (tableId, rows) ->
            val table = tables[tableId] ?: return MiniAppRuntimeError.MissingTable(tableId)
            val columns = table.columns.associateBy { it.id }
            rows.forEach { row ->
                row.forEach { (columnId, value) ->
                    val column = columns[columnId]
                        ?: return MiniAppRuntimeError.MissingColumn(tableId, columnId)
                    if (column.type != value.type) {
                        return MiniAppRuntimeError.TypeMismatch(column.type, value.type)
                    }
                }
                table.columns.firstOrNull { it.required && it.id !in row }?.let { column ->
                    return MiniAppRuntimeError.MissingRequiredValue(tableId, column.id)
                }
            }
        }
        return null
    }

    private inner class Execution(
        initialState: MiniAppRuntimeState,
        private val tables: List<DataTableDefinition>,
    ) {
        var state: MiniAppRuntimeState = initialState
            private set
        val steps = mutableListOf<ExecutionStep>()
        private var executedBlocks = 0
        private val tablesById = tables.associateBy { it.id }

        fun executeBlocks(
            blocks: List<ActionBlock>,
            path: String,
            depth: Int,
        ): MiniAppRuntimeError? {
            if (depth > limits.maxNestingDepth) {
                return MiniAppRuntimeError.NestingLimitExceeded
            }
            blocks.forEachIndexed { index, block ->
                executedBlocks += 1
                if (executedBlocks > limits.maxSteps) {
                    return MiniAppRuntimeError.StepLimitExceeded
                }
                val blockPath = "$path[$index]"
                when (block) {
                    is ActionBlock.SetVariable -> {
                        val value = evaluate(block.value)
                        if (value is Evaluation.Failure) return value.error
                        val resolved = (value as Evaluation.Success).value
                        state = state.copy(variables = state.variables + (block.name to resolved))
                        steps += ExecutionStep(blockPath, resolved)
                    }
                    is ActionBlock.InsertRow -> {
                        val table = tablesById[block.tableId]
                            ?: return MiniAppRuntimeError.MissingTable(block.tableId)
                        val row = mutableMapOf<String, DataValue>()
                        block.values.forEach { (columnId, expression) ->
                            val column = table.columns.firstOrNull { it.id == columnId }
                                ?: return MiniAppRuntimeError.MissingColumn(table.id, columnId)
                            val result = evaluate(expression)
                            if (result is Evaluation.Failure) return result.error
                            val value = (result as Evaluation.Success).value
                            if (value.type != column.type) {
                                return MiniAppRuntimeError.TypeMismatch(column.type, value.type)
                            }
                            row[columnId] = value
                        }
                        table.columns.firstOrNull { it.required && it.id !in row }?.let { column ->
                            return MiniAppRuntimeError.MissingRequiredValue(table.id, column.id)
                        }
                        val rows = state.rowsByTable[table.id].orEmpty()
                        state = state.copy(rowsByTable = state.rowsByTable + (table.id to (rows + row)))
                        steps += ExecutionStep(
                            blockPath,
                            DataValue.Number(BigDecimal.valueOf(rows.size.toLong() + 1)),
                        )
                    }
                    is ActionBlock.If -> {
                        val result = evaluate(block.condition)
                        if (result is Evaluation.Failure) return result.error
                        val condition = (result as Evaluation.Success).value
                        steps += ExecutionStep(blockPath, DataValue.Boolean(condition))
                        val branch = if (condition) block.thenBlocks else block.elseBlocks
                        val branchName = if (condition) "then" else "else"
                        executeBlocks(branch, "$blockPath.$branchName", depth + 1)?.let { return it }
                    }
                }
            }
            return null
        }

        private fun evaluate(expression: ValueExpression): Evaluation<DataValue> {
            return when (expression) {
                is ValueExpression.Literal -> Evaluation.Success(expression.value)
                is ValueExpression.Variable -> state.variables[expression.name]
                    ?.let { Evaluation.Success(it) }
                    ?: Evaluation.Failure(MiniAppRuntimeError.MissingVariable(expression.name))
                ValueExpression.Today -> Evaluation.Success(DataValue.Date(java.time.LocalDate.now(clock)))
                is ValueExpression.Add -> evaluateNumberPair(expression.left, expression.right) { left, right ->
                    left.add(right)
                }
                is ValueExpression.Subtract -> evaluateNumberPair(expression.left, expression.right) { left, right ->
                    left.subtract(right)
                }
                is ValueExpression.DaysBetween -> {
                    val startResult = evaluate(expression.start)
                    if (startResult is Evaluation.Failure) return startResult
                    val start = (startResult as Evaluation.Success).value
                    if (start !is DataValue.Date) {
                        return Evaluation.Failure(MiniAppRuntimeError.TypeMismatch(ValueType.DATE, start.type))
                    }
                    val endResult = evaluate(expression.end)
                    if (endResult is Evaluation.Failure) return endResult
                    val end = (endResult as Evaluation.Success).value
                    if (end !is DataValue.Date) {
                        return Evaluation.Failure(MiniAppRuntimeError.TypeMismatch(ValueType.DATE, end.type))
                    }
                    Evaluation.Success(
                        DataValue.Number(
                            BigDecimal.valueOf(ChronoUnit.DAYS.between(start.value, end.value)),
                        ),
                    )
                }
                is ValueExpression.CountRows -> {
                    if (expression.tableId !in tablesById) {
                        Evaluation.Failure(MiniAppRuntimeError.MissingTable(expression.tableId))
                    } else {
                        Evaluation.Success(
                            DataValue.Number(
                                BigDecimal.valueOf(state.rowsByTable[expression.tableId].orEmpty().size.toLong()),
                            ),
                        )
                    }
                }
                is ValueExpression.Sum -> aggregate(expression.tableId, expression.columnId, average = false)
                is ValueExpression.Average -> aggregate(expression.tableId, expression.columnId, average = true)
            }
        }

        private fun evaluate(condition: Condition): Evaluation<kotlin.Boolean> {
            return when (condition) {
                is Condition.Equals -> {
                    val leftResult = evaluate(condition.left)
                    if (leftResult is Evaluation.Failure) return leftResult
                    val rightResult = evaluate(condition.right)
                    if (rightResult is Evaluation.Failure) return rightResult
                    Evaluation.Success(
                        valuesEqual(
                            (leftResult as Evaluation.Success).value,
                            (rightResult as Evaluation.Success).value,
                        ),
                    )
                }
                is Condition.GreaterThan -> compareNumbers(condition.left, condition.right) { comparison ->
                    comparison > 0
                }
                is Condition.LessThan -> compareNumbers(condition.left, condition.right) { comparison ->
                    comparison < 0
                }
                is Condition.And -> {
                    val left = evaluate(condition.left)
                    if (left is Evaluation.Failure) return left
                    if (!(left as Evaluation.Success).value) {
                        Evaluation.Success(false)
                    } else {
                        evaluate(condition.right)
                    }
                }
                is Condition.Or -> {
                    val left = evaluate(condition.left)
                    if (left is Evaluation.Failure) return left
                    if ((left as Evaluation.Success).value) {
                        Evaluation.Success(true)
                    } else {
                        evaluate(condition.right)
                    }
                }
                is Condition.Not -> {
                    val result = evaluate(condition.condition)
                    if (result is Evaluation.Failure) result else Evaluation.Success(!(result as Evaluation.Success).value)
                }
            }
        }

        private fun evaluateNumberPair(
            leftExpression: ValueExpression,
            rightExpression: ValueExpression,
            operation: (BigDecimal, BigDecimal) -> BigDecimal,
        ): Evaluation<DataValue> {
            val left = evaluate(leftExpression)
            if (left is Evaluation.Failure) return left
            val leftValue = (left as Evaluation.Success).value
            if (leftValue !is DataValue.Number) {
                return Evaluation.Failure(MiniAppRuntimeError.TypeMismatch(ValueType.NUMBER, leftValue.type))
            }
            val right = evaluate(rightExpression)
            if (right is Evaluation.Failure) return right
            val rightValue = (right as Evaluation.Success).value
            if (rightValue !is DataValue.Number) {
                return Evaluation.Failure(MiniAppRuntimeError.TypeMismatch(ValueType.NUMBER, rightValue.type))
            }
            return Evaluation.Success(DataValue.Number(operation(leftValue.value, rightValue.value)))
        }

        private fun compareNumbers(
            leftExpression: ValueExpression,
            rightExpression: ValueExpression,
            comparison: (Int) -> kotlin.Boolean,
        ): Evaluation<kotlin.Boolean> {
            val left = evaluate(leftExpression)
            if (left is Evaluation.Failure) return left
            val leftValue = (left as Evaluation.Success).value
            if (leftValue !is DataValue.Number) {
                return Evaluation.Failure(MiniAppRuntimeError.TypeMismatch(ValueType.NUMBER, leftValue.type))
            }
            val right = evaluate(rightExpression)
            if (right is Evaluation.Failure) return right
            val rightValue = (right as Evaluation.Success).value
            if (rightValue !is DataValue.Number) {
                return Evaluation.Failure(MiniAppRuntimeError.TypeMismatch(ValueType.NUMBER, rightValue.type))
            }
            return Evaluation.Success(comparison(leftValue.value.compareTo(rightValue.value)))
        }

        private fun aggregate(
            tableId: String,
            columnId: String,
            average: kotlin.Boolean,
        ): Evaluation<DataValue> {
            val table = tablesById[tableId]
                ?: return Evaluation.Failure(MiniAppRuntimeError.MissingTable(tableId))
            val column = table.columns.firstOrNull { it.id == columnId }
                ?: return Evaluation.Failure(MiniAppRuntimeError.MissingColumn(tableId, columnId))
            if (column.type != ValueType.NUMBER) {
                return Evaluation.Failure(MiniAppRuntimeError.TypeMismatch(ValueType.NUMBER, column.type))
            }
            val values = state.rowsByTable[tableId].orEmpty().mapNotNull { row ->
                row[columnId] as? DataValue.Number
            }
            if (average && values.isEmpty()) {
                return Evaluation.Failure(MiniAppRuntimeError.EmptyAverage(tableId, columnId))
            }
            val total = values.fold(BigDecimal.ZERO) { result, value -> result.add(value.value) }
            val value = if (average) {
                total.divide(BigDecimal.valueOf(values.size.toLong()), 8, java.math.RoundingMode.HALF_UP)
            } else {
                total
            }
            return Evaluation.Success(DataValue.Number(value))
        }

        private fun valuesEqual(left: DataValue, right: DataValue): kotlin.Boolean =
            if (left is DataValue.Number && right is DataValue.Number) {
                left.value.compareTo(right.value) == 0
            } else {
                left == right
            }
    }

    private sealed interface Evaluation<out T> {
        data class Success<T>(val value: T) : Evaluation<T>
        data class Failure(val error: MiniAppRuntimeError) : Evaluation<Nothing>
    }
}
