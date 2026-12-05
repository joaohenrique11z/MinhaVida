package com.joao.minhavida.data.parser

import com.joao.minhavida.data.model.FinanceCalculator
import com.joao.minhavida.data.model.FinanceEntry
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID

sealed class QuickAddResult {
    data class Success(val entries: List<FinanceEntry>, val warning: String? = null) : QuickAddResult()
    data class Error(val message: String) : QuickAddResult()
}

object QuickAddParser {
    private val saoPauloZone = ZoneId.of("America/Sao_Paulo")
    private val places = setOf("shopping", "mercado", "supermercado", "farmacia", "farmácia", "feira", "padaria", "posto")
    private val incomeKeywords = setOf("pix recebido", "pix de presente", "recebi", "salario", "salário", "freelance", "venda", "vendi", "entrada")

    private val categoryMap = mapOf(
        "coxinha" to "Alimentação",
        "lanche" to "Alimentação",
        "almoco" to "Alimentação",
        "almoço" to "Alimentação",
        "janta" to "Alimentação",
        "pizza" to "Alimentação",
        "cafe" to "Alimentação",
        "café" to "Alimentação",
        "uber" to "Transporte",
        "99" to "Transporte",
        "estacionamento" to "Transporte",
        "gasolina" to "Transporte",
        "onibus" to "Transporte",
        "ônibus" to "Transporte",
        "tenis" to "Lazer",
        "tênis" to "Lazer",
        "roupa" to "Lazer",
        "camisa" to "Lazer",
        "cinema" to "Lazer",
        "jogo" to "Lazer",
        "remedio" to "Saúde",
        "remédio" to "Saúde",
        "farmacia" to "Saúde",
        "academia" to "Saúde",
        "aluguel" to "Moradia",
        "internet" to "Fixo",
        "energia" to "Fixo",
        "agua" to "Fixo",
        "presente" to "Presente"
    )

    fun parse(rawInput: String): QuickAddResult {
        val text = rawInput.trim()
        if (text.isBlank()) return QuickAddResult.Error("Digite algo como: coxinha 5")

        val today = LocalDate.now(saoPauloZone).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val currentMonth = LocalDate.now(saoPauloZone).monthValue - 1
        val lower = text.lowercase()

        val isIncome = incomeKeywords.any { lower.contains(it) }
        val tokens = text.split(Regex("\\s+"))

        // Detect leading place like "shopping 350 tênis 3x lanche 40 estacionamento 20"
        var detectedLocal: String? = null
        var startIdx = 0
        if (tokens.isNotEmpty() && tokens[0].lowercase() in places) {
            detectedLocal = tokens[0].replaceFirstChar { it.uppercase() }
            startIdx = 1
        }

        // Parse segments: look for numbers (values) and optional "Nx" (installments)
        val entries = mutableListOf<FinanceEntry>()
        val pendingWords = mutableListOf<String>()
        var i = startIdx

        while (i < tokens.size) {
            val tok = tokens[i]
            val numVal = tok.replace(",", ".").toDoubleOrNull()
            if (numVal != null && numVal > 0) {
                // Check if next token is "Nx" or if previous token was a quantity
                var descWords = pendingWords.toList()
                pendingWords.clear()

                // Handle "2 coxinhas 10" -> quantity 2, value 10
                if (descWords.isEmpty() && entries.isEmpty() && i == startIdx) {
                    // Leading number like "2 coxinhas 10"
                    val qty = numVal.toInt()
                    i++
                    val itemWords = mutableListOf<String>()
                    var itemVal: Double? = null
                    while (i < tokens.size) {
                        val v = tokens[i].replace(",", ".").toDoubleOrNull()
                        if (v != null) {
                            itemVal = v
                            i++
                            break
                        }
                        itemWords.add(tokens[i])
                        i++
                    }
                    if (itemVal == null) {
                        return QuickAddResult.Error("Preciso do valor para: ${itemWords.joinToString(" ")}")
                    }
                    val desc = "${qty}x ${itemWords.joinToString(" ")}".trim()
                    entries.add(
                        buildEntry(
                            desc = desc,
                            valor = itemVal,
                            isIncome = isIncome,
                            local = detectedLocal,
                            today = today,
                            month = currentMonth,
                            raw = text,
                            installments = 1
                        )
                    )
                    continue
                }

                // Check if description comes AFTER the number (e.g. "shopping 350 tênis 3x")
                if (descWords.isEmpty()) {
                    val afterWords = mutableListOf<String>()
                    var installments = 1
                    var j = i + 1
                    while (j < tokens.size) {
                        val nextTok = tokens[j]
                        val instMatch = Regex("^(\\d+)x$", RegexOption.IGNORE_CASE).find(nextTok)
                        if (instMatch != null) {
                            installments = instMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 24) ?: 1
                            j++
                            break
                        }
                        if (nextTok.replace(",", ".").toDoubleOrNull() != null) {
                            break
                        }
                        afterWords.add(nextTok)
                        j++
                    }
                    if (afterWords.isNotEmpty()) {
                        val desc = afterWords.joinToString(" ")
                        entries.addAll(
                            buildInstallmentEntries(
                                desc = desc,
                                total = numVal,
                                installments = installments,
                                isIncome = isIncome,
                                local = detectedLocal,
                                today = today,
                                startMonth = currentMonth,
                                raw = text
                            )
                        )
                        i = j
                        continue
                    }
                }

                // Normal "coxinha 5" or "tênis 350 3x"
                var installments = 1
                if (i + 1 < tokens.size) {
                    val instMatch = Regex("^(\\d+)x$", RegexOption.IGNORE_CASE).find(tokens[i + 1])
                    if (instMatch != null) {
                        installments = instMatch.groupValues[1].toIntOrNull()?.coerceIn(1, 24) ?: 1
                        i++
                    }
                }

                val desc = descWords.joinToString(" ").ifBlank { if (isIncome) "Entrada" else "Gasto" }
                entries.addAll(
                    buildInstallmentEntries(
                        desc = desc,
                        total = numVal,
                        installments = installments,
                        isIncome = isIncome,
                        local = detectedLocal,
                        today = today,
                        startMonth = currentMonth,
                        raw = text
                    )
                )
            } else {
                pendingWords.add(tok)
            }
            i++
        }

