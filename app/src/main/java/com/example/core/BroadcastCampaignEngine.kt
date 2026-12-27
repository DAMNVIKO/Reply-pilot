package com.example.core

import com.example.data.model.BroadcastCampaign
import com.example.data.model.BroadcastCampaignStatus
import com.example.data.model.BroadcastScheduleMode
import com.example.data.model.Business
import com.example.data.model.Customer
import com.example.data.model.ReplyTone
import java.net.URLEncoder

data class TagAudienceSummary(
    val tagKey: String,
    val displayName: String,
    val matchingCount: Int,
    val validWhatsAppCount: Int
)

data class BroadcastRecipient(
    val customer: Customer,
    val rawPhone: String,
    val e164Digits: String,
    val renderedMessage: String,
    val whatsappUrl: String
)

data class BroadcastStarterPreset(
    val campaignName: String,
    val targetTag: String,
    val discountLabel: String,
    val promoCode: String,
    val tone: ReplyTone,
    val scheduleMode: BroadcastScheduleMode,
    val messageTemplate: String
)

object BroadcastCampaignEngine {

    const val TAG_ALL_CUSTOMERS = "ALL_CUSTOMERS"
    const val TAG_ALL_TAGGED = "ALL_TAGGED"

    fun normalizeWhatsAppDigits(rawPhone: String?): String? {
        val raw = rawPhone?.trim().orEmpty()
        if (raw.isBlank()) return null
        val cleaned = raw
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")
        val e164NoPlus = when {
            cleaned.startsWith("+") -> cleaned.drop(1)
            cleaned.startsWith("0") && cleaned.length == 11 -> "234${cleaned.drop(1)}"
            else -> cleaned
        }.filter { it.isDigit() }
        return e164NoPlus.takeIf { it.length >= 7 }
    }

    fun customerPreferredWhatsAppPhone(customer: Customer): String =
        (customer.whatsappContact?.takeIf { it.isNotBlank() } ?: customer.phone).trim()

    fun collectAvailableTagSummaries(
        customers: List<Customer>,
        optedOutIds: Set<String> = emptySet()
    ): List<TagAudienceSummary> {
        val activeCustomers = customers.filterNot { it.id in optedOutIds }
        val allValidCount = activeCustomers.count { normalizeWhatsAppDigits(customerPreferredWhatsAppPhone(it)) != null }
        val allTaggedCustomers = activeCustomers.filter { c -> c.tags.orEmpty().any { it.isNotBlank() } }
        val allTaggedValidCount = allTaggedCustomers.count { normalizeWhatsAppDigits(customerPreferredWhatsAppPhone(it)) != null }

        val tagBuckets = linkedMapOf<String, MutableList<Customer>>()
        activeCustomers.forEach { customer ->
            customer.tags.orEmpty()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase() }
                .forEach { tag ->
                    val existingKey = tagBuckets.keys.firstOrNull { it.equals(tag, ignoreCase = true) } ?: tag
                    tagBuckets.getOrPut(existingKey) { mutableListOf() }.add(customer)
                }
        }

        val specificTags = tagBuckets.entries
            .sortedWith(
                compareByDescending<Map.Entry<String, MutableList<Customer>>> { it.value.size }
                    .thenBy { it.key.lowercase() }
            )
            .map { (tag, group) ->
                TagAudienceSummary(
                    tagKey = tag,
                    displayName = tag,
                    matchingCount = group.size,
                    validWhatsAppCount = group.count { normalizeWhatsAppDigits(customerPreferredWhatsAppPhone(it)) != null }
                )
            }

