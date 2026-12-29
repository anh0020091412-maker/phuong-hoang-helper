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
        emit("Đã kết nối Dịch vụ Trợ năng.")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Vòng lặp chính chạy theo timer để tránh spam click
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
        emit(if (HelperPrefs.giveUpMode) "💀 Đang chạy Buông xuôi..." else "▶ Đang chạy Auto...")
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
        while (stack.isNotEmpty() && list.size < 450) {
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

    private fun clickNode(n: AccessibilityNodeInfo?): Boolean {
        if (n == null || !n.isEnabled) return false
        var cur: AccessibilityNodeInfo? = n
        var depth = 0
        while (cur != null && depth < 5) {
            if (cur.isClickable && cur.isEnabled) {
                if (cur.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
            }
            cur = cur.parent
            depth++
        }
        val r = Rect()
        n.getBoundsInScreen(r)
        if (r.width() > 0 && r.height() > 0) {
            return tapPoint(r.exactCenterX(), r.exactCenterY())
        }
        return false
    }

    private fun tapPoint(x: Float, y: Float): Boolean {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 50)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun findByText(nodes: List<AccessibilityNodeInfo>, vararg needles: String, exact: Boolean = false): AccessibilityNodeInfo? {
        for (n in nodes) {
            val txt = nodeText(n)
            if (txt.isEmpty()) continue
            val low = txt.lowercase()
            for (k in needles) {
                val kl = k.lowercase()
                if (if (exact) low == kl else low.contains(kl)) {
                    if (n.isEnabled) return n
                }
            }
        }
        return null
    }

    private fun findStatValue(nodes: List<AccessibilityNodeInfo>, statLabel: String): Int? {
        val numRegex = Regex("\\d+")
        for (i in nodes.indices) {
            val low = nodeText(nodes[i]).lowercase()
            if (low == statLabel || low.contains(statLabel)) {
                // Thử lấy số ngay trong node hoặc node kế tiếp
                val direct = numRegex.find(low)?.value?.toIntOrNull()
                if (direct != null) return direct
                for (j in (i + 1)..minOf(i + 3, nodes.lastIndex)) {
                    val v = numRegex.find(nodeText(nodes[j]))?.value?.toIntOrNull()
                    if (v != null) return v
                }
            }
        }
        return null
    }

    private fun readYearMonth(nodes: List<AccessibilityNodeInfo>): Pair<Int, Int>? {
        val all = nodes.joinToString(" ") { nodeText(it) }
        val y = Regex("Năm\\s*(\\d+)", RegexOption.IGNORE_CASE).find(all)?.groupValues?.get(1)?.toIntOrNull() ?: 1
        val m = Regex("Tháng\\s*(\\d+)", RegexOption.IGNORE_CASE).find(all)?.groupValues?.get(1)?.toIntOrNull() ?: return null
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
            // Fallback tỉ lệ khung vẽ giữa màn hình (giống bản web)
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
                        val submit = findByText(collectNodes(rootInActiveWindow), "Nộp tranh", "Thêu xong")
                        if (submit != null) clickNode(submit)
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
        findByText(nodes, "Thị tẩm", "Nhận Rương Ngọc")?.let {
            if (!HelperPrefs.giveUpMode) {
                alertUser("🎉 ĐƯỢC SỦNG! Vào nói chuyện với Hoàng đế ngay!")
                return
            }
        }
        findByText(nodes, "Khép lại lễ hội")?.let { btn ->
            clickNode(btn)
            if (!HelperPrefs.giveUpMode) {
                alertUser("Không được sủng ở Hoa khôi T6! Bật Buông xuôi nếu muốn tự tụt HP về 0.")
            }
            return
        }

        // 4. Skip miễn phí cảnh Hoa khôi
        if (HelperPrefs.autoFashionSkip) {
            findByText(nodes, "Skip", "Bỏ qua cảnh Hoa khôi")?.let {
                clickNode(it)
                emit("Hoa khôi T6: Skip miễn phí.")
                return
            }
        }

        // 5. Tự phối đồ Hoa khôi T6
        if (HelperPrefs.autoFashionDress && joined.contains("phối đồ dự hội")) {
            val enterBtn = findByText(nodes, "Tham gia", exact = true)
            if (enterBtn != null && enterBtn.isEnabled && joined.contains("đủ điều kiện")) {
                clickNode(enterBtn)
                triedOutfits.clear()
                emit("Hoa khôi T6: Đủ điều kiện → Tham gia!")
                return
            }
            // Thử các nút item chưa thử
            val candidates = nodes.filter { n ->
                n.isClickable && n.isEnabled && nodeText(n).isNotEmpty() &&
                    !listOf("tham gia", "rút lui", "y phục", "trang sức", "‹", "›").contains(nodeText(n).lowercase())
            }
            val nextItem = candidates.firstOrNull { triedOutfits.add(nodeText(it)) }
            if (nextItem != null) {
                clickNode(nextItem)
                emit("Hoa khôi T6: Thử đồ \"${nodeText(nextItem).take(22)}\"")
                return
            }
            val nextPage = findByText(nodes, "›", exact = true)
            if (nextPage != null && clickNode(nextPage)) {
                emit("Hoa khôi T6: Sang trang tủ đồ...")
                return
            }
            alertUser("Chưa tự phối đủ điều kiện Hoa khôi — hãy xem yêu cầu màu/độ xa hoa.")
            return
        }

        // 6. Sự kiện có % ("Thuận lợi XX%") -> chọn cao nhất (hoặc thấp nhất khi Buông xuôi)
        val pctRegex = Regex("(\\d+)\\s*%")
        val choiceNodes = nodes.mapNotNull { n ->
            val txt = nodeText(n)
            val m = pctRegex.find(txt)
            if (m != null && n.isEnabled) Pair(n, m.groupValues[1].toInt()) else null
        }
        if (choiceNodes.isNotEmpty()) {
            val pick = if (HelperPrefs.giveUpMode) choiceNodes.minByOrNull { it.second }!!
            else choiceNodes.maxByOrNull { it.second }!!
            clickNode(pick.first)
            emit(if (HelperPrefs.giveUpMode) "💀 Buông xuôi: Chọn ${pick.second}%" else "Sự kiện: Chọn ${pick.second}% cao nhất")
            return
        }

        // 7. Bỏ qua rương đồ / quà / thông báo thường
        if (HelperPrefs.autoSkipChests) {
            findByText(nodes, "Nhận rương", "Mở rương", "Nhận quà", "Đã nhận", "Tiếp tục", "Đóng", exact = false)?.let {
                if (clickNode(it)) {
                    emit("Bỏ qua nhanh: \"${nodeText(it).take(24)}\"")
                    return
                }
            }
        }

        // 8. Kiểm tra Năm/Tháng đích
        val ym = readYearMonth(nodes)
        if (!HelperPrefs.giveUpMode && ym != null && HelperPrefs.targetYear > 0) {
            val (y, m) = ym
            if (y > HelperPrefs.targetYear || (y == HelperPrefs.targetYear && m > HelperPrefs.targetMonth)) {
                alertUser("⏰ Đã qua Năm ${HelperPrefs.targetYear} · T${HelperPrefs.targetMonth} (hiện Năm $y · T$m)!")
                return
            }
        }

        // 9. Chế độ Buông xuôi hoặc Fast +1 THÁNG -> bỏ qua rèn luyện & Y quan
        val monthBtn = findByText(nodes, "Qua một tháng", "+1", "THÁNG")
        if (HelperPrefs.giveUpMode || HelperPrefs.fastMonthOnly) {
            if (monthBtn != null && clickNode(monthBtn)) {
                emit(if (HelperPrefs.giveUpMode) "💀 Buông xuôi: +1 THÁNG" else "⚡ Bấm thẳng +1 THÁNG")
                return
            }
        }

        // 10. HP < 40 -> Y quan (nếu khóa/hết bạc tự bỏ qua!)
        val hp = findStatValue(nodes, "sức khỏe")
        if (hp != null && hp < HelperPrefs.hpThreshold) {
            val treatBtn = findByText(nodes, "Y quan")
            if (treatBtn != null && treatBtn.isEnabled && clickNode(treatBtn)) {
                emit("HP $hp < ${HelperPrefs.hpThreshold} → Y quan")
                return
            } else {
                emit("Hết bạc / Y quan khóa → tự bỏ qua, rèn tiếp!")
            }
        }

        // 11. Dàn đều 7 tiêu chí (hoặc 4 chính)
        val pool = if (HelperPrefs.balance7Stats) coreStats + extraStats else coreStats
        val candidates = pool.mapNotNull { st ->
            val btn = findByText(nodes, st.actLabel, exact = true)
            if (btn != null && btn.isEnabled) {
                val valNum = findStatValue(nodes, st.label) ?: 999
                Triple(st, valNum, btn)
            } else null
        }
        if (candidates.isNotEmpty()) {
            val pick = candidates.minByOrNull { it.second }!!
            if (clickNode(pick.third)) {
                emit("Rèn ${pick.first.actLabel} (${pick.first.label}: ${if (pick.second == 999) "?" else pick.second})")
                return
            }
        }

        // 12. Hết thể lực / đổi màn -> +1 THÁNG
        if (monthBtn != null && clickNode(monthBtn)) {
            emit("Hết thể lực → +1 THÁNG")
        }
    }
}
