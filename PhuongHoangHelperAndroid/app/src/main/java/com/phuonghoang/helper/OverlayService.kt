package com.phuonghoang.helper

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var rootView: LinearLayout? = null
    private var fabView: FrameLayout? = null
    private var fabDot: View? = null
    private var expandedPanel: LinearLayout? = null
    private var statusText: TextView? = null
    private var toggleBtn: Button? = null
    private var giveUpBtn: Button? = null
    private var pinBtn: Button? = null
    private var pinOverlay: LinearLayout? = null
    private var collapsed = true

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

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun appVersion(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "2.1"
    } catch (_: Exception) {
        "2.1"
    }

    private fun startForegroundNotification() {
        val chId = "ph_overlay_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(chId, "Phượng Hoàng Trợ Lý", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        }
        val notif = Notification.Builder(this, chId)
            .setContentTitle("Phượng Hoàng Trợ Lý v${appVersion()}")
            .setContentText("Chạm biểu tượng phượng hoàng nổi để mở điều khiển.")
            .setSmallIcon(R.mipmap.ic_launcher)
            .build()
        startForeground(101, notif)
    }

    private fun roundedBg(fill: String, stroke: String? = null, radius: Float = 28f, strokeW: Int = 2): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.parseColor(fill))
            cornerRadius = radius
            if (stroke != null) setStroke(strokeW, Color.parseColor(stroke))
        }

    private fun styledBtn(text: String, fill: String, textColor: String = "#FBF3E4", stroke: String? = null, topMargin: Int = 10): Button =
        Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 12.5f
            setTextColor(Color.parseColor(textColor))
            background = roundedBg(fill, stroke, 22f, 2)
            setPadding(20, 14, 20, 14)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { this.topMargin = topMargin }
        }

    private fun createOverlay() {
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            x = 18
            y = -120
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }

        // Nút nổi thu gọn: viên tròn phượng hoàng nhỏ gọn, không che thanh đáy +1 THÁNG
        val fab = FrameLayout(this).apply {
            val size = (resources.displayMetrics.density * 52).toInt()
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#6E1B22"))
                setStroke(4, Color.parseColor("#E3BC67"))
            }
            elevation = 10f
        }
        val fabIcon = ImageView(this).apply {
            setImageResource(R.drawable.phoenix_icon)
            scaleType = ImageView.ScaleType.CENTER_CROP
            setPadding(6, 6, 6, 6)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            outlineProvider = object : ViewOutlineProvider() {
                override fun getOutline(view: View, outline: Outline) {
                    outline.setOval(
                        view.paddingLeft,
                        view.paddingTop,
                        view.width - view.paddingRight,
                        view.height - view.paddingBottom
                    )
                }
            }
            clipToOutline = true
        }
        val dot = View(this).apply {
            val d = (resources.displayMetrics.density * 11).toInt()
            layoutParams = FrameLayout.LayoutParams(d, d, Gravity.TOP or Gravity.END).apply {
                topMargin = 4; rightMargin = 4
            }
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#E3BC67"))
                setStroke(2, Color.parseColor("#1A1011"))
            }
        }
        fab.addView(fabIcon)
        fab.addView(dot)
        fabView = fab
        fabDot = dot

        // Bảng điều khiển cổ phong đỏ son - vàng kim khi mở
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = roundedBg("#F21E1113", "#E3BC67", 36f, 3)
            setPadding(24, 18, 24, 20)
            val w = (resources.displayMetrics.widthPixels * 0.70f).toInt().coerceIn(520, 740)
            layoutParams = LinearLayout.LayoutParams(w, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(4, 2, 4, 10)
        }
        val miniLogo = ImageView(this).apply {
            setImageResource(R.drawable.phoenix_icon)
            val s = (resources.displayMetrics.density * 26).toInt()
            layoutParams = LinearLayout.LayoutParams(s, s).apply { rightMargin = 14 }
        }
        val targetTag = if (HelperPrefs.targetYear <= 0) "Tự do" else "N${HelperPrefs.targetYear}·T${HelperPrefs.targetMonth}"
        val title = TextView(this).apply {
            text = "Phượng Hoàng · v${appVersion()} ($targetTag)"
            setTextColor(Color.parseColor("#F3D388"))
            textSize = 13f
            paint.isFakeBoldText = true
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val collapseBtn = TextView(this).apply {
            text = "Thu gọn"
            textSize = 11f
            setTextColor(Color.parseColor("#E3BC67"))
            background = roundedBg("#3A2022", "#9A7A3A", 14f, 1)
            setPadding(16, 6, 16, 6)
            setOnClickListener {
                collapsed = true
                expandedPanel?.visibility = View.GONE
                fabView?.visibility = View.VISIBLE
            }
        }
        headerRow.addView(miniLogo)
        headerRow.addView(title)
        headerRow.addView(collapseBtn)

        statusText = TextView(this).apply {
            text = if (GameAccessibilityService.instance != null) "Sẵn sàng · Lọc nút thật + vùng đáy." else "⚠ Chưa bật quyền Trợ năng!"
            setTextColor(Color.parseColor("#E8D9C3"))
            textSize = 11.5f
            background = roundedBg("#2B181A", "#5C3C2A", 18f, 1)
            setPadding(18, 12, 18, 12)
        }

        toggleBtn = styledBtn("▶ Chạy Auto", "#C9973E", "#24130F", "#F3D388", 12).apply {
            paint.isFakeBoldText = true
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

        val paintBtn = styledBtn("🖌 Vẽ tranh ngay (10/10 đề)", "#1E3A5F", "#E6F0FF", "#60A5FA", 10).apply {
            setOnClickListener {
                val svc = GameAccessibilityService.instance
                if (svc == null) statusText?.text = "⚠ Chưa bật Dịch vụ Trợ năng!"
                else svc.triggerAutoPaintNow()
            }
        }

        pinBtn = styledBtn(pinLabel(), "#3B2418", "#F3D388", "#C9973E", 10).apply {
            setOnClickListener { showMonthPinOverlay() }
        }

        giveUpBtn = styledBtn("💀 Buông xuôi (% thấp)", "#6E1B22", "#FFE4E6", "#F87171", 10).apply {
            paint.isFakeBoldText = true
            setOnClickListener {
                HelperPrefs.giveUpMode = !HelperPrefs.giveUpMode
                HelperPrefs.save(this@OverlayService)
                if (HelperPrefs.giveUpMode) GameAccessibilityService.instance?.startAuto()
                refreshButtons()
            }
        }

        val closeBtn = styledBtn("✕ Ẩn nút nổi", "#00000000", "#C8B8A2", "#4A2E30", 10).apply {
            setOnClickListener {
                GameAccessibilityService.instance?.stopAuto("Đã ẩn nút nổi.")
                stopSelf()
            }
        }

        panel.addView(headerRow)
        panel.addView(statusText)
        panel.addView(toggleBtn)
        panel.addView(paintBtn)
        panel.addView(pinBtn)
        panel.addView(giveUpBtn)
        panel.addView(closeBtn)

        // Kéo thả FAB & chạm để mở panel
        attachDrag(fab, container, params) {
            collapsed = false
            fab.visibility = View.GONE
            panel.visibility = View.VISIBLE
            refreshButtons()
        }
        attachDrag(headerRow, container, params, null)

        container.addView(fab)
        container.addView(panel)

        expandedPanel = panel
        rootView = container
        wm.addView(container, params)
        refreshButtons()
    }

    private fun attachDrag(
        handle: View,
        container: View,
        params: WindowManager.LayoutParams,
        onTap: (() -> Unit)?
    ) {
        var initX = 0; var initY = 0; var touchX = 0f; var touchY = 0f; var moved = false
        handle.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = params.x; initY = params.y
                    touchX = ev.rawX; touchY = ev.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (touchX - ev.rawX).toInt()
                    val dy = (ev.rawY - touchY).toInt()
                    if (Math.abs(dx) > 10 || Math.abs(dy) > 10) moved = true
                    params.x = initX + dx
                    params.y = initY + dy
                    wm.updateViewLayout(container, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) onTap?.invoke()
                    true
                }
                else -> false
            }
        }
    }

    private fun pinLabel(): String =
        if (HelperPrefs.hasMonthPin())
            "📍 Đã ghim +1 THÁNG (${HelperPrefs.monthPinX.toInt()}, ${HelperPrefs.monthPinY.toInt()})"
        else
            "📍 Ghim tâm nút +1 THÁNG (dự phòng)"

    private fun showMonthPinOverlay() {
        if (pinOverlay != null) return
        val dm = resources.displayMetrics
        val pinParams = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = (if (HelperPrefs.hasMonthPin()) HelperPrefs.monthPinX.toInt() else dm.widthPixels / 2) - 90
            y = (if (HelperPrefs.hasMonthPin()) HelperPrefs.monthPinY.toInt() else (dm.heightPixels * 0.88f).toInt()) - 90
        }

        val wrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
        }

        val targetSize = (dm.density * 50).toInt()
        val target = TextView(this).apply {
            text = "⊕"
            textSize = 26f
            gravity = Gravity.CENTER
            setTextColor(Color.parseColor("#FFE082"))
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#88B91C1C"))
                setStroke(4, Color.parseColor("#FFE082"))
            }
            layoutParams = LinearLayout.LayoutParams(targetSize, targetSize)
        }

        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = roundedBg("#E61A1011", "#E3BC67", 18f, 2)
            setPadding(12, 8, 12, 8)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 8 }
        }

        val saveBtn = Button(this).apply {
            text = "Lưu"
            isAllCaps = false
            textSize = 11.5f
            setTextColor(Color.parseColor("#24130F"))
            background = roundedBg("#E3BC67", null, 14f, 0)
            setPadding(22, 6, 22, 6)
            setOnClickListener {
                val loc = IntArray(2)
                target.getLocationOnScreen(loc)
                HelperPrefs.monthPinX = loc[0] + target.width / 2f
                HelperPrefs.monthPinY = loc[1] + target.height / 2f
                HelperPrefs.save(this@OverlayService)
                Toast.makeText(this@OverlayService, "Đã ghim tọa độ +1 THÁNG!", Toast.LENGTH_SHORT).show()
                removePinOverlay()
                refreshButtons()
            }
        }
        val cancelBtn = Button(this).apply {
            text = "Xóa"
            isAllCaps = false
            textSize = 11.5f
            setTextColor(Color.parseColor("#FBF3E4"))
            background = roundedBg("#5C1F24", null, 14f, 0)
            setPadding(20, 6, 20, 6)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = 8 }
            setOnClickListener {
                HelperPrefs.monthPinX = -1f
                HelperPrefs.monthPinY = -1f
                HelperPrefs.save(this@OverlayService)
                removePinOverlay()
                refreshButtons()
            }
        }

        var initX = 0; var initY = 0; var tx = 0f; var ty = 0f
        target.setOnTouchListener { _, ev ->
            when (ev.action) {
                MotionEvent.ACTION_DOWN -> {
                    initX = pinParams.x; initY = pinParams.y
                    tx = ev.rawX; ty = ev.rawY
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    pinParams.x = initX + (ev.rawX - tx).toInt()
                    pinParams.y = initY + (ev.rawY - ty).toInt()
                    wm.updateViewLayout(wrap, pinParams)
                    true
                }
                else -> false
            }
        }

        bar.addView(saveBtn)
        bar.addView(cancelBtn)
        wrap.addView(target)
        wrap.addView(bar)
        pinOverlay = wrap
        wm.addView(wrap, pinParams)
        Toast.makeText(this, "Kéo tâm ⊕ vào nút +1 THÁNG rồi bấm Lưu", Toast.LENGTH_LONG).show()
    }

    private fun removePinOverlay() {
        pinOverlay?.let { wm.removeView(it) }
        pinOverlay = null
    }

    private fun refreshButtons() {
        val running = GameAccessibilityService.isRunning
        (fabDot?.background as? GradientDrawable)?.setColor(
            Color.parseColor(if (running) "#4ADE80" else "#E3BC67")
        )
        toggleBtn?.text = if (running) "⏸ Tạm dừng" else "▶ Chạy Auto"
        toggleBtn?.background = roundedBg(
            if (running) "#B91C1C" else "#C9973E",
            if (running) "#FCA5A5" else "#F3D388",
            22f, 2
        )
        toggleBtn?.setTextColor(Color.parseColor(if (running) "#FFFFFF" else "#24130F"))

        giveUpBtn?.text = if (HelperPrefs.giveUpMode) "💀 ĐANG BUÔNG XUÔI (bấm để tắt)" else "💀 Buông xuôi (% thấp)"
        giveUpBtn?.background = roundedBg(
            if (HelperPrefs.giveUpMode) "#DC2626" else "#6E1B22",
            "#F87171", 22f, 2
        )
        pinBtn?.text = pinLabel()
    }

    override fun onDestroy() {
        GameAccessibilityService.onStatusUpdate = null
        removePinOverlay()
        rootView?.let { wm.removeView(it) }
        rootView = null
        super.onDestroy()
    }
}
