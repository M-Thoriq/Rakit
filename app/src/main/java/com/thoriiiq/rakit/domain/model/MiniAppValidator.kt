package com.thoriiiq.rakit.domain.model

data class ValidationIssue(
    val path: String,
    val message: String,
)

object MiniAppValidator {
    fun validate(definition: MiniAppDefinition): List<ValidationIssue> {
        val issues = mutableListOf<ValidationIssue>()
        if (definition.schemaVersion != CURRENT_MINI_APP_SCHEMA_VERSION) {
            issues += ValidationIssue(
                "schemaVersion",
                "Unsupported mini-app schema version ${definition.schemaVersion}.",
            )
        }
        requireText(definition.id, "id", issues)
        requireText(definition.name, "name", issues)

        reportDuplicates(definition.tables.map { it.id }, "tables", issues)
        definition.tables.forEachIndexed { index, table ->
            val tablePath = "tables[$index]"
            requireText(table.id, "$tablePath.id", issues)
            requireText(table.name, "$tablePath.name", issues)
            reportDuplicates(table.columns.map { it.id }, "$tablePath.columns", issues)
            table.columns.forEachIndexed { columnIndex, column ->
                requireText(column.id, "$tablePath.columns[$columnIndex].id", issues)
                requireText(column.name, "$tablePath.columns[$columnIndex].name", issues)
            }
        }
        val tablesById = definition.tables.associateBy { it.id }

        reportDuplicates(definition.display.map { it.id }, "display", issues)
        definition.display.forEachIndexed { index, component ->
            val path = "display[$index]"
            requireText(component.id, "$path.id", issues)
            when (component) {
                is DisplayComponent.Text -> inferType(
                    component.value,
                    tablesById,
                    emptyMap(),
                    "$path.value",
                    issues,
                )
                is DisplayComponent.Metric -> {
                    requireText(component.label, "$path.label", issues)
                    inferType(component.value, tablesById, emptyMap(), "$path.value", issues)
                }
                is DisplayComponent.TableRows -> if (component.tableId !in tablesById) {
                    issues += ValidationIssue("$path.tableId", "Unknown table '${component.tableId}'.")
                }
            }
        }

        reportDuplicates(definition.flows.map { it.id }, "flows", issues)
        definition.flows.forEachIndexed { index, flow ->
            val path = "flows[$index]"
            requireText(flow.id, "$path.id", issues)
            requireText(flow.name, "$path.name", issues)
            validateBlocks(flow.blocks, tablesById, mutableMapOf(), "$path.blocks", issues)
        }
        return issues
    }

    private fun validateBlocks(
        blocks: List<ActionBlock>,
        tables: Map<String, DataTableDefinition>,
        variables: MutableMap<String, ValueType>,
        path: String,
        issues: MutableList<ValidationIssue>,
    ) {
        blocks.forEachIndexed { index, block ->
            val blockPath = "$path[$index]"
            when (block) {
                is ActionBlock.SetVariable -> {
                    requireText(block.name, "$blockPath.name", issues)
                    inferType(block.value, tables, variables, "$blockPath.value", issues)
                        ?.let { variables[block.name] = it }
                }
                is ActionBlock.InsertRow -> {
                    val table = tables[block.tableId]
                    if (table == null) {
                        issues += ValidationIssue(
                            "$blockPath.tableId",
                            "Unknown table '${block.tableId}'.",
                        )
                    } else {
                        val columnsById = table.columns.associateBy { it.id }
                        block.values.forEach { (columnId, expression) ->
                            val column = columnsById[columnId]
                            if (column == null) {
                                issues += ValidationIssue(
                                    "$blockPath.values.$columnId",
                                    "Unknown column '$columnId' in table '${table.id}'.",
                                )
                            } else {
                                val actualType = inferType(
                                    expression,
                                    tables,
                                    variables,
                                    "$blockPath.values.$columnId",
                                    issues,
                                )
                                if (actualType != null && actualType != column.type) {
                                    issues += ValidationIssue(
                                        "$blockPath.values.$columnId",
                                        "Expected ${column.type}, but expression produces $actualType.",
                                    )
                                }
                            }
                        }
                        table.columns.filter { it.required }.forEach { column ->
                            if (column.id !in block.values) {
                                issues += ValidationIssue(
                                    "$blockPath.values",
                                    "Required column '${column.id}' is missing.",
                                )
                            }
                        }
                    }
                }
                is ActionBlock.If -> {
                    validateCondition(block.condition, tables, variables, "$blockPath.condition", issues)
                    val before = variables.toMap()
                    val thenVariables = before.toMutableMap()
                    val elseVariables = before.toMutableMap()
                    validateBlocks(block.thenBlocks, tables, thenVariables, "$blockPath.then", issues)
                    validateBlocks(block.elseBlocks, tables, elseVariables, "$blockPath.else", issues)
                    variables.clear()
                    (thenVariables.keys intersect elseVariables.keys).forEach { name ->
                        if (thenVariables[name] == elseVariables[name]) {
                            variables[name] = thenVariables.getValue(name)
                        }
                    }
                }
            }
        }
    }

