package com.calory.app.ai

import com.anthropic.client.AnthropicClient
import com.anthropic.client.okhttp.AnthropicOkHttpClient
import com.anthropic.core.JsonValue
import com.anthropic.errors.AnthropicServiceException
import com.anthropic.errors.AnthropicIoException
import com.anthropic.errors.PermissionDeniedException
import com.anthropic.errors.RateLimitException
import com.anthropic.errors.UnauthorizedException
import com.anthropic.models.beta.AnthropicBeta
import com.anthropic.models.beta.messages.BetaBase64ImageSource
import com.anthropic.models.beta.messages.BetaContentBlockParam
import com.anthropic.models.beta.messages.BetaImageBlockParam
import com.anthropic.models.beta.messages.BetaJsonOutputFormat
import com.anthropic.models.beta.messages.BetaOutputConfig
import com.anthropic.models.beta.messages.BetaStopReason
import com.anthropic.models.beta.messages.BetaTextBlockParam
import com.anthropic.models.beta.messages.MessageCreateParams
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Duration
import java.util.Base64

/** What Claude returns for a food photo (mirrors the JSON schema below). */
@Serializable
data class FoodAnalysis(
    @SerialName("is_food") val isFood: Boolean,
    @SerialName("meal_title") val mealTitle: String,
    val items: List<AnalyzedItem>,
    val confidence: String,
    val notes: String,
)

@Serializable
data class AnalyzedItem(
    val name: String,
    val portion: String,
    val calories: Int,
    @SerialName("protein_g") val proteinG: Double,
    @SerialName("carbs_g") val carbsG: Double,
    @SerialName("fat_g") val fatG: Double,
)

class FoodAnalysisException(message: String, cause: Throwable? = null) : Exception(message, cause)

/**
 * Sends a food photo to Claude's vision API and gets back structured calorie/macro estimates.
 * The API key is supplied by the user in Settings; nothing is hardcoded.
 */
class FoodAnalyzer(
    private val apiKey: String,
    private val modelId: String,
) {
    private val json = Json { ignoreUnknownKeys = true }

    private val client: AnthropicClient = AnthropicOkHttpClient.builder()
        .apiKey(apiKey)
        .timeout(Duration.ofSeconds(120))
        .maxRetries(2)
        .build()

    /**
     * @param jpegBytes the photo, already downscaled (about 1024px on the long edge keeps cost low).
     * @param userHint optional text from the user, e.g. "large portion" or "no dressing".
     */
    fun analyze(jpegBytes: ByteArray, userHint: String? = null): FoodAnalysis {
        val b64 = Base64.getEncoder().encodeToString(jpegBytes)

        val prompt = buildString {
            append(
                "You are a nutrition assistant inside a calorie tracking app. " +
                    "Look at this photo and identify every distinct food and drink item. " +
                    "For each item estimate the portion actually visible (use plate, cutlery and hands for scale) " +
                    "and its calories and macronutrients for that portion. Prefer typical home or restaurant " +
                    "preparation when unsure, and account for visible oils, sauces and dressings. " +
                    "Give whole-number calories and grams to one decimal. " +
                    "meal_title is a short name for the whole meal (max 5 words). " +
                    "confidence is low, medium or high. notes is one short sentence on what most affects accuracy " +
                    "(for example hidden oil or uncertain portion). " +
                    "If the photo shows no food or drink, set is_food to false and return an empty items list."
            )
            if (!userHint.isNullOrBlank()) {
                append("\n\nExtra details from the user about this meal: ")
                append(userHint.trim())
            }
        }

        val builder = MessageCreateParams.builder()
            .model(modelId)
            .maxTokens(16000L)
            .outputConfig(
                BetaOutputConfig.builder()
                    .effort(BetaOutputConfig.Effort.MEDIUM)
                    .format(BetaJsonOutputFormat.builder().schema(schema()).build())
                    .build()
            )
            .addUserMessageOfContentBlockParams(
                listOf(
                    BetaContentBlockParam.ofImage(
                        BetaImageBlockParam.builder()
                            .source(
                                BetaBase64ImageSource.builder()
                                    .data(b64)
                                    .mediaType(BetaBase64ImageSource.MediaType.IMAGE_JPEG)
                                    .build()
                            )
                            .build()
                    ),
                    BetaContentBlockParam.ofText(BetaTextBlockParam.builder().text(prompt).build()),
                )
            )

        // Server-side refusal fallbacks are available for Opus 5.5 and Sonnet 5.5 (not Haiku).
        if (!modelId.startsWith("claude-haiku")) {
            builder.fallbacksDefault()
            builder.addBeta(AnthropicBeta.SERVER_SIDE_FALLBACK_2026_07_01)
        }

        val response = try {
            client.beta().messages().create(builder.build())
        } catch (e: UnauthorizedException) {
            throw FoodAnalysisException("Your API key was rejected. Check it in Settings.", e)
        } catch (e: PermissionDeniedException) {
            throw FoodAnalysisException("Your API key can't use this model. Try another model in Settings.", e)
        } catch (e: RateLimitException) {
            throw FoodAnalysisException("Too many requests right now. Wait a moment and try again.", e)
        } catch (e: AnthropicServiceException) {
            throw FoodAnalysisException("Claude API error (${e.statusCode()}). Please try again.", e)
        } catch (e: AnthropicIoException) {
            throw FoodAnalysisException("Network problem. Check your connection and try again.", e)
        }

        val stop = response.stopReason().orElse(null)
        if (stop == BetaStopReason.REFUSAL) {
            throw FoodAnalysisException("Claude couldn't analyze this photo. Try another photo or add the meal manually.")
        }
        if (stop == BetaStopReason.MAX_TOKENS) {
            throw FoodAnalysisException("The answer was cut off. Please try again.")
        }

        val text = response.content()
            .mapNotNull { block -> block.text().orElse(null)?.text() }
            .joinToString("")
            .trim()
        if (text.isEmpty()) throw FoodAnalysisException("Claude returned an empty answer. Please try again.")

        return try {
            json.decodeFromString(FoodAnalysis.serializer(), text)
        } catch (e: Exception) {
            throw FoodAnalysisException("Couldn't read Claude's answer. Please try again.", e)
        }
    }

    private fun schema(): BetaJsonOutputFormat.Schema {
        val str = mapOf("type" to "string")
        val num = mapOf("type" to "number")
        val item = mapOf(
            "type" to "object",
            "properties" to mapOf(
                "name" to str,
                "portion" to str,
                "calories" to mapOf("type" to "integer"),
                "protein_g" to num,
                "carbs_g" to num,
                "fat_g" to num,
            ),
            "required" to listOf("name", "portion", "calories", "protein_g", "carbs_g", "fat_g"),
            "additionalProperties" to false,
        )
        return BetaJsonOutputFormat.Schema.builder()
            .putAdditionalProperty("type", JsonValue.from("object"))
            .putAdditionalProperty(
                "properties",
                JsonValue.from(
                    mapOf(
                        "is_food" to mapOf("type" to "boolean"),
                        "meal_title" to str,
                        "items" to mapOf("type" to "array", "items" to item),
                        "confidence" to mapOf("type" to "string", "enum" to listOf("low", "medium", "high")),
                        "notes" to str,
                    )
                )
            )
            .putAdditionalProperty(
                "required",
                JsonValue.from(listOf("is_food", "meal_title", "items", "confidence", "notes"))
            )
            .putAdditionalProperty("additionalProperties", JsonValue.from(false))
            .build()
    }
}
