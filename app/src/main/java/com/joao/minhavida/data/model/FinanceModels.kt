package com.joao.minhavida.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FinanceConfig(
    @SerialName("salario_mensal") val salarioMensal: Double = 2500.0,
    @SerialName("limite_mensal") val limiteMensal: Double = 1200.0,
    val moeda: String = "BRL"
)

@Serializable
data class FinanceEntry(
    val id: String = "",
    val descricao: String = "",
    val valor: Double = 0.0,
    val categoria: String = "Outros",
    val tipo: String = "gasto", // "gasto" | "receita" (or "DESPESA" | "ENTRADA")
    val data: String = "", // YYYY-MM-DD
    val mes: Int? = null, // 0..11 (FinControl compat)
    val local: String? = null,
    val moeda: String = "BRL",
    val origem: String = "app",
    @SerialName("texto_original") val textoOriginal: String? = null,
    @SerialName("valor_total") val valorTotal: Double? = null,
    val parcelas: Int? = null,
    @SerialName("valor_parcela") val valorParcela: Double? = null,
    @SerialName("criado_em") val criadoEm: String = "",
    val arquivado: Boolean = false
) {
    val isIncome: Boolean
        get() = tipo.equals("receita", ignoreCase = true) || tipo.equals("ENTRADA", ignoreCase = true)
}

@Serializable
data class FinanceFile(
    val config: FinanceConfig = FinanceConfig(),
    val lancamentos: List<FinanceEntry> = emptyList()
)

object FinanceCategories {
    val expense = listOf(
        "Fixo", "Alimentação", "Lazer", "Viagem", "Imprevisto",
        "Moradia", "Saúde", "Educação", "Transporte", "Investimento",
        "Presente", "Outros"
    )
    val income = listOf(
        "Salário", "Freelance", "Investimento", "Pix Recebido",
        "Venda", "Presente", "Outros"
    )
    val months = listOf(
        "Jan", "Fev", "Mar", "Abr", "Mai", "Jun",
        "Jul", "Ago", "Set", "Out", "Nov", "Dez"
    )
}

object FinanceCalculator {
    /**
     * Splits total amount into N installments in integer cents so the sum is exact.
     * Remainder cents go to the first installments (e.g. 350.00 / 3 -> 116.67, 116.67, 116.66).
     */
    fun splitInstallments(total: Double, count: Int): List<Double> {
        if (count <= 1) return listOf(kotlin.math.round(total * 100.0) / 100.0)
        val totalCents = kotlin.math.round(total * 100.0).toLong()
        val baseCents = totalCents / count
        val remainder = (totalCents % count).toInt()
        return List(count) { idx ->
            val cents = baseCents + if (idx < remainder) 1 else 0
            cents / 100.0
        }
    }

    data class MonthProjection(
        val monthIndex: Int,
        val monthName: String,
        val existingExpenses: Double,
        val simulatedInstallment: Double,
        val totalProjected: Double,
        val limit: Double,
        val excess: Double
    )

    data class SimulationResult(
        val projections: List<MonthProjection>,
        val canBuy: Boolean,
        val tightMonths: List<MonthProjection>
    )

    fun simulatePurchase(
        totalValue: Double,
        installments: Int,
        startMonth: Int,
        monthlyExpenses: Map<Int, Double>,
        monthlyLimit: Double
    ): SimulationResult {
        val parts = splitInstallments(totalValue, installments)
        val projections = List(12) { m ->
            val existing = monthlyExpenses[m] ?: 0.0
            val offset = (m - startMonth + 12) % 12
            val sim = if (offset in 0 until installments && m >= startMonth) {
                parts[offset]
            } else if (startMonth + installments > 12 && m < (startMonth + installments) % 12) {
                val wrapIdx = (12 - startMonth) + m
                if (wrapIdx < parts.size) parts[wrapIdx] else 0.0
            } else {
                0.0
            }
            val total = existing + sim
            MonthProjection(
                monthIndex = m,
                monthName = FinanceCategories.months[m],
                existingExpenses = existing,
                simulatedInstallment = sim,
                totalProjected = total,
                limit = monthlyLimit,
                excess = (total - monthlyLimit).coerceAtLeast(0.0)
            )
        }
        val tight = projections.filter { it.simulatedInstallment > 0 && it.totalProjected > it.limit }
        return SimulationResult(
            projections = projections,
            canBuy = tight.isEmpty(),
            tightMonths = tight
        )
    }
}