        return buildList {
            add(
                TagAudienceSummary(
                    tagKey = TAG_ALL_TAGGED,
                    displayName = "All Tagged",
                    matchingCount = allTaggedCustomers.size,
                    validWhatsAppCount = allTaggedValidCount
                )
            )
            add(
                TagAudienceSummary(
                    tagKey = TAG_ALL_CUSTOMERS,
                    displayName = "All Customers",
                    matchingCount = activeCustomers.size,
                    validWhatsAppCount = allValidCount
                )
            )
            addAll(specificTags)
        }
    }

    fun filterMatchingCustomers(
        customers: List<Customer>,
        targetTag: String,
        optedOutIds: Set<String> = emptySet()
    ): List<Customer> {
        val cleanTag = targetTag.trim()
        return customers.filter { c ->
            if (c.id in optedOutIds) return@filter false
            when {
                cleanTag.equals(TAG_ALL_CUSTOMERS, ignoreCase = true) || cleanTag.isBlank() -> true
                cleanTag.equals(TAG_ALL_TAGGED, ignoreCase = true) -> c.tags.orEmpty().any { it.isNotBlank() }
                else -> c.tags.orEmpty().any { it.trim().equals(cleanTag, ignoreCase = true) }
            }
        }.sortedWith(compareByDescending<Customer> { it.totalSpentKobo }.thenBy { it.name.lowercase() })
    }

    fun countEligibleWhatsAppRecipients(
        customers: List<Customer>,
        targetTag: String,
        optedOutIds: Set<String> = emptySet()
    ): Int {
        return filterMatchingCustomers(customers, targetTag, optedOutIds)
            .count { normalizeWhatsAppDigits(customerPreferredWhatsAppPhone(it)) != null }
    }

    fun displayTagLabel(targetTag: String): String = when {
        targetTag.equals(TAG_ALL_CUSTOMERS, ignoreCase = true) -> "All Customers"
        targetTag.equals(TAG_ALL_TAGGED, ignoreCase = true) -> "All Tagged Groups"
        targetTag.isBlank() -> "All Customers"
        else -> targetTag
    }

    fun renderPersonalizedPromoMessage(
        template: String,
        business: Business,
        customer: Customer,
        discountLabel: String,
        promoCode: String?,
        expiryDateIso: String?,
        featuredProductName: String?
    ): String {
        val cleanName = customer.name.trim().ifBlank { "Valued Customer" }
        val firstName = cleanName.substringBefore(" ").ifBlank { cleanName }
        val storeName = business.name.trim().ifBlank { "Our Store" }
        val cleanDiscount = discountLabel.trim().ifBlank { "Special Offer" }
        val cleanCode = promoCode?.trim()?.takeIf { it.isNotBlank() } ?: "DIRECT"
        val cleanExpiry = expiryDateIso?.trim()?.takeIf { it.isNotBlank() } ?: "this week"
        val cleanProduct = featuredProductName?.trim()?.takeIf { it.isNotBlank() } ?: "our top items"

        var rendered = template.trim()
            .replace("{{name}}", cleanName, ignoreCase = true)
            .replace("{{first_name}}", firstName, ignoreCase = true)
            .replace("{{store}}", storeName, ignoreCase = true)
            .replace("{{discount}}", cleanDiscount, ignoreCase = true)
            .replace("{{code}}", cleanCode, ignoreCase = true)
            .replace("{{promo_code}}", cleanCode, ignoreCase = true)
            .replace("{{expiry}}", cleanExpiry, ignoreCase = true)
            .replace("{{product}}", cleanProduct, ignoreCase = true)

        if (!rendered.contains("opt out", ignoreCase = true) && !rendered.contains("STOP", ignoreCase = false)) {
            rendered = "$rendered\n\nReply STOP to opt out of promos."
        }
        return rendered.take(2500)
    }

    fun buildWhatsAppUrl(e164Digits: String, message: String): String {
        val encoded = URLEncoder.encode(message, "UTF-8").replace("+", "%20")
        return "https://wa.me/$e164Digits?text=$encoded"
    }

    fun buildDispatchQueue(
        campaign: BroadcastCampaign,
        business: Business,
        customers: List<Customer>,
        globalOptedOutIds: Set<String> = emptySet()
    ): List<BroadcastRecipient> {
        val dispatchedSet = campaign.dispatchedCustomerIds.toSet()
        val combinedOptOut = campaign.optedOutCustomerIds.toSet() + globalOptedOutIds
        return filterMatchingCustomers(customers, campaign.targetTag, combinedOptOut)
            .filterNot { it.id in dispatchedSet }
            .mapNotNull { customer ->
                val rawPhone = customerPreferredWhatsAppPhone(customer)
                val digits = normalizeWhatsAppDigits(rawPhone) ?: return@mapNotNull null
                val body = renderPersonalizedPromoMessage(
                    template = campaign.messageTemplate,
                    business = business,
                    customer = customer,
                    discountLabel = campaign.discountLabel,
                    promoCode = campaign.promoCode,
                    expiryDateIso = campaign.expiryDateIso,
                    featuredProductName = campaign.featuredProductName
                )
                BroadcastRecipient(
                    customer = customer,
                    rawPhone = rawPhone,
                    e164Digits = digits,
                    renderedMessage = body,
                    whatsappUrl = buildWhatsAppUrl(digits, body)
                )
            }
    }

    fun isCampaignDue(campaign: BroadcastCampaign, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (campaign.statusEnum() != BroadcastCampaignStatus.SCHEDULED) return false
        val scheduledAt = campaign.scheduledAtMillis ?: return false
        return scheduledAt in 1L..nowMillis
    }

    fun computeNextRecurringMillis(scheduleMode: BroadcastScheduleMode, fromMillis: Long): Long? {
        return when (scheduleMode) {
            BroadcastScheduleMode.WEEKLY_AUTO -> fromMillis + 7L * 24L * 60L * 60L * 1000L
            BroadcastScheduleMode.MONTHLY_AUTO -> fromMillis + 30L * 24L * 60L * 60L * 1000L
            else -> null
        }
    }

    fun starterPresets(businessName: String): List<BroadcastStarterPreset> {
        val store = businessName.ifBlank { "our store" }
        return listOf(
            BroadcastStarterPreset(
                campaignName = "VIP Weekend 10% Appreciation",
                targetTag = "VIP",
                discountLabel = "10% OFF",
                promoCode = "VIP10",
                tone = ReplyTone.FRIENDLY,
                scheduleMode = BroadcastScheduleMode.WEEKLY_AUTO,
                messageTemplate = "Hi {{first_name}}! As a VIP customer at $store, enjoy {{discount}} on {{product}} until {{expiry}}. Use promo code {{code}} right here on WhatsApp to lock in your order!"
            ),
            BroadcastStarterPreset(
                campaignName = "Repeat Buyer Restock Promo",
                targetTag = "Repeat Buyer",
                discountLabel = "₦5,000 OFF",
                promoCode = "RESTOCK5K",
                tone = ReplyTone.PROFESSIONAL,
                scheduleMode = BroadcastScheduleMode.MANUAL_QUEUE,
                messageTemplate = "Hello {{first_name}}, fresh stock has just arrived at $store! Claim {{discount}} on orders above ₦30,000 before {{expiry}} with code {{code}}. Reply with your item name to reserve."
            ),
            BroadcastStarterPreset(
                campaignName = "Lekki Same-Day Free Dispatch",
                targetTag = "Lekki",
                discountLabel = "FREE DISPATCH",
                promoCode = "LEKKIFREE",
                tone = ReplyTone.SHORT,
                scheduleMode = BroadcastScheduleMode.SCHEDULED_ONCE,
                messageTemplate = "Hi {{first_name}}, we have a dispatch rider in Lekki today! Enjoy {{discount}} from $store until {{expiry}} using code {{code}}. Send your order list now."
            )
        )
    }
}
