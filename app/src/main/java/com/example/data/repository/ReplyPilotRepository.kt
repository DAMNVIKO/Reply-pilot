package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.DateFormatters
import com.example.core.NigerianGeo
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AiPlan
import com.example.data.model.AutoReplyMode
import com.example.data.model.AutoReplyRule
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.BrandingMode
import com.example.data.model.BroadcastCampaign
import com.example.data.model.BroadcastCampaignStatus
import com.example.data.model.BroadcastScheduleMode
import com.example.data.model.Business
import com.example.data.model.BuyingIntent
import com.example.data.model.CartRecovery
import com.example.data.model.CartRecoveryStatus
import com.example.data.model.ChannelType
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.ConversationStatus
import com.example.data.model.Customer
import com.example.data.model.DeliveryMsgStatus
import com.example.data.model.DevicePushToken
import com.example.data.model.FollowUp
import com.example.notifications.FcmTokenStorage
import com.example.data.model.FollowUpPriority
import com.example.data.model.FollowUpStatus
import com.example.data.model.HandoverState
import com.example.data.model.Lead
import com.example.data.model.LeadStage
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.MessageSenderType
import com.example.data.model.QuickReply
import com.example.data.model.ReplyTone
import com.example.data.model.StaffAvailability
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.data.model.ThemeMode
import com.example.data.model.TriggerMatchType
import com.example.data.model.UserAccount
import com.example.data.model.VisitorStatus
import com.example.data.model.WebsiteVisitor
import com.example.data.model.WidgetPosition
import com.example.data.model.WidgetThemeStyle
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class ReplyPilotRepository(
    val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUid(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google.")
    }

    private inline fun <reified T> observeSubcollection(
        businessId: String,
        subcollection: String,
        uid: String
    ): Flow<List<T>> {
        val path = "businesses/$businessId/$subcollection"
        return db.collection("businesses").document(businessId)
            .collection(subcollection)
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap -> snap.toObjects(T::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun observeUserAccount(uid: String): Flow<UserAccount?> {
        val docRef = db.collection("users").document(uid)
        return docRef.snapshots()
            .map { snap ->
                if (snap.exists()) snap.toObject(UserAccount::class.java, ServerTimestampBehavior.ESTIMATE) else null
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.GET, docRef.path)
                }
                throw error
            }
    }

    fun observeBusinesses(uid: String): Flow<List<Business>> {
        return db.collection("businesses")
            .whereArrayContains("memberUids", uid)
            .snapshots()
            .map { snap -> snap.toObjects(Business::class.java, ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(firestoreError ?: error, OperationType.LIST, "businesses")
                }
                throw error
            }
    }

    fun observeStaff(businessId: String, uid: String): Flow<List<StaffMember>> =
        observeSubcollection(businessId, "staff", uid)

    fun observeCustomers(businessId: String, uid: String): Flow<List<Customer>> =
        observeSubcollection(businessId, "customers", uid)

    fun observeConversations(businessId: String, uid: String): Flow<List<Conversation>> =
        observeSubcollection(businessId, "conversations", uid)

    fun observeMessages(businessId: String, uid: String): Flow<List<ChatMessage>> =
        observeSubcollection(businessId, "messages", uid)

    fun observeLeads(businessId: String, uid: String): Flow<List<Lead>> =
        observeSubcollection(businessId, "leads", uid)

    fun observeFollowUps(businessId: String, uid: String): Flow<List<FollowUp>> =
        observeSubcollection(businessId, "followups", uid)

    fun observeQuickReplies(businessId: String, uid: String): Flow<List<QuickReply>> =
        observeSubcollection(businessId, "quick_replies", uid)

    fun observeBookings(businessId: String, uid: String): Flow<List<Booking>> =
        observeSubcollection(businessId, "bookings", uid)

    fun observeCarts(businessId: String, uid: String): Flow<List<CartRecovery>> =
        observeSubcollection(businessId, "carts", uid)

    fun observeAutoReplyRules(businessId: String, uid: String): Flow<List<AutoReplyRule>> =
        observeSubcollection(businessId, "auto_reply_rules", uid)

    fun observeLeaveRequests(businessId: String, uid: String): Flow<List<LeaveRequest>> =
        observeSubcollection(businessId, "leave_requests", uid)

    fun observeWebsiteVisitors(businessId: String, uid: String): Flow<List<WebsiteVisitor>> =
        observeSubcollection(businessId, "website_visitors", uid)

    fun observeDevicePushTokens(businessId: String, uid: String): Flow<List<DevicePushToken>> =
        observeSubcollection(businessId, "device_tokens", uid)

    fun observeBroadcastCampaigns(businessId: String, uid: String): Flow<List<BroadcastCampaign>> =
        observeSubcollection(businessId, "broadcast_campaigns", uid)

    suspend fun ensureUserProfile(fullName: String, email: String): Result<UserAccount> = try {
        val uid = requireUid()
        val docRef = db.collection("users").document(uid)
        val snap = docRef.get().await()
        val currentMonth = DateFormatters.currentMonthKey()
        if (snap.exists()) {
            val existing = snap.toObject(UserAccount::class.java, ServerTimestampBehavior.ESTIMATE)!!
            if (existing.aiCycleMonth != currentMonth) {
                docRef.update(
                    mapOf(
                        "aiCreditsUsed" to 0L,
                        "aiCycleMonth" to currentMonth,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(existing)
        } else {
            val payload = mapOf(
                "userId" to uid,
                "fullName" to fullName.ifBlank { "Business Owner" }.take(120),
                "email" to email.take(180),
                "aiPlan" to AiPlan.FREE.name,
                "aiCreditsUsed" to 0L,
                "aiCreditsLimit" to AiPlan.FREE.monthlyCredits,
                "aiCycleMonth" to currentMonth,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(
                UserAccount(
                    id = uid,
                    userId = uid,
                    fullName = fullName.ifBlank { "Business Owner" },
                    email = email,
                    aiPlan = AiPlan.FREE.name,
                    aiCreditsUsed = 0L,
                    aiCreditsLimit = AiPlan.FREE.monthlyCredits,
                    aiCycleMonth = currentMonth
                )
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users")
        Result.failure(e)
    }

    suspend fun switchActiveBusiness(businessId: String): Result<Unit> = try {
        val uid = requireUid()
        db.collection("users").document(uid).update(
            mapOf(
                "activeBusinessId" to businessId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users")
        Result.failure(e)
    }

    suspend fun switchAiPlan(plan: AiPlan): Result<Unit> = try {
        val uid = requireUid()
        db.collection("users").document(uid).update(
            mapOf(
                "aiPlan" to plan.name,
                "aiCreditsLimit" to plan.monthlyCredits.coerceIn(20L, 100_000L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users")
        Result.failure(e)
    }

    suspend fun topUpAiCredits(
        creditsToAdd: Long,
        business: Business?,
        sourceLabel: String
    ): Result<Long> = try {
        val uid = requireUid()
        val safeAdd = creditsToAdd.coerceAtLeast(1L)
        val userRef = db.collection("users").document(uid)
        val usageRef = business?.let {
            db.collection("businesses").document(it.id).collection("ai_usage").document()
        }
        val newLimit = db.runTransaction { tx ->
            val snap = tx.get(userRef)
            val currentLimit = snap.getLong("aiCreditsLimit") ?: AiPlan.FREE.monthlyCredits
            val updatedLimit = (currentLimit + safeAdd).coerceIn(20L, 100_000L)
            tx.update(
                userRef,
                mapOf(
                    "aiCreditsLimit" to updatedLimit,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (business != null && usageRef != null) {
                tx.set(
                    usageRef,
                    mapOf(
                        "businessId" to business.id,
                        "ownerId" to business.ownerId,
                        "memberUids" to business.memberUids,
                        "feature" to "CREDIT_TOP_UP",
                        "creditsUsed" to 0L,
                        "modelUsed" to "Google Play Billing",
                        "promptSummary" to "Added +$safeAdd AI credits ($sourceLabel)".take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            updatedLimit
        }.await()
        Result.success(newLimit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users")
        Result.failure(e)
    }

    suspend fun createBusinessWithDefaults(
        ownerName: String,
        businessName: String,
        category: String,
        email: String,
        whatsappNumber: String,
        address: String,
        state: String,
        currency: String,
        defaultTone: ReplyTone,
        logoUrl: String?,
        brandingMode: BrandingMode,
        primaryHex: String,
        secondaryHex: String,
        accentHex: String
    ): Result<String> = try {
        val uid = requireUid()
        val bizRef = db.collection("businesses").document()
        val bizId = bizRef.id
        val normalizedPhone = NigerianGeo.normalizeNigerianPhone(whatsappNumber)
        val widgetKey = "rp_${UUID.randomUUID().toString().replace("-", "").take(16)}"

        val bizPayload = mapOf<String, Any?>(
            "ownerId" to uid,
            "memberUids" to listOf(uid),
            "name" to businessName.trim().take(140),
            "category" to category.trim().take(80),
            "ownerName" to ownerName.trim().take(120),
            "email" to email.trim().take(180),
            "phone" to normalizedPhone.take(40),
            "whatsappNumber" to normalizedPhone.take(40),
            "address" to address.trim().take(300),
            "state" to state.take(60),
            "currency" to currency.ifBlank { "₦" }.take(10),
            "logoUrl" to logoUrl?.take(1000),
            "brandingMode" to brandingMode.name,
            "themeMode" to ThemeMode.LIGHT.name,
            "brandPrimaryHex" to primaryHex,
            "brandSecondaryHex" to secondaryHex,
            "brandAccentHex" to accentHex,
            "defaultAiTone" to defaultTone.name,
            "acceptedPaymentMethods" to listOf("BANK_TRANSFER", "CASH", "POS", "PAY_ON_DELIVERY"),
            "deliveryAreas" to listOf(state, "Lagos Mainland", "Lagos Island", "Abuja FCT"),
            "defaultDeliveryFeeKobo" to 350000L,
            "whatsappConnected" to false,
            "widgetEnabled" to true,
            "widgetWelcomeMessage" to "Hello! Welcome to ${businessName.trim()}. How can we assist you today?",
            "widgetKey" to widgetKey,
            "widgetPrimaryHex" to primaryHex,
            "widgetPosition" to WidgetPosition.BOTTOM_RIGHT.name,
            "widgetThemeStyle" to WidgetThemeStyle.MATCH_BRAND.name,
            "widgetLauncherLabel" to "Chat with us",
            "widgetTitle" to "${businessName.trim()} Concierge",
            "widgetShowBranding" to true,
            "widgetAutoChatbotEnabled" to true,
            "widgetHandoverKeywords" to listOf("agent", "human", "staff", "manager", "refund", "complaint", "speak to someone"),
            "widgetHighValueThresholdKobo" to 5000000L,
            "notifyLowStock" to true,
            "notifyOverduePayments" to true,
            "notifyFollowups" to true,
            "notifyNewEnquiries" to true,
            "notifyNewOrders" to true,
            "notifyRiderRemittance" to true,
            "pushWhatsappOrders" to true,
            "pushPaymentAlerts" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        val batch = db.batch()
        batch.set(bizRef, bizPayload)

        // Create initial owner staff profile
        val ownerStaffRef = bizRef.collection("staff").document()
        batch.set(
            ownerStaffRef,
            mapOf(
                "businessId" to bizId,
                "ownerId" to uid,
                "memberUids" to listOf(uid),
                "name" to ownerName.trim().ifBlank { "Business Owner" }.take(120),
                "email" to email.trim().take(180),
                "role" to StaffRole.OWNER.name,
                "availability" to StaffAvailability.AVAILABLE.name,
                "workingHours" to "Mon-Sat 8:00 AM - 6:00 PM WAT",
                "activeWorkload" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        // Seed 3 default Quick Reply templates specified in Section 18
        val defaults = listOf(
            Triple(
                "Bank Details",
                "Payments",
                "Please make your bank transfer to ${businessName.trim()}. Once paid, send your transfer receipt here so we can confirm and dispatch immediately."
            ),
            Triple(
                "Delivery Rates",
                "Logistics",
                "Same-day dispatch is available within $state from ₦3,500, and next-day interstate park/waybill delivery across Nigeria. Share your delivery address for exact confirmation."
            ),
            Triple(
                "Ordering Policy",
                "Policy",
                "Orders are reserved upon payment confirmation or verified Pay on Delivery booking. Please verify part compatibility or item specification before dispatch."
            )
        )
        defaults.forEach { (title, cat, body) ->
            val qrRef = bizRef.collection("quick_replies").document()
            batch.set(
                qrRef,
                mapOf(
                    "businessId" to bizId,
                    "ownerId" to uid,
                    "memberUids" to listOf(uid),
                    "title" to title,
                    "category" to cat,
                    "body" to body,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        // Update user's activeBusinessId
        batch.update(
            db.collection("users").document(uid),
            mapOf(
                "activeBusinessId" to bizId,
                "fullName" to ownerName.trim().ifBlank { "Business Owner" }.take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        batch.commit().await()
        Result.success(bizId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "businesses")
        Result.failure(e)
    }

    suspend fun updateBusinessSettings(
        businessId: String,
        updates: Map<String, Any?>
    ): Result<Unit> = try {
        requireUid()
        val clean = mutableMapOf<String, Any>()
        updates.forEach { (key, value) ->
            clean[key] = value ?: FieldValue.delete()
        }
        clean["updatedAt"] = FieldValue.serverTimestamp()
        db.collection("businesses").document(businessId).update(clean).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId")
        Result.failure(e)
    }

    suspend fun saveCustomer(
        business: Business,
        customerId: String?,
        name: String,
        phone: String,
        email: String?,
        whatsapp: String?,
        instagram: String?,
        tiktok: String?,
        address: String?,
        state: String?,
        tags: List<String>,
        privateNotes: String?
    ): Result<String> = try {
        requireUid()
        val col = db.collection("businesses").document(business.id).collection("customers")
        val normalizedPhone = NigerianGeo.normalizeNigerianPhone(phone)
        if (customerId.isNullOrBlank()) {
            val docRef = col.document()
            val payload = mapOf<String, Any?>(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "name" to name.trim().take(140),
                "phone" to normalizedPhone.take(40),
                "email" to email?.trim()?.takeIf { it.isNotBlank() }?.take(180),
                "whatsappContact" to whatsapp?.trim()?.takeIf { it.isNotBlank() }?.let { NigerianGeo.normalizeNigerianPhone(it) }?.take(40),
                "instagramHandle" to instagram?.trim()?.takeIf { it.isNotBlank() }?.take(80),
                "tiktokHandle" to tiktok?.trim()?.takeIf { it.isNotBlank() }?.take(80),
                "address" to address?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                "state" to state?.takeIf { it.isNotBlank() }?.take(60),
                "tags" to tags.take(10),
                "privateNotes" to privateNotes?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
                "totalOrders" to 0L,
                "totalSpentKobo" to 0L,
                "totalPaidKobo" to 0L,
                "outstandingBalanceKobo" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } else {
            val updates = mapOf<String, Any?>(
                "name" to name.trim().take(140),
                "phone" to normalizedPhone.take(40),
                "email" to email?.trim()?.take(180),
                "whatsappContact" to whatsapp?.trim()?.let { NigerianGeo.normalizeNigerianPhone(it) }?.take(40),
                "instagramHandle" to instagram?.trim()?.take(80),
                "tiktokHandle" to tiktok?.trim()?.take(80),
                "address" to address?.trim()?.take(300),
                "state" to state?.take(60),
                "tags" to tags.take(10),
                "privateNotes" to privateNotes?.trim()?.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            col.document(customerId).update(updates).await()
            Result.success(customerId)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/customers")
        Result.failure(e)
    }

    suspend fun createConversationWithInitialMessage(
        business: Business,
        customerId: String?,
        customerName: String,
        customerPhone: String?,
        channel: ChannelType,
        initialMessage: String,
        assignedStaff: StaffMember?
    ): Result<String> = try {
        requireUid()
        val bizRef = db.collection("businesses").document(business.id)
        val convRef = bizRef.collection("conversations").document()
        val msgRef = bizRef.collection("messages").document()
        val batch = db.batch()
        val cleanPhone = customerPhone?.trim()?.takeIf { it.isNotBlank() }?.let { NigerianGeo.normalizeNigerianPhone(it) }
        val preview = initialMessage.trim().take(480)

        val convPayload = mapOf<String, Any?>(
            "businessId" to business.id,
            "ownerId" to business.ownerId,
            "memberUids" to business.memberUids,
            "customerId" to customerId,
            "customerName" to customerName.trim().take(140),
            "customerPhone" to cleanPhone?.take(40),
            "channel" to channel.name,
            "status" to ConversationStatus.NEW.name,
            "handoverState" to if (assignedStaff != null) HandoverState.HUMAN_ACTIVE.name else HandoverState.AI_ASSISTED.name,
            "assignedStaffId" to assignedStaff?.id,
            "assignedStaffName" to assignedStaff?.name,
            "lastMessagePreview" to preview,
            "unreadCount" to 1L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        val msgPayload = mapOf<String, Any?>(
            "businessId" to business.id,
            "ownerId" to business.ownerId,
            "memberUids" to business.memberUids,
            "conversationId" to convRef.id,
            "senderType" to MessageSenderType.CUSTOMER.name,
            "senderName" to customerName.trim().take(120),
            "body" to initialMessage.trim().take(4000),
            "channel" to channel.name,
            "deliveryStatus" to DeliveryMsgStatus.LOCAL_ENTRY.name,
            "internalNote" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        batch.set(convRef, convPayload)
        batch.set(msgRef, msgPayload)
        batch.commit().await()
        Result.success(convRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "businesses/${business.id}/conversations")
        Result.failure(e)
    }

    suspend fun addConversationMessage(
        business: Business,
        conversation: Conversation,
        senderType: MessageSenderType,
        senderName: String,
        body: String,
        internalNote: Boolean,
        deliveryStatusOverride: DeliveryMsgStatus? = null
    ): Result<Unit> = try {
        requireUid()
        val bizRef = db.collection("businesses").document(business.id)
        val msgRef = bizRef.collection("messages").document()
        val deliveryStatus = deliveryStatusOverride ?: when {
            internalNote -> DeliveryMsgStatus.LOCAL_ENTRY
            conversation.channelEnum() == ChannelType.WHATSAPP && business.whatsappConnected != true ->
                DeliveryMsgStatus.AWAITING_API_SETUP
            senderType == MessageSenderType.STAFF -> DeliveryMsgStatus.LOCAL_ENTRY
            else -> DeliveryMsgStatus.LOCAL_ENTRY
        }

        val batch = db.batch()
        batch.set(
            msgRef,
            mapOf(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "conversationId" to conversation.id,
                "senderType" to senderType.name,
                "senderName" to senderName.take(120),
                "body" to body.trim().take(4000),
                "channel" to conversation.channel,
                "deliveryStatus" to deliveryStatus.name,
                "internalNote" to internalNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        val nextStatus = if (!internalNote && senderType == MessageSenderType.STAFF) {
            ConversationStatus.REPLIED.name
        } else {
            conversation.status
        }
        batch.update(
            bizRef.collection("conversations").document(conversation.id),
            mapOf(
                "lastMessagePreview" to (if (internalNote) "[Note] ${body.trim()}" else body.trim()).take(480),
                "status" to nextStatus,
                "unreadCount" to 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "businesses/${business.id}/messages")
        Result.failure(e)
    }

    suspend fun updateConversationWorkflow(
        businessId: String,
        conversationId: String,
        status: ConversationStatus? = null,
        handoverState: HandoverState? = null,
        handoverSummary: String? = null,
        assignedStaffId: String? = null,
        assignedStaffName: String? = null
    ): Result<Unit> = try {
        requireUid()
        val updates = mutableMapOf<String, Any>(
            "updatedAt" to FieldValue.serverTimestamp()
        )
        status?.let { updates["status"] = it.name }
        handoverState?.let { updates["handoverState"] = it.name }
        handoverSummary?.let { updates["handoverSummary"] = it.take(1000) }
        assignedStaffId?.let { updates["assignedStaffId"] = it }
        assignedStaffName?.let { updates["assignedStaffName"] = it }
        db.collection("businesses").document(businessId)
            .collection("conversations").document(conversationId)
            .update(updates)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/conversations/$conversationId")
        Result.failure(e)
    }

    suspend fun saveLead(
        business: Business,
        leadId: String?,
        customerId: String?,
        customerName: String,
        phone: String,
        sourceChannel: ChannelType,
        interestDescription: String,
        buyingIntent: BuyingIntent,
        estimatedValueKobo: Long,
        stage: LeadStage,
        nextFollowUpDate: String?,
        assignedStaffName: String?,
        tags: List<String>
    ): Result<String> = try {
        requireUid()
        val col = db.collection("businesses").document(business.id).collection("leads")
        val normalizedPhone = NigerianGeo.normalizeNigerianPhone(phone)
        if (leadId.isNullOrBlank()) {
            val docRef = col.document()
            val payload = mapOf<String, Any?>(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "customerId" to customerId,
                "customerName" to customerName.trim().take(140),
                "phone" to normalizedPhone.take(40),
                "sourceChannel" to sourceChannel.name,
                "interestDescription" to interestDescription.trim().take(1000),
                "buyingIntent" to buyingIntent.name,
                "estimatedValueKobo" to estimatedValueKobo.coerceAtLeast(0L),
                "stage" to stage.name,
                "nextFollowUpDate" to nextFollowUpDate?.takeIf { it.isNotBlank() }?.take(40),
                "assignedStaffName" to assignedStaffName?.takeIf { it.isNotBlank() }?.take(120),
                "tags" to tags.take(10),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } else {
            val updates = mapOf<String, Any?>(
                "customerId" to customerId,
                "customerName" to customerName.trim().take(140),
                "phone" to normalizedPhone.take(40),
                "sourceChannel" to sourceChannel.name,
                "interestDescription" to interestDescription.trim().take(1000),
                "buyingIntent" to buyingIntent.name,
                "estimatedValueKobo" to estimatedValueKobo.coerceAtLeast(0L),
                "stage" to stage.name,
                "nextFollowUpDate" to nextFollowUpDate?.takeIf { it.isNotBlank() }?.take(40),
                "assignedStaffName" to assignedStaffName?.takeIf { it.isNotBlank() }?.take(120),
                "tags" to tags.take(10),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            col.document(leadId).update(updates).await()
            Result.success(leadId)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/leads")
        Result.failure(e)
    }

    suspend fun updateLeadStage(businessId: String, leadId: String, stage: LeadStage): Result<Unit> = try {
        requireUid()
        db.collection("businesses").document(businessId).collection("leads").document(leadId)
            .update(mapOf("stage" to stage.name, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/leads/$leadId")
        Result.failure(e)
    }

    suspend fun deleteDocument(businessId: String, subcollection: String, docId: String): Result<Unit> = try {
        requireUid()
        db.collection("businesses").document(businessId).collection(subcollection).document(docId)
            .delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "businesses/$businessId/$subcollection/$docId")
        Result.failure(e)
    }

    suspend fun saveStaffMember(
        business: Business,
        staffId: String?,
        name: String,
        email: String?,
        role: StaffRole,
        availability: StaffAvailability,
        workingHours: String,
        leaveNote: String?
    ): Result<Unit> = try {
        requireUid()
        val col = db.collection("businesses").document(business.id).collection("staff")
        if (staffId.isNullOrBlank()) {
            val docRef = col.document()
            docRef.set(
                mapOf<String, Any?>(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "name" to name.trim().take(120),
                    "email" to email?.trim()?.takeIf { it.isNotBlank() }?.take(180),
                    "role" to role.name,
                    "availability" to availability.name,
                    "workingHours" to workingHours.trim().take(120),
                    "leaveNote" to leaveNote?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                    "activeWorkload" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
        } else {
            col.document(staffId).update(
                mapOf<String, Any?>(
                    "name" to name.trim().take(120),
                    "email" to email?.trim()?.take(180),
                    "role" to role.name,
                    "availability" to availability.name,
                    "workingHours" to workingHours.trim().take(120),
                    "leaveNote" to leaveNote?.trim()?.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/staff")
        Result.failure(e)
    }

    suspend fun saveFollowUp(
        business: Business,
        followUpId: String?,
        customerId: String?,
        customerName: String,
        title: String,
        description: String?,
        dueDateIso: String,
        dueTime: String,
        priority: FollowUpPriority,
        assignedStaffName: String?,
        status: FollowUpStatus
    ): Result<Unit> = try {
        requireUid()
        val col = db.collection("businesses").document(business.id).collection("followups")
        if (followUpId.isNullOrBlank()) {
            col.document().set(
                mapOf<String, Any?>(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "customerId" to customerId,
                    "customerName" to customerName.trim().take(140),
                    "title" to title.trim().take(180),
                    "description" to description?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
                    "dueDateIso" to dueDateIso.trim().take(40),
                    "dueTime" to dueTime.trim().take(20),
                    "priority" to priority.name,
                    "assignedStaffName" to assignedStaffName?.takeIf { it.isNotBlank() }?.take(120),
                    "status" to status.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
        } else {
            col.document(followUpId).update(
                mapOf<String, Any?>(
                    "customerName" to customerName.trim().take(140),
                    "title" to title.trim().take(180),
                    "description" to description?.trim()?.take(1000),
                    "dueDateIso" to dueDateIso.trim().take(40),
                    "dueTime" to dueTime.trim().take(20),
                    "priority" to priority.name,
                    "assignedStaffName" to assignedStaffName?.take(120),
                    "status" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/followups")
        Result.failure(e)
    }

    suspend fun saveQuickReply(
        business: Business,
        replyId: String?,
        title: String,
        category: String,
        body: String
    ): Result<Unit> = try {
        requireUid()
        val col = db.collection("businesses").document(business.id).collection("quick_replies")
        if (replyId.isNullOrBlank()) {
            col.document().set(
                mapOf(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "title" to title.trim().take(120),
                    "category" to category.trim().ifBlank { "General" }.take(60),
                    "body" to body.trim().take(2000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            col.document(replyId).update(
                mapOf(
                    "title" to title.trim().take(120),
                    "category" to category.trim().ifBlank { "General" }.take(60),
                    "body" to body.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/quick_replies")
        Result.failure(e)
    }

    suspend fun createBookingWithConflictCheck(
        business: Business,
        customerName: String,
        customerPhone: String?,
        serviceName: String,
        durationMinutes: Long,
        bookingDateIso: String,
        slotTime: String,
        staffName: String?,
        notes: String?
    ): Result<Unit> = try {
        val uid = requireUid()
        val col = db.collection("businesses").document(business.id).collection("bookings")
        val existingSnap = col
            .whereArrayContains("memberUids", uid)
            .whereEqualTo("bookingDateIso", bookingDateIso.trim())
            .whereEqualTo("slotTime", slotTime.trim())
            .get()
            .await()

        val conflict = existingSnap.toObjects(Booking::class.java, ServerTimestampBehavior.ESTIMATE)
            .any { b ->
                b.statusEnum() != BookingStatus.CANCELLED &&
                    (staffName.isNullOrBlank() || b.staffName.equals(staffName, ignoreCase = true))
            }
        if (conflict) {
            return Result.failure(IllegalStateException("Double booking prevented: $slotTime on $bookingDateIso is already reserved."))
        }

        col.document().set(
            mapOf<String, Any?>(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "customerName" to customerName.trim().take(140),
                "customerPhone" to customerPhone?.trim()?.takeIf { it.isNotBlank() }?.let { NigerianGeo.normalizeNigerianPhone(it) },
                "serviceName" to serviceName.trim().take(140),
                "durationMinutes" to durationMinutes.coerceIn(15L, 480L),
                "bookingDateIso" to bookingDateIso.trim().take(40),
                "slotTime" to slotTime.trim().take(20),
                "staffName" to staffName?.trim()?.takeIf { it.isNotBlank() }?.take(120),
                "status" to BookingStatus.CONFIRMED.name,
                "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "businesses/${business.id}/bookings")
        Result.failure(e)
    }

    suspend fun updateBookingStatus(businessId: String, bookingId: String, status: BookingStatus): Result<Unit> = try {
        requireUid()
        db.collection("businesses").document(businessId).collection("bookings").document(bookingId)
            .update(mapOf("status" to status.name, "updatedAt" to FieldValue.serverTimestamp()))
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/bookings/$bookingId")
        Result.failure(e)
    }

    suspend fun saveCartRecovery(
        business: Business,
        customerName: String,
        customerPhone: String?,
        itemsSummary: String,
        estimatedValueKobo: Long,
        consentGiven: Boolean
    ): Result<Unit> = try {
        requireUid()
        db.collection("businesses").document(business.id).collection("carts").document().set(
            mapOf<String, Any?>(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "customerName" to customerName.trim().take(140),
                "customerPhone" to customerPhone?.trim()?.takeIf { it.isNotBlank() }?.let { NigerianGeo.normalizeNigerianPhone(it) },
                "itemsSummary" to itemsSummary.trim().take(500),
                "estimatedValueKobo" to estimatedValueKobo.coerceAtLeast(0L),
                "recoveryStatus" to CartRecoveryStatus.ABANDONED.name,
                "consentGiven" to consentGiven,
                "lastActivityIso" to DateFormatters.todayIso(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "businesses/${business.id}/carts")
        Result.failure(e)
    }

    suspend fun updateCartStatus(
        businessId: String,
        cartId: String,
        status: CartRecoveryStatus,
        recoveredOrderId: String? = null
    ): Result<Unit> = try {
        requireUid()
        val updates = mutableMapOf<String, Any>(
            "recoveryStatus" to status.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        recoveredOrderId?.let { updates["recoveredOrderId"] = it }
        db.collection("businesses").document(businessId).collection("carts").document(cartId)
            .update(updates)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/carts/$cartId")
        Result.failure(e)
    }

    suspend fun saveAutoReplyRule(
        business: Business,
        ruleId: String?,
        ruleName: String,
        triggerKeywords: List<String>,
        matchType: TriggerMatchType,
        replyMode: AutoReplyMode,
        tone: ReplyTone,
        aiInstruction: String?,
        responseTemplate: String,
        enabled: Boolean,
        onlyAfterHours: Boolean,
        handoverAfterReply: Boolean,
        priority: Long
    ): Result<String> = try {
        requireUid()
        val col = db.collection("businesses").document(business.id).collection("auto_reply_rules")
        val cleanKeywords = triggerKeywords.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(25)
        require(cleanKeywords.isNotEmpty()) { "At least one trigger keyword or phrase is required." }
        val cleanPriority = priority.coerceIn(1L, 100L)
        val cleanInstruction = aiInstruction?.trim()?.takeIf { it.isNotBlank() }?.take(1000)

        if (ruleId.isNullOrBlank()) {
            val docRef = col.document()
            val payload = mapOf<String, Any?>(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "ruleName" to ruleName.trim().take(140),
                "triggerKeywords" to cleanKeywords,
                "matchType" to matchType.name,
                "replyMode" to replyMode.name,
                "tone" to tone.name,
                "aiInstruction" to cleanInstruction,
                "responseTemplate" to responseTemplate.trim().take(2500),
                "enabled" to enabled,
                "onlyAfterHours" to onlyAfterHours,
                "handoverAfterReply" to handoverAfterReply,
                "priority" to cleanPriority,
                "triggerCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } else {
            val updates = mapOf<String, Any?>(
                "ruleName" to ruleName.trim().take(140),
                "triggerKeywords" to cleanKeywords,
                "matchType" to matchType.name,
                "replyMode" to replyMode.name,
                "tone" to tone.name,
                "aiInstruction" to cleanInstruction,
                "responseTemplate" to responseTemplate.trim().take(2500),
                "enabled" to enabled,
                "onlyAfterHours" to onlyAfterHours,
                "handoverAfterReply" to handoverAfterReply,
                "priority" to cleanPriority,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            col.document(ruleId).update(updates).await()
            Result.success(ruleId)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/auto_reply_rules")
        Result.failure(e)
    }

    suspend fun toggleAutoReplyRule(businessId: String, ruleId: String, enabled: Boolean): Result<Unit> = try {
        requireUid()
        db.collection("businesses").document(businessId)
            .collection("auto_reply_rules").document(ruleId)
            .update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/auto_reply_rules/$ruleId")
        Result.failure(e)
    }

    suspend fun incrementAutoReplyTrigger(businessId: String, ruleId: String): Result<Unit> = try {
        requireUid()
        db.collection("businesses").document(businessId)
            .collection("auto_reply_rules").document(ruleId)
            .update(
                mapOf(
                    "triggerCount" to FieldValue.increment(1L),
                    "lastTriggeredIso" to DateFormatters.todayIso(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/auto_reply_rules/$ruleId")
        Result.failure(e)
    }

    suspend fun saveBroadcastCampaign(
        business: Business,
        campaignId: String?,
        campaignName: String,
        targetTag: String,
        discountLabel: String,
        promoCode: String?,
        expiryDateIso: String?,
        featuredProductName: String?,
        messageTemplate: String,
        tone: ReplyTone,
        scheduleMode: BroadcastScheduleMode,
        status: BroadcastCampaignStatus,
        scheduledAtMillis: Long?,
        targetCount: Long,
        autoLogToInbox: Boolean
    ): Result<String> = try {
        requireUid()
        val col = db.collection("businesses").document(business.id).collection("broadcast_campaigns")
        val cleanName = campaignName.trim().take(140)
        require(cleanName.isNotEmpty()) { "Campaign name is required." }
        val cleanTemplate = messageTemplate.trim().take(2500)
        require(cleanTemplate.isNotEmpty()) { "Promo message template is required." }

        val cleanTag = targetTag.trim().ifBlank { "ALL_CUSTOMERS" }.take(60)
        val cleanDiscount = discountLabel.trim().take(80)
        val cleanPromoCode = promoCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() }?.take(32)
        val cleanExpiry = expiryDateIso?.trim()?.takeIf { it.isNotBlank() }?.take(40)
        val cleanProduct = featuredProductName?.trim()?.takeIf { it.isNotBlank() }?.take(160)
        val cleanTargetCount = targetCount.coerceIn(0L, 50000L)

        if (campaignId.isNullOrBlank()) {
            val docRef = col.document()
            val payload = mapOf<String, Any?>(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "campaignName" to cleanName,
                "targetTag" to cleanTag,
                "discountLabel" to cleanDiscount,
                "promoCode" to cleanPromoCode,
                "expiryDateIso" to cleanExpiry,
                "featuredProductName" to cleanProduct,
                "messageTemplate" to cleanTemplate,
                "tone" to tone.name,
                "scheduleMode" to scheduleMode.name,
                "status" to status.name,
                "scheduledAtMillis" to scheduledAtMillis?.coerceAtLeast(0L),
                "targetCount" to cleanTargetCount,
                "sentCount" to 0L,
                "skippedCount" to 0L,
                "dispatchedCustomerIds" to emptyList<String>(),
                "optedOutCustomerIds" to emptyList<String>(),
                "autoLogToInbox" to autoLogToInbox,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } else {
            val updates = mapOf<String, Any?>(
                "campaignName" to cleanName,
                "targetTag" to cleanTag,
                "discountLabel" to cleanDiscount,
                "promoCode" to cleanPromoCode,
                "expiryDateIso" to cleanExpiry,
                "featuredProductName" to cleanProduct,
                "messageTemplate" to cleanTemplate,
                "tone" to tone.name,
                "scheduleMode" to scheduleMode.name,
                "status" to status.name,
                "scheduledAtMillis" to scheduledAtMillis?.coerceAtLeast(0L),
                "targetCount" to cleanTargetCount,
                "autoLogToInbox" to autoLogToInbox,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            col.document(campaignId).update(updates).await()
            Result.success(campaignId)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/broadcast_campaigns")
        Result.failure(e)
    }

    suspend fun recordBroadcastDispatchStep(
        businessId: String,
        campaignId: String,
        dispatchedCustomerIds: List<String>,
        optedOutCustomerIds: List<String>,
        sentCount: Long,
        skippedCount: Long,
        targetCount: Long,
        newStatus: BroadcastCampaignStatus,
        nextScheduledAtMillis: Long?
    ): Result<Unit> = try {
        requireUid()
        val updates = mapOf<String, Any?>(
            "dispatchedCustomerIds" to dispatchedCustomerIds.distinct().take(500),
            "optedOutCustomerIds" to optedOutCustomerIds.distinct().take(500),
            "sentCount" to sentCount.coerceIn(0L, 50000L),
            "skippedCount" to skippedCount.coerceIn(0L, 50000L),
            "targetCount" to targetCount.coerceIn(0L, 50000L),
            "status" to newStatus.name,
            "lastDispatchedAtMillis" to System.currentTimeMillis(),
            "scheduledAtMillis" to nextScheduledAtMillis?.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("businesses").document(businessId)
            .collection("broadcast_campaigns").document(campaignId)
            .update(updates)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/broadcast_campaigns/$campaignId")
        Result.failure(e)
    }

    suspend fun updateBroadcastCampaignStatus(
        businessId: String,
        campaignId: String,
        status: BroadcastCampaignStatus,
        scheduledAtMillis: Long? = null,
        resetProgress: Boolean = false
    ): Result<Unit> = try {
        requireUid()
        val updates = mutableMapOf<String, Any?>(
            "status" to status.name,
            "scheduledAtMillis" to scheduledAtMillis?.coerceAtLeast(0L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (resetProgress) {
            updates["dispatchedCustomerIds"] = emptyList<String>()
            updates["sentCount"] = 0L
            updates["skippedCount"] = 0L
        }
        db.collection("businesses").document(businessId)
            .collection("broadcast_campaigns").document(campaignId)
            .update(updates)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/broadcast_campaigns/$campaignId")
        Result.failure(e)
    }

    suspend fun logBroadcastMessageToInbox(
        business: Business,
        customer: Customer,
        renderedMessage: String
    ): Result<Unit> = try {
        requireUid()
        val bizRef = db.collection("businesses").document(business.id)
        val convRef = bizRef.collection("conversations").document()
        val msgRef = bizRef.collection("messages").document()
        val batch = db.batch()
        val cleanName = customer.name.trim().ifBlank { "WhatsApp Customer" }.take(140)
        val cleanPhone = (customer.whatsappContact?.takeIf { it.isNotBlank() } ?: customer.phone).trim().take(40)

        batch.set(
            convRef,
            mapOf(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "customerId" to customer.id.takeIf { it.isNotBlank() },
                "customerName" to cleanName,
                "customerPhone" to cleanPhone.takeIf { it.isNotBlank() },
                "channel" to ChannelType.WHATSAPP.name,
                "status" to ConversationStatus.REPLIED.name,
                "handoverState" to HandoverState.AI_ASSISTED.name,
                "lastMessagePreview" to renderedMessage.take(240),
                "unreadCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
        )
        batch.set(
            msgRef,
            mapOf(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "conversationId" to convRef.id,
                "senderType" to MessageSenderType.STAFF.name,
                "senderName" to "${business.name.take(60)} (WA Broadcast)",
                "body" to renderedMessage.take(4000),
                "channel" to ChannelType.WHATSAPP.name,
                "deliveryStatus" to DeliveryMsgStatus.SENT.name,
                "internalNote" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/messages")
        Result.failure(e)
    }

    suspend fun logAutoReplySimulationToInbox(
        business: Business,
        customerName: String,
        incomingMessage: String,
        autoReplyText: String,
        handoverRequested: Boolean
    ): Result<String> = try {
        requireUid()
        val bizRef = db.collection("businesses").document(business.id)
        val convRef = bizRef.collection("conversations").document()
        val inMsgRef = bizRef.collection("messages").document()
        val outMsgRef = bizRef.collection("messages").document()
        val batch = db.batch()

        val cleanName = customerName.trim().ifBlank { "WhatsApp Enquiry" }.take(140)
        val convPayload = mapOf(
            "businessId" to business.id,
            "ownerId" to business.ownerId,
            "memberUids" to business.memberUids,
            "customerName" to cleanName,
            "channel" to ChannelType.WHATSAPP.name,
            "status" to ConversationStatus.REPLIED.name,
            "handoverState" to if (handoverRequested) HandoverState.HANDOVER_REQUESTED.name else HandoverState.AI_ASSISTED.name,
            "lastMessagePreview" to autoReplyText.trim().take(480),
            "unreadCount" to 0L,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val inMsgPayload = mapOf(
            "businessId" to business.id,
            "ownerId" to business.ownerId,
            "memberUids" to business.memberUids,
            "conversationId" to convRef.id,
            "senderType" to MessageSenderType.CUSTOMER.name,
            "senderName" to cleanName.take(120),
            "body" to incomingMessage.trim().take(4000),
            "channel" to ChannelType.WHATSAPP.name,
            "deliveryStatus" to DeliveryMsgStatus.LOCAL_ENTRY.name,
            "internalNote" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val outDelivery = if (business.whatsappConnected == true) {
            DeliveryMsgStatus.LOCAL_ENTRY
        } else {
            DeliveryMsgStatus.AWAITING_API_SETUP
        }
        val outMsgPayload = mapOf(
            "businessId" to business.id,
            "ownerId" to business.ownerId,
            "memberUids" to business.memberUids,
            "conversationId" to convRef.id,
            "senderType" to MessageSenderType.AI_DRAFT.name,
            "senderName" to "ReplyPilot Auto-Reply",
            "body" to autoReplyText.trim().take(4000),
            "channel" to ChannelType.WHATSAPP.name,
            "deliveryStatus" to outDelivery.name,
            "internalNote" to false,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        batch.set(convRef, convPayload)
        batch.set(inMsgRef, inMsgPayload)
        batch.set(outMsgRef, outMsgPayload)
        batch.commit().await()
        Result.success(convRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "businesses/${business.id}/conversations")
        Result.failure(e)
    }

    suspend fun updateStaffAvailability(
        businessId: String,
        staffId: String,
        availability: StaffAvailability,
        leaveNote: String? = null
    ): Result<Unit> = try {
        requireUid()
        val updates = mutableMapOf<String, Any>(
            "availability" to availability.name,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        leaveNote?.trim()?.takeIf { it.isNotBlank() }?.let { updates["leaveNote"] = it.take(300) }
        db.collection("businesses").document(businessId)
            .collection("staff").document(staffId)
            .update(updates)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/staff/$staffId")
        Result.failure(e)
    }

    suspend fun saveLeaveRequest(
        business: Business,
        staffId: String,
        staffName: String,
        startDateIso: String,
        endDateIso: String,
        reason: String
    ): Result<String> = try {
        requireUid()
        val col = db.collection("businesses").document(business.id).collection("leave_requests")
        val docRef = col.document()
        docRef.set(
            mapOf(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "staffId" to staffId.trim().take(128),
                "staffName" to staffName.trim().take(120),
                "startDateIso" to startDateIso.trim().take(40),
                "endDateIso" to endDateIso.trim().take(40),
                "reason" to reason.trim().take(500),
                "status" to LeaveStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(docRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "businesses/${business.id}/leave_requests")
        Result.failure(e)
    }

    suspend fun updateLeaveRequestStatus(
        businessId: String,
        leaveId: String,
        staffId: String,
        status: LeaveStatus,
        reviewedByName: String
    ): Result<Unit> = try {
        requireUid()
        val bizRef = db.collection("businesses").document(businessId)
        val batch = db.batch()
        batch.update(
            bizRef.collection("leave_requests").document(leaveId),
            mapOf(
                "status" to status.name,
                "reviewedByName" to reviewedByName.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (status == LeaveStatus.APPROVED && staffId.isNotBlank()) {
            batch.update(
                bizRef.collection("staff").document(staffId),
                mapOf(
                    "availability" to StaffAvailability.ON_LEAVE.name,
                    "leaveNote" to "Approved leave (reviewed by ${reviewedByName.take(60)})",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/leave_requests/$leaveId")
        Result.failure(e)
    }

    suspend fun saveWebsiteVisitor(
        business: Business,
        visitorId: String?,
        visitorName: String,
        sessionCode: String,
        phone: String?,
        currentPage: String,
        referrerSource: String?,
        deviceType: String?,
        locationLabel: String?,
        pageViews: Long,
        sessionMinutes: Long,
        cartItemsCount: Long,
        cartValueKobo: Long,
        status: VisitorStatus,
        conversationId: String?,
        assignedStaffName: String?,
        bounced: Boolean? = null,
        notes: String?
    ): Result<String> = try {
        requireUid()
        val col = db.collection("businesses").document(business.id).collection("website_visitors")
        val cleanPhone = phone?.trim()?.takeIf { it.isNotBlank() }?.let { NigerianGeo.normalizeNigerianPhone(it) }?.take(40)
        val resolvedBounced = bounced ?: (pageViews.coerceAtLeast(1L) <= 1L && sessionMinutes <= 1L && cartItemsCount == 0L && status == VisitorStatus.IDLE)
        if (visitorId.isNullOrBlank()) {
            val docRef = col.document()
            val payload = mapOf<String, Any?>(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "visitorName" to visitorName.trim().ifBlank { "Storefront Visitor" }.take(140),
                "sessionCode" to sessionCode.trim().ifBlank { "WEB-${(1000..9999).random()}" }.take(60),
                "phone" to cleanPhone,
                "currentPage" to currentPage.trim().ifBlank { "/" }.take(300),
                "referrerSource" to referrerSource?.trim()?.takeIf { it.isNotBlank() }?.take(120),
                "deviceType" to deviceType?.trim()?.takeIf { it.isNotBlank() }?.take(60),
                "locationLabel" to locationLabel?.trim()?.takeIf { it.isNotBlank() }?.take(120),
                "pageViews" to pageViews.coerceAtLeast(1L),
                "sessionMinutes" to sessionMinutes.coerceAtLeast(0L),
                "cartItemsCount" to cartItemsCount.coerceAtLeast(0L),
                "cartValueKobo" to cartValueKobo.coerceAtLeast(0L),
                "status" to status.name,
                "conversationId" to conversationId?.takeIf { it.isNotBlank() }?.take(128),
                "assignedStaffName" to assignedStaffName?.takeIf { it.isNotBlank() }?.take(120),
                "lastSeenIso" to DateFormatters.todayIso(),
                "bounced" to resolvedBounced,
                "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            docRef.set(payload).await()
            Result.success(docRef.id)
        } else {
            val updates = mapOf<String, Any?>(
                "visitorName" to visitorName.trim().ifBlank { "Storefront Visitor" }.take(140),
                "sessionCode" to sessionCode.trim().take(60),
                "phone" to cleanPhone,
                "currentPage" to currentPage.trim().ifBlank { "/" }.take(300),
                "referrerSource" to referrerSource?.trim()?.take(120),
                "deviceType" to deviceType?.trim()?.take(60),
                "locationLabel" to locationLabel?.trim()?.take(120),
                "pageViews" to pageViews.coerceAtLeast(1L),
                "sessionMinutes" to sessionMinutes.coerceAtLeast(0L),
                "cartItemsCount" to cartItemsCount.coerceAtLeast(0L),
                "cartValueKobo" to cartValueKobo.coerceAtLeast(0L),
                "status" to status.name,
                "conversationId" to conversationId?.take(128),
                "assignedStaffName" to assignedStaffName?.take(120),
                "lastSeenIso" to DateFormatters.todayIso(),
                "bounced" to (bounced ?: resolvedBounced),
                "notes" to notes?.trim()?.take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            col.document(visitorId).update(updates).await()
            Result.success(visitorId)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/website_visitors")
        Result.failure(e)
    }

    suspend fun updateWebsiteVisitorFields(
        businessId: String,
        visitorId: String,
        updates: Map<String, Any?>
    ): Result<Unit> = try {
        requireUid()
        val clean = updates.filterValues { it != null }.toMutableMap()
        clean["updatedAt"] = FieldValue.serverTimestamp()
        db.collection("businesses").document(businessId)
            .collection("website_visitors").document(visitorId)
            .update(clean)
            .await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/$businessId/website_visitors/$visitorId")
        Result.failure(e)
    }

    suspend fun recordWebsiteChatTurn(
        business: Business,
        existingConversation: Conversation?,
        visitorId: String?,
        visitorName: String,
        visitorPhone: String?,
        visitorIncomingMessage: String?,
        botReplyBody: String?,
        systemNoteBody: String?,
        targetHandoverState: HandoverState,
        handoverSummary: String?,
        assignedStaff: StaffMember?,
        visitorTargetStatus: VisitorStatus
    ): Result<String> = try {
        requireUid()
        val bizRef = db.collection("businesses").document(business.id)
        val convRef = if (existingConversation != null) {
            bizRef.collection("conversations").document(existingConversation.id)
        } else {
            bizRef.collection("conversations").document()
        }
        val batch = db.batch()
        val cleanName = visitorName.trim().ifBlank { "Website Visitor" }.take(140)
        val cleanPhone = visitorPhone?.trim()?.takeIf { it.isNotBlank() }?.let { NigerianGeo.normalizeNigerianPhone(it) }?.take(40)
        val preview = (botReplyBody ?: visitorIncomingMessage ?: systemNoteBody ?: "Website chat update").trim().take(480)
        val convStatus = if (botReplyBody != null) ConversationStatus.REPLIED else ConversationStatus.NEW

        if (existingConversation == null) {
            val convPayload = mapOf<String, Any?>(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "customerName" to cleanName,
                "customerPhone" to cleanPhone,
                "channel" to ChannelType.WEBSITE_CHAT.name,
                "status" to convStatus.name,
                "handoverState" to targetHandoverState.name,
                "handoverSummary" to handoverSummary?.take(1000),
                "assignedStaffId" to assignedStaff?.id,
                "assignedStaffName" to assignedStaff?.name?.take(120),
                "lastMessagePreview" to preview,
                "unreadCount" to if (targetHandoverState == HandoverState.HANDOVER_REQUESTED) 1L else 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(convRef, convPayload)
        } else {
            val convUpdates = mutableMapOf<String, Any>(
                "status" to convStatus.name,
                "handoverState" to targetHandoverState.name,
                "lastMessagePreview" to preview,
                "unreadCount" to if (targetHandoverState == HandoverState.HANDOVER_REQUESTED) 1L else 0L,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            handoverSummary?.let { convUpdates["handoverSummary"] = it.take(1000) }
            assignedStaff?.let {
                convUpdates["assignedStaffId"] = it.id
                convUpdates["assignedStaffName"] = it.name.take(120)
            }
            batch.update(convRef, convUpdates)
        }

        if (!visitorIncomingMessage.isNullOrBlank()) {
            val inRef = bizRef.collection("messages").document()
            batch.set(
                inRef,
                mapOf(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "conversationId" to convRef.id,
                    "senderType" to MessageSenderType.CUSTOMER.name,
                    "senderName" to cleanName.take(120),
                    "body" to visitorIncomingMessage.trim().take(4000),
                    "channel" to ChannelType.WEBSITE_CHAT.name,
                    "deliveryStatus" to DeliveryMsgStatus.LOCAL_ENTRY.name,
                    "internalNote" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        if (!botReplyBody.isNullOrBlank()) {
            val botRef = bizRef.collection("messages").document()
            batch.set(
                botRef,
                mapOf(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "conversationId" to convRef.id,
                    "senderType" to MessageSenderType.AI_DRAFT.name,
                    "senderName" to "ReplyPilot Web Bot",
                    "body" to botReplyBody.trim().take(4000),
                    "channel" to ChannelType.WEBSITE_CHAT.name,
                    "deliveryStatus" to DeliveryMsgStatus.LOCAL_ENTRY.name,
                    "internalNote" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        if (!systemNoteBody.isNullOrBlank()) {
            val sysRef = bizRef.collection("messages").document()
            batch.set(
                sysRef,
                mapOf(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "conversationId" to convRef.id,
                    "senderType" to MessageSenderType.SYSTEM.name,
                    "senderName" to "Handover Automation",
                    "body" to systemNoteBody.trim().take(4000),
                    "channel" to ChannelType.WEBSITE_CHAT.name,
                    "deliveryStatus" to DeliveryMsgStatus.LOCAL_ENTRY.name,
                    "internalNote" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        if (!visitorId.isNullOrBlank()) {
            val vUpdates = mutableMapOf<String, Any>(
                "status" to visitorTargetStatus.name,
                "conversationId" to convRef.id,
                "lastSeenIso" to DateFormatters.todayIso(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val resolvedStaffName = assignedStaff?.name ?: existingConversation?.assignedStaffName
            resolvedStaffName?.takeIf { it.isNotBlank() }?.let { vUpdates["assignedStaffName"] = it.take(120) }
            batch.update(bizRef.collection("website_visitors").document(visitorId), vUpdates)
        }

        batch.commit().await()
        Result.success(convRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/website_visitors")
        Result.failure(e)
    }

    suspend fun upsertDevicePushToken(
        business: Business,
        token: String,
        whatsappOrdersEnabled: Boolean,
        paymentAlertsEnabled: Boolean,
        notificationsPermitted: Boolean,
        deviceLabel: String,
        appVersion: String
    ): Result<String> = try {
        val uid = requireUid()
        val cleanToken = token.trim()
        require(cleanToken.length in 16..512) { "Invalid FCM registration token." }
        val docId = FcmTokenStorage.deterministicTokenDocId(uid, cleanToken)
        val docRef = db.collection("businesses").document(business.id)
            .collection("device_tokens").document(docId)
        val existing = docRef.get().await()
        val cleanLabel = deviceLabel.trim().ifBlank { "Android Device" }.take(120)
        val cleanVersion = appVersion.trim().ifBlank { "1.0" }.take(40)

        if (existing.exists()) {
            docRef.update(
                mapOf(
                    "token" to cleanToken,
                    "deviceLabel" to cleanLabel,
                    "whatsappOrdersEnabled" to whatsappOrdersEnabled,
                    "paymentAlertsEnabled" to paymentAlertsEnabled,
                    "notificationsPermitted" to notificationsPermitted,
                    "appVersion" to cleanVersion,
                    "memberUids" to business.memberUids,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            docRef.set(
                mapOf(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "userId" to uid,
                    "token" to cleanToken,
                    "platform" to "ANDROID",
                    "deviceLabel" to cleanLabel,
                    "whatsappOrdersEnabled" to whatsappOrdersEnabled,
                    "paymentAlertsEnabled" to paymentAlertsEnabled,
                    "notificationsPermitted" to notificationsPermitted,
                    "appVersion" to cleanVersion,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(docId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/device_tokens")
        Result.failure(e)
    }

    suspend fun deleteDevicePushToken(businessId: String, tokenDocId: String): Result<Unit> = try {
        requireUid()
        db.collection("businesses").document(businessId)
            .collection("device_tokens").document(tokenDocId)
            .delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "businesses/$businessId/device_tokens/$tokenDocId")
        Result.failure(e)
    }
}
