package com.phuonghoang.helper

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var txtStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        HelperPrefs.load(this)

        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 56, 48, 64)
        }

        val title = TextView(this).apply {
            text = "Phượng Hoàng Trợ Lý (Android)"
            textSize = 20f
            setPadding(0, 0, 0, 12)
        }
        val subtitle = TextView(this).apply {
            text = "Dùng AccessibilityService & nút nổi cho bản game tải từ CH Play. Không can thiệp APK gốc."
            textSize = 13f
            setPadding(0, 0, 0, 28)
        }

        txtStatus = TextView(this).apply {
            textSize = 13f
            setPadding(0, 0, 0, 24)
        }

        fun makeLabeledInput(label: String, value: String, numeric: Boolean = false): EditText {
            root.addView(TextView(this).apply { text = label; textSize = 12.5f })
            return EditText(this).apply {
                setText(value)
                if (numeric) inputType = InputType.TYPE_CLASS_NUMBER
                root.addView(this)
            }
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(txtStatus)

        val inPkg = makeLabeledInput("Package name của game (để trống = chạy trên app đang mở):", HelperPrefs.targetPackage)
        val inYear = makeLabeledInput("Năm đích (0 = không giới hạn):", HelperPrefs.targetYear.toString(), true)
        val inMonth = makeLabeledInput("Tháng đích (1–12, chỉnh sau 6 tháng đầu):", HelperPrefs.targetMonth.toString(), true)
        val inHp = makeLabeledInput("Ngưỡng Y quan (HP <):", HelperPrefs.hpThreshold.toString(), true)
        val inDelay = makeLabeledInput("Tốc độ giữa các bước (ms):", HelperPrefs.delayMs.toString(), true)

        fun makeCheck(label: String, checked: Boolean): CheckBox {
            return CheckBox(this).apply {
                text = label
                isChecked = checked
                root.addView(this)
            }
        }

        val chk7 = makeCheck("⚖️ Dàn đều cả 7 tiêu chí (gồm Công trạng / Uy danh / Ân điển)", HelperPrefs.balance7Stats)
        val chkFast = makeCheck("⚡ Bấm thẳng +1 THÁNG (bỏ qua rèn luyện)", HelperPrefs.fastMonthOnly)
        val chkPaint = makeCheck("🖌 Tự vẽ tranh 10/10 đề & nộp", HelperPrefs.autoPaint)
        val chkChests = makeCheck("🎁 Bỏ qua nhanh rương đồ & quà", HelperPrefs.autoSkipChests)
        val chkDress = makeCheck("T6 tự phối đồ thi Hoa khôi", HelperPrefs.autoFashionDress)
        val chkSkipCg = makeCheck("Tự bấm Skip miễn phí cảnh Hoa khôi", HelperPrefs.autoFashionSkip)
        val chkFish = makeCheck("🎣 Có Câu cá → thông báo & dừng", HelperPrefs.alertFishing)
        val chkSound = makeCheck("Chuông báo khi được sủng / câu cá", HelperPrefs.soundAlert)

        val btnSave = Button(this).apply {
            text = "Lưu cấu hình"
            setOnClickListener {
                HelperPrefs.targetPackage = inPkg.text.toString().trim()
                HelperPrefs.targetYear = inYear.text.toString().toIntOrNull()?.coerceAtLeast(0) ?: 1
                HelperPrefs.targetMonth = inMonth.text.toString().toIntOrNull()?.coerceIn(1, 12) ?: 6
                HelperPrefs.hpThreshold = inHp.text.toString().toIntOrNull()?.coerceIn(5, 95) ?: 40
                HelperPrefs.delayMs = inDelay.text.toString().toLongOrNull()?.coerceAtLeast(250L) ?: 520L
                HelperPrefs.balance7Stats = chk7.isChecked
                HelperPrefs.fastMonthOnly = chkFast.isChecked
                HelperPrefs.autoPaint = chkPaint.isChecked
                HelperPrefs.autoSkipChests = chkChests.isChecked
                HelperPrefs.autoFashionDress = chkDress.isChecked
                HelperPrefs.autoFashionSkip = chkSkipCg.isChecked
                HelperPrefs.alertFishing = chkFish.isChecked
                HelperPrefs.soundAlert = chkSound.isChecked
                HelperPrefs.save(this@MainActivity)
                Toast.makeText(this@MainActivity, "Đã lưu cấu hình!", Toast.LENGTH_SHORT).show()
            }
        }

        val btnOverlayPerm = Button(this).apply {
            text = "1. Cấp quyền Hiển thị trên ứng dụng khác"
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    startActivity(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        )
                    )
                } else {
                    Toast.makeText(this@MainActivity, "Đã có quyền Overlay!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val btnAccPerm = Button(this).apply {
            text = "2. Bật Dịch vụ Trợ năng (Accessibility)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        val btnStart = Button(this).apply {
            text = "3. Bật nút nổi & Mở game chơi"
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
                    Toast.makeText(this@MainActivity, "Đã bật nút nổi! Hãy mở game Phượng Hoàng Trùng Sinh.", Toast.LENGTH_LONG).show()
                }
            }
        }

        root.addView(btnSave)
        root.addView(btnOverlayPerm)
        root.addView(btnAccPerm)
        root.addView(btnStart)

        scroll.addView(root)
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
        txtStatus.text = "Trạng thái:\n" +
            "• Quyền Overlay: ${if (hasOverlay) "✓ Đã bật" else "✕ Chưa bật"}\n" +
            "• Dịch vụ Trợ năng: ${if (hasAcc) "✓ Đã bật" else "✕ Chưa bật"}"
    }
}
