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

    companion object {
        var onShowTapMarker: ((Float, Float) -> Unit)? = null
    }

    private lateinit var wm: WindowManager
    private var rootView: LinearLayout? = null
    private var fabView: FrameLayout? = null
    private var fabBar: LinearLayout? = null
    private var fabDot: View? = null
    private var quickRunBtn: TextView? = null
    private var quickPaintBtn: TextView? = null
    private var quickDumpBtn: TextView? = null
    private var tapMarkerView: View? = null
    private val markerHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var hideMarkerRunnable: Runnable? = null
    private var expandedPanel: LinearLayout? = null
    private var titleView: TextView? = null
    private var statusText: TextView? = null
    private var yearLabel: TextView? = null
    private var monthLabel: TextView? = null
    private var freeModeBtn: TextView? = null
    private var chip7Btn: Button? = null
    private var chipFastBtn: Button? = null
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
        onShowTapMarker = { x, y ->
            markerHandler.post { showTapMarker(x, y) }
        }
    }

    private fun overlayType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE

    private fun dp(v: Int): Int = (resources.displayMetrics.density * v).toInt()

    private fun appVersion(): String = try {
        packageManager.getPackageInfo(packageName, 0).versionName ?: "2.11.0"
    } catch (_: Exception) {
        "2.11.0"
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

    private fun styledBtn(text: String, fill: String, textColor: String = "#FBF3E4", stroke: String? = null, topMargin: Int = 6): Button =
        Button(this).apply {
            this.text = text
            isAllCaps = false
            textSize = 11.2f
            setTextColor(Color.parseColor(textColor))
            background = roundedBg(fill, stroke, 18f, 2)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            minimumHeight = 0
            minHeight = 0
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { this.topMargin = dp(topMargin) }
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

        // Thanh nổi thu gọn: nút tròn phượng hoàng + 1 khúc lòi ra có nút Chạy & Vẽ nhanh (không cần mở bảng lớn!)
        val barWrap = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedBg("#E61E1113", "#C9973E", dp(26).toFloat(), 2)
            setPadding(dp(6), dp(3), dp(3), dp(3))
            elevation = 10f
        }

        val qRun = TextView(this).apply {
            text = "▶ Chạy"
            textSize = 11f
            paint.isFakeBoldText = true
            setTextColor(Color.parseColor("#24130F"))
            background = roundedBg("#C9973E", "#F3D388", dp(16).toFloat(), 1)
            setPadding(dp(9), dp(6), dp(9), dp(6))
            setOnClickListener {
                val svc = GameAccessibilityService.instance
                if (svc == null) {
                    Toast.makeText(this@OverlayService, "⚠ Chưa bật Dịch vụ Trợ năng!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (GameAccessibilityService.isRunning) svc.stopAuto() else svc.startAuto()
                refreshButtons()
            }
        }
        quickRunBtn = qRun

        val qPaint = TextView(this).apply {
            text = "🖌 Vẽ"
            textSize = 10.5f
            paint.isFakeBoldText = true
            setTextColor(Color.parseColor("#E6F0FF"))
            background = roundedBg("#1E3A5F", "#60A5FA", dp(16).toFloat(), 1)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = dp(4) }
            setOnClickListener {
                val svc = GameAccessibilityService.instance
                if (svc == null) {
                    Toast.makeText(this@OverlayService, "⚠ Chưa bật Dịch vụ Trợ năng!", Toast.LENGTH_SHORT).show()
                } else {
                    svc.triggerAutoPaintNow()
                }
            }
        }
        quickPaintBtn = qPaint

        val qDump = TextView(this).apply {
            text = "🔍 Quét"
            textSize = 10.5f
            paint.isFakeBoldText = true
            setTextColor(Color.parseColor("#FEF3C7"))
            background = roundedBg("#4A2F10", "#F59E0B", dp(16).toFloat(), 1)
            setPadding(dp(8), dp(6), dp(8), dp(6))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = dp(4); rightMargin = dp(5) }
            setOnClickListener {
                val svc = GameAccessibilityService.instance
                if (svc == null) {
                    Toast.makeText(this@OverlayService, "⚠ Chưa bật Dịch vụ Trợ năng!", Toast.LENGTH_SHORT).show()
                } else {
                    svc.dumpScreenNodesToClipboard()
                }
            }
        }
        quickDumpBtn = qDump

        val fab = FrameLayout(this).apply {
            val size = dp(44)
            layoutParams = LinearLayout.LayoutParams(size, size)
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#6E1B22"))
                setStroke(3, Color.parseColor("#E3BC67"))
            }
        }
        val fabIcon = ImageView(this).apply {
            setImageResource(R.drawable.phoenix_icon)
            scaleType = ImageView.ScaleType.CENTER_CROP
            setPadding(dp(2), dp(2), dp(2), dp(2))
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
            val d = dp(10)
            layoutParams = FrameLayout.LayoutParams(d, d, Gravity.TOP or Gravity.END).apply {
                topMargin = dp(1); rightMargin = dp(1)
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

        barWrap.addView(qRun)
        barWrap.addView(qPaint)
        barWrap.addView(qDump)
        barWrap.addView(fab)
        fabBar = barWrap

        // Bảng điều khiển thu gọn bên cạnh (chỉ chiếm ~54% chiều ngang để không che màn game)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            background = roundedBg("#EE1E1113", "#E3BC67", dp(18).toFloat(), 2)
            setPadding(dp(10), dp(8), dp(10), dp(9))
            val w = (resources.displayMetrics.widthPixels * 0.56f).toInt().coerceIn(dp(205), dp(250))
            layoutParams = LinearLayout.LayoutParams(w, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(2), dp(6))
        }
        val miniLogo = ImageView(this).apply {
            setImageResource(R.drawable.phoenix_icon)
            val s = dp(20)
            layoutParams = LinearLayout.LayoutParams(s, s).apply { rightMargin = dp(6) }
        }
        val title = TextView(this).apply {
            text = "v${appVersion()} (${targetTagText()})"
            setTextColor(Color.parseColor("#F3D388"))
            textSize = 11.5f
            paint.isFakeBoldText = true
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleView = title
        val collapseBtn = TextView(this).apply {
            text = "Thu gọn"
            textSize = 10f
            setTextColor(Color.parseColor("#E3BC67"))
            background = roundedBg("#3A2022", "#9A7A3A", dp(10).toFloat(), 1)
            setPadding(dp(8), dp(3), dp(8), dp(3))
            setOnClickListener {
                collapsed = true
                expandedPanel?.visibility = View.GONE
                fabBar?.visibility = View.VISIBLE
            }
        }
        headerRow.addView(miniLogo)
        headerRow.addView(title)
        headerRow.addView(collapseBtn)

        statusText = TextView(this).apply {
            text = if (GameAccessibilityService.instance != null) "Sẵn sàng." else "⚠ Chưa bật Trợ năng!"
            setTextColor(Color.parseColor("#E8D9C3"))
            textSize = 10.2f
            maxLines = 2
            background = roundedBg("#2B181A", "#5C3C2A", dp(10).toFloat(), 1)
            setPadding(dp(8), dp(5), dp(8), dp(5))
        }

        fun miniStepBtn(label: String, onClick: () -> Unit): Button = Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 13f
            paint.isFakeBoldText = true
            setTextColor(Color.parseColor("#F3D388"))
            background = roundedBg("#3A2022", "#9A7A3A", dp(10).toFloat(), 1)
            setPadding(0, dp(2), 0, dp(2))
            minimumWidth = 0
            minWidth = 0
            minimumHeight = 0
            minHeight = 0
            layoutParams = LinearLayout.LayoutParams(dp(32), dp(28))
            setOnClickListener { onClick() }
        }

        // Hàng chỉnh NĂM đích riêng + nút bật/tắt Tự do
        val yearRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        }
        val yMinus = miniStepBtn("–") { adjustTargetYear(-1) }
        val yLbl = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 11f
            paint.isFakeBoldText = true
            setTextColor(Color.parseColor("#FBF3E4"))
            background = roundedBg("#2B181A", "#8B6933", dp(10).toFloat(), 1)
            setPadding(dp(6), dp(5), dp(6), dp(5))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = dp(4); rightMargin = dp(4)
            }
        }
        yearLabel = yLbl
        val yPlus = miniStepBtn("+") { adjustTargetYear(1) }
        val freeBtn = TextView(this).apply {
            text = "Tự do"
            textSize = 9.8f
            paint.isFakeBoldText = true
            gravity = Gravity.CENTER
            setPadding(dp(6), dp(5), dp(6), dp(5))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { leftMargin = dp(4) }
            setOnClickListener {
                if (HelperPrefs.targetYear <= 0) {
                    HelperPrefs.targetYear = 1
                    HelperPrefs.targetMonth = HelperPrefs.targetMonth.coerceIn(1, 12)
                } else {
                    HelperPrefs.targetYear = 0
                }
                HelperPrefs.save(this@OverlayService)
                refreshButtons()
            }
        }
        freeModeBtn = freeBtn
        yearRow.addView(yMinus)
        yearRow.addView(yLbl)
        yearRow.addView(yPlus)
        yearRow.addView(freeBtn)

        // Hàng chỉnh THÁNG đích riêng
        val monthRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(5) }
        }
        val mMinus = miniStepBtn("–") { adjustTargetMonth(-1) }
        val mLbl = TextView(this).apply {
            gravity = Gravity.CENTER
            textSize = 11f
            paint.isFakeBoldText = true
            setTextColor(Color.parseColor("#FBF3E4"))
            background = roundedBg("#2B181A", "#8B6933", dp(10).toFloat(), 1)
            setPadding(dp(6), dp(5), dp(6), dp(5))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = dp(4); rightMargin = dp(4)
            }
        }
        monthLabel = mLbl
        val mPlus = miniStepBtn("+") { adjustTargetMonth(1) }
        monthRow.addView(mMinus)
        monthRow.addView(mLbl)
        monthRow.addView(mPlus)

        // 2 chip bật/tắt nhanh: ⚖ 7 chỉ số & ⚡ Tua T+1
        val chipRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        }
        chip7Btn = Button(this).apply {
            text = "⚖ 7 chỉ số"
            isAllCaps = false
            textSize = 10f
            paint.isFakeBoldText = true
            setPadding(dp(4), dp(5), dp(4), dp(5))
            minimumHeight = 0
            minHeight = 0
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(3)
            }
            setOnClickListener {
                HelperPrefs.balance7Stats = !HelperPrefs.balance7Stats
                HelperPrefs.save(this@OverlayService)
                refreshButtons()
            }
        }
        chipFastBtn = Button(this).apply {
            text = "⚡ T+1"
            isAllCaps = false
            textSize = 10f
            paint.isFakeBoldText = true
            setPadding(dp(4), dp(5), dp(4), dp(5))
            minimumHeight = 0
            minHeight = 0
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = dp(3)
            }
            setOnClickListener {
                HelperPrefs.fastMonthOnly = !HelperPrefs.fastMonthOnly
                HelperPrefs.save(this@OverlayService)
                refreshButtons()
            }
        }
        chipRow.addView(chip7Btn)
        chipRow.addView(chipFastBtn)

        // Hàng 2 nút chính gọn: Chạy Auto + Vẽ ngay
        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(6) }
        }
        toggleBtn = Button(this).apply {
            text = "▶ Chạy"
            isAllCaps = false
            textSize = 11f
            paint.isFakeBoldText = true
            setPadding(dp(6), dp(6), dp(6), dp(6))
            minimumHeight = 0
            minHeight = 0
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.2f).apply {
                rightMargin = dp(3)
            }
            setOnClickListener {
                val svc = GameAccessibilityService.instance
                if (svc == null) {
                    statusText?.text = "⚠ Hãy bật Dịch vụ Trợ năng!"
                    return@setOnClickListener
                }
                if (GameAccessibilityService.isRunning) svc.stopAuto() else svc.startAuto()
                refreshButtons()
            }
        }
        val paintBtn = Button(this).apply {
            text = "🖌 Vẽ ngay"
            isAllCaps = false
            textSize = 11f
            paint.isFakeBoldText = true
            setTextColor(Color.parseColor("#E6F0FF"))
            background = roundedBg("#1E3A5F", "#60A5FA", 16f, 2)
            setPadding(dp(6), dp(6), dp(6), dp(6))
            minimumHeight = 0
            minHeight = 0
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                leftMargin = dp(3)
            }
            setOnClickListener {
                val svc = GameAccessibilityService.instance
                if (svc == null) statusText?.text = "⚠ Chưa bật Trợ năng!"
                else svc.triggerAutoPaintNow()
            }
        }
        actionRow.addView(toggleBtn)
        actionRow.addView(paintBtn)

        pinBtn = styledBtn(pinLabel(), "#3B2418", "#F3D388", "#C9973E", 5).apply {
            setOnClickListener { showMonthPinOverlay() }
        }

        giveUpBtn = styledBtn("💀 Buông xuôi", "#6E1B22", "#FFE4E6", "#F87171", 5).apply {
            paint.isFakeBoldText = true
            setOnClickListener {
                HelperPrefs.giveUpMode = !HelperPrefs.giveUpMode
                HelperPrefs.save(this@OverlayService)
                if (HelperPrefs.giveUpMode) GameAccessibilityService.instance?.startAuto()
                refreshButtons()
            }
        }

        val closeBtn = styledBtn("✕ Ẩn nút nổi", "#00000000", "#C8B8A2", "#4A2E30", 5).apply {
            setOnClickListener {
                GameAccessibilityService.instance?.stopAuto("Đã ẩn nút nổi.")
                stopSelf()
            }
        }

        panel.addView(headerRow)
        panel.addView(statusText)
        panel.addView(yearRow)
        panel.addView(monthRow)
        panel.addView(chipRow)
        panel.addView(actionRow)
        panel.addView(pinBtn)
        panel.addView(giveUpBtn)
        panel.addView(closeBtn)

        // Kéo thả FAB tròn (cả thanh bar đi theo) & chạm để mở panel nhỏ gọn
        attachDrag(fab, container, params) {
            collapsed = false
            barWrap.visibility = View.GONE
            panel.visibility = View.VISIBLE
            refreshButtons()
        }
        attachDrag(headerRow, container, params, null)

        container.addView(barWrap)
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
            "📍 Ghim (${HelperPrefs.monthPinX.toInt()}, ${HelperPrefs.monthPinY.toInt()})"
        else
            "📍 Ghim tâm +1 THÁNG"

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

    private fun targetTagText(): String =
        if (HelperPrefs.targetYear <= 0) "Tự do" else "N${HelperPrefs.targetYear}·T${HelperPrefs.targetMonth}"

    private fun adjustTargetYear(delta: Int) {
        if (HelperPrefs.targetYear <= 0) {
            HelperPrefs.targetYear = 1
        } else {
            HelperPrefs.targetYear = (HelperPrefs.targetYear + delta).coerceIn(1, 50)
        }
        HelperPrefs.save(this)
        refreshButtons()
    }

    private fun adjustTargetMonth(delta: Int) {
        if (HelperPrefs.targetYear <= 0) {
            HelperPrefs.targetYear = 1
            HelperPrefs.targetMonth = 6
        } else {
            var y = HelperPrefs.targetYear
            var m = HelperPrefs.targetMonth + delta
            if (m < 1) {
                if (y > 1) {
                    y -= 1
                    m = 12
                } else {
                    m = 1
                }
            } else if (m > 12) {
                y += 1
                m = 1
            }
            HelperPrefs.targetYear = y.coerceAtMost(50)
            HelperPrefs.targetMonth = m
        }
        HelperPrefs.save(this)
        refreshButtons()
    }

    private fun refreshButtons() {
        val running = GameAccessibilityService.isRunning
        rootView?.keepScreenOn = running
        (fabDot?.background as? GradientDrawable)?.setColor(
            Color.parseColor(if (running) "#4ADE80" else "#E3BC67")
        )
        quickRunBtn?.text = if (running) "⏸ Dừng" else "▶ Chạy"
        quickRunBtn?.background = roundedBg(
            if (running) "#B91C1C" else "#C9973E",
            if (running) "#FCA5A5" else "#F3D388",
            dp(16).toFloat(), 1
        )
        quickRunBtn?.setTextColor(Color.parseColor(if (running) "#FFFFFF" else "#24130F"))

        titleView?.text = "v${appVersion()} (${targetTagText()})"

        val isFree = HelperPrefs.targetYear <= 0
        yearLabel?.text = if (isFree) "Năm: Tự do" else "Năm: ${HelperPrefs.targetYear}"
        yearLabel?.background = roundedBg(
            if (isFree) "#231A2E" else "#2B181A",
            if (isFree) "#A78BFA" else "#8B6933",
            dp(10).toFloat(), 1
        )
        yearLabel?.setTextColor(Color.parseColor(if (isFree) "#E9D5FF" else "#FBF3E4"))

        freeModeBtn?.text = if (isFree) "Bật N" else "Tự do"
        freeModeBtn?.background = roundedBg(
            if (isFree) "#4C1D95" else "#3A2022",
            if (isFree) "#C4B5FD" else "#8B6933",
            dp(10).toFloat(), 1
        )
        freeModeBtn?.setTextColor(Color.parseColor(if (isFree) "#F5F3FF" else "#E3BC67"))

        monthLabel?.text = "Tháng: ${HelperPrefs.targetMonth}"
        monthLabel?.background = roundedBg(
            "#2B181A",
            if (isFree) "#5C3C2A" else "#8B6933",
            dp(10).toFloat(), 1
        )
        monthLabel?.setTextColor(Color.parseColor(if (isFree) "#9E8D7B" else "#FBF3E4"))

        val bal7 = HelperPrefs.balance7Stats
        chip7Btn?.text = if (bal7) "⚖ 7 chỉ số" else "⚖ 4 chỉ số"
        chip7Btn?.background = roundedBg(
            if (bal7) "#1B4332" else "#2B181A",
            if (bal7) "#4ADE80" else "#5C3C2A",
            16f, 2
        )
        chip7Btn?.setTextColor(Color.parseColor(if (bal7) "#DCFCE7" else "#B8A690"))

        val fast = HelperPrefs.fastMonthOnly
        chipFastBtn?.text = if (fast) "⚡ T+1: BẬT" else "⚡ T+1: Tắt"
        chipFastBtn?.background = roundedBg(
            if (fast) "#5A3F16" else "#2B181A",
            if (fast) "#F3D388" else "#5C3C2A",
            16f, 2
        )
        chipFastBtn?.setTextColor(Color.parseColor(if (fast) "#FEF3C7" else "#B8A690"))

        toggleBtn?.text = if (running) "⏸ Dừng" else "▶ Chạy"
        toggleBtn?.background = roundedBg(
            if (running) "#B91C1C" else "#C9973E",
            if (running) "#FCA5A5" else "#F3D388",
            16f, 2
        )
        toggleBtn?.setTextColor(Color.parseColor(if (running) "#FFFFFF" else "#24130F"))

        giveUpBtn?.text = if (HelperPrefs.giveUpMode) "💀 Tắt Buông xuôi" else "💀 Buông xuôi (% thấp)"
        giveUpBtn?.background = roundedBg(
            if (HelperPrefs.giveUpMode) "#DC2626" else "#6E1B22",
            "#F87171", 18f, 2
        )
        pinBtn?.text = pinLabel()
    }

    private fun showTapMarker(x: Float, y: Float) {
        try {
            val size = dp(26)
            val half = size / 2
            val mp = WindowManager.LayoutParams(
                size,
                size,
                overlayType(),
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.START
                this.x = (x - half).toInt()
                this.y = (y - half).toInt()
            }
            val existing = tapMarkerView
            if (existing != null) {
                wm.updateViewLayout(existing, mp)
                existing.visibility = View.VISIBLE
            } else {
                val dot = View(this).apply {
                    background = GradientDrawable().apply {
                        shape = GradientDrawable.OVAL
                        setColor(Color.parseColor("#44EF4444"))
                        setStroke(dp(3), Color.parseColor("#FFE082"))
                    }
                }
                tapMarkerView = dot
                wm.addView(dot, mp)
            }
            hideMarkerRunnable?.let { markerHandler.removeCallbacks(it) }
            val r = Runnable {
                tapMarkerView?.visibility = View.GONE
            }
            hideMarkerRunnable = r
            markerHandler.postDelayed(r, 420L)
        } catch (_: Exception) {}
    }

    override fun onDestroy() {
        GameAccessibilityService.onStatusUpdate = null
        onShowTapMarker = null
        hideMarkerRunnable?.let { markerHandler.removeCallbacks(it) }
        tapMarkerView?.let { try { wm.removeView(it) } catch (_: Exception) {} }
        tapMarkerView = null
        removePinOverlay()
        rootView?.let { wm.removeView(it) }
        rootView = null
        super.onDestroy()
    }
}
