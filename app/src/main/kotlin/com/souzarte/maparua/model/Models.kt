package com.souzarte.maparua.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class RoadType(
    val id: String,
    val emoji: String,
    val label: String,
    val description: String
) {
    @SerialName("plano")
    PLANO("plano", "➖", "Plano", "Via reta ou sem inclinação acentuada"),

    @SerialName("ladeira")
    LADEIRA("ladeira", "⛰️", "Ladeira", "Subida ou descida íngreme para veículos e pedestres"),

    @SerialName("escada")
    ESCADA("escada", "🪜", "Escada", "Escadaria ou viela com degraus (acesso a pé)"),

    @SerialName("misto")
    MISTO("misto", "🔀", "Misto", "Trechos planos combinados com ladeira ou escada");

    companion object {
        fun fromId(id: String?): RoadType = entries.find { it.id == id } ?: PLANO
    }
}

@Serializable
enum class AccessType(
    val id: String,
    val emoji: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    @SerialName("pedestre")
    PEDESTRE("pedestre", "🚶", "Pedestre", "Pedestre", "Acesso somente a pé (escadaria, viela ou calçadão)"),

    @SerialName("moto")
    MOTO("moto", "🏍️", "Moto", "Moto", "Passagem liberada para motocicletas"),

    @SerialName("carro")
    CARRO("carro", "🚗", "Carro", "Carro", "Via transitável para carros e utilitários");

    companion object {
        fun fromId(id: String?): AccessType? = entries.find { it.id == id }
    }
}

@Serializable
enum class AccessScope(val id: String) {
    @SerialName("toda-rua")
    TODA_RUA("toda-rua"),

    @SerialName("em-partes")
    EM_PARTES("em-partes");

    companion object {
        fun fromId(id: String?): AccessScope = entries.find { it.id == id } ?: TODA_RUA
    }
}

@Serializable
enum class AccessSegmentCondition(val id: String, val label: String) {
    @SerialName("a-partir-numero")
    A_PARTIR_NUMERO("a-partir-numero", "A partir do nº"),

    @SerialName("ate-numero")
    ATE_NUMERO("ate-numero", "Até o nº"),

    @SerialName("descricao")
    DESCRICAO("descricao", "Outra descrição");

    companion object {
        fun fromId(id: String?): AccessSegmentCondition = entries.find { it.id == id } ?: A_PARTIR_NUMERO
    }
}

@Serializable
data class AccessSegment(
    val id: String,
    val accessTypes: List<AccessType> = emptyList(),
    val conditionType: AccessSegmentCondition = AccessSegmentCondition.A_PARTIR_NUMERO,
    val referenceNumber: String? = null,
    val description: String? = null
)

@Serializable
enum class PositionType(val id: String) {
    @SerialName("baixa")
    BAIXA("baixa"),

    @SerialName("meio")
    MEIO("meio"),

    @SerialName("alta")
    ALTA("alta");

    companion object {
        fun fromId(id: String?): PositionType? = entries.find { it.id == id }
    }
}

@Serializable
enum class NumberingDirection(val id: String) {
    @SerialName("baixa-alta")
    BAIXA_ALTA("baixa-alta"),

    @SerialName("alta-baixa")
    ALTA_BAIXA("alta-baixa");

    companion object {
        fun fromId(id: String?): NumberingDirection = entries.find { it.id == id } ?: BAIXA_ALTA
    }
}

enum class AppMode {
    EXIBICAO,
    EDICAO
}

enum class NavTab(val label: String, val shortLabel: String) {
    BUSCAR("Buscar", "Buscar"),
    RUAS("Ruas mapeadas", "Ruas"),
    ADICIONAR("Adicionar", "Adicionar"),
    AJUSTES("Ajustes", "Ajustes")
}

enum class SyncState {
    SINCRONIZADO,
    OFFLINE,
    SINCRONIZANDO
}

enum class ResidenceSortOrder(val label: String, val shortLabel: String) {
    CRESCENTE("Crescente (1 → 9)", "1 → 9"),
    DECRESCENTE("Decrescente (9 → 1)", "9 → 1"),
    BAIXO_PARA_CIMA("De baixo pra cima", "Baixo → Cima"),
    CIMA_PARA_BAIXO("De cima para baixo", "Cima → Baixo"),
    MANUAL("Ordem manual", "Manual")
}

@Serializable
data class AnomalyUnit(
    val id: String,
    val label: String,
    val number: String
)

@Serializable
data class Residence(
    val id: String,
    val number: String,
    val position: PositionType? = null,
    val clientName: String? = null,
    val clientPhone: String? = null,
    val characteristic: String? = null,
    val reference: String? = null,
    val hasAnomaly: Boolean = false,
    val anomalyUnits: List<AnomalyUnit> = emptyList(),
    val displayOrder: Int? = null,
    val updatedBy: String? = null,
    val createdAt: String = "",
    val updatedAt: String = ""
)

@Serializable
data class Street(
    val id: String,
    val name: String,
    val neighborhood: String = "",
    val city: String = "São Paulo",
    val state: String = "SP",
    val cepPrincipal: String = "",
    val cepSecundario: String? = null,
    val viaCepVerified: Boolean = false,
    val roadType: RoadType = RoadType.PLANO,
    val accessTypes: List<AccessType> = emptyList(),
    val accessScope: AccessScope = AccessScope.TODA_RUA,
    val accessSegments: List<AccessSegment> = emptyList(),
    val numberingDirection: NumberingDirection = NumberingDirection.BAIXA_ALTA,
    val startReference: String = "",
    val endReference: String? = null,
    val numberRangeMin: String? = null,
    val numberRangeMax: String? = null,
    val notes: String? = null,
    val updatedBy: String? = null,
    val residences: List<Residence> = emptyList(),
    val createdAt: String = "",
    val updatedAt: String = ""
)

@Serializable
data class AppSettings(
    val defaultCity: String = "São Paulo",
    val defaultState: String = "SP",
    val theme: String = "light"
)

@Serializable
data class AppUser(
    val id: String,
    val username: String,
    @SerialName("display_name")
    val displayName: String,
    @SerialName("created_at")
    val createdAt: String = ""
)

@Serializable
data class ViaCepRawItem(
    val cep: String = "",
    val logradouro: String = "",
    val complemento: String = "",
    val unidade: String? = null,
    val bairro: String = "",
    val localidade: String = "",
    val uf: String = "",
    val erro: Boolean? = null
)

data class ViaCepCepEntry(
    val cep: String,
    val complemento: String
)

data class GroupedViaCepSuggestion(
    val key: String,
    val logradouro: String,
    val bairro: String,
    val localidade: String,
    val uf: String,
    val ceps: List<ViaCepCepEntry>
)
