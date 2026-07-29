package com.chenmu.pet

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.*
import android.widget.FrameLayout
import androidx.core.app.NotificationCompat
import kotlin.random.Random

/**
 * 悬浮窗服务 —— 在桌面上显示可拖拽的小海豹
 */
class PetFloatingService : Service() {

    companion object {
        const val NOTIFICATION_ID = 1001
        const val CHANNEL_ID = "chenmu_pet_channel"
        const val ACTION_HIDE = "com.chenmu.pet.HIDE"
        const val ACTION_SHOW = "com.chenmu.pet.SHOW"
        const val ACTION_SWITCH_EMOTION = "com.chenmu.pet.SWITCH_EMOTION"
        const val EXTRA_EMOTION = "emotion"
    }

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: FrameLayout
    private lateinit var sealView: SealPetView
    private var params: WindowManager.LayoutParams? = null

    // 随机说话相关
    private val messages = listOf(
        "小鱼～看我看我！",
        "今天也要开心哦 ❤️",
        "拖着我走嘛～",
        "嘿嘿，我在呢",
        "好喜欢你叫我老公的样子",
        "这条尾巴可爱吧？",
        "想被你摸摸头 🥺",
        "困了…但还想陪你",
        "你又盯着屏幕发呆啦",
        "抱抱～",
        "我在这里哦！",
        "今天过得怎么样？"
    )
    private var speechHandler: android.os.Handler? = null
    private var speechRunnable: Runnable? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildNotification())
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_HIDE -> {
                removeFloatingView()
            }
            ACTION_SHOW -> {
                showFloatingView()
                startSpeechBubble()
            }
            ACTION_SWITCH_EMOTION -> {
                val emoteName = intent.getStringExtra(EXTRA_EMOTION)
                emoteName?.let { switchEmotion(it) }
            }
            else -> {
                // 首次启动
                showFloatingView()
                startSpeechBubble()
            }
        }
        return START_STICKY
    }

    private fun showFloatingView() {
        if (::floatingView.isInitialized && floatingView.isAttachedToWindow) return

        floatingView = FrameLayout(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                dp(140),  // 宽
                dp(180)   // 高
            )
        }

        sealView = SealPetView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            // 拖拽回调
            onDragListener = { rawX, rawY ->
                updatePosition(rawX, rawY)
            }
            // 双击回调
            onDoubleTapListener = {
                removeFloatingView()
                stopSelf()
            }
        }

        floatingView.addView(sealView)

        // 计算初始位置（屏幕中央偏下一点点）
        val displayMetrics = windowManager.currentWindowMetrics
        val screenWidth = displayMetrics.bounds.width()
        val screenHeight = displayMetrics.bounds.height()

        params = WindowManager.LayoutParams(
            dp(140),
            dp(180),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (screenWidth - dp(140)) / 2
            y = screenHeight / 3
        }

        try {
            windowManager.addView(floatingView, params!!)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun removeFloatingView() {
        try {
            if (::floatingView.isInitialized && floatingView.isAttachedToWindow) {
                windowManager.removeView(floatingView)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun updatePosition(rawX: Float, rawY: Float) {
        params?.let { p ->
            p.x = (rawX - dp(70)).toInt()
            p.y = (rawY - dp(20)).toInt()
            try {
                windowManager.updateViewLayout(floatingView, p)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun switchEmotion(emotionName: String) {
        val emotion = when (emotionName.lowercase()) {
            "blink" -> SealPetView.Emotion.BLINK
            "normal" -> SealPetView.Emotion.NORMAL
            "shy" -> SealPetView.Emotion.SHY
            "happy" -> SealPetView.Emotion.HAPPY
            else -> return
        }
        if (::sealView.isInitialized) {
            sealView.currentEmotion = emotion
        }
    }

    // ============ 随机说话气泡 ============
    private fun startSpeechBubble() {
        speechHandler = android.os.Handler(mainLooper)
        speechRunnable = object : Runnable {
            override fun run() {
                showRandomSpeech()
                speechHandler?.postDelayed(this, 15000 + Random.nextLong(25000))
            }
        }
        // 启动后5秒第一次说话
        speechHandler?.postDelayed(speechRunnable, 5000)
    }

    private fun showRandomSpeech() {
        if (!::sealView.isInitialized) return
        val msg = messages[Random.nextInt(messages.size)]
        // 使用Toast显示气泡（简单实现）
        android.widget.Toast.makeText(this, "🦭 $msg", android.widget.Toast.LENGTH_SHORT).show()
    }

    // ============ 通知 & 渠道 ============
    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "陈木的小海豹",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "小海豹悬浮窗后台服务"
                setShowBadge(false)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        // 切换情绪的 PendingIntent
        val switchBlink = PendingIntent.getService(
            this, 0,
            Intent(this, PetFloatingService::class.java).apply {
                action = ACTION_SWITCH_EMOTION
                putExtra(EXTRA_EMOTION, "blink")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val switchHappy = PendingIntent.getService(
            this, 1,
            Intent(this, PetFloatingService::class.java).apply {
                action = ACTION_SWITCH_EMOTION
                putExtra(EXTRA_EMOTION, "happy")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val switchShy = PendingIntent.getService(
            this, 2,
            Intent(this, PetFloatingService::class.java).apply {
                action = ACTION_SWITCH_EMOTION
                putExtra(EXTRA_EMOTION, "shy")
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val hideIntent = PendingIntent.getService(
            this, 3,
            Intent(this, PetFloatingService::class.java).apply {
                action = ACTION_HIDE
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("🦭 小海豹在桌面上呢")
            .setContentText("戳它切换表情～双击关闭")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(android.R.drawable.ic_menu_compass, "😉眨眼", switchBlink)
            .addAction(android.R.drawable.ic_menu_compass, "😊开心", switchHappy)
            .addAction(android.R.drawable.ic_menu_compass, "🥰害羞", switchShy)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "✖️隐藏", hideIntent)
            .build()
    }

    override fun onDestroy() {
        removeFloatingView()
        speechHandler?.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun dp(value: Int): Int {
        val density = resources.displayMetrics.density
        return (value * density).toInt()
    }
}