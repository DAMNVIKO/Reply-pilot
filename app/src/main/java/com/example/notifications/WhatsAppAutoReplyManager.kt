package com.example.notifications

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.core.AutoReplyMatcher
import com.example.core.CurrencyFormat
import com.example.data.model.AutoReplyMode
import com.example.data.model.AutoReplyRule
import com.example.data.model.Business
import com.example.data.model.Product
import com.example.data.model.ReplyTone
import com.example.data.model.TriggerMatchType
import com.example.data.repository.AiProviderAdapter
import com.example.data.repository.FirebaseGeminiAiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import java.util.UUID

data class WhatsAppLiveConfig(
    val enabled: Boolean = false,
    val smartFallbackEnabled: Boolean = true,
    val ignoreGroupChats: Boolean = true,
    val cooldownSeconds: Int = 60,
    val customFallbackMessage: String = ""
)

data class WhatsAppLiveReplyLogEntry(
    val id: String,
    val sender: String,
    val incomingMessage: String,
    val replySent: String,
    val matchedRuleName: String,
    val replySource: String,
    val packageName: String,
    val dispatchedViaNotification: Boolean,
    val timestampMillis: Long
)

data class WhatsAppWorkspaceSnapshot(
    val business: Business,
    val products: List<Product>,
    val rules: List<AutoReplyRule>,
    val updatedAtMillis: Long
)

data class ResolvedWhatsAppReply(
    val replyText: String,
    val matchedRuleName: String,
    val replySource: String,
    val usedGemini: Boolean
)

object WhatsAppAutoReplyManager {

    private const val PREFS_NAME = "replypilot_wa_auto_reply"
    private const val KEY_ENABLED = "live_wa_enabled"
    private const val KEY_SMART_FALLBACK = "live_wa_smart_fallback"
    private const val KEY_IGNORE_GROUPS = "live_wa_ignore_groups"
    private const val KEY_COOLDOWN_SECONDS = "live_wa_cooldown_sec"
    private const val KEY_FALLBACK_MESSAGE = "live_wa_fallback_message"
    private const val KEY_SNAPSHOT_JSON = "live_wa_snapshot_json"
    private const val KEY_LOGS_JSON = "live_wa_logs_json"
    private const val KEY_SENDER_COOLDOWNS_JSON = "live_wa_sender_cooldowns"

    private const val MAX_LOG_ENTRIES = 30
    private const val AI_TIMEOUT_MS = 14_000L

    private val _logsFlow = MutableStateFlow<List<WhatsAppLiveReplyLogEntry>>(emptyList())
    val logsFlow: StateFlow<List<WhatsAppLiveReplyLogEntry>> = _logsFlow.asStateFlow()

