package com.souzarte.maparua.data

import com.souzarte.maparua.model.AccessScope
import com.souzarte.maparua.model.AccessSegment
import com.souzarte.maparua.model.AccessType
import com.souzarte.maparua.model.AnomalyUnit
import com.souzarte.maparua.model.AppUser
import com.souzarte.maparua.model.NumberingDirection
import com.souzarte.maparua.model.PositionType
import com.souzarte.maparua.model.Residence
import com.souzarte.maparua.model.RoadType
import com.souzarte.maparua.model.Street
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

object SupabaseConfig {
    const val PROJECT_URL = "https://ocgzcidtyxrekybszsov.supabase.co"
    const val PUBLISHABLE_KEY = "sb_publishable_rcGWstzxJhN-M4gF__BBZg_yAvsLaN0"
    const val REALTIME_WS_URL =
        "wss://ocgzcidtyxrekybszsov.supabase.co/realtime/v1/websocket?apikey=$PUBLISHABLE_KEY&vsn=1.0.0"
}

@Serializable
private data class AuthRpcPayload(
    @SerialName("p_username") val username: String,
    @SerialName("p_password") val password: String,
    @SerialName("p_display_name") val displayName: String? = null
)

@Serializable
private data class LoginRpcPayload(
    @SerialName("p_username") val username: String,
    @SerialName("p_password") val password: String
)

@Serializable
private data class SupabaseErrorResponse(
    val message: String? = null,
    val error: String? = null,
    val hint: String? = null
)

@Serializable
private data class ResidenceRow(
    val id: String,
    @SerialName("street_id") val streetId: String,
    val number: String,
    val position: String? = null,
    @SerialName("client_name") val clientName: String? = null,
    @SerialName("client_phone") val clientPhone: String? = null,
    val characteristic: String? = null,
    val reference: String? = null,
    @SerialName("has_anomaly") val hasAnomaly: Boolean = false,
    @SerialName("anomaly_units") val anomalyUnits: List<AnomalyUnit> = emptyList(),
    @SerialName("display_order") val displayOrder: Int? = null,
    @SerialName("updated_by") val updatedBy: String? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = ""
)

@Serializable
private data class StreetRow(
    val id: String,
    val name: String,
    val neighborhood: String = "",
    val city: String = "São Paulo",
    val state: String = "SP",
    @SerialName("cep_principal") val cepPrincipal: String = "",
    @SerialName("cep_secundario") val cepSecundario: String? = null,
    @SerialName("via_cep_verified") val viaCepVerified: Boolean = false,
    @SerialName("road_type") val roadType: String = "plano",
    @SerialName("access_types") val accessTypes: List<String> = emptyList(),
    @SerialName("access_scope") val accessScope: String = "toda-rua",
    @SerialName("access_segments") val accessSegments: List<AccessSegment> = emptyList(),
    @SerialName("numbering_direction") val numberingDirection: String = "baixa-alta",
    @SerialName("start_reference") val startReference: String = "",
    @SerialName("end_reference") val endReference: String? = null,
    @SerialName("number_range_min") val numberRangeMin: String? = null,
    @SerialName("number_range_max") val numberRangeMax: String? = null,
    val notes: String? = null,
    @SerialName("updated_by") val updatedBy: String? = null,
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("updated_at") val updatedAt: String = "",
    val residences: List<ResidenceRow> = emptyList()
)

@Serializable
private data class StreetUpsertRow(
    val id: String,
    val name: String,
    val neighborhood: String,
    val city: String,
    val state: String,
    @SerialName("cep_principal") val cepPrincipal: String,
    @SerialName("cep_secundario") val cepSecundario: String? = null,
    @SerialName("via_cep_verified") val viaCepVerified: Boolean,
    @SerialName("road_type") val roadType: String,
    @SerialName("access_types") val accessTypes: List<String>,
    @SerialName("access_scope") val accessScope: String,
    @SerialName("access_segments") val accessSegments: List<AccessSegment>,
    @SerialName("numbering_direction") val numberingDirection: String,
    @SerialName("start_reference") val startReference: String,
    @SerialName("end_reference") val endReference: String? = null,
    @SerialName("number_range_min") val numberRangeMin: String? = null,
    @SerialName("number_range_max") val numberRangeMax: String? = null,
    val notes: String? = null,
    @SerialName("updated_by") val updatedBy: String? = null,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String
)