    private fun validateCondition(
        condition: Condition,
        tables: Map<String, DataTableDefinition>,
        variables: Map<String, ValueType>,
        path: String,
        issues: MutableList<ValidationIssue>,
    ) {
        when (condition) {
            is Condition.Equals -> {
                val left = inferType(condition.left, tables, variables, "$path.left", issues)
                val right = inferType(condition.right, tables, variables, "$path.right", issues)
                if (left != null && right != null && left != right) {
                    issues += ValidationIssue(path, "Compared values must have the same type.")
                }
            }
            is Condition.GreaterThan -> validateNumericComparison(
                condition.left,
                condition.right,
                tables,
                variables,
                path,
                issues,
            )
            is Condition.LessThan -> validateNumericComparison(
                condition.left,
                condition.right,
                tables,
                variables,
                path,
                issues,
            )
            is Condition.And -> {
                validateCondition(condition.left, tables, variables, "$path.left", issues)
                validateCondition(condition.right, tables, variables, "$path.right", issues)
            }
            is Condition.Or -> {
                validateCondition(condition.left, tables, variables, "$path.left", issues)
                validateCondition(condition.right, tables, variables, "$path.right", issues)
            }
            is Condition.Not -> validateCondition(
                condition.condition,
                tables,
                variables,
                "$path.condition",
                issues,
            )
        }
    }

    private fun validateNumericComparison(
        leftExpression: ValueExpression,
        rightExpression: ValueExpression,
        tables: Map<String, DataTableDefinition>,
        variables: Map<String, ValueType>,
        path: String,
        issues: MutableList<ValidationIssue>,
    ) {
        val left = inferType(leftExpression, tables, variables, "$path.left", issues)
        val right = inferType(rightExpression, tables, variables, "$path.right", issues)
        if (left != null && left != ValueType.NUMBER) {
            issues += ValidationIssue("$path.left", "Expected a number.")
        }
        if (right != null && right != ValueType.NUMBER) {
            issues += ValidationIssue("$path.right", "Expected a number.")
        }
    }

    private fun inferType(
        expression: ValueExpression,
        tables: Map<String, DataTableDefinition>,
        variables: Map<String, ValueType>,
        path: String,
        issues: MutableList<ValidationIssue>,
    ): ValueType? = when (expression) {
        is ValueExpression.Literal -> expression.value.type
        is ValueExpression.Variable -> variables[expression.name] ?: run {
            issues += ValidationIssue(path, "Variable '${expression.name}' is not defined.")
            null
        }
        ValueExpression.Today -> ValueType.DATE
        is ValueExpression.Add -> validateNumericExpressionPair(
            expression.left,
            expression.right,
            tables,
            variables,
            path,
            issues,
        )
        is ValueExpression.Subtract -> validateNumericExpressionPair(
            expression.left,
            expression.right,
            tables,
            variables,
            path,
            issues,
        )
        is ValueExpression.DaysBetween -> {
            val start = inferType(expression.start, tables, variables, "$path.start", issues)
            val end = inferType(expression.end, tables, variables, "$path.end", issues)
            if (start != null && start != ValueType.DATE) {
                issues += ValidationIssue("$path.start", "Expected a date.")
            }
            if (end != null && end != ValueType.DATE) {
                issues += ValidationIssue("$path.end", "Expected a date.")
            }
            if (start == ValueType.DATE && end == ValueType.DATE) ValueType.NUMBER else null
        }
        is ValueExpression.CountRows -> {
            if (expression.tableId !in tables) {
                issues += ValidationIssue(path, "Unknown table '${expression.tableId}'.")
                null
            } else {
                ValueType.NUMBER
            }
        }
        is ValueExpression.Sum -> aggregateType(
            expression.tableId,
            expression.columnId,
            tables,
            path,
            issues,
        )
        is ValueExpression.Average -> aggregateType(
            expression.tableId,
            expression.columnId,
            tables,
            path,
            issues,
        )
    }

    private fun validateNumericExpressionPair(
        leftExpression: ValueExpression,
        rightExpression: ValueExpression,
        tables: Map<String, DataTableDefinition>,
        variables: Map<String, ValueType>,
        path: String,
        issues: MutableList<ValidationIssue>,
    ): ValueType? {
        val leftType = inferType(leftExpression, tables, variables, "$path.left", issues)
        val rightType = inferType(rightExpression, tables, variables, "$path.right", issues)
        if (leftType != null && leftType != ValueType.NUMBER) {
            issues += ValidationIssue("$path.left", "Expected a number.")
        }
        if (rightType != null && rightType != ValueType.NUMBER) {
            issues += ValidationIssue("$path.right", "Expected a number.")
        }
        return if (leftType == ValueType.NUMBER && rightType == ValueType.NUMBER) {
            ValueType.NUMBER
        } else {
            null
        }
    }

    private fun aggregateType(
        tableId: String,
        columnId: String,
        tables: Map<String, DataTableDefinition>,
        path: String,
        issues: MutableList<ValidationIssue>,
    ): ValueType? {
        val column = tables[tableId]?.columns?.firstOrNull { it.id == columnId }
        return when {
            column == null -> {
                issues += ValidationIssue(path, "Unknown column '$columnId' in table '$tableId'.")
                null
            }
            column.type != ValueType.NUMBER -> {
                issues += ValidationIssue(path, "Statistics require a numeric column.")
                null
            }
            else -> ValueType.NUMBER
        }
    }

    private fun requireText(
        value: String,
        path: String,
        issues: MutableList<ValidationIssue>,
    ) {
        if (value.isBlank()) issues += ValidationIssue(path, "Value must not be blank.")
    }

    private fun reportDuplicates(
        values: List<String>,
        path: String,
        issues: MutableList<ValidationIssue>,
    ) {
        values.groupingBy { it }.eachCount().filterValues { it > 1 }.keys.forEach { duplicate ->
            issues += ValidationIssue(path, "Duplicate id '$duplicate'.")
        }
    }
}
