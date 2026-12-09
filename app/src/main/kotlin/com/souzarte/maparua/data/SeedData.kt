package com.souzarte.maparua.data

import com.souzarte.maparua.model.AccessScope
import com.souzarte.maparua.model.AccessSegment
import com.souzarte.maparua.model.AccessSegmentCondition
import com.souzarte.maparua.model.AccessType
import com.souzarte.maparua.model.AnomalyUnit
import com.souzarte.maparua.model.AppSettings
import com.souzarte.maparua.model.NumberingDirection
import com.souzarte.maparua.model.PositionType
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.model.RoadType
import com.souzarte.maparua.model.Street

object SeedData {
    val DEFAULT_SETTINGS = AppSettings(
        defaultCity = "São Paulo",
        defaultState = "SP",
        theme = "light"
    )

    private const val NOW = "2026-12-01T10:00:00.000Z"

    val SEED_STREETS: List<Street> = listOf(
        Street(
            id = "street-augusta",
            name = "Rua Augusta",
            neighborhood = "Consolação",
            city = "São Paulo",
            state = "SP",
            cepPrincipal = "01305-100",
            cepSecundario = "01304-001",
            viaCepVerified = true,
            roadType = RoadType.LADEIRA,
            accessTypes = listOf(AccessType.CARRO, AccessType.MOTO),
            accessScope = AccessScope.TODA_RUA,
            numberingDirection = NumberingDirection.BAIXA_ALTA,
            startReference = "começa na Rua Martins Fontes (Centro)",
            endReference = "sobe até a Av. Paulista",
            numberRangeMin = "10",
            numberRangeMax = "1650",
            notes = "Ladeira forte sentido Paulista. Lado par fica à direita subindo.",
            createdAt = NOW,
            updatedAt = NOW,
            residences = listOf(
                Residence(
                    id = "res-aug-120",
                    number = "120",
                    position = PositionType.BAIXA,
                    clientName = "Carlos Eduardo",
                    clientPhone = "(11) 98412-3390",
                    characteristic = "Portão azul de ferro, sobrado com grades brancas",
                    reference = "Ao lado da padaria Nova Aurora; tocar interfone 2",
                    hasAnomaly = true,
                    anomalyUnits = listOf(
                        AnomalyUnit("au-1", "Térreo", "120"),
                        AnomalyUnit("au-2", "1º andar", "122")
                    ),
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-aug-485",
                    number = "485",
                    position = PositionType.MEIO,
                    clientName = "Fernanda Lima",
                    clientPhone = "(11) 97220-4118",
                    characteristic = "Prédio baixo de tijolo aparente",
                    reference = "Portaria funciona até 18h, depois deixar no mercado em frente",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-aug-1120",
                    number = "1120",
                    position = PositionType.ALTA,
                    clientName = "Oficina Central",
                    clientPhone = "(11) 3255-8810",
                    characteristic = "Porta de aço cinza com toldo amarelo",
                    reference = "Quase esquina com Rua Fernando de Albuquerque",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                )
            )
        ),
        Street(
            id = "street-mourato",
            name = "Rua Mourato Coelho",
            neighborhood = "Pinheiros",
            city = "São Paulo",
            state = "SP",
            cepPrincipal = "05417-000",
            cepSecundario = "05417-001",
            viaCepVerified = true,
            roadType = RoadType.MISTO,
            accessTypes = listOf(AccessType.CARRO, AccessType.MOTO, AccessType.PEDESTRE),
            accessScope = AccessScope.EM_PARTES,
            accessSegments = listOf(
                AccessSegment(
                    id = "seg-mourato-1",
                    accessTypes = listOf(AccessType.CARRO, AccessType.MOTO),
                    conditionType = AccessSegmentCondition.ATE_NUMERO,
                    referenceNumber = "318"
                ),
                AccessSegment(
                    id = "seg-mourato-2",
                    accessTypes = listOf(AccessType.PEDESTRE),
                    conditionType = AccessSegmentCondition.A_PARTIR_NUMERO,
                    referenceNumber = "318"
                )
            ),
            numberingDirection = NumberingDirection.BAIXA_ALTA,
            startReference = "começa na Rua Cardeal Arcoverde",
            endReference = "segue até a Vila Madalena",
            numberRangeMin = "15",
            numberRangeMax = "1480",
            notes = "Começa plana até o nº 500, depois vira ladeira íngreme.",
            createdAt = NOW,
            updatedAt = NOW,
            residences = listOf(
                Residence(
                    id = "res-mou-45",
                    number = "45",
                    position = PositionType.BAIXA,
                    clientName = "Mariana Souza",
                    clientPhone = "(11) 99104-7721",
                    characteristic = "Casa de esquina com muro de pedra",
                    reference = "Entrada de encomendas pelo portão lateral",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-mou-318",
                    number = "318",
                    position = PositionType.MEIO,
                    clientName = "João Pedro Almeida",
                    clientPhone = "(11) 96331-0942",
                    characteristic = "Sobrado bege com varanda de vidro",
                    reference = "Dois números no mesmo terreno; fundos entra pelo corredor esquerdo",
                    hasAnomaly = true,
                    anomalyUnits = listOf(
                        AnomalyUnit("au-3", "Frente", "318"),
                        AnomalyUnit("au-4", "Fundos", "318-B"),
                        AnomalyUnit("au-5", "Sobreloja", "320")
                    ),
                    createdAt = NOW,
                    updatedAt = NOW
                )
            )
        ),
        Street(
            id = "street-escadaria-patapio",
            name = "Viela Patápio Silva",
            neighborhood = "Vila Madalena",
            city = "São Paulo",
            state = "SP",
            cepPrincipal = "05436-010",
            viaCepVerified = true,
            roadType = RoadType.ESCADA,
            accessTypes = listOf(AccessType.PEDESTRE),
            accessScope = AccessScope.TODA_RUA,
            numberingDirection = NumberingDirection.BAIXA_ALTA,
            startReference = "começa embaixo na Rua Medeiros de Albuquerque",
            endReference = "termina em cima na Rua Aspicuelta",
            numberRangeMin = "1",
            numberRangeMax = "98",
            notes = "Acesso somente a pé. Melhor estacionar na parte de cima para números acima de 50.",
            createdAt = NOW,
            updatedAt = NOW,
            residences = listOf(
                Residence(
                    id = "res-pat-14",
                    number = "14",
                    position = PositionType.BAIXA,
                    clientName = "Dona Lúcia",
                    clientPhone = "(11) 98845-2219",
                    characteristic = "Portão verde com vasos na entrada",
                    reference = "Logo no 2º patamar da escadaria",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-pat-76",
                    number = "76",
                    position = PositionType.ALTA,
                    characteristic = "Casa amarela com caixa de correio preta",
                    reference = "Mais rápido entrar pela Rua Aspicuelta e descer 10 degraus",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                )
            )
        ),
        Street(
            id = "street-verg",
            name = "Rua Vergueiro",
            neighborhood = "Liberdade",
            city = "São Paulo",
            state = "SP",
            cepPrincipal = "01504-000",
            cepSecundario = "01504-001",
            viaCepVerified = true,
            roadType = RoadType.PLANO,
            accessTypes = listOf(AccessType.CARRO, AccessType.MOTO),
            accessScope = AccessScope.TODA_RUA,
            numberingDirection = NumberingDirection.BAIXA_ALTA,
            startReference = "começa na Praça da Liberdade",
            endReference = "segue sentido Paraíso",
            numberRangeMin = "100",
            numberRangeMax = "2100",
            notes = "Via plana e larga, corredor de ônibus à direita.",
            createdAt = NOW,
            updatedAt = NOW,
            residences = listOf(
                Residence(
                    id = "res-ver-740",
                    number = "740",
                    position = PositionType.MEIO,
                    clientName = "Clínica São Lucas",
                    clientPhone = "(11) 3208-4500",
                    characteristic = "Fachada de vidro espelhado azul",
                    reference = "Recepção no térreo, aceita encomendas das 8h às 19h",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                )
            )
        ),
        Street(
            id = "street-2a-travessa-7-outubro",
            name = "2ª Travessa 7 de Outubro",
            neighborhood = "Pernambués",
            city = "Salvador",
            state = "BA",
            cepPrincipal = "41130-695",
            viaCepVerified = true,
            roadType = RoadType.ESCADA,
            accessTypes = listOf(AccessType.PEDESTRE),
            accessScope = AccessScope.TODA_RUA,
            numberingDirection = NumberingDirection.ALTA_BAIXA,
            startReference = "Roteiro de cima para baixo (acima da academia)",
            numberRangeMin = "19",
            numberRangeMax = "46",
            notes = "Roteiro cima pra baixo. Ordem na via: 33 → 46 → 23 → 22 → 28 → 32 → 19 → 42.",
            createdAt = NOW,
            updatedAt = NOW,
            residences = listOf(
                Residence(
                    id = "res-7out-33",
                    number = "33",
                    position = PositionType.ALTA,
                    characteristic = "Primeira casa da esquerda",
                    reference = "Acima da academia",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-7out-46",
                    number = "46",
                    position = PositionType.ALTA,
                    reference = "Lado direito",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-7out-23",
                    number = "23",
                    position = PositionType.ALTA,
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-7out-22",
                    number = "22",
                    position = PositionType.MEIO,
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-7out-28",
                    number = "28",
                    position = PositionType.MEIO,
                    characteristic = "Fachada verde",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-7out-32",
                    number = "32",
                    position = PositionType.MEIO,
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-7out-19",
                    number = "19",
                    position = PositionType.MEIO,
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-7out-42",
                    number = "42",
                    position = PositionType.MEIO,
                    reference = "Meio da escada",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                )
            )
        ),
        Street(
            id = "street-travessa-2-de-julho",
            name = "Travessa 2 de Julho",
            neighborhood = "Pernambués",
            city = "Salvador",
            state = "BA",
            cepPrincipal = "41100-224",
            viaCepVerified = true,
            roadType = RoadType.ESCADA,
            accessTypes = listOf(AccessType.PEDESTRE),
            accessScope = AccessScope.TODA_RUA,
            numberingDirection = NumberingDirection.ALTA_BAIXA,
            startReference = "Roteiro de cima pra baixo",
            numberRangeMin = "02",
            numberRangeMax = "55",
            notes = "Travessa Dois de Julho. Roteiro de cima pra baixo. Ordem na via: 02 → 15 → 17 → 28 → 25 → 37 → 32 → 39 → 55.",
            createdAt = NOW,
            updatedAt = NOW,
            residences = listOf(
                Residence(
                    id = "res-2jul-02",
                    number = "02",
                    position = PositionType.ALTA,
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-2jul-15",
                    number = "15",
                    position = PositionType.ALTA,
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-2jul-17",
                    number = "17",
                    position = PositionType.ALTA,
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-2jul-28",
                    number = "28",
                    position = PositionType.ALTA,
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-2jul-25",
                    number = "25",
                    position = PositionType.MEIO,
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-2jul-37",
                    number = "37",
                    position = PositionType.MEIO,
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-2jul-32",
                    number = "32",
                    position = PositionType.MEIO,
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-2jul-39",
                    number = "39",
                    position = PositionType.MEIO,
                    characteristic = "Faixa revestimento verde, sem numeração",
                    reference = "Em frente ao nº 55 - Meio da escada",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                ),
                Residence(
                    id = "res-2jul-55",
                    number = "55",
                    position = PositionType.MEIO,
                    characteristic = "Sem reboco",
                    reference = "Em frente ao nº 39 - Meio da escada",
                    hasAnomaly = false,
                    createdAt = NOW,
                    updatedAt = NOW
                )
            )
        )
    )
}
