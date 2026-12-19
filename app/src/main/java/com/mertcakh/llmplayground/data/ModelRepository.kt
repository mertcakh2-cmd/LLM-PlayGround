package com.mertcakh.llmplayground.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ModelInfo(
    val id: String,
    val name: String,
    val publisher: String,
    val downloads: Long,
    val likes: Long,
    val pipeline: String,
    val tags: List<String>,
    val iconUrl: String,
    val lastModified: String
)

class ModelRepository {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(35, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()

    suspend fun fetchModels(limit: Int = 100, search: String = ""): List<ModelInfo> =
        withContext(Dispatchers.IO) {
            val safeLimit = limit.coerceIn(1, 200)
            val encoded = java.net.URLEncoder.encode(search.trim(), "UTF-8")
            val url = buildString {
                append("https://huggingface.co/api/models?pipeline_tag=text-generation")
                append("&sort=downloads&direction=-1&limit=$safeLimit&full=true")
                if (search.isNotBlank()) append("&search=$encoded")
            }
            val request = Request.Builder().url(url)
                .header("Accept", "application/json")
                .header("User-Agent", "LLM-PlayGround-Android/2.0")
                .get().build()

            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    throw IOException("Hugging Face returned HTTP ${response.code}. Try again in a moment.")
                }
                val array = JSONArray(body)
                buildList {
                    for (i in 0 until array.length()) {
                        val item = array.optJSONObject(i) ?: continue
                        val id = item.optString("id").takeIf { it.isNotBlank() } ?: continue
                        val publisher = id.substringBefore('/')
                        val tagsArray = item.optJSONArray("tags") ?: JSONArray()
                        val tags = buildList {
                            for (j in 0 until minOf(tagsArray.length(), 8)) {
                                tagsArray.optString(j).takeIf(String::isNotBlank)?.let(::add)
                            }
                        }
                        add(ModelInfo(
                            id = id,
                            name = id.substringAfter('/', id).replace('-', ' ').replace('_', ' '),
                            publisher = publisher,
                            downloads = item.optLong("downloads", 0L),
                            likes = item.optLong("likes", 0L),
                            pipeline = item.optString("pipeline_tag", "text-generation"),
                            tags = tags,
                            iconUrl = publisherIcon(publisher),
                            lastModified = item.optString("lastModified", "")
                        ))
                    }
                }
            }
        }

    private fun publisherIcon(publisher: String): String {
        val slug = when (publisher.lowercase()) {
            "meta-llama", "facebook" -> "meta"
            "google", "google-t5", "google-bert" -> "google"
            "microsoft" -> "microsoft"
            "mistralai" -> "mistral"
            "deepseek-ai" -> "deepseek"
            "qwen", "alibaba" -> "alibabacloud"
            "openai" -> "openai"
            "ibm-granite", "ibm" -> "ibm"
            "cohere", "cohereforai" -> "cohere"
            "stabilityai" -> "stabilityai"
            "huggingfacetb", "huggingfaceh4", "huggingface" -> "huggingface"
            "01-ai" -> "01ai"
            "tiiuae" -> "huggingface"
            else -> "huggingface"
        }
        return "https://cdn.simpleicons.org/$slug"
    }
}
