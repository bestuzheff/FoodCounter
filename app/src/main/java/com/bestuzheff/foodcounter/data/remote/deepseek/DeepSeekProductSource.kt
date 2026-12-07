package com.bestuzheff.foodcounter.data.remote.deepseek

import com.bestuzheff.foodcounter.data.settings.ApiKeyStore
import com.bestuzheff.foodcounter.data.settings.SettingsRepository
import com.bestuzheff.foodcounter.domain.model.Nutrition
import com.bestuzheff.foodcounter.domain.model.Product
import com.bestuzheff.foodcounter.domain.model.ProductSource
import com.bestuzheff.foodcounter.util.BarcodeUtils
import com.bestuzheff.foodcounter.util.NutritionValidator
import kotlinx.coroutines.flow.first
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

sealed interface AiLookupResult {
    data class Found(val product: Product, val notes: String? = null) : AiLookupResult
    data class NotFound(val message: String? = null) : AiLookupResult
}

sealed interface AiAvailability {
    data object Ready : AiAvailability
    data object Disabled : AiAvailability
    data object NoKey : AiAvailability
}

@Singleton
class DeepSeekProductSource @Inject constructor(
    private val api: DeepSeekApi,
    private val json: Json,
    private val settingsRepository: SettingsRepository,
    private val apiKeyStore: ApiKeyStore,
) {
    suspend fun availability(): AiAvailability {
        if (!settingsRepository.settings.first().aiEnabled) return AiAvailability.Disabled
        if (!apiKeyStore.hasKey()) return AiAvailability.NoKey
        return AiAvailability.Ready
    }

    suspend fun lookupByBarcode(barcode: String, nameHint: String? = null): AiLookupResult {
        val query = buildString {
            append(barcode)
            if (!nameHint.isNullOrBlank()) {
                append(' ')
                append(nameHint)
            }
            append(" калорийность белки жиры углеводы состав продукта")
        }
        return lookup(query = query, barcode = barcode, nameHint = nameHint)
    }

    suspend fun lookupByName(name: String): AiLookupResult =
        lookup(
            query = "$name калорийность на 100 г белки жиры углеводы",
            barcode = null,
            nameHint = name,
        )

    suspend fun testKey(): Result<Unit> {
        val key = apiKeyStore.getKey()
            ?: return Result.failure(IllegalStateException("Ключ DeepSeek не задан"))
        val settings = settingsRepository.settings.first()
        val response = runCatching {
            api.chat(
                authorization = "Bearer $key",
                body = DsChatRequest(
                    model = settings.aiModel,
                    messages = listOf(DsMessage("user", "Ответь одним словом: ok")),
                    temperature = 0.0,
                    maxTokens = 10,
                ),
            )
        }.getOrElse { return Result.failure(it) }
        return if (response.isSuccessful) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalStateException(httpErrorMessage(response.code(), response.errorBody()?.string())))
        }
    }

    private suspend fun lookup(
        query: String,
        barcode: String?,
        nameHint: String?,
    ): AiLookupResult {
        val key = apiKeyStore.getKey()
            ?: return AiLookupResult.NotFound("Ключ DeepSeek не задан. Добавьте его в настройках.")
        val settings = settingsRepository.settings.first()
        if (!settings.aiEnabled) {
            return AiLookupResult.NotFound("ИИ отключён в настройках.")
        }
        val authorization = "Bearer $key"

        val searchResponse = runCatching {
            api.search(
                authorization = authorization,
                body = DsSearchRequest(query = query, count = 8, needContent = true),
            )
        }.getOrElse {
            return AiLookupResult.NotFound("Ошибка сети при поиске: ${it.message ?: "нет соединения"}")
        }
        if (!searchResponse.isSuccessful) {
            return AiLookupResult.NotFound(
                httpErrorMessage(searchResponse.code(), searchResponse.errorBody()?.string())
            )
        }
        val results = searchResponse.body()?.results.orEmpty()
        if (results.isEmpty()) {
            return AiLookupResult.NotFound("Поиск не дал результатов.")
        }

        val initialContext = buildContext(results)
        val contextText = if (initialContext.length < MIN_CONTEXT_CHARS) {
            (initialContext + fetchAdditional(authorization, results)).take(MAX_CONTEXT_CHARS)
        } else {
            initialContext
        }
        val userPrompt = buildPrompt(query, barcode, nameHint, contextText)

        val chatResponse = runCatching {
            api.chat(
                authorization = authorization,
                body = DsChatRequest(
                    model = settings.aiModel,
                    messages = listOf(
                        DsMessage("system", SYSTEM_PROMPT),
                        DsMessage("user", userPrompt),
                    ),
                    temperature = 0.1,
                    responseFormat = DsResponseFormat(),
                ),
            )
        }.getOrElse {
            return AiLookupResult.NotFound("Ошибка сети при обращении к ИИ: ${it.message ?: "нет соединения"}")
        }
        if (!chatResponse.isSuccessful) {
            return AiLookupResult.NotFound(
                httpErrorMessage(chatResponse.code(), chatResponse.errorBody()?.string())
            )
        }
        val content = chatResponse.body()?.choices?.firstOrNull()?.message?.content
            ?: return AiLookupResult.NotFound("ИИ вернул пустой ответ.")

        val dto = parseDto(content)
            ?: return AiLookupResult.NotFound("ИИ вернул ответ в неверном формате.")

        return dtoToResult(dto, barcode, results)
    }

    private fun dtoToResult(
        dto: AiProductDto,
        inputBarcode: String?,
        results: List<DsSearchResult>,
    ): AiLookupResult {
        if (!dto.found) {
            return AiLookupResult.NotFound(dto.notes ?: "ИИ не нашёл достоверных данных.")
        }
        val nutritionDto = dto.per100g
            ?: return AiLookupResult.NotFound("ИИ не вернул пищевую ценность.")
        val kcal = nutritionDto.kcal
        val protein = nutritionDto.protein
        val fat = nutritionDto.fat
        val carbs = nutritionDto.carbs
        if (kcal == null || protein == null || fat == null || carbs == null) {
            return AiLookupResult.NotFound("ИИ вернул неполные данные о КБЖУ.")
        }
        val nutrition = Nutrition(kcal, protein, fat, carbs)
        if (!NutritionValidator.inReasonableRange(nutrition)) {
            return AiLookupResult.NotFound("ИИ вернул значения вне допустимых границ.")
        }
        if (!NutritionValidator.isConsistent(nutrition)) {
            return AiLookupResult.NotFound("ИИ вернул противоречивые данные: калории не сходятся с БЖУ.")
        }

        val name = dto.name?.trim()?.takeIf { it.isNotEmpty() }
            ?: return AiLookupResult.NotFound("ИИ не указал название продукта.")
        val barcode = inputBarcode
            ?: dto.barcode?.let { BarcodeUtils.normalize(it) }
        val now = System.currentTimeMillis()

        return AiLookupResult.Found(
            product = Product(
                barcode = barcode,
                name = name,
                brand = dto.brand?.trim()?.takeIf { it.isNotEmpty() },
                kcal100 = nutrition.kcal,
                protein100 = nutrition.protein,
                fat100 = nutrition.fat,
                carbs100 = nutrition.carbs,
                source = ProductSource.AI,
                aiConfidence = dto.confidence?.let { raw ->
                    val normalized = if (raw > 1.0) raw / 100.0 else raw
                    normalized.coerceIn(0.0, 1.0)
                },
                sourceUrl = dto.sourceUrl?.takeIf { it.startsWith("http") }
                    ?: results.firstOrNull()?.url,
                createdAt = now,
                updatedAt = now,
            ),
            notes = dto.notes?.takeIf { it.isNotBlank() },
        )
    }

    private fun parseDto(content: String): AiProductDto? {
        val start = content.indexOf('{')
        val end = content.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        val candidate = content.substring(start, end + 1)
        return runCatching { json.decodeFromString<AiProductDto>(candidate) }.getOrNull()
    }

    private suspend fun fetchAdditional(
        authorization: String,
        results: List<DsSearchResult>,
    ): String {
        val builder = StringBuilder()
        val urls = results.mapNotNull { it.url }
            .filter { it.startsWith("http") }
            .distinct()
            .take(2)
        urls.forEach { url ->
            val response = runCatching {
                api.fetch(authorization, DsFetchRequest(url))
            }.getOrNull() ?: return@forEach
            if (!response.isSuccessful) return@forEach
            val body = response.body() ?: return@forEach
            val content = body.content?.takeIf { it.isNotBlank() } ?: return@forEach
            builder.append("\n[Дополнительно] ")
                .append(body.title?.takeIf { it.isNotBlank() } ?: url)
                .append('\n')
            builder.append("URL: ").append(url).append('\n')
            builder.append(content.take(4000)).append('\n')
        }
        return builder.toString()
    }

    private fun buildContext(results: List<DsSearchResult>): String {
        val builder = StringBuilder()
        results.take(6).forEachIndexed { index, result ->
            if (builder.length > MAX_CONTEXT_CHARS) return@forEachIndexed
            builder.append('[').append(index + 1).append("] ")
                .append(result.title?.takeIf { it.isNotBlank() } ?: "Без названия")
                .append('\n')
            result.url?.let { builder.append("URL: ").append(it).append('\n') }
            result.summary?.takeIf { it.isNotBlank() }?.let {
                builder.append(it.take(800)).append('\n')
            }
            result.snippet?.takeIf { it.isNotBlank() }?.let {
                builder.append(it.take(500)).append('\n')
            }
            result.content?.takeIf { it.isNotBlank() }?.let {
                builder.append(it.take(3500)).append('\n')
            }
            builder.append('\n')
        }
        return builder.take(MAX_CONTEXT_CHARS).toString()
    }

    private fun buildPrompt(
        query: String,
        barcode: String?,
        nameHint: String?,
        context: String,
    ): String = buildString {
        appendLine("Найди данные о пищевой ценности продукта по результатам веб-поиска.")
        appendLine()
        appendLine("Запрос: $query")
        appendLine("Штрихкод: ${barcode ?: "не указан"}")
        appendLine("Название-подсказка: ${nameHint ?: "не указано"}")
        appendLine()
        appendLine("Результаты поиска:")
        appendLine(context)
        appendLine()
        appendLine("Правила:")
        appendLine("- Нужны калории, белки, жиры и углеводы строго на 100 г продукта.")
        appendLine("- Если в источнике значения на порцию или упаковку — пересчитай на 100 г и отметь это в notes.")
        appendLine("- Не выдумывай данные. Если достоверных данных нет, верни {\"found\": false}.")
        appendLine("- Если продукт найден, укажи confidence от 0 до 1 и sourceUrl страницы с данными.")
        appendLine("- Ответ — только валидный JSON без markdown и пояснений:")
        appendLine(
            "{\"found\":true,\"name\":\"Название\",\"brand\":null,\"barcode\":null," +
                "\"per100g\":{\"kcal\":0,\"protein\":0,\"fat\":0,\"carbs\":0}," +
                "\"servingGrams\":null,\"sourceUrl\":\"https://...\",\"confidence\":0.0,\"notes\":null}"
        )
    }

    private fun httpErrorMessage(code: Int, body: String?): String = when (code) {
        401 -> "Неверный API-ключ DeepSeek (401)."
        402 -> "Недостаточно средств на счёте DeepSeek (402)."
        429 -> "Превышен лимит запросов DeepSeek (429). Попробуйте позже."
        else -> "Ошибка DeepSeek: HTTP $code${body?.take(200)?.let { ": $it" } ?: ""}"
    }

    private companion object {
        const val MAX_CONTEXT_CHARS = 18_000
        const val MIN_CONTEXT_CHARS = 2_500
        const val SYSTEM_PROMPT =
            "Ты — точный модуль извлечения пищевой ценности. Ты не выдумываешь данные. " +
                "Отвечай только валидным JSON."
    }
}
