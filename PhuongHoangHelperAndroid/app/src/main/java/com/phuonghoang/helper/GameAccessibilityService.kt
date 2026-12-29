package com.phuonghoang.helper

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Rect
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class GameAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: GameAccessibilityService? = null

        @Volatile
        var isRunning: Boolean = false

        var onStatusUpdate: ((String) -> Unit)? = null
    }

    private val handler = Handler(Looper.getMainLooper())
    private var paintingInProgress = false
    private val triedRobes = mutableSetOf<String>()
    private val triedHairs = mutableSetOf<String>()
    private var dressMode: String = "pick_robe" // pick_robe, rewind_robe, rewind_hair, scan_hair
    private var dressRobeCount: Int = 0
    private var dressPageSteps: Int = 0
    private var lastTotalMonthSeen: Int = -1
    private var monthClicksInRow: Int = 0
    private var activityClicksSinceMonth: Int = 0
    private var lastStepSignature: String = ""
    private var stuckHits: Int = 0
    private var fishingLoopActive: Boolean = false
    private var lastFishTapMs: Long = 0L
    private var fishReelX: Float = -1f
    private var fishReelY: Float = -1f

    private fun resetDressState() {
        triedRobes.clear()
        triedHairs.clear()
        dressMode = "pick_robe"
        dressRobeCount = 0
        dressPageSteps = 0
    }

    private data class StatMap(val key: String, val label: String, val actLabel: String)

    private val coreStats = listOf(
        StatMap("beauty", "dung mạo", "Lễ nghi"),
        StatMap("intelligence", "trí tuệ", "Đọc sách"),
        StatMap("art", "tài nghệ", "Tài nghệ"),
        StatMap("speech", "hoạt ngôn", "Đối đáp"),
    )

    private val extraStats = listOf(
        StatMap("merit", "công trạng", "Nhận việc"),
        StatMap("reputation", "uy danh", "Lập danh"),
        StatMap("favor", "ân điển", "Dâng công"),
    )

    private val fishRunnable = object : Runnable {
        override fun run() {
            if (!isRunning || !fishingLoopActive || !HelperPrefs.autoFish) {
                fishingLoopActive = false
                return
            }
            try {
                val root = rootInActiveWindow
                if (root != null) {
                    val nodes = collectNodes(root)
                    if (!tryAutoFishTick(nodes)) {
                        fishingLoopActive = false
                        handler.postDelayed(loopRunnable, 220L)
                        return
                    }
                }
            } catch (_: Exception) {
            }
            if (isRunning && fishingLoopActive) {
                handler.postDelayed(this, 36L)
            }
        }
    }

    private fun stopFishLoop() {
        fishingLoopActive = false
        handler.removeCallbacks(fishRunnable)
    }

    private val loopRunnable = object : Runnable {
        override fun run() {
            if (!isRunning || fishingLoopActive) return
            try {
                step()
            } catch (e: Exception) {
                emit("Lỗi tạm thời: ${e.message}")
            }
            if (isRunning && !fishingLoopActive) {
                handler.postDelayed(this, HelperPrefs.delayMs.coerceAtLeast(250L))
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        HelperPrefs.load(this)
        instance = this
        emit("Đã kết nối Trợ năng (v2.3).")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Vòng lặp chính chạy theo timer để ổn định
    }

    override fun onInterrupt() {
        stopAuto("Dịch vụ bị gián đoạn.")
    }

    override fun onDestroy() {
        stopAuto("Đã tắt Dịch vụ.")
        handler.removeCallbacksAndMessages(null)
        instance = null
        super.onDestroy()
    }

    fun startAuto() {
        HelperPrefs.load(this)
        isRunning = true
        stopFishLoop()
        resetDressState()
        lastTotalMonthSeen = -1
        monthClicksInRow = 0
        activityClicksSinceMonth = 0
        lastStepSignature = ""
        stuckHits = 0
        emit(if (HelperPrefs.giveUpMode) "💀 Đang Buông xuôi..." else "▶ Đang chạy Auto v2.3...")
        handler.removeCallbacks(loopRunnable)
        handler.post(loopRunnable)
    }

    fun stopAuto(reason: String = "⏸ Đã tạm dừng.") {
        isRunning = false
        stopFishLoop()
        handler.removeCallbacks(loopRunnable)
        emit(reason)
    }

    private fun emit(msg: String) {
        onStatusUpdate?.invoke(msg)
    }

    private fun postAlertNotification(msg: String) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val chId = "ph_alert_channel"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(chId, "Báo sự kiện Phượng Hoàng", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Réo báo Du hồ, Thị tẩm, Yêu phi, Bạch nguyệt quang và sự kiện quan trọng."
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 320, 140, 320, 140, 460)
                }
                nm.createNotificationChannel(ch)
            }
            val launchIntent = packageManager.getLaunchIntentForPackage(HelperPrefs.targetPackage)
                ?: packageManager.getLaunchIntentForPackage(packageName)
            val pi = if (launchIntent != null) {
                val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
                PendingIntent.getActivity(this, 202, launchIntent, flags)
            } else null
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, chId)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }
            builder.setContentTitle("🔔 Phượng Hoàng Trợ Lý — Sự kiện!")
                .setContentText(msg)
                .setStyle(Notification.BigTextStyle().bigText(msg))
                .setSmallIcon(R.mipmap.ic_launcher)
                .setAutoCancel(true)
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                @Suppress("DEPRECATION")
                builder.setPriority(Notification.PRIORITY_HIGH)
            }
            if (pi != null) builder.setContentIntent(pi)
            nm.notify(202, builder.build())
        } catch (_: Exception) {}
    }

    private fun alertUser(msg: String, loud: Boolean = true) {
        stopAuto(msg)
        postAlertNotification(msg)
        if (HelperPrefs.soundAlert) {
            val repeats = if (loud) 4 else 2
            val gapMs = if (loud) 460L else 380L
            for (i in 0 until repeats) {
                handler.postDelayed({
                    try {
                        val stream = if (loud) AudioManager.STREAM_ALARM else AudioManager.STREAM_NOTIFICATION
                        val tone = try {
                            ToneGenerator(stream, 100)
                        } catch (_: Exception) {
                            ToneGenerator(AudioManager.STREAM_NOTIFICATION, 95)
                        }
                        val type = if (i % 2 == 0) ToneGenerator.TONE_PROP_BEEP2 else ToneGenerator.TONE_SUP_CONFIRM
                        tone.startTone(type, 300)
                        handler.postDelayed({ tone.release() }, 360)
                    } catch (_: Exception) {}
                }, i * gapMs)
            }
        }
        try {
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            val pattern = if (loud) longArrayOf(0, 320, 140, 320, 140, 480) else longArrayOf(0, 260)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createWaveform(pattern, -1))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(pattern, -1)
            }
        } catch (_: Exception) {}
    }

    private fun collectNodes(root: AccessibilityNodeInfo?): List<AccessibilityNodeInfo> {
        if (root == null) return emptyList()
        val list = mutableListOf<AccessibilityNodeInfo>()
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        while (stack.isNotEmpty() && list.size < 600) {
            val node = stack.removeFirst()
            list.add(node)
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { stack.addLast(it) }
            }
        }
        return list
    }

    private fun nodeText(n: AccessibilityNodeInfo): String {
        val t = n.text?.toString()?.trim().orEmpty()
        val d = n.contentDescription?.toString()?.trim().orEmpty()
        return if (t.isNotEmpty()) t else d
    }

    private fun combinedText(n: AccessibilityNodeInfo): String {
        val t = n.text?.toString()?.trim().orEmpty()
        val d = n.contentDescription?.toString()?.trim().orEmpty()
        return "$t $d".trim()
    }

    private fun subtreeText(n: AccessibilityNodeInfo, maxDepth: Int = 5): String {
        val parts = mutableListOf<String>()
        val stack = ArrayDeque<Pair<AccessibilityNodeInfo, Int>>()
        stack.add(Pair(n, 0))
        var seen = 0
        while (stack.isNotEmpty() && seen < 32) {
            val (cur, depth) = stack.removeFirst()
            seen++
            val t = nodeText(cur)
            if (t.isNotEmpty() && parts.lastOrNull() != t) parts.add(t)
            if (depth < maxDepth) {
                for (i in 0 until cur.childCount) {
                    cur.getChild(i)?.let { stack.addLast(Pair(it, depth + 1)) }
                }
            }
        }
        return parts.joinToString(" ").replace(Regex("\\s+"), " ").trim()
    }

    private fun boundsOf(n: AccessibilityNodeInfo): Rect {
        val r = Rect()
        n.getBoundsInScreen(r)
        return r
    }

    private fun screenHeight(): Int = resources.displayMetrics.heightPixels.coerceAtLeast(1)
    private fun screenWidth(): Int = resources.displayMetrics.widthPixels.coerceAtLeast(1)

    /**
     * Chỉ coi là nút bấm thật nếu bản thân node hoặc cha gần nhất (tối đa 4 cấp) là clickable hoặc class Button.
     * Loại bỏ hoàn toàn nhãn chỉ số và số điểm tĩnh ở phía trên màn hình.
     */
    private fun findClickableAncestor(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (n.isClickable && n.isEnabled) return n
        val cls = n.className?.toString().orEmpty()
        if (cls.contains("Button", ignoreCase = true) && n.isEnabled) return n
        var cur = n.parent
        var depth = 0
        while (cur != null && depth < 4) {
            if (cur.isClickable && cur.isEnabled) return cur
            val pCls = cur.className?.toString().orEmpty()
            if (pCls.contains("Button", ignoreCase = true) && cur.isEnabled) return cur
            cur = cur.parent
            depth++
        }
        return null
    }

    private fun clickButton(n: AccessibilityNodeInfo?, forceGesture: Boolean = false): Boolean {
        if (n == null || !n.isEnabled) return false
        val target = findClickableAncestor(n) ?: n
        val r = boundsOf(target)
        if (!forceGesture && target.isClickable && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return true
        }
        if (r.width() > 0 && r.height() > 0) {
            return tapPoint(r.exactCenterX(), r.exactCenterY())
        }
        return false
    }

    private fun tapPoint(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 55)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    /**
     * Tìm nút bấm thật (bỏ qua text tĩnh), giới hạn vùng dọc từ minYRatio đến maxYRatio
     * và tùy chọn giới hạn vùng ngang từ minXRatio đến maxXRatio.
     */
    private fun findButtonByText(
        nodes: List<AccessibilityNodeInfo>,
        vararg needles: String,
        exact: Boolean = false,
        minYRatio: Float = 0f,
        maxYRatio: Float = 1f,
        minXRatio: Float = 0f,
        maxXRatio: Float = 1f,
        preferBottom: Boolean = false
    ): AccessibilityNodeInfo? {
        val h = screenHeight()
        val w = screenWidth()
        val matches = mutableListOf<Pair<AccessibilityNodeInfo, Int>>()
        for (n in nodes) {
            if (!n.isEnabled) continue
            val clickable = findClickableAncestor(n) ?: continue
            val r = boundsOf(clickable)
            if (r.width() <= 0 || r.height() <= 0) continue
            val cx = r.exactCenterX()
            val cy = r.exactCenterY()
            if (cy < h * minYRatio || cy > h * maxYRatio) continue
            if (cx < w * minXRatio || cx > w * maxXRatio) continue
            if (r.height() > h * 0.42f) continue

            val txt = nodeText(n).lowercase()
            val full = combinedText(n).lowercase()
            if (txt.isEmpty() && full.isEmpty()) continue

            val matched = needles.any { raw ->
                val k = raw.lowercase()
                if (exact) txt == k else (txt.contains(k) || full.contains(k))
            }
            if (matched) matches.add(Pair(clickable, r.centerY()))
        }
        if (matches.isEmpty()) return null
        return if (preferBottom) matches.maxByOrNull { it.second }?.first else matches.first().first
    }

    /**
     * Tìm riêng nút hoạt động rèn 7 chỉ số và Y quan ở khu dưới màn hình (40% đến 84%),
     * tách khỏi vùng thanh đáy +1 THÁNG để không bấm nhầm.
     */
    private fun findActivityButton(nodes: List<AccessibilityNodeInfo>, actLabel: String): AccessibilityNodeInfo? {
        val h = screenHeight()
        val kl = actLabel.lowercase()
        val candidates = mutableListOf<Triple<AccessibilityNodeInfo, Int, Int>>()

        for (n in nodes) {
            if (!n.isEnabled) continue
            val clickable = findClickableAncestor(n) ?: continue
            val r = boundsOf(clickable)
            if (r.width() <= 0 || r.height() <= 0) continue
            val cy = r.exactCenterY()
            if (cy < h * 0.40f || cy > h * 0.84f) continue
            if (r.height() > h * 0.25f) continue

            val txt = nodeText(n).lowercase()
            val desc = n.contentDescription?.toString()?.lowercase().orEmpty()
            val cDesc = clickable.contentDescription?.toString()?.lowercase().orEmpty()
            val full = "$txt $desc $cDesc"

            if (!full.contains(kl)) continue
            val looksLikeStatRail = Regex("\\b\\d{1,3}\\b").containsMatchIn(txt) && !full.contains("thể lực")
            if (looksLikeStatRail) continue

            var score = 0
            if (full.contains("thể lực")) score += 100
            if (txt == kl) score += 40
            if (clickable.className?.toString()?.contains("Button", ignoreCase = true) == true) score += 20
            if (cy > h * 0.55f) score += 15
            candidates.add(Triple(clickable, score, r.centerY()))
        }

        return candidates.maxWithOrNull(compareBy<Triple<AccessibilityNodeInfo, Int, Int>> { it.second }.thenBy { it.third })?.first
    }

    /**
     * Đọc thể lực hiện tại từ "X trên 5 thể lực" hoặc "X/5".
     */
    private fun readStamina(nodes: List<AccessibilityNodeInfo>): Int? {
        for (n in nodes) {
            val full = combinedText(n).lowercase()
            if (!full.contains("thể lực") && !full.contains("/5") && !full.contains("trên 5")) continue
            val m1 = Regex("(\\d+)\\s*trên\\s*5").find(full)
            if (m1 != null) return m1.groupValues[1].toIntOrNull()
            val m2 = Regex("(\\d+)\\s*/\\s*5").find(full)
            if (m2 != null) return m2.groupValues[1].toIntOrNull()
        }
        return null
    }

    /**
     * Tìm riêng nút +1 THÁNG ở thanh đáy chính giữa (không overlap với vùng nút rèn).
     */
    private fun findMonthButton(nodes: List<AccessibilityNodeInfo>): AccessibilityNodeInfo? {
        val byExact = findButtonByText(
            nodes,
            "qua một tháng", "+1 tháng", "+1",
            exact = false,
            minYRatio = 0.80f,
            maxYRatio = 1.0f,
            preferBottom = true
        )
        if (byExact != null) return byExact

        val byCenteredMonth = findButtonByText(
            nodes,
            "tháng",
            exact = false,
            minYRatio = 0.85f,
            maxYRatio = 1.0f,
            minXRatio = 0.33f,
            maxXRatio = 0.67f,
            preferBottom = true
        )
        if (byCenteredMonth != null) return byCenteredMonth

        val h = screenHeight()
        val w = screenWidth()
        val centerCandidates = nodes.mapNotNull { n ->
            if (!n.isEnabled) return@mapNotNull null
            val clickable = findClickableAncestor(n) ?: return@mapNotNull null
            val r = boundsOf(clickable)
            if (r.width() <= 0 || r.height() <= 0) return@mapNotNull null
            val cx = r.exactCenterX()
            val cy = r.exactCenterY()
            val isBottomCenter = cx in (w * 0.36f)..(w * 0.64f) &&
                cy >= h * 0.80f &&
                r.width() <= w * 0.32f &&
                r.height() <= h * 0.16f
            if (isBottomCenter) Pair(clickable, r.centerY()) else null
        }
        return centerCandidates.maxByOrNull { it.second }?.first
    }

    private fun clickNextMonth(nodes: List<AccessibilityNodeInfo>, reason: String): Boolean {
        monthClicksInRow++
        if (monthClicksInRow >= 8) {
            monthClicksInRow = 0
            alertUser("⚠ Đã bấm +1 THÁNG 8 lần nhưng chưa qua tháng — hãy kiểm tra xem có bảng chờ hoặc lệch vị trí (dùng tâm ghim).")
            return false
        }
        val useGesture = (monthClicksInRow >= 2)
        if (HelperPrefs.hasMonthPin() && useGesture) {
            tapPoint(HelperPrefs.monthPinX, HelperPrefs.monthPinY)
            emit("$reason (tâm ghim #$monthClicksInRow)")
            return true
        }
        val monthBtn = findMonthButton(nodes)
        if (monthBtn != null && clickButton(monthBtn, forceGesture = useGesture)) {
            emit(if (useGesture) "$reason (chạm thật #$monthClicksInRow)" else reason)
            return true
        }
        if (HelperPrefs.hasMonthPin()) {
            tapPoint(HelperPrefs.monthPinX, HelperPrefs.monthPinY)
            emit("$reason (tâm ghim #$monthClicksInRow)")
            return true
        }
        val dm = resources.displayMetrics
        tapPoint(dm.widthPixels * 0.50f, dm.heightPixels * 0.915f)
        emit("$reason (đáy giữa #$monthClicksInRow)")
        return true
    }

    /**
     * Đọc giá trị chỉ số ở 2 cột trên màn hình (chiều rộng nhỏ hơn 35% màn hình, y nhỏ hơn 62%)
     * để tránh đọc nhầm các dòng nhật ký kiểu "Sức khỏe -4".
     */
    private fun findStatValue(nodes: List<AccessibilityNodeInfo>, statLabel: String): Int? {
        val h = screenHeight()
        val w = screenWidth()
        val numRegex = Regex("\\b(\\d{1,3})\\b")
        for (i in nodes.indices) {
            val n = nodes[i]
            val r = boundsOf(n)
            if (r.exactCenterY() > h * 0.62f) continue
            if (r.width() > w * 0.35f) continue
            val low = nodeText(n).lowercase().trim()
            if (low.contains("thể lực") || low.contains("+") || low.contains("−") || low.contains("-")) continue
            if (low.length > statLabel.length + 8) continue
            if (low == statLabel || low.startsWith(statLabel)) {
                val direct = numRegex.find(low)?.groupValues?.get(1)?.toIntOrNull()
                if (direct != null) return direct
                for (j in (i + 1)..minOf(i + 2, nodes.lastIndex)) {
                    val siblingText = nodeText(nodes[j]).trim()
                    if (Regex("^\\d{1,3}$").matches(siblingText)) {
                        return siblingText.toIntOrNull()
                    }
                }
            }
        }
        return null
    }

    private fun readYearMonth(nodes: List<AccessibilityNodeInfo>): Pair<Int, Int>? {
        val h = screenHeight()
        val topText = nodes
            .filter { boundsOf(it).exactCenterY() < h * 0.40f }
            .joinToString(" ") { nodeText(it) }
        val y = Regex("Năm\\s*(\\d+)", RegexOption.IGNORE_CASE).find(topText)?.groupValues?.get(1)?.toIntOrNull() ?: 1
        val m = Regex("Tháng\\s*(\\d+)", RegexOption.IGNORE_CASE).find(topText)?.groupValues?.get(1)?.toIntOrNull() ?: return null
        return Pair(y, m)
    }

    private fun readSubjectIndex(nodes: List<AccessibilityNodeInfo>): Int? {
        val all = nodes.joinToString(" ") { nodeText(it) }
        val m = Regex("Đề\\s*(\\d+)\\s*/\\s*10", RegexOption.IGNORE_CASE).find(all) ?: return null
        val idx = m.groupValues[1].toIntOrNull()?.minus(1) ?: return null
        return if (idx in PaintingPaths.SUBJECTS.indices) idx else null
    }

    fun triggerAutoPaintNow(): Boolean {
        val root = rootInActiveWindow ?: return false
        val nodes = collectNodes(root)
        val subject = readSubjectIndex(nodes) ?: run {
            emit("Chưa thấy đề vẽ tranh (Đề X/10) trên màn hình.")
            return false
        }
        // Chọn lại công cụ Bút nếu đang có nút Bút
        findButtonByText(nodes, "Bút", exact = true, minYRatio = 0.50f)?.let {
            clickButton(it)
        }
        val drawNode = nodes.firstOrNull {
            nodeText(it).lowercase().contains("vùng vẽ") || it.viewIdResourceName == "drawing"
        }
        val rect = if (drawNode != null) {
            Rect().also { drawNode.getBoundsInScreen(it) }.let { RectF(it) }
        } else {
            val dm = resources.displayMetrics
            val side = dm.widthPixels * 0.82f
            val left = (dm.widthPixels - side) / 2f
            val top = dm.heightPixels * 0.34f
            RectF(left, top, left + side, top + side)
        }
        handler.postDelayed({ drawSequential(subject, rect, submitAfter = true) }, 140)
        return true
    }

    private fun drawSequential(subject: Int, rect: RectF, submitAfter: Boolean) {
        if (paintingInProgress) return
        val paths = PaintingPaths.buildStrokePaths(subject, rect).filter {
            PathMeasure(it, false).length > 1f
        }
        if (paths.isEmpty()) return
        paintingInProgress = true
        emit("🖌 Đang vẽ Đề ${subject + 1}/10 (${paths.size} nét)...")

        fun sendNext(idx: Int) {
            if (idx >= paths.size) {
                paintingInProgress = false
                emit("🖌 Vẽ xong Đề ${subject + 1}/10!")
                if (submitAfter) {
                    handler.postDelayed({
                        val submit = findButtonByText(collectNodes(rootInActiveWindow), "Nộp tranh", "Thêu xong", minYRatio = 0.55f)
                        if (submit != null) clickButton(submit)
                    }, 350)
                }
                return
            }
            val pLen = PathMeasure(paths[idx], false).length
            val durationMs = (pLen * 0.45f).toLong().coerceIn(90L, 280L)
            val stroke = GestureDescription.StrokeDescription(paths[idx], 0, durationMs)
            val ok = dispatchGesture(
                GestureDescription.Builder().addStroke(stroke).build(),
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        handler.postDelayed({ sendNext(idx + 1) }, 50)
                    }
                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        paintingInProgress = false
                        emit("Vẽ tranh bị hủy giữa chừng.")
                    }
                },
                handler
            )
            if (!ok) {
                paintingInProgress = false
                emit("Không gửi được nét vẽ (kiểm tra quyền Trợ năng).")
            }
        }
        sendNext(0)
    }

    /**
     * AI Caro 11x11 dùng cây AccessibilityNodeInfo dựa trên nhãn "Hàng X, cột Y".
     */
    private fun tryPlayCaro(nodes: List<AccessibilityNodeInfo>): Boolean {
        val n = 11
        val cellMap = mutableMapOf<Int, Pair<AccessibilityNodeInfo, Int>>() // idx -> (btn, owner 0/1/2)
        val regex = Regex("Hàng\\s*(\\d+)\\s*,\\s*cột\\s*(\\d+)", RegexOption.IGNORE_CASE)
        for (node in nodes) {
            val desc = combinedText(node)
            val m = regex.find(desc) ?: continue
            val row = m.groupValues[1].toIntOrNull()?.minus(1) ?: continue
            val col = m.groupValues[2].toIntOrNull()?.minus(1) ?: continue
            if (row !in 0 until n || col !in 0 until n) continue
            val idx = row * n + col
            val low = desc.lowercase()
            val owner = when {
                low.contains("quân nàng") -> 1
                low.contains("quân hoàng đế") -> 2
                else -> 0
            }
            val btn = findClickableAncestor(node) ?: node
            cellMap[idx] = Pair(btn, owner)
        }
        if (cellMap.size < 80) return false
        val empties = cellMap.filter { it.value.second == 0 && it.value.first.isEnabled }.keys.toList()
        if (empties.isEmpty()) return false
        if (empties.size == n * n) {
            val centerBtn = cellMap[5 * n + 5]?.first ?: return false
            return clickButton(centerBtn)
        }

        val board = IntArray(n * n)
        for ((idx, pair) in cellMap) board[idx] = pair.second

        val dirs = listOf(Pair(1, 0), Pair(0, 1), Pair(1, 1), Pair(1, -1))
        fun lineScore(r: Int, c: Int, who: Int): Long {
            var total = 0L
            for ((dr, dc) in dirs) {
                var cnt = 1
                var openEnds = 0
                for (sgn in listOf(-1, 1)) {
                    var rr = r + dr * sgn
                    var cc = c + dc * sgn
                    while (rr in 0 until n && cc in 0 until n && board[rr * n + cc] == who) {
                        cnt++
                        rr += dr * sgn
                        cc += dc * sgn
                    }
                    if (rr in 0 until n && cc in 0 until n && board[rr * n + cc] == 0) openEnds++
                }
                total += when {
                    cnt >= 5 -> 1_000_000L
                    cnt == 4 -> if (openEnds == 2) 120_000L else if (openEnds == 1) 14_000L else 0L
                    cnt == 3 -> if (openEnds == 2) 6_000L else if (openEnds == 1) 600L else 0L
                    cnt == 2 -> if (openEnds == 2) 250L else if (openEnds == 1) 30L else 0L
                    openEnds == 2 -> 8L
                    else -> 0L
                }
            }
            return total
        }

        var bestIdx = empties.first()
        var bestScore = -1.0
        for (idx in empties) {
            val r = idx / n
            val c = idx % n
            val atk = lineScore(r, c, 1).toDouble()
            val def = lineScore(r, c, 2).toDouble() * 1.08
            val pos = 10.0 - (kotlin.math.abs(r - 5) + kotlin.math.abs(c - 5)) * 0.5
            val s = atk + def + pos
            if (s > bestScore) {
                bestScore = s
                bestIdx = idx
            }
        }
        val target = cellMap[bestIdx]?.first ?: return false
        emit("⭕ Caro: Đánh hàng ${bestIdx / n + 1}, cột ${bestIdx % n + 1}")
        return clickButton(target)
    }

    private fun checkStuckSignature(sig: String): Boolean {
        if (sig == lastStepSignature) {
            stuckHits++
            if (stuckHits >= 8) {
                stuckHits = 0
                alertUser("⚠ Thao tác lặp 8 lần không đổi màn ($sig) — đã tạm dừng để an toàn.")
                return true
            }
        } else {
            lastStepSignature = sig
            stuckHits = 0
        }
        return false
    }

    private fun tryAutoFishTick(nodes: List<AccessibilityNodeInfo>): Boolean {
        val joinedDesc = nodes.joinToString(" | ") { combinedText(it) }.lowercase()
        val isFishing = joinedDesc.contains("buông câu bên người") ||
            joinedDesc.contains("canh ô vàng") ||
            joinedDesc.contains("dừng con lăn") ||
            joinedDesc.contains("buổi câu cá tạm dừng") ||
            (joinedDesc.contains("đã câu") && joinedDesc.contains("/10 cá")) ||
            (joinedDesc.contains("con lăn") && joinedDesc.contains("ô vàng"))
        if (!isFishing) return false

        // Nút bắt đầu / tiếp tục câu cá
        findButtonByText(nodes, "Bắt đầu · 30 giây", "Tiếp tục câu cá", exact = false, minYRatio = 0.25f)?.let {
            clickButton(it, forceGesture = true)
            emit("🎣 Bắt đầu hỗ trợ câu cá (canh ô vàng 45–55%)!")
            return true
        }

        // Tìm và lưu tọa độ nút dừng con lăn để bấm tức thì
        val reelBtn = nodes.firstOrNull { n ->
            val t = combinedText(n).lowercase()
            (t.contains("dừng con lăn") || t.contains("chờ cá cắn") || t.contains("chờ lượt tiếp")) &&
                boundsOf(n).height() > 0 && boundsOf(n).width() > 0
        }?.let { findClickableAncestor(it) ?: it }
        if (reelBtn != null) {
            val r = boundsOf(reelBtn)
            if (r.width() > 0 && r.height() > 0) {
                fishReelX = r.exactCenterX()
                fishReelY = r.exactCenterY()
            }
        }

        val posMatch = Regex("con\\s*lăn\\s*(\\d+(?:[.,]\\d+)?)\\s*%").find(joinedDesc)
        val pos = posMatch?.groupValues?.get(1)?.replace(',', '.')?.toFloatOrNull()
        val now = android.os.SystemClock.uptimeMillis()
        if (pos != null && pos in 43.5f..56.5f && reelBtn != null && reelBtn.isEnabled && now - lastFishTapMs > 700L) {
            val targetX = if (fishReelX > 0f) fishReelX else boundsOf(reelBtn).exactCenterX()
            val targetY = if (fishReelY > 0f) fishReelY else boundsOf(reelBtn).exactCenterY()
            tapPoint(targetX, targetY)
            lastFishTapMs = now
            emit("🎣 Đã giật cần tại ${pos.toInt()}% (ô vàng)!")
        }
        return true
    }

    private fun checkSpecialEventAlert(nodes: List<AccessibilityNodeInfo>, joinedDesc: String): Boolean {
        if (HelperPrefs.giveUpMode || !HelperPrefs.alertRouteEvents) return false

        // Du hồ (mời du hồ, thay đồ du hồ, thích khách trên hồ, chọn thưởng sau câu cá)
        val isLakeEvent = joinedDesc.contains("triệu kiến · du hồ") ||
            joinedDesc.contains("tiếp tục du hồ cùng hoàng đế") ||
            joinedDesc.contains("thích khách trên hồ") ||
            joinedDesc.contains("y phục du hồ") ||
            joinedDesc.contains("một chuyến du hồ") ||
            joinedDesc.contains("cùng trẫm câu cá") ||
            joinedDesc.contains("ở bên hoàng đế đêm nay") ||
            findButtonByText(nodes, "Nhận lời · Du hồ", "Lao ra cứu giá", "Lên thuyền cùng hoàng đế", "Ở bên hoàng đế đêm nay", exact = false, minYRatio = 0.25f) != null
        if (isLakeEvent) {
            alertUser("🔔 SỰ KIỆN DU HỒ! Vào tự chơi / chọn thưởng ngay!")
            return true
        }

        // Thị tẩm / Hoàng đế lật thẻ bài / Tỵ Tử Thang
        val isImperialNight = joinedDesc.contains("hoàng đế lật thẻ bài") ||
            joinedDesc.contains("kỳ ngộ · lệnh triệu kiến") ||
            joinedDesc.contains("mật lệnh · thân vương nhắc hẹn") ||
            joinedDesc.contains("tiếp tục buổi thị tẩm") ||
            joinedDesc.contains("tỵ tử thang") ||
            joinedDesc.contains("đêm nay đến thực hiện nghĩa vụ") ||
            findButtonByText(nodes, "Nhận lời thị tẩm", "Cáo bệnh xin khất", exact = false, minYRatio = 0.25f) != null ||
            findButtonByText(nodes, "Thị tẩm", exact = true, minYRatio = 0.25f) != null
        if (isImperialNight) {
            alertUser("🔔 SỰ KIỆN THỊ TẨM / TRIỆU KIẾN! Vào tự chơi ngay!")
            return true
        }

        // Yêu phi / Hoàng đế / Bạch nguyệt quang
        if (joinedDesc.contains("yêu phi hoạ quốc") || joinedDesc.contains("hoàng đế triệu kiến") || joinedDesc.contains("ngự giá ghé thăm")) {
            alertUser("🎉 GẶP TUYẾN YÊU PHI / HOÀNG ĐẾ! Vào tự chơi ngay!")
            return true
        }
        if (joinedDesc.contains("bạch nguyệt quang") && (joinedDesc.contains("trở về") || joinedDesc.contains("vu oan") || joinedDesc.contains("bên hồ"))) {
            alertUser("⚠ SỰ KIỆN BẠCH NGUYỆT QUANG! Hãy tự chọn hướng xử lý!")
            return true
        }

        // Đánh đàn (Guqin)
        if (joinedDesc.contains("sân khấu đàn cổ cầm") || joinedDesc.contains("gảy một khúc tri âm") || joinedDesc.contains("triệu kiến · một khúc cổ cầm")) {
            alertUser("🎵 SỰ KIỆN ĐÁNH ĐÀN (Guqin)! Mời bạn vào chơi nhịp!")
            return true
        }

        // Các sự kiện đặc biệt / bước ngoặt khác
        val specialChecks = listOf(
            listOf("kỳ ngộ bên rèm ngọc", "một lần đặc tuyển", "bí mật dưới hàng liễu") to "🔔 KỲ NGỘ ĐẶC BIỆT! Vào xem ngay!",
            listOf("sắc lập hoàng hậu", "ý chỉ lập hậu", "tiếp tục đại lễ sắc phong", "chiếu chỉ sắc phong") to "👑 SẮC PHONG / LẬP HẬU! Vào tự quyết định!",
            listOf("cùng người du ngoạn thiên hạ") to "🔔 HOÀNG ĐẾ RỦ DU NGOẠN THIÊN HẠ!",
            listOf("một lời cầu hôn", "mật thư ngoài cửa son", "mật thư dưới gối") to "💌 SỰ KIỆN CẦU HÔN / MẬT THƯ!",
            listOf("hỏa hoạn trong cung", "linh miêu trong vườn vắng", "huyền thú trả thù") to "⚠ BIẾN CỐ NGUY HIỂM! Vào xử lý ngay!",
            listOf("khó sinh · tin từ tẩm điện", "tin mừng trong cung", "sinh hoàng tự", "ân thưởng sau sinh") to "👶 TIN MỪNG / SINH NỞ TRONG CUNG!",
            listOf("thái y bẩm báo", "ân chỉ nhận con", "chuyện tỷ muội kim lan", "tiếp tục buổi hẹn") to "🔔 SỰ KIỆN ĐẶC BIỆT! Vào tự chọn ngay!"
        )
        for ((keys, msg) in specialChecks) {
            if (keys.any { joinedDesc.contains(it) }) {
                alertUser(msg)
                return true
            }
        }
        return false
    }

    private fun step() {
        if (paintingInProgress) return
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString().orEmpty()
        if (HelperPrefs.targetPackage.isNotBlank() && pkg != HelperPrefs.targetPackage) {
            return
        }

        val nodes = collectNodes(root)
        val joined = nodes.joinToString(" | ") { nodeText(it) }.lowercase()
        val joinedDesc = nodes.joinToString(" | ") { combinedText(it) }.lowercase()

        // 0. Nếu đang Buông xuôi mà đã qua đời (nhận +1 điểm luân hồi) -> dừng báo mừng
        if (HelperPrefs.giveUpMode && (joined.contains("kiếp này đã khép") || joined.contains("xem kết cục"))) {
            HelperPrefs.giveUpMode = false
            HelperPrefs.save(this)
            alertUser("💀 Đã tự qua đời về 0 HP! Bấm \"Xem kết cục\" để nhận +1 điểm luân hồi.")
            return
        }

        // 1. Câu cá (minigame trên hồ): hỗ trợ tự canh ô vàng 45–55% hoặc réo báo
        val isFishingScreen = joinedDesc.contains("buông câu bên người") ||
            joinedDesc.contains("canh ô vàng") ||
            joinedDesc.contains("dừng con lăn") ||
            joinedDesc.contains("buổi câu cá tạm dừng") ||
            (joinedDesc.contains("đã câu") && joinedDesc.contains("/10 cá")) ||
            (joinedDesc.contains("con lăn") && joinedDesc.contains("ô vàng"))
        if (isFishingScreen) {
            if (HelperPrefs.autoFish) {
                if (!fishingLoopActive) {
                    fishingLoopActive = true
                    emit("🎣 Đang tự hỗ trợ câu cá (canh ô vàng 45–55%)...")
                    handler.removeCallbacks(fishRunnable)
                    handler.post(fishRunnable)
                }
                tryAutoFishTick(nodes)
                return
            }
            if (HelperPrefs.alertFishing) {
                alertUser("🎣 CÓ SỰ KIỆN CÂU CÁ! Mời bạn vào tự câu.")
                return
            }
        } else if (fishingLoopActive) {
            stopFishLoop()
        }

        // 1b. Đánh đàn (Guqin) -> nhận kết quả nếu xong
        if (joined.contains("khúc đàn đã khép")) {
            findButtonByText(nodes, "Tiếp tục", exact = true, minYRatio = 0.5f)?.let {
                clickButton(it, forceGesture = true)
                emit("🎵 Đánh đàn xong → Tiếp tục!")
                return
            }
        }

        // 1c. Caro ngự uyển (XO 11x11)
        if (joined.contains("caro ngự uyển") || joined.contains("bàn caro 11 hàng 11 cột")) {
            val endBtn = findButtonByText(nodes, "Tiếp tục", exact = true, minYRatio = 0.72f)
            if (endBtn != null) {
                clickButton(endBtn, forceGesture = true)
                emit("⭕ Caro xong ván → Tiếp tục!")
                return
            }
            if (HelperPrefs.autoCaro && tryPlayCaro(nodes)) {
                return
            }
            if (!HelperPrefs.autoCaro) {
                alertUser("⭕ GẶP CARO NGỰ UYỂN! Mời bạn vào đánh.")
                return
            }
        }

        // 2. Tự vẽ tranh (Đề X/10)
        if (HelperPrefs.autoPaint && joined.contains("tranh mẫu") && readSubjectIndex(nodes) != null) {
            triggerAutoPaintNow()
            return
        }

        // 3. Kết quả Hoa khôi T6 (được sủng vs trượt sủng)
        findButtonByText(nodes, "Thị tẩm", "Nhận Rương Ngọc", minYRatio = 0.4f)?.let {
            if (!HelperPrefs.giveUpMode) {
                alertUser("🎉 ĐƯỢC SỦNG! Vào nói chuyện với Hoàng đế ngay!")
                return
            }
        }
        findButtonByText(nodes, "Khép lại lễ hội", minYRatio = 0.4f)?.let { btn ->
            clickButton(btn, forceGesture = true)
            if (!HelperPrefs.giveUpMode) {
                alertUser("Không được sủng ở Hoa khôi T6! Bật Buông xuôi nếu muốn tự tụt HP về 0.")
            }
            return
        }

        // 3b. Réo báo Du hồ, Thị tẩm, Yêu phi, Bạch nguyệt quang, Đánh đàn & các SK đặc biệt khác
        if (checkSpecialEventAlert(nodes, joinedDesc)) {
            return
        }

        // 4. Xác nhận Skip miễn phí Hoa khôi (check nút xác nhận TRƯỚC nút "Skip")
        if (HelperPrefs.autoFashionSkip) {
            findButtonByText(nodes, "Bỏ qua miễn phí", exact = true, minYRatio = 0.25f)?.let {
                clickButton(it, forceGesture = true)
                emit("Hoa khôi T6: Xác nhận bỏ qua miễn phí.")
                return
            }
            findButtonByText(nodes, "Skip", exact = false, maxYRatio = 0.35f)?.let {
                clickButton(it, forceGesture = true)
                emit("Hoa khôi T6: Bấm Skip miễn phí.")
                return
            }
        }

        // 4b. Lời mời Hoa khôi (fashion-accept), màn khen (fashion-praise), màn xướng danh (fashion-next)
        if (HelperPrefs.autoFashionDress) {
            findButtonByText(nodes, "Tham gia lễ hội", exact = true, minYRatio = 0.50f)?.let {
                resetDressState()
                clickButton(it, forceGesture = true)
                emit("Hoa khôi T6: Vào phối đồ dự hội!")
                return
            }
            findButtonByText(
                nodes,
                "Nghe tiếp", "Nghe xướng danh", "Bắt đầu xướng danh",
                "Nghe ban thưởng", "Nghe lời hoàng đế", "Tạ ơn · Lui về",
                "Nghe xướng danh Á khôi", "Xướng tên tiếp",
                exact = false,
                minYRatio = 0.60f
            )?.let {
                clickButton(it, forceGesture = true)
                emit("Hoa khôi T6: \"${subtreeText(it).take(22)}\"")
                return
            }
        }

        // 5. Tự phối đồ Hoa khôi T6 theo tổ hợp (Y phục × Trang sức) — dùng subtreeText + forceGesture
        if (HelperPrefs.autoFashionDress && joinedDesc.contains("phối đồ dự hội")) {
            val isFitMet = joinedDesc.contains("✓ đủ điều kiện") ||
                (joinedDesc.contains("đủ điều kiện") && !joinedDesc.contains("chưa đủ điều kiện"))
            val enterBtn = findButtonByText(nodes, "Tham gia", exact = true, minYRatio = 0.60f)
            if (isFitMet && enterBtn != null && enterBtn.isEnabled) {
                clickButton(enterBtn, forceGesture = true)
                resetDressState()
                emit("Hoa khôi T6: ✓ Đủ điều kiện → Tham gia!")
                return
            }

            val h = screenHeight()
            fun findShortBtn(vararg needles: String, minY: Float, maxY: Float, maxLen: Int = 20): AccessibilityNodeInfo? {
                val matches = mutableListOf<AccessibilityNodeInfo>()
                for (n in nodes) {
                    if (!n.isEnabled) continue
                    val clickable = findClickableAncestor(n) ?: continue
                    val r = boundsOf(clickable)
                    if (r.width() <= 0 || r.height() <= 0) continue
                    if (r.exactCenterY() < h * minY || r.exactCenterY() > h * maxY) continue
                    if (r.height() > h * 0.25f) continue
                    val lbl = subtreeText(clickable).lowercase()
                    val desc = combinedText(clickable).lowercase()
                    val self = combinedText(n).lowercase()
                    if (lbl.length > maxLen && desc.length > maxLen && self.length > maxLen) continue
                    if (needles.any { k ->
                        val kl = k.lowercase()
                        lbl == kl || self == kl || desc.contains(kl) || (kl.length >= 4 && lbl.contains(kl))
                    }) {
                        matches.add(clickable)
                    }
                }
                return matches.distinctBy { boundsOf(it).toShortString() }.firstOrNull()
            }

            val robeTab = findShortBtn("Y phục", minY = 0.22f, maxY = 0.80f, maxLen = 18)
            val hairTab = findShortBtn("Trang sức", minY = 0.22f, maxY = 0.80f, maxLen = 18)
            val prevPage = findShortBtn("‹", "Trang trước", minY = 0.42f, maxY = 0.96f, maxLen = 22)
            val nextPage = findShortBtn("›", "Trang sau", minY = 0.42f, maxY = 0.96f, maxLen = 22)

            val pageMatch = Regex("(y\\s*phục|trang\\s*sức)\\s*·\\s*(\\d+)\\s*/\\s*(\\d+)").find(joinedDesc)
            val pageTab = pageMatch?.groupValues?.get(1)?.replace(Regex("\\s+"), " ")
            val curPage = pageMatch?.groupValues?.get(2)?.toIntOrNull()
            val totalPages = pageMatch?.groupValues?.get(3)?.toIntOrNull()

            val onHairPage = (pageTab != null && pageTab.contains("trang sức")) ||
                joinedDesc.contains("không đeo") ||
                hairTab?.isSelected == true
            val onRobePage = (pageTab != null && pageTab.contains("y phục")) ||
                (robeTab?.isSelected == true && !onHairPage)

            val minItemY = listOfNotNull(robeTab, hairTab).maxOfOrNull { boundsOf(it).bottom.toFloat() }
                ?.takeIf { it > h * 0.20f && it < h * 0.82f } ?: (h * 0.36f)
            val maxItemY = listOfNotNull(prevPage, nextPage, enterBtn).minOfOrNull { boundsOf(it).top.toFloat() }
                ?.takeIf { it > minItemY + 40f } ?: (h * 0.88f)

            val excluded = setOf("tham gia", "rút lui", "y phục", "trang sức", "‹", "›", "trang trước", "trang sau")
            val itemNodes = nodes.mapNotNull { n ->
                val target = findClickableAncestor(n) ?: return@mapNotNull null
                if (!target.isEnabled) return@mapNotNull null
                val r = boundsOf(target)
                if (r.width() < 24 || r.height() < 24) return@mapNotNull null
                val cy = r.exactCenterY()
                if (cy < minItemY || cy > maxItemY) return@mapNotNull null
                if (r.height() > h * 0.30f) return@mapNotNull null
                val label = subtreeText(target)
                val low = label.lowercase()
                if (excluded.contains(low) || low.contains("trang trước") || low.contains("trang sau") || low.contains("tham gia lễ hội")) {
                    return@mapNotNull null
                }
                if (low.contains("đủ điều kiện")) return@mapNotNull null
                target
            }.distinctBy { boundsOf(it).toShortString() }
                .sortedWith(compareBy({ boundsOf(it).centerY() / 80 }, { boundsOf(it).centerX() }))

            fun itemKey(node: AccessibilityNodeInfo): String {
                val txt = subtreeText(node)
                if (txt.isNotEmpty()) return txt
                val r = boundsOf(node)
                return "pos:${r.centerX() / 60}_${r.centerY() / 60}"
            }

            val atFirstPage = curPage != null && curPage <= 1
            val atLastPage = curPage != null && totalPages != null && curPage >= totalPages

            when (dressMode) {
                "rewind_robe" -> {
                    if (!onRobePage && robeTab != null) {
                        clickButton(robeTab, forceGesture = true)
                        emit("Hoa khôi T6: Về tab Y phục...")
                        return
                    }
                    if (!atFirstPage && prevPage != null && dressPageSteps < 6) {
                        dressPageSteps++
                        clickButton(prevPage, forceGesture = true)
                        return
                    }
                    dressPageSteps = 0
                    dressMode = "pick_robe"
                }
                "rewind_hair" -> {
                    if (!onHairPage && hairTab != null) {
                        clickButton(hairTab, forceGesture = true)
                        emit("Hoa khôi T6: Sang tab Trang sức...")
                        return
                    }
                    if (!atFirstPage && prevPage != null && dressPageSteps < 6) {
                        dressPageSteps++
                        clickButton(prevPage, forceGesture = true)
                        return
                    }
                    dressPageSteps = 0
                    triedHairs.clear()
                    dressMode = "scan_hair"
                }
            }

            if (dressMode == "pick_robe") {
                if (!onRobePage && robeTab != null) {
                    clickButton(robeTab, forceGesture = true)
                    return
                }
                if (dressRobeCount < 12) {
                    val nextRobe = itemNodes.firstOrNull { !triedRobes.contains(itemKey(it)) }
                    if (nextRobe != null) {
                        val key = itemKey(nextRobe)
                        triedRobes.add(key)
                        dressRobeCount++
                        dressPageSteps = 0
                        clickButton(nextRobe, forceGesture = true)
                        dressMode = "rewind_hair"
                        emit("Hoa khôi T6: Thử Y phục #$dressRobeCount \"${key.take(18)}\"")
                        return
                    }
                    if (!atLastPage && nextPage != null && dressPageSteps < 6) {
                        dressPageSteps++
                        clickButton(nextPage, forceGesture = true)
                        emit("Hoa khôi T6: Sang trang Y phục tiếp...")
                        return
                    }
                }
                resetDressState()
                alertUser("Chưa tự phối đủ cặp Y phục × Trang sức đạt chủ đề Hoa khôi (thấy ${itemNodes.size} món/trang).")
                return
            }

            if (dressMode == "scan_hair") {
                if (!onHairPage && hairTab != null) {
                    clickButton(hairTab, forceGesture = true)
                    return
                }
                if (triedHairs.size < 16) {
                    val nextHair = itemNodes.firstOrNull { !triedHairs.contains(itemKey(it)) }
                    if (nextHair != null) {
                        val key = itemKey(nextHair)
                        triedHairs.add(key)
                        clickButton(nextHair, forceGesture = true)
                        emit("Hoa khôi T6: Phối Trang sức \"${key.take(18)}\"")
                        return
                    }
                    if (!atLastPage && nextPage != null && dressPageSteps < 6) {
                        dressPageSteps++
                        clickButton(nextPage, forceGesture = true)
                        return
                    }
                }
                dressPageSteps = 0
                dressMode = "rewind_robe"
                if (robeTab != null) clickButton(robeTab, forceGesture = true)
                return
            }
            return
        }

        // 6. Sự kiện có % ("Thuận lợi XX%") -> CHỈ bấm nút thật clickable!
        val pctRegex = Regex("(\\d+)\\s*%")
        val choiceNodes = nodes.mapNotNull { n ->
            val clickable = findClickableAncestor(n) ?: return@mapNotNull null
            val m = pctRegex.find(combinedText(n)) ?: return@mapNotNull null
            Pair(clickable, m.groupValues[1].toInt())
        }.distinctBy { boundsOf(it.first).toShortString() }

        if (choiceNodes.isNotEmpty()) {
            val pick = if (HelperPrefs.giveUpMode) choiceNodes.minByOrNull { it.second }!!
            else choiceNodes.maxByOrNull { it.second }!!
            if (checkStuckSignature("choice:${pick.second}")) return
            clickButton(pick.first)
            emit(if (HelperPrefs.giveUpMode) "💀 Buông xuôi: Chọn ${pick.second}%" else "Sự kiện: Chọn ${pick.second}% cao nhất")
            return
        }

        // 6b. Sự kiện không có % -> chỉ bỏ qua các nút an toàn khi bật autoSkipNoRate
        if (HelperPrefs.autoSkipNoRate) {
            findButtonByText(
                nodes,
                "bỏ qua", "từ chối", "rời đi", "lùi lại", "tránh mặt",
                exact = false,
                minYRatio = 0.35f,
                preferBottom = true
            )?.let {
                if (checkStuckSignature("skip:${nodeText(it)}")) return
                clickButton(it)
                emit("SK không % → Bỏ qua: \"${nodeText(it).take(22)}\"")
                return
            }
        }

        // 7. Bỏ qua rương đồ / quà / thông báo thường (matching chặt chẽ tránh bấm nhầm hội thoại!)
        if (HelperPrefs.autoSkipChests) {
            val exactRewardBtn = findButtonByText(
                nodes,
                "Đã nhận · Tiếp tục", "Tiếp tục", "Đã nhận", "Đóng", "Hiểu rồi", "Xong",
                "Tiếp tục về lãnh cung", "Bước vào kỳ thi",
                exact = true,
                minYRatio = 0.35f,
                preferBottom = true
            )
            val chestBtn = exactRewardBtn ?: findButtonByText(
                nodes,
                "Nhận rương", "Mở rương", "Nhận quà", "Tiếp tục sự kiện",
                exact = false,
                minYRatio = 0.35f,
                preferBottom = true
            )
            if (chestBtn != null) {
                if (checkStuckSignature("skipbox:${nodeText(chestBtn)}")) return
                if (clickButton(chestBtn)) {
                    emit("Bỏ qua nhanh: \"${nodeText(chestBtn).take(24)}\"")
                    return
                }
            }
        }

        // 8. Kiểm tra Năm/Tháng đích & reset bộ đếm theo totalMonth (Năm * 12 + Tháng)
        val ym = readYearMonth(nodes)
        if (ym != null) {
            val totalMonth = ym.first * 12 + ym.second
            if (totalMonth != lastTotalMonthSeen) {
                lastTotalMonthSeen = totalMonth
                monthClicksInRow = 0
                activityClicksSinceMonth = 0
                lastStepSignature = ""
                stuckHits = 0
            }
            if (!HelperPrefs.giveUpMode && HelperPrefs.targetYear > 0) {
                val (y, m) = ym
                if (y > HelperPrefs.targetYear || (y == HelperPrefs.targetYear && m > HelperPrefs.targetMonth)) {
                    alertUser("⏰ Đã qua Năm ${HelperPrefs.targetYear} · T${HelperPrefs.targetMonth} (hiện Năm $y · T$m)!")
                    return
                }
            }
        }

        // 9. Chế độ Buông xuôi hoặc Fast +1 THÁNG -> bỏ qua rèn luyện & Y quan
        if (HelperPrefs.giveUpMode || HelperPrefs.fastMonthOnly) {
            if (clickNextMonth(nodes, if (HelperPrefs.giveUpMode) "💀 Buông xuôi: +1 THÁNG" else "⚡ Bấm thẳng +1 THÁNG")) {
                return
            }
        }

        // 9b. Nếu thể lực đã về 0 (hoặc đã bấm đủ 5 lượt rèn trong tháng) -> bấm +1 THÁNG ngay
        val stamina = readStamina(nodes)
        if (stamina == 0 || activityClicksSinceMonth >= 5) {
            clickNextMonth(nodes, "Hết thể lực → +1 THÁNG")
            return
        }

        // 10. HP < 40 -> bấm nút Y quan phía dưới (khóa/hết bạc tự bỏ qua)
        val hp = findStatValue(nodes, "sức khỏe")
        if (hp != null && hp < HelperPrefs.hpThreshold) {
            val treatBtn = findActivityButton(nodes, "Y quan")
            if (treatBtn != null && clickButton(treatBtn)) {
                activityClicksSinceMonth++
                emit("HP $hp < ${HelperPrefs.hpThreshold} → Y quan ($activityClicksSinceMonth/5)")
                return
            } else {
                emit("Hết bạc / Y quan khóa → bỏ qua, rèn tiếp!")
            }
        }

        // 11. Dàn đều 7 tiêu chí (chỉ tìm nút thật ở khu rèn phía dưới)
        val pool = if (HelperPrefs.balance7Stats) coreStats + extraStats else coreStats
        val candidates = pool.mapNotNull { st ->
            val btn = findActivityButton(nodes, st.actLabel)
            if (btn != null) {
                val valNum = findStatValue(nodes, st.label) ?: 999
                Triple(st, valNum, btn)
            } else null
        }
        if (candidates.isNotEmpty()) {
            val pick = candidates.minByOrNull { it.second }!!
            if (clickButton(pick.third)) {
                activityClicksSinceMonth++
                emit("Rèn ${pick.first.actLabel} (${pick.first.label}: ${if (pick.second == 999) "?" else pick.second}) · $activityClicksSinceMonth/5")
                return
            }
        }

        // 12. Hết thể lực / đổi màn -> bấm nút +1 THÁNG ở thanh đáy
        clickNextMonth(nodes, "Hết thể lực → +1 THÁNG")
    }
}
