package com.example.ui.viewmodel

import android.app.Activity
import android.content.Context
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.billing.AiCreditTopUpPack
import com.example.billing.PlayBillingManager
import com.example.billing.PlayBillingServerVerifier
import com.example.billing.PlayBillingUiState
import com.example.core.AutoReplyMatcher
import com.example.core.AutoReplyStarterPreset
import com.example.core.BroadcastCampaignEngine
import com.example.core.BroadcastRecipient
import com.example.core.BroadcastStarterPreset
import com.example.core.CurrencyFormat
import com.example.core.DateFormatters
import com.example.core.DeveloperBundleExporter
import com.example.core.DeveloperZipOptions
import com.example.core.DeveloperZipPayload
import com.example.core.DeveloperZipResult
import com.example.core.DispatchGeoEngine
import com.example.core.DocumentFileProcessor
import com.example.core.GeneratedBrandPalette
import com.example.core.ImageBitmapLoader
import com.example.core.LogoBrandingEngine
import com.example.core.PickedDocumentPayload
import com.example.core.SystemActions
import com.example.core.WebsiteChatEngine
import com.example.core.WhatsAppCloudClient
import com.example.security.CompliancePreferences
import com.example.security.DeveloperAccessManager
import com.example.data.local.LocalWorkspaceStore
import com.example.data.model.AiPlan
import com.example.data.model.AiUsageLog
import com.example.data.model.AutoReplyMode
import com.example.data.model.AutoReplyRule
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.BrandingMode
import com.example.data.model.BroadcastCampaign
import com.example.data.model.BroadcastCampaignStatus
import com.example.data.model.BroadcastScheduleMode
import com.example.data.model.Business
import com.example.data.model.BusinessExpense
import com.example.data.model.BuyingIntent
import com.example.data.model.CartRecovery
import com.example.data.model.CartRecoveryStatus
import com.example.data.model.ChannelType
import com.example.data.model.ChatMessage
import com.example.data.model.Conversation
import com.example.data.model.ConversationStatus
import com.example.data.model.Customer
import com.example.data.model.DeliveryMsgStatus
import com.example.data.model.DeliveryRecord
import com.example.data.model.DevicePushToken
import com.example.data.model.ExpenseCategory
import com.example.data.model.FollowUp
import com.example.data.model.FollowUpPriority
import com.example.data.model.FollowUpStatus
import com.example.data.model.HandoverState
import com.example.data.model.Lead
import com.example.data.model.LeadStage
import com.example.data.model.LeaveRequest
import com.example.data.model.LeaveStatus
import com.example.data.model.MessageSenderType
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentKind
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.Product
import com.example.data.model.QuickReply
import com.example.data.model.ReplyTone
import com.example.data.model.Rider
import com.example.data.model.RiderLedgerStatus
import com.example.data.model.RiderTrackingStatus
import com.example.data.model.StaffAvailability
import com.example.data.model.StaffMember
import com.example.data.model.StaffRole
import com.example.data.model.StockMovement
import com.example.data.model.ThemeMode
import com.example.data.model.TriggerMatchType
import com.example.data.model.UserAccount
import com.example.data.model.VisitorStatus
import com.example.data.model.WebsiteVisitor
import com.example.data.repository.AiDraftResult
import com.example.data.repository.AiProviderAdapter
import com.example.data.repository.AutoReplyTemplateGeneration
import com.example.data.repository.BroadcastCampaignCopyGeneration
import com.example.data.repository.DocumentAnalysisResult
import com.example.data.repository.DocumentExtractedField
import com.example.data.repository.FirebaseGeminiAiRepository
import com.example.data.repository.InboxOrderExtraction
import com.example.data.repository.OperationsRepository
import com.example.data.repository.ProductPhotoAnalysisResult
import com.example.data.repository.ReceiptVerificationResult
import com.example.data.repository.ReplyPilotRepository
import com.example.data.sql.AnalyzedDocumentEntity
import com.example.data.sql.ReplyPilotSqlDatabase
import com.example.data.sql.RiderGpsWaypointEntity
import com.example.data.sql.SqlOperationalRepository
import com.example.data.sql.SqlOrderMetricsTuple
import com.example.data.sql.SqlOrderSnapshotEntity
import com.example.data.sql.SqlSyncEventEntity
import com.example.notifications.FcmTokenStorage
import com.example.notifications.PushAlertCategory
import com.example.notifications.PushNotificationManager
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface AiDrafterUiState {
    data object Idle : AiDrafterUiState
    data object Loading : AiDrafterUiState
    data class Success(val result: AiDraftResult) : AiDrafterUiState
    data class Error(val message: String) : AiDrafterUiState
}

data class AutoReplySimulationResult(
    val incomingMessage: String,
    val customerName: String,
    val matchedRule: AutoReplyRule?,
    val matchedTriggers: List<String>,
    val generatedReply: String,
    val detectedIntent: BuyingIntent?,
    val usedGemini: Boolean,
    val modelUsed: String?
)

data class WebsiteBotTurnResult(
    val visitorName: String,
    val incomingMessage: String,
    val botReply: String,
    val handedOver: Boolean,
    val handoverReason: String,
    val matchedTriggers: List<String>,
    val assignedStaffName: String?,
    val handoverState: HandoverState,
    val usedGemini: Boolean,
    val modelUsed: String?,
    val conversationId: String?
)

data class FcmRegistrationUiState(
    val token: String? = null,
    val isSyncing: Boolean = false,
    val isSyncedToCloud: Boolean = false,
    val lastSyncedAtMillis: Long = 0L,
    val lastError: String? = null
)

data class InboxCreatedOrderOutcome(
    val orderNumber: String,
    val customerName: String,
    val customerPhone: String,
    val totalKobo: Long,
    val outstandingKobo: Long,
    val paymentLink: String?,
    val customerPaymentMessage: String,
    val whatsappLaunchUrl: String?
)

