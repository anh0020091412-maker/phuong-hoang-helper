package com.phuonghoang.helper

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var txtOverlayBadge: TextView
    private lateinit var txtAccBadge: TextView
    private lateinit var txtPinStatus: TextView

    private val bgDark = "#180D0F"
    private val cardBg = "#271517"
    private val gold = "#E3BC67"
    private val goldSoft = "#F3D388"
    private val ivory = "#FBF3E4"
    private val muted = "#CBBAA3"

    private fun cardDrawable(fill: String = cardBg, stroke: String = "#5E4326", radius: Float = 36f): GradientDrawable =
        GradientDrawable().apply {
            setColor(Color.parseColor(fill))
            cornerRadius = radius
            setStroke(2, Color.parseColor(stroke))
        }

    private fun makeCard(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        background = cardDrawable()
        setPadding(40, 36, 40, 36)
        layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = 32 }
    }

    private fun sectionTitle(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 15f
        paint.isFakeBoldText = true
        setTextColor(Color.parseColor(goldSoft))
        setPadding(0, 0, 0, 18)
    }

    private fun goldBtn(label: String, fill: String = "#C9973E", fg: String = "#24130F", stroke: String = gold): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            textSize = 14f
            paint.isFakeBoldText = true
            setTextColor(Color.parseColor(fg))
            background = cardDrawable(fill, stroke, 28f)
            setPadding(28, 22, 28, 22)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 16 }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HelperPrefs.load(this)
        window.statusBarColor = Color.parseColor(bgDark)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.parseColor(bgDark))
        }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 28, 36, 64)
        }

        // ===== ẢNH BÌA PHƯỢNG HOÀNG CỔ PHONG =====
        val hero = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (resources.displayMetrics.widthPixels * 0.50f).toInt().coerceIn(380, 560)
            ).apply { bottomMargin = 32 }
            background = cardDrawable("#2A1215", gold, 40f)
            clipToOutline = true
        }
        val bannerImg = ImageView(this).apply {
            setImageResource(R.drawable.phoenix_banner)
            scaleType = ImageView.ScaleType.CENTER_CROP
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val gradientOverlay = FrameLayout(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.TRANSPARENT, Color.parseColor("#B8160A0C"))
            )
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        val heroTextWrap = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            setPadding(38, 20, 38, 30)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
        }
        val verName = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "2.1.0"
        } catch (_: Exception) {
            "2.1.0"
        }

        val badge = TextView(this).apply {
            text = "PHIÊN BẢN $verName · ACCESSIBILITY"
            textSize = 11f
            paint.isFakeBoldText = true
            setTextColor(Color.parseColor(goldSoft))
        }
        val appTitle = TextView(this).apply {
            text = "Phượng Hoàng Trợ Lý"
            textSize = 23f
            paint.isFakeBoldText = true
            setTextColor(Color.parseColor(ivory))
        }
        val appSub = TextView(this).apply {
            text = "Tự rèn 7 chỉ số · Vẽ tranh 10/10 đề · Hoa khôi T6 · Không sửa APK gốc"
            textSize = 12f
            setTextColor(Color.parseColor("#E8D8C2"))
        }
        heroTextWrap.addView(badge)
        heroTextWrap.addView(appTitle)
        heroTextWrap.addView(appSub)
        hero.addView(bannerImg)
        hero.addView(gradientOverlay)
        hero.addView(heroTextWrap)
        page.addView(hero)

        // ===== CARD 1: TRẠNG THÁI & QUYỀN =====
        val permCard = makeCard()
        permCard.addView(sectionTitle("1. Trạng thái & Cấp quyền"))

        txtOverlayBadge = TextView(this).apply { textSize = 13f; setPadding(0, 4, 0, 6) }
        txtAccBadge = TextView(this).apply { textSize = 13f; setPadding(0, 4, 0, 6) }
        txtPinStatus = TextView(this).apply { textSize = 12.5f; setTextColor(Color.parseColor(muted)); setPadding(0, 4, 0, 12) }
        permCard.addView(txtOverlayBadge)
        permCard.addView(txtAccBadge)
        permCard.addView(txtPinStatus)

        permCard.addView(goldBtn("Cấp quyền Hiển thị trên ứng dụng khác", "#4B1E23", ivory, gold).apply {
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                } else {
                    Toast.makeText(this@MainActivity, "Đã bật quyền Overlay!", Toast.LENGTH_SHORT).show()
                }
            }
        })
        permCard.addView(goldBtn("Bật Dịch vụ Trợ năng (Accessibility)", "#4B1E23", ivory, gold).apply {
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })
        page.addView(permCard)

        // ===== CARD 2: CÀI ĐẶT CHẠY =====
        val cfgCard = makeCard()
        cfgCard.addView(sectionTitle("2. Cấu hình Auto T1–T6+"))

        fun labeledInput(label: String, value: String, numeric: Boolean = false): EditText {
            cfgCard.addView(TextView(this).apply {
                text = label
                textSize = 12f
                setTextColor(Color.parseColor(muted))
                setPadding(0, 14, 0, 4)
            })
            return EditText(this).apply {
                setText(value)
                setTextColor(Color.parseColor(ivory))
                setHintTextColor(Color.parseColor("#8A7664"))
                background = cardDrawable("#1B0F11", "#6E5232", 18f)
                setPadding(24, 18, 24, 18)
                textSize = 13.5f
                if (numeric) inputType = InputType.TYPE_CLASS_NUMBER
                cfgCard.addView(this)
            }
        }

        val inPkg = labeledInput("Package name của game (CH Play):", HelperPrefs.targetPackage)
        val inYear = labeledInput("Năm đích (0 = chạy tự do):", HelperPrefs.targetYear.toString(), true)
        val inMonth = labeledInput("Tháng đích (1–12, chỉnh sau 6 tháng đầu):", HelperPrefs.targetMonth.toString(), true)
        val inHp = labeledInput("Ngưỡng Y quan (HP <):", HelperPrefs.hpThreshold.toString(), true)
        val inDelay = labeledInput("Tốc độ giữa các bước (ms):", HelperPrefs.delayMs.toString(), true)

        fun makeCheck(label: String, checked: Boolean): CheckBox = CheckBox(this).apply {
            text = label
            isChecked = checked
            setTextColor(Color.parseColor(ivory))
            textSize = 13f
            setPadding(8, 12, 8, 8)
            cfgCard.addView(this)
        }

        val chk7 = makeCheck("⚖️ Dàn đều cả 7 tiêu chí (chỉ bấm nút phía dưới)", HelperPrefs.balance7Stats)
        val chkFast = makeCheck("⚡ Bấm thẳng +1 THÁNG (bỏ qua rèn luyện)", HelperPrefs.fastMonthOnly)
        val chkSkipNoRate = makeCheck("Bỏ qua an toàn SK không có %", HelperPrefs.autoSkipNoRate)
        val chkPaint = makeCheck("🖌 Tự vẽ tranh 10/10 đề & nộp", HelperPrefs.autoPaint)
        val chkCaro = makeCheck("⭕ Tự chơi XO (Caro ngự uyển 11×11)", HelperPrefs.autoCaro)
        val chkChests = makeCheck("🎁 Bỏ qua nhanh rương đồ & quà", HelperPrefs.autoSkipChests)
        val chkDress = makeCheck("T6 tự phối đồ thi Hoa khôi", HelperPrefs.autoFashionDress)
        val chkSkipCg = makeCheck("Tự bấm Skip miễn phí cảnh Hoa khôi", HelperPrefs.autoFashionSkip)
        val chkAutoFish = makeCheck("🎣 Tự hỗ trợ câu cá (canh ô vàng 45–55%)", HelperPrefs.autoFish)
        val chkFish = makeCheck("🎣 Tắt tự câu thì réo chuông báo Câu cá", HelperPrefs.alertFishing)
        val chkRoute = makeCheck("🔔 Réo to khi gặp Du hồ / Thị tẩm / Yêu phi / Bạch nguyệt quang / SK đặc biệt", HelperPrefs.alertRouteEvents)
        val chkSound = makeCheck("Chuông réo + rung + thông báo nổi ưu tiên cao", HelperPrefs.soundAlert)

        cfgCard.addView(goldBtn("Lưu cấu hình", "#3A2218", goldSoft, gold).apply {
            setOnClickListener {
                HelperPrefs.targetPackage = inPkg.text.toString().trim()
                HelperPrefs.targetYear = inYear.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 1
                HelperPrefs.targetMonth = inMonth.text.toString().toIntOrNull()?.coerceIn(1, 12) ?: 6
                HelperPrefs.hpThreshold = inHp.text.toString().toIntOrNull()?.coerceIn(5, 95) ?: 40
                HelperPrefs.delayMs = inDelay.text.toString().toLongOrNull()?.coerceAtLeast(250L) ?: 520L
                HelperPrefs.balance7Stats = chk7.isChecked
                HelperPrefs.fastMonthOnly = chkFast.isChecked
                HelperPrefs.autoSkipNoRate = chkSkipNoRate.isChecked
                HelperPrefs.autoPaint = chkPaint.isChecked
                HelperPrefs.autoCaro = chkCaro.isChecked
                HelperPrefs.autoSkipChests = chkChests.isChecked
                HelperPrefs.autoFashionDress = chkDress.isChecked
                HelperPrefs.autoFashionSkip = chkSkipCg.isChecked
                HelperPrefs.autoFish = chkAutoFish.isChecked
                HelperPrefs.alertFishing = chkFish.isChecked
                HelperPrefs.alertRouteEvents = chkRoute.isChecked
                HelperPrefs.soundAlert = chkSound.isChecked
                HelperPrefs.save(this@MainActivity)
                Toast.makeText(this@MainActivity, "Đã lưu cấu hình v$verName!", Toast.LENGTH_SHORT).show()
            }
        })
        page.addView(cfgCard)

        // ===== CARD 3: KHỞI CHẠY =====
        val runCard = makeCard()
        runCard.addView(sectionTitle("3. Bật nút nổi & Vào game"))
        runCard.addView(TextView(this).apply {
            text = "Sau khi mở game, chạm biểu tượng Phượng Hoàng tròn ở cạnh màn hình. Nếu máy có tỉ lệ lạ, bấm \"📍 Ghim tâm nút +1 THÁNG\" trong bảng nổi."
            textSize = 12f
            setTextColor(Color.parseColor(muted))
            setPadding(0, 0, 0, 8)
        })
        runCard.addView(goldBtn("▶ Bật nút nổi & Mở Phượng Hoàng Trùng Sinh", "#C9973E", "#24130F", goldSoft).apply {
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Cần cấp quyền Overlay trước!", Toast.LENGTH_LONG).show()
                    return@setOnClickListener
                }
                val svcIntent = Intent(this@MainActivity, OverlayService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svcIntent)
                else startService(svcIntent)

                val pkg = HelperPrefs.targetPackage.ifBlank { HelperPrefs.DEFAULT_TARGET_PACKAGE }
                val launch = packageManager.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    startActivity(launch)
                } else {
                    Toast.makeText(this@MainActivity, "Đã bật nút nổi! Hãy mở game từ màn hình chính.", Toast.LENGTH_LONG).show()
                }
            }
        })
        page.addView(runCard)

        scroll.addView(page)
        setContentView(scroll)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun refreshStatus() {
        val hasOverlay = Settings.canDrawOverlays(this)
        val hasAcc = GameAccessibilityService.instance != null
        txtOverlayBadge.text = "• Quyền Overlay: ${if (hasOverlay) "✓ Đã bật" else "✕ Chưa bật"}"
        txtOverlayBadge.setTextColor(Color.parseColor(if (hasOverlay) "#86EFAC" else "#FCA5A5"))
        txtAccBadge.text = "• Dịch vụ Trợ năng: ${if (hasAcc) "✓ Đã bật" else "✕ Chưa bật"}"
        txtAccBadge.setTextColor(Color.parseColor(if (hasAcc) "#86EFAC" else "#FCA5A5"))
        txtPinStatus.text = if (HelperPrefs.hasMonthPin())
            "• Tâm ghim +1 THÁNG: Đã lưu (${HelperPrefs.monthPinX.toInt()}, ${HelperPrefs.monthPinY.toInt()})"
        else
            "• Tâm ghim +1 THÁNG: Tự động quét thanh đáy (chưa cần ghim)"
    }
}
