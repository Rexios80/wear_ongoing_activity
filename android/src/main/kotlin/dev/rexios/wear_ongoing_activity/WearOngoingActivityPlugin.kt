package dev.rexios.wear_ongoing_activity

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleService
import androidx.wear.ongoing.OngoingActivity
import androidx.wear.ongoing.Status
import io.flutter.embedding.engine.plugins.FlutterPlugin
import io.flutter.plugin.common.MethodCall
import io.flutter.plugin.common.MethodChannel
import io.flutter.plugin.common.MethodChannel.MethodCallHandler
import io.flutter.plugin.common.MethodChannel.Result

class WearOngoingActivityPlugin :
    FlutterPlugin,
    MethodCallHandler {
    private lateinit var channel: MethodChannel
    private lateinit var applicationContext: Context

    override fun onAttachedToEngine(flutterPluginBinding: FlutterPlugin.FlutterPluginBinding) {
        applicationContext = flutterPluginBinding.applicationContext
        channel = MethodChannel(flutterPluginBinding.binaryMessenger, "wear_ongoing_activity")
        channel.setMethodCallHandler(this)
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel.setMethodCallHandler(null)
    }

    @Suppress("UNCHECKED_CAST")
    override fun onMethodCall(
        call: MethodCall,
        result: Result,
    ) {
        when (call.method) {
            "start" ->
                OngoingActivityService.enqueueStart(
                    applicationContext,
                    call.arguments as Map<String, Any?>,
                    result,
                )

            "isOngoing" ->
                result.success(OngoingActivity.recoverOngoingActivity(applicationContext) != null)

            "update" ->
                updateOngoingActivity(call.arguments as Map<String, Any?>, result)

            "stop" -> OngoingActivityService.requestStop(applicationContext, result)

            else -> result.notImplemented()
        }
    }

    @SuppressLint("MissingPermission")
    private fun updateOngoingActivity(
        arguments: Map<String, Any?>,
        result: Result,
    ) {
        val ongoingActivity = OngoingActivity.recoverOngoingActivity(applicationContext)
        if (ongoingActivity == null) {
            result.error("NOT_ONGOING", "No ongoing activity is running", null)
            return
        }
        ongoingActivity.update(applicationContext, createStatus(arguments))
        result.success(null)
    }
}

class OngoingActivityService : LifecycleService() {
    private data class StartRequest(
        val arguments: Map<String, Any?>,
        val result: Result,
    )

    companion object {
        private var currentInstance: OngoingActivityService? = null
        private val pendingStarts = ArrayDeque<StartRequest>()
        private val pendingStopResults = mutableListOf<Result>()

        private fun completePendingStops() {
            if (pendingStopResults.isEmpty()) return
            val stopResults = pendingStopResults.toList()
            pendingStopResults.clear()
            stopResults.forEach { it.success(null) }
        }

        fun enqueueStart(
            context: Context,
            arguments: Map<String, Any?>,
            result: Result,
        ) {
            val request = StartRequest(arguments, result)
            pendingStarts.addLast(request)
            try {
                ContextCompat.startForegroundService(
                    context,
                    Intent(context, OngoingActivityService::class.java),
                )
                completePendingStops()
            } catch (e: Exception) {
                pendingStarts.remove(request)
                result.error("START_FAILED", e.message, null)
            }
        }

        fun requestStop(
            context: Context,
            result: Result,
        ) {
            if (pendingStarts.isNotEmpty()) {
                // Defer stop until onStartCommand satisfies the startForeground() contract.
                pendingStopResults.add(result)
                return
            }

            currentInstance?.stopOngoingActivity()
                ?: context.stopService(Intent(context, OngoingActivityService::class.java))
            result.success(null)
        }
    }

    private lateinit var notificationManager: NotificationManager
    private var isForeground = false

    override fun onCreate() {
        super.onCreate()
        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        currentInstance = this
    }

    override fun onDestroy() {
        isForeground = false
        if (currentInstance === this) {
            currentInstance = null
        }
        super.onDestroy()
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        super.onStartCommand(intent, flags, startId)

        val request = pendingStarts.removeFirstOrNull()
        if (request == null) {
            if (!isForeground) {
                stopSelf(startId)
            }
            return START_NOT_STICKY
        }

        try {
            startOngoingActivity(request.arguments)
            request.result.success(null)
        } catch (e: Exception) {
            request.result.error("START_FAILED", e.message, null)
            if (!isForeground && pendingStarts.isEmpty()) {
                stopSelf(startId)
            }
        }

        if (pendingStarts.isEmpty() && pendingStopResults.isNotEmpty()) {
            stopOngoingActivity()
            completePendingStops()
        }

        return START_NOT_STICKY
    }