data class WhatsAppFallbackLaunchEvent(
    val recipientName: String,
    val messageBody: String,
    val whatsappUrl: String,
    val reason: String
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repo: ReplyPilotRepository,
    private val opsRepo: OperationsRepository,
    private val aiRepo: AiProviderAdapter,
    val currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    val isCloudAuthenticated: Boolean = true,
    private val sqlRepo: SqlOperationalRepository? = null
) : ViewModel() {

    private val localStore: LocalWorkspaceStore? =
        if (isCloudAuthenticated) null else LocalWorkspaceStore(currentUserId)

    private companion object {
        const val TAG = "MainViewModel"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w(TAG, "Error observing $label", root)
                emit(UiState.Error(root.message ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private fun <T> Flow<List<T>>.toListState(label: String): StateFlow<List<T>> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing $label", firestoreError ?: error)
            _bannerError.value = (firestoreError ?: error).localizedMessage ?: "Failed to load $label"
            emit(emptyList())
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val userAccountState: StateFlow<UiState<UserAccount?>> =
        (localStore?.userAccount ?: repo.observeUserAccount(currentUserId)).toUiState("user profile")

    val businessesState: StateFlow<UiState<List<Business>>> =
        (localStore?.businesses ?: repo.observeBusinesses(currentUserId)).toUiState("businesses")

    val activeBusiness: StateFlow<Business?> = combine(
        businessesState,
        userAccountState
    ) { bizState, userState ->
        val list = (bizState as? UiState.Success)?.data.orEmpty()
        val preferredId = (userState as? UiState.Success)?.data?.activeBusinessId
        list.firstOrNull { it.id == preferredId } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    private fun <T> activeBizFlow(block: (String) -> Flow<List<T>>): Flow<List<T>> =
        activeBusiness.flatMapLatest { biz ->
            if (biz == null) flowOf(emptyList()) else block(biz.id)
        }

    val staffMembers: StateFlow<List<StaffMember>> =
        activeBizFlow { bizId ->
            localStore?.staff?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeStaff(bizId, currentUserId)
        }.toListState("staff")

    val customers: StateFlow<List<Customer>> =
        activeBizFlow { bizId ->
            localStore?.customers?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeCustomers(bizId, currentUserId)
        }.toListState("customers")

    val conversations: StateFlow<List<Conversation>> =
        activeBizFlow { bizId ->
            localStore?.conversations?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeConversations(bizId, currentUserId)
        }.toListState("conversations")

    val messages: StateFlow<List<ChatMessage>> =
        activeBizFlow { bizId ->
            localStore?.messages?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeMessages(bizId, currentUserId)
        }.toListState("messages")

    val leads: StateFlow<List<Lead>> =
        activeBizFlow { bizId ->
            localStore?.leads?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeLeads(bizId, currentUserId)
        }.toListState("leads")

    val products: StateFlow<List<Product>> =
        activeBizFlow { bizId ->
            localStore?.products?.map { list -> list.filter { it.businessId == bizId } }
                ?: opsRepo.observeProducts(bizId, currentUserId)
        }.toListState("products")

    val stockMovements: StateFlow<List<StockMovement>> =
        activeBizFlow { bizId ->
            localStore?.stockMovements?.map { list -> list.filter { it.businessId == bizId } }
                ?: opsRepo.observeStockMovements(bizId, currentUserId)
        }.toListState("stock movements")

    val orders: StateFlow<List<Order>> =
        activeBizFlow { bizId ->
            localStore?.orders?.map { list -> list.filter { it.businessId == bizId } }
                ?: opsRepo.observeOrders(bizId, currentUserId)
        }.toListState("orders")

    val payments: StateFlow<List<PaymentRecord>> =
        activeBizFlow { bizId ->
            localStore?.payments?.map { list -> list.filter { it.businessId == bizId } }
                ?: opsRepo.observePayments(bizId, currentUserId)
        }.toListState("payments")

    val riders: StateFlow<List<Rider>> =
        activeBizFlow { bizId ->
            localStore?.riders?.map { list -> list.filter { it.businessId == bizId } }
                ?: opsRepo.observeRiders(bizId, currentUserId)
        }.toListState("riders")

    val deliveries: StateFlow<List<DeliveryRecord>> =
        activeBizFlow { bizId ->
            localStore?.deliveries?.map { list -> list.filter { it.businessId == bizId } }
                ?: opsRepo.observeDeliveries(bizId, currentUserId)
        }.toListState("deliveries")

    val followUps: StateFlow<List<FollowUp>> =
        activeBizFlow { bizId ->
            localStore?.followUps?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeFollowUps(bizId, currentUserId)
        }.toListState("follow-ups")

    val quickReplies: StateFlow<List<QuickReply>> =
        activeBizFlow { bizId ->
            localStore?.quickReplies?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeQuickReplies(bizId, currentUserId)
        }.toListState("quick replies")

    val bookings: StateFlow<List<Booking>> =
        activeBizFlow { bizId ->
            localStore?.bookings?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeBookings(bizId, currentUserId)
        }.toListState("bookings")

    val carts: StateFlow<List<CartRecovery>> =
        activeBizFlow { bizId ->
            localStore?.carts?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeCarts(bizId, currentUserId)
        }.toListState("cart recovery")

    val aiUsageLogs: StateFlow<List<AiUsageLog>> =
        activeBizFlow { bizId ->
            localStore?.aiUsage?.map { list -> list.filter { it.businessId == bizId } }
                ?: opsRepo.observeAiUsage(bizId, currentUserId)
        }.toListState("AI usage")

    val expenses: StateFlow<List<BusinessExpense>> =
        activeBizFlow { bizId ->
            localStore?.expenses?.map { list -> list.filter { it.businessId == bizId } }
                ?: opsRepo.observeExpenses(bizId, currentUserId)
        }.toListState("expenses")

    val leaveRequests: StateFlow<List<LeaveRequest>> =
        activeBizFlow { bizId ->
            localStore?.leaveRequests?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeLeaveRequests(bizId, currentUserId)
        }.toListState("leave requests")

    val websiteVisitors: StateFlow<List<WebsiteVisitor>> =
        activeBizFlow { bizId ->
            localStore?.websiteVisitors?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeWebsiteVisitors(bizId, currentUserId)
        }.toListState("website visitors")

    val devicePushTokens: StateFlow<List<DevicePushToken>> =
        activeBizFlow { bizId ->
            if (localStore != null) flowOf(emptyList())
            else repo.observeDevicePushTokens(bizId, currentUserId)
        }.toListState("device push tokens")

    private val _actingRole = MutableStateFlow(StaffRole.OWNER)
    val actingRole: StateFlow<StaffRole> = _actingRole.asStateFlow()

    val autoReplyRules: StateFlow<List<AutoReplyRule>> =
        activeBizFlow { bizId ->
            localStore?.autoReplyRules?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeAutoReplyRules(bizId, currentUserId)
        }
            .map { list ->
                list.sortedWith(
                    compareBy<AutoReplyRule> { it.priority.coerceIn(1L, 100L) }
                        .thenBy { it.ruleName.lowercase() }
                )
            }
            .toListState("auto-reply rules")

    val broadcastCampaigns: StateFlow<List<BroadcastCampaign>> =
        activeBizFlow { bizId ->
            localStore?.broadcastCampaigns?.map { list -> list.filter { it.businessId == bizId } }
                ?: repo.observeBroadcastCampaigns(bizId, currentUserId)
        }
            .map { list ->
                list.sortedWith(
                    compareByDescending<BroadcastCampaign> { it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L }
                        .thenBy { it.campaignName.lowercase() }
                )
            }
            .toListState("broadcast campaigns")

    private val _snackMessage = MutableStateFlow<String?>(null)
    val snackMessage: StateFlow<String?> = _snackMessage.asStateFlow()

    private val _bannerError = MutableStateFlow<String?>(null)
    val bannerError: StateFlow<String?> = _bannerError.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    // AI Drafter State
    private val _aiDrafterState = MutableStateFlow<AiDrafterUiState>(AiDrafterUiState.Idle)
    val aiDrafterState: StateFlow<AiDrafterUiState> = _aiDrafterState.asStateFlow()

    private val _aiCoachReport = MutableStateFlow<UiState<String>?>(null)
    val aiCoachReport: StateFlow<UiState<String>?> = _aiCoachReport.asStateFlow()

    // WhatsApp Auto-Reply Rule AI Generation & Simulation States
    private val _ruleAiDraftState = MutableStateFlow<UiState<AutoReplyTemplateGeneration>?>(null)
    val ruleAiDraftState: StateFlow<UiState<AutoReplyTemplateGeneration>?> = _ruleAiDraftState.asStateFlow()

    private val _ruleSimulationState = MutableStateFlow<UiState<AutoReplySimulationResult>?>(null)
    val ruleSimulationState: StateFlow<UiState<AutoReplySimulationResult>?> = _ruleSimulationState.asStateFlow()

    private val _websiteBotTestState = MutableStateFlow<UiState<WebsiteBotTurnResult>?>(null)
    val websiteBotTestState: StateFlow<UiState<WebsiteBotTurnResult>?> = _websiteBotTestState.asStateFlow()

    private val _broadcastAiDraftState = MutableStateFlow<UiState<BroadcastCampaignCopyGeneration>?>(null)
    val broadcastAiDraftState: StateFlow<UiState<BroadcastCampaignCopyGeneration>?> = _broadcastAiDraftState.asStateFlow()

    private val _inboxOrderExtractState = MutableStateFlow<UiState<InboxOrderExtraction>?>(null)
    val inboxOrderExtractState: StateFlow<UiState<InboxOrderExtraction>?> = _inboxOrderExtractState.asStateFlow()

    private val _inboxCreatedOrderOutcome = MutableStateFlow<InboxCreatedOrderOutcome?>(null)
    val inboxCreatedOrderOutcome: StateFlow<InboxCreatedOrderOutcome?> = _inboxCreatedOrderOutcome.asStateFlow()

    // Pre-filled Inbox draft when transferring from AI Drafter
    private val _pendingInboxDraft = MutableStateFlow<String?>(null)
    val pendingInboxDraft: StateFlow<String?> = _pendingInboxDraft.asStateFlow()

    // Temporary preview palette & persisted local logo URI before saving logo theme
    private val _previewPalette = MutableStateFlow<GeneratedBrandPalette?>(null)
    val previewPalette: StateFlow<GeneratedBrandPalette?> = _previewPalette.asStateFlow()

    private val _persistedLogoUri = MutableStateFlow<String?>(null)
    val persistedLogoUri: StateFlow<String?> = _persistedLogoUri.asStateFlow()

    private val _fcmUiState = MutableStateFlow(FcmRegistrationUiState())
    val fcmUiState: StateFlow<FcmRegistrationUiState> = _fcmUiState.asStateFlow()

    private val _billingUiState = MutableStateFlow(PlayBillingUiState())
    val billingUiState: StateFlow<PlayBillingUiState> = _billingUiState.asStateFlow()
    private var playBillingManager: PlayBillingManager? = null

    private val _waFallbackEvent = MutableStateFlow<WhatsAppFallbackLaunchEvent?>(null)
    val waFallbackEvent: StateFlow<WhatsAppFallbackLaunchEvent?> = _waFallbackEvent.asStateFlow()

    private val _receiptVerifyState = MutableStateFlow<UiState<ReceiptVerificationResult>?>(null)
    val receiptVerifyState: StateFlow<UiState<ReceiptVerificationResult>?> = _receiptVerifyState.asStateFlow()

    private val _productPhotoAiState = MutableStateFlow<UiState<ProductPhotoAnalysisResult>?>(null)
    val productPhotoAiState: StateFlow<UiState<ProductPhotoAnalysisResult>?> = _productPhotoAiState.asStateFlow()

    private val _productPhotoUriDraft = MutableStateFlow<String?>(null)
    val productPhotoUriDraft: StateFlow<String?> = _productPhotoUriDraft.asStateFlow()

    private val _isDispatchingCloudWa = MutableStateFlow(false)
    val isDispatchingCloudWa: StateFlow<Boolean> = _isDispatchingCloudWa.asStateFlow()

    // Room SQLite relational cache & telemetry history flows
    val sqlWaypoints: StateFlow<List<RiderGpsWaypointEntity>> =
        activeBizFlow { bizId -> sqlRepo?.observeWaypoints(bizId) ?: flowOf(emptyList()) }
            .toListState("SQL rider waypoints")

    val analyzedDocuments: StateFlow<List<AnalyzedDocumentEntity>> =
        activeBizFlow { bizId -> sqlRepo?.observeAnalyzedDocuments(bizId) ?: flowOf(emptyList()) }
            .toListState("SQL analyzed documents")

    val sqlOrderSnapshots: StateFlow<List<SqlOrderSnapshotEntity>> =
        activeBizFlow { bizId -> sqlRepo?.observeOrderSnapshots(bizId) ?: flowOf(emptyList()) }
            .toListState("SQL order snapshots")

    val sqlOrderMetrics: StateFlow<SqlOrderMetricsTuple> =
        activeBusiness.flatMapLatest { biz ->
            if (biz == null || sqlRepo == null) flowOf(SqlOrderMetricsTuple())
            else sqlRepo.observeOrderMetrics(biz.id)
        }
            .catch { emit(SqlOrderMetricsTuple()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), SqlOrderMetricsTuple())

    val sqlSyncEvents: StateFlow<List<SqlSyncEventEntity>> =
        activeBizFlow { bizId -> sqlRepo?.observeSyncEvents(bizId) ?: flowOf(emptyList()) }
            .toListState("SQL sync events")

    // Document & File Analyzer states
    private val _pickedDocument = MutableStateFlow<PickedDocumentPayload?>(null)
    val pickedDocument: StateFlow<PickedDocumentPayload?> = _pickedDocument.asStateFlow()

    private val _selectedSavedDocument = MutableStateFlow<AnalyzedDocumentEntity?>(null)
    val selectedSavedDocument: StateFlow<AnalyzedDocumentEntity?> = _selectedSavedDocument.asStateFlow()

    private val _docAnalysisState = MutableStateFlow<UiState<DocumentAnalysisResult>?>(null)
    val docAnalysisState: StateFlow<UiState<DocumentAnalysisResult>?> = _docAnalysisState.asStateFlow()

    private val _docQaHistory = MutableStateFlow<List<Pair<String, String>>>(emptyList())
    val docQaHistory: StateFlow<List<Pair<String, String>>> = _docQaHistory.asStateFlow()

    private val _docQaState = MutableStateFlow<UiState<String>?>(null)
    val docQaState: StateFlow<UiState<String>?> = _docQaState.asStateFlow()

    init {
        if (isCloudAuthenticated) {
            viewModelScope.launch {
                repo.ensureUserProfile(userDisplayName, userEmail)
            }
        }
        if (sqlRepo != null) {
            viewModelScope.launch {
                combine(activeBusiness, orders) { biz, orderList ->
                    biz?.id to orderList
                }
                    .distinctUntilChanged()
                    .collect { (bizId, orderList) ->
                        if (!bizId.isNullOrBlank()) {
                            runCatching {
                                sqlRepo.syncOrdersToSql(bizId, orderList, "AUTO_SQLITE_SYNC")
                            }
                        }
                    }
            }
        }
    }

    fun clearSnack() { _snackMessage.value = null }
    fun clearError() { _bannerError.value = null }
    fun setActingRole(role: StaffRole) {
        _actingRole.value = role
        _snackMessage.value = "Active role perspective: ${role.label}"
    }
    fun consumeInboxDraft(): String? {
        val v = _pendingInboxDraft.value
        _pendingInboxDraft.value = null
        return v
    }

    fun sendDraftToInbox(text: String) {
        _pendingInboxDraft.value = text
        _snackMessage.value = "Draft ready to insert into Inbox composer."
    }

    fun analyzeLogoUri(
        context: Context,
        uri: Uri,
        autoApplyToActiveBusiness: Boolean = false,
        onComplete: (GeneratedBrandPalette) -> Unit = {}
    ) {
        viewModelScope.launch {
            val biz = activeBusiness.value
            val outcome = LogoBrandingEngine.persistAndExtractLogo(
                context = context,
                uri = uri,
                businessIdHint = biz?.id ?: "new_store"
            )
            _previewPalette.value = outcome.palette
            _persistedLogoUri.value = outcome.persistedLogoUri
            if (autoApplyToActiveBusiness && biz != null) {
                val updates = buildMap<String, Any?> {
                    outcome.persistedLogoUri?.let { put("logoUrl", it) }
                    put("brandingMode", BrandingMode.AUTO_LOGO.name)
                    put("brandPrimaryHex", outcome.palette.primaryHex)
                    put("brandSecondaryHex", outcome.palette.secondaryHex)
                    put("brandAccentHex", outcome.palette.accentHex)
                }
                updateBusinessSettings(
                    updates = updates,
                    toast = "Logo saved and app theme adapted (${outcome.palette.primaryHex})."
                )
            }
            onComplete(outcome.palette)
        }
    }

    fun uploadLogoForProfile(context: Context, uri: Uri, applyLogoThemeImmediately: Boolean = false) {
        viewModelScope.launch {
            val biz = activeBusiness.value ?: return@launch
            val outcome = LogoBrandingEngine.persistAndExtractLogo(
                context = context,
                uri = uri,
                businessIdHint = biz.id
            )
            _previewPalette.value = outcome.palette
            _persistedLogoUri.value = outcome.persistedLogoUri
            val updates = buildMap<String, Any?> {
                put("logoUrl", outcome.persistedLogoUri ?: uri.toString())
                if (applyLogoThemeImmediately) {
                    put("brandingMode", BrandingMode.AUTO_LOGO.name)
                    put("brandPrimaryHex", outcome.palette.primaryHex)
                    put("brandSecondaryHex", outcome.palette.secondaryHex)
                    put("brandAccentHex", outcome.palette.accentHex)
                }
            }
            val msg = if (applyLogoThemeImmediately) {
                "Business logo updated and app colors matched!"
            } else {
                "Logo uploaded. Optional: cater app colors to your logo in Appearance."
            }
            updateBusinessSettings(updates, msg)
        }
    }

    fun extractThemeFromExistingLogo(context: Context) {
        val biz = activeBusiness.value ?: return
        val logoStr = biz.logoUrl?.takeIf { it.isNotBlank() } ?: run {
            _snackMessage.value = "Upload a business logo first to extract its colors."
            return
        }
        viewModelScope.launch {
            val parsed = runCatching { Uri.parse(logoStr) }.getOrNull() ?: return@launch
            val palette = LogoBrandingEngine.extractPaletteFromUri(context, parsed)
            _previewPalette.value = palette
            updateBusinessSettings(
                updates = mapOf(
                    "brandingMode" to BrandingMode.AUTO_LOGO.name,
                    "brandPrimaryHex" to palette.primaryHex,
                    "brandSecondaryHex" to palette.secondaryHex,
                    "brandAccentHex" to palette.accentHex
                ),
                toast = "App theme catered to your business logo (${palette.primaryHex})."
            )
        }
    }

    fun removeBusinessLogo(resetThemeIfAutoLogo: Boolean = true) {
        val biz = activeBusiness.value ?: return
        _previewPalette.value = null
        _persistedLogoUri.value = null
        val updates = buildMap<String, Any?> {
            put("logoUrl", null)
            if (resetThemeIfAutoLogo && biz.brandingModeEnum() == BrandingMode.AUTO_LOGO) {
                put("brandingMode", BrandingMode.DEFAULT.name)
                put("brandPrimaryHex", "#176B4D")
                put("brandSecondaryHex", "#0E231D")
                put("brandAccentHex", "#E6F4EE")
            }
        }
        updateBusinessSettings(updates, "Business logo removed.")
    }

    fun clearPreviewPalette() {
        _previewPalette.value = null
        _persistedLogoUri.value = null
    }

    fun createBusiness(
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
        palette: GeneratedBrandPalette,
        includeStarterData: Boolean = false,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val durableLogoUrl = _persistedLogoUri.value ?: logoUrl
            val store = localStore
            if (store != null) {
                val bizId = store.createBusinessWithDefaults(
                    ownerName = ownerName,
                    businessName = businessName,
                    category = category,
                    email = email,
                    whatsappNumber = whatsappNumber,
                    address = address,
                    state = state,
                    currency = currency,
                    defaultTone = defaultTone,
                    logoUrl = durableLogoUrl,
                    brandingMode = brandingMode,
                    primaryHex = palette.primaryHex,
                    secondaryHex = palette.secondaryHex,
                    accentHex = palette.accentHex
                )
                if (includeStarterData) {
                    store.businesses.value.firstOrNull { it.id == bizId }?.let { store.seedStarterStoreData(it) }
                }
                _isSaving.value = false
                _previewPalette.value = null
                _persistedLogoUri.value = null
                _snackMessage.value = if (includeStarterData) {
                    "$businessName created with starter sample data (Device Mode)."
                } else {
                    "$businessName workspace created (Device Mode)."
                }
                onDone()
                return@launch
            }
            val res = repo.createBusinessWithDefaults(
                ownerName = ownerName,
                businessName = businessName,
                category = category,
                email = email,
                whatsappNumber = whatsappNumber,
                address = address,
                state = state,
                currency = currency,
                defaultTone = defaultTone,
                logoUrl = durableLogoUrl,
                brandingMode = brandingMode,
                primaryHex = palette.primaryHex,
                secondaryHex = palette.secondaryHex,
                accentHex = palette.accentHex
            )
            res.onSuccess { bizId ->
                if (includeStarterData) {
                    val tempBiz = Business(
                        id = bizId,
                        ownerId = currentUserId,
                        memberUids = listOf(currentUserId),
                        name = businessName.trim(),
                        category = category.trim(),
                        ownerName = ownerName.trim(),
                        email = email.trim(),
                        state = state,
                        currency = currency.ifBlank { "₦" },
                        defaultAiTone = defaultTone.name
                    )
                    seedCloudStarterData(tempBiz)
                }
                _isSaving.value = false
                _previewPalette.value = null
                _persistedLogoUri.value = null
                _snackMessage.value = if (includeStarterData) {
                    "$businessName created with starter sample data."
                } else {
                    "$businessName workspace created."
                }
                onDone()
            }.onFailure { err ->
                _isSaving.value = false
                _bannerError.value = err.localizedMessage ?: "Failed to create business."
            }
        }
    }

    fun switchBusiness(businessId: String) {
        localStore?.let {
            it.switchActiveBusiness(businessId)
            return
        }
        viewModelScope.launch {
            repo.switchActiveBusiness(businessId).onFailure {
                _bannerError.value = it.localizedMessage ?: "Could not switch business."
            }
        }
    }

    fun updateBusinessSettings(updates: Map<String, Any?>, toast: String = "Settings saved.") {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.updateBusinessSettings(biz.id, updates)
            _snackMessage.value = toast
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            repo.updateBusinessSettings(biz.id, updates)
                .onSuccess { _snackMessage.value = toast }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to update settings." }
            _isSaving.value = false
        }
    }

    fun refreshCachedFcmStatus(context: Context) {
        val appContext = context.applicationContext
        val biz = activeBusiness.value
        val cachedToken = FcmTokenStorage.getToken(appContext)
        val lastSyncedMillis = FcmTokenStorage.getLastSyncedMillis(appContext)
        val syncedForBiz = isCloudAuthenticated &&
            biz != null &&
            FcmTokenStorage.getLastBusinessId(appContext) == biz.id &&
            lastSyncedMillis > 0L
        _fcmUiState.value = _fcmUiState.value.copy(
            token = cachedToken ?: _fcmUiState.value.token,
            isSyncedToCloud = syncedForBiz,
            lastSyncedAtMillis = lastSyncedMillis
        )
    }

    fun syncFcmToken(context: Context, showToast: Boolean = false) {
        val appContext = context.applicationContext
        val biz = activeBusiness.value ?: return
        val waOrdersEnabled = biz.pushWhatsappOrders != false
        val paymentAlertsEnabled = biz.pushPaymentAlerts != false
        FcmTokenStorage.saveCategoryPreferences(appContext, biz.id, waOrdersEnabled, paymentAlertsEnabled)

        viewModelScope.launch {
            _fcmUiState.value = _fcmUiState.value.copy(isSyncing = true, lastError = null)
            val retrievedToken = try {
                FirebaseMessaging.getInstance().token.await()?.trim()?.takeIf { it.isNotBlank() }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Unable to retrieve live FCM token", e)
                null
            } ?: FcmTokenStorage.getToken(appContext)

            if (retrievedToken.isNullOrBlank()) {
                _fcmUiState.value = _fcmUiState.value.copy(
                    isSyncing = false,
                    isSyncedToCloud = false,
                    lastError = "FCM token unavailable on this device (requires Google Play Services)."
                )
                if (showToast) {
                    _bannerError.value = "Could not fetch FCM device token. Ensure Google Play Services is active."
                }
                return@launch
            }

            FcmTokenStorage.saveToken(appContext, retrievedToken)
            syncFcmTopicsBestEffort(biz.id, waOrdersEnabled, paymentAlertsEnabled)

            if (!isCloudAuthenticated) {
                _fcmUiState.value = FcmRegistrationUiState(
                    token = retrievedToken,
                    isSyncing = false,
                    isSyncedToCloud = false,
                    lastSyncedAtMillis = FcmTokenStorage.getLastSyncedMillis(appContext),
                    lastError = null
                )
                if (showToast) {
                    _snackMessage.value = "FCM device token fetched. Sign in with Google to sync it to Firestore."
                }
                return@launch
            }

            val deviceLabel = "${Build.MANUFACTURER} ${Build.MODEL}".trim().ifBlank { "Android Device" }
            val permitted = PushNotificationManager.areNotificationsPermitted(appContext)
            repo.upsertDevicePushToken(
                business = biz,
                token = retrievedToken,
                whatsappOrdersEnabled = waOrdersEnabled,
                paymentAlertsEnabled = paymentAlertsEnabled,
                notificationsPermitted = permitted,
                deviceLabel = deviceLabel,
                appVersion = BuildConfig.VERSION_NAME
            ).onSuccess {
                FcmTokenStorage.markSynced(appContext, retrievedToken, biz.id, currentUserId, biz.ownerId)
                _fcmUiState.value = FcmRegistrationUiState(
                    token = retrievedToken,
                    isSyncing = false,
                    isSyncedToCloud = true,
                    lastSyncedAtMillis = FcmTokenStorage.getLastSyncedMillis(appContext),
                    lastError = null
                )
                if (showToast) {
                    _snackMessage.value = "FCM push token synced for ${biz.name}."
                }
            }.onFailure { err ->
                _fcmUiState.value = _fcmUiState.value.copy(
                    token = retrievedToken,
                    isSyncing = false,
                    isSyncedToCloud = false,
                    lastError = err.localizedMessage ?: "Failed to sync FCM token."
                )
                if (showToast) {
                    _bannerError.value = err.localizedMessage ?: "Failed to sync FCM token."
                }
            }
        }
    }

    fun updatePushNotificationPreferences(
        context: Context,
        whatsappOrdersEnabled: Boolean? = null,
        paymentAlertsEnabled: Boolean? = null
    ) {
        val biz = activeBusiness.value ?: return
        val nextWa = whatsappOrdersEnabled ?: (biz.pushWhatsappOrders != false)
        val nextPay = paymentAlertsEnabled ?: (biz.pushPaymentAlerts != false)
        val updates = mutableMapOf<String, Any?>()
        if (whatsappOrdersEnabled != null) updates["pushWhatsappOrders"] = nextWa
        if (paymentAlertsEnabled != null) updates["pushPaymentAlerts"] = nextPay
        if (updates.isEmpty()) return

        FcmTokenStorage.saveCategoryPreferences(context.applicationContext, biz.id, nextWa, nextPay)
        val label = when {
            whatsappOrdersEnabled != null && paymentAlertsEnabled == null ->
                if (nextWa) "WhatsApp order push alerts enabled." else "WhatsApp order push alerts paused."
            paymentAlertsEnabled != null && whatsappOrdersEnabled == null ->
                if (nextPay) "Payment & transfer push alerts enabled." else "Payment & transfer push alerts paused."
            else -> "Mobile push alert preferences saved."
        }
        updateBusinessSettings(updates, label)
        syncFcmToken(context, showToast = false)
    }

    fun sendLocalPushPreview(context: Context, category: PushAlertCategory) {
        val biz = activeBusiness.value ?: return
        if (!PushNotificationManager.areNotificationsPermitted(context)) {
            _bannerError.value = "Enable Android notification permission first to preview push alerts."
            return
        }
        val payload = PushNotificationManager.buildLocalPreviewPayload(biz, category)
        val shown = PushNotificationManager.showPushNotification(
            context = context,
            payload = payload,
            respectCategoryPreference = false
        )
        if (shown) {
            _snackMessage.value = "${category.label} preview posted to Android notifications."
        } else {
            _bannerError.value = "Could not post notification. Check system notification settings."
        }
    }

    private suspend fun syncFcmTopicsBestEffort(
        businessId: String,
        whatsappOrdersEnabled: Boolean,
        paymentAlertsEnabled: Boolean
    ) {
        val safeBiz = businessId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val messaging = runCatching { FirebaseMessaging.getInstance() }.getOrNull() ?: return
        runCatching {
            val waTopic = "biz_${safeBiz}_whatsapp_orders"
            if (whatsappOrdersEnabled) messaging.subscribeToTopic(waTopic).await()
            else messaging.unsubscribeFromTopic(waTopic).await()
        }
        runCatching {
            val payTopic = "biz_${safeBiz}_payment_alerts"
            if (paymentAlertsEnabled) messaging.subscribeToTopic(payTopic).await()
            else messaging.unsubscribeFromTopic(payTopic).await()
        }
    }

    fun switchAiPlan(plan: AiPlan) {
        localStore?.let {
            it.switchAiPlan(plan)
            _snackMessage.value = "Switched to ${plan.displayName} plan (${plan.monthlyCredits} monthly AI credits)."
            return
        }
        viewModelScope.launch {
            repo.switchAiPlan(plan)
                .onSuccess { _snackMessage.value = "Switched to ${plan.displayName} plan (${plan.monthlyCredits} monthly AI credits)." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Plan switch failed." }
        }
    }

    fun grantTopUpCredits(credits: Long, sourceLabel: String) {
        val biz = activeBusiness.value
        localStore?.let {
            it.topUpAiCredits(biz, credits, sourceLabel)
            _snackMessage.value = "Added +$credits AI credits ($sourceLabel)."
            return
        }
        viewModelScope.launch {
            repo.topUpAiCredits(credits, biz, sourceLabel)
                .onSuccess { newLimit ->
                    _snackMessage.value = "Added +$credits AI credits! Monthly credit cap is now $newLimit."
                }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to apply AI credit pack." }
        }
    }

    fun ensurePlayBillingConnected(context: Context) {
        if (playBillingManager != null) return
        val appCtx = context.applicationContext
        val manager = PlayBillingManager(
            context = appCtx,
            onSubscriptionGranted = { plan, purchaseToken, orderId ->
                switchAiPlan(plan)
                _snackMessage.value = "Google Play ${plan.displayName} active${orderId?.let { " ($it)" }.orEmpty()}."
                val sku = PlayBillingManager.productIdForPlan(plan)
                if (sku != null) {
                    viewModelScope.launch {
                        val verify = PlayBillingServerVerifier.verifyPurchaseWithBackend(
                            context = appCtx,
                            productId = sku,
                            purchaseToken = purchaseToken,
                            orderId = orderId,
                            isSubscription = true
                        )
                        _billingUiState.value = _billingUiState.value.copy(serverVerificationNote = verify.message)
                    }
                }
            },
            onTopUpConsumed = { pack, purchaseToken, orderId ->
                val src = "${pack.title}${orderId?.let { " · $it" }.orEmpty()}"
                grantTopUpCredits(pack.credits, src)
                viewModelScope.launch {
                    val verify = PlayBillingServerVerifier.verifyPurchaseWithBackend(
                        context = appCtx,
                        productId = pack.productId,
                        purchaseToken = purchaseToken,
                        orderId = orderId,
                        isSubscription = false
                    )
                    _billingUiState.value = _billingUiState.value.copy(serverVerificationNote = verify.message)
                }
            },
            onStatusFeedback = { msg, isError ->
                if (isError) _bannerError.value = msg else _snackMessage.value = msg
            }
        )
        playBillingManager = manager
        viewModelScope.launch {
            manager.uiState.collect { state ->
                val existingNote = _billingUiState.value.serverVerificationNote
                _billingUiState.value = state.copy(serverVerificationNote = existingNote ?: state.serverVerificationNote)
            }
        }
        manager.connect()
    }

    fun refreshPlayBilling(context: Context) {
        ensurePlayBillingConnected(context)
        playBillingManager?.restorePurchases()
    }

    fun purchaseAiPlan(activity: Activity?, context: Context, plan: AiPlan) {
        ensurePlayBillingConnected(context)
        if (plan == AiPlan.FREE) {
            if (_billingUiState.value.activePlaySubscriptionPlan != null) {
                openPlaySubscriptions(context)
                _snackMessage.value = "Manage or cancel active subscriptions in Google Play Store."
            } else {
                switchAiPlan(AiPlan.FREE)
            }
            return
        }
        playBillingManager?.launchSubscriptionPurchase(activity, plan)
    }

    fun purchaseTopUpPack(activity: Activity?, context: Context, pack: AiCreditTopUpPack) {
        ensurePlayBillingConnected(context)
        playBillingManager?.launchTopUpPurchase(activity, pack)
    }

    fun openPlaySubscriptions(context: Context) {
        val url = "https://play.google.com/store/account/subscriptions?package=${context.packageName}"
        SystemActions.openUrl(context, url)
    }

    override fun onCleared() {
        super.onCleared()
        playBillingManager?.endConnection()
        playBillingManager = null
    }

    fun saveCustomer(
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
        notes: String?
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.saveCustomer(biz, customerId, name, phone, email, whatsapp, instagram, tiktok, address, state, tags, notes)
            _snackMessage.value = if (customerId == null) "Customer added." else "Customer updated."
            return
        }
        viewModelScope.launch {
            repo.saveCustomer(biz, customerId, name, phone, email, whatsapp, instagram, tiktok, address, state, tags, notes)
                .onSuccess { _snackMessage.value = if (customerId == null) "Customer added." else "Customer updated." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to save customer." }
        }
    }

    fun pickSmartAssignee(): StaffMember? {
        return WebsiteChatEngine.pickBalancedStaffAssignee(
            staffMembers = staffMembers.value,
            conversations = conversations.value
        )
    }

    fun createConversation(
        customerName: String,
        customerPhone: String?,
        channel: ChannelType,
        initialMessage: String,
        autoAssign: Boolean
    ) {
        val biz = activeBusiness.value ?: return
        val matchedCustomer = customers.value.firstOrNull {
            it.name.equals(customerName.trim(), ignoreCase = true) ||
                (!customerPhone.isNullOrBlank() && it.phone.endsWith(customerPhone.takeLast(8)))
        }
        val assignee = if (autoAssign) pickSmartAssignee() else null
        localStore?.let {
            it.createConversation(biz, matchedCustomer?.id, customerName, customerPhone, channel, initialMessage, assignee)
            _snackMessage.value = if (assignee != null) {
                "Conversation created and assigned to ${assignee.name}."
            } else {
                "Conversation created."
            }
            return
        }
        viewModelScope.launch {
            repo.createConversationWithInitialMessage(
                business = biz,
                customerId = matchedCustomer?.id,
                customerName = customerName,
                customerPhone = customerPhone,
                channel = channel,
                initialMessage = initialMessage,
                assignedStaff = assignee
            ).onSuccess {
                _snackMessage.value = if (assignee != null) {
                    "Conversation created and assigned to ${assignee.name}."
                } else {
                    "Conversation created."
                }
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "Failed to create conversation."
            }
        }
    }

    fun consumeWaFallbackEvent() {
        _waFallbackEvent.value = null
    }

    fun sendMessage(
        conversation: Conversation,
        body: String,
        internalNote: Boolean,
        context: Context? = null
    ) {
        val biz = activeBusiness.value ?: return
        val cleanBody = body.trim()
        if (cleanBody.isBlank()) return

        if (internalNote || conversation.channelEnum() != ChannelType.WHATSAPP || context == null) {
            localStore?.let {
                it.sendMessage(biz, conversation, cleanBody, internalNote)
                return
            }
            val senderName = biz.ownerName ?: "Staff"
            viewModelScope.launch {
                repo.addConversationMessage(
                    business = biz,
                    conversation = conversation,
                    senderType = MessageSenderType.STAFF,
                    senderName = senderName,
                    body = cleanBody,
                    internalNote = internalNote
                ).onFailure {
                    _bannerError.value = it.localizedMessage ?: "Failed to save message."
                }
            }
            return
        }

        // WhatsApp outbound reply with live Cloud API dispatch + automatic wa.me fallback
        viewModelScope.launch {
            _isDispatchingCloudWa.value = true
            try {
                val dispatchResult = WhatsAppCloudClient.sendTextMessage(
                    context = context,
                    business = biz,
                    recipientPhone = conversation.customerPhone,
                    messageBody = cleanBody
                )
                val deliveryStatus = if (dispatchResult.dispatchedViaCloudApi) {
                    DeliveryMsgStatus.SENT
                } else {
                    DeliveryMsgStatus.AWAITING_API_SETUP
                }

                localStore?.sendMessage(biz, conversation, cleanBody, internalNote = false, deliveryStatusOverride = deliveryStatus)
                    ?: repo.addConversationMessage(
                        business = biz,
                        conversation = conversation,
                        senderType = MessageSenderType.STAFF,
                        senderName = biz.ownerName ?: "Staff",
                        body = cleanBody,
                        internalNote = false,
                        deliveryStatusOverride = deliveryStatus
                    ).onFailure {
                        _bannerError.value = it.localizedMessage ?: "Failed to save message."
                    }

                if (dispatchResult.dispatchedViaCloudApi) {
                    _snackMessage.value = "Sent live via WhatsApp Cloud API to ${conversation.customerName}."
                } else {
                    _waFallbackEvent.value = WhatsAppFallbackLaunchEvent(
                        recipientName = conversation.customerName,
                        messageBody = cleanBody,
                        whatsappUrl = dispatchResult.whatsappUrl,
                        reason = dispatchResult.fallbackReason ?: "Cloud API not configured"
                    )
                    _snackMessage.value = "Saved reply · opening WhatsApp app (${dispatchResult.fallbackReason ?: "fallback"})."
                }
            } finally {
                _isDispatchingCloudWa.value = false
            }
        }
    }

    fun sendOrderReceiptOnWhatsApp(
        context: Context,
        order: Order,
        receiptText: String
    ) {
        val biz = activeBusiness.value ?: return
        viewModelScope.launch {
            _isDispatchingCloudWa.value = true
            try {
                val res = WhatsAppCloudClient.sendTextMessage(
                    context = context,
                    business = biz,
                    recipientPhone = order.customerPhone,
                    messageBody = receiptText
                )
                if (res.dispatchedViaCloudApi) {
                    _snackMessage.value = "Receipt for ${order.orderNumber} sent to ${order.customerName} via WhatsApp Cloud API."
                } else {
                    _waFallbackEvent.value = WhatsAppFallbackLaunchEvent(
                        recipientName = order.customerName,
                        messageBody = receiptText,
                        whatsappUrl = res.whatsappUrl,
                        reason = res.fallbackReason ?: "Cloud API fallback"
                    )
                    _snackMessage.value = "Opening WhatsApp to send receipt ${order.orderNumber}."
                }
            } finally {
                _isDispatchingCloudWa.value = false
            }
        }
    }

    fun clearReceiptVerifyState() {
        _receiptVerifyState.value = null
    }

    fun verifyPaymentReceiptUri(
        context: Context,
        uri: Uri,
        expectedOrderNumber: String? = null,
        expectedAmountNaira: Long? = null
    ) {
        val biz = activeBusiness.value ?: return
        val account = (userAccountState.value as? UiState.Success)?.data
        if (account != null && account.remainingCredits() <= 0L) {
            _receiptVerifyState.value = UiState.Error(
                "All ${account.aiCreditsLimit} AI credits are used for ${DateFormatters.currentMonthKey()}. Upgrade or buy a credit pack in Pricing."
            )
            return
        }
        viewModelScope.launch {
            _receiptVerifyState.value = UiState.Loading
            var bitmap: android.graphics.Bitmap? = null
            try {
                bitmap = ImageBitmapLoader.decodeScaledBitmap(context, uri, maxDimensionPx = 1280)
                    ?: throw IllegalStateException("Unable to read the selected receipt image.")
                val res = aiRepo.verifyPaymentReceipt(
                    business = biz,
                    receiptBitmap = bitmap,
                    expectedOrderNumber = expectedOrderNumber,
                    expectedAmountNaira = expectedAmountNaira
                )
                val creditRes = localStore?.consumeAiCredit(
                    business = biz,
                    feature = "RECEIPT_VERIFY_AI",
                    modelUsed = res.modelUsed,
                    promptSummary = "Verified ${res.bankOrProvider.ifBlank { "transfer" }} receipt (${CurrencyFormat.formatNaira(res.amountKobo, biz.currency)})"
                ) ?: opsRepo.consumeAiCreditAtomic(
                    business = biz,
                    feature = "RECEIPT_VERIFY_AI",
                    modelUsed = res.modelUsed,
                    promptSummary = "Verified ${res.bankOrProvider.ifBlank { "transfer" }} receipt (${CurrencyFormat.formatNaira(res.amountKobo, biz.currency)})"
                )
                creditRes.onFailure {
                    _receiptVerifyState.value = UiState.Error(it.localizedMessage ?: "Credit check failed.")
                    return@launch
                }
                _receiptVerifyState.value = UiState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _receiptVerifyState.value = UiState.Error(e.localizedMessage ?: "Could not verify receipt image.")
            } finally {
                bitmap?.recycle()
            }
        }
    }

    fun confirmVerifiedReceiptPayment(
        order: Order,
        amountKobo: Long,
        method: PaymentMethod,
        reference: String?,
        notifyCustomerOnWhatsApp: Boolean = false,
        conversation: Conversation? = null,
        context: Context? = null
    ) {
        val biz = activeBusiness.value ?: return
        recordPayment(order.id, amountKobo, method, PaymentKind.PAYMENT, reference)
        if (notifyCustomerOnWhatsApp && conversation != null && context != null) {
            val confirmMsg = buildString {
                append("Payment of ${CurrencyFormat.formatNaira(amountKobo, biz.currency)} received for Order ${order.orderNumber}!")
                if (!reference.isNullOrBlank()) append(" Ref: $reference.")
                val remaining = (order.outstandingKobo - amountKobo).coerceAtLeast(0L)
                if (remaining == 0L) {
                    append(" Order is now PAID IN FULL. Thank you for shopping with ${biz.name}!")
                } else {
                    append(" Remaining balance: ${CurrencyFormat.formatNaira(remaining, biz.currency)}.")
                }
            }
            sendMessage(conversation, confirmMsg, internalNote = false, context = context)
        }
        clearReceiptVerifyState()
    }

    fun clearProductPhotoAiState() {
        _productPhotoAiState.value = null
        _productPhotoUriDraft.value = null
    }

    fun attachProductPhotoUri(context: Context, uri: Uri) {
        viewModelScope.launch {
            val saved = ImageBitmapLoader.persistProductPhotoToAppStorage(context, uri)
            if (saved != null) {
                _productPhotoUriDraft.value = saved
                _snackMessage.value = "Product photo attached."
            } else {
                _bannerError.value = "Unable to load selected product photo."
            }
        }
    }

    fun analyzeProductPhotoUri(context: Context, uri: Uri) {
        val biz = activeBusiness.value ?: return
        val account = (userAccountState.value as? UiState.Success)?.data
        if (account != null && account.remainingCredits() <= 0L) {
            _productPhotoAiState.value = UiState.Error(
                "All ${account.aiCreditsLimit} AI credits are used for ${DateFormatters.currentMonthKey()}. Upgrade or buy a credit pack in Pricing."
            )
            return
        }
        viewModelScope.launch {
            _productPhotoAiState.value = UiState.Loading
            var bitmap: android.graphics.Bitmap? = null
            try {
                val persisted = ImageBitmapLoader.persistProductPhotoToAppStorage(context, uri)
                if (persisted != null) _productPhotoUriDraft.value = persisted

                bitmap = ImageBitmapLoader.decodeScaledBitmap(context, uri, maxDimensionPx = 1280)
                    ?: throw IllegalStateException("Unable to read selected product photo.")
                val res = aiRepo.analyzeProductPhoto(biz, bitmap)
                val creditRes = localStore?.consumeAiCredit(
                    business = biz,
                    feature = "PRODUCT_PHOTO_AI",
                    modelUsed = res.modelUsed,
                    promptSummary = "Cataloged product photo: ${res.suggestedName}"
                ) ?: opsRepo.consumeAiCreditAtomic(
                    business = biz,
                    feature = "PRODUCT_PHOTO_AI",
                    modelUsed = res.modelUsed,
                    promptSummary = "Cataloged product photo: ${res.suggestedName}"
                )
                creditRes.onFailure {
                    _productPhotoAiState.value = UiState.Error(it.localizedMessage ?: "Credit check failed.")
                    return@launch
                }
                _productPhotoAiState.value = UiState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _productPhotoAiState.value = UiState.Error(e.localizedMessage ?: "Could not analyze product photo.")
            } finally {
                bitmap?.recycle()
            }
        }
    }

    fun clearInboxOrderStates() {
        _inboxOrderExtractState.value = null
        _inboxCreatedOrderOutcome.value = null
    }

    fun extractOrderFromInbox(conversation: Conversation) {
        val biz = activeBusiness.value ?: return
        val account = (userAccountState.value as? UiState.Success)?.data
        if (account != null && account.remainingCredits() <= 0L) {
            _inboxOrderExtractState.value = UiState.Error(
                "You have used all ${account.aiCreditsLimit} AI credits for ${DateFormatters.currentMonthKey()}. Upgrade your plan in Pricing or add items manually below."
            )
            return
        }
        val threadMessages = messages.value
            .filter { it.conversationId == conversation.id && !it.internalNote }
            .takeLast(14)
        val transcript = if (threadMessages.isEmpty()) {
            conversation.lastMessagePreview.orEmpty().ifBlank { "Customer enquiry from ${conversation.customerName}" }
        } else {
            threadMessages.joinToString("\n") { msg ->
                val speaker = msg.senderName?.takeIf { it.isNotBlank() } ?: msg.senderType
                "$speaker: ${msg.body}"
            }
        }
        viewModelScope.launch {
            _inboxOrderExtractState.value = UiState.Loading
            _inboxCreatedOrderOutcome.value = null
            try {
                val extracted = aiRepo.extractOrderFromConversation(
                    business = biz,
                    products = products.value,
                    customerName = conversation.customerName,
                    customerPhone = conversation.customerPhone,
                    conversationTranscript = transcript
                )
                val creditRes = localStore?.consumeAiCredit(
                    business = biz,
                    feature = "INBOX_ORDER_EXTRACT",
                    modelUsed = extracted.modelUsed,
                    promptSummary = "${conversation.customerName}: ${transcript.take(90)}"
                ) ?: opsRepo.consumeAiCreditAtomic(
                    business = biz,
                    feature = "INBOX_ORDER_EXTRACT",
                    modelUsed = extracted.modelUsed,
                    promptSummary = "${conversation.customerName}: ${transcript.take(90)}"
                )
                creditRes.onFailure {
                    _inboxOrderExtractState.value = UiState.Error(it.localizedMessage ?: "Credit deduction failed.")
                    return@launch
                }
                _inboxOrderExtractState.value = UiState.Success(extracted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Inbox order extraction failed", e)
                _inboxOrderExtractState.value = UiState.Error(
                    e.localizedMessage ?: "Could not extract order details from this chat. You can add items manually below."
                )
            }
        }
    }

    fun createOrderAndBuildPaymentLink(
        conversation: Conversation,
        customerName: String,
        customerPhone: String,
        lineItems: List<OrderLineItem>,
        discountKobo: Long,
        deliveryFeeKobo: Long,
        paymentMethod: PaymentMethod,
        deliveryAddress: String?,
        deliveryState: String?,
        notes: String?
    ) {
        val biz = activeBusiness.value ?: return
        if (lineItems.isEmpty()) {
            _bannerError.value = "Add at least one item before creating the order."
            return
        }
        val subtotal = lineItems.sumOf { it.unitPriceKobo * it.quantity }
        val total = (subtotal - discountKobo.coerceAtLeast(0L) + deliveryFeeKobo.coerceAtLeast(0L)).coerceAtLeast(0L)
        val normalizedName = customerName.trim().ifBlank { conversation.customerName }
        val normalizedPhone = customerPhone.trim().ifBlank { conversation.customerPhone.orEmpty() }

        fun publishOutcome(orderNumber: String) {
            val paymentLink = biz.buildPaymentCheckoutUrl(orderNumber, total)
            val paymentMsg = buildCustomerOrderPaymentMessage(
                business = biz,
                orderNumber = orderNumber,
                customerName = normalizedName,
                lineItems = lineItems,
                deliveryFeeKobo = deliveryFeeKobo.coerceAtLeast(0L),
                discountKobo = discountKobo.coerceAtLeast(0L),
                totalKobo = total,
                paymentMethod = paymentMethod,
                paymentLink = paymentLink
            )
            val waUrl = BroadcastCampaignEngine.normalizeWhatsAppDigits(normalizedPhone)
                ?.let { BroadcastCampaignEngine.buildWhatsAppUrl(it, paymentMsg) }

            _inboxCreatedOrderOutcome.value = InboxCreatedOrderOutcome(
                orderNumber = orderNumber,
                customerName = normalizedName,
                customerPhone = normalizedPhone,
                totalKobo = total,
                outstandingKobo = total,
                paymentLink = paymentLink,
                customerPaymentMessage = paymentMsg,
                whatsappLaunchUrl = waUrl
            )
            _snackMessage.value = if (paymentLink != null) {
                "Order $orderNumber created with ${biz.paymentGatewayProviderEnum().label} payment link."
            } else {
                "Order $orderNumber created with payment details."
            }
        }

        localStore?.let { store ->
            val orderId = store.createOrder(
                business = biz,
                customerId = conversation.customerId,
                customerName = normalizedName,
                customerPhone = normalizedPhone,
                lineItems = lineItems,
                discountKobo = discountKobo.coerceAtLeast(0L),
                deliveryFeeKobo = deliveryFeeKobo.coerceAtLeast(0L),
                deliveryExpenseKobo = 0L,
                paymentMethod = paymentMethod,
                initialPaymentKobo = 0L,
                deliveryAddress = deliveryAddress,
                deliveryState = deliveryState,
                courierName = null,
                notes = notes
            )
            val orderNumber = store.orders.value.firstOrNull { it.id == orderId }?.orderNumber ?: "RP-${orderId.takeLast(4).uppercase()}"
            publishOutcome(orderNumber)
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            opsRepo.createOrder(
                business = biz,
                customerId = conversation.customerId,
                customerName = normalizedName,
                customerPhone = normalizedPhone,
                lineItems = lineItems,
                discountKobo = discountKobo.coerceAtLeast(0L),
                deliveryFeeKobo = deliveryFeeKobo.coerceAtLeast(0L),
                deliveryExpenseKobo = 0L,
                paymentMethod = paymentMethod,
                initialPaymentKobo = 0L,
                deliveryAddress = deliveryAddress,
                deliveryState = deliveryState,
                courierName = null,
                notes = notes,
                staffName = biz.ownerName ?: "Owner"
            ).onSuccess { orderId ->
                val createdOrder = opsRepo.fetchOrder(biz.id, orderId)
                    ?: orders.value.firstOrNull { it.id == orderId }
                val orderNumber = createdOrder?.orderNumber?.takeIf { it.isNotBlank() }
                    ?: "RP-${orderId.takeLast(6).uppercase()}"
                publishOutcome(orderNumber)
            }.onFailure { err ->
                _bannerError.value = err.localizedMessage ?: "Failed to create order from chat."
            }
            _isSaving.value = false
        }
    }

    private fun buildCustomerOrderPaymentMessage(
        business: Business,
        orderNumber: String,
        customerName: String,
        lineItems: List<OrderLineItem>,
        deliveryFeeKobo: Long,
        discountKobo: Long,
        totalKobo: Long,
        paymentMethod: PaymentMethod,
        paymentLink: String?
    ): String {
        val firstName = customerName.trim().substringBefore(" ").ifBlank { "there" }
        val cur = business.currency
        val itemLines = lineItems.joinToString("\n") { item ->
            "• ${item.quantity}x ${item.productName} (${CurrencyFormat.formatNaira(item.unitPriceKobo * item.quantity, cur)})"
        }
        val sb = StringBuilder()
        sb.append("Hi $firstName, your order *$orderNumber* with *${business.name}* is ready!\n\n")
        sb.append(itemLines).append("\n")
        if (deliveryFeeKobo > 0L) {
            sb.append("• Delivery: ${CurrencyFormat.formatNaira(deliveryFeeKobo, cur)}\n")
        }
        if (discountKobo > 0L) {
            sb.append("• Discount: -${CurrencyFormat.formatNaira(discountKobo, cur)}\n")
        }
        sb.append("*Total Due: ${CurrencyFormat.formatNaira(totalKobo, cur)}*\n\n")
        when {
            !paymentLink.isNullOrBlank() -> {
                sb.append("Pay online securely via ${business.paymentGatewayProviderEnum().label}:\n$paymentLink")
                if (!business.bankName.isNullOrBlank() && !business.accountNumber.isNullOrBlank()) {
                    sb.append("\n\nOr transfer to ${business.bankName} · ${business.accountNumber} (${business.accountName ?: business.name}).")
                }
            }
            !business.bankName.isNullOrBlank() && !business.accountNumber.isNullOrBlank() -> {
                sb.append("Bank Transfer Details:\n")
                sb.append("Bank: ${business.bankName}\n")
                sb.append("Account Name: ${business.accountName ?: business.name}\n")
                sb.append("Account No: ${business.accountNumber}\n")
                sb.append("Reference: $orderNumber")
            }
            else -> {
                sb.append("Payment Method: ${paymentMethod.label}. Please reply once ready so we confirm dispatch.")
            }
        }
        return sb.toString().trim()
    }

    fun updateConversationStatus(conversation: Conversation, status: ConversationStatus) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.updateConversationWorkflow(conversation.id, status = status)
            _snackMessage.value = "Status updated to ${status.label}."
            return
        }
        viewModelScope.launch {
            repo.updateConversationWorkflow(biz.id, conversation.id, status = status)
                .onSuccess { _snackMessage.value = "Status updated to ${status.label}." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to update status." }
        }
    }

    fun triggerHandover(conversation: Conversation, targetState: HandoverState, summary: String? = null) {
        val biz = activeBusiness.value ?: return
        val assignee = if (targetState == HandoverState.HANDOVER_REQUESTED || targetState == HandoverState.HUMAN_ACTIVE) {
            pickSmartAssignee()
        } else null
        val linkedVisitors = websiteVisitors.value.filter { it.conversationId == conversation.id }
        val nextVisitorStatus = when (targetState) {
            HandoverState.HANDOVER_REQUESTED, HandoverState.HUMAN_ACTIVE -> VisitorStatus.HANDED_OVER
            HandoverState.AI_ASSISTED -> VisitorStatus.CHATTING
            HandoverState.RESOLVED -> VisitorStatus.IDLE
        }
        localStore?.let { store ->
            store.updateConversationWorkflow(
                conversationId = conversation.id,
                handoverState = targetState,
                handoverSummary = summary ?: conversation.handoverSummary,
                assignedStaffId = assignee?.id,
                assignedStaffName = assignee?.name
            )
            linkedVisitors.forEach { vis ->
                store.updateWebsiteVisitorLink(
                    visitorId = vis.id,
                    status = nextVisitorStatus,
                    conversationId = conversation.id,
                    assignedStaffName = assignee?.name ?: conversation.assignedStaffName
                )
            }
            _snackMessage.value = "Handover state: ${targetState.label}"
            return
        }
        viewModelScope.launch {
            repo.updateConversationWorkflow(
                businessId = biz.id,
                conversationId = conversation.id,
                handoverState = targetState,
                handoverSummary = summary ?: conversation.handoverSummary,
                assignedStaffId = assignee?.id,
                assignedStaffName = assignee?.name
            ).onSuccess {
                linkedVisitors.forEach { vis ->
                    repo.updateWebsiteVisitorFields(
                        businessId = biz.id,
                        visitorId = vis.id,
                        updates = mapOf(
                            "status" to nextVisitorStatus.name,
                            "assignedStaffName" to (assignee?.name ?: conversation.assignedStaffName)
                        )
                    )
                }
                _snackMessage.value = "Handover state: ${targetState.label}"
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "Failed to update handover."
            }
        }
    }

    fun saveLead(
        leadId: String?,
        customerId: String?,
        customerName: String,
        phone: String,
        sourceChannel: ChannelType,
        interest: String,
        buyingIntent: BuyingIntent,
        estimatedValueKobo: Long,
        stage: LeadStage,
        nextFollowUpDate: String?,
        assignedStaffName: String?,
        tags: List<String>
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.saveLead(biz, leadId, customerId, customerName, phone, sourceChannel, interest, buyingIntent, estimatedValueKobo, stage, nextFollowUpDate, assignedStaffName, tags)
            _snackMessage.value = if (leadId == null) "Lead created." else "Lead updated."
            return
        }
        viewModelScope.launch {
            repo.saveLead(
                business = biz,
                leadId = leadId,
                customerId = customerId,
                customerName = customerName,
                phone = phone,
                sourceChannel = sourceChannel,
                interestDescription = interest,
                buyingIntent = buyingIntent,
                estimatedValueKobo = estimatedValueKobo,
                stage = stage,
                nextFollowUpDate = nextFollowUpDate,
                assignedStaffName = assignedStaffName,
                tags = tags
            ).onSuccess {
                _snackMessage.value = if (leadId == null) "Lead created." else "Lead updated."
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "Failed to save lead."
            }
        }
    }

    fun updateLeadStage(leadId: String, stage: LeadStage) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.updateLeadStage(leadId, stage)
            _snackMessage.value = "Lead moved to ${stage.label}."
            return
        }
        viewModelScope.launch {
            repo.updateLeadStage(biz.id, leadId, stage)
                .onSuccess { _snackMessage.value = "Lead moved to ${stage.label}." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to update lead stage." }
        }
    }

    fun convertLeadToCustomer(lead: Lead) {
        val biz = activeBusiness.value ?: return
        localStore?.let { store ->
            val custId = store.saveCustomer(
                business = biz,
                customerId = lead.customerId,
                name = lead.customerName,
                phone = lead.phone,
                email = null,
                whatsapp = lead.phone,
                instagram = null,
                tiktok = null,
                address = null,
                state = biz.state,
                tags = lead.tags.orEmpty() + "Converted Lead",
                notes = "Converted from ${lead.channelEnum().label} lead: ${lead.interestDescription.orEmpty()}"
            )
            store.saveLead(
                business = biz,
                leadId = lead.id,
                customerId = custId,
                customerName = lead.customerName,
                phone = lead.phone,
                sourceChannel = lead.channelEnum(),
                interest = lead.interestDescription.orEmpty(),
                buyingIntent = lead.intentEnum(),
                estimatedValueKobo = lead.estimatedValueKobo,
                stage = LeadStage.WON,
                nextFollowUpDate = lead.nextFollowUpDate,
                assignedStaffName = lead.assignedStaffName,
                tags = lead.tags.orEmpty()
            )
            _snackMessage.value = "${lead.customerName} converted to customer."
            return
        }
        viewModelScope.launch {
            val custRes = repo.saveCustomer(
                business = biz,
                customerId = lead.customerId,
                name = lead.customerName,
                phone = lead.phone,
                email = null,
                whatsapp = lead.phone,
                instagram = null,
                tiktok = null,
                address = null,
                state = biz.state,
                tags = lead.tags.orEmpty() + "Converted Lead",
                privateNotes = "Converted from ${lead.channelEnum().label} lead: ${lead.interestDescription.orEmpty()}"
            )
            custRes.onSuccess { custId ->
                repo.saveLead(
                    business = biz,
                    leadId = lead.id,
                    customerId = custId,
                    customerName = lead.customerName,
                    phone = lead.phone,
                    sourceChannel = lead.channelEnum(),
                    interestDescription = lead.interestDescription.orEmpty(),
                    buyingIntent = lead.intentEnum(),
                    estimatedValueKobo = lead.estimatedValueKobo,
                    stage = LeadStage.WON,
                    nextFollowUpDate = lead.nextFollowUpDate,
                    assignedStaffName = lead.assignedStaffName,
                    tags = lead.tags.orEmpty()
                )
                _snackMessage.value = "${lead.customerName} converted to customer."
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "Conversion failed."
            }
        }
    }

    fun saveProduct(
        productId: String?,
        name: String,
        sku: String,
        description: String?,
        category: String,
        sellingPriceKobo: Long,
        costPriceKobo: Long,
        availableQty: Long,
        lowStockThreshold: Long,
        publicListingEnabled: Boolean,
        imageUrl: String? = null
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.saveProduct(
                business = biz,
                productId = productId,
                name = name,
                sku = sku,
                description = description,
                category = category,
                sellingPriceKobo = sellingPriceKobo,
                costPriceKobo = costPriceKobo,
                availableQty = availableQty,
                lowStockThreshold = lowStockThreshold,
                publicListingEnabled = publicListingEnabled,
                imageUrl = imageUrl
            )
            _snackMessage.value = if (productId == null) "Product added to stock." else "Product updated."
            return
        }
        viewModelScope.launch {
            opsRepo.saveProduct(
                business = biz,
                productId = productId,
                name = name,
                sku = sku,
                description = description,
                category = category,
                sellingPriceKobo = sellingPriceKobo,
                costPriceKobo = costPriceKobo,
                availableQty = availableQty,
                lowStockThreshold = lowStockThreshold,
                imageUrl = imageUrl,
                publicListingEnabled = publicListingEnabled
            ).onSuccess {
                _snackMessage.value = if (productId == null) "Product added to stock." else "Product updated."
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "Failed to save product."
            }
        }
    }

    fun adjustStock(productId: String, deltaQty: Long, reason: String) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.adjustStock(biz, productId, deltaQty, reason)
            _snackMessage.value = "Stock adjusted and movement logged."
            return
        }
        viewModelScope.launch {
            opsRepo.adjustStockAtomic(biz, productId, deltaQty, reason, biz.ownerName ?: "Owner")
                .onSuccess { _snackMessage.value = "Stock adjusted and movement logged." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Stock adjustment failed." }
        }
    }

    fun createOrder(
        customerId: String?,
        customerName: String,
        customerPhone: String,
        lineItems: List<OrderLineItem>,
        discountKobo: Long,
        deliveryFeeKobo: Long,
        deliveryExpenseKobo: Long,
        paymentMethod: PaymentMethod,
        initialPaymentKobo: Long,
        deliveryAddress: String?,
        deliveryState: String?,
        courierName: String?,
        notes: String?
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.createOrder(biz, customerId, customerName, customerPhone, lineItems, discountKobo, deliveryFeeKobo, deliveryExpenseKobo, paymentMethod, initialPaymentKobo, deliveryAddress, deliveryState, courierName, notes)
            _snackMessage.value = "Order created."
            return
        }
        viewModelScope.launch {
            opsRepo.createOrder(
                business = biz,
                customerId = customerId,
                customerName = customerName,
                customerPhone = customerPhone,
                lineItems = lineItems,
                discountKobo = discountKobo,
                deliveryFeeKobo = deliveryFeeKobo,
                deliveryExpenseKobo = deliveryExpenseKobo,
                paymentMethod = paymentMethod,
                initialPaymentKobo = initialPaymentKobo,
                deliveryAddress = deliveryAddress,
                deliveryState = deliveryState,
                courierName = courierName,
                notes = notes,
                staffName = biz.ownerName ?: "Owner"
            ).onSuccess {
                _snackMessage.value = "Order created."
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "Failed to create order."
            }
        }
    }

    fun transitionOrderStatus(orderId: String, targetStatus: OrderStatus) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.transitionOrderStatus(orderId, targetStatus)
            _snackMessage.value = "Order updated to ${targetStatus.label}."
            return
        }
        viewModelScope.launch {
            opsRepo.transitionOrderStatusAtomic(biz, orderId, targetStatus, biz.ownerName ?: "Owner")
                .onSuccess {
                    val note = if (targetStatus == OrderStatus.COMPLETED) {
                        "Order completed and stock deducted."
                    } else {
                        "Order updated to ${targetStatus.label}."
                    }
                    _snackMessage.value = note
                }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Order transition failed." }
        }
    }

    fun deleteOrder(orderId: String) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.deleteOrder(orderId)
            _snackMessage.value = "Order deleted."
            return
        }
        viewModelScope.launch {
            opsRepo.deleteOrderAtomic(biz, orderId, biz.ownerName ?: "Owner")
                .onSuccess { _snackMessage.value = "Order deleted (any deducted stock restored)." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Delete order failed." }
        }
    }

    fun recordPayment(orderId: String, amountKobo: Long, method: PaymentMethod, kind: PaymentKind, reference: String?) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.recordPayment(biz, orderId, amountKobo, method, kind, reference)
            _snackMessage.value = "${kind.label} recorded."
            return
        }
        viewModelScope.launch {
            opsRepo.recordOrderPaymentAtomic(biz, orderId, amountKobo, method, kind, reference, biz.ownerName ?: "Owner")
                .onSuccess { _snackMessage.value = "${kind.label} recorded." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to record ${kind.label.lowercase()}." }
        }
    }

    fun saveRider(
        name: String,
        phone: String,
        hubArea: String,
        notes: String?,
        dispatchCity: String? = null,
        vehicleType: String? = "Dispatch Bike",
        vehiclePlate: String? = null
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.saveRider(
                business = biz,
                name = name,
                phone = phone,
                hubArea = hubArea,
                notes = notes,
                dispatchCity = dispatchCity,
                vehicleType = vehicleType,
                vehiclePlate = vehiclePlate
            )
            _snackMessage.value = "Rider added to ${dispatchCity ?: hubArea}."
            return
        }
        viewModelScope.launch {
            opsRepo.saveRider(
                business = biz,
                name = name,
                phone = phone,
                hubArea = hubArea,
                notes = notes,
                dispatchCity = dispatchCity,
                vehicleType = vehicleType,
                vehiclePlate = vehiclePlate
            )
                .onSuccess { _snackMessage.value = "Rider added to ${dispatchCity ?: hubArea}." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to add rider." }
        }
    }

    fun updateRiderTelemetry(
        rider: Rider,
        dispatchCity: String,
        currentZone: String,
        lat: Double,
        lng: Double,
        trackingStatus: RiderTrackingStatus,
        speedKmh: Long,
        vehiclePlate: String? = rider.vehiclePlate
    ) {
        val biz = activeBusiness.value ?: return
        val activeDeliveryId = deliveries.value.firstOrNull {
            it.riderId == rider.id && it.statusEnum() in setOf(RiderLedgerStatus.ASSIGNED, RiderLedgerStatus.DISPATCHED)
        }?.id
        localStore?.let {
            it.updateRiderTelemetry(
                riderId = rider.id,
                dispatchCity = dispatchCity,
                currentZone = currentZone,
                lat = lat,
                lng = lng,
                trackingStatus = trackingStatus,
                speedKmh = speedKmh,
                vehiclePlate = vehiclePlate
            )
            viewModelScope.launch {
                runCatching {
                    sqlRepo?.recordRiderWaypoint(
                        businessId = biz.id,
                        riderId = rider.id,
                        deliveryId = activeDeliveryId,
                        city = dispatchCity,
                        zone = currentZone,
                        lat = lat,
                        lng = lng,
                        speedKmh = speedKmh,
                        trackingStatus = trackingStatus.name
                    )
                }
            }
            _snackMessage.value = "${rider.name} updated: $currentZone (${trackingStatus.label})."
            return
        }
        viewModelScope.launch {
            opsRepo.updateRiderTelemetry(
                business = biz,
                rider = rider,
                dispatchCity = dispatchCity,
                currentZone = currentZone,
                lat = lat,
                lng = lng,
                trackingStatus = trackingStatus,
                speedKmh = speedKmh,
                vehiclePlate = vehiclePlate
            )
                .onSuccess {
                    runCatching {
                        sqlRepo?.recordRiderWaypoint(
                            businessId = biz.id,
                            riderId = rider.id,
                            deliveryId = activeDeliveryId,
                            city = dispatchCity,
                            zone = currentZone,
                            lat = lat,
                            lng = lng,
                            speedKmh = speedKmh,
                            trackingStatus = trackingStatus.name
                        )
                    }
                    _snackMessage.value = "${rider.name} updated: $currentZone (${trackingStatus.label})."
                }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to update rider GPS." }
        }
    }

    fun assignDeliveryToRider(
        order: Order,
        rider: Rider,
        deliveryCityOverride: String? = null,
        deliveryZoneOverride: String? = null
    ) {
        val biz = activeBusiness.value ?: return
        val startCity = DispatchGeoEngine.resolveCityForRider(rider)
        val startCoords = if (rider.currentLat != null && rider.currentLng != null) {
            rider.currentLat to rider.currentLng
        } else {
            DispatchGeoEngine.coordinatesForZoneOrCity(rider.currentZone ?: rider.hubArea, startCity)
        }
        localStore?.let {
            it.assignDeliveryToRider(biz, order, rider, deliveryCityOverride, deliveryZoneOverride)
            viewModelScope.launch {
                runCatching {
                    sqlRepo?.recordRiderWaypoint(
                        businessId = biz.id,
                        riderId = rider.id,
                        deliveryId = order.id,
                        city = startCity,
                        zone = rider.currentZone ?: rider.hubArea ?: startCity,
                        lat = startCoords.first,
                        lng = startCoords.second,
                        speedKmh = rider.speedKmh?.coerceAtLeast(24L) ?: 24L,
                        trackingStatus = RiderTrackingStatus.EN_ROUTE.name
                    )
                }
            }
            _snackMessage.value = "Order ${order.orderNumber} dispatched with ${rider.name}."
            return
        }
        viewModelScope.launch {
            opsRepo.assignPodDeliveryAtomic(
                business = biz,
                order = order,
                rider = rider,
                expectedCashKobo = order.outstandingKobo.coerceAtLeast(order.totalKobo),
                deliveryCityOverride = deliveryCityOverride,
                deliveryZoneOverride = deliveryZoneOverride
            )
                .onSuccess {
                    runCatching {
                        sqlRepo?.recordRiderWaypoint(
                            businessId = biz.id,
                            riderId = rider.id,
                            deliveryId = order.id,
                            city = startCity,
                            zone = rider.currentZone ?: rider.hubArea ?: startCity,
                            lat = startCoords.first,
                            lng = startCoords.second,
                            speedKmh = rider.speedKmh?.coerceAtLeast(24L) ?: 24L,
                            trackingStatus = RiderTrackingStatus.EN_ROUTE.name
                        )
                    }
                    _snackMessage.value = "Order ${order.orderNumber} dispatched with ${rider.name}."
                }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to assign delivery." }
        }
    }

    fun updateDeliveryTracking(
        delivery: DeliveryRecord,
        targetStatus: RiderLedgerStatus,
        trackingNote: String?,
        etaMinutes: Long?
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.updateDeliveryTracking(delivery, targetStatus, trackingNote, etaMinutes)
            _snackMessage.value = "Delivery ${delivery.orderNumber} marked ${targetStatus.label}."
            return
        }
        viewModelScope.launch {
            opsRepo.updateDeliveryTrackingAtomic(
                business = biz,
                delivery = delivery,
                targetLedgerStatus = targetStatus,
                trackingNote = trackingNote,
                etaMinutes = etaMinutes
            )
                .onSuccess { _snackMessage.value = "Delivery ${delivery.orderNumber} marked ${targetStatus.label}." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to update delivery tracking." }
        }
    }

    fun advanceDeliveryStep(delivery: DeliveryRecord, rider: Rider) {
        val biz = activeBusiness.value ?: return
        val destCity = DispatchGeoEngine.resolveCityForDelivery(delivery)
        val fallbackDest = DispatchGeoEngine.coordinatesForZoneOrCity(
            delivery.deliveryZone ?: delivery.deliveryAddress,
            destCity
        )
        val destLat = delivery.deliveryLat ?: fallbackDest.first
        val destLng = delivery.deliveryLng ?: fallbackDest.second
        val curFallback = DispatchGeoEngine.coordinatesForZoneOrCity(
            rider.currentZone ?: rider.hubArea,
            DispatchGeoEngine.resolveCityForRider(rider)
        )
        val curLat = rider.currentLat ?: curFallback.first
        val curLng = rider.currentLng ?: curFallback.second

        val distBefore = DispatchGeoEngine.haversineDistanceKm(curLat, curLng, destLat, destLng)
        val arriving = distBefore <= 0.45
        val (nextLat, nextLng) = if (arriving) {
            destLat to destLng
        } else {
            DispatchGeoEngine.interpolateRouteCoordinates(curLat, curLng, destLat, destLng, 0.35)
        }
        val distAfter = DispatchGeoEngine.haversineDistanceKm(nextLat, nextLng, destLat, destLng)
        val speed = if (arriving) 0L else (rider.speedKmh?.coerceAtLeast(28L) ?: 28L)
        val etaMins = if (arriving) 1L else DispatchGeoEngine.estimateEtaMinutes(distAfter, speed, destCity).toLong()
        val nextTrackingStatus = if (arriving) RiderTrackingStatus.AT_DROPOFF else RiderTrackingStatus.EN_ROUTE
        val nextZone = if (arriving) {
            delivery.deliveryZone ?: "Drop-off Point"
        } else {
            "En route -> ${delivery.deliveryZone ?: destCity}"
        }
        val nextNote = if (arriving) {
            "Rider arrived at customer drop-off point."
        } else {
            "En route · ${String.format(java.util.Locale.US, "%.1f km", distAfter)} remaining"
        }

        updateRiderTelemetry(
            rider = rider,
            dispatchCity = destCity,
            currentZone = nextZone,
            lat = nextLat,
            lng = nextLng,
            trackingStatus = nextTrackingStatus,
            speedKmh = speed,
            vehiclePlate = rider.vehiclePlate
        )
        updateDeliveryTracking(
            delivery = delivery,
            targetStatus = RiderLedgerStatus.DISPATCHED,
            trackingNote = nextNote,
            etaMinutes = etaMins
        )
    }

    fun broadcastDeviceGpsForRider(rider: Rider, lat: Double, lng: Double) {
        val city = if (lat > 8.2) "Abuja FCT" else "Lagos"
        val nearestZone = DispatchGeoEngine.zonesForCityName(city)
            .minByOrNull { DispatchGeoEngine.haversineDistanceKm(lat, lng, it.lat, it.lng) }
        val distKm = nearestZone?.let {
            DispatchGeoEngine.haversineDistanceKm(lat, lng, it.lat, it.lng)
        } ?: Double.MAX_VALUE
        val zoneLabel = if (nearestZone != null && distKm <= 25.0) {
            nearestZone.name
        } else {
            "GPS (${String.format(java.util.Locale.US, "%.4f, %.4f", lat, lng)})"
        }
        val status = if (rider.trackingStatusEnum() == RiderTrackingStatus.OFF_DUTY) {
            RiderTrackingStatus.EN_ROUTE
        } else {
            rider.trackingStatusEnum()
        }
        updateRiderTelemetry(
            rider = rider,
            dispatchCity = city,
            currentZone = zoneLabel,
            lat = lat,
            lng = lng,
            trackingStatus = status,
            speedKmh = rider.speedKmh?.coerceAtLeast(24L) ?: 24L,
            vehiclePlate = rider.vehiclePlate
        )
    }

    fun recordRiderCashCollection(delivery: DeliveryRecord, collectedKobo: Long) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.updateDeliveryCash(delivery, collectedKobo, 0L)
            _snackMessage.value = "Rider cash collection recorded."
            return
        }
        viewModelScope.launch {
            opsRepo.updateDeliveryCashAtomic(biz, delivery, collectedKobo, 0L, RiderLedgerStatus.CASH_COLLECTED)
                .onSuccess { _snackMessage.value = "Rider cash collection recorded." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to record collection." }
        }
    }

    fun recordRiderRemittance(delivery: DeliveryRecord, remittedKobo: Long) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.updateDeliveryCash(delivery, 0L, remittedKobo)
            _snackMessage.value = "Remittance recorded and reconciled."
            return
        }
        viewModelScope.launch {
            opsRepo.updateDeliveryCashAtomic(biz, delivery, 0L, remittedKobo, RiderLedgerStatus.PARTIALLY_REMITTED)
                .onSuccess { _snackMessage.value = "Remittance recorded and reconciled." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to record remittance." }
        }
    }

    fun saveFollowUp(
        followUpId: String?,
        customerName: String,
        title: String,
        description: String?,
        dueDateIso: String,
        dueTime: String,
        priority: FollowUpPriority,
        status: FollowUpStatus = FollowUpStatus.PENDING
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.saveFollowUp(biz, followUpId, customerName, title, description, dueDateIso, dueTime, priority, status)
            _snackMessage.value = if (status == FollowUpStatus.COMPLETED) "Follow-up completed." else "Follow-up saved."
            return
        }
        viewModelScope.launch {
            repo.saveFollowUp(
                business = biz,
                followUpId = followUpId,
                customerId = null,
                customerName = customerName,
                title = title,
                description = description,
                dueDateIso = dueDateIso,
                dueTime = dueTime,
                priority = priority,
                assignedStaffName = biz.ownerName,
                status = status
            ).onSuccess {
                _snackMessage.value = if (status == FollowUpStatus.COMPLETED) "Follow-up completed." else "Follow-up saved."
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "Failed to save follow-up."
            }
        }
    }

    fun toggleFollowUpDone(item: FollowUp) {
        val next = if (item.statusEnum() == FollowUpStatus.COMPLETED) FollowUpStatus.PENDING else FollowUpStatus.COMPLETED
        saveFollowUp(
            followUpId = item.id,
            customerName = item.customerName,
            title = item.title,
            description = item.description,
            dueDateIso = item.dueDateIso,
            dueTime = item.dueTime ?: "10:00",
            priority = item.priorityEnum(),
            status = next
        )
    }

    fun saveQuickReply(replyId: String?, title: String, category: String, body: String) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.saveQuickReply(biz, replyId, title, category, body)
            _snackMessage.value = "Quick reply saved."
            return
        }
        viewModelScope.launch {
            repo.saveQuickReply(biz, replyId, title, category, body)
                .onSuccess { _snackMessage.value = "Quick reply saved." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to save quick reply." }
        }
    }

    fun saveStaffMember(
        staffId: String?,
        name: String,
        email: String?,
        role: StaffRole,
        availability: StaffAvailability,
        workingHours: String,
        leaveNote: String?
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.saveStaff(biz, staffId, name, email, role, availability, workingHours, leaveNote)
            _snackMessage.value = "Staff member updated."
            return
        }
        viewModelScope.launch {
            repo.saveStaffMember(biz, staffId, name, email, role, availability, workingHours, leaveNote)
                .onSuccess { _snackMessage.value = "Staff member updated." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to save staff member." }
        }
    }

    fun createBooking(
        customerName: String,
        customerPhone: String?,
        serviceName: String,
        durationMinutes: Long,
        bookingDateIso: String,
        slotTime: String,
        staffName: String?,
        notes: String?
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.createBooking(biz, customerName, customerPhone, serviceName, durationMinutes, bookingDateIso, slotTime, staffName, notes)
                .onSuccess { _snackMessage.value = "Appointment booked for $slotTime on $bookingDateIso." }
                .onFailure { err -> _bannerError.value = err.localizedMessage ?: "Booking failed." }
            return
        }
        viewModelScope.launch {
            repo.createBookingWithConflictCheck(
                biz, customerName, customerPhone, serviceName, durationMinutes, bookingDateIso, slotTime, staffName, notes
            ).onSuccess {
                _snackMessage.value = "Appointment booked for $slotTime on $bookingDateIso."
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "Booking failed."
            }
        }
    }

    fun updateBookingStatus(bookingId: String, status: BookingStatus) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.updateBookingStatus(bookingId, status)
            _snackMessage.value = "Booking ${status.label.lowercase()}."
            return
        }
        viewModelScope.launch {
            repo.updateBookingStatus(biz.id, bookingId, status)
                .onSuccess { _snackMessage.value = "Booking ${status.label.lowercase()}." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to update booking." }
        }
    }

    fun saveCartRecovery(customerName: String, phone: String?, itemsSummary: String, valueKobo: Long, consent: Boolean) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.saveCartRecovery(biz, customerName, phone, itemsSummary, valueKobo, consent)
            _snackMessage.value = "Unfinished cart added to recovery queue."
            return
        }
        viewModelScope.launch {
            repo.saveCartRecovery(biz, customerName, phone, itemsSummary, valueKobo, consent)
                .onSuccess { _snackMessage.value = "Unfinished cart added to recovery queue." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to add cart." }
        }
    }

    fun updateCartStatus(cartId: String, status: CartRecoveryStatus) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.updateCartStatus(cartId, status)
            _snackMessage.value = "Cart recovery updated to ${status.label}."
            return
        }
        viewModelScope.launch {
            repo.updateCartStatus(biz.id, cartId, status)
                .onSuccess { _snackMessage.value = "Cart recovery updated to ${status.label}." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to update cart." }
        }
    }

    fun convertCartToOrder(
        cart: CartRecovery,
        product: Product?,
        quantity: Long,
        paymentMethod: PaymentMethod,
        notes: String?
    ) {
        val biz = activeBusiness.value ?: return
        val safeQty = quantity.coerceAtLeast(1L)
        val matchedCustomer = customers.value.firstOrNull { cust ->
            (!cart.customerId.isNullOrBlank() && cust.id == cart.customerId) ||
                (!cart.customerPhone.isNullOrBlank() && cust.phone.endsWith(cart.customerPhone.takeLast(8))) ||
                cust.name.equals(cart.customerName.trim(), ignoreCase = true)
        }
        val lineItem = if (product != null) {
            OrderLineItem(
                productId = product.id,
                productName = product.name,
                quantity = safeQty,
                unitPriceKobo = product.sellingPriceKobo,
                costPriceKobo = product.costPriceKobo
            )
        } else {
            OrderLineItem(
                productId = "",
                productName = cart.itemsSummary.ifBlank { "Recovered Cart Order" }.take(140),
                quantity = safeQty,
                unitPriceKobo = (cart.estimatedValueKobo / safeQty).coerceAtLeast(100L),
                costPriceKobo = 0L
            )
        }
        val orderNotes = notes?.trim()?.takeIf { it.isNotBlank() } ?: "Converted from abandoned cart (${cart.itemsSummary})"

        localStore?.let { store ->
            val orderId = store.createOrder(
                business = biz,
                customerId = matchedCustomer?.id,
                customerName = matchedCustomer?.name ?: cart.customerName,
                customerPhone = matchedCustomer?.phone ?: cart.customerPhone.orEmpty(),
                lineItems = listOf(lineItem),
                discountKobo = 0L,
                deliveryFeeKobo = 0L,
                deliveryExpenseKobo = 0L,
                paymentMethod = paymentMethod,
                initialPaymentKobo = 0L,
                deliveryAddress = matchedCustomer?.address,
                deliveryState = matchedCustomer?.state ?: biz.state,
                courierName = null,
                notes = orderNotes
            )
            store.updateCartStatus(cart.id, CartRecoveryStatus.RECOVERED, orderId)
            _snackMessage.value = "Cart converted into Order and marked Recovered."
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            opsRepo.createOrder(
                business = biz,
                customerId = matchedCustomer?.id,
                customerName = matchedCustomer?.name ?: cart.customerName,
                customerPhone = matchedCustomer?.phone ?: cart.customerPhone.orEmpty(),
                lineItems = listOf(lineItem),
                discountKobo = 0L,
                deliveryFeeKobo = 0L,
                deliveryExpenseKobo = 0L,
                paymentMethod = paymentMethod,
                initialPaymentKobo = 0L,
                deliveryAddress = matchedCustomer?.address,
                deliveryState = matchedCustomer?.state ?: biz.state,
                courierName = null,
                notes = orderNotes,
                staffName = biz.ownerName ?: "Owner"
            ).onSuccess { orderId ->
                repo.updateCartStatus(biz.id, cart.id, CartRecoveryStatus.RECOVERED, orderId)
                    .onSuccess { _snackMessage.value = "Cart converted into Order and marked Recovered." }
                    .onFailure { _bannerError.value = it.localizedMessage ?: "Order created, but cart update failed." }
            }.onFailure { err ->
                _bannerError.value = err.localizedMessage ?: "Failed to convert cart to order."
            }
            _isSaving.value = false
        }
    }

    fun updateStaffAvailability(staffId: String, availability: StaffAvailability, leaveNote: String? = null) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.updateStaffAvailability(staffId, availability, leaveNote)
            _snackMessage.value = "Availability updated to ${availability.label}."
            return
        }
        viewModelScope.launch {
            repo.updateStaffAvailability(biz.id, staffId, availability, leaveNote)
                .onSuccess { _snackMessage.value = "Availability updated to ${availability.label}." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to update availability." }
        }
    }

    fun saveExpense(
        expenseId: String?,
        title: String,
        category: ExpenseCategory,
        amountKobo: Long,
        expenseDateIso: String,
        notes: String?
    ) {
        val biz = activeBusiness.value ?: return
        val recorder = biz.ownerName ?: userAccountState.value.let { (it as? UiState.Success)?.data?.fullName } ?: "Owner"
        localStore?.let {
            it.saveExpense(biz, expenseId, title, category, amountKobo, expenseDateIso, notes, recorder)
            _snackMessage.value = if (expenseId == null) "Operating expense logged." else "Expense updated."
            return
        }
        viewModelScope.launch {
            opsRepo.saveExpense(biz, expenseId, title, category, amountKobo, expenseDateIso, notes, recorder)
                .onSuccess { _snackMessage.value = if (expenseId == null) "Operating expense logged." else "Expense updated." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to save expense." }
        }
    }

    fun saveLeaveRequest(
        staffId: String,
        staffName: String,
        startDateIso: String,
        endDateIso: String,
        reason: String
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.saveLeaveRequest(biz, staffId, staffName, startDateIso, endDateIso, reason)
            _snackMessage.value = "Leave request submitted for $staffName."
            return
        }
        viewModelScope.launch {
            repo.saveLeaveRequest(biz, staffId, staffName, startDateIso, endDateIso, reason)
                .onSuccess { _snackMessage.value = "Leave request submitted for $staffName." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to submit leave request." }
        }
    }

    fun updateLeaveRequestStatus(leaveId: String, staffId: String, status: LeaveStatus) {
        val biz = activeBusiness.value ?: return
        val reviewer = biz.ownerName ?: "Owner"
        localStore?.let {
            it.updateLeaveRequestStatus(leaveId, staffId, status, reviewer)
            _snackMessage.value = if (status == LeaveStatus.APPROVED) {
                "Leave approved and staff marked On Leave."
            } else {
                "Leave request ${status.label.lowercase()}."
            }
            return
        }
        viewModelScope.launch {
            repo.updateLeaveRequestStatus(biz.id, leaveId, staffId, status, reviewer)
                .onSuccess {
                    _snackMessage.value = if (status == LeaveStatus.APPROVED) {
                        "Leave approved and staff marked On Leave."
                    } else {
                        "Leave request ${status.label.lowercase()}."
                    }
                }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Failed to update leave request." }
        }
    }

    fun deleteItem(subcollection: String, docId: String, label: String) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.deleteItem(subcollection, docId)
            _snackMessage.value = "$label deleted."
            return
        }
        viewModelScope.launch {
            repo.deleteDocument(biz.id, subcollection, docId)
                .onSuccess { _snackMessage.value = "$label deleted." }
                .onFailure { _bannerError.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun draftAiReply(
        customerName: String?,
        conversationText: String,
        additionalContext: String?,
        channel: ChannelType,
        tone: ReplyTone
    ) {
        val biz = activeBusiness.value ?: return
        val account = (userAccountState.value as? UiState.Success)?.data
        if (account != null && account.remainingCredits() <= 0L) {
            _aiDrafterState.value = AiDrafterUiState.Error(
                "You have used all ${account.aiCreditsLimit} AI credits for ${DateFormatters.currentMonthKey()}. Upgrade your plan in Pricing."
            )
            return
        }
        viewModelScope.launch {
            _aiDrafterState.value = AiDrafterUiState.Loading
            try {
                val result = aiRepo.generateSalesReply(
                    business = biz,
                    products = products.value,
                    customerName = customerName,
                    conversationText = conversationText,
                    additionalContext = additionalContext,
                    channel = channel,
                    tone = tone
                )
                // Only deduct credit AFTER generation succeeds
                val creditRes = localStore?.consumeAiCredit(
                    business = biz,
                    feature = "AI_DRAFTER",
                    modelUsed = result.modelUsed,
                    promptSummary = conversationText.take(160)
                ) ?: opsRepo.consumeAiCreditAtomic(
                    business = biz,
                    feature = "AI_DRAFTER",
                    modelUsed = result.modelUsed,
                    promptSummary = conversationText.take(160)
                )
                creditRes.onFailure {
                    _aiDrafterState.value = AiDrafterUiState.Error(it.localizedMessage ?: "Credit deduction failed.")
                    return@launch
                }
                _aiDrafterState.value = AiDrafterUiState.Success(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Drafter failed", e)
                _aiDrafterState.value = AiDrafterUiState.Error(
                    e.localizedMessage ?: "AI Drafter could not generate a reply."
                )
            }
        }
    }

    fun generateCoachReport() {
        val biz = activeBusiness.value ?: return
        val account = (userAccountState.value as? UiState.Success)?.data
        if (account != null && account.remainingCredits() <= 0L) {
            _aiCoachReport.value = UiState.Error("Monthly AI credit limit reached. Upgrade your plan in Pricing.")
            return
        }
        viewModelScope.launch {
            _aiCoachReport.value = UiState.Loading
            try {
                val totalSales = orders.value.filter { it.orderStatusEnum() != OrderStatus.CANCELLED }.sumOf { it.totalKobo }
                val totalCollected = orders.value.sumOf { it.amountPaidKobo }
                val outstanding = orders.value.sumOf { it.outstandingKobo }
                val lowStock = products.value.count { it.availableQty in 1..it.lowStockThreshold }
                val outStock = products.value.count { it.availableQty <= 0L }
                val openLeads = leads.value.count { it.stageEnum() != LeadStage.WON && it.stageEnum() != LeadStage.LOST }
                val riderHeld = riders.value.sumOf { it.outstandingBalanceKobo }
                val summary = """
                    Total Orders: ${orders.value.size}
                    Gross Sales Value: ₦${totalSales / 100}
                    Collected Revenue: ₦${totalCollected / 100}
                    Outstanding Balances: ₦${outstanding / 100}
                    Active Leads: $openLeads
                    Low Stock SKUs: $lowStock, Out of Stock SKUs: $outStock
                    Pending Follow-ups: ${followUps.value.count { it.statusEnum() != FollowUpStatus.COMPLETED }}
                    Rider Cash Held Unremitted: ₦${riderHeld / 100}
                """.trimIndent()

                val report = aiRepo.generateBusinessReport(biz, summary)
                localStore?.consumeAiCredit(biz, "SALES_COACH", "gemini-4-hydrogen", "Business coaching report")
                    ?: opsRepo.consumeAiCreditAtomic(biz, "SALES_COACH", "gemini-4-hydrogen", "Business coaching report")
                _aiCoachReport.value = UiState.Success(report)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _aiCoachReport.value = UiState.Error(e.localizedMessage ?: "Failed to generate report.")
            }
        }
    }

    fun onDocumentUriSelected(context: Context, uri: Uri) {
        viewModelScope.launch {
            _selectedSavedDocument.value = null
            _docAnalysisState.value = null
            _docQaHistory.value = emptyList()
            _docQaState.value = null
            try {
                val payload = withContext(Dispatchers.IO) {
                    DocumentFileProcessor.readDocumentFromUri(context, uri)
                }
                _pickedDocument.value = payload
                _snackMessage.value = "Loaded ${payload.fileName} (${payload.fileSizeBytes / 1024} KB)."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bannerError.value = e.localizedMessage ?: "Could not read selected document."
            }
        }
    }

    fun analyzeSelectedDocument(customFocus: String? = null) {
        val biz = activeBusiness.value ?: return
        val payload = _pickedDocument.value ?: run {
            _bannerError.value = "Select a PDF, Word, Excel, or PowerPoint file first."
            return
        }
        val account = (userAccountState.value as? UiState.Success)?.data
        if (account != null && account.remainingCredits() <= 0L) {
            _docAnalysisState.value = UiState.Error(
                "You have used all ${account.aiCreditsLimit} AI credits for ${DateFormatters.currentMonthKey()}. Upgrade your plan in Pricing."
            )
            return
        }
        viewModelScope.launch {
            _docAnalysisState.value = UiState.Loading
            try {
                val result = aiRepo.analyzeDocument(
                    business = biz,
                    payload = payload,
                    customFocus = customFocus
                )
                val creditRes = localStore?.consumeAiCredit(
                    business = biz,
                    feature = "DOC_ANALYZER",
                    modelUsed = result.modelUsed,
                    promptSummary = "Analyze ${payload.fileName}".take(160)
                ) ?: opsRepo.consumeAiCreditAtomic(
                    business = biz,
                    feature = "DOC_ANALYZER",
                    modelUsed = result.modelUsed,
                    promptSummary = "Analyze ${payload.fileName}".take(160)
                )
                creditRes.onFailure {
                    _docAnalysisState.value = UiState.Error(it.localizedMessage ?: "Credit deduction failed.")
                    return@launch
                }
                val kpJson = JSONArray(result.keyPoints).toString()
                val fieldsJson = JSONArray().apply {
                    result.extractedFields.forEach { f ->
                        put(JSONObject().put("label", f.label).put("value", f.value))
                    }
                }.toString()
                val entity = AnalyzedDocumentEntity(
                    id = "doc_${UUID.randomUUID().toString().take(12)}",
                    businessId = biz.id,
                    fileName = payload.fileName,
                    mimeType = payload.mimeType,
                    fileSizeBytes = payload.fileSizeBytes,
                    documentTitle = result.documentTitle,
                    documentType = result.documentType,
                    executiveSummary = result.executiveSummary,
                    keyPointsJson = kpJson,
                    extractedFieldsJson = fieldsJson,
                    suggestedAction = result.suggestedAction,
                    extractedContextText = result.extractedContextText,
                    modelUsed = result.modelUsed,
                    analyzedAtMillis = System.currentTimeMillis()
                )
                runCatching { sqlRepo?.saveAnalyzedDocument(entity) }
                _selectedSavedDocument.value = entity
                _docAnalysisState.value = UiState.Success(result)
                _snackMessage.value = "${payload.fileName} analyzed & cached in SQLite."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document analysis failed", e)
                _docAnalysisState.value = UiState.Error(
                    e.localizedMessage ?: "Could not analyze document with Gemini."
                )
            }
        }
    }

    fun selectSavedAnalyzedDocument(entity: AnalyzedDocumentEntity) {
        _pickedDocument.value = null
        _selectedSavedDocument.value = entity
        _docQaHistory.value = emptyList()
        _docQaState.value = null

        val keyPoints = runCatching {
            val arr = JSONArray(entity.keyPointsJson)
            List(arr.length()) { idx -> arr.optString(idx) }.filter { it.isNotBlank() }
        }.getOrDefault(emptyList())

        val fields = runCatching {
            val arr = JSONArray(entity.extractedFieldsJson)
            (0 until arr.length()).mapNotNull { idx ->
                val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
                val l = obj.optString("label").trim()
                val v = obj.optString("value").trim()
                if (l.isNotBlank() && v.isNotBlank()) DocumentExtractedField(l, v) else null
            }
        }.getOrDefault(emptyList())

        _docAnalysisState.value = UiState.Success(
            DocumentAnalysisResult(
                documentTitle = entity.documentTitle,
                documentType = entity.documentType,
                executiveSummary = entity.executiveSummary,
                keyPoints = keyPoints,
                extractedFields = fields,
                suggestedAction = entity.suggestedAction,
                extractedContextText = entity.extractedContextText,
                modelUsed = entity.modelUsed
            )
        )
    }

    fun askDocumentQuestion(question: String) {
        val biz = activeBusiness.value ?: return
        val cleanQ = question.trim()
        if (cleanQ.isBlank()) return
        val payload = _pickedDocument.value
        val saved = _selectedSavedDocument.value
        val fileName = payload?.fileName ?: saved?.fileName
        if (fileName == null) {
            _docQaState.value = UiState.Error("Upload a document or tap a saved analysis first.")
            return
        }
        val account = (userAccountState.value as? UiState.Success)?.data
        if (account != null && account.remainingCredits() <= 0L) {
            _docQaState.value = UiState.Error("Monthly AI credit limit reached. Upgrade your plan in Pricing.")
            return
        }

        viewModelScope.launch {
            _docQaState.value = UiState.Loading
            try {
                val res = aiRepo.askDocumentQuestion(
                    business = biz,
                    payload = payload,
                    cachedContextText = saved?.extractedContextText,
                    fileName = fileName,
                    question = cleanQ,
                    priorQa = _docQaHistory.value
                )
                val creditRes = localStore?.consumeAiCredit(
                    business = biz,
                    feature = "DOC_QA",
                    modelUsed = res.modelUsed,
                    promptSummary = cleanQ.take(160)
                ) ?: opsRepo.consumeAiCreditAtomic(
                    business = biz,
                    feature = "DOC_QA",
                    modelUsed = res.modelUsed,
                    promptSummary = cleanQ.take(160)
                )
                creditRes.onFailure {
                    _docQaState.value = UiState.Error(it.localizedMessage ?: "Credit deduction failed.")
                    return@launch
                }
                _docQaHistory.value = _docQaHistory.value + (cleanQ to res.answer)
                _docQaState.value = UiState.Success(res.answer)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Document Q&A failed", e)
                _docQaState.value = UiState.Error(e.localizedMessage ?: "Document Q&A failed.")
            }
        }
    }

    fun deleteSavedAnalyzedDocument(docId: String) {
        viewModelScope.launch {
            runCatching {
                sqlRepo?.deleteAnalyzedDocument(docId)
                if (_selectedSavedDocument.value?.id == docId) {
                    _selectedSavedDocument.value = null
                    _docAnalysisState.value = null
                    _docQaHistory.value = emptyList()
                    _docQaState.value = null
                }
                _snackMessage.value = "Saved analysis removed from SQLite."
            }
        }
    }

    fun syncWorkspaceToSql(triggerLabel: String = "MANUAL_SQL_SYNC") {
        val biz = activeBusiness.value ?: return
        val repoRef = sqlRepo ?: return
        viewModelScope.launch {
            runCatching {
                repoRef.syncOrdersToSql(biz.id, orders.value, triggerLabel)
                _snackMessage.value = "Synced ${orders.value.size} orders to local Room SQLite database."
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "SQLite sync failed."
            }
        }
    }

    fun exportPostgresSqlDump(): String {
        val biz = activeBusiness.value ?: return "-- No active business selected"
        return SqlOperationalRepository.buildPostgresCompatibleSqlDump(
            business = biz,
            orders = sqlOrderSnapshots.value,
            waypoints = sqlWaypoints.value,
            documents = analyzedDocuments.value
        )
    }

    fun clearRuleAiDraftState() {
        _ruleAiDraftState.value = null
    }

    fun clearRuleSimulationState() {
        _ruleSimulationState.value = null
    }

    fun saveAutoReplyRule(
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
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.saveAutoReplyRule(
                business = biz,
                ruleId = ruleId,
                ruleName = ruleName,
                triggerKeywords = triggerKeywords,
                matchType = matchType,
                replyMode = replyMode,
                tone = tone,
                aiInstruction = aiInstruction,
                responseTemplate = responseTemplate,
                enabled = enabled,
                onlyAfterHours = onlyAfterHours,
                handoverAfterReply = handoverAfterReply,
                priority = priority
            )
            _snackMessage.value = if (ruleId == null) "Auto-reply rule created." else "Auto-reply rule updated."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            repo.saveAutoReplyRule(
                business = biz,
                ruleId = ruleId,
                ruleName = ruleName,
                triggerKeywords = triggerKeywords,
                matchType = matchType,
                replyMode = replyMode,
                tone = tone,
                aiInstruction = aiInstruction,
                responseTemplate = responseTemplate,
                enabled = enabled,
                onlyAfterHours = onlyAfterHours,
                handoverAfterReply = handoverAfterReply,
                priority = priority
            ).onSuccess {
                _snackMessage.value = if (ruleId == null) "Auto-reply rule created." else "Auto-reply rule updated."
            }.onFailure { err ->
                _bannerError.value = err.localizedMessage ?: "Failed to save auto-reply rule."
            }
            _isSaving.value = false
        }
    }

    fun installAutoReplyPreset(preset: AutoReplyStarterPreset) {
        saveAutoReplyRule(
            ruleId = null,
            ruleName = preset.ruleName,
            triggerKeywords = preset.keywords,
            matchType = preset.matchType,
            replyMode = preset.replyMode,
            tone = preset.tone,
            aiInstruction = preset.aiInstruction,
            responseTemplate = preset.defaultTemplate,
            enabled = true,
            onlyAfterHours = preset.onlyAfterHours,
            handoverAfterReply = preset.handoverAfterReply,
            priority = preset.priority
        )
    }

    fun toggleAutoReplyRule(rule: AutoReplyRule, enabled: Boolean) {
        val biz = activeBusiness.value ?: return
        localStore?.let {
            it.toggleAutoReplyRule(rule.id, enabled)
            _snackMessage.value = if (enabled) "${rule.ruleName} enabled." else "${rule.ruleName} paused."
            return
        }
        viewModelScope.launch {
            repo.toggleAutoReplyRule(biz.id, rule.id, enabled)
                .onSuccess {
                    _snackMessage.value = if (enabled) "${rule.ruleName} enabled." else "${rule.ruleName} paused."
                }
                .onFailure {
                    _bannerError.value = it.localizedMessage ?: "Could not update rule status."
                }
        }
    }

    fun generateAutoReplyTemplateWithGemini(
        ruleName: String,
        triggerKeywords: List<String>,
        matchType: TriggerMatchType,
        tone: ReplyTone,
        aiInstruction: String?
    ) {
        val biz = activeBusiness.value ?: return
        val account = (userAccountState.value as? UiState.Success)?.data
        if (account != null && account.remainingCredits() <= 0L) {
            _ruleAiDraftState.value = UiState.Error(
                "You have used all ${account.aiCreditsLimit} AI credits for ${DateFormatters.currentMonthKey()}. Upgrade your plan in Pricing."
            )
            return
        }
        viewModelScope.launch {
            _ruleAiDraftState.value = UiState.Loading
            try {
                val res = aiRepo.generateAutoReplyTemplate(
                    business = biz,
                    products = products.value,
                    ruleName = ruleName.ifBlank { "WhatsApp Auto-Reply" },
                    triggerKeywords = triggerKeywords,
                    matchType = matchType,
                    tone = tone,
                    aiInstruction = aiInstruction
                )
                val creditRes = localStore?.consumeAiCredit(
                    business = biz,
                    feature = "WHATSAPP_AUTO_REPLY_TEMPLATE",
                    modelUsed = res.modelUsed,
                    promptSummary = ruleName.take(120)
                ) ?: opsRepo.consumeAiCreditAtomic(
                    business = biz,
                    feature = "WHATSAPP_AUTO_REPLY_TEMPLATE",
                    modelUsed = res.modelUsed,
                    promptSummary = ruleName.take(120)
                )
                creditRes.onFailure {
                    _ruleAiDraftState.value = UiState.Error(it.localizedMessage ?: "Credit deduction failed.")
                    return@launch
                }
                _ruleAiDraftState.value = UiState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini auto-reply template generation failed", e)
                _ruleAiDraftState.value = UiState.Error(
                    e.localizedMessage ?: "Gemini could not draft this auto-reply template."
                )
            }
        }
    }

    fun clearBroadcastAiDraftState() {
        _broadcastAiDraftState.value = null
    }

    fun generateBroadcastCopyWithGemini(
        campaignName: String,
        targetTag: String,
        discountLabel: String,
        promoCode: String?,
        featuredProductName: String?,
        expiryDateIso: String?,
        tone: ReplyTone
    ) {
        val biz = activeBusiness.value ?: return
        val account = (userAccountState.value as? UiState.Success)?.data
        if (account != null && account.remainingCredits() <= 0L) {
            _broadcastAiDraftState.value = UiState.Error(
                "You have used all ${account.aiCreditsLimit} AI credits for ${DateFormatters.currentMonthKey()}. Upgrade your plan in Pricing."
            )
            return
        }
        viewModelScope.launch {
            _broadcastAiDraftState.value = UiState.Loading
            try {
                val res = aiRepo.generateBroadcastCampaignCopy(
                    business = biz,
                    products = products.value,
                    campaignName = campaignName,
                    targetTag = targetTag,
                    discountLabel = discountLabel,
                    promoCode = promoCode,
                    featuredProductName = featuredProductName,
                    expiryDateIso = expiryDateIso,
                    tone = tone
                )
                val creditRes = localStore?.consumeAiCredit(
                    business = biz,
                    feature = "WHATSAPP_BROADCAST_COPY",
                    modelUsed = res.modelUsed,
                    promptSummary = "$campaignName ($targetTag)".take(120)
                ) ?: opsRepo.consumeAiCreditAtomic(
                    business = biz,
                    feature = "WHATSAPP_BROADCAST_COPY",
                    modelUsed = res.modelUsed,
                    promptSummary = "$campaignName ($targetTag)".take(120)
                )
                creditRes.onFailure {
                    _broadcastAiDraftState.value = UiState.Error(it.localizedMessage ?: "Credit deduction failed.")
                    return@launch
                }
                _broadcastAiDraftState.value = UiState.Success(res)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini broadcast campaign draft failed", e)
                _broadcastAiDraftState.value = UiState.Error(
                    e.localizedMessage ?: "Gemini could not draft this broadcast campaign."
                )
            }
        }
    }

    fun saveBroadcastCampaign(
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
        scheduledAtMillis: Long?,
        autoLogToInbox: Boolean
    ) {
        val biz = activeBusiness.value ?: return
        val matchingCount = BroadcastCampaignEngine.countEligibleWhatsAppRecipients(
            customers = customers.value,
            targetTag = targetTag
        ).toLong()
        val effectiveScheduledAt = when (scheduleMode) {
            BroadcastScheduleMode.MANUAL_QUEUE -> null
            BroadcastScheduleMode.SCHEDULED_ONCE -> scheduledAtMillis ?: (System.currentTimeMillis() + 60L * 60L * 1000L)
            BroadcastScheduleMode.WEEKLY_AUTO -> scheduledAtMillis ?: BroadcastCampaignEngine.computeNextRecurringMillis(scheduleMode, System.currentTimeMillis())
            BroadcastScheduleMode.MONTHLY_AUTO -> scheduledAtMillis ?: BroadcastCampaignEngine.computeNextRecurringMillis(scheduleMode, System.currentTimeMillis())
        }
        val initialStatus = when {
            scheduleMode == BroadcastScheduleMode.SCHEDULED_ONCE && effectiveScheduledAt != null && effectiveScheduledAt > System.currentTimeMillis() -> BroadcastCampaignStatus.SCHEDULED
            matchingCount <= 0L -> BroadcastCampaignStatus.DRAFT
            else -> BroadcastCampaignStatus.READY
        }

        localStore?.let { store ->
            store.saveBroadcastCampaign(
                business = biz,
                campaignId = campaignId,
                campaignName = campaignName,
                targetTag = targetTag,
                discountLabel = discountLabel,
                promoCode = promoCode,
                expiryDateIso = expiryDateIso,
                featuredProductName = featuredProductName,
                messageTemplate = messageTemplate,
                tone = tone,
                scheduleMode = scheduleMode,
                status = initialStatus,
                scheduledAtMillis = effectiveScheduledAt,
                targetCount = matchingCount,
                autoLogToInbox = autoLogToInbox
            )
            _snackMessage.value = if (campaignId == null) {
                "Broadcast campaign created for $matchingCount WhatsApp contacts."
            } else {
                "Broadcast campaign updated."
            }
            return
        }

        viewModelScope.launch {
            _isSaving.value = true
            repo.saveBroadcastCampaign(
                business = biz,
                campaignId = campaignId,
                campaignName = campaignName,
                targetTag = targetTag,
                discountLabel = discountLabel,
                promoCode = promoCode,
                expiryDateIso = expiryDateIso,
                featuredProductName = featuredProductName,
                messageTemplate = messageTemplate,
                tone = tone,
                scheduleMode = scheduleMode,
                status = initialStatus,
                scheduledAtMillis = effectiveScheduledAt,
                targetCount = matchingCount,
                autoLogToInbox = autoLogToInbox
            ).onSuccess {
                _snackMessage.value = if (campaignId == null) {
                    "Broadcast campaign created for $matchingCount WhatsApp contacts."
                } else {
                    "Broadcast campaign updated."
                }
            }.onFailure { err ->
                _bannerError.value = err.localizedMessage ?: "Failed to save broadcast campaign."
            }
            _isSaving.value = false
        }
    }

    fun installBroadcastPreset(preset: BroadcastStarterPreset) {
        saveBroadcastCampaign(
            campaignId = null,
            campaignName = preset.campaignName,
            targetTag = preset.targetTag,
            discountLabel = preset.discountLabel,
            promoCode = preset.promoCode,
            expiryDateIso = DateFormatters.todayIso(),
            featuredProductName = products.value.firstOrNull()?.name,
            messageTemplate = preset.messageTemplate,
            tone = preset.tone,
            scheduleMode = preset.scheduleMode,
            scheduledAtMillis = null,
            autoLogToInbox = true
        )
    }

    fun dispatchBroadcastRecipient(
        context: Context,
        campaign: BroadcastCampaign,
        recipient: BroadcastRecipient
    ) {
        val biz = activeBusiness.value ?: return
        val phone = recipient.customer.whatsappContact?.takeIf { it.isNotBlank() } ?: recipient.customer.phone
        if (!WhatsAppCloudClient.isCloudApiReady(context, biz)) {
            SystemActions.openUrl(context, recipient.whatsappUrl)
            recordBroadcastRecipientSent(campaign, recipient.customer, recipient.renderedMessage, viaCloudApi = false)
            return
        }
        viewModelScope.launch {
            _isDispatchingCloudWa.value = true
            try {
                val res = WhatsAppCloudClient.sendTextMessage(
                    context = context,
                    business = biz,
                    recipientPhone = phone,
                    messageBody = recipient.renderedMessage
                )
                if (res.dispatchedViaCloudApi) {
                    recordBroadcastRecipientSent(campaign, recipient.customer, recipient.renderedMessage, viaCloudApi = true)
                } else {
                    _waFallbackEvent.value = WhatsAppFallbackLaunchEvent(
                        recipientName = recipient.customer.name,
                        messageBody = recipient.renderedMessage,
                        whatsappUrl = res.whatsappUrl,
                        reason = res.fallbackReason ?: "Cloud API fallback"
                    )
                    recordBroadcastRecipientSent(campaign, recipient.customer, recipient.renderedMessage, viaCloudApi = false)
                }
            } finally {
                _isDispatchingCloudWa.value = false
            }
        }
    }

    fun recordBroadcastRecipientSent(
        campaign: BroadcastCampaign,
        customer: Customer,
        renderedMessage: String,
        viaCloudApi: Boolean = false
    ) {
        val biz = activeBusiness.value ?: return
        val updatedDispatched = (campaign.dispatchedCustomerIds + customer.id).distinct()
        val updatedSent = campaign.sentCount + 1L
        val remainingQueue = BroadcastCampaignEngine.buildDispatchQueue(
            campaign = campaign.copy(dispatchedCustomerIds = updatedDispatched),
            business = biz,
            customers = customers.value
        )
        val totalEligible = (updatedDispatched.size + remainingQueue.size).toLong().coerceAtLeast(campaign.targetCount)
        val scheduleMode = campaign.scheduleModeEnum()
        val (newStatus, nextScheduleAt) = if (remainingQueue.isEmpty()) {
            val recurringNext = BroadcastCampaignEngine.computeNextRecurringMillis(scheduleMode, System.currentTimeMillis())
            if (recurringNext != null) {
                BroadcastCampaignStatus.SCHEDULED to recurringNext
            } else {
                BroadcastCampaignStatus.COMPLETED to campaign.scheduledAtMillis
            }
        } else {
            BroadcastCampaignStatus.IN_PROGRESS to campaign.scheduledAtMillis
        }

        val sentNote = if (viaCloudApi) {
            if (remainingQueue.isEmpty()) {
                "Queue complete! Sent live via Cloud API to ${customer.name}."
            } else {
                "Sent via Cloud API to ${customer.name} (${remainingQueue.size} left in queue)."
            }
        } else {
            if (remainingQueue.isEmpty()) {
                "Queue complete! Logged WhatsApp promo for ${customer.name}."
            } else {
                "Opened WhatsApp for ${customer.name} (${remainingQueue.size} left in queue)."
            }
        }

        localStore?.let { store ->
            store.recordBroadcastDispatchStep(
                campaignId = campaign.id,
                dispatchedCustomerIds = updatedDispatched,
                optedOutCustomerIds = campaign.optedOutCustomerIds,
                sentCount = updatedSent,
                skippedCount = campaign.skippedCount,
                targetCount = totalEligible,
                newStatus = newStatus,
                nextScheduledAtMillis = nextScheduleAt
            )
            if (campaign.autoLogToInbox) {
                store.logBroadcastMessageToInbox(biz, customer, renderedMessage)
            }
            _snackMessage.value = sentNote
            return
        }

        viewModelScope.launch {
            repo.recordBroadcastDispatchStep(
                businessId = biz.id,
                campaignId = campaign.id,
                dispatchedCustomerIds = updatedDispatched,
                optedOutCustomerIds = campaign.optedOutCustomerIds,
                sentCount = updatedSent,
                skippedCount = campaign.skippedCount,
                targetCount = totalEligible,
                newStatus = newStatus,
                nextScheduledAtMillis = nextScheduleAt
            ).onSuccess {
                if (campaign.autoLogToInbox) {
                    repo.logBroadcastMessageToInbox(biz, customer, renderedMessage)
                }
                _snackMessage.value = sentNote
            }.onFailure { err ->
                _bannerError.value = err.localizedMessage ?: "Failed to record broadcast progress."
            }
        }
    }

    fun recordBroadcastRecipientSkipped(
        campaign: BroadcastCampaign,
        customer: Customer,
        markOptedOut: Boolean
    ) {
        val biz = activeBusiness.value ?: return
        val updatedDispatched = (campaign.dispatchedCustomerIds + customer.id).distinct()
        val updatedOptOut = if (markOptedOut) (campaign.optedOutCustomerIds + customer.id).distinct() else campaign.optedOutCustomerIds
        val updatedSkipped = campaign.skippedCount + 1L
        val remainingQueue = BroadcastCampaignEngine.buildDispatchQueue(
            campaign = campaign.copy(
                dispatchedCustomerIds = updatedDispatched,
                optedOutCustomerIds = updatedOptOut
            ),
            business = biz,
            customers = customers.value
        )
        val newStatus = if (remainingQueue.isEmpty()) {
            val recurringNext = BroadcastCampaignEngine.computeNextRecurringMillis(campaign.scheduleModeEnum(), System.currentTimeMillis())
            if (recurringNext != null) BroadcastCampaignStatus.SCHEDULED else BroadcastCampaignStatus.COMPLETED
        } else {
            BroadcastCampaignStatus.IN_PROGRESS
        }
        val nextSched = if (remainingQueue.isEmpty()) {
            BroadcastCampaignEngine.computeNextRecurringMillis(campaign.scheduleModeEnum(), System.currentTimeMillis())
                ?: campaign.scheduledAtMillis
        } else {
            campaign.scheduledAtMillis
        }

        localStore?.let { store ->
            store.recordBroadcastDispatchStep(
                campaignId = campaign.id,
                dispatchedCustomerIds = updatedDispatched,
                optedOutCustomerIds = updatedOptOut,
                sentCount = campaign.sentCount,
                skippedCount = updatedSkipped,
                targetCount = campaign.targetCount,
                newStatus = newStatus,
                nextScheduledAtMillis = nextSched
            )
            _snackMessage.value = if (markOptedOut) {
                "${customer.name} opted out from this broadcast."
            } else {
                "Skipped ${customer.name}."
            }
            return
        }

        viewModelScope.launch {
            repo.recordBroadcastDispatchStep(
                businessId = biz.id,
                campaignId = campaign.id,
                dispatchedCustomerIds = updatedDispatched,
                optedOutCustomerIds = updatedOptOut,
                sentCount = campaign.sentCount,
                skippedCount = updatedSkipped,
                targetCount = campaign.targetCount,
                newStatus = newStatus,
                nextScheduledAtMillis = nextSched
            ).onSuccess {
                _snackMessage.value = if (markOptedOut) {
                    "${customer.name} opted out from this broadcast."
                } else {
                    "Skipped ${customer.name}."
                }
            }.onFailure { err ->
                _bannerError.value = err.localizedMessage ?: "Failed to update recipient status."
            }
        }
    }

    fun toggleBroadcastCampaignPause(campaign: BroadcastCampaign) {
        val biz = activeBusiness.value ?: return
        val isPaused = campaign.statusEnum() == BroadcastCampaignStatus.PAUSED
        val targetStatus = if (isPaused) BroadcastCampaignStatus.READY else BroadcastCampaignStatus.PAUSED
        localStore?.let { store ->
            store.updateBroadcastCampaignStatus(campaign.id, targetStatus, campaign.scheduledAtMillis, resetProgress = false)
            _snackMessage.value = if (isPaused) "${campaign.campaignName} resumed." else "${campaign.campaignName} paused."
            return
        }
        viewModelScope.launch {
            repo.updateBroadcastCampaignStatus(biz.id, campaign.id, targetStatus, campaign.scheduledAtMillis, resetProgress = false)
                .onSuccess {
                    _snackMessage.value = if (isPaused) "${campaign.campaignName} resumed." else "${campaign.campaignName} paused."
                }
                .onFailure { err ->
                    _bannerError.value = err.localizedMessage ?: "Could not update campaign status."
                }
        }
    }

    fun resetBroadcastQueue(campaign: BroadcastCampaign) {
        val biz = activeBusiness.value ?: return
        localStore?.let { store ->
            store.updateBroadcastCampaignStatus(campaign.id, BroadcastCampaignStatus.READY, null, resetProgress = true)
            _snackMessage.value = "${campaign.campaignName} queue reset and ready to send."
            return
        }
        viewModelScope.launch {
            repo.updateBroadcastCampaignStatus(biz.id, campaign.id, BroadcastCampaignStatus.READY, null, resetProgress = true)
                .onSuccess {
                    _snackMessage.value = "${campaign.campaignName} queue reset and ready to send."
                }
                .onFailure { err ->
                    _bannerError.value = err.localizedMessage ?: "Failed to reset campaign queue."
                }
        }
    }

    fun processDueScheduledCampaigns(): List<BroadcastCampaign> {
        val biz = activeBusiness.value ?: return emptyList()
        val now = System.currentTimeMillis()
        val due = broadcastCampaigns.value.filter { BroadcastCampaignEngine.isCampaignDue(it, now) }
        if (due.isEmpty()) return emptyList()
        due.forEach { campaign ->
            val shouldReset = campaign.scheduleModeEnum() == BroadcastScheduleMode.WEEKLY_AUTO ||
                campaign.scheduleModeEnum() == BroadcastScheduleMode.MONTHLY_AUTO
            localStore?.updateBroadcastCampaignStatus(
                campaignId = campaign.id,
                status = BroadcastCampaignStatus.READY,
                scheduledAtMillis = null,
                resetProgress = shouldReset
            ) ?: viewModelScope.launch {
                repo.updateBroadcastCampaignStatus(
                    businessId = biz.id,
                    campaignId = campaign.id,
                    status = BroadcastCampaignStatus.READY,
                    scheduledAtMillis = null,
                    resetProgress = shouldReset
                )
            }
        }
        return due
    }

    fun testIncomingWhatsAppMessage(
        customerName: String,
        incomingMessage: String,
        simulateAfterHours: Boolean
    ) {
        val biz = activeBusiness.value ?: return
        val cleanName = customerName.trim().ifBlank { "WhatsApp Customer" }
        val cleanMsg = incomingMessage.trim()
        if (cleanMsg.isBlank()) return

        viewModelScope.launch {
            val match = AutoReplyMatcher.findBestMatch(
                message = cleanMsg,
                rules = autoReplyRules.value,
                simulateAfterHours = simulateAfterHours
            )
            if (match == null) {
                _ruleSimulationState.value = UiState.Success(
                    AutoReplySimulationResult(
                        incomingMessage = cleanMsg,
                        customerName = cleanName,
                        matchedRule = null,
                        matchedTriggers = emptyList(),
                        generatedReply = "",
                        detectedIntent = null,
                        usedGemini = false,
                        modelUsed = null
                    )
                )
                return@launch
            }

            val rule = match.rule
            if (rule.replyModeEnum() == AutoReplyMode.GEMINI_DRAFTED_STATIC) {
                if (localStore != null) {
                    localStore.incrementAutoReplyTrigger(rule.id)
                } else {
                    repo.incrementAutoReplyTrigger(biz.id, rule.id)
                }
                _ruleSimulationState.value = UiState.Success(
                    AutoReplySimulationResult(
                        incomingMessage = cleanMsg,
                        customerName = cleanName,
                        matchedRule = rule,
                        matchedTriggers = match.matchedTriggers,
                        generatedReply = rule.responseTemplate,
                        detectedIntent = null,
                        usedGemini = false,
                        modelUsed = null
                    )
                )
                return@launch
            }

            val account = (userAccountState.value as? UiState.Success)?.data
            if (account != null && account.remainingCredits() <= 0L) {
                _ruleSimulationState.value = UiState.Error(
                    "Matched rule \"${rule.ruleName}\", but monthly AI credits are exhausted. Switch rule to Fixed Template or upgrade in Pricing."
                )
                return@launch
            }

            _ruleSimulationState.value = UiState.Loading
            try {
                val aiRes = aiRepo.generateDynamicAutoReply(
                    business = biz,
                    products = products.value,
                    rule = rule,
                    incomingMessage = cleanMsg,
                    customerName = cleanName
                )
                val creditRes = localStore?.consumeAiCredit(
                    business = biz,
                    feature = "WHATSAPP_DYNAMIC_AUTO_REPLY",
                    modelUsed = aiRes.modelUsed,
                    promptSummary = cleanMsg.take(120)
                ) ?: opsRepo.consumeAiCreditAtomic(
                    business = biz,
                    feature = "WHATSAPP_DYNAMIC_AUTO_REPLY",
                    modelUsed = aiRes.modelUsed,
                    promptSummary = cleanMsg.take(120)
                )
                creditRes.onFailure {
                    _ruleSimulationState.value = UiState.Error(it.localizedMessage ?: "Credit deduction failed.")
                    return@launch
                }
                if (localStore != null) {
                    localStore.incrementAutoReplyTrigger(rule.id)
                } else {
                    repo.incrementAutoReplyTrigger(biz.id, rule.id)
                }
                _ruleSimulationState.value = UiState.Success(
                    AutoReplySimulationResult(
                        incomingMessage = cleanMsg,
                        customerName = cleanName,
                        matchedRule = rule,
                        matchedTriggers = match.matchedTriggers,
                        generatedReply = aiRes.replyText,
                        detectedIntent = aiRes.detectedIntent,
                        usedGemini = true,
                        modelUsed = aiRes.modelUsed
                    )
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Dynamic auto-reply test failed", e)
                _ruleSimulationState.value = UiState.Error(
                    e.localizedMessage ?: "Gemini could not generate a reply for \"${rule.ruleName}\"."
                )
            }
        }
    }

    fun logSimulatedAutoReplyToInbox(sim: AutoReplySimulationResult) {
        val biz = activeBusiness.value ?: return
        if (sim.generatedReply.isBlank()) return
        localStore?.let {
            it.logAutoReplySimulationToInbox(
                business = biz,
                customerName = sim.customerName,
                incomingMessage = sim.incomingMessage,
                autoReplyText = sim.generatedReply,
                handoverRequested = sim.matchedRule?.handoverAfterReply == true
            )
            _snackMessage.value = "Auto-reply test saved to Inbox."
            return
        }
        viewModelScope.launch {
            repo.logAutoReplySimulationToInbox(
                business = biz,
                customerName = sim.customerName,
                incomingMessage = sim.incomingMessage,
                autoReplyText = sim.generatedReply,
                handoverRequested = sim.matchedRule?.handoverAfterReply == true
            ).onSuccess {
                _snackMessage.value = "Auto-reply test saved to Inbox."
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "Could not log thread to Inbox."
            }
        }
    }

    fun clearWebsiteBotTestState() {
        _websiteBotTestState.value = null
    }

    fun saveWebsiteVisitor(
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
        bounced: Boolean? = null,
        notes: String?
    ) {
        val biz = activeBusiness.value ?: return
        localStore?.let { store ->
            store.saveWebsiteVisitor(
                business = biz,
                visitorId = visitorId,
                visitorName = visitorName,
                sessionCode = sessionCode,
                phone = phone,
                currentPage = currentPage,
                referrerSource = referrerSource,
                deviceType = deviceType,
                locationLabel = locationLabel,
                pageViews = pageViews,
                sessionMinutes = sessionMinutes,
                cartItemsCount = cartItemsCount,
                cartValueKobo = cartValueKobo,
                status = status,
                conversationId = null,
                assignedStaffName = null,
                bounced = bounced,
                notes = notes
            )
            _snackMessage.value = if (visitorId == null) "Visitor session tracked." else "Visitor session updated."
            return
        }
        viewModelScope.launch {
            repo.saveWebsiteVisitor(
                business = biz,
                visitorId = visitorId,
                visitorName = visitorName,
                sessionCode = sessionCode,
                phone = phone,
                currentPage = currentPage,
                referrerSource = referrerSource,
                deviceType = deviceType,
                locationLabel = locationLabel,
                pageViews = pageViews,
                sessionMinutes = sessionMinutes,
                cartItemsCount = cartItemsCount,
                cartValueKobo = cartValueKobo,
                status = status,
                conversationId = null,
                assignedStaffName = null,
                bounced = bounced,
                notes = notes
            ).onSuccess {
                _snackMessage.value = if (visitorId == null) "Visitor session tracked." else "Visitor session updated."
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "Failed to save visitor session."
            }
        }
    }

    fun startProactiveVisitorChat(visitor: WebsiteVisitor, openingMessage: String) {
        val biz = activeBusiness.value ?: return
        val existingConv = WebsiteChatEngine.resolveVisitorConversation(visitor, conversations.value)
        val cleanMsg = openingMessage.trim().ifBlank {
            biz.widgetWelcomeMessage ?: "Hi ${visitor.visitorName}! Need help with what you viewed on ${visitor.currentPage}?"
        }
        val assignee = pickSmartAssignee()
        localStore?.let { store ->
            store.recordWebsiteChatTurn(
                business = biz,
                existingConversation = existingConv,
                visitorId = visitor.id,
                visitorName = visitor.visitorName,
                visitorPhone = visitor.phone,
                visitorIncomingMessage = null,
                botReplyBody = cleanMsg,
                systemNoteBody = "Proactive chat opened from Live Visitor Tracking (${visitor.currentPage}).",
                targetHandoverState = if (assignee != null) HandoverState.HUMAN_ACTIVE else HandoverState.AI_ASSISTED,
                handoverSummary = "Proactive outreach on ${visitor.currentPage}",
                assignedStaff = assignee,
                visitorTargetStatus = VisitorStatus.CHATTING
            )
            _snackMessage.value = "Proactive chat started with ${visitor.visitorName}."
            return
        }
        viewModelScope.launch {
            repo.recordWebsiteChatTurn(
                business = biz,
                existingConversation = existingConv,
                visitorId = visitor.id,
                visitorName = visitor.visitorName,
                visitorPhone = visitor.phone,
                visitorIncomingMessage = null,
                botReplyBody = cleanMsg,
                systemNoteBody = "Proactive chat opened from Live Visitor Tracking (${visitor.currentPage}).",
                targetHandoverState = if (assignee != null) HandoverState.HUMAN_ACTIVE else HandoverState.AI_ASSISTED,
                handoverSummary = "Proactive outreach on ${visitor.currentPage}",
                assignedStaff = assignee,
                visitorTargetStatus = VisitorStatus.CHATTING
            ).onSuccess {
                _snackMessage.value = "Proactive chat started with ${visitor.visitorName}."
            }.onFailure {
                _bannerError.value = it.localizedMessage ?: "Failed to start proactive chat."
            }
        }
    }

    fun flagVisitorCartForRecovery(visitor: WebsiteVisitor) {
        val itemsLabel = buildString {
            append(if (visitor.cartItemsCount > 0L) "${visitor.cartItemsCount} storefront item(s)" else "Storefront cart")
            append(" from ")
            append(visitor.currentPage)
        }
        saveCartRecovery(
            customerName = visitor.visitorName,
            phone = visitor.phone,
            itemsSummary = itemsLabel,
            valueKobo = visitor.cartValueKobo,
            consent = true
        )
    }

    fun convertVisitorToLead(visitor: WebsiteVisitor) {
        saveLead(
            leadId = null,
            customerId = null,
            customerName = visitor.visitorName,
            phone = visitor.phone ?: "+2348000000000",
            sourceChannel = ChannelType.WEBSITE_CHAT,
            interest = "Browsed ${visitor.currentPage} (${visitor.pageViews} views${if (visitor.cartValueKobo > 0L) ", cart ${CurrencyFormat.formatNaira(visitor.cartValueKobo)}" else ""})",
            buyingIntent = if (visitor.cartValueKobo > 0L) BuyingIntent.READY_TO_BUY else BuyingIntent.INTERESTED,
            estimatedValueKobo = visitor.cartValueKobo,
            stage = LeadStage.NEW,
            nextFollowUpDate = DateFormatters.todayIso(),
            assignedStaffName = visitor.assignedStaffName ?: pickSmartAssignee()?.name,
            tags = listOfNotNull("Website", visitor.referrerSource)
        )
    }

    fun processWebsiteVisitorMessage(
        visitor: WebsiteVisitor?,
        customerName: String,
        customerPhone: String?,
        existingConversation: Conversation?,
        incomingMessage: String
    ) {
        val biz = activeBusiness.value ?: return
        val cleanName = customerName.trim().ifBlank { visitor?.visitorName ?: "Website Visitor" }
        val cleanPhone = customerPhone?.trim()?.takeIf { it.isNotBlank() } ?: visitor?.phone
        val cleanMsg = incomingMessage.trim()
        if (cleanMsg.isBlank()) return

        val resolvedConv = existingConversation ?: visitor?.let {
            WebsiteChatEngine.resolveVisitorConversation(it, conversations.value)
        }
        val cartKobo = visitor?.cartValueKobo ?: 0L
        val currentPage = visitor?.currentPage ?: "/"
        val cartSummary = if (visitor != null && (visitor.cartItemsCount > 0L || visitor.cartValueKobo > 0L)) {
            "${visitor.cartItemsCount} item(s), est. ${CurrencyFormat.formatNaira(visitor.cartValueKobo, biz.currency)}"
        } else null

        viewModelScope.launch {
            _websiteBotTestState.value = UiState.Loading
            val prePolicy = WebsiteChatEngine.evaluateHandoverPolicy(
                business = biz,
                message = cleanMsg,
                cartValueKobo = cartKobo
            )

            var usedGemini = false
            var modelUsed: String? = null
            var botReplyText = ""
            var finalPolicy = prePolicy

            if (!prePolicy.shouldHandover) {
                val account = (userAccountState.value as? UiState.Success)?.data
                val hasCredits = account == null || account.remainingCredits() > 0L
                val recentHistory = if (resolvedConv != null) {
                    messages.value.filter { it.conversationId == resolvedConv.id }
                        .takeLast(4)
                        .joinToString("\n") { "${it.senderName ?: it.senderEnum().name}: ${it.body}" }
                } else ""

                if (hasCredits) {
                    try {
                        val aiRes = aiRepo.generateWebsiteChatReply(
                            business = biz,
                            products = products.value,
                            visitorName = cleanName,
                            currentPage = currentPage,
                            cartSummary = cartSummary,
                            conversationHistory = recentHistory,
                            incomingMessage = cleanMsg
                        )
                        val creditRes = localStore?.consumeAiCredit(
                            business = biz,
                            feature = "WEBSITE_CHAT_BOT",
                            modelUsed = aiRes.modelUsed,
                            promptSummary = cleanMsg.take(120)
                        ) ?: opsRepo.consumeAiCreditAtomic(
                            business = biz,
                            feature = "WEBSITE_CHAT_BOT",
                            modelUsed = aiRes.modelUsed,
                            promptSummary = cleanMsg.take(120)
                        )
                        if (creditRes.isSuccess) {
                            usedGemini = true
                            modelUsed = aiRes.modelUsed
                            botReplyText = aiRes.replyText
                            finalPolicy = WebsiteChatEngine.evaluateHandoverPolicy(
                                business = biz,
                                message = cleanMsg,
                                cartValueKobo = cartKobo,
                                aiRequestedEscalation = aiRes.shouldEscalate,
                                aiEscalationReason = aiRes.escalationReason
                            )
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        Log.w(TAG, "Website chatbot Gemini triage fell back to rule/handover check", e)
                    }
                }

                if (botReplyText.isBlank()) {
                    val matchedRule = AutoReplyMatcher.findBestMatch(cleanMsg, autoReplyRules.value)
                    if (matchedRule != null) {
                        botReplyText = matchedRule.rule.responseTemplate
                        if (matchedRule.rule.handoverAfterReply) {
                            finalPolicy = WebsiteChatEngine.evaluateHandoverPolicy(
                                business = biz,
                                message = cleanMsg,
                                cartValueKobo = cartKobo,
                                aiRequestedEscalation = true,
                                aiEscalationReason = "Matched rule \"${matchedRule.rule.ruleName}\" requires staff handover after reply."
                            )
                        }
                    } else {
                        finalPolicy = WebsiteChatEngine.evaluateHandoverPolicy(
                            business = biz,
                            message = cleanMsg,
                            cartValueKobo = cartKobo,
                            aiRequestedEscalation = true,
                            aiEscalationReason = "No auto-reply rule matched and AI could not verify — escalated to staff."
                        )
                    }
                }
            }

            val assignee = if (finalPolicy.shouldHandover) pickSmartAssignee() else resolvedConv?.let { conv ->
                staffMembers.value.firstOrNull { it.id == conv.assignedStaffId }
            }
            if (botReplyText.isBlank() && finalPolicy.shouldHandover) {
                botReplyText = buildString {
                    append("Thanks for chatting with ${biz.name}! ")
                    if (assignee != null) {
                        append("I'm handing this over to ${assignee.name} (${assignee.roleEnum().label}) with your enquiry details now.")
                    } else {
                        append(
                            biz.widgetOfflineGreeting?.takeIf { it.isNotBlank() }
                                ?: "I've escalated your request to our support queue — a staff member will respond shortly."
                        )
                    }
                }
            }

            val systemNote = if (finalPolicy.shouldHandover) {
                "Auto-Handover: ${finalPolicy.reason}${assignee?.let { " Routed to ${it.name}." } ?: " No AVAILABLE staff online; flagged in handover queue."}"
            } else null

            val visitorStatus = if (finalPolicy.shouldHandover) VisitorStatus.HANDED_OVER else VisitorStatus.CHATTING

            val convIdResult: Result<String> = localStore?.let { store ->
                val id = store.recordWebsiteChatTurn(
                    business = biz,
                    existingConversation = resolvedConv,
                    visitorId = visitor?.id,
                    visitorName = cleanName,
                    visitorPhone = cleanPhone,
                    visitorIncomingMessage = cleanMsg,
                    botReplyBody = botReplyText,
                    systemNoteBody = systemNote,
                    targetHandoverState = finalPolicy.targetState,
                    handoverSummary = finalPolicy.reason,
                    assignedStaff = assignee,
                    visitorTargetStatus = visitorStatus
                )
                Result.success(id)
            } ?: repo.recordWebsiteChatTurn(
                business = biz,
                existingConversation = resolvedConv,
                visitorId = visitor?.id,
                visitorName = cleanName,
                visitorPhone = cleanPhone,
                visitorIncomingMessage = cleanMsg,
                botReplyBody = botReplyText,
                systemNoteBody = systemNote,
                targetHandoverState = finalPolicy.targetState,
                handoverSummary = finalPolicy.reason,
                assignedStaff = assignee,
                visitorTargetStatus = visitorStatus
            )

            convIdResult.onSuccess { convId ->
                _websiteBotTestState.value = UiState.Success(
                    WebsiteBotTurnResult(
                        visitorName = cleanName,
                        incomingMessage = cleanMsg,
                        botReply = botReplyText,
                        handedOver = finalPolicy.shouldHandover,
                        handoverReason = finalPolicy.reason,
                        matchedTriggers = finalPolicy.matchedTriggers,
                        assignedStaffName = assignee?.name,
                        handoverState = finalPolicy.targetState,
                        usedGemini = usedGemini,
                        modelUsed = modelUsed,
                        conversationId = convId
                    )
                )
                _snackMessage.value = if (finalPolicy.shouldHandover) {
                    "Chatbot handed off to ${assignee?.name ?: "staff handover queue"}."
                } else {
                    "Website chatbot replied and logged to thread."
                }
            }.onFailure { err ->
                _websiteBotTestState.value = UiState.Error(err.localizedMessage ?: "Failed to record website chat turn.")
            }
        }
    }

    fun exportAllBusinessCsv(): String {
        val biz = activeBusiness.value
        val sb = StringBuilder()
        sb.appendLine("# ReplyPilot Business Export - ${biz?.name.orEmpty()}")
        sb.appendLine("# Customers (${customers.value.size})")
        sb.appendLine("Name,Phone,Orders,TotalSpentNaira,TotalPaidNaira,OutstandingNaira")
        customers.value.forEach { c ->
            sb.appendLine("\"${c.name}\",\"${c.phone}\",${c.totalOrders},${c.totalSpentKobo / 100},${c.totalPaidKobo / 100},${c.outstandingBalanceKobo / 100}")
        }
        sb.appendLine()
        sb.appendLine("# Orders (${orders.value.size})")
        sb.appendLine("OrderNumber,Customer,TotalNaira,PaidNaira,OutstandingNaira,OrderStatus,PaymentStatus")
        orders.value.forEach { o ->
            sb.appendLine("\"${o.orderNumber}\",\"${o.customerName}\",${o.totalKobo / 100},${o.amountPaidKobo / 100},${o.outstandingKobo / 100},${o.orderStatus},${o.paymentStatus}")
        }
        sb.appendLine()
        sb.appendLine("# Products (${products.value.size})")
        sb.appendLine("SKU,Name,Category,SellingNaira,CostNaira,AvailableQty")
        products.value.forEach { p ->
            sb.appendLine("\"${p.sku}\",\"${p.name}\",\"${p.category}\",${p.sellingPriceKobo / 100},${p.costPriceKobo / 100},${p.availableQty}")
        }
        return sb.toString()
    }

    fun notifyUser(message: String) {
        if (message.isNotBlank()) {
            _snackMessage.value = message
        }
    }

    suspend fun exportDeveloperZipBundle(
        context: Context,
        options: DeveloperZipOptions,
        compliancePreferences: CompliancePreferences,
        isCloudAuthenticated: Boolean
    ): DeveloperZipResult {
        val biz = activeBusiness.value
            ?: return DeveloperZipResult(
                success = false,
                fileName = "replypilot_developer_bundle.zip",
                displayPath = "",
                errorMessage = "No active business workspace selected."
            )
        val account = (userAccountState.value as? UiState.Success)?.data
        val evaluation = DeveloperAccessManager.evaluateAccess(
            actingRole = actingRole.value,
            isCloudAuthenticated = isCloudAuthenticated,
            signedInEmail = account?.email,
            developerModeUnlocked = DeveloperAccessManager.isDeveloperModeUnlocked(context)
        )
        if (!evaluation.isAuthorized) {
            return DeveloperZipResult(
                success = false,
                fileName = DeveloperBundleExporter.buildZipFileName(biz),
                displayPath = "",
                errorMessage = evaluation.message
            )
        }
        val payload = DeveloperZipPayload(
            business = biz,
            userAccount = account,
            actingRole = actingRole.value,
            isCloudAuthenticated = isCloudAuthenticated,
            themeMode = biz.themeModeEnum(),
            compliancePreferences = compliancePreferences,
            customers = customers.value,
            products = products.value,
            orders = orders.value,
            leads = leads.value,
            followUps = followUps.value,
            deliveries = deliveries.value,
            conversations = conversations.value,
            quickReplies = quickReplies.value,
            autoReplyRules = autoReplyRules.value,
            staffMembers = staffMembers.value,
            sqlOrderSnapshots = sqlOrderSnapshots.value,
            sqlWaypoints = sqlWaypoints.value,
            analyzedDocuments = analyzedDocuments.value,
            csvBackupText = exportAllBusinessCsv()
        )
        val result = DeveloperBundleExporter.downloadDeveloperZipBundle(context, payload, options)
        if (result.success) {
            _snackMessage.value = "Developer ZIP downloaded: ${result.fileName}"
        } else {
            _bannerError.value = result.errorMessage ?: "Developer ZIP export failed."
        }
        return result
    }

    fun deleteAllAccountAndWorkspaceData(context: Context, onComplete: () -> Unit) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                withContext(Dispatchers.IO) {
                    runCatching { sqlRepo?.clearAllLocalSqlData() }
                    runCatching {
                        java.io.File(context.filesDir, "business_logos").deleteRecursively()
                        java.io.File(context.filesDir, "product_photos").deleteRecursively()
                        java.io.File(context.cacheDir, "invoices").deleteRecursively()
                        java.io.File(context.cacheDir, "developer_exports").deleteRecursively()
                    }
                    runCatching { com.example.security.BiometricSecurityManager.clearAll(context) }
                    runCatching { com.example.core.TutorialProgressManager.resetProgress(context) }
                    runCatching { com.example.security.ComplianceManager.clearAll(context) }
                    runCatching { DeveloperAccessManager.clearAll(context) }
                    runCatching { com.example.notifications.WhatsAppAutoReplyManager.clearAll(context) }
                    runCatching { WhatsAppCloudClient.clearAll(context) }
                    runCatching {
                        context.applicationContext
                            .getSharedPreferences("replypilot_fcm", Context.MODE_PRIVATE)
                            .edit().clear().apply()
                    }
                }
                localStore?.clearAllData()
                _previewPalette.value = null
                _persistedLogoUri.value = null
                _snackMessage.value = "All local workspace data and preferences have been deleted."
                onComplete()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bannerError.value = e.localizedMessage ?: "Failed to complete data deletion."
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun seedStarterStoreData() {
        val biz = activeBusiness.value ?: return
        localStore?.let { store ->
            store.seedStarterStoreData(biz)
            _snackMessage.value = "Sample Nigerian store data loaded."
            return
        }
        viewModelScope.launch {
            _isSaving.value = true
            try {
                seedCloudStarterData(biz)
                _snackMessage.value = "Sample Nigerian store data loaded."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _bannerError.value = e.localizedMessage ?: "Failed to load starter sample data."
            } finally {
                _isSaving.value = false
            }
        }
    }

    private suspend fun seedCloudStarterData(biz: Business) {
        val p1Id = opsRepo.saveProduct(
            business = biz,
            productId = null,
            name = "Toyota Camry 2015 Front Brake Pads",
            sku = "TOY-BP-2015",
            description = "OEM ceramic front brake pads, low-dust fitment",
            category = biz.category.ifBlank { "Spare Parts" },
            sellingPriceKobo = 2850000L,
            costPriceKobo = 1950000L,
            availableQty = 14L,
            lowStockThreshold = 4L,
            imageUrl = null,
            publicListingEnabled = true
        ).getOrNull().orEmpty()
        val p2Id = opsRepo.saveProduct(
            business = biz,
            productId = null,
            name = "Synthetic Oil Filter + 5W-30 4L Pack",
            sku = "ENG-5W30-KIT",
            description = "Full service kit for Japanese & German sedans",
            category = biz.category.ifBlank { "Engine Oil" },
            sellingPriceKobo = 2200000L,
            costPriceKobo = 1500000L,
            availableQty = 3L,
            lowStockThreshold = 5L,
            imageUrl = null,
            publicListingEnabled = true
        ).getOrNull().orEmpty()
        val p3Id = opsRepo.saveProduct(
            business = biz,
            productId = null,
            name = "Lexus RX350 Shock Absorber Pair",
            sku = "LEX-SHK-350",
            description = "Front pair heavy-duty suspension struts",
            category = biz.category.ifBlank { "Suspension" },
            sellingPriceKobo = 9500000L,
            costPriceKobo = 7200000L,
            availableQty = 6L,
            lowStockThreshold = 2L,
            imageUrl = null,
            publicListingEnabled = true
        ).getOrNull().orEmpty()

        val c1 = repo.saveCustomer(
            business = biz,
            customerId = null,
            name = "Tunde Adeyemi",
            phone = "+2348034451120",
            email = null,
            whatsapp = "+2348034451120",
            instagram = "@tunde_autos",
            tiktok = null,
            address = "14 Allen Avenue, Ikeja",
            state = "Lagos",
            tags = listOf("VIP", "Repeat Buyer"),
            privateNotes = "Prefers same-day Ikeja rider dispatch."
        ).getOrNull()
        val c2 = repo.saveCustomer(
            business = biz,
            customerId = null,
            name = "Amaka Nwosu",
            phone = "+2348097782234",
            email = null,
            whatsapp = "+2348097782234",
            instagram = "@amaka_luxe",
            tiktok = null,
            address = "Plot 8 Admiralty Way, Lekki Phase 1",
            state = "Lagos",
            tags = listOf("Lekki", "POD"),
            privateNotes = "Pays balance via GTBank transfer upon rider arrival."
        ).getOrNull()

        repo.createConversationWithInitialMessage(
            business = biz,
            customerId = c1,
            customerName = "Tunde Adeyemi",
            customerPhone = "+2348034451120",
            channel = ChannelType.WHATSAPP,
            initialMessage = "Good afternoon! Do you have original Camry 2015 brake pads in stock? How much to deliver to Ikeja today?",
            assignedStaff = null
        )
        repo.createConversationWithInitialMessage(
            business = biz,
            customerId = c2,
            customerName = "Amaka Nwosu",
            customerPhone = "+2348097782234",
            channel = ChannelType.INSTAGRAM,
            initialMessage = "Please send your GTBank details so I can complete the transfer for the Lexus RX350 shock absorbers.",
            assignedStaff = null
        )
        repo.createConversationWithInitialMessage(
            business = biz,
            customerId = null,
            customerName = "Ibrahim Musa",
            customerPhone = "+2348051129944",
            channel = ChannelType.TIKTOK,
            initialMessage = "Can you waybill engine oil kit to Abuja Wuse 2 tomorrow morning?",
            assignedStaff = null
        )

        repo.saveLead(
            business = biz,
            leadId = null,
            customerId = null,
            customerName = "Ibrahim Musa",
            phone = "+2348051129944",
            sourceChannel = ChannelType.TIKTOK,
            interestDescription = "2x Synthetic Oil Filter + 5W-30 4L Pack (Abuja waybill)",
            buyingIntent = BuyingIntent.READY_TO_BUY,
            estimatedValueKobo = 4400000L,
            stage = LeadStage.NEGOTIATING,
            nextFollowUpDate = DateFormatters.todayIso(),
            assignedStaffName = biz.ownerName,
            tags = listOf("Abuja", "Waybill")
        )
        repo.saveLead(
            business = biz,
            leadId = null,
            customerId = null,
            customerName = "Kemi Balogun",
            phone = "+2348123349012",
            sourceChannel = ChannelType.WEBSITE_CHAT,
            interestDescription = "Checking price for Lexus RX350 suspension parts",
            buyingIntent = BuyingIntent.COMPARING_PRICES,
            estimatedValueKobo = 9500000L,
            stage = LeadStage.CONTACTED,
            nextFollowUpDate = DateFormatters.todayIso(),
            assignedStaffName = biz.ownerName,
            tags = listOf("Website")
        )

        opsRepo.createOrder(
            business = biz,
            customerId = c1,
            customerName = "Tunde Adeyemi",
            customerPhone = "+2348034451120",
            lineItems = listOf(
                OrderLineItem(productId = p1Id, productName = "Toyota Camry 2015 Front Brake Pads", quantity = 1L, unitPriceKobo = 2850000L, costPriceKobo = 1950000L),
                OrderLineItem(productId = p2Id, productName = "Synthetic Oil Filter + 5W-30 4L Pack", quantity = 1L, unitPriceKobo = 2200000L, costPriceKobo = 1500000L)
            ),
            discountKobo = 0L,
            deliveryFeeKobo = 350000L,
            deliveryExpenseKobo = 250000L,
            paymentMethod = PaymentMethod.BANK_TRANSFER,
            initialPaymentKobo = 5400000L,
            deliveryAddress = "14 Allen Avenue, Ikeja",
            deliveryState = "Lagos",
            courierName = "Dispatch Rider",
            notes = "Same-day Ikeja delivery",
            staffName = biz.ownerName ?: "Owner"
        )
        val o2Id = opsRepo.createOrder(
            business = biz,
            customerId = c2,
            customerName = "Amaka Nwosu",
            customerPhone = "+2348097782234",
            lineItems = listOf(
                OrderLineItem(productId = p3Id, productName = "Lexus RX350 Shock Absorber Pair", quantity = 1L, unitPriceKobo = 9500000L, costPriceKobo = 7200000L)
            ),
            discountKobo = 0L,
            deliveryFeeKobo = 500000L,
            deliveryExpenseKobo = 350000L,
            paymentMethod = PaymentMethod.PAY_ON_DELIVERY,
            initialPaymentKobo = 4000000L,
            deliveryAddress = "Plot 8 Admiralty Way, Lekki Phase 1",
            deliveryState = "Lagos",
            courierName = "POD Rider",
            notes = "Collect ₦60,000 balance on delivery",
            staffName = biz.ownerName ?: "Owner"
        ).getOrNull()

        val rider = opsRepo.saveRider(
            business = biz,
            name = "Sadiq Bello",
            phone = "+2348062210099",
            hubArea = "Ikeja / Mainland Hub",
            notes = "Express dispatch bike"
        ).getOrNull()
        if (rider != null && !o2Id.isNullOrBlank()) {
            val order = opsRepo.fetchOrder(biz.id, o2Id)
            if (order != null) {
                opsRepo.assignPodDeliveryAtomic(biz, order, rider, order.outstandingKobo.coerceAtLeast(order.totalKobo))
            }
        }

        repo.saveFollowUp(
            business = biz,
            followUpId = null,
            customerId = c2,
            customerName = "Amaka Nwosu",
            title = "Confirm ₦60,000 POD balance & rider drop-off",
            description = "Verify Sadiq arrived at Lekki Phase 1 and collect transfer/cash receipt.",
            dueDateIso = DateFormatters.todayIso(),
            dueTime = "16:30",
            priority = FollowUpPriority.HIGH,
            assignedStaffName = biz.ownerName,
            status = FollowUpStatus.PENDING
        )

        AutoReplyMatcher.starterPresets(biz.name, biz.state ?: "Lagos")
            .take(3)
            .forEach { preset ->
                repo.saveAutoReplyRule(
                    business = biz,
                    ruleId = null,
                    ruleName = preset.ruleName,
                    triggerKeywords = preset.keywords,
                    matchType = preset.matchType,
                    replyMode = preset.replyMode,
                    tone = preset.tone,
                    aiInstruction = preset.aiInstruction,
                    responseTemplate = preset.defaultTemplate,
                    enabled = true,
                    onlyAfterHours = preset.onlyAfterHours,
                    handoverAfterReply = preset.handoverAfterReply,
                    priority = preset.priority
                )
            }

        BroadcastCampaignEngine.starterPresets(biz.name)
            .take(2)
            .forEach { preset ->
                repo.saveBroadcastCampaign(
                    business = biz,
                    campaignId = null,
                    campaignName = preset.campaignName,
                    targetTag = preset.targetTag,
                    discountLabel = preset.discountLabel,
                    promoCode = preset.promoCode,
                    expiryDateIso = DateFormatters.todayIso(),
                    featuredProductName = "Synthetic Oil Filter + 5W-30 4L Pack",
                    messageTemplate = preset.messageTemplate,
                    tone = preset.tone,
                    scheduleMode = preset.scheduleMode,
                    status = BroadcastCampaignStatus.READY,
                    scheduledAtMillis = null,
                    targetCount = 1L,
                    autoLogToInbox = true
                )
            }

        repo.saveStaffMember(
            business = biz,
            staffId = null,
            name = "Ngozi Okafor",
            email = "ngozi@replypilot.demo",
            role = StaffRole.SALES_REP,
            availability = StaffAvailability.AVAILABLE,
            workingHours = "Mon-Sat 8:30 AM - 5:30 PM WAT",
            leaveNote = null
        )
        repo.createConversationWithInitialMessage(
            business = biz,
            customerId = null,
            customerName = "Kemi Balogun (Web)",
            customerPhone = "+2348123349012",
            channel = ChannelType.WEBSITE_CHAT,
            initialMessage = "Hi, can I confirm if Lexus RX350 shock absorbers are original before coming for fitment?",
            assignedStaff = null
        )
        repo.createBookingWithConflictCheck(
            business = biz,
            customerName = "Tunde Adeyemi",
            customerPhone = "+2348034451120",
            serviceName = "Front Brake Pads Inspection & Fitment",
            durationMinutes = 45L,
            bookingDateIso = DateFormatters.todayIso(),
            slotTime = "14:00",
            staffName = biz.ownerName ?: "Owner",
            notes = "Customer driving in from Allen Avenue"
        )
        repo.saveCartRecovery(
            business = biz,
            customerName = "Kemi Balogun",
            customerPhone = "+2348123349012",
            itemsSummary = "1x Lexus RX350 Shock Absorber Pair",
            estimatedValueKobo = 9500000L,
            consentGiven = true
        )
        opsRepo.saveExpense(
            business = biz,
            expenseId = null,
            title = "Weekly Dispatch Rider Fuel & Packaging",
            category = ExpenseCategory.LOGISTICS_FUEL,
            amountKobo = 850000L,
            expenseDateIso = DateFormatters.todayIso(),
            notes = "Fuel top-up and waybill cartons for Lagos & Abuja parcels",
            recordedByName = biz.ownerName ?: "Owner"
        )
        repo.saveWebsiteVisitor(
            business = biz,
            visitorId = null,
            visitorName = "Kemi Balogun",
            sessionCode = "WEB-9042",
            phone = "+2348123349012",
            currentPage = "/products/lexus-rx350-shocks",
            referrerSource = "Instagram Bio Link",
            deviceType = "Mobile Safari",
            locationLabel = "Lekki Phase 1, Lagos",
            pageViews = 6L,
            sessionMinutes = 7L,
            cartItemsCount = 1L,
            cartValueKobo = 9500000L,
            status = VisitorStatus.CHATTING,
            conversationId = null,
            assignedStaffName = null,
            notes = "Asking about original Lexus RX350 shocks & workshop fitment."
        )
        repo.saveWebsiteVisitor(
            business = biz,
            visitorId = null,
            visitorName = "Chuka Eze",
            sessionCode = "WEB-4821",
            phone = "+2348035550192",
            currentPage = "/checkout/shipping",
            referrerSource = "Google Search",
            deviceType = "Android Chrome",
            locationLabel = "Ikeja GRA, Lagos",
            pageViews = 5L,
            sessionMinutes = 9L,
            cartItemsCount = 2L,
            cartValueKobo = 5050000L,
            status = VisitorStatus.BROWSING,
            conversationId = null,
            assignedStaffName = null,
            notes = "High-intent cart on checkout page for 4+ mins."
        )
        repo.saveWebsiteVisitor(
            business = biz,
            visitorId = null,
            visitorName = "Damilola Adebayo",
            sessionCode = "WEB-3318",
            phone = null,
            currentPage = "/products/camry-2015-brake-pads",
            referrerSource = "WhatsApp Broadcast",
            deviceType = "Desktop Chrome",
            locationLabel = "Victoria Island, Lagos",
            pageViews = 3L,
            sessionMinutes = 3L,
            cartItemsCount = 1L,
            cartValueKobo = 2850000L,
            status = VisitorStatus.IDLE,
            conversationId = null,
            assignedStaffName = null,
            notes = "Viewing Camry 2015 OEM brake pad warranty details."
        )
        repo.saveWebsiteVisitor(
            business = biz,
            visitorId = null,
            visitorName = "Tunde Adeyemi",
            sessionCode = "WEB-7710",
            phone = "+2348034451120",
            currentPage = "/orders/ORD-1001",
            referrerSource = "Direct Bookmark",
            deviceType = "Android Chrome",
            locationLabel = "Ikeja, Lagos",
            pageViews = 8L,
            sessionMinutes = 11L,
            cartItemsCount = 2L,
            cartValueKobo = 5400000L,
            status = VisitorStatus.CONVERTED,
            conversationId = null,
            assignedStaffName = biz.ownerName,
            bounced = false,
            notes = "Completed Camry brake pads + engine oil kit checkout."
        )
        repo.saveWebsiteVisitor(
            business = biz,
            visitorId = null,
            visitorName = "Guest Visitor #19",
            sessionCode = "WEB-1904",
            phone = null,
            currentPage = "/catalog",
            referrerSource = "TikTok Bio",
            deviceType = "Mobile Safari",
            locationLabel = "Surulere, Lagos",
            pageViews = 1L,
            sessionMinutes = 0L,
            cartItemsCount = 0L,
            cartValueKobo = 0L,
            status = VisitorStatus.IDLE,
            conversationId = null,
            assignedStaffName = null,
            bounced = true,
            notes = "Single-page storefront bounce after viewing catalog."
        )
    }
}

fun buildMainViewModel(
    context: Context,
    uid: String,
    displayName: String,
    email: String,
    isCloudAuthenticated: Boolean = true
): MainViewModel {
    val db = com.google.firebase.firestore.FirebaseFirestore.getInstance(
        context.applicationContext.getString(com.example.R.string.firestore_database_id)
    )
    val sqlDb = ReplyPilotSqlDatabase.getInstance(context.applicationContext)
    return MainViewModel(
        repo = ReplyPilotRepository(db),
        opsRepo = OperationsRepository(db),
        aiRepo = FirebaseGeminiAiRepository(),
        currentUserId = uid,
        userDisplayName = displayName,
        userEmail = email,
        isCloudAuthenticated = isCloudAuthenticated,
        sqlRepo = SqlOperationalRepository(sqlDb)
    )
}