    fun loadConfig(context: Context): WhatsAppLiveConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return WhatsAppLiveConfig(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            smartFallbackEnabled = prefs.getBoolean(KEY_SMART_FALLBACK, true),
            ignoreGroupChats = prefs.getBoolean(KEY_IGNORE_GROUPS, true),
            cooldownSeconds = prefs.getInt(KEY_COOLDOWN_SECONDS, 60).coerceIn(15, 3600),
            customFallbackMessage = prefs.getString(KEY_FALLBACK_MESSAGE, "").orEmpty()
        )
    }

    fun saveConfig(context: Context, config: WhatsAppLiveConfig): WhatsAppLiveConfig {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_ENABLED, config.enabled)
            .putBoolean(KEY_SMART_FALLBACK, config.smartFallbackEnabled)
            .putBoolean(KEY_IGNORE_GROUPS, config.ignoreGroupChats)
            .putInt(KEY_COOLDOWN_SECONDS, config.cooldownSeconds.coerceIn(15, 3600))
            .putString(KEY_FALLBACK_MESSAGE, config.customFallbackMessage.trim().take(500))
            .apply()
        return loadConfig(context)
    }

    fun isOnline(context: Context): Boolean {
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun saveWorkspaceSnapshot(
        context: Context,
        business: Business,
        products: List<Product>,
        rules: List<AutoReplyRule>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val root = JSONObject().apply {
            put("updatedAtMillis", nowMillis)
            put("business", JSONObject().apply {
                put("id", business.id)
                put("name", business.name)
                put("category", business.category)
                put("state", business.state ?: "Lagos")
                put("currency", business.currency)
                put("address", business.address.orEmpty())
                put("phone", business.phone.orEmpty())
                put("whatsappNumber", business.whatsappNumber.orEmpty())
                put("bankName", business.bankName.orEmpty())
                put("accountName", business.accountName.orEmpty())
                put("accountNumber", business.accountNumber.orEmpty())
                put("defaultAiTone", business.defaultAiTone ?: ReplyTone.FRIENDLY.name)
                put("customBrandVoice", business.customBrandVoice.orEmpty())
                put("businessInstructions", business.businessInstructions.orEmpty())
                put("defaultDeliveryFeeKobo", business.defaultDeliveryFeeKobo ?: 0L)
                put("deliveryAreas", JSONArray(business.deliveryAreas.orEmpty()))
            })
            put("products", JSONArray().apply {
                products.take(80).forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("name", p.name)
                        put("sku", p.sku)
                        put("category", p.category)
                        put("sellingPriceKobo", p.sellingPriceKobo)
                        put("availableQty", p.availableQty)
                        put("lowStockThreshold", p.lowStockThreshold)
                    })
                }
            })
            put("rules", JSONArray().apply {
                rules.take(60).forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("businessId", r.businessId)
                        put("ruleName", r.ruleName)
                        put("triggerKeywords", JSONArray(r.triggerKeywords))
                        put("matchType", r.matchType)
                        put("replyMode", r.replyMode)
                        put("tone", r.tone)
                        put("aiInstruction", r.aiInstruction.orEmpty())
                        put("responseTemplate", r.responseTemplate)
                        put("enabled", r.enabled)
                        put("onlyAfterHours", r.onlyAfterHours)
                        put("handoverAfterReply", r.handoverAfterReply)
                        put("priority", r.priority)
                    })
                }
            })
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SNAPSHOT_JSON, root.toString()).apply()
    }

    fun loadWorkspaceSnapshot(context: Context): WhatsAppWorkspaceSnapshot? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SNAPSHOT_JSON, null)?.takeIf { it.isNotBlank() } ?: return null
        return runCatching {
            val root = JSONObject(raw)
            val bObj = root.getJSONObject("business")
            val areas = mutableListOf<String>()
            val areaArr = bObj.optJSONArray("deliveryAreas")
            if (areaArr != null) {
                for (i in 0 until areaArr.length()) {
                    areaArr.optString(i).takeIf { it.isNotBlank() }?.let { areas += it }
                }
            }
            val business = Business(
                id = bObj.optString("id"),
                name = bObj.optString("name", "Our Store"),
                category = bObj.optString("category", "Retail"),
                state = bObj.optString("state", "Lagos").ifBlank { "Lagos" },
                currency = bObj.optString("currency", "₦").ifBlank { "₦" },
                address = bObj.optString("address").ifBlank { null },
                phone = bObj.optString("phone").ifBlank { null },
                whatsappNumber = bObj.optString("whatsappNumber").ifBlank { null },
                bankName = bObj.optString("bankName").ifBlank { null },
                accountName = bObj.optString("accountName").ifBlank { null },
                accountNumber = bObj.optString("accountNumber").ifBlank { null },
                defaultAiTone = bObj.optString("defaultAiTone", ReplyTone.FRIENDLY.name),
                customBrandVoice = bObj.optString("customBrandVoice").ifBlank { null },
                businessInstructions = bObj.optString("businessInstructions").ifBlank { null },
                defaultDeliveryFeeKobo = bObj.optLong("defaultDeliveryFeeKobo", 0L),
                deliveryAreas = areas
            )
            val products = mutableListOf<Product>()
            val pArr = root.optJSONArray("products")
            if (pArr != null) {
                for (i in 0 until pArr.length()) {
                    val o = pArr.optJSONObject(i) ?: continue
                    products += Product(
                        id = o.optString("id"),
                        name = o.optString("name"),
                        sku = o.optString("sku"),
                        category = o.optString("category"),
                        sellingPriceKobo = o.optLong("sellingPriceKobo", 0L),
                        availableQty = o.optLong("availableQty", 0L),
                        lowStockThreshold = o.optLong("lowStockThreshold", 3L)
                    )
                }
            }
            val rules = mutableListOf<AutoReplyRule>()
            val rArr = root.optJSONArray("rules")
            if (rArr != null) {
                for (i in 0 until rArr.length()) {
                    val o = rArr.optJSONObject(i) ?: continue
                    val kwList = mutableListOf<String>()
                    val kwArr = o.optJSONArray("triggerKeywords")
                    if (kwArr != null) {
                        for (k in 0 until kwArr.length()) {
                            kwArr.optString(k).takeIf { it.isNotBlank() }?.let { kwList += it }
                        }
                    }
                    rules += AutoReplyRule(
                        id = o.optString("id"),
                        businessId = o.optString("businessId"),
                        ruleName = o.optString("ruleName"),
                        triggerKeywords = kwList,
                        matchType = o.optString("matchType", TriggerMatchType.KEYWORDS.name),
                        replyMode = o.optString("replyMode", AutoReplyMode.GEMINI_DYNAMIC.name),
                        tone = o.optString("tone", ReplyTone.FRIENDLY.name),
                        aiInstruction = o.optString("aiInstruction").ifBlank { null },
                        responseTemplate = o.optString("responseTemplate"),
                        enabled = o.optBoolean("enabled", true),
                        onlyAfterHours = o.optBoolean("onlyAfterHours", false),
                        handoverAfterReply = o.optBoolean("handoverAfterReply", false),
                        priority = o.optLong("priority", 10L)
                    )
                }
            }
            WhatsAppWorkspaceSnapshot(
                business = business,
                products = products,
                rules = rules,
                updatedAtMillis = root.optLong("updatedAtMillis", 0L)
            )
        }.getOrNull()
    }

    fun isSenderInCooldown(
        context: Context,
        senderKey: String,
        cooldownSeconds: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        val normalized = senderKey.trim().lowercase()
        if (normalized.isEmpty()) return false
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_SENDER_COOLDOWNS_JSON, null) ?: return false
        val obj = runCatching { JSONObject(raw) }.getOrNull() ?: return false
        val lastSent = obj.optLong(normalized, 0L)
        return lastSent > 0L && (nowMillis - lastSent) < cooldownSeconds * 1000L
    }

    fun markSenderReplied(
        context: Context,
        senderKey: String,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val normalized = senderKey.trim().lowercase()
        if (normalized.isEmpty()) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val obj = runCatching {
            JSONObject(prefs.getString(KEY_SENDER_COOLDOWNS_JSON, "{}") ?: "{}")
        }.getOrElse { JSONObject() }
        obj.put(normalized, nowMillis)
        // Prune entries older than 24 hours so prefs stay tiny
        val cutoff = nowMillis - 24L * 60L * 60L * 1000L
        val keys = obj.keys().asSequence().toList()
        keys.forEach { k ->
            if (obj.optLong(k, 0L) < cutoff) obj.remove(k)
        }
        prefs.edit().putString(KEY_SENDER_COOLDOWNS_JSON, obj.toString()).apply()
    }

    fun loadLogs(context: Context): List<WhatsAppLiveReplyLogEntry> {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LOGS_JSON, null)?.takeIf { it.isNotBlank() } ?: run {
            _logsFlow.value = emptyList()
            return emptyList()
        }
        val parsed = runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        WhatsAppLiveReplyLogEntry(
                            id = o.optString("id"),
                            sender = o.optString("sender"),
                            incomingMessage = o.optString("incomingMessage"),
                            replySent = o.optString("replySent"),
                            matchedRuleName = o.optString("matchedRuleName"),
                            replySource = o.optString("replySource"),
                            packageName = o.optString("packageName"),
                            dispatchedViaNotification = o.optBoolean("dispatchedViaNotification", true),
                            timestampMillis = o.optLong("timestampMillis", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
        _logsFlow.value = parsed
        return parsed
    }

    fun appendLog(context: Context, entry: WhatsAppLiveReplyLogEntry): List<WhatsAppLiveReplyLogEntry> {
        val current = loadLogs(context).toMutableList()
        current.add(0, entry)
        val trimmed = current.take(MAX_LOG_ENTRIES)
        val arr = JSONArray().apply {
            trimmed.forEach { item ->
                put(JSONObject().apply {
                    put("id", item.id)
                    put("sender", item.sender)
                    put("incomingMessage", item.incomingMessage)
                    put("replySent", item.replySent)
                    put("matchedRuleName", item.matchedRuleName)
                    put("replySource", item.replySource)
                    put("packageName", item.packageName)
                    put("dispatchedViaNotification", item.dispatchedViaNotification)
                    put("timestampMillis", item.timestampMillis)
                })
            }
        }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LOGS_JSON, arr.toString()).apply()
        _logsFlow.value = trimmed
        return trimmed
    }

    fun clearLogs(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().remove(KEY_LOGS_JSON).remove(KEY_SENDER_COOLDOWNS_JSON).apply()
        _logsFlow.value = emptyList()
    }

    fun clearAll(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().clear().apply()
        _logsFlow.value = emptyList()
    }

    internal fun isCurrentlyAfterHours(calendar: Calendar = Calendar.getInstance()): Boolean {
        val day = calendar.get(Calendar.DAY_OF_WEEK)
        val hour = calendar.get(Calendar.HOUR_OF_DAY)
        return day == Calendar.SUNDAY || hour < 8 || hour >= 18
    }

    suspend fun resolveReplyForIncomingMessage(
        context: Context,
        snapshot: WhatsAppWorkspaceSnapshot,
        config: WhatsAppLiveConfig,
        senderName: String,
        incomingMessage: String,
        isAfterHours: Boolean = isCurrentlyAfterHours(),
        onlineOverride: Boolean? = null,
        aiProvider: AiProviderAdapter = FirebaseGeminiAiRepository()
    ): ResolvedWhatsAppReply? {
        val cleanMsg = incomingMessage.trim()
        if (cleanMsg.isEmpty()) return null

        val match = AutoReplyMatcher.findBestMatch(
            message = cleanMsg,
            rules = snapshot.rules,
            simulateAfterHours = isAfterHours
        )

        if (match == null && !config.smartFallbackEnabled) {
            return null
        }

        val matchedRule = match?.rule
        if (matchedRule != null && matchedRule.replyModeEnum() == AutoReplyMode.GEMINI_DRAFTED_STATIC) {
            val tpl = matchedRule.responseTemplate.trim()
            if (tpl.isNotBlank()) {
                return ResolvedWhatsAppReply(
                    replyText = tpl,
                    matchedRuleName = matchedRule.ruleName,
                    replySource = "Rule Template",
                    usedGemini = false
                )
            }
        }

        val online = onlineOverride ?: isOnline(context)
        if (online) {
            val ruleForAi = matchedRule ?: AutoReplyRule(
                id = "wa_smart_fallback_${UUID.randomUUID().toString().take(8)}",
                businessId = snapshot.business.id,
                ruleName = "Smart WhatsApp Assistant",
                triggerKeywords = emptyList(),
                matchType = TriggerMatchType.INTENT_CATEGORY.name,
                replyMode = AutoReplyMode.GEMINI_DYNAMIC.name,
                tone = snapshot.business.defaultToneEnum().name,
                aiInstruction = "Answer the customer's exact WhatsApp message clearly using verified business products, prices, delivery areas, and payment details."
            )
            val aiResult = runCatching {
                withTimeout(AI_TIMEOUT_MS) {
                    aiProvider.generateDynamicAutoReply(
                        business = snapshot.business,
                        products = snapshot.products,
                        rule = ruleForAi,
                        incomingMessage = cleanMsg,
                        customerName = senderName
                    )
                }
            }.getOrNull()

            if (aiResult != null && aiResult.replyText.isNotBlank()) {
                return ResolvedWhatsAppReply(
                    replyText = aiResult.replyText.trim(),
                    matchedRuleName = matchedRule?.ruleName ?: "Smart AI Responder",
                    replySource = "Gemini AI",
                    usedGemini = true
                )
            }
        }

        // Offline or AI fallback: build a context-aware answer directly from cached store catalog, rules & details
        val offlineReply = buildOfflineContextualReply(
            business = snapshot.business,
            products = snapshot.products,
            matchedRule = matchedRule,
            incomingMessage = cleanMsg,
            senderName = senderName,
            customFallbackMessage = config.customFallbackMessage
        )
        return ResolvedWhatsAppReply(
            replyText = offlineReply.first,
            matchedRuleName = matchedRule?.ruleName ?: "Offline Smart Match",
            replySource = offlineReply.second,
            usedGemini = false
        )
    }

    internal fun buildOfflineContextualReply(
        business: Business,
        products: List<Product>,
        matchedRule: AutoReplyRule?,
        incomingMessage: String,
        senderName: String,
        customFallbackMessage: String
    ): Pair<String, String> {
        val bizName = business.name.ifBlank { "our store" }
        val cur = business.currency.ifBlank { "₦" }
        val norm = AutoReplyMatcher.normalize(incomingMessage)
        val greeting = if (senderName.isNotBlank() && !senderName.equals("WhatsApp Customer", ignoreCase = true)) {
            "Hello $senderName! "
        } else {
            "Hello! "
        }

        // 1. Check if the customer mentioned any catalog product name or SKU
        val words = norm.split(Regex("[^a-z0-9]+")).filter { it.length >= 3 }
        val matchedProducts = products.filter { p ->
            val pName = p.name.lowercase()
            val pSku = p.sku.lowercase()
            (pSku.isNotBlank() && norm.contains(pSku)) ||
                (pName.length >= 3 && norm.contains(pName)) ||
                words.any { w -> pName.contains(w) }
        }.take(3)

        if (matchedProducts.isNotEmpty()) {
            val catalogSummary = matchedProducts.joinToString("; ") { p ->
                val priceStr = CurrencyFormat.formatNaira(p.sellingPriceKobo, cur)
                val stockStr = when {
                    p.availableQty <= 0L -> "currently out of stock"
                    p.availableQty <= p.lowStockThreshold -> "few left (${p.availableQty} units)"
                    else -> "in stock (${p.availableQty} units)"
                }
                "${p.name} — $priceStr ($stockStr)"
            }
            return "${greeting}Thanks for messaging $bizName. Here is what we have: $catalogSummary. Let us know quantity and your delivery location to proceed." to "Offline Catalog"
        }

        // 2. If a rule matched and has a non-blank template, use it
        if (matchedRule != null && matchedRule.responseTemplate.isNotBlank()) {
            return matchedRule.responseTemplate.trim() to "Rule Template"
        }

        // 3. Intent-specific offline answers grounded in store settings
        val asksDelivery = listOf("deliver", "dispatch", "waybill", "rider", "ship", "how long", "fee").any { norm.contains(it) }
        if (asksDelivery) {
            val fee = CurrencyFormat.formatNaira(business.defaultDeliveryFeeKobo ?: 0L, cur)
            val areas = business.deliveryAreas.orEmpty().take(5).joinToString(", ").ifBlank { business.state ?: "Lagos" }
            return "${greeting}$bizName dispatches to $areas (standard delivery fee from $fee). Please reply with your full street address and phone number so we can confirm dispatch." to "Offline Store Info"
        }

        val asksPayment = listOf("account", "bank", "transfer", "pay", "nuban", "pos").any { norm.contains(it) }
        if (asksPayment && !business.accountNumber.isNullOrBlank()) {
            val bank = business.bankName.orEmpty().ifBlank { "our bank" }
            val accName = business.accountName.orEmpty().ifBlank { bizName }
            return "${greeting}You can pay via Bank Transfer to $bank · ${business.accountNumber} ($accName). Please share your transfer receipt here once paid." to "Offline Store Info"
        }

        val asksLocation = listOf("address", "where", "location", "shop", "store", "open", "hours").any { norm.contains(it) }
        if (asksLocation) {
            val addr = business.address?.takeIf { it.isNotBlank() } ?: "${business.state ?: "Lagos"} hub"
            return "${greeting}$bizName is located at $addr (Mon–Sat, 8:00 AM – 6:00 PM WAT). Tell us what item you need and we'll assist right away." to "Offline Store Info"
        }

        // 4. Custom user fallback or polite contextual response
        val custom = customFallbackMessage.trim()
        if (custom.isNotBlank()) {
            return custom to "Fallback Greeting"
        }

        return "${greeting}Thank you for reaching out to $bizName. We received your message and will confirm item availability, pricing, and delivery details shortly." to "Fallback Greeting"
    }
}
