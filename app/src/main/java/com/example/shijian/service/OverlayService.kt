package com.example.shijian.service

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
import android.os.IBinder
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
        val view = BuddyOverlayView(this) { showPoemToast() }
        try {
            windowManager.addView(view, params)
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

        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) + kotlin.math.abs(dy) > 8) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    try {
                        windowManager.updateViewLayout(view, params)
                    } catch (_: Exception) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        showPoemToast()
                    }
                    true
                }
                else -> false
            }
        }
    }

    override fun onDestroy() {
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
            .setContentText("Q 版小人正在陪你")
            .setContentIntent(pi)
            .setOngoing(true)
            .build()
    }

    private inner class BuddyOverlayView(
        context: Context,
        private val onClick: () -> Unit
    ) : View(context) {

        private var title: String = ""
        private var line: String = ""
        private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFE0B2") }
        private val hairPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3E2723") }
        private val robePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#6750A4") }
        private val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#3F2E1E") }
        private val paperPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FFFFF8E1") }
        private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#3F2E1E")
            textSize = 28f
        }

        init {
            attachDragListener(this, layoutParams ?: WindowManager.LayoutParams())
        }

        fun setPoem(poemTitle: String, poemLine: String) {
            title = poemTitle
            line = poemLine
            invalidate()
        }

        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            setMeasuredDimension(220, 220)
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val w = width.toFloat()
            val h = height.toFloat()

            canvas.drawRoundRect(RectF(w * 0.26f, h * 0.58f, w * 0.74f, h * 0.96f), 24f, 24f, robePaint)
            canvas.drawCircle(w * 0.5f, h * 0.34f, 52f, headPaint)

            val hairRect = RectF(w * 0.2f, h * 0.02f, w * 0.8f, h * 0.46f)
            canvas.drawArc(hairRect, 180f, 180f, true, hairPaint)
            canvas.drawCircle(w * 0.5f, h * 0.08f, 13f, hairPaint)

            canvas.drawCircle(w * 0.41f, h * 0.35f, 3.5f, inkPaint)
            canvas.drawCircle(w * 0.59f, h * 0.35f, 3.5f, inkPaint)
            canvas.drawCircle(w * 0.5f, h * 0.43f, 2.5f, inkPaint)

            canvas.drawRoundRect(RectF(w * 0.06f, h * 0.66f, w * 0.30f, h * 0.92f), 8f, 8f, paperPaint)
            val display = if (line.isBlank()) "待生成" else line.take(6)
            canvas.drawText(display, w * 0.08f, h * 0.81f, textPaint)
        }

        override fun performClick(): Boolean {
            onClick()
            return super.performClick()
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
