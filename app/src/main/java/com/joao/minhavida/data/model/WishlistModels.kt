package com.joao.minhavida.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class StoreOffer(
    val loja: String,
    val preco: Double? = null,
    val link: String = "",
    @SerialName("em_estoque_tamanho") val emEstoqueTamanho: Boolean? = null,
    val confiavel: Boolean = true,
    val observacao: String? = null
)

@Serializable
data class WishlistPriceInfo(
    @SerialName("menor_preco") val menorPreco: Double? = null,
    @SerialName("preco_medio") val precoMedio: Double? = null,
    @SerialName("maior_preco") val maiorPreco: Double? = null,
    val moeda: String = "BRL",
    @SerialName("atualizado_em") val atualizadoEm: String = "",
    val observacao: String? = null,
    @SerialName("melhor_oferta") val melhorOferta: StoreOffer? = null,
    val lojas: List<StoreOffer> = emptyList()
)

@Serializable
data class WishlistItem(
    val id: String,
    val nome: String,
    val marca: String = "",
    val modelo: String = "",
    val cor: String = "",
    val tamanho: String = "",
    val categoria: String = "outros",
    @SerialName("link_original") val linkOriginal: String = "",
    @SerialName("preco_alvo") val precoAlvo: Double? = null,
    val prioridade: String = "media", // "alta" | "media" | "baixa"
    val status: String = "quero_comprar", // "quero_comprar" | "esperando_baixar" | "comprado" | "descartado"
    @SerialName("criado_em") val criadoEm: String = "",
    val observacao: String = "",
    val precos: WishlistPriceInfo? = null
) {
    val isBelowTarget: Boolean
        get() {
            val min = precos?.menorPreco ?: return false
            val target = precoAlvo ?: return false
            return min <= target
        }

    val requiresColor: Boolean
        get() = categoria.lowercase() in listOf("tenis", "tênis", "roupa", "calcado", "calçado", "vestuario", "vestuário")
}
