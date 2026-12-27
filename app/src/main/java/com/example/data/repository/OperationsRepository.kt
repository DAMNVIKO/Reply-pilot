package com.example.data.repository

import com.example.core.CustomerPortalLinks
import com.example.core.DispatchGeoEngine
import com.example.core.NigerianGeo
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.AiUsageLog
import com.example.data.model.Business
import com.example.data.model.BusinessExpense
import com.example.data.model.DeliveryRecord
import com.example.data.model.ExpenseCategory
import com.example.data.model.Order
import com.example.data.model.OrderLineItem
import com.example.data.model.OrderStatus
import com.example.data.model.PaymentKind
import com.example.data.model.PaymentMethod
import com.example.data.model.PaymentRecord
import com.example.data.model.PaymentStatus
import com.example.data.model.Product
import com.example.data.model.Rider
import com.example.data.model.RiderLedgerStatus
import com.example.data.model.RiderTrackingStatus
import com.example.data.model.StockMovement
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

class OperationsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {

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

    fun observeProducts(businessId: String, uid: String): Flow<List<Product>> =
        observeSubcollection(businessId, "products", uid)

    fun observeStockMovements(businessId: String, uid: String): Flow<List<StockMovement>> =
        observeSubcollection(businessId, "stock_movements", uid)

    fun observeOrders(businessId: String, uid: String): Flow<List<Order>> =
        observeSubcollection(businessId, "orders", uid)

    fun observePayments(businessId: String, uid: String): Flow<List<PaymentRecord>> =
        observeSubcollection(businessId, "payments", uid)

    fun observeRiders(businessId: String, uid: String): Flow<List<Rider>> =
        observeSubcollection(businessId, "riders", uid)

    fun observeDeliveries(businessId: String, uid: String): Flow<List<DeliveryRecord>> =
        observeSubcollection(businessId, "deliveries", uid)

    fun observeAiUsage(businessId: String, uid: String): Flow<List<AiUsageLog>> =
        observeSubcollection(businessId, "ai_usage", uid)

    fun observeExpenses(businessId: String, uid: String): Flow<List<BusinessExpense>> =
        observeSubcollection(businessId, "expenses", uid)