private fun ResidenceRow.toDomain(): Residence = Residence(
    id = id,
    number = number,
    position = PositionType.fromId(position),
    clientName = clientName,
    clientPhone = clientPhone,
    characteristic = characteristic,
    reference = reference,
    hasAnomaly = hasAnomaly,
    anomalyUnits = anomalyUnits,
    displayOrder = displayOrder,
    updatedBy = updatedBy,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun StreetRow.toDomain(): Street = Street(
    id = id,
    name = name,
    neighborhood = neighborhood,
    city = city,
    state = state,
    cepPrincipal = cepPrincipal,
    cepSecundario = cepSecundario,
    viaCepVerified = viaCepVerified,
    roadType = RoadType.fromId(roadType),
    accessTypes = accessTypes.mapNotNull { AccessType.fromId(it) },
    accessScope = AccessScope.fromId(accessScope),
    accessSegments = accessSegments,
    numberingDirection = NumberingDirection.fromId(numberingDirection),
    startReference = startReference,
    endReference = endReference,
    numberRangeMin = numberRangeMin,
    numberRangeMax = numberRangeMax,
    notes = notes,
    updatedBy = updatedBy,
    residences = residences.map { it.toDomain() },
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun Street.toUpsertRow(updatedBy: String?): StreetUpsertRow = StreetUpsertRow(
    id = id,
    name = name,
    neighborhood = neighborhood,
    city = city,
    state = state,
    cepPrincipal = cepPrincipal,
    cepSecundario = cepSecundario,
    viaCepVerified = viaCepVerified,
    roadType = roadType.id,
    accessTypes = accessTypes.map { it.id },
    accessScope = accessScope.id,
    accessSegments = accessSegments,
    numberingDirection = numberingDirection.id,
    startReference = startReference,
    endReference = endReference,
    numberRangeMin = numberRangeMin,
    numberRangeMax = numberRangeMax,
    notes = notes,
    updatedBy = updatedBy ?: this.updatedBy,
    createdAt = createdAt,
    updatedAt = updatedAt
)

private fun Residence.toRow(streetId: String, updatedBy: String?): ResidenceRow = ResidenceRow(
    id = id,
    streetId = streetId,
    number = number,
    position = position?.id,
    clientName = clientName,
    clientPhone = clientPhone,
    characteristic = characteristic,
    reference = reference,
    hasAnomaly = hasAnomaly,
    anomalyUnits = anomalyUnits,
    displayOrder = displayOrder,
    updatedBy = updatedBy ?: this.updatedBy,
    createdAt = createdAt,
    updatedAt = updatedAt
)

class SupabaseClient(
    private val httpClient: HttpClient,
    private val json: Json
) {
    private fun extractError(body: String, fallback: String): String {
        return try {
            val parsed = json.decodeFromString<SupabaseErrorResponse>(body)
            parsed.message ?: parsed.error ?: fallback
        } catch (_: Exception) {
            fallback
        }
    }

    suspend fun registerUser(username: String, password: String, displayName: String?): AppUser =
        withContext(Dispatchers.IO) {
            val response = httpClient.post("${SupabaseConfig.PROJECT_URL}/rest/v1/rpc/register_user") {
                header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
                header("Authorization", "Bearer ${SupabaseConfig.PUBLISHABLE_KEY}")
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(AuthRpcPayload(username, password, displayName)))
            }
            val body = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw IllegalStateException(extractError(body, "Erro ao criar conta."))
            }
            json.decodeFromString<AppUser>(body)
        }

    suspend fun loginUser(username: String, password: String): AppUser =
        withContext(Dispatchers.IO) {
            val response = httpClient.post("${SupabaseConfig.PROJECT_URL}/rest/v1/rpc/login_user") {
                header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
                header("Authorization", "Bearer ${SupabaseConfig.PUBLISHABLE_KEY}")
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(LoginRpcPayload(username, password)))
            }
            val body = response.bodyAsText()
            if (!response.status.isSuccess()) {
                throw IllegalStateException(extractError(body, "Usuário ou senha inválidos."))
            }
            json.decodeFromString<AppUser>(body)
        }

    suspend fun fetchAllStreets(): List<Street> = withContext(Dispatchers.IO) {
        val response = httpClient.get(
            "${SupabaseConfig.PROJECT_URL}/rest/v1/streets?select=*,residences(*)&order=updated_at.desc"
        ) {
            header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
            header("Authorization", "Bearer ${SupabaseConfig.PUBLISHABLE_KEY}")
        }
        val body = response.bodyAsText()
        if (!response.status.isSuccess()) {
            throw IllegalStateException(extractError(body, "Erro ao buscar ruas no Supabase."))
        }
        json.decodeFromString<List<StreetRow>>(body).map { it.toDomain() }
    }

    suspend fun upsertStreet(street: Street, updatedBy: String?) = withContext(Dispatchers.IO) {
        val response = httpClient.post("${SupabaseConfig.PROJECT_URL}/rest/v1/streets") {
            header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
            header("Authorization", "Bearer ${SupabaseConfig.PUBLISHABLE_KEY}")
            header("Prefer", "resolution=merge-duplicates,return=minimal")
            contentType(ContentType.Application.Json)
            setBody(json.encodeToString(street.toUpsertRow(updatedBy)))
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException(extractError(response.bodyAsText(), "Erro ao salvar rua."))
        }
    }

    suspend fun deleteStreet(streetId: String) = withContext(Dispatchers.IO) {
        val response = httpClient.delete("${SupabaseConfig.PROJECT_URL}/rest/v1/streets?id=eq.$streetId") {
            header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
            header("Authorization", "Bearer ${SupabaseConfig.PUBLISHABLE_KEY}")
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException(extractError(response.bodyAsText(), "Erro ao excluir rua."))
        }
    }

    suspend fun upsertResidence(streetId: String, residence: Residence, updatedBy: String?) =
        withContext(Dispatchers.IO) {
            val response = httpClient.post("${SupabaseConfig.PROJECT_URL}/rest/v1/residences") {
                header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
                header("Authorization", "Bearer ${SupabaseConfig.PUBLISHABLE_KEY}")
                header("Prefer", "resolution=merge-duplicates,return=minimal")
                contentType(ContentType.Application.Json)
                setBody(json.encodeToString(residence.toRow(streetId, updatedBy)))
            }
            if (!response.status.isSuccess()) {
                throw IllegalStateException(extractError(response.bodyAsText(), "Erro ao salvar residência."))
            }
        }

    suspend fun deleteResidence(residenceId: String) = withContext(Dispatchers.IO) {
        val response = httpClient.delete("${SupabaseConfig.PROJECT_URL}/rest/v1/residences?id=eq.$residenceId") {
            header("apikey", SupabaseConfig.PUBLISHABLE_KEY)
            header("Authorization", "Bearer ${SupabaseConfig.PUBLISHABLE_KEY}")
        }
        if (!response.status.isSuccess()) {
            throw IllegalStateException(extractError(response.bodyAsText(), "Erro ao excluir residência."))
        }
    }

    suspend fun listenRealtimeChanges(scope: CoroutineScope, onRemoteChange: () -> Unit) {
        while (scope.isActive) {
            try {
                httpClient.webSocket(SupabaseConfig.REALTIME_WS_URL) {
                    val joinMsg = """
                        {
                          "topic": "realtime:public",
                          "event": "phx_join",
                          "payload": {
                            "config": {
                              "broadcast": {"self": false},
                              "presence": {"key": ""},
                              "postgres_changes": [
                                {"event": "*", "schema": "public", "table": "streets"},
                                {"event": "*", "schema": "public", "table": "residences"}
                              ]
                            }
                          },
                          "ref": "1"
                        }
                    """.trimIndent()
                    send(Frame.Text(joinMsg))

                    val heartbeatJob = launch {
                        var ref = 2
                        while (isActive) {
                            delay(25_000)
                            send(
                                Frame.Text(
                                    """{"topic":"phoenix","event":"heartbeat","payload":{},"ref":"$ref"}"""
                                )
                            )
                            ref++
                        }
                    }

                    try {
                        for (frame in incoming) {
                            if (frame is Frame.Text) {
                                val text = frame.readText()
                                val obj = runCatching { json.decodeFromString<JsonObject>(text) }.getOrNull()
                                val event = obj?.get("event")?.jsonPrimitive?.content
                                if (event == "postgres_changes") {
                                    onRemoteChange()
                                }
                            }
                        }
                    } finally {
                        heartbeatJob.cancel()
                    }
                }
            } catch (_: Exception) {
                // Retry connection with backoff
            }
            delay(5_000)
        }
    }
}
