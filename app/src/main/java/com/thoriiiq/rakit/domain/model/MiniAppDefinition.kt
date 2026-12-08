package com.thoriiiq.rakit.domain.model

import java.math.BigDecimal
import java.time.LocalDate

const val CURRENT_MINI_APP_SCHEMA_VERSION = 1

data class MiniAppDefinition(
    val schemaVersion: Int,
    val id: String,
    val name: String,
    val tables: List<DataTableDefinition>,
    val display: List<DisplayComponent>,
    val flows: List<ActionFlow>,
)

data class DataTableDefinition(
    val id: String,
    val name: String,
    val columns: List<ColumnDefinition>,
)

data class ColumnDefinition(
    val id: String,
    val name: String,
    val type: ValueType,
    val required: Boolean = false,
)

enum class ValueType {
    TEXT,
    NUMBER,
    DATE,
    BOOLEAN,
    CHOICE,
}

sealed interface DataValue {
    val type: ValueType

    data class Text(val value: String) : DataValue {
        override val type = ValueType.TEXT
    }

    data class Number(val value: BigDecimal) : DataValue {
        override val type = ValueType.NUMBER
    }

    data class Date(val value: LocalDate) : DataValue {
        override val type = ValueType.DATE
    }

    data class Boolean(val value: kotlin.Boolean) : DataValue {
        override val type = ValueType.BOOLEAN
    }

    data class Choice(val value: String) : DataValue {
        override val type = ValueType.CHOICE
    }
}

sealed interface ValueExpression {
    data class Literal(val value: DataValue) : ValueExpression
    data class Variable(val name: String) : ValueExpression
    data object Today : ValueExpression
    data class Add(
        val left: ValueExpression,
        val right: ValueExpression,
    ) : ValueExpression

    data class Subtract(
        val left: ValueExpression,
        val right: ValueExpression,
    ) : ValueExpression

    data class DaysBetween(
        val start: ValueExpression,
        val end: ValueExpression,
    ) : ValueExpression

    data class CountRows(val tableId: String) : ValueExpression
    data class Sum(
        val tableId: String,
        val columnId: String,
    ) : ValueExpression

    data class Average(
        val tableId: String,
        val columnId: String,
    ) : ValueExpression
}

sealed interface Condition {
    data class Equals(
        val left: ValueExpression,
        val right: ValueExpression,
    ) : Condition

    data class GreaterThan(
        val left: ValueExpression,
        val right: ValueExpression,
    ) : Condition

    data class LessThan(
        val left: ValueExpression,
        val right: ValueExpression,
    ) : Condition

    data class And(val left: Condition, val right: Condition) : Condition
    data class Or(val left: Condition, val right: Condition) : Condition
    data class Not(val condition: Condition) : Condition
}

enum class FlowTrigger {
    BUTTON,
    SCHEDULE,
}

data class ActionFlow(
    val id: String,
    val name: String,
    val trigger: FlowTrigger,
    val blocks: List<ActionBlock>,
)

sealed interface ActionBlock {
    data class SetVariable(
        val name: String,
        val value: ValueExpression,
    ) : ActionBlock

    data class InsertRow(
        val tableId: String,
        val values: Map<String, ValueExpression>,
    ) : ActionBlock

    data class If(
        val condition: Condition,
        val thenBlocks: List<ActionBlock>,
        val elseBlocks: List<ActionBlock> = emptyList(),
    ) : ActionBlock
}

sealed interface DisplayComponent {
    val id: String

    data class Text(
        override val id: String,
        val value: ValueExpression,
    ) : DisplayComponent

    data class Metric(
        override val id: String,
        val label: String,
        val value: ValueExpression,
    ) : DisplayComponent

    data class TableRows(
        override val id: String,
        val tableId: String,
    ) : DisplayComponent
}