        if (entries.isEmpty()) {
            return QuickAddResult.Error("Preciso do valor! Ex: \"coxinha 5\" ou \"shopping 350 tênis 3x\".")
        }

        val warning = if (pendingWords.isNotEmpty()) {
            "Faltou o valor para: \"${pendingWords.joinToString(" ")}\""
        } else null

        return QuickAddResult.Success(entries, warning)
    }

    private fun buildInstallmentEntries(
        desc: String,
        total: Double,
        installments: Int,
        isIncome: Boolean,
        local: String?,
        today: String,
        startMonth: Int,
        raw: String
    ): List<FinanceEntry> {
        if (installments <= 1 || isIncome) {
            return listOf(buildEntry(desc, total, isIncome, local, today, startMonth, raw, 1))
        }
        val parts = FinanceCalculator.splitInstallments(total, installments)
        return parts.mapIndexed { idx, partVal ->
            val m = (startMonth + idx) % 12
            buildEntry(
                desc = "$desc (${idx + 1}/$installments)",
                valor = partVal,
                isIncome = false,
                local = local,
                today = today,
                month = m,
                raw = raw,
                installments = installments,
                total = total
            )
        }
    }

    private fun buildEntry(
        desc: String,
        valor: Double,
        isIncome: Boolean,
        local: String?,
        today: String,
        month: Int,
        raw: String,
        installments: Int,
        total: Double? = null
    ): FinanceEntry {
        val cat = if (isIncome) {
            if (desc.lowercase().contains("presente")) "Presente"
            else if (desc.lowercase().contains("pix")) "Pix Recebido"
            else if (desc.lowercase().contains("sal")) "Salário"
            else "Outros"
        } else {
            val lowerDesc = desc.lowercase()
            categoryMap.entries.firstOrNull { lowerDesc.contains(it.key) }?.value ?: "Outros"
        }

        return FinanceEntry(
            id = UUID.randomUUID().toString().take(8),
            descricao = desc.replaceFirstChar { it.uppercase() },
            valor = valor,
            categoria = cat,
            tipo = if (isIncome) "receita" else "gasto",
            data = today,
            mes = month,
            local = local,
            origem = "adicao_rapida",
            textoOriginal = raw,
            valorTotal = total,
            parcelas = if (installments > 1) installments else null,
            valorParcela = if (installments > 1) valor else null,
            criadoEm = today
        )
    }
}
