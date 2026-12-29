package com.phuonghoang.helper

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.graphics.Path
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
    private val triedOutfits = mutableSetOf<String>()
    private var lastMonthSeen: Int = -1
    private var monthClicksInRow: Int = 0
    private var activityClicksSinceMonth: Int = 0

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

    private val loopRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            try {
                step()
            } catch (e: Exception) {
                emit("Lỗi tạm thời: ${e.message}")
            }
            if (isRunning) {
                handler.postDelayed(this, HelperPrefs.delayMs.coerceAtLeast(250L))
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        HelperPrefs.load(this)
        instance = this
        emit("Đã kết nối Trợ năng (v2.0).")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Vòng lặp chính chạy theo timer để ổn định
    }

    override fun onInterrupt() {
        stopAuto("Dịch vụ bị gián đoạn.")
    }

    override fun onDestroy() {
        stopAuto("Đã tắt Dịch vụ.")
        instance = null
        super.onDestroy()
    }

    fun startAuto() {
        HelperPrefs.load(this)
        isRunning = true
        triedOutfits.clear()
        emit(if (HelperPrefs.giveUpMode) "💀 Đang Buông xuôi..." else "▶ Đang chạy Auto v2.0...")
        handler.removeCallbacks(loopRunnable)
        handler.post(loopRunnable)
    }

    fun stopAuto(reason: String = "⏸ Đã tạm dừng.") {
        isRunning = false
        handler.removeCallbacks(loopRunnable)
        emit(reason)
    }

    private fun emit(msg: String) {
        onStatusUpdate?.invoke(msg)
    }

    private fun alertUser(msg: String) {
        stopAuto(msg)
        if (HelperPrefs.soundAlert) {
            try {
                val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 85)
                tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
                handler.postDelayed({ tone.release() }, 450)
            } catch (_: Exception) {}
        }
        try {
            val vib = getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib?.vibrate(VibrationEffect.createOneShot(250, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vib?.vibrate(250)
            }
        } catch (_: Exception) {}
    }

    private fun collectNodes(root: AccessibilityNodeInfo?): List<AccessibilityNodeInfo> {
        if (root == null) return emptyList()
        val list = mutableListOf<AccessibilityNodeInfo>()
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        while (stack.isNotEmpty() && list.size < 500) {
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

    private fun boundsOf(n: AccessibilityNodeInfo): Rect {
        val r = Rect()
        n.getBoundsInScreen(r)
        return r
    }

    private fun screenHeight(): Int = resources.displayMetrics.heightPixels.coerceAtLeast(1)
    private fun screenWidth(): Int = resources.displayMetrics.widthPixels.coerceAtLeast(1)

    /**
     * Chỉ coi là NÚT BẤM THẬT nếu bản thân node (hoặc cha gần nhất <= 4 cấp) là clickable hoặc có className là Button.
     * Giúp loại bỏ hoàn toàn nhãn chỉ số & số điểm tĩnh ở phía trên màn hình!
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
     * Tìm NÚT BẤM THẬT (bỏ qua text tĩnh), có thể giới hạn theo vùng chiều dọc từ minYRatio đến maxYRatio.
     */
    private fun findButtonByText(
        nodes: List<AccessibilityNodeInfo>,
        vararg needles: String,
        exact: Boolean = false,
        minYRatio: Float = 0f,
        maxYRatio: Float = 1f,
        preferBottom: Boolean = false
    ): AccessibilityNodeInfo? {
        val h = screenHeight()
        val matches = mutableListOf<Pair<AccessibilityNodeInfo, Int>>()
        for (n in nodes) {
            if (!n.isEnabled) continue
            val clickable = findClickableAncestor(n) ?: continue
            val r = boundsOf(clickable)
            if (r.width() <= 0 || r.height() <= 0) continue
            val cy = r.exactCenterY()
            if (cy < h * minYRatio || cy > h * maxYRatio) continue
            // Bỏ qua node quá to (ví dụ cả container gốc)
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
     * Tìm riêng NÚT HOẠT ĐỘNG rèn 7 chỉ số & Y quan (CHỈ tìm ở vùng hoạt động phía dưới màn hình,
     * tránh tuyệt đối việc bấm vào nhãn chỉ số & số điểm ở phía trên!).
     */
    private fun findActivityButton(nodes: List<AccessibilityNodeInfo>, actLabel: String): AccessibilityNodeInfo? {
        val h = screenHeight()
        val kl = actLabel.lowercase()
        val candidates = mutableListOf<Triple<AccessibilityNodeInfo, Int, Int>>() // node, score, centerY

        for (n in nodes) {
            if (!n.isEnabled) continue
            val clickable = findClickableAncestor(n) ?: continue
            val r = boundsOf(clickable)
            if (r.width() <= 0 || r.height() <= 0) continue
            val cy = r.exactCenterY()
            // Khu nút rèn nằm ở nửa dưới màn hình, TRÊN thanh đáy +1 THÁNG
            if (cy < h * 0.40f || cy > h * 0.87f) continue
            if (r.height() > h * 0.25f) continue

            val txt = nodeText(n).lowercase()
            val desc = n.contentDescription?.toString()?.lowercase().orEmpty()
            val cDesc = clickable.contentDescription?.toString()?.lowercase().orEmpty()
            val full = "$txt $desc $cDesc"

            if (!full.contains(kl)) continue
            // Loại bỏ node chứa số điểm kiểu "Tài nghệ 18" nếu không có "thể lực"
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
     * Đọc thể lực hiện tại từ dòng "X trên 5 thể lực" hoặc "X/5".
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
     * Tìm riêng NÚT +1 THÁNG ở thanh đáy (y >= 72% màn hình).
     * Dự phòng 2: nút nằm chính giữa thanh đáy (theo CSS .bottom-nav: 1fr 1fr 19% 1fr 1fr).
     */
    private fun findMonthButton(nodes: List<AccessibilityNodeInfo>): AccessibilityNodeInfo? {
        val byText = findButtonByText(
            nodes,
            "qua một tháng", "+1 tháng", "+1", "tháng",
            exact = false,
            minYRatio = 0.72f,
            maxYRatio = 1.0f,
            preferBottom = true
        )
        if (byText != null) return byText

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
                cy >= h * 0.78f &&
                r.width() <= w * 0.32f &&
                r.height() <= h * 0.16f
            if (isBottomCenter) Pair(clickable, r.centerY()) else null
        }
        return centerCandidates.maxByOrNull { it.second }?.first
    }

    private fun clickNextMonth(nodes: List<AccessibilityNodeInfo>, reason: String): Boolean {
        monthClicksInRow++
        val useGesture = (monthClicksInRow >= 2)
        if (HelperPrefs.hasMonthPin() && monthClicksInRow >= 2) {
            tapPoint(HelperPrefs.monthPinX, HelperPrefs.monthPinY)
            emit("$reason (tâm ghim)")
            return true
        }
        val monthBtn = findMonthButton(nodes)
        if (monthBtn != null && clickButton(monthBtn, forceGesture = useGesture)) {
            emit(if (useGesture) "$reason (chạm thật)" else reason)
            return true
        }
        if (HelperPrefs.hasMonthPin()) {
            tapPoint(HelperPrefs.monthPinX, HelperPrefs.monthPinY)
            emit("$reason (tâm ghim)")
            return true
        }
        // Fallback cuối theo đúng tỉ lệ CSS .bottom-nav của game (giữa đáy ~91.5%)
        val dm = resources.displayMetrics
        tapPoint(dm.widthPixels * 0.50f, dm.heightPixels * 0.915f)
        emit("$reason (đáy giữa)")
        return true
    }

    /**
     * Đọc giá trị chỉ số ở vùng TRÊN màn hình (y < 60%) để không nhầm với text trong nút bấm bên dưới.
     */
    private fun findStatValue(nodes: List<AccessibilityNodeInfo>, statLabel: String): Int? {
        val h = screenHeight()
        val numRegex = Regex("\\b(\\d{1,3})\\b")
        for (i in nodes.indices) {
            val n = nodes[i]
            val r = boundsOf(n)
            if (r.exactCenterY() > h * 0.62f) continue
            val low = nodeText(n).lowercase()
            if (low == statLabel || (low.contains(statLabel) && !low.contains("thể lực"))) {
                val direct = numRegex.find(low)?.groupValues?.get(1)?.toIntOrNull()
                if (direct != null) return direct
                for (j in (i + 1)..minOf(i + 3, nodes.lastIndex)) {
                    val v = numRegex.find(nodeText(nodes[j]))?.groupValues?.get(1)?.toIntOrNull()
                    if (v != null) return v
                }
            }
        }
        return null
    }

    private fun readYearMonth(nodes: List<AccessibilityNodeInfo>): Pair<Int, Int>? {
        val h = screenHeight()
        val topText = nodes
            .filter { boundsOf(it).exactCenterY() < h * 0.45f }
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
        drawSequential(subject, rect, submitAfter = true)
        return true
    }

    private fun drawSequential(subject: Int, rect: RectF, submitAfter: Boolean) {
        if (paintingInProgress) return
        val paths = PaintingPaths.buildStrokePaths(subject, rect)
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
            val stroke = GestureDescription.StrokeDescription(paths[idx], 0, 120)
            val ok = dispatchGesture(
                GestureDescription.Builder().addStroke(stroke).build(),
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        handler.postDelayed({ sendNext(idx + 1) }, 55)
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

    private fun step() {
        if (paintingInProgress) return
        val root = rootInActiveWindow ?: return
        val pkg = root.packageName?.toString().orEmpty()
        if (HelperPrefs.targetPackage.isNotBlank() && pkg != HelperPrefs.targetPackage) {
            return
        }

        val nodes = collectNodes(root)
        val joined = nodes.joinToString(" | ") { nodeText(it) }.lowercase()

        // 1. Câu cá -> báo chuông dừng để bạn tự chơi
        if (HelperPrefs.alertFishing && (joined.contains("đã câu") || joined.contains("buổi câu cá"))) {
            alertUser("🎣 CÓ SỰ KIỆN CÂU CÁ! Mời bạn vào tự câu.")
            return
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
            clickButton(btn)
            if (!HelperPrefs.giveUpMode) {
                alertUser("Không được sủng ở Hoa khôi T6! Bật Buông xuôi nếu muốn tự tụt HP về 0.")
            }
            return
        }

        // 4. Skip miễn phí cảnh Hoa khôi
        if (HelperPrefs.autoFashionSkip) {
            findButtonByText(nodes, "Skip", "Bỏ qua cảnh Hoa khôi")?.let {
                clickButton(it)
                emit("Hoa khôi T6: Skip miễn phí.")
                return
            }
        }

        // 5. Tự phối đồ Hoa khôi T6
        if (HelperPrefs.autoFashionDress && joined.contains("phối đồ dự hội")) {
            val enterBtn = findButtonByText(nodes, "Tham gia", exact = true, minYRatio = 0.65f)
            if (enterBtn != null && enterBtn.isEnabled && joined.contains("đủ điều kiện")) {
                clickButton(enterBtn)
                triedOutfits.clear()
                emit("Hoa khôi T6: Đủ điều kiện → Tham gia!")
                return
            }
            val h = screenHeight()
            val candidates = nodes.filter { n ->
                val r = boundsOf(n)
                n.isClickable && n.isEnabled && r.exactCenterY() > h * 0.45f && r.exactCenterY() < h * 0.85f &&
                    nodeText(n).isNotEmpty() &&
                    !listOf("tham gia", "rút lui", "y phục", "trang sức", "‹", "›").contains(nodeText(n).lowercase())
            }
            val nextItem = candidates.firstOrNull { triedOutfits.add(nodeText(it)) }
            if (nextItem != null) {
                clickButton(nextItem)
                emit("Hoa khôi T6: Thử đồ \"${nodeText(nextItem).take(22)}\"")
                return
            }
            val nextPage = findButtonByText(nodes, "›", exact = true, minYRatio = 0.45f, maxYRatio = 0.9f)
            if (nextPage != null && clickButton(nextPage)) {
                emit("Hoa khôi T6: Sang trang tủ đồ...")
                return
            }
            alertUser("Chưa tự phối đủ điều kiện Hoa khôi — hãy xem yêu cầu màu/độ xa hoa.")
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
            clickButton(pick.first)
            emit(if (HelperPrefs.giveUpMode) "💀 Buông xuôi: Chọn ${pick.second}%" else "Sự kiện: Chọn ${pick.second}% cao nhất")
            return
        }

        // 7. Bỏ qua rương đồ / quà / thông báo thường (chỉ bấm nút thật)
        if (HelperPrefs.autoSkipChests) {
            findButtonByText(
                nodes,
                "Nhận rương", "Mở rương", "Nhận quà", "Đã nhận", "Tiếp tục", "Đóng",
                exact = false,
                minYRatio = 0.25f,
                preferBottom = true
            )?.let {
                if (clickButton(it)) {
                    emit("Bỏ qua nhanh: \"${nodeText(it).take(24)}\"")
                    return
                }
            }
        }

        // 8. Kiểm tra Năm/Tháng đích & reset bộ đếm khi sang tháng mới
        val ym = readYearMonth(nodes)
        if (ym != null && ym.second != lastMonthSeen) {
            lastMonthSeen = ym.second
            monthClicksInRow = 0
            activityClicksSinceMonth = 0
        }
        if (!HelperPrefs.giveUpMode && ym != null && HelperPrefs.targetYear > 0) {
            val (y, m) = ym
            if (y > HelperPrefs.targetYear || (y == HelperPrefs.targetYear && m > HelperPrefs.targetMonth)) {
                alertUser("⏰ Đã qua Năm ${HelperPrefs.targetYear} · T${HelperPrefs.targetMonth} (hiện Năm $y · T$m)!")
                return
            }
        }

        // 9. Chế độ Buông xuôi hoặc Fast +1 THÁNG -> bỏ qua rèn luyện & Y quan
        if (HelperPrefs.giveUpMode || HelperPrefs.fastMonthOnly) {
            if (clickNextMonth(nodes, if (HelperPrefs.giveUpMode) "💀 Buông xuôi: +1 THÁNG" else "⚡ Bấm thẳng +1 THÁNG")) {
                return
            }
        }

        // 9b. Nếu thể lực đã về 0 (hoặc đã bấm đủ 5 lượt rèn trong tháng) -> BẤM +1 THÁNG NGAY!
        val stamina = readStamina(nodes)
        if (stamina == 0 || activityClicksSinceMonth >= 5) {
            clickNextMonth(nodes, "Hết thể lực → +1 THÁNG")
            return
        }

        // 10. HP < 40 -> bấm NÚT Y quan ở phía dưới (nếu khóa/hết bạc tự bỏ qua!)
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

        // 11. Dàn đều 7 tiêu chí (CHỈ tìm NÚT ở khu rèn phía dưới, KHÔNG bấm nhãn chỉ số!)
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

        // 12. Hết thể lực / đổi màn -> bấm NÚT +1 THÁNG ở thanh đáy (hoặc tâm ghim / đáy giữa)
        clickNextMonth(nodes, "Hết thể lực → +1 THÁNG")
    }
}
