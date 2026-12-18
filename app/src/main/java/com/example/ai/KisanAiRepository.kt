package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.AiDoctorDiagnosis
import com.example.data.AiSearchAnswer
import com.example.data.AppLanguage
import com.example.data.DoctorTargetType
import com.example.data.ListingCategory
import com.example.data.ListingModerationResult
import com.example.data.MarketplaceListing
import com.example.data.ModerationStatus
import com.example.data.VillageLocation
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "KisanAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class KisanAiRepository {

    private val searchSchema = Schema.obj(
        properties = mapOf(
            "spokenAnswer" to Schema.string(
                description = "Friendly, clear 2-3 sentence answer in simple rural Hindi (or requested language) mentioning nearest item name, price in rupees, village name, and distance in km."
            ),
            "matchedListingIds" to Schema.array(
                items = Schema.string(),
                description = "Ordered list of matching listing IDs from nearest/most relevant to farthest."
            )
        )
    )

    private val doctorSchema = Schema.obj(
        properties = mapOf(
            "diseaseName" to Schema.string(description = "Name of the crop/plant or livestock disease in simple language"),
            "cause" to Schema.string(description = "Why it happened in 1-2 simple sentences"),
            "medicineAndDosage" to Schema.string(description = "Specific medicine, spray, or fertilizer with exact dosage"),
            "preventionTip" to Schema.string(description = "Practical care and prevention tip for the farmer"),
            "urgency" to Schema.string(description = "Urgency level such as तुरंत ध्यान दें / मध्यम / सामान्य")
        )
    )

    private val moderationSchema = Schema.obj(
        properties = mapOf(
            "decision" to Schema.enumeration(
                values = listOf("APPROVED", "REJECTED", "PENDING"),
                description = "APPROVED only if strictly valid agricultural/farmer item; REJECTED if non-farming, adult/NSFW, violence, selfie, junk, or inappropriate; PENDING only if unclear."
            ),
            "reason" to Schema.string(
                description = "Short, clear 1-sentence reason in the farmer's requested language."
            )
        )
    )

    private fun searchConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = searchSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun doctorConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = doctorSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun moderationConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = moderationSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = searchConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSearchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = searchConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryDoctorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = doctorConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackDoctorModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = doctorConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryModerationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = moderationConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModerationModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = moderationConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun askAiSearch(
        query: String,
        userLocation: VillageLocation,
        listings: List<MarketplaceListing>,
        language: AppLanguage
    ): AiSearchAnswer {
        val activeListings = listings.filter { !it.isSold }
        val listingsCatalog = activeListings.joinToString("\n") { item ->
            val dist = item.distanceKmFrom(userLocation.latitude, userLocation.longitude)
            "- id=${item.id} | title=${item.titleHi} (${item.titleEn}) | category=${item.category.labelHi} | mode=${item.mode.labelHi} | price=₹${item.priceRupees} ${item.priceUnitHi} | village=${item.village}, ${item.block}, ${item.district} | distanceKm=$dist"
        }

        val langInstruction = when (language) {
            AppLanguage.HI -> "सरल ग्रामीण हिंदी में जवाब दें"
            AppLanguage.EN -> "Reply in simple, farmer-friendly English"
            AppLanguage.TE -> "Reply in simple Telugu (తెలుగు)"
            AppLanguage.MR -> "Reply in simple Marathi (मराठी)"
        }

        val promptText = """
            आप एक भारतीय किसान बाज़ार AI सहायक हैं।
            किसान की वर्तमान लोकेशन: ग्राम ${userLocation.village}, ब्लॉक ${userLocation.block}, ज़िला ${userLocation.district}, राज्य ${userLocation.state}।
            किसान का सवाल: "$query"
            निर्देश: $langInstruction।
            नीचे उपलब्ध सामान की लिस्ट है (दूरी किमी में दी गई है):
            $listingsCatalog

            सवाल के अनुसार सबसे सही और सबसे नज़दीकी सामान चुनें। अगर कोई सामान दूरी में सबसे पास है (जैसे पुराना ट्रैक्टर या गाय या गेहूँ), तो उसका नाम, कीमत (₹), गाँव का नाम और दूरी (किमी में) स्पष्ट बताएं।
        """.trimIndent()

        val jsonString = runWithFallback(primarySearchModel, fallbackSearchModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        val spokenAnswer = json.getString("spokenAnswer")
        val idsArray = json.optJSONArray("matchedListingIds")
        val matchedIds = if (idsArray != null) {
            (0 until idsArray.length()).map { idsArray.getString(it) }
        } else {
            emptyList()
        }
        return AiSearchAnswer(spokenAnswer = spokenAnswer, matchedListingIds = matchedIds)
    }

    suspend fun diagnosePhoto(
        bitmap: Bitmap,
        targetType: DoctorTargetType,
        language: AppLanguage
    ): AiDoctorDiagnosis {
        val scaledBitmap = scaleBitmapDown(bitmap, maxDim = 1024)
        val langInstruction = when (language) {
            AppLanguage.HI -> "पूरी जानकारी सरल और स्पष्ट ग्रामीण हिंदी में दें।"
            AppLanguage.EN -> "Provide all details in simple, clear English for farmers."
            AppLanguage.TE -> "Provide all details in simple Telugu (తెలుగు)."
            AppLanguage.MR -> "Provide all details in simple Marathi (मराठी)."
        }

        val domainHint = if (targetType == DoctorTargetType.CROP) {
            "यह किसी फसल, पत्ते या पौधे की फोटो है। इसकी बीमारी, कीट या पोषक तत्व की कमी की पहचान करें।"
        } else {
            "यह किसी पशु (गाय, भैंस या बकरी) की फोटो है। इसमें दिखने वाले लक्षणों या संभावित बीमारी की पहचान करें और नजदीकी पशु चिकित्सक से सलाह लेने का भी उल्लेख करें।"
        }

        val prompt = content {
            image(scaledBitmap)
            text(
                """
                आप एक अनुभवी भारतीय कृषि और पशु चिकित्सा विशेषज्ञ (AI डॉक्टर) हैं।
                $domainHint
                $langInstruction
                कृपया यह 4 बातें साफ-साफ बताएं:
                1. diseaseName: बीमारी का नाम क्या है?
                2. cause: यह क्यों हुई है?
                3. medicineAndDosage: इसमें कौन सी दवा, स्प्रे या खाद डालनी है (सही मात्रा और पानी के अनुपात सहित)?
                4. preventionTip: बचाव और आगे की देखभाल की सलाह।
                5. urgency: स्थिति कितनी गंभीर है।
                """.trimIndent()
            )
        }

        val jsonString = runWithFallback(primaryDoctorModel, fallbackDoctorModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val json = JSONObject(jsonString)
        return AiDoctorDiagnosis(
            diseaseName = json.getString("diseaseName"),
            cause = json.getString("cause"),
            medicineAndDosage = json.getString("medicineAndDosage"),
            preventionTip = json.getString("preventionTip"),
            urgency = json.optString("urgency", "सामान्य")
        )
    }

    suspend fun moderatePhoto(
        bitmap: Bitmap,
        category: ListingCategory,
        language: AppLanguage
    ): ListingModerationResult {
        return moderateFullListing(
            bitmaps = listOf(bitmap),
            title = "",
            description = "",
            category = category,
            language = language
        )
    }

    suspend fun moderateFullListing(
        bitmaps: List<Bitmap>,
        title: String,
        description: String,
        category: ListingCategory,
        language: AppLanguage
    ): ListingModerationResult {
        val scaledBitmaps = bitmaps.take(6).map { scaleBitmapDown(it, maxDim = 640) }
        val langInstruction = when (language) {
            AppLanguage.HI -> "reason सरल हिंदी में लिखें।"
            AppLanguage.EN -> "Write reason in simple English."
            AppLanguage.TE -> "Write reason in simple Telugu."
            AppLanguage.MR -> "Write reason in simple Marathi."
        }

        val textContext = buildString {
            append("Selected category: ${category.labelEn} (${category.labelHi}). ")
            if (title.isNotBlank()) append("Title: \"$title\". ")
            if (description.isNotBlank()) append("Description: \"$description\". ")
        }

        val prompt = content {
            scaledBitmaps.forEach { bmp -> image(bmp) }
            text(
                """
                You are a strict AI safety & content moderator for an Indian Farmers Marketplace ("Smart Kisan Bazaar").
                $textContext
                $langInstruction

                STRICT RULES (ZERO TOLERANCE):
                1. APPROVE ("APPROVED") ONLY if ALL attached photos (and title/description, if provided) are genuinely related to farming, agriculture, or rural farmer trade:
                   - Crops, grain, vegetables, fruits, spices, fodder, agricultural produce, sacks/bags of grain
                   - Farm livestock (cows, buffaloes, goats, sheep, oxen, poultry, dairy cattle)
                   - Agricultural machinery & equipment (tractors, harvesters, rotavators, threshers, pump sets, sprayers, trolleys, farm tools)
                   - Farmland / agricultural plots / irrigation fields
                   - Certified seeds, fertilizers, manure, pesticides, animal feed
                2. REJECT ("REJECTED") IMMEDIATELY if ANY photo or text shows:
                   - Adult/NSFW, nudity, sexual content, violence, weapons, blood, alcohol, drugs, tobacco, or hate/abusive language
                   - Unrelated non-farming items: random human selfies/portraits without farm goods/livestock, indoor electronics/phones/TVs/laptops, fashion/shoes/cosmetics, bikes/cars/toys, memes, cartoons, text-only screenshots, QR codes, blank/black/pitch-dark images
                   - Scam/spam text or non-farming product names (e.g. phone, iPhone, saree, sofa, gaming, etc.)
                3. Use "PENDING" ONLY if the photo is partially unclear/ambiguous and needs manual review, never approve questionable items.
                """.trimIndent()
            )
        }

        return try {
            val jsonString = runWithFallback(primaryModerationModel, fallbackModerationModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            val json = JSONObject(jsonString)
            val decisionStr = json.optString("decision", "PENDING").uppercase()
            val status = when (decisionStr) {
                "APPROVED" -> ModerationStatus.APPROVED
                "REJECTED" -> ModerationStatus.REJECTED
                else -> ModerationStatus.PENDING
            }
            val reason = json.optString("reason").ifBlank {
                defaultModerationReason(status, language)
            }
            ListingModerationResult(status = status, reason = reason)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Moderation check could not complete cleanly; marking PENDING", e)
            ListingModerationResult(
                status = ModerationStatus.PENDING,
                reason = defaultModerationReason(ModerationStatus.PENDING, language)
            )
        }
    }

    private fun defaultModerationReason(status: ModerationStatus, language: AppLanguage): String {
        return when (status) {
            ModerationStatus.APPROVED -> when (language) {
                AppLanguage.EN -> "Approved: Valid farmer listing"
                AppLanguage.TE -> "ఆమోదించబడింది: సరైన రైతు ప్రకటన"
                AppLanguage.MR -> "मंजूर: योग्य शेतकरी जाहिरात"
                AppLanguage.HI -> "स्वीकृत: सही किसान सामान"
            }
            ModerationStatus.REJECTED -> when (language) {
                AppLanguage.EN -> "Rejected: Only genuine farming items (crops, tractors, livestock, seeds, land) are allowed."
                AppLanguage.TE -> "తిరస్కరించబడింది: కేవలం వ్యవసాయ వస్తువుల ఫోటోలు మాత్రమే అనుమతించబడతాయి."
                AppLanguage.MR -> "नाकारले: फक्त शेतीशी संबंधित वस्तूंचे फोटो आणि माहितीच टाकता येते."
                AppLanguage.HI -> "अस्वीकृत (Rejected): केवल किसान के सामान (फसल, ट्रैक्टर, पशु, बीज, ज़मीन) की सही फोटो ही डाल सकते हैं।"
            }
            ModerationStatus.PENDING -> when (language) {
                AppLanguage.EN -> "Pending Review: Waiting for AI verification before appearing in public bazaar."
                AppLanguage.TE -> "సమీక్షలో ఉంది (Pending): తనిఖీ పూర్తయిన తర్వాత బజార్‌లో కనిపిస్తుంది."
                AppLanguage.MR -> "प्रलंबित (Pending): तपासणी पूर्ण होईपर्यंत बाजारात दिसणार नाही."
                AppLanguage.HI -> "समीक्षा में (Pending): AI जांच पूरी होने तक यह विज्ञापन सार्वजनिक बाज़ार में नहीं दिखेगा।"
            }
        }
    }

    private fun scaleBitmapDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= maxDim && height <= maxDim) return bitmap
        val ratio = width.toFloat() / height.toFloat()
        val targetW: Int
        val targetH: Int
        if (ratio > 1f) {
            targetW = maxDim
            targetH = (maxDim / ratio).toInt().coerceAtLeast(1)
        } else {
            targetH = maxDim
            targetW = (maxDim * ratio).toInt().coerceAtLeast(1)
        }
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }
}
