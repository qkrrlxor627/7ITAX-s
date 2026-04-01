package com.ssafy.seveniTax.data.model.book

data class BookEntrySummaryResponse(
    val year: Int,
    val totalIncome: Long,
    val totalExpense: Long,
    val byMonth: List<MonthSummary>,
    val byCategory: List<CategorySummary>? = null,
    val byMerchant: List<MerchantSummary>? = null,
    val comparison: YearOverYearComparison? = null
)

data class MonthSummary(
    val month: Int,
    val income: Long,
    val expense: Long,
    val asset: Long
)

data class CategorySummary(
    val code: String,
    val name: String,
    val amount: Long,
    val count: Long,
    val percentage: Double
)

data class MerchantSummary(
    val merchantName: String,
    val totalAmount: Long,
    val count: Long,
    val percentage: Double
)

data class YearOverYearComparison(
    val prevIncome: Long,
    val prevExpense: Long,
    val prevProfit: Long,
    val incomeChangeRate: Double?,
    val expenseChangeRate: Double?,
    val profitChangeRate: Double?
)
