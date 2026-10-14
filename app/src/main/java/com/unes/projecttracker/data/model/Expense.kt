package com.unes.projecttracker.data.model

import com.unes.projecttracker.data.local.ExpenseEntity

data class Expense(
    val id: String,
    val projectId: String,
    val amount: Long, // minor units
    val expenseDate: Long, // epoch day
    val categoryId: String,
    val subcategoryId: String?,
    val note: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val payee: String? = null
)

fun ExpenseEntity.toDomainModel(): Expense = Expense(
    id = id,
    projectId = projectId,
    amount = amount,
    expenseDate = expenseDate,
    categoryId = categoryId,
    subcategoryId = subcategoryId,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    payee = payee
)

fun Expense.toEntity(): ExpenseEntity = ExpenseEntity(
    id = id,
    projectId = projectId,
    amount = amount,
    expenseDate = expenseDate,
    categoryId = categoryId,
    subcategoryId = subcategoryId,
    note = note,
    createdAt = createdAt,
    updatedAt = updatedAt,
    payee = payee
)