    private fun stopOngoingActivity() {
        isForeground = false
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    @Suppress("DEPRECATION")
    @SuppressLint("DiscouragedApi")
    private fun startOngoingActivity(arguments: Map<String, Any?>) {
        val channelId = arguments["channelId"] as String
        val channelName = arguments["channelName"] as String
        val channel =
            NotificationChannel(
                channelId,
                channelName,
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                setSound(null, null)
                enableVibration(false)
            }
        notificationManager.createNotificationChannel(channel)

        val notificationId = (arguments["notificationId"] as Number).toInt()
        val category = arguments["category"] as String
        val smallIconString = arguments["smallIcon"] as String
        val staticIconString = arguments["staticIcon"] as String
        val animatedIconString = arguments["animatedIcon"] as String?
        val title =
            (arguments["title"] as String?)?.takeIf { it.isNotBlank() }
                ?: applicationContext.applicationInfo
                    .loadLabel(applicationContext.packageManager)
                    .toString()
        val contentText = arguments["contentText"] as String?

        val touchIntent =
            applicationContext.packageManager
                .getLaunchIntentForPackage(applicationContext.packageName)
                ?.let {
                    PendingIntent.getActivity(
                        this,
                        0,
                        it,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )
                }

        val notificationBuilder =
            NotificationCompat
                .Builder(this, channelId)
                .setSmallIcon(
                    applicationContext.resources.getIdentifier(
                        smallIconString,
                        "drawable",
                        applicationContext.packageName,
                    ),
                ).setContentTitle(title)
                .setContentText(contentText)
                .setCategory(category)
                .setOngoing(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setSilent(true)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setContentIntent(touchIntent)

        OngoingActivity
            .Builder(
                this,
                notificationId,
                notificationBuilder,
            ).setTitle(title)
            .setStaticIcon(
                applicationContext.resources.getIdentifier(
                    staticIconString,
                    "drawable",
                    applicationContext.packageName,
                ),
            ).apply {
                if (animatedIconString != null) {
                    setAnimatedIcon(
                        applicationContext.resources.getIdentifier(
                            animatedIconString,
                            "drawable",
                            applicationContext.packageName,
                        ),
                    )
                }
                touchIntent?.let(::setTouchIntent)
            }.setStatus(createStatus(arguments))
            .build()
            .apply(this)

        val requestedType =
            (arguments["foregroundServiceType"] as Number?)?.toInt()
                ?: ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST
        val foregroundServiceType =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE &&
                requestedType == ServiceInfo.FOREGROUND_SERVICE_TYPE_NONE
            ) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST
            } else {
                requestedType
            }

        ServiceCompat.startForeground(
            this,
            notificationId,
            notificationBuilder.build(),
            foregroundServiceType,
        )
        isForeground = true
    }
}

@Suppress("UNCHECKED_CAST")
private fun createStatus(arguments: Map<String, Any?>): Status {
    val templates = arguments["templates"] as List<String>
    val parts = arguments["parts"] as List<Map<String, Any?>>

    return Status
        .Builder()
        .apply {
            for (template in templates) {
                addTemplate(template)
            }
            for (part in parts) {
                val type = part["type"]
                val name = part["name"] as String
                val statusPart =
                    when (type) {
                        "text" -> Status.TextPart(part["text"] as String)
                        "timer", "stopwatch" -> {
                            val bootMillis =
                                System.currentTimeMillis() - SystemClock.elapsedRealtime()

                            val timeZeroMillis =
                                (part["timeZeroMillis"] as Number).toLong() - bootMillis
                            val pausedAtMillis =
                                (part["pausedAtMillis"] as Number?)?.toLong()?.minus(bootMillis)
                                    ?: -1
                            val totalDurationMillis =
                                (part["totalDurationMillis"] as Number?)?.toLong()?.minus(bootMillis)
                                    ?: -1

                            if (type == "timer") {
                                Status.TimerPart(
                                    timeZeroMillis,
                                    pausedAtMillis,
                                    totalDurationMillis,
                                )
                            } else {
                                Status.StopwatchPart(
                                    timeZeroMillis,
                                    pausedAtMillis,
                                    totalDurationMillis,
                                )
                            }
                        }

                        else -> throw IllegalArgumentException("Unknown type: $type")
                    }

                addPart(name, statusPart)
            }
        }.build()
}