    suspend fun saveProduct(
        business: Business,
        productId: String?,
        name: String,
        sku: String,
        description: String?,
        category: String,
        sellingPriceKobo: Long,
        costPriceKobo: Long,
        availableQty: Long,
        lowStockThreshold: Long,
        imageUrl: String?,
        publicListingEnabled: Boolean
    ): Result<String> = try {
        requireUid()
        val col = db.collection("businesses").document(business.id).collection("products")
        if (productId.isNullOrBlank()) {
            val docRef = col.document()
            docRef.set(
                mapOf<String, Any?>(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "name" to name.trim().take(160),
                    "sku" to sku.trim().uppercase().take(64),
                    "description" to description?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
                    "category" to category.trim().ifBlank { "General" }.take(80),
                    "sellingPriceKobo" to sellingPriceKobo.coerceAtLeast(0L),
                    "costPriceKobo" to costPriceKobo.coerceAtLeast(0L),
                    "availableQty" to availableQty.coerceAtLeast(0L),
                    "lowStockThreshold" to lowStockThreshold.coerceAtLeast(0L),
                    "imageUrl" to imageUrl?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
                    "publicListingEnabled" to publicListingEnabled,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
            Result.success(docRef.id)
        } else {
            col.document(productId).update(
                mapOf<String, Any?>(
                    "name" to name.trim().take(160),
                    "sku" to sku.trim().uppercase().take(64),
                    "description" to description?.trim()?.take(1000),
                    "category" to category.trim().ifBlank { "General" }.take(80),
                    "sellingPriceKobo" to sellingPriceKobo.coerceAtLeast(0L),
                    "costPriceKobo" to costPriceKobo.coerceAtLeast(0L),
                    "lowStockThreshold" to lowStockThreshold.coerceAtLeast(0L),
                    "imageUrl" to imageUrl?.trim()?.take(1000),
                    "publicListingEnabled" to publicListingEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
            Result.success(productId)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/products")
        Result.failure(e)
    }

    suspend fun adjustStockAtomic(
        business: Business,
        productId: String,
        deltaQty: Long,
        reason: String,
        performedByName: String
    ): Result<Unit> = try {
        requireUid()
        require(reason.isNotBlank()) { "A reason is required for manual stock adjustments." }
        val bizRef = db.collection("businesses").document(business.id)
        val prodRef = bizRef.collection("products").document(productId)
        val moveRef = bizRef.collection("stock_movements").document()

        db.runTransaction { tx ->
            val snap = tx.get(prodRef)
            val currentQty = snap.getLong("availableQty") ?: 0L
            val prodName = snap.getString("name") ?: "Product"
            val nextQty = (currentQty + deltaQty).coerceAtLeast(0L)
            tx.update(
                prodRef,
                mapOf(
                    "availableQty" to nextQty,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                moveRef,
                mapOf(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "productId" to productId,
                    "productName" to prodName,
                    "deltaQty" to deltaQty,
                    "previousQty" to currentQty,
                    "newQty" to nextQty,
                    "reason" to reason.trim().take(300),
                    "performedByName" to performedByName.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            null
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/${business.id}/products/$productId")
        Result.failure(e)
    }

    suspend fun createOrder(
        business: Business,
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
        notes: String?,
        staffName: String
    ): Result<String> = try {
        requireUid()
        val bizRef = db.collection("businesses").document(business.id)
        val orderRef = bizRef.collection("orders").document()
        val orderNum = "RP-${(1000..9999).random()}-${System.currentTimeMillis().toString().takeLast(3)}"
        val trackingToken = UUID.randomUUID().toString().replace("-", "").take(18)

        val subtotal = lineItems.sumOf { it.unitPriceKobo * it.quantity }
        val total = (subtotal - discountKobo + deliveryFeeKobo).coerceAtLeast(0L)
        val paid = initialPaymentKobo.coerceIn(0L, total)
        val outstanding = (total - paid).coerceAtLeast(0L)
        val payStatus = when {
            total == 0L || paid >= total -> PaymentStatus.PAID
            paid > 0L -> PaymentStatus.PARTIALLY_PAID
            else -> PaymentStatus.UNPAID
        }
        val (lat, lng) = NigerianGeo.coordinatesForState(deliveryState ?: business.state)
        val summary = lineItems.joinToString(", ") { "${it.quantity}x ${it.productName}" }.take(480)

        db.runTransaction { tx ->
            // Read customer doc first if linked (Firestore transactions require all reads before writes)
            val custRef = customerId?.takeIf { it.isNotBlank() }?.let { bizRef.collection("customers").document(it) }
            val custSnap = custRef?.let { tx.get(it) }

            tx.set(
                orderRef,
                mapOf<String, Any?>(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "orderNumber" to orderNum,
                    "customerId" to customerId?.takeIf { it.isNotBlank() },
                    "customerName" to customerName.trim().take(140),
                    "customerPhone" to NigerianGeo.normalizeNigerianPhone(customerPhone).take(40),
                    "itemsSummary" to summary,
                    "items" to lineItems.take(50).map { it.toMap() },
                    "deductedItems" to emptyList<Map<String, Any>>(),
                    "subtotalKobo" to subtotal,
                    "discountKobo" to discountKobo.coerceAtLeast(0L),
                    "deliveryFeeKobo" to deliveryFeeKobo.coerceAtLeast(0L),
                    "deliveryExpenseKobo" to deliveryExpenseKobo.coerceAtLeast(0L),
                    "totalKobo" to total,
                    "amountPaidKobo" to paid,
                    "outstandingKobo" to outstanding,
                    "orderStatus" to OrderStatus.PENDING.name,
                    "paymentStatus" to payStatus.name,
                    "paymentMethod" to paymentMethod.name,
                    "deliveryAddress" to deliveryAddress?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                    "deliveryState" to (deliveryState ?: business.state)?.take(60),
                    "deliveryLat" to lat,
                    "deliveryLng" to lng,
                    "deliveryStatus" to "PENDING_DISPATCH",
                    "courierName" to courierName?.trim()?.takeIf { it.isNotBlank() }?.take(120),
                    "trackingToken" to trackingToken,
                    "assignedStaffName" to staffName.take(120),
                    "stockDeducted" to false,
                    "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(1000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            )

            if (paid > 0L) {
                val payRef = bizRef.collection("payments").document()
                tx.set(
                    payRef,
                    mapOf(
                        "businessId" to business.id,
                        "ownerId" to business.ownerId,
                        "memberUids" to business.memberUids,
                        "orderId" to orderRef.id,
                        "orderNumber" to orderNum,
                        "customerId" to (customerId ?: ""),
                        "customerName" to customerName.trim().take(140),
                        "amountKobo" to paid,
                        "method" to paymentMethod.name,
                        "kind" to PaymentKind.PAYMENT.name,
                        "reference" to "Initial payment",
                        "recordedByName" to staffName.take(120),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (custRef != null && custSnap != null && custSnap.exists()) {
                val prevOrders = custSnap.getLong("totalOrders") ?: 0L
                val prevSpent = custSnap.getLong("totalSpentKobo") ?: 0L
                val prevPaid = custSnap.getLong("totalPaidKobo") ?: 0L
                val prevOut = custSnap.getLong("outstandingBalanceKobo") ?: 0L
                tx.update(
                    custRef,
                    mapOf(
                        "totalOrders" to prevOrders + 1L,
                        "totalSpentKobo" to prevSpent + total,
                        "totalPaidKobo" to prevPaid + paid,
                        "outstandingBalanceKobo" to prevOut + outstanding,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            null
        }.await()

        syncPublicTrackingForOrder(business = business, orderId = orderRef.id)
        Result.success(orderRef.id)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "businesses/${business.id}/orders")
        Result.failure(e)
    }

    suspend fun fetchOrder(businessId: String, orderId: String): Order? = try {
        requireUid()
        db.collection("businesses").document(businessId)
            .collection("orders").document(orderId)
            .get().await()
            .toObject(Order::class.java, ServerTimestampBehavior.ESTIMATE)
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    /**
     * Mandatory atomic stock deduction & restoration on order status transition.
     * - Completing an order deducts stock exactly once and sets stockDeducted = true + deductedItems.
     * - Reopening or cancelling a completed order restores previously deducted quantities once.
     */
    suspend fun transitionOrderStatusAtomic(
        business: Business,
        orderId: String,
        targetStatus: OrderStatus,
        performedByName: String
    ): Result<Unit> = try {
        requireUid()
        val bizRef = db.collection("businesses").document(business.id)
        val orderRef = bizRef.collection("orders").document(orderId)

        db.runTransaction { tx ->
            val orderSnap = tx.get(orderRef)
            if (!orderSnap.exists()) throw IllegalStateException("Order not found.")
            val order = orderSnap.toObject(Order::class.java, ServerTimestampBehavior.ESTIMATE)!!

            val currentlyDeducted = order.stockDeducted
            val shouldDeduct = targetStatus == OrderStatus.COMPLETED && !currentlyDeducted
            val shouldRestore = targetStatus != OrderStatus.COMPLETED && currentlyDeducted

            if (shouldDeduct) {
                val items = order.parsedItems().filter { it.productId.isNotBlank() && it.quantity > 0L }
                val productSnaps = items.map { item ->
                    item to tx.get(bizRef.collection("products").document(item.productId))
                }
                val deductedSnapshot = mutableListOf<Map<String, Any>>()
                productSnaps.forEach { (item, prodSnap) ->
                    if (prodSnap.exists()) {
                        val prevQty = prodSnap.getLong("availableQty") ?: 0L
                        val deductAmt = item.quantity.coerceAtMost(prevQty)
                        val newQty = (prevQty - item.quantity).coerceAtLeast(0L)
                        tx.update(
                            prodSnap.reference,
                            mapOf("availableQty" to newQty, "updatedAt" to FieldValue.serverTimestamp())
                        )
                        val moveRef = bizRef.collection("stock_movements").document()
                        tx.set(
                            moveRef,
                            mapOf(
                                "businessId" to business.id,
                                "ownerId" to business.ownerId,
                                "memberUids" to business.memberUids,
                                "productId" to item.productId,
                                "productName" to item.productName,
                                "deltaQty" to -(prevQty - newQty),
                                "previousQty" to prevQty,
                                "newQty" to newQty,
                                "reason" to "Order ${order.orderNumber} completed",
                                "referenceOrderId" to order.id,
                                "performedByName" to performedByName.take(120),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        deductedSnapshot.add(item.copy(quantity = prevQty - newQty).toMap())
                    }
                }
                tx.update(
                    orderRef,
                    mapOf(
                        "orderStatus" to targetStatus.name,
                        "stockDeducted" to true,
                        "deductedItems" to deductedSnapshot,
                        "deliveryStatus" to "DELIVERED",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else if (shouldRestore) {
                val toRestore = order.parsedDeductedItems().filter { it.productId.isNotBlank() && it.quantity > 0L }
                val productSnaps = toRestore.map { item ->
                    item to tx.get(bizRef.collection("products").document(item.productId))
                }
                productSnaps.forEach { (item, prodSnap) ->
                    if (prodSnap.exists()) {
                        val prevQty = prodSnap.getLong("availableQty") ?: 0L
                        val newQty = prevQty + item.quantity
                        tx.update(
                            prodSnap.reference,
                            mapOf("availableQty" to newQty, "updatedAt" to FieldValue.serverTimestamp())
                        )
                        val moveRef = bizRef.collection("stock_movements").document()
                        tx.set(
                            moveRef,
                            mapOf(
                                "businessId" to business.id,
                                "ownerId" to business.ownerId,
                                "memberUids" to business.memberUids,
                                "productId" to item.productId,
                                "productName" to item.productName,
                                "deltaQty" to item.quantity,
                                "previousQty" to prevQty,
                                "newQty" to newQty,
                                "reason" to "Order ${order.orderNumber} ${targetStatus.label.lowercase()}",
                                "referenceOrderId" to order.id,
                                "performedByName" to performedByName.take(120),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                tx.update(
                    orderRef,
                    mapOf(
                        "orderStatus" to targetStatus.name,
                        "stockDeducted" to false,
                        "deductedItems" to emptyList<Map<String, Any>>(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                tx.update(
                    orderRef,
                    mapOf(
                        "orderStatus" to targetStatus.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            null
        }.await()

        syncPublicTrackingForOrder(business = business, orderId = orderId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/${business.id}/orders/$orderId")
        Result.failure(e)
    }

    suspend fun deleteOrderAtomic(
        business: Business,
        orderId: String,
        performedByName: String
    ): Result<Unit> = try {
        requireUid()
        val bizRef = db.collection("businesses").document(business.id)
        val orderRef = bizRef.collection("orders").document(orderId)

        db.runTransaction { tx ->
            val snap = tx.get(orderRef)
            if (!snap.exists()) return@runTransaction null
            val order = snap.toObject(Order::class.java, ServerTimestampBehavior.ESTIMATE)!!
            val custRef = order.customerId?.takeIf { it.isNotBlank() }?.let { bizRef.collection("customers").document(it) }
            val custSnap = custRef?.let { tx.get(it) }

            if (order.stockDeducted) {
                val toRestore = order.parsedDeductedItems().filter { it.productId.isNotBlank() && it.quantity > 0L }
                val prodSnaps = toRestore.map { it to tx.get(bizRef.collection("products").document(it.productId)) }
                prodSnaps.forEach { (item, prodSnap) ->
                    if (prodSnap.exists()) {
                        val prevQty = prodSnap.getLong("availableQty") ?: 0L
                        val newQty = prevQty + item.quantity
                        tx.update(prodSnap.reference, mapOf("availableQty" to newQty, "updatedAt" to FieldValue.serverTimestamp()))
                        val moveRef = bizRef.collection("stock_movements").document()
                        tx.set(
                            moveRef,
                            mapOf(
                                "businessId" to business.id,
                                "ownerId" to business.ownerId,
                                "memberUids" to business.memberUids,
                                "productId" to item.productId,
                                "productName" to item.productName,
                                "deltaQty" to item.quantity,
                                "previousQty" to prevQty,
                                "newQty" to newQty,
                                "reason" to "Deleted completed order ${order.orderNumber}",
                                "referenceOrderId" to order.id,
                                "performedByName" to performedByName.take(120),
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            if (custRef != null && custSnap != null && custSnap.exists()) {
                val prevOrders = (custSnap.getLong("totalOrders") ?: 1L) - 1L
                val prevSpent = (custSnap.getLong("totalSpentKobo") ?: 0L) - order.totalKobo
                val prevPaid = (custSnap.getLong("totalPaidKobo") ?: 0L) - order.amountPaidKobo
                val nextOut = (prevSpent.coerceAtLeast(0L) - prevPaid.coerceAtLeast(0L)).coerceAtLeast(0L)
                tx.update(
                    custRef,
                    mapOf(
                        "totalOrders" to prevOrders.coerceAtLeast(0L),
                        "totalSpentKobo" to prevSpent.coerceAtLeast(0L),
                        "totalPaidKobo" to prevPaid.coerceAtLeast(0L),
                        "outstandingBalanceKobo" to nextOut,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            tx.delete(orderRef)
            null
        }.await()

        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "businesses/${business.id}/orders/$orderId")
        Result.failure(e)
    }

    suspend fun recordOrderPaymentAtomic(
        business: Business,
        orderId: String,
        amountKobo: Long,
        method: PaymentMethod,
        kind: PaymentKind,
        reference: String?,
        recordedByName: String
    ): Result<Unit> = try {
        requireUid()
        require(amountKobo > 0L) { "Amount must be greater than zero." }
        val bizRef = db.collection("businesses").document(business.id)
        val orderRef = bizRef.collection("orders").document(orderId)
        val payRef = bizRef.collection("payments").document()

        db.runTransaction { tx ->
            val orderSnap = tx.get(orderRef)
            if (!orderSnap.exists()) throw IllegalStateException("Order not found.")
            val order = orderSnap.toObject(Order::class.java, ServerTimestampBehavior.ESTIMATE)!!
            val custRef = order.customerId?.takeIf { it.isNotBlank() }?.let { bizRef.collection("customers").document(it) }
            val custSnap = custRef?.let { tx.get(it) }

            val delta = if (kind == PaymentKind.PAYMENT) amountKobo else -amountKobo
            val newPaid = (order.amountPaidKobo + delta).coerceIn(0L, order.totalKobo)
            val newOutstanding = (order.totalKobo - newPaid).coerceAtLeast(0L)
            val newPayStatus = when {
                kind == PaymentKind.REFUND && newPaid == 0L -> PaymentStatus.REFUNDED
                newPaid >= order.totalKobo -> PaymentStatus.PAID
                newPaid > 0L -> PaymentStatus.PARTIALLY_PAID
                else -> PaymentStatus.UNPAID
            }

            tx.set(
                payRef,
                mapOf<String, Any?>(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "orderId" to order.id,
                    "orderNumber" to order.orderNumber,
                    "customerId" to order.customerId,
                    "customerName" to order.customerName,
                    "amountKobo" to amountKobo,
                    "method" to method.name,
                    "kind" to kind.name,
                    "reference" to reference?.trim()?.takeIf { it.isNotBlank() }?.take(120),
                    "recordedByName" to recordedByName.take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            )

            tx.update(
                orderRef,
                mapOf(
                    "amountPaidKobo" to newPaid,
                    "outstandingKobo" to newOutstanding,
                    "paymentStatus" to newPayStatus.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (custRef != null && custSnap != null && custSnap.exists()) {
                val prevPaid = custSnap.getLong("totalPaidKobo") ?: 0L
                val prevSpent = custSnap.getLong("totalSpentKobo") ?: 0L
                val updatedPaid = (prevPaid + (newPaid - order.amountPaidKobo)).coerceAtLeast(0L)
                val updatedOut = (prevSpent - updatedPaid).coerceAtLeast(0L)
                tx.update(
                    custRef,
                    mapOf(
                        "totalPaidKobo" to updatedPaid,
                        "outstandingBalanceKobo" to updatedOut,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            null
        }.await()

        syncPublicTrackingForOrder(business = business, orderId = orderId)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/payments")
        Result.failure(e)
    }

    suspend fun saveRider(
        business: Business,
        name: String,
        phone: String,
        hubArea: String,
        notes: String?,
        dispatchCity: String? = null,
        vehicleType: String? = "Dispatch Bike",
        vehiclePlate: String? = null
    ): Result<Rider> = try {
        requireUid()
        val resolvedCity = DispatchGeoEngine.normalizeCityName(dispatchCity ?: hubArea.ifBlank { business.state })
        val (lat, lng) = DispatchGeoEngine.coordinatesForZoneOrCity(hubArea, resolvedCity)
        val riderCode = "RDR-${(100..999).random()}"
        val docRef = db.collection("businesses").document(business.id).collection("riders").document()
        val cleanPhone = NigerianGeo.normalizeNigerianPhone(phone).take(40)
        val nowMs = System.currentTimeMillis()
        docRef.set(
            mapOf<String, Any?>(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "riderCode" to riderCode,
                "name" to name.trim().take(120),
                "phone" to cleanPhone,
                "active" to true,
                "hubArea" to hubArea.trim().take(120),
                "dispatchCity" to resolvedCity.take(60),
                "currentZone" to hubArea.trim().ifBlank { resolvedCity }.take(120),
                "trackingStatus" to RiderTrackingStatus.AVAILABLE.name,
                "vehicleType" to vehicleType?.trim()?.takeIf { it.isNotBlank() }?.take(60),
                "vehiclePlate" to vehiclePlate?.trim()?.uppercase()?.takeIf { it.isNotBlank() }?.take(40),
                "speedKmh" to 0L,
                "lastPingMillis" to nowMs,
                "currentLat" to lat,
                "currentLng" to lng,
                "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(500),
                "expectedCashKobo" to 0L,
                "collectedCashKobo" to 0L,
                "remittedCashKobo" to 0L,
                "outstandingBalanceKobo" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
        ).await()
        Result.success(
            Rider(
                id = docRef.id,
                businessId = business.id,
                ownerId = business.ownerId,
                memberUids = business.memberUids,
                riderCode = riderCode,
                name = name.trim().take(120),
                phone = cleanPhone,
                active = true,
                hubArea = hubArea.trim().take(120),
                dispatchCity = resolvedCity,
                currentZone = hubArea.trim().ifBlank { resolvedCity }.take(120),
                trackingStatus = RiderTrackingStatus.AVAILABLE.name,
                vehicleType = vehicleType?.trim()?.takeIf { it.isNotBlank() },
                vehiclePlate = vehiclePlate?.trim()?.uppercase()?.takeIf { it.isNotBlank() },
                speedKmh = 0L,
                lastPingMillis = nowMs,
                currentLat = lat,
                currentLng = lng
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "businesses/${business.id}/riders")
        Result.failure(e)
    }

    suspend fun updateRiderTelemetry(
        business: Business,
        rider: Rider,
        dispatchCity: String,
        currentZone: String,
        lat: Double,
        lng: Double,
        trackingStatus: RiderTrackingStatus,
        speedKmh: Long,
        vehiclePlate: String? = rider.vehiclePlate
    ): Result<Unit> = try {
        requireUid()
        val nowMs = System.currentTimeMillis()
        val riderRef = db.collection("businesses").document(business.id).collection("riders").document(rider.id)
        riderRef.update(
            mapOf<String, Any?>(
                "dispatchCity" to DispatchGeoEngine.normalizeCityName(dispatchCity).take(60),
                "currentZone" to currentZone.trim().take(120),
                "currentLat" to lat,
                "currentLng" to lng,
                "trackingStatus" to trackingStatus.name,
                "active" to (trackingStatus != RiderTrackingStatus.OFF_DUTY),
                "speedKmh" to speedKmh.coerceIn(0L, 200L),
                "vehiclePlate" to vehiclePlate?.trim()?.uppercase()?.takeIf { it.isNotBlank() }?.take(40),
                "lastPingMillis" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/${business.id}/riders/${rider.id}")
        Result.failure(e)
    }

    suspend fun assignPodDeliveryAtomic(
        business: Business,
        order: Order,
        rider: Rider,
        expectedCashKobo: Long,
        deliveryCityOverride: String? = null,
        deliveryZoneOverride: String? = null
    ): Result<Unit> = try {
        requireUid()
        val bizRef = db.collection("businesses").document(business.id)
        val delRef = bizRef.collection("deliveries").document()
        val riderRef = bizRef.collection("riders").document(rider.id)
        val orderRef = bizRef.collection("orders").document(order.id)

        val resolvedCity = DispatchGeoEngine.normalizeCityName(
            deliveryCityOverride ?: order.deliveryState ?: DispatchGeoEngine.resolveCityForRider(rider)
        )
        val (resolvedLat, resolvedLng, matchedZone) = if (!deliveryZoneOverride.isNullOrBlank()) {
            val (zLat, zLng) = DispatchGeoEngine.coordinatesForZoneOrCity(deliveryZoneOverride, resolvedCity)
            Triple(zLat, zLng, deliveryZoneOverride)
        } else {
            DispatchGeoEngine.resolveCoordinatesForAddress(order.deliveryAddress, resolvedCity)
        }
        val finalLat = order.deliveryLat ?: resolvedLat
        val finalLng = order.deliveryLng ?: resolvedLng
        val distanceKm = DispatchGeoEngine.haversineDistanceKm(
            rider.currentLat ?: finalLat,
            rider.currentLng ?: finalLng,
            finalLat,
            finalLng
        )
        val etaMins = DispatchGeoEngine.estimateEtaMinutes(distanceKm, rider.speedKmh, resolvedCity).toLong()
        val nowMs = System.currentTimeMillis()

        db.runTransaction { tx ->
            val riderSnap = tx.get(riderRef)
            val prevExpected = riderSnap.getLong("expectedCashKobo") ?: 0L
            val cleanRiderPhone = rider.phone.trim().takeIf { it.isNotBlank() }?.take(40)
            tx.set(
                delRef,
                mapOf<String, Any?>(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "orderId" to order.id,
                    "orderNumber" to order.orderNumber,
                    "customerName" to order.customerName,
                    "deliveryAddress" to (order.deliveryAddress ?: "$matchedZone, $resolvedCity").take(300),
                    "deliveryCity" to resolvedCity.take(60),
                    "deliveryZone" to matchedZone.take(120),
                    "deliveryLat" to finalLat,
                    "deliveryLng" to finalLng,
                    "riderId" to rider.id,
                    "riderName" to rider.name,
                    "riderPhone" to cleanRiderPhone,
                    "expectedCashKobo" to expectedCashKobo.coerceAtLeast(0L),
                    "actualCollectedKobo" to 0L,
                    "remittedAmountKobo" to 0L,
                    "outstandingRiderBalanceKobo" to 0L,
                    "ledgerStatus" to RiderLedgerStatus.DISPATCHED.name,
                    "etaMinutes" to etaMins,
                    "dispatchedAtMillis" to nowMs,
                    "trackingNote" to "Dispatched to $matchedZone ($resolvedCity)",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            )
            tx.update(
                riderRef,
                mapOf(
                    "expectedCashKobo" to prevExpected + expectedCashKobo.coerceAtLeast(0L),
                    "trackingStatus" to RiderTrackingStatus.EN_ROUTE.name,
                    "lastPingMillis" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.update(
                orderRef,
                mapOf<String, Any?>(
                    "deliveryStatus" to "DISPATCHED",
                    "courierName" to rider.name,
                    "courierPhone" to cleanRiderPhone,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            )
            null
        }.await()
        syncPublicTrackingForOrder(
            business = business,
            orderId = order.id,
            riderNameOverride = rider.name,
            riderPhoneOverride = rider.phone,
            etaOverride = etaMins,
            deliveryStatusOverride = RiderLedgerStatus.DISPATCHED.name
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "businesses/${business.id}/deliveries")
        Result.failure(e)
    }

    suspend fun updateDeliveryTrackingAtomic(
        business: Business,
        delivery: DeliveryRecord,
        targetLedgerStatus: RiderLedgerStatus,
        trackingNote: String?,
        etaMinutes: Long?
    ): Result<Unit> = try {
        requireUid()
        val nowMs = System.currentTimeMillis()
        val bizRef = db.collection("businesses").document(business.id)
        val delRef = bizRef.collection("deliveries").document(delivery.id)
        val riderRef = bizRef.collection("riders").document(delivery.riderId)

        db.runTransaction { tx ->
            val riderSnap = tx.get(riderRef)
            val updates = mutableMapOf<String, Any?>(
                "ledgerStatus" to targetLedgerStatus.name,
                "etaMinutes" to (etaMinutes?.coerceIn(0L, 1440L)),
                "trackingNote" to trackingNote?.trim()?.takeIf { it.isNotBlank() }?.take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (targetLedgerStatus == RiderLedgerStatus.DISPATCHED && delivery.dispatchedAtMillis == null) {
                updates["dispatchedAtMillis"] = nowMs
            }
            if (targetLedgerStatus == RiderLedgerStatus.DELIVERED) {
                updates["deliveredAtMillis"] = nowMs
                updates["etaMinutes"] = 0L
            }
            tx.update(delRef, updates.filterValues { it != null })

            if (riderSnap.exists()) {
                val nextRiderStatus = when (targetLedgerStatus) {
                    RiderLedgerStatus.DISPATCHED -> RiderTrackingStatus.EN_ROUTE.name
                    RiderLedgerStatus.DELIVERED -> RiderTrackingStatus.RETURNING.name
                    RiderLedgerStatus.FULLY_REMITTED -> RiderTrackingStatus.AVAILABLE.name
                    else -> null
                }
                val riderPatch = mutableMapOf<String, Any>(
                    "lastPingMillis" to nowMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (nextRiderStatus != null) {
                    riderPatch["trackingStatus"] = nextRiderStatus
                }
                if (targetLedgerStatus == RiderLedgerStatus.DELIVERED &&
                    delivery.deliveryLat != null && delivery.deliveryLng != null
                ) {
                    riderPatch["currentLat"] = delivery.deliveryLat
                    riderPatch["currentLng"] = delivery.deliveryLng
                    delivery.deliveryZone?.let { riderPatch["currentZone"] = it }
                }
                tx.update(riderRef, riderPatch)
            }
            null
        }.await()
        if (delivery.orderId.isNotBlank()) {
            syncPublicTrackingForOrder(
                business = business,
                orderId = delivery.orderId,
                riderNameOverride = delivery.riderName,
                riderPhoneOverride = delivery.riderPhone,
                etaOverride = if (targetLedgerStatus == RiderLedgerStatus.DELIVERED) 0L else etaMinutes,
                deliveryStatusOverride = targetLedgerStatus.name
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/${business.id}/deliveries/${delivery.id}")
        Result.failure(e)
    }

    private suspend fun syncPublicTrackingForOrder(
        business: Business,
        orderId: String,
        riderNameOverride: String? = null,
        riderPhoneOverride: String? = null,
        etaOverride: Long? = null,
        deliveryStatusOverride: String? = null
    ) {
        try {
            val order = fetchOrder(business.id, orderId) ?: return
            val token = order.trackingToken?.takeIf { it.isNotBlank() } ?: return
            val docId = CustomerPortalLinks.trackingDocId(business.id, token)
            if (docId.isBlank()) return
            val trackRef = db.collection("public_tracking").document(docId)
            val existing = trackRef.get().await()
            val firstName = order.customerName.trim().substringBefore(" ").ifBlank { "Customer" }.take(60)
            val checkoutUrl = if (order.outstandingKobo > 0L) {
                business.buildPaymentCheckoutUrl(order.orderNumber, order.outstandingKobo)
            } else null
            val waUrl = business.buildWhatsAppMetaLink("Hi ${business.name}, checking my order ${order.orderNumber}.")

            val parsedItems = order.parsedItems()
            val computedSubtotal = (order.subtotalKobo ?: 0L).takeIf { it > 0L }
                ?: parsedItems.sumOf { it.unitPriceKobo * it.quantity }.takeIf { it > 0L }
                ?: order.totalKobo
            val lineItemsJson = org.json.JSONArray().apply {
                parsedItems.take(25).forEach { item ->
                    val qty = item.quantity.coerceAtLeast(1L)
                    val unit = item.unitPriceKobo.coerceAtLeast(0L)
                    put(
                        org.json.JSONObject()
                            .put("n", item.productName.take(80))
                            .put("q", qty)
                            .put("u", unit)
                            .put("t", unit * qty)
                    )
                }
            }.toString()
            val bankSummary = if (!business.bankName.isNullOrBlank() && !business.accountNumber.isNullOrBlank()) {
                "${business.bankName} · ${business.accountNumber} (${business.accountName.orEmpty()})"
            } else null

            val resolvedRiderName = (riderNameOverride ?: order.courierName)?.trim()?.takeIf { it.isNotBlank() }
            val resolvedDeliveryStatus = deliveryStatusOverride ?: order.deliveryStatus ?: "PENDING_DISPATCH"
            var resolvedRiderPhone = com.example.core.SystemActions.sanitizeTelNumber(
                riderPhoneOverride ?: order.courierPhone
            )
            if (resolvedRiderPhone == null && resolvedRiderName != null) {
                resolvedRiderPhone = runCatching {
                    val riderMatch = db.collection("businesses").document(business.id)
                        .collection("riders")
                        .whereEqualTo("name", resolvedRiderName)
                        .limit(1)
                        .get()
                        .await()
                    com.example.core.SystemActions.sanitizeTelNumber(
                        riderMatch.documents.firstOrNull()?.getString("phone")
                    )
                }.getOrNull()
            }
            val dispatchActive = order.copy(deliveryStatus = resolvedDeliveryStatus)
                .isActiveDispatch(resolvedRiderName)
            val publicDispatchPhone = if (dispatchActive) {
                com.example.core.SystemActions.sanitizeTelNumber(business.whatsappNumber)
            } else null

            val payload = mutableMapOf<String, Any?>(
                "businessId" to business.id,
                "ownerId" to business.ownerId,
                "memberUids" to business.memberUids,
                "businessName" to business.name.ifBlank { "ReplyPilot Store" }.take(140),
                "businessCategory" to business.category.take(60),
                "businessState" to (business.state ?: "Nigeria").take(60),
                "brandPrimaryHex" to business.brandPrimaryHex?.take(12),
                "orderNumber" to order.orderNumber.take(60),
                "customerFirstName" to firstName,
                "itemsSummary" to order.itemsSummary?.take(300),
                "lineItemsJson" to lineItemsJson,
                "currency" to business.currency.ifBlank { "₦" }.take(10),
                "subtotalKobo" to computedSubtotal.coerceAtLeast(0L),
                "discountKobo" to (order.discountKobo ?: 0L).coerceAtLeast(0L),
                "deliveryFeeKobo" to (order.deliveryFeeKobo ?: 0L).coerceAtLeast(0L),
                "totalKobo" to order.totalKobo.coerceAtLeast(0L),
                "amountPaidKobo" to order.amountPaidKobo.coerceAtLeast(0L),
                "outstandingKobo" to order.outstandingKobo.coerceAtLeast(0L),
                "orderStatus" to order.orderStatusEnum().name,
                "paymentStatus" to order.paymentStatusEnum().name,
                "paymentMethod" to order.paymentMethodEnum().label,
                "orderDateLabel" to com.example.core.DateFormatters.formatDateOnly(order.createdAt),
                "bankSummary" to bankSummary,
                "deliveryState" to (order.deliveryState ?: business.state),
                "deliveryStatus" to resolvedDeliveryStatus,
                "riderName" to resolvedRiderName,
                "riderPhone" to (if (dispatchActive) resolvedRiderPhone else null),
                "dispatchPhone" to publicDispatchPhone,
                "etaMinutes" to etaOverride,
                "deliveryLat" to order.deliveryLat,
                "deliveryLng" to order.deliveryLng,
                "checkoutUrl" to checkoutUrl,
                "whatsappSupportUrl" to waUrl,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!existing.exists()) {
                payload["createdAt"] = FieldValue.serverTimestamp()
            } else {
                val createdTs = existing.getTimestamp("createdAt")
                if (createdTs != null) {
                    payload["createdAt"] = createdTs
                } else {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                }
            }
            trackRef.set(payload.filterValues { it != null }).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Best-effort public portal snapshot; never block authenticated order workflows
        }
    }

    /**
     * Reconciles rider cash collection and business remittance separately:
     * Cash collected by rider increases held balance; remittance decreases held balance.
     */
    suspend fun updateDeliveryCashAtomic(
        business: Business,
        delivery: DeliveryRecord,
        newCollectedDeltaKobo: Long,
        newRemittedDeltaKobo: Long,
        targetStatus: RiderLedgerStatus
    ): Result<Unit> = try {
        requireUid()
        val bizRef = db.collection("businesses").document(business.id)
        val delRef = bizRef.collection("deliveries").document(delivery.id)
        val riderRef = bizRef.collection("riders").document(delivery.riderId)

        db.runTransaction { tx ->
            val delSnap = tx.get(delRef)
            val riderSnap = tx.get(riderRef)
            val prevDelCollected = delSnap.getLong("actualCollectedKobo") ?: 0L
            val prevDelRemitted = delSnap.getLong("remittedAmountKobo") ?: 0L

            val nextDelCollected = (prevDelCollected + newCollectedDeltaKobo).coerceAtLeast(0L)
            val nextDelRemitted = (prevDelRemitted + newRemittedDeltaKobo).coerceIn(0L, nextDelCollected)
            val nextDelHeld = (nextDelCollected - nextDelRemitted).coerceAtLeast(0L)

            val resolvedStatus = when {
                nextDelCollected > 0L && nextDelHeld == 0L -> RiderLedgerStatus.FULLY_REMITTED
                nextDelRemitted > 0L && nextDelHeld > 0L -> RiderLedgerStatus.PARTIALLY_REMITTED
                nextDelCollected > 0L -> RiderLedgerStatus.CASH_COLLECTED
                else -> targetStatus
            }

            val delUpdates = mutableMapOf<String, Any>(
                "actualCollectedKobo" to nextDelCollected,
                "remittedAmountKobo" to nextDelRemitted,
                "outstandingRiderBalanceKobo" to nextDelHeld,
                "ledgerStatus" to resolvedStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newCollectedDeltaKobo > 0L && delSnap.getLong("collectedAtMillis") == null) {
                delUpdates["collectedAtMillis"] = System.currentTimeMillis()
            }
            if (newRemittedDeltaKobo > 0L) {
                delUpdates["remittedAtMillis"] = System.currentTimeMillis()
            }
            tx.update(delRef, delUpdates)

            if (riderSnap.exists()) {
                val rCollected = (riderSnap.getLong("collectedCashKobo") ?: 0L) + newCollectedDeltaKobo
                val rRemitted = (riderSnap.getLong("remittedCashKobo") ?: 0L) + (nextDelRemitted - prevDelRemitted)
                val rHeld = (rCollected - rRemitted).coerceAtLeast(0L)
                tx.update(
                    riderRef,
                    mapOf(
                        "collectedCashKobo" to rCollected.coerceAtLeast(0L),
                        "remittedCashKobo" to rRemitted.coerceAtLeast(0L),
                        "outstandingBalanceKobo" to rHeld,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            null
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "businesses/${business.id}/deliveries/${delivery.id}")
        Result.failure(e)
    }

    suspend fun consumeAiCreditAtomic(
        business: Business,
        feature: String,
        modelUsed: String,
        promptSummary: String,
        creditsCost: Long = 1L
    ): Result<Unit> = try {
        val uid = requireUid()
        val userRef = db.collection("users").document(uid)
        val usageRef = db.collection("businesses").document(business.id).collection("ai_usage").document()

        db.runTransaction { tx ->
            val userSnap = tx.get(userRef)
            val used = userSnap.getLong("aiCreditsUsed") ?: 0L
            val limit = userSnap.getLong("aiCreditsLimit") ?: 20L
            if (used + creditsCost > limit) {
                throw IllegalStateException("Monthly AI credit limit reached ($used/$limit). Upgrade plan in Pricing.")
            }
            tx.update(
                userRef,
                mapOf(
                    "aiCreditsUsed" to (used + creditsCost),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                usageRef,
                mapOf(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "feature" to feature.take(60),
                    "creditsUsed" to creditsCost,
                    "modelUsed" to modelUsed.take(80),
                    "promptSummary" to promptSummary.take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            null
        }.await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users")
        Result.failure(e)
    }

    suspend fun saveExpense(
        business: Business,
        expenseId: String?,
        title: String,
        category: ExpenseCategory,
        amountKobo: Long,
        expenseDateIso: String,
        notes: String?,
        recordedByName: String
    ): Result<String> = try {
        requireUid()
        require(amountKobo > 0L) { "Expense amount must be greater than zero." }
        val col = db.collection("businesses").document(business.id).collection("expenses")
        if (expenseId.isNullOrBlank()) {
            val docRef = col.document()
            docRef.set(
                mapOf<String, Any?>(
                    "businessId" to business.id,
                    "ownerId" to business.ownerId,
                    "memberUids" to business.memberUids,
                    "title" to title.trim().take(160),
                    "category" to category.name,
                    "amountKobo" to amountKobo,
                    "expenseDateIso" to expenseDateIso.trim().take(40),
                    "notes" to notes?.trim()?.takeIf { it.isNotBlank() }?.take(500),
                    "recordedByName" to recordedByName.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
            Result.success(docRef.id)
        } else {
            col.document(expenseId).update(
                mapOf<String, Any?>(
                    "title" to title.trim().take(160),
                    "category" to category.name,
                    "amountKobo" to amountKobo,
                    "expenseDateIso" to expenseDateIso.trim().take(40),
                    "notes" to notes?.trim()?.take(500),
                    "recordedByName" to recordedByName.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
            Result.success(expenseId)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "businesses/${business.id}/expenses")
        Result.failure(e)
    }
}
