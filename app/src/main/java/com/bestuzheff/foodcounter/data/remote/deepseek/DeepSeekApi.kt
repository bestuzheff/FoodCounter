package com.bestuzheff.foodcounter.data.remote.deepseek

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface DeepSeekApi {

    @POST("v1/tools/search")
    suspend fun search(
        @Header("Authorization") authorization: String,
        @Body body: DsSearchRequest,
    ): Response<DsSearchResponse>

    @POST("v1/tools/fetch")
    suspend fun fetch(
        @Header("Authorization") authorization: String,
        @Body body: DsFetchRequest,
    ): Response<DsFetchResponse>

    @POST("chat/completions")
    suspend fun chat(
        @Header("Authorization") authorization: String,
        @Body body: DsChatRequest,
    ): Response<DsChatResponse>
}

@Serializable
data class DsSearchRequest(
    val query: String,
    val count: Int = 8,
    @SerialName("need_content") val needContent: Boolean = true,
)

@Serializable
data class DsSearchResponse(
    val results: List<DsSearchResult> = emptyList(),
)

@Serializable
data class DsSearchResult(
    val title: String? = null,
    val url: String? = null,
    val snippet: String? = null,
    val summary: String? = null,
    val content: String? = null,
)

@Serializable
data class DsFetchRequest(
    val url: String,
)

@Serializable
data class DsFetchResponse(
    val title: String? = null,
    val content: String? = null,
)

@Serializable
data class DsChatRequest(
    val model: String,
    val messages: List<DsMessage>,
    val temperature: Double = 0.1,
    @SerialName("response_format") val responseFormat: DsResponseFormat? = null,
    @SerialName("max_tokens") val maxTokens: Int? = null,
)

@Serializable
data class DsResponseFormat(
    val type: String = "json_object",
)

@Serializable
data class DsMessage(
    val role: String,
    val content: String,
)

@Serializable
data class DsChatResponse(
    val choices: List<DsChoice> = emptyList(),
)

@Serializable
data class DsChoice(
    val message: DsMessage? = null,
)

@Serializable
data class AiProductDto(
    val found: Boolean = false,
    val name: String? = null,
    val brand: String? = null,
    val barcode: String? = null,
    val per100g: AiNutritionDto? = null,
    val servingGrams: Double? = null,
    val sourceUrl: String? = null,
    val confidence: Double? = null,
    val notes: String? = null,
)

@Serializable
data class AiNutritionDto(
    val kcal: Double? = null,
    val protein: Double? = null,
    val fat: Double? = null,
    val carbs: Double? = null,
)
