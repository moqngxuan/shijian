package com.example.shijian.service

import android.animation.ValueAnimator
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.animation.LinearInterpolator
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.shijian.MainActivity
import com.example.shijian.R
import com.example.shijian.ShijianApp

/** 桌面宠物心情（枚举不能定义在 View 内部类里，放到文件顶层） */
private enum class BuddyMood { CALM, HAPPY, TIRED }

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var isViewAdded = false

    override fun onCreate() {
        super.onCreate()
        createChannel()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())
        if (!Settings.canDrawOverlays(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        when (intent?.action) {
            ACTION_UPDATE -> updatePoem()
            else -> addOverlayIfNeeded()
        }
        return START_STICKY
    }

    private fun addOverlayIfNeeded() {
        if (isViewAdded) {
            updatePoem()
            return
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 24
            y = 180
        }
        layoutParams = params
        val view = BuddyOverlayView(this) { /* 轻点由 interact() 处理气泡，诗句在长按时展示 */ }
        try {
            windowManager.addView(view, params)
            attachDragListener(view, params)
            overlayView = view
            isViewAdded = true
            updatePoem()
        } catch (e: Exception) {
            Toast.makeText(this, "悬浮窗添加失败：${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun updatePoem() {
        val view = overlayView as? BuddyOverlayView ?: return
        val settings = ShijianApp.instance.settingsStore.load()
        view.setPoem(settings.lastPoemTitle, settings.lastPoemLine)
    }

    private fun showPoemToast() {
        val settings = ShijianApp.instance.settingsStore.load()
        val text = if (settings.lastPoemLine.isBlank()) {
            "今天还没有诗笺，回应用里生成一张吧。"
        } else {
            "《${settings.lastPoemTitle}》\n${settings.lastPoemLine}"
        }
        Toast.makeText(this, text, Toast.LENGTH_LONG).show()
    }

    private fun attachDragListener(view: View, params: WindowManager.LayoutParams) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false
        var downTime = 0L

        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    downTime = System.currentTimeMillis()
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > 8) moved = true
                    if (moved) {
                        params.x = initialX + dx
                        params.y = initialY + dy
                        try {
                            windowManager.updateViewLayout(view, params)
                        } catch (_: Exception) {
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        // 轻点：桌面宠物互动（表情 + 气泡）；长按：朗读诗句
                        val buddy = overlayView as? BuddyOverlayView
                        if (System.currentTimeMillis() - downTime >= 600L) {
                            showPoemToast()
                        } else if (buddy != null) {
                            buddy.interact()
                        } else {
                            v.performClick()
                        }
                    }
                    true
                }
                else -> false
            }
        }
    }

    override fun onDestroy() {
        (overlayView as? BuddyOverlayView)?.release()
        if (isViewAdded && overlayView != null) {
            try {
                windowManager.removeView(overlayView)
            } catch (_: Exception) {
            }
        }
        isViewAdded = false
        overlayView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_overlay),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_overlay_desc)
            }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pi = PendingIntent.getActivity(this, 0, intent, flags)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("诗笺小友")
            .setContentText("桌面小友正在陪你，轻点互动、长按读诗")
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    private inner class BuddyOverlayView(
        context: Context,
        private val onTap: () -> Unit
    ) : View(context) {

        private var mood = BuddyMood.CALM
        private var title: String = ""
        private var line: String = ""

        // 待机动画状态：呼吸浮动相位、眨眼相位
        private var phase = 0f
        private var bubbleText: String? = null
        private val handler = Handler(Looper.getMainLooper())
        private val bubbleHide = Runnable { bubbleText = null; invalidate() }
        private var bubbleUntil = 0L

        private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFE0B2") }
        private val hairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3E2723") }
        private val robePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2E6B5F") }
        private val robeLightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3E8B7C") }
        private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3F2E1E") }
        private val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFFF8E1") }
        private val blushPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFF8A80") }
        private val mouthPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8D4E3D"); strokeWidth = 3f; style = Paint.Style.STROKE
        }
        private val bubblePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFDF8E1") }
        private val bubbleStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#802E6B5F"); style = Paint.Style.STROKE; strokeWidth = 2f
        }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3F2E1E"); textSize = 26f; textAlign = Paint.Align.CENTER
        }
        private val bubbleTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3F2E1E"); textSize = 22f; textAlign = Paint.Align.CENTER
        }

        private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2400L
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = LinearInterpolator()
            addUpdateListener { anim ->
                phase = anim.animatedValue as Float
                // 每轮接近尾声时快速眨眼
                invalidate()
            }
        }

        init {
            animator.start()
        }

        fun setPoem(poemTitle: String, poemLine: String) {
            title = poemTitle
            line = poemLine
            invalidate()
        }

        /** 点击宠物：切换表情并冒出不同气泡，偶尔朗读诗句 */
        fun interact() {
            mood = when (mood) {
                BuddyMood.CALM -> BuddyMood.HAPPY
                BuddyMood.HAPPY -> BuddyMood.TIRED
                BuddyMood.TIRED -> BuddyMood.CALM
            }
            val phrases = when (mood) {
                BuddyMood.CALM -> listOf("我在呢～", "今天也一起写诗吧", "点我陪你呀")
                BuddyMood.HAPPY -> listOf("好呀好呀！", "这句真不错～", "再写一首嘛")
                BuddyMood.TIRED -> listOf("有点困啦…", "陪我再歇会儿", "夜深了哦")
            }
            bubbleText = phrases.random()
            bubbleUntil = System.currentTimeMillis() + 2200L
            handler.removeCallbacks(bubbleHide)
            handler.postDelayed(bubbleHide, 2200L)
            invalidate()
            onTap()
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            setMeasuredDimension(220, 250)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()
            // 呼吸浮动：整体上下移动 0~8px
            val floatY = -8f * phase
            canvas.save()
            canvas.translate(0f, floatY)

            // 影子（随浮动轻微缩放）
            val shadowScale = 1f - 0.15f * phase
            canvas.drawOval(
                RectF(w * 0.35f, h * 0.95f, w * 0.65f, h * 0.99f),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#33000000") }
            )

            // 身体 / 衣袍（青墨色，带一条浅色衣襟）
            canvas.drawRoundRect(RectF(w * 0.24f, h * 0.56f, w * 0.76f, h * 0.95f), 26f, 26f, robePaint)
            canvas.drawRoundRect(RectF(w * 0.47f, h * 0.58f, w * 0.54f, h * 0.92f), 8f, 8f, robeLightPaint)

            // 头
            canvas.drawCircle(w * 0.5f, h * 0.34f, 52f, headPaint)

            // 发髻与发带
            val hairRect = RectF(w * 0.2f, h * 0.02f, w * 0.8f, h * 0.46f)
            canvas.drawArc(hairRect, 180f, 180f, true, hairPaint)
            canvas.drawCircle(w * 0.5f, h * 0.06f, 15f, hairPaint)
            canvas.drawLine(w * 0.42f, h * 0.1f, w * 0.58f, h * 0.1f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#C62828"); strokeWidth = 5f
            })

            // 眼睛：眨眼时画成弯线，否则圆点；开心时画成月牙
            val eyeY = h * 0.35f
            val lx = w * 0.41f
            val rx = w * 0.59f
            val blinking = phase > 0.93f
            when {
                blinking -> {
                    canvas.drawLine(lx - 6f, eyeY, lx + 6f, eyeY, mouthPaint)
                    canvas.drawLine(rx - 6f, eyeY, rx + 6f, eyeY, mouthPaint)
                }
                mood == BuddyMood.HAPPY -> {
                    canvas.drawArc(RectF(lx - 8f, eyeY - 8f, lx + 8f, eyeY + 8f), 200f, 140f, false, mouthPaint)
                    canvas.drawArc(RectF(rx - 8f, eyeY - 8f, rx + 8f, eyeY + 8f), 200f, 140f, false, mouthPaint)
                }
                else -> {
                    canvas.drawCircle(lx, eyeY, 4f, inkPaint)
                    canvas.drawCircle(rx, eyeY, 4f, inkPaint)
                }
            }

            // 腮红
            blushPaint.alpha = 110
            canvas.drawCircle(w * 0.34f, eyeY + 12f, 9f, blushPaint)
            canvas.drawCircle(w * 0.66f, eyeY + 12f, 9f, blushPaint)

            // 嘴巴随心情变化
            when (mood) {
                BuddyMood.HAPPY -> canvas.drawArc(RectF(w * 0.46f, eyeY + 10f, w * 0.54f, eyeY + 22f), 0f, 180f, false, mouthPaint)
                BuddyMood.TIRED -> canvas.drawLine(w * 0.47f, eyeY + 18f, w * 0.53f, eyeY + 18f, mouthPaint)
                BuddyMood.CALM -> canvas.drawCircle(w * 0.5f, eyeY + 16f, 2.5f, inkPaint)
            }

            // 手里的诗卷
            canvas.drawRoundRect(RectF(w * 0.04f, h * 0.66f, w * 0.28f, h * 0.9f), 8f, 8f, paperPaint)
            val display = if (line.isBlank()) "待生成" else line.take(6)
            canvas.drawText(display, w * 0.16f, h * 0.81f, textPaint.apply { textAlign = Paint.Align.CENTER; textSize = 20f })

            canvas.restore()

            // 对话气泡（固定在顶部，不随浮动移动）
            bubbleText?.let { txt ->
                val textW = bubbleTextPaint.measureText(txt)
                val bw = textW + 36f
                val bh = 52f
                val bx = (w - bw) / 2f
                val by = -6f
                canvas.drawRoundRect(RectF(bx, by, bx + bw, by + bh), 16f, 16f, bubbleStroke)
                canvas.drawRoundRect(RectF(bx + 1, by + 1, bx + bw - 1, by + bh - 1), 16f, 16f, bubblePaint)
                canvas.drawText(txt, w / 2f, by + 34f, bubbleTextPaint)
            }
        }

        override fun performClick(): Boolean {
            interact()
            return super.performClick()
        }

        fun release() {
            animator.cancel()
            handler.removeCallbacks(bubbleHide)
        }
    }

    companion object {
        private const val CHANNEL_ID = "poetry_overlay"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_UPDATE = "com.example.shijian.UPDATE_OVERLAY"

        fun hasOverlayPermission(context: Context): Boolean = Settings.canDrawOverlays(context)

        fun start(context: Context) {
            if (!hasOverlayPermission(context)) return
            val intent = Intent(context, OverlayService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, OverlayService::class.java))
        }

        fun refresh(context: Context) {
            val intent = Intent(context, OverlayService::class.java).apply { action = ACTION_UPDATE }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
            }
        }
    }
}
