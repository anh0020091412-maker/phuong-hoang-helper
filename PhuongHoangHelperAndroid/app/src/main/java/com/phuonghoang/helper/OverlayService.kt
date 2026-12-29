package com.phuonghoang.helper

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var rootView: LinearLayout? = null
    private var expandedPanel: LinearLayout? = null
    private var statusText: TextView? = null
    private var toggleBtn: Button? = null
    private var giveUpBtn: Button? = null
    private var collapsed = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        HelperPrefs.load(this)
        startForegroundNotification()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        createOverlay()

        GameAccessibilityService.onStatusUpdate = { msg ->
            statusText?.post {
                statusText?.text = msg
                refreshButtons()
            }
        }
    }

    private fun startForegroundNotification() {
        val chId = "ph_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(chId, "Phượng Hoàng Trợ Lý", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        }
        val notif = Notification.Builder(this, chId)
            .setContentTitle("Phượng Hoàng Trợ Lý đang chạy")
            .setContentText("Bấm nút nổi trên game để điều khiển Auto.")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .build()
        startForeground(101, notif)
    }

    private fun createOverlay() {
        val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            type,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 24
            y = 220
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#E61A1212"))
                cornerRadius = 32f
                setStroke(3, Color.parseColor("#D4A657"))
            }
            background = bg
            setPadding(24, 18, 24, 18)
        }

        val header = TextView(this).apply {
            text = "Phượng Hoàng · T1–T${HelperPrefs.targetMonth}  [–]"
            setTextColor(Color.parseColor("#F3D28C"))
            textSize = 13f
            setPadding(6, 4, 6, 8)
            setOnClickListener {
                collapsed = !collapsed
                expandedPanel?.visibility = if (collapsed) View.GONE else View.VISIBLE
            }
        }

        // Cho phép kéo thả nút nổi bằng thanh tiêu đề
        var initX = 0; var initY = 0; var touchX = 0f; var touchY = 0f; var moved = false
        header.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = params.x; initY = params.y
                    touchX = ev.rawX; touchY = ev.rawY
                    moved = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (touchX - ev.rawX).toInt()
                    val dy = (ev.rawY - touchY).toInt()
                    if (Math.abs(dx) > 6 || Math.abs(dy) > 6) moved = true
                    params.x = initX + dx
                    params.y = initY + dy
                    wm.updateViewLayout(container, params)
                    true
                }
                MotionEvent.ACTION_UP -> moved
                else -> false
            }
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        statusText = TextView(this).apply {
            text = if (GameAccessibilityService.instance != null) "Sẵn sàng." else "⚠ Chưa bật quyền Trợ năng!"
            setTextColor(Color.parseColor("#E6D8C3"))
            textSize = 11.5f
            setPadding(4, 2, 4, 10)
            maxWidth = 560
        }

        toggleBtn = Button(this).apply {
            text = "▶ Chạy Auto"
            textSize = 12.5f
            setBackgroundColor(Color.parseColor("#C9973E"))
            setTextColor(Color.parseColor("#24130F"))
            setOnClickListener {
                val svc = GameAccessibilityService.instance
                if (svc == null) {
                    statusText?.text = "⚠ Hãy bật Dịch vụ Trợ năng trong Cài đặt!"
                    return@setOnClickListener
                }
                if (GameAccessibilityService.isRunning) svc.stopAuto() else svc.startAuto()
                refreshButtons()
            }
        }

        val paintBtn = Button(this).apply {
            text = "🖌 Vẽ tranh ngay"
            textSize = 12f
            setBackgroundColor(Color.parseColor("#1E3A8A"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                val svc = GameAccessibilityService.instance
                if (svc == null) statusText?.text = "⚠ Chưa bật Dịch vụ Trợ năng!"
                else svc.triggerAutoPaintNow()
            }
        }

        giveUpBtn = Button(this).apply {
            text = "💀 Buông xuôi (% thấp)"
            textSize = 12f
            setBackgroundColor(Color.parseColor("#7F1D1D"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                HelperPrefs.giveUpMode = !HelperPrefs.giveUpMode
                HelperPrefs.save(this@OverlayService)
                if (HelperPrefs.giveUpMode) {
                    GameAccessibilityService.instance?.startAuto()
                }
                refreshButtons()
            }
        }

        val closeBtn = Button(this).apply {
            text = "Ẩn nút nổi"
            textSize = 11f
            setBackgroundColor(Color.TRANSPARENT)
            setTextColor(Color.parseColor("#D7C7B0"))
            setOnClickListener {
                GameAccessibilityService.instance?.stopAuto("Đã ẩn nút nổi.")
                stopSelf()
            }
        }

        panel.addView(statusText)
        panel.addView(toggleBtn)
        panel.addView(paintBtn)
        panel.addView(giveUpBtn)
        panel.addView(closeBtn)

        container.addView(header)
        container.addView(panel)

        expandedPanel = panel
        rootView = container
        wm.addView(container, params)
        refreshButtons()
    }

    private fun refreshButtons() {
        val running = GameAccessibilityService.isRunning
        toggleBtn?.text = if (running) "⏸ Tạm dừng" else "▶ Chạy Auto"
        toggleBtn?.setBackgroundColor(Color.parseColor(if (running) "#B91C1C" else "#C9973E"))
        toggleBtn?.setTextColor(if (running) Color.WHITE else Color.parseColor("#24130F"))

        giveUpBtn?.text = if (HelperPrefs.giveUpMode) "💀 ĐANG BUÔNG XUÔI (tắt)" else "💀 Buông xuôi (% thấp)"
        giveUpBtn?.setBackgroundColor(Color.parseColor(if (HelperPrefs.giveUpMode) "#DC2626" else "#7F1D1D"))
    }

    override fun onDestroy() {
        GameAccessibilityService.onStatusUpdate = null
        rootView?.let { wm.removeView(it) }
        rootView = null
        super.onDestroy()
    }
}
