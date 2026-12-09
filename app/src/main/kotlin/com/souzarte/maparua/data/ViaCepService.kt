package com.souzarte.maparua.data

import android.content.Context
import com.souzarte.maparua.model.GroupedViaCepSuggestion
import com.souzarte.maparua.model.ViaCepCepEntry
import com.souzarte.maparua.model.ViaCepRawItem
import com.souzarte.maparua.util.formatCep
import com.souzarte.maparua.util.normalizeText
import com.souzarte.maparua.util.onlyDigits
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URLEncoder

@Serializable
private data class ViaCepCacheEntry(
    val ts: Long,
    val items: List<ViaCepRawItem>
)

data class ViaCepSearchResult(
    val suggestions: List<GroupedViaCepSuggestion>,
    val fromCache: Boolean = false,
    val offlineError: Boolean = false
)

data class ViaCepCepResult(
    val suggestion: GroupedViaCepSuggestion?,
    val offlineError: Boolean = false
)

class ViaCepService(
    private val context: Context,
    private val httpClient: HttpClient,
    private val json: Json
) {
    private val cacheFile: File get() = File(context.filesDir, "viacep_cache_v1.json")

    private fun loadCache(): MutableMap<String, ViaCepCacheEntry> {
        return try {
            if (!cacheFile.exists()) mutableMapOf()
            else json.decodeFromString<MutableMap<String, ViaCepCacheEntry>>(cacheFile.readText())
        } catch (_: Exception) {
            mutableMapOf()
        }
    }

    private fun saveCache(cache: MutableMap<String, ViaCepCacheEntry>) {
        try {
            if (cache.size > 80) {
                val toRemove = cache.entries.sortedBy { it.value.ts }.take(cache.size - 80).map { it.key }
                toRemove.forEach { cache.remove(it) }
            }
            cacheFile.writeText(json.encodeToString(cache))
        } catch (_: Exception) {
        }
    }

    fun groupResults(items: List<ViaCepRawItem>): List<GroupedViaCepSuggestion> {
        val map = LinkedHashMap<String, GroupedViaCepSuggestion>()
        for (item in items) {
            if (item.erro == true || item.logradouro.isBlank()) continue
            val uf = item.uf.uppercase()
            val key = "${normalizeText(item.logradouro)}|${normalizeText(item.bairro)}|${normalizeText(item.localidade)}|$uf"
            val formattedCep = formatCep(item.cep)
            val existing = map[key]
            if (existing != null) {
                if (existing.ceps.none { it.cep == formattedCep }) {
                    map[key] = existing.copy(
                        ceps = existing.ceps + ViaCepCepEntry(formattedCep, item.complemento)
                    )
                }
            } else {
                map[key] = GroupedViaCepSuggestion(
                    key = key,
                    logradouro = item.logradouro,
                    bairro = item.bairro.ifBlank { "Centro" },
                    localidade = item.localidade,
                    uf = uf,
                    ceps = listOf(ViaCepCepEntry(formattedCep, item.complemento))
                )
            }
        }
        return map.values.toList()
    }

    suspend fun searchByStreet(
        uf: String,
        city: String,
        streetQuery: String,
        isOnline: Boolean
    ): ViaCepSearchResult = withContext(Dispatchers.IO) {
        val cleanUf = uf.trim().uppercase()
        val cleanCity = city.trim()
        val cleanStreet = streetQuery.trim()
        if (cleanUf.length != 2 || cleanCity.length < 3 || cleanStreet.length < 3) {
            return@withContext ViaCepSearchResult(emptyList())
        }

        val cacheKey = "street:$cleanUf:${normalizeText(cleanCity)}:${normalizeText(cleanStreet)}"
        val cache = loadCache()

        if (!isOnline) {
            val cached = cache[cacheKey]
            return@withContext if (cached != null) {
                ViaCepSearchResult(groupResults(cached.items), fromCache = true)
            } else {
                ViaCepSearchResult(emptyList(), offlineError = true)
            }
        }

        try {
            val encUf = URLEncoder.encode(cleanUf, "UTF-8").replace("+", "%20")
            val encCity = URLEncoder.encode(cleanCity, "UTF-8").replace("+", "%20")
            val encStreet = URLEncoder.encode(cleanStreet, "UTF-8").replace("+", "%20")
            val url = "https://viacep.com.br/ws/$encUf/$encCity/$encStreet/json/"
            val response = httpClient.get(url)
            if (!response.status.isSuccess()) {
                throw IllegalStateException("ViaCEP HTTP ${response.status.value}")
            }
            val body = response.bodyAsText()
            val items = if (body.trimStart().startsWith("[")) {
                json.decodeFromString<List<ViaCepRawItem>>(body)
            } else {
                emptyList()
            }
            cache[cacheKey] = ViaCepCacheEntry(System.currentTimeMillis(), items)
            saveCache(cache)
            ViaCepSearchResult(groupResults(items))
        } catch (_: Exception) {
            val cached = cache[cacheKey]
            if (cached != null) {
                ViaCepSearchResult(groupResults(cached.items), fromCache = true)
            } else {
                ViaCepSearchResult(emptyList(), offlineError = !isOnline)
            }
        }
    }

    suspend fun searchByCep(rawCep: String, isOnline: Boolean): ViaCepCepResult = withContext(Dispatchers.IO) {
        val digits = onlyDigits(rawCep)
        if (digits.length != 8) return@withContext ViaCepCepResult(null)

        val cacheKey = "cep:$digits"
        val cache = loadCache()

        if (!isOnline) {
            val cached = cache[cacheKey]
            return@withContext if (cached != null) {
                ViaCepCepResult(groupResults(cached.items).firstOrNull())
            } else {
                ViaCepCepResult(null, offlineError = true)
            }
        }

        try {
            val response = httpClient.get("https://viacep.com.br/ws/$digits/json/")
            if (!response.status.isSuccess()) throw IllegalStateException("ViaCEP HTTP ${response.status.value}")
            val item = json.decodeFromString<ViaCepRawItem>(response.bodyAsText())
            if (item.erro == true || item.logradouro.isBlank()) {
                return@withContext ViaCepCepResult(null)
            }
            cache[cacheKey] = ViaCepCacheEntry(System.currentTimeMillis(), listOf(item))
            saveCache(cache)
            ViaCepCepResult(groupResults(listOf(item)).firstOrNull())
        } catch (_: Exception) {
            val cached = cache[cacheKey]
            if (cached != null) {
                ViaCepCepResult(groupResults(cached.items).firstOrNull())
            } else {
                ViaCepCepResult(null, offlineError = !isOnline)
            }
        }
    }
}
