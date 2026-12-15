package dev.rexios.wear_ongoing_activity

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Binder
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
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

    private var ongoingActivityService: OngoingActivityService? = null
    private val ongoingActivityServiceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName,
                service: IBinder,
            ) {
                val binder = service as OngoingActivityService.LocalBinder
                ongoingActivityService = binder.ongoingActivityService
            }

            override fun onServiceDisconnected(name: ComponentName) {
                ongoingActivityService = null
            }
        }

    override fun onAttachedToEngine(flutterPluginBinding: FlutterPlugin.FlutterPluginBinding) {
        channel = MethodChannel(flutterPluginBinding.binaryMessenger, "wear_ongoing_activity")
        channel.setMethodCallHandler(this)

        val context = flutterPluginBinding.applicationContext
        val serviceIntent = Intent(context, OngoingActivityService::class.java)
        context.bindService(
            serviceIntent,
            ongoingActivityServiceConnection,
            Context.BIND_AUTO_CREATE,
        )
    }

    override fun onDetachedFromEngine(binding: FlutterPlugin.FlutterPluginBinding) {
        channel.setMethodCallHandler(null)
    }

    override fun onMethodCall(
        call: MethodCall,
        result: Result,
    ) {
        when (call.method) {
            "start" -> ongoingActivityService!!.start(call, result)
            "isOngoing" -> ongoingActivityService!!.isOngoing(call, result)
            "update" -> ongoingActivityService!!.update(call, result)
            "stop" -> ongoingActivityService!!.stop(call, result)
            else -> return result.notImplemented()
        }
    }
}

class OngoingActivityService : LifecycleService() {
    private val localBinder = LocalBinder()

    private lateinit var notificationManager: NotificationManager

    inner class LocalBinder : Binder() {
        internal val ongoingActivityService: OngoingActivityService
            get() = this@OngoingActivityService
    }

    override fun onCreate() {
        super.onCreate()

        notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    override fun onBind(intent: Intent): IBinder {
        super.onBind(intent)
        return localBinder
    }

    @Suppress("UNCHECKED_CAST")
    private fun createStatus(arguments: Map<String, Any>): Status {
        val templates = arguments["templates"] as List<String>
        val parts = arguments["parts"] as List<Map<String, Any>>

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

                                val timeZeroMillis = part["timeZeroMillis"] as Long - bootMillis
                                val pausedAtMillis =
                                    (part["pausedAtMillis"] as Long?)?.minus(bootMillis) ?: -1
                                val totalDurationMillis =
                                    (part["totalDurationMillis"] as Long?)?.minus(bootMillis) ?: -1

                                when (type) {
                                    "timer" ->
                                        Status.TimerPart(
                                            timeZeroMillis,
                                            pausedAtMillis,
                                            totalDurationMillis,
                                        )

                                    "stopwatch" ->
                                        Status.StopwatchPart(
                                            timeZeroMillis,
                                            pausedAtMillis,
                                            totalDurationMillis,
                                        )

                                    else -> throw IllegalArgumentException("Unknown type: $type")
                                }
                            }

                            else -> throw IllegalArgumentException("Unknown type: $type")
                        }

                    addPart(name, statusPart)
                }
            }.build()
    }

    @Suppress("UNCHECKED_CAST")
    @SuppressLint("DiscouragedApi")
    fun start(
        call: MethodCall,
        result: Result,
    ) {
        val arguments = call.arguments as Map<String, Any>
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

        val notificationId = arguments["notificationId"] as Int
        val category = arguments["category"] as String
        val smallIconString = arguments["smallIcon"] as String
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

        val staticIconString = arguments["staticIcon"] as String
        val animatedIconString = arguments["animatedIcon"] as String?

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

        val foregroundServiceType = arguments["foregroundServiceType"] as Int
        startForeground(notificationId, notificationBuilder.build(), foregroundServiceType)

        result.success(null)
    }

    fun isOngoing(
        call: MethodCall,
        result: Result,
    ) {
        result.success(OngoingActivity.recoverOngoingActivity(this) != null)
    }

    @Suppress("UNCHECKED_CAST")
    @SuppressLint("MissingPermission")
    fun update(
        call: MethodCall,
        result: Result,
    ) {
        val arguments = call.arguments as Map<String, Any>
        OngoingActivity.recoverOngoingActivity(this)!!.update(this, createStatus(arguments))
        result.success(null)
    }

    fun stop(
        call: MethodCall,
        result: Result,
    ) {
        stopForeground(STOP_FOREGROUND_REMOVE)
        result.success(null)
    }
}
