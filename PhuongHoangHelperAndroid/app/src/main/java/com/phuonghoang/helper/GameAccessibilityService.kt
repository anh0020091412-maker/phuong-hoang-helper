package com.phuonghoang.helper

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Rect
import android.graphics.RectF
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Toast
import java.text.Normalizer
import java.util.IdentityHashMap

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
    private var autoLearnedMonthX: Float = -1f
    private var autoLearnedMonthY: Float = -1f
    private var noActivityTicks: Int = 0
    private var adDetectedTicks: Int = 0
    private var caroLastStoneCount: Int = -1
    private var caroStuckTicks: Int = 0
    private var caroLastTapMs: Long = 0L

    // Bộ nhớ đệm theo từng nhịp (giảm ~95% cuộc gọi Binder IPC, tăng tốc x20–x50)
    private val nodeTextCache = IdentityHashMap<AccessibilityNodeInfo, String>()
    private val combinedTextCache = IdentityHashMap<AccessibilityNodeInfo, String>()
    private val boundsCache = IdentityHashMap<AccessibilityNodeInfo, Rect>()
    private val adNodeCache = IdentityHashMap<AccessibilityNodeInfo, Boolean>()
    private val adAncCache = IdentityHashMap<AccessibilityNodeInfo, Boolean>()
    private val clickableCache = IdentityHashMap<AccessibilityNodeInfo, AccessibilityNodeInfo>()
    private val noClickableSet = IdentityHashMap<AccessibilityNodeInfo, Boolean>()

    private fun clearTickCache() {
        nodeTextCache.clear()
        combinedTextCache.clear()
        boundsCache.clear()
        adNodeCache.clear()
        adAncCache.clear()
        clickableCache.clear()
        noClickableSet.clear()
    }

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
                handler.postDelayed(this, HelperPrefs.delayMs.coerceAtLeast(150L))
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        HelperPrefs.load(this)
        instance = this
        emit("Đã kết nối Trợ năng (v2.11).")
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
        autoLearnedMonthX = -1f
        autoLearnedMonthY = -1f
        noActivityTicks = 0
        adDetectedTicks = 0
        caroLastStoneCount = -1
        caroStuckTicks = 0
        caroLastTapMs = 0L
        clearTickCache()
        emit(if (HelperPrefs.giveUpMode) "💀 Đang Buông xuôi..." else "▶ Đang chạy Auto v2.11...")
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

    private fun collectNodes(root: AccessibilityNodeInfo?, maxNodes: Int = 900): List<AccessibilityNodeInfo> {
        if (root == null) return emptyList()
        val list = mutableListOf<AccessibilityNodeInfo>()
        val stack = ArrayDeque<AccessibilityNodeInfo>()
        stack.add(root)
        while (stack.isNotEmpty() && list.size < maxNodes) {
            val node = stack.removeFirst()
            list.add(node)
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { stack.addLast(it) }
            }
        }
        return list
    }

    private fun nodeText(n: AccessibilityNodeInfo): String {
        nodeTextCache[n]?.let { return it }
        val t = n.text?.toString()?.trim().orEmpty()
        val d = n.contentDescription?.toString()?.trim().orEmpty()
        val out = if (t.isNotEmpty()) t else d
        nodeTextCache[n] = out
        return out
    }

    private fun combinedText(n: AccessibilityNodeInfo): String {
        combinedTextCache[n]?.let { return it }
        val t = n.text?.toString()?.trim().orEmpty()
        val d = n.contentDescription?.toString()?.trim().orEmpty()
        val out = if (t.isEmpty()) d else if (d.isEmpty() || d == t) t else "$t $d"
        combinedTextCache[n] = out
        return out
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
        boundsCache[n]?.let { return it }
        val r = Rect()
        n.getBoundsInScreen(r)
        boundsCache[n] = r
        return r
    }

    private fun realScreenSize(): Pair<Int, Int> {
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (wm != null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val b = wm.currentWindowMetrics.bounds
                if (b.width() > 0 && b.height() > 0) return Pair(b.width(), b.height())
            } else {
                val dm = DisplayMetrics()
                @Suppress("DEPRECATION")
                wm.defaultDisplay?.getRealMetrics(dm)
                if (dm.widthPixels > 0 && dm.heightPixels > 0) return Pair(dm.widthPixels, dm.heightPixels)
            }
        }
        return Pair(resources.displayMetrics.widthPixels.coerceAtLeast(1), resources.displayMetrics.heightPixels.coerceAtLeast(1))
    }

    private fun screenHeight(): Int = realScreenSize().second.coerceAtLeast(1)
    private fun screenWidth(): Int = realScreenSize().first.coerceAtLeast(1)

    private fun systemBarHeight(name: String): Int {
        val resId = resources.getIdentifier(name, "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else 0
    }

    /**
     * Quét toàn bộ cây nút trên màn hình hiện tại + thông số màn hình thật,
     * rồi copy thẳng vào bộ nhớ tạm (Clipboard) để gửi chẩn đoán lệch tọa độ.
     */
    fun dumpScreenNodesToClipboard() {
        val root = rootInActiveWindow
        if (root == null) {
            Toast.makeText(this, "⚠ Không đọc được cửa sổ hiện tại!", Toast.LENGTH_SHORT).show()
            return
        }
        val dm = resources.displayMetrics
        val (rw, rh) = realScreenSize()
        val statusH = systemBarHeight("status_bar_height")
        val navH = systemBarHeight("navigation_bar_height")
        val rootRect = boundsOf(root)
        val nodes = collectNodes(root)
        val sb = StringBuilder()
        sb.appendLine("=== PHUONG HOANG DUMP v2.8 ===")
        sb.appendLine("pkg=${root.packageName} | res=${dm.widthPixels}x${dm.heightPixels} | real=${rw}x${rh} | density=${dm.density}")
        sb.appendLine("statusBar=$statusH | navBar=$navH | rootRect=$rootRect | totalNodes=${nodes.size}")
        sb.appendLine("monthPin=(${HelperPrefs.monthPinX.toInt()}, ${HelperPrefs.monthPinY.toInt()}) | autoMonth=(${autoLearnedMonthX.toInt()}, ${autoLearnedMonthY.toInt()})")
        sb.appendLine("--- NODES ---")
        val filtered = nodes.filter { n ->
            val r = boundsOf(n)
            val txt = combinedText(n)
            r.width() > 0 && r.height() > 0 && (n.isClickable || txt.isNotEmpty() || n.viewIdResourceName != null || n.rangeInfo != null)
        }.sortedWith(compareBy<AccessibilityNodeInfo>({ boundsOf(it).top }, { boundsOf(it).left }))
        for (n in filtered.take(120)) {
            val r = boundsOf(n)
            val cls = n.className?.toString()?.substringAfterLast('.') ?: "?"
            val id = n.viewIdResourceName?.substringAfterLast('/').orEmpty()
            val txt = nodeText(n).replace('\n', ' ').take(60)
            val desc = n.contentDescription?.toString()?.replace('\n', ' ')?.take(50).orEmpty()
            val flags = buildString {
                if (n.isClickable) append('C')
                if (n.isEnabled) append('E') else append('D')
                if (n.isSelected) append('S')
                n.rangeInfo?.let { append("R(${it.min.toInt()}..${it.max.toInt()})") }
            }
            sb.append("[$flags] $cls ")
            if (id.isNotEmpty()) sb.append("#$id ")
            sb.append("(${r.left},${r.top}-${r.right},${r.bottom}) ")
            if (txt.isNotEmpty()) sb.append("txt=\"$txt\" ")
            if (desc.isNotEmpty() && desc != txt) sb.append("desc=\"$desc\"")
            sb.appendLine()
        }
        val text = sb.toString()
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("ph_dump", text))
        val msg = "🔍 Đã quét ${filtered.size} nút & copy vào Clipboard!"
        emit(msg)
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }

    /**
     * Chỉ coi là nút bấm thật nếu bản thân node hoặc cha gần nhất (tối đa 4 cấp) là clickable hoặc class Button.
     * Loại bỏ hoàn toàn nhãn chỉ số và số điểm tĩnh ở phía trên màn hình.
     */
    private fun findClickableAncestor(n: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        clickableCache[n]?.let { return it }
        if (noClickableSet.containsKey(n)) return null
        var result: AccessibilityNodeInfo? = null
        if (n.isClickable && n.isEnabled) {
            result = n
        } else if (n.className?.toString()?.contains("Button", ignoreCase = true) == true && n.isEnabled) {
            result = n
        } else {
            var cur = n.parent
            var depth = 0
            while (cur != null && depth < 4) {
                if (cur.isClickable && cur.isEnabled) { result = cur; break }
                val pCls = cur.className?.toString().orEmpty()
                if (pCls.contains("Button", ignoreCase = true) && cur.isEnabled) { result = cur; break }
                cur = cur.parent
                depth++
            }
        }
        if (result != null) clickableCache[n] = result else noClickableSet[n] = true
        return result
    }

    // ===== NHẬN BIẾT & NÉ QUẢNG CÁO (AdMob / Unity / AppLovin / IronSource / Pangle / nút Xem QC) =====
    private val AD_ID_KEYWORDS = listOf(
        "ad_view", "adview", "ad_container", "ad_banner", "banner_ad", "native_ad",
        "interstitial", "rewarded", "admob", "gms_ad", "applovin", "al_close", "al_ad",
        "ironsource", "unity_ad", "unityads", "pangle", "tt_ad", "tt_video_ad",
        "mbridge", "vungle", "adchoice", "ad_attribution", "ia_clickable", "ia_ad",
        "sponsored_badge", "install_button", "ad_cta"
    )

    private val AD_CLASS_KEYWORDS = listOf(
        "AdView", "BaseAdView", "NativeAdView", "MediaView", "AdChoicesView", "Interstitial"
    )

    private val AD_TEXT_PHRASES = listOf(
        "xem quảng cáo", "quảng cáo", "xem qc", "bỏ qua quảng cáo", "đóng quảng cáo",
        "watch ad", "watch video", "rewarded ad", "skip ad", "close ad",
        "adchoices", "test ad", "được tài trợ", "sponsored",
        "tải ngay", "cài đặt ngay", "cài đặt miễn phí", "mở ứng dụng",
        "install now", "download now", "open app", "shop now",
        "quảng cáo sẽ kết thúc", "nhận thưởng sau", "reward in"
    )

    private val AD_EXPLICIT_CLOSE_TEXTS = listOf(
        "bỏ qua quảng cáo", "skip ad", "đóng quảng cáo", "close ad", "đóng qc"
    )

    private val AD_EXPLICIT_CLOSE_IDS = listOf(
        "ia_clickable_close_button", "mbridge_iv_close", "mbridge_windwebview_close",
        "tt_video_ad_close", "tt_video_ad_close_layout", "al_close_button",
        "close_ad", "btn_close_ad", "skip_ad"
    )

    private val AD_PACKAGES = listOf(
        "com.android.vending", "com.google.android.gms.ads", "com.applovin",
        "com.ironsource", "com.unity3d.ads", "com.bytedance.sdk", "com.vungle"
    )

    private fun isAdNode(n: AccessibilityNodeInfo): Boolean {
        adNodeCache[n]?.let { return it }
        val vid = n.viewIdResourceName?.lowercase().orEmpty()
        var isAd = vid.isNotEmpty() && AD_ID_KEYWORDS.any { vid.contains(it) }
        if (!isAd) {
            val cls = n.className?.toString().orEmpty()
            isAd = cls.isNotEmpty() && AD_CLASS_KEYWORDS.any { cls.contains(it, ignoreCase = true) }
        }
        if (!isAd) {
            val rawText = combinedText(n)
            if (rawText.isNotEmpty()) {
                val low = rawText.lowercase()
                isAd = AD_TEXT_PHRASES.any { low.contains(it) } ||
                    ((low.contains(" ad") || low.contains("ads ")) &&
                        (low.contains("skip") || low.contains("close") || low.contains("watch") || low.contains("google") || low.contains("play")))
            }
        }
        adNodeCache[n] = isAd
        return isAd
    }

    private fun isAdNodeOrAncestor(n: AccessibilityNodeInfo): Boolean {
        adAncCache[n]?.let { return it }
        var cur: AccessibilityNodeInfo? = n
        var depth = 0
        var flagged = false
        while (cur != null && depth < 4) {
            if (isAdNode(cur)) { flagged = true; break }
            cur = cur.parent
            depth++
        }
        adAncCache[n] = flagged
        return flagged
    }

    private fun findAdBannerRects(nodes: List<AccessibilityNodeInfo>): List<Rect> {
        val h = screenHeight()
        val w = screenWidth()
        val rects = mutableListOf<Rect>()
        for (n in nodes) {
            val vid = n.viewIdResourceName?.lowercase().orEmpty()
            val cls = n.className?.toString().orEmpty()
            val looksBanner = (vid.isNotEmpty() && (vid.contains("banner") || vid.contains("adview") || vid.contains("ad_view") || vid.contains("ad_container"))) ||
                AD_CLASS_KEYWORDS.any { cls.contains(it, ignoreCase = true) }
            if (!looksBanner) continue
            val r = boundsOf(n)
            if (r.width() >= w * 0.45f && r.height() in 24..(h / 3)) {
                rects.add(r)
            }
        }
        return rects
    }

    private fun isPointInsideAnyRect(x: Float, y: Float, rects: List<Rect>, pad: Int = 10): Boolean {
        return rects.any { r ->
            x >= r.left - pad && x <= r.right + pad && y >= r.top - pad && y <= r.bottom + pad
        }
    }

    private fun findExplicitAdCloseButton(nodes: List<AccessibilityNodeInfo>): AccessibilityNodeInfo? {
        for (n in nodes) {
            if (!n.isEnabled) continue
            val vid = n.viewIdResourceName?.lowercase().orEmpty()
            val low = combinedText(n).lowercase()
            val isClose = (vid.isNotEmpty() && AD_EXPLICIT_CLOSE_IDS.any { vid.contains(it) }) ||
                AD_EXPLICIT_CLOSE_TEXTS.any { low.contains(it) }
            if (!isClose) continue
            val target = findClickableAncestor(n) ?: n
            if (target.isEnabled && target.isClickable) return target
        }
        return null
    }

    private fun isFullScreenAd(nodes: List<AccessibilityNodeInfo>, pkg: String): Boolean {
        if (AD_PACKAGES.any { pkg.contains(it, ignoreCase = true) }) return true
        var strongSignals = 0
        var hasAdSdkId = false
        for (n in nodes) {
            val vid = n.viewIdResourceName?.lowercase().orEmpty()
            if (vid.isNotEmpty() && (
                    vid.contains("interstitial") || vid.contains("rewarded") ||
                    vid.contains("mbridge_") || vid.contains("tt_video_ad") ||
                    vid.contains("al_ad") || vid.contains("ia_ad") ||
                    vid.contains("unityads") || vid.contains("adchoices")
                )
            ) {
                hasAdSdkId = true
                strongSignals += 2
            }
            val low = combinedText(n).lowercase()
            if (low.isNotEmpty()) {
                if (low.contains("bỏ qua quảng cáo") || low.contains("skip ad") || low.contains("đóng quảng cáo") ||
                    low.contains("quảng cáo sẽ kết thúc") || low.contains("adchoices") || low.contains("test ad") ||
                    low.contains("cài đặt miễn phí") || low.contains("reward in ")
                ) {
                    strongSignals += 2
                } else if (low.contains("quảng cáo") || low.contains("install now") || low.contains("tải ngay") || low.contains("được tài trợ")) {
                    strongSignals += 1
                }
            }
            if (strongSignals >= 3) break
        }
        if (hasAdSdkId && strongSignals >= 2) return true
        if (strongSignals >= 3) {
            // Đảm bảo không nhầm màn hình chính của game nếu chỉ có 1 nút "Xem quảng cáo" nhỏ
            val ym = readYearMonth(nodes)
            if (ym == null) return true
        }
        return false
    }

    private fun clickButton(n: AccessibilityNodeInfo?, forceGesture: Boolean = false, durationMs: Long = 75L): Boolean {
        if (n == null || !n.isEnabled) return false
        val target = findClickableAncestor(n) ?: n
        if (isAdNodeOrAncestor(target) || isAdNodeOrAncestor(n)) {
            emit("🛡 Đã chặn bấm nhầm vào quảng cáo!")
            return false
        }
        val r = boundsOf(target)
        if (!forceGesture && target.isClickable && target.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
            return true
        }
        if (r.width() > 0 && r.height() > 0) {
            return tapPoint(r.exactCenterX(), r.exactCenterY(), durationMs)
        }
        return false
    }

    private fun tapPoint(x: Float, y: Float, durationMs: Long = 75L): Boolean {
        OverlayService.onShowTapMarker?.invoke(x, y)
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, durationMs)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    /**
     * Tìm nút bấm thật (bỏ qua text tĩnh & quảng cáo), giới hạn vùng dọc từ minYRatio đến maxYRatio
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
            if (isAdNodeOrAncestor(n)) continue
            val clickable = findClickableAncestor(n) ?: continue
            if (isAdNodeOrAncestor(clickable)) continue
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
     * Tìm riêng nút hoạt động rèn 7 chỉ số và Y quan ở khu dưới màn hình (34% đến 86%),
     * tách khỏi vùng thanh đáy +1 THÁNG để không bấm nhầm.
     * Lưu ý: KHÔNG loại bỏ nút có chữ "+2" / "-1" (chỉ loại nhãn chỉ số tĩnh không có dấu +/- và không có "thể lực").
     */
    private fun findActivityButton(nodes: List<AccessibilityNodeInfo>, actLabel: String): AccessibilityNodeInfo? {
        val h = screenHeight()
        val kl = actLabel.lowercase()
        val candidates = mutableListOf<Triple<AccessibilityNodeInfo, Int, Int>>()

        for (n in nodes) {
            if (!n.isEnabled) continue
            if (isAdNodeOrAncestor(n)) continue
            val clickable = findClickableAncestor(n) ?: continue
            if (isAdNodeOrAncestor(clickable)) continue
            val r = boundsOf(clickable)
            if (r.width() <= 0 || r.height() <= 0) continue
            val cy = r.exactCenterY()
            if (cy < h * 0.34f || cy > h * 0.86f) continue
            if (r.height() > h * 0.28f) continue

            val txt = nodeText(n).lowercase()
            val desc = n.contentDescription?.toString()?.lowercase().orEmpty()
            val cDesc = clickable.contentDescription?.toString()?.lowercase().orEmpty()
            val sub = subtreeText(clickable, maxDepth = 3).lowercase()
            val full = "$txt $desc $cDesc $sub"

            if (!full.contains(kl)) continue
            val isPureStatBadge = cy < h * 0.50f &&
                !full.contains("thể lực") &&
                !full.contains("+") &&
                !full.contains("−") &&
                !full.contains("bạc") &&
                Regex("^\\D*\\d{1,3}\\D*$").matches(sub.trim())
            if (isPureStatBadge) continue

            var score = 0
            if (full.contains("thể lực")) score += 100
            if (full.contains("+") || full.contains("bạc")) score += 35
            if (txt == kl || sub.startsWith(kl)) score += 40
            if (clickable.className?.toString()?.contains("Button", ignoreCase = true) == true) score += 20
            if (cy > h * 0.52f) score += 15
            candidates.add(Triple(clickable, score, r.centerY()))
        }

        return candidates.maxWithOrNull(compareBy<Triple<AccessibilityNodeInfo, Int, Int>> { it.second }.thenBy { it.third })?.first
    }

    private fun scrollActivitiesDown(): Boolean {
        val w = screenWidth().toFloat()
        val h = screenHeight().toFloat()
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.72f)
            lineTo(w * 0.5f, h * 0.42f)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 220L)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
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
            if (isAdNodeOrAncestor(n)) return@mapNotNull null
            val clickable = findClickableAncestor(n) ?: return@mapNotNull null
            if (isAdNodeOrAncestor(clickable)) return@mapNotNull null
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
        if (monthClicksInRow >= 6) {
            monthClicksInRow = 0
            alertUser("⚠ Đã bấm +1 THÁNG 6 lần (kể cả quét lại tọa độ mới) nhưng chưa qua tháng — hãy kiểm tra bảng chờ hoặc ghim lại tâm nút +1 THÁNG.")
            return false
        }

        // Sau 2 lần bấm chưa qua tháng -> chủ động lấy lại cây màn hình mới & cập nhật tọa độ nút +1 THÁNG
        val activeNodes = if (monthClicksInRow >= 2) {
            val freshRoot = rootInActiveWindow
            if (freshRoot != null) collectNodes(freshRoot) else nodes
        } else nodes

        val adRects = findAdBannerRects(activeNodes)
        val useGesture = (monthClicksInRow >= 2)
        val tapDur = if (monthClicksInRow >= 2) 110L else 75L

        val freshMonthBtn = findMonthButton(activeNodes)
        if (freshMonthBtn != null) {
            val br = boundsOf(freshMonthBtn)
            if (br.width() > 0 && br.height() > 0) {
                autoLearnedMonthX = br.exactCenterX()
                autoLearnedMonthY = br.exactCenterY()
            }
            if (monthClicksInRow == 2 && !isPointInsideAnyRect(autoLearnedMonthX, autoLearnedMonthY, adRects)) {
                tapPoint(autoLearnedMonthX, autoLearnedMonthY, tapDur)
                emit("↻ 2 lần chưa qua tháng → quét lại tọa độ mới (${autoLearnedMonthX.toInt()}, ${autoLearnedMonthY.toInt()})")
                return true
            }
            if (clickButton(freshMonthBtn, forceGesture = useGesture, durationMs = tapDur)) {
                emit(if (useGesture) "$reason (tọa độ mới #$monthClicksInRow)" else reason)
                return true
            }
        }

        if (HelperPrefs.hasMonthPin() && monthClicksInRow <= 3 && !isPointInsideAnyRect(HelperPrefs.monthPinX, HelperPrefs.monthPinY, adRects)) {
            tapPoint(HelperPrefs.monthPinX, HelperPrefs.monthPinY, tapDur)
            emit(if (monthClicksInRow == 2) "↻ 2 lần chưa qua → thử lại tâm ghim (#$monthClicksInRow)" else "$reason (tâm ghim #$monthClicksInRow)")
            return true
        }

        val dm = resources.displayMetrics
        if (monthClicksInRow >= 3 && autoLearnedMonthX > 0f && autoLearnedMonthY > 0f && monthClicksInRow == 3 && !isPointInsideAnyRect(autoLearnedMonthX, autoLearnedMonthY, adRects)) {
            tapPoint(autoLearnedMonthX, autoLearnedMonthY, tapDur)
            emit("↻ Quét lại tọa độ đã học (#$monthClicksInRow)")
            return true
        }

        // Quét các mốc dọc thanh đáy giữa (dự phòng khi thanh điều hướng Android làm lệch nút) — NÉ quảng cáo banner đáy!
        val yRatios = floatArrayOf(0.915f, 0.942f, 0.885f, 0.900f)
        val yPick = yRatios[(monthClicksInRow - 1).coerceIn(0, yRatios.lastIndex)]
        val fx = dm.widthPixels * 0.50f
        val fy = dm.heightPixels * yPick
        if (isPointInsideAnyRect(fx, fy, adRects)) {
            emit("🛡 Né banner quảng cáo đáy — không bấm dự phòng vào vùng QC!")
            return false
        }
        tapPoint(fx, fy, tapDur)
        emit(if (monthClicksInRow == 2) "↻ 2 lần chưa qua → cập nhật tọa độ đáy (${fx.toInt()}, ${fy.toInt()})" else "$reason (đáy giữa ${(yPick * 100).toInt()}% #$monthClicksInRow)")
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

    private fun foldVi(s: String): String {
        val nfd = Normalizer.normalize(s, Normalizer.Form.NFD)
        return nfd.replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .replace('đ', 'd').replace('Đ', 'D')
            .lowercase()
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun readSubjectIndex(nodes: List<AccessibilityNodeInfo>): Int? {
        // Ưu tiên tìm trên văn bản đã chuẩn hóa NFC (tránh lỗi tách dấu tiếng Việt trên WebView)
        val rawAll = nodes.joinToString(" ") { combinedText(it) }
        val all = Normalizer.normalize(rawAll, Normalizer.Form.NFC).replace(Regex("\\s+"), " ")
        val m = Regex("Đề\\s*(\\d+)\\s*/\\s*10", RegexOption.IGNORE_CASE).find(all)
        if (m != null) {
            val idx = m.groupValues[1].toIntOrNull()?.minus(1)
            if (idx != null && idx in PaintingPaths.SUBJECTS.indices) return idx
        }
        val folded = foldVi(all)
        val mf = Regex("\\bde\\s*(\\d+)\\s*/\\s*10").find(folded)
        if (mf != null) {
            val idx = mf.groupValues[1].toIntOrNull()?.minus(1)
            if (idx != null && idx in PaintingPaths.SUBJECTS.indices) return idx
        }
        val lowAll = all.lowercase()
        val byName = PaintingPaths.SUBJECT_NAMES.indexOfFirst { lowAll.contains(it.lowercase()) }
        if (byName >= 0) return byName
        val byFoldedName = PaintingPaths.SUBJECT_NAMES.indexOfFirst { folded.contains(foldVi(it)) }
        if (byFoldedName >= 0) return byFoldedName
        val byVerse = PaintingPaths.SUBJECT_VERSES.indexOfFirst { folded.contains(foldVi(it)) }
        if (byVerse >= 0) return byVerse
        return null
    }

    /**
     * Kéo thanh trượt độ dày nét bút (#brush-size, min=2 max=8) về mức NHỎ NHẤT
     * và gọi onDone SAU KHI cử chỉ vuốt hoàn tất (tránh xung đột với nét vẽ đầu tiên).
     */
    private fun setSmallestBrushSize(nodes: List<AccessibilityNodeInfo>, onDone: () -> Unit) {
        val h = screenHeight()
        val slider = nodes.firstOrNull { n ->
            val cls = n.className?.toString().orEmpty()
            val desc = combinedText(n).lowercase()
            val r = boundsOf(n)
            r.width() > 30 && r.height() > 12 && r.exactCenterY() > h * 0.45f && (
                n.viewIdResourceName == "brush-size" ||
                desc.contains("độ dày nét bút") ||
                (n.rangeInfo != null && (desc.contains("nét") || cls.contains("SeekBar", ignoreCase = true))) ||
                cls.contains("SeekBar", ignoreCase = true)
            )
        }
        if (slider == null) {
            onDone()
            return
        }

        val minVal = slider.rangeInfo?.min ?: 2f
        try {
            val args = Bundle().apply {
                putFloat(AccessibilityNodeInfo.ACTION_ARGUMENT_PROGRESS_VALUE, minVal)
            }
            slider.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SET_PROGRESS.id, args)
        } catch (_: Exception) {}

        var finished = false
        val proceed = {
            if (!finished) {
                finished = true
                handler.postDelayed(onDone, 140L)
            }
        }

        // Vuốt gesture về mép trái thanh trượt để chắc chắn WebView cập nhật range input về min (2)
        val r = boundsOf(slider)
        if (r.width() > 24 && r.height() > 0) {
            val y = r.exactCenterY()
            val startX = (r.left + r.width() * 0.45f).coerceIn(r.left + 10f, r.right - 6f)
            val endX = (r.left + 8f).coerceAtLeast(1f)
            val dragPath = Path().apply {
                moveTo(startX, y)
                lineTo(endX, y)
            }
            val ok = dispatchGesture(
                GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(dragPath, 0, 150)).build(),
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) { proceed() }
                    override fun onCancelled(gestureDescription: GestureDescription?) { proceed() }
                },
                handler
            )
            emit("🖌 Đã chỉnh cọ nhỏ nhất (nét ${minVal.toInt()})!")
            if (!ok) proceed()
            else handler.postDelayed(proceed, 450L) // fallback an toàn nếu callback không bắn
        } else {
            emit("🖌 Đã chỉnh cọ nhỏ nhất (nét ${minVal.toInt()})!")
            proceed()
        }
    }

    /**
     * Tìm chính xác khung canvas #drawing trên màn hình Android (ưu tiên aria-label, sau đó dò hình vuông giữa Tranh mẫu và thanh công cụ).
     */
    private fun findPaintingCanvasRect(nodes: List<AccessibilityNodeInfo>): RectF {
        val w = screenWidth().toFloat()
        val h = screenHeight().toFloat()

        // 1. Khớp trực tiếp aria-label "Vùng vẽ bằng cảm ứng hoặc chuột" hoặc id "drawing"
        val direct = nodes.firstOrNull { n ->
            val desc = combinedText(n).lowercase()
            val r = boundsOf(n)
            (desc.contains("vùng vẽ") || n.viewIdResourceName == "drawing") &&
                r.width() >= w * 0.42f && r.height() >= w * 0.38f
        }
        if (direct != null) {
            return RectF(boundsOf(direct))
        }

        // 2. Đo khoảng dọc giữa "Đề X/10" / "Tranh mẫu" và hàng công cụ "Bút" / "Xóa hết" / "Nộp tranh"
        val refBottom = nodes.firstOrNull { n ->
            val d = combinedText(n).lowercase()
            (d.contains("tranh mẫu") || (d.contains("đề ") && d.contains("/10"))) && boundsOf(n).bottom > h * 0.12f
        }?.let { boundsOf(it).bottom.toFloat() } ?: (h * 0.28f)

        val toolsTop = nodes.filter { n ->
            val d = combinedText(n).lowercase()
            val r = boundsOf(n)
            r.top > refBottom + 80f && r.top < h * 0.96f &&
                (d == "bút" || d == "xóa hết" || d == "hoàn tác" || d.contains("nộp tranh") || d.contains("thêu xong"))
        }.minOfOrNull { boundsOf(it).top.toFloat() } ?: (h * 0.78f)

        // Tìm node vuông lớn nhất nằm giữa refBottom và toolsTop
        val squareCand = nodes.mapNotNull { n ->
            val r = boundsOf(n)
            val rw = r.width().toFloat()
            val rh = r.height().toFloat()
            val cy = r.exactCenterY()
            val isBetween = cy > refBottom && cy < toolsTop
            val isSquare = rw >= w * 0.45f && rw <= w * 0.98f && rh >= w * 0.42f && kotlin.math.abs(rw - rh) <= rw * 0.25f
            if (isBetween && isSquare) Pair(r, rw * rh) else null
        }.maxByOrNull { it.second }?.first

        if (squareCand != null) {
            return RectF(squareCand)
        }

        // 3. Fallback tính toán theo khoảng trống thật giữa refBottom và toolsTop
        val availH = (toolsTop - refBottom - 28f).coerceAtLeast(w * 0.45f)
        val side = minOf(w * 0.84f, availH)
        val left = (w - side) / 2f
        val top = refBottom + ((toolsTop - refBottom) - side) / 2f
        return RectF(left, top, left + side, top + side)
    }

    private fun scrollModalUp(): Boolean {
        val w = screenWidth().toFloat()
        val h = screenHeight().toFloat()
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.36f)
            lineTo(w * 0.5f, h * 0.74f)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 220L)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    fun triggerAutoPaintNow(allowScrollRetry: Boolean = true): Boolean {
        if (paintingInProgress) return true
        val root = rootInActiveWindow ?: return false
        val nodes = collectNodes(root, maxNodes = 2500)
        val subject = readSubjectIndex(nodes) ?: run {
            if (allowScrollRetry) {
                paintingInProgress = true
                emit("↻ Chưa thấy dòng Đề X/10 — cuộn lên tìm đề vẽ...")
                scrollModalUp()
                handler.postDelayed({
                    paintingInProgress = false
                    triggerAutoPaintNow(allowScrollRetry = false)
                }, 360L)
                return true
            }
            emit("Chưa thấy đề vẽ tranh (Đề X/10 hoặc tên tranh) — bấm 🔍 Quét ngay màn vẽ gửi mình xem nhé.")
            return false
        }

        paintingInProgress = true
        emit("🖌 Chuẩn bị vẽ Đề ${subject + 1}/10 (${PaintingPaths.SUBJECT_NAMES.getOrNull(subject) ?: ""})...")

        // 1. Chọn lại công cụ Bút (ưu tiên ACTION_CLICK tránh lệch tọa độ)
        findButtonByText(nodes, "Bút", exact = true, minYRatio = 0.45f)?.let {
            clickButton(it, forceGesture = false, durationMs = 80L)
        }
        handler.postDelayed({
            try {
                val nodes1 = collectNodes(rootInActiveWindow)
                findButtonByText(nodes1, "Xóa hết", exact = true, minYRatio = 0.45f)?.let {
                    clickButton(it, forceGesture = false, durationMs = 80L)
                }
                // 2. Chỉnh cọ về nhỏ nhất (#brush-size = min = 2) rồi CHỜ callback xong mới bắt đầu vẽ
                handler.postDelayed({
                    try {
                        val nodes2 = collectNodes(rootInActiveWindow)
                        setSmallestBrushSize(nodes2) {
                            val freshNodes = collectNodes(rootInActiveWindow)
                            val rect = findPaintingCanvasRect(freshNodes)
                            drawSequential(subject, rect, submitAfter = true)
                        }
                    } catch (_: Exception) {
                        paintingInProgress = false
                    }
                }, 200L)
            } catch (_: Exception) {
                paintingInProgress = false
            }
        }, 180L)
        return true
    }

    private fun drawSequential(subject: Int, rect: RectF, submitAfter: Boolean) {
        val paths = PaintingPaths.buildStrokePaths(subject, rect).filter {
            PathMeasure(it, false).length > 1f
        }
        if (paths.isEmpty()) {
            paintingInProgress = false
            emit("⚠ Đề ${subject + 1}/10 chưa tạo được nét vẽ.")
            return
        }
        paintingInProgress = true
        emit("🖌 Đang vẽ Đề ${subject + 1}/10 (${paths.size} nét · cọ nhỏ nhất)...")
        var completedCount = 0

        fun sendNext(idx: Int, retryLeft: Int = 1) {
            if (idx >= paths.size) {
                paintingInProgress = false
                emit("🖌 Vẽ xong Đề ${subject + 1}/10 ($completedCount/${paths.size} nét)!")
                if (submitAfter && completedCount > 0) {
                    handler.postDelayed({
                        val submit = findButtonByText(collectNodes(rootInActiveWindow), "Nộp tranh", "Thêu xong", minYRatio = 0.50f)
                        if (submit != null) clickButton(submit, forceGesture = false, durationMs = 95L)
                    }, 420)
                }
                return
            }
            val pLen = PathMeasure(paths[idx], false).length
            val baseDur = (pLen * 0.52f).toLong().coerceIn(90L, 300L)
            val durationMs = if (retryLeft == 0) baseDur + 80L else baseDur
            val stroke = GestureDescription.StrokeDescription(paths[idx], 0, durationMs)
            val ok = dispatchGesture(
                GestureDescription.Builder().addStroke(stroke).build(),
                object : GestureResultCallback() {
                    override fun onCompleted(gestureDescription: GestureDescription?) {
                        completedCount++
                        handler.postDelayed({ sendNext(idx + 1, 1) }, 42L)
                    }
                    override fun onCancelled(gestureDescription: GestureDescription?) {
                        if (retryLeft > 0) {
                            handler.postDelayed({ sendNext(idx, 0) }, 100L)
                        } else {
                            // Không dừng cả bức tranh chỉ vì 1 nét lỗi — vẽ tiếp các nét còn lại!
                            handler.postDelayed({ sendNext(idx + 1, 1) }, 55L)
                        }
                    }
                },
                handler
            )
            if (!ok) {
                if (retryLeft > 0) {
                    handler.postDelayed({ sendNext(idx, 0) }, 160L)
                } else {
                    handler.postDelayed({ sendNext(idx + 1, 1) }, 100L)
                }
            }
        }
        sendNext(0, 1)
    }

    /**
     * AI Caro 11x11 dùng cây AccessibilityNodeInfo dựa trên nhãn "Hàng X, cột Y".
     * Theo dõi số quân để chờ Hoàng đế đánh xong và tự chuyển sang chạm tọa độ thật nếu WebView bỏ qua ACTION_CLICK.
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
            val txt = nodeText(node).trim()
            val owner = when {
                low.contains("quân nàng") || txt == "×" || txt == "X" -> 1
                low.contains("quân hoàng đế") || txt == "○" || txt == "O" -> 2
                else -> 0
            }
            val btn = findClickableAncestor(node) ?: node
            val prev = cellMap[idx]
            if (prev == null || (prev.second == 0 && owner != 0) || (!prev.first.isClickable && btn.isClickable)) {
                cellMap[idx] = Pair(btn, owner)
            }
        }
        if (cellMap.size < 60) {
            emit("⭕ Caro: Đang tải bàn cờ (${cellMap.size}/121 ô)...")
            return false
        }

        val stoneCount = cellMap.values.count { it.second != 0 }
        val now = android.os.SystemClock.uptimeMillis()
        if (stoneCount != caroLastStoneCount) {
            caroLastStoneCount = stoneCount
            caroStuckTicks = 0
        } else {
            // Nếu mới bấm xong < 450ms -> chờ Hoàng đế phản đòn rồi mới kiểm tra lại
            if (now - caroLastTapMs < 450L) return true
            caroStuckTicks++
        }

        val empties = cellMap.filter { it.value.second == 0 && it.value.first.isEnabled }.keys.toList()
        if (empties.isEmpty()) return false

        val useGesture = caroStuckTicks >= 2
        val tapDur = if (useGesture) 95L else 75L
        val bestIdx = if (stoneCount == 0 && cellMap[60]?.second == 0) {
            60
        } else {
            val board = IntArray(n * n)
            for ((idx, pair) in cellMap) board[idx] = pair.second
            CaroSolver.pickBestMove(board, empties.toSet())
        }
        val target = cellMap[bestIdx]?.first ?: return false
        caroLastTapMs = now
        val ok = clickButton(target, forceGesture = useGesture, durationMs = tapDur)
        if (!ok) {
            val r = boundsOf(target)
            if (r.width() > 0 && r.height() > 0) {
                tapPoint(r.exactCenterX(), r.exactCenterY(), 95L)
            }
        }
        emit("⭕ Caro AI: Hàng ${bestIdx / n + 1}, cột ${bestIdx % n + 1}${if (useGesture) " (chạm lại)" else ""}")
        return true
    }

    private fun shouldForceGesture(sig: String): Boolean =
        sig == lastStepSignature && stuckHits >= 1

    private fun checkStuckSignature(sig: String): Boolean {
        if (sig == lastStepSignature) {
            stuckHits++
            if (stuckHits == 2) {
                emit("↻ Bấm 2 lần chưa qua màn ($sig) → quét lại tọa độ mới!")
                return false
            }
            if (stuckHits >= 6) {
                stuckHits = 0
                alertUser("⚠ Đã bấm lặp 6 lần (kể cả quét lại tọa độ mới) nhưng chưa qua màn ($sig) — đã tạm dừng để bạn kiểm tra.")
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
        val nodes = collectNodes(root)

        // 0. Nhận biết & NÉ QUẢNG CÁO toàn màn hình / redirect CH Play (tuyệt đối không bấm vào thân QC!)
        if (isFullScreenAd(nodes, pkg)) {
            adDetectedTicks++
            val closeAd = findExplicitAdCloseButton(nodes)
            if (closeAd != null && closeAd.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                adDetectedTicks = 0
                emit("🛡 Phát hiện quảng cáo → Đã bấm nút đóng quảng cáo an toàn!")
                return
            }
            if (adDetectedTicks == 1 || adDetectedTicks % 6 == 0) {
                emit("🛡 Phát hiện quảng cáo — đang né, không bấm vào!")
            }
            if (adDetectedTicks == 16) {
                postAlertNotification("🛡 Đang có quảng cáo — hãy tự bấm dấu × để tiếp tục Auto.")
            }
            return
        }
        adDetectedTicks = 0

        if (HelperPrefs.targetPackage.isNotBlank() && pkg != HelperPrefs.targetPackage) {
            return
        }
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

        // 1c. Caro ngự uyển (XO 11x11) — quét đủ 2500 nút để không cắt mất 121 ô cờ ở cuối cây DOM
        val isCaroScreen = joinedDesc.contains("caro ngự uyển") ||
            joinedDesc.contains("bàn caro 11 hàng 11 cột") ||
            joinedDesc.contains("xin khép ván cờ") ||
            joinedDesc.contains("quân hoàng đế")
        if (isCaroScreen) {
            val caroNodes = collectNodes(root, maxNodes = 2500)
            val endBtn = findButtonByText(caroNodes, "Tiếp tục", exact = true, minYRatio = 0.65f)
            if (endBtn != null) {
                caroLastStoneCount = -1
                caroStuckTicks = 0
                clickButton(endBtn, forceGesture = false)
                emit("⭕ Caro xong ván → Tiếp tục!")
                return
            }
            if (!HelperPrefs.autoCaro) {
                alertUser("⭕ GẶP CARO NGỰ UYỂN! Mời bạn vào đánh.")
                return
            }
            tryPlayCaro(caroNodes)
            return
        } else if (caroLastStoneCount != -1) {
            caroLastStoneCount = -1
            caroStuckTicks = 0
        }

        // 2. Tự vẽ tranh (Đề X/10) — tự chỉnh cọ nhỏ nhất + quét khung canvas thật
        val isPaintScreen = joinedDesc.contains("tranh mẫu") ||
            joinedDesc.contains("giấy họa") ||
            joinedDesc.contains("khung thêu") ||
            joinedDesc.contains("vùng vẽ")
        if (HelperPrefs.autoPaint && isPaintScreen && readSubjectIndex(nodes) != null) {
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
            clickButton(btn, forceGesture = false)
            if (!HelperPrefs.giveUpMode) {
                alertUser("Không được sủng ở Hoa khôi T6! Bật Buông xuôi nếu muốn tự tụt HP về 0.")
            }
            return
        }

        // 3b. Réo báo Du hồ, Thị tẩm, Yêu phi, Bạch nguyệt quang, Đánh đàn & các SK đặc biệt khác
        if (checkSpecialEventAlert(nodes, joinedDesc)) {
            return
        }

        // 4. Xác nhận Skip miễn phí Hoa khôi (ưu tiên ACTION_CLICK tránh lệch tọa độ)
        if (HelperPrefs.autoFashionSkip) {
            findButtonByText(nodes, "Bỏ qua miễn phí", exact = true, minYRatio = 0.25f)?.let {
                clickButton(it, forceGesture = false)
                emit("Hoa khôi T6: Xác nhận bỏ qua miễn phí.")
                return
            }
            findButtonByText(nodes, "Skip", exact = false, maxYRatio = 0.35f)?.let {
                clickButton(it, forceGesture = false)
                emit("Hoa khôi T6: Bấm Skip miễn phí.")
                return
            }
        }

        // 4b. Lời mời Hoa khôi (fashion-accept), màn khen (fashion-praise), màn xướng danh (fashion-next)
        if (HelperPrefs.autoFashionDress) {
            findButtonByText(nodes, "Tham gia lễ hội", exact = true, minYRatio = 0.45f)?.let {
                resetDressState()
                clickButton(it, forceGesture = false)
                emit("Hoa khôi T6: Vào phối đồ dự hội!")
                return
            }
            findButtonByText(
                nodes,
                "Nghe tiếp", "Nghe xướng danh", "Bắt đầu xướng danh",
                "Nghe ban thưởng", "Nghe lời hoàng đế", "Tạ ơn · Lui về",
                "Nghe xướng danh Á khôi", "Xướng tên tiếp",
                exact = false,
                minYRatio = 0.55f
            )?.let {
                clickButton(it, forceGesture = false)
                emit("Hoa khôi T6: \"${subtreeText(it).take(22)}\"")
                return
            }
        }

        // 5. Tự phối đồ Hoa khôi T6 theo tổ hợp (Y phục × Trang sức) — ưu tiên ACTION_CLICK (không lệch tọa độ!)
        if (HelperPrefs.autoFashionDress && joinedDesc.contains("phối đồ dự hội")) {
            val isFitMet = joinedDesc.contains("✓ đủ điều kiện") ||
                (joinedDesc.contains("đủ điều kiện") && !joinedDesc.contains("chưa đủ điều kiện"))
            val enterBtn = findButtonByText(nodes, "Tham gia", exact = true, minYRatio = 0.55f)
            if (isFitMet && enterBtn != null && enterBtn.isEnabled) {
                clickButton(enterBtn, forceGesture = false)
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

            val robeTab = findShortBtn("Y phục", minY = 0.20f, maxY = 0.80f, maxLen = 18)
            val hairTab = findShortBtn("Trang sức", minY = 0.20f, maxY = 0.80f, maxLen = 18)
            val prevPage = findShortBtn("‹", "Trang trước", minY = 0.40f, maxY = 0.96f, maxLen = 22)
            val nextPage = findShortBtn("›", "Trang sau", minY = 0.40f, maxY = 0.96f, maxLen = 22)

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
                ?.takeIf { it > h * 0.18f && it < h * 0.82f } ?: (h * 0.34f)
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
                if (r.height() > h * 0.28f) return@mapNotNull null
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
                        clickButton(robeTab, forceGesture = false)
                        emit("Hoa khôi T6: Về tab Y phục...")
                        return
                    }
                    if (!atFirstPage && prevPage != null && dressPageSteps < 6) {
                        dressPageSteps++
                        clickButton(prevPage, forceGesture = false)
                        return
                    }
                    dressPageSteps = 0
                    dressMode = "pick_robe"
                }
                "rewind_hair" -> {
                    if (!onHairPage && hairTab != null) {
                        clickButton(hairTab, forceGesture = false)
                        emit("Hoa khôi T6: Sang tab Trang sức...")
                        return
                    }
                    if (!atFirstPage && prevPage != null && dressPageSteps < 6) {
                        dressPageSteps++
                        clickButton(prevPage, forceGesture = false)
                        return
                    }
                    dressPageSteps = 0
                    triedHairs.clear()
                    dressMode = "scan_hair"
                }
            }

            if (dressMode == "pick_robe") {
                if (!onRobePage && robeTab != null) {
                    clickButton(robeTab, forceGesture = false)
                    return
                }
                if (dressRobeCount < 12) {
                    val nextRobe = itemNodes.firstOrNull { !triedRobes.contains(itemKey(it)) }
                    if (nextRobe != null) {
                        val key = itemKey(nextRobe)
                        triedRobes.add(key)
                        dressRobeCount++
                        dressPageSteps = 0
                        clickButton(nextRobe, forceGesture = false)
                        dressMode = "rewind_hair"
                        emit("Hoa khôi T6: Thử Y phục #$dressRobeCount \"${key.take(18)}\"")
                        return
                    }
                    if (!atLastPage && nextPage != null && dressPageSteps < 6) {
                        dressPageSteps++
                        clickButton(nextPage, forceGesture = false)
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
                    clickButton(hairTab, forceGesture = false)
                    return
                }
                if (triedHairs.size < 16) {
                    val nextHair = itemNodes.firstOrNull { !triedHairs.contains(itemKey(it)) }
                    if (nextHair != null) {
                        val key = itemKey(nextHair)
                        triedHairs.add(key)
                        clickButton(nextHair, forceGesture = false)
                        emit("Hoa khôi T6: Phối Trang sức \"${key.take(18)}\"")
                        return
                    }
                    if (!atLastPage && nextPage != null && dressPageSteps < 6) {
                        dressPageSteps++
                        clickButton(nextPage, forceGesture = false)
                        return
                    }
                }
                dressPageSteps = 0
                dressMode = "rewind_robe"
                if (robeTab != null) clickButton(robeTab, forceGesture = false)
                return
            }
            return
        }

        // 6. Sự kiện có % ("Thuận lợi XX%") -> CHỈ bấm nút thật clickable nhỏ gọn (tránh bấm nhầm khung lớn!)
        val chH = screenHeight()
        val chW = screenWidth()
        val pctRegex = Regex("(\\d{1,3})\\s*%")
        val choiceNodes = nodes.mapNotNull { n ->
            if (!n.isEnabled) return@mapNotNull null
            if (isAdNodeOrAncestor(n)) return@mapNotNull null
            val clickable = findClickableAncestor(n) ?: return@mapNotNull null
            if (!clickable.isEnabled) return@mapNotNull null
            if (isAdNodeOrAncestor(clickable)) return@mapNotNull null
            val r = boundsOf(clickable)
            if (r.width() < 24 || r.height() < 18) return@mapNotNull null
            if (r.height() > chH * 0.28f || r.width() > chW * 0.98f) return@mapNotNull null
            val txt = combinedText(n)
            val m = pctRegex.find(txt) ?: return@mapNotNull null
            val pct = m.groupValues[1].toIntOrNull() ?: return@mapNotNull null
            if (pct > 100) return@mapNotNull null
            Triple(clickable, pct, r.width().toLong() * r.height().toLong())
        }
            .sortedBy { it.third }
            .distinctBy { boundsOf(it.first).toShortString() }

        if (choiceNodes.isNotEmpty()) {
            val pick = if (HelperPrefs.giveUpMode) choiceNodes.minByOrNull { it.second }!!
            else choiceNodes.maxByOrNull { it.second }!!
            val sig = "choice:${pick.second}"
            val force = shouldForceGesture(sig)
            if (checkStuckSignature(sig)) return
            clickButton(pick.first, forceGesture = force, durationMs = if (force) 105L else 75L)
            emit(if (HelperPrefs.giveUpMode) "💀 Buông xuôi: Chọn ${pick.second}%" else "Sự kiện: Chọn ${pick.second}% cao nhất")
            return
        }

        // 6a. Sự kiện thi họa (Hội họa nội đình / Đặc tuyển / Đại khảo): luôn ưu tiên THI thay vì "Đứng xem"
        if (!HelperPrefs.giveUpMode && HelperPrefs.autoPaint) {
            findButtonByText(
                nodes,
                "Nhận giấy, dự thi", "Xin dự thi họa", "Thi họa để thăng phẩm",
                exact = false,
                minYRatio = 0.25f
            )?.let {
                val sig = "exam:${nodeText(it)}"
                val force = shouldForceGesture(sig)
                if (checkStuckSignature(sig)) return
                noActivityTicks = 0
                clickButton(it, forceGesture = force, durationMs = if (force) 105L else 75L)
                emit("🖌 Thi họa: Chọn \"${nodeText(it).take(26)}\" (tự vẽ luôn!)")
                return
            }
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
                val sig = "skip:${nodeText(it)}"
                val force = shouldForceGesture(sig)
                if (checkStuckSignature(sig)) return
                noActivityTicks = 0
                clickButton(it, forceGesture = force, durationMs = if (force) 105L else 75L)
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
                val sig = "skipbox:${nodeText(chestBtn)}"
                val force = shouldForceGesture(sig)
                if (checkStuckSignature(sig)) return
                noActivityTicks = 0
                if (clickButton(chestBtn, forceGesture = force, durationMs = if (force) 105L else 75L)) {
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
                noActivityTicks = 0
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

        // 9b. CHỈ qua tháng khi thể lực chắc chắn về 0 (hoặc không đọc được thể lực và đã bấm đủ 5 lượt rèn)
        val stamina = readStamina(nodes)
        if (stamina == 0 || (stamina == null && activityClicksSinceMonth >= 5)) {
            noActivityTicks = 0
            clickNextMonth(nodes, "Hết thể lực → +1 THÁNG")
            return
        }

        // 10. HP < 40 -> bấm nút Y quan phía dưới (khóa/hết bạc tự bỏ qua)
        val hp = findStatValue(nodes, "sức khỏe")
        if (hp != null && hp < HelperPrefs.hpThreshold) {
            val treatBtn = findActivityButton(nodes, "Y quan")
            if (treatBtn != null && clickButton(treatBtn)) {
                activityClicksSinceMonth++
                noActivityTicks = 0
                emit("HP $hp < ${HelperPrefs.hpThreshold} → Y quan (${if (stamina != null) "TL $stamina" else "$activityClicksSinceMonth/5"})")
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
            noActivityTicks = 0
            val pick = candidates.minByOrNull { it.second }!!
            if (clickButton(pick.third)) {
                activityClicksSinceMonth++
                emit("Rèn ${pick.first.actLabel} (${pick.first.label}: ${if (pick.second == 999) "?" else pick.second}) · ${if (stamina != null) "TL $stamina" else "$activityClicksSinceMonth/5"}")
                return
            }
        }

        // 12. CHỐNG BỎ THÁNG SỚM: nếu vẫn còn thể lực (> 0) thì KHÔNG bấm +1 THÁNG!
        noActivityTicks++
        if (stamina != null && stamina > 0) {
            if (noActivityTicks == 3 || noActivityTicks == 6) {
                scrollActivitiesDown()
                emit("↻ Còn $stamina thể lực — cuộn tìm nút rèn điểm...")
                return
            }
            if (noActivityTicks >= 10) {
                noActivityTicks = 0
                alertUser("⚠ Còn $stamina thể lực nhưng chưa thấy nút rèn điểm (tránh bỏ tháng làm hụt điểm). Hãy kéo xuống khu rèn hoặc bấm 🔍 Quét!")
                return
            }
            emit("⏳ Đang chờ nút rèn hiện ra (còn $stamina thể lực)...")
            return
        }

        // Khi không đọc được thể lực: chờ 2 nhịp để tránh bấm +1 THÁNG lúc màn đang chuyển cảnh nhưng vẫn nhanh gọn
        if (noActivityTicks < 2) {
            emit("⏳ Đang chờ màn hình ổn định ($noActivityTicks/2)...")
            return
        }
        noActivityTicks = 0
        clickNextMonth(nodes, "Hết thể lực → +1 THÁNG")
    }
}
