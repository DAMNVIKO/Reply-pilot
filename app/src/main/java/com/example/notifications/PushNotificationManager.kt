package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.core.CurrencyFormat
import com.example.data.model.Business
import com.example.ui.navigation.Routes
import java.util.concurrent.atomic.AtomicInteger

object PushNotificationManager {

    private val notificationCounter = AtomicInteger(1000)

    fun ensureNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val appContext = context.applicationContext
        val manager = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val whatsappOrdersChannel = NotificationChannel(
            PushNotificationConstants.CHANNEL_WHATSAPP_ORDERS,
            appContext.getString(R.string.fcm_channel_whatsapp_orders_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = appContext.getString(R.string.fcm_channel_whatsapp_orders_desc)
            enableVibration(true)
            enableLights(true)
        }

        val paymentAlertsChannel = NotificationChannel(
            PushNotificationConstants.CHANNEL_PAYMENT_ALERTS,
            appContext.getString(R.string.fcm_channel_payment_alerts_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = appContext.getString(R.string.fcm_channel_payment_alerts_desc)
            enableVibration(true)
            enableLights(true)
        }

        val generalAlertsChannel = NotificationChannel(
            PushNotificationConstants.CHANNEL_GENERAL_ALERTS,
            appContext.getString(R.string.fcm_channel_general_alerts_name),
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = appContext.getString(R.string.fcm_channel_general_alerts_desc)
        }

        manager.createNotificationChannels(
            listOf(whatsappOrdersChannel, paymentAlertsChannel, generalAlertsChannel)
        )
    }

    fun areNotificationsPermitted(context: Context): Boolean {
        val appContext = context.applicationContext
        val osEnabled = NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        if (!osEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.fromParts("package", context.packageName, null)
            }
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    @SuppressLint("MissingPermission")
    fun showPushNotification(
        context: Context,
        payload: ParsedPushPayload,
        respectCategoryPreference: Boolean = true
    ): Boolean {
        val appContext = context.applicationContext
        ensureNotificationChannels(appContext)
        if (!areNotificationsPermitted(appContext)) return false
        if (respectCategoryPreference &&
            !FcmTokenStorage.isCategoryEnabled(appContext, payload.businessId, payload.category)
        ) {
            return false
        }

        val requestCode = payload.entityId?.hashCode() ?: notificationCounter.incrementAndGet()
        val tapIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(PushNotificationConstants.EXTRA_NAV_ROUTE, payload.targetRoute)
            payload.businessId?.let { putExtra(PushNotificationConstants.EXTRA_BUSINESS_ID, it) }
            payload.entityId?.let { putExtra(PushNotificationConstants.EXTRA_ENTITY_ID, it) }
            putExtra(PushNotificationConstants.EXTRA_PUSH_CATEGORY, payload.category.name)
            putExtra(PushNotificationConstants.EXTRA_DEEP_LINK_NONCE, System.currentTimeMillis())
        }

        val pendingIntent = PendingIntent.getActivity(
            appContext,
            requestCode,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val priority = when (payload.category) {
            PushAlertCategory.WHATSAPP_ORDER,
            PushAlertCategory.PAYMENT_ALERT -> NotificationCompat.PRIORITY_HIGH
            PushAlertCategory.GENERAL -> NotificationCompat.PRIORITY_DEFAULT
        }
        val notifCategory = when (payload.category) {
            PushAlertCategory.WHATSAPP_ORDER -> NotificationCompat.CATEGORY_MESSAGE
            PushAlertCategory.PAYMENT_ALERT -> NotificationCompat.CATEGORY_STATUS
            PushAlertCategory.GENERAL -> NotificationCompat.CATEGORY_REMINDER
        }

        val notification = NotificationCompat.Builder(appContext, payload.channelId)
            .setSmallIcon(R.drawable.ic_notification_replypilot)
            .setColor(ContextCompat.getColor(appContext, R.color.notification_brand))
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
            .setPriority(priority)
            .setCategory(notifCategory)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(appContext).notify(requestCode, notification)
        return true
    }

    fun buildLocalPreviewPayload(
        business: Business,
        category: PushAlertCategory
    ): ParsedPushPayload {
        val cur = business.currency
        return when (category) {
            PushAlertCategory.WHATSAPP_ORDER -> ParsedPushPayload(
                category = PushAlertCategory.WHATSAPP_ORDER,
                channelId = PushNotificationConstants.CHANNEL_WHATSAPP_ORDERS,
                title = "${business.name}: WhatsApp Order RP-4082",
                body = "Tunde Adeyemi confirmed 1x Camry 2015 Brake Pads (${CurrencyFormat.formatNaira(2850000L, cur)}) for Ikeja dispatch. Tap to assign a rider.",
                targetRoute = Routes.ORDERS,
                businessId = business.id,
                entityId = "preview_wa_order_4082"
            )
            PushAlertCategory.PAYMENT_ALERT -> ParsedPushPayload(
                category = PushAlertCategory.PAYMENT_ALERT,
                channelId = PushNotificationConstants.CHANNEL_PAYMENT_ALERTS,
                title = "Payment Confirmed: ${CurrencyFormat.formatNaira(9500000L, cur)}",
                body = "Paystack transfer from Amaka Nwosu cleared for Order RP-4079 (${business.name}). Tap to review settlement.",
                targetRoute = Routes.ORDERS,
                businessId = business.id,
                entityId = "preview_payment_4079"
            )
            PushAlertCategory.GENERAL -> ParsedPushPayload(
                category = PushAlertCategory.GENERAL,
                channelId = PushNotificationConstants.CHANNEL_GENERAL_ALERTS,
                title = "${business.name} Alert",
                body = "You have active follow-ups or stock alerts waiting in ReplyPilot.",
                targetRoute = Routes.NOTIFICATIONS,
                businessId = business.id,
                entityId = "preview_general"
            )
        }
    }
}
