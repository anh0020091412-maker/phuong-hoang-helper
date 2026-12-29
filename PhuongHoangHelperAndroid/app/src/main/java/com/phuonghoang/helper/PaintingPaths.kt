package com.phuonghoang.helper

import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.RectF
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

object PaintingPaths {
    val SUBJECT_NAMES: List<String> = listOf(
        "Trúc bên hiên",
        "Sen đầu hạ",
        "Núi và trăng",
        "Mai đón xuân",
        "Cánh bướm",
        "Quạt ngắm hoa",
        "Đèn lồng đêm hội",
        "Cá chép vượt sóng",
        "Hạc bên đầm",
        "Bình ngọc cắm cành"
    )

    // Câu gợi ý của 10 đề (trích nguyên văn từ Wh[i].verse trong game/painting.mjs)
    val SUBJECT_VERSES: List<String> = listOf(
        "cành trúc thẳng",
        "hoa sen mở cánh",
        "trăng tròn ở xa",
        "cành mai, ba đóa hoa",
        "hai cánh cân xứng",
        "chiếc quạt xòe",
        "đèn lồng tròn",
        "cá chép cong mình",
        "hạc thanh mảnh",
        "bình cổ thanh nhã"
    )

    val SUBJECTS: List<List<String>> = listOf(
        listOf("M145 275 Q154 175 163 45", "M190 275 Q181 185 204 95", "M148 240 L158 241 M153 190 L162 190 M157 141 L167 143 M161 92 L171 93", "M154 183 Q111 163 90 126 M153 183 Q104 190 73 175 M160 130 Q203 109 224 69 M160 129 Q194 144 233 126", "M104 150 Q79 112 75 97 M114 160 Q83 151 67 139 M192 117 Q206 82 215 76 M195 137 Q224 155 246 151", "M194 222 Q234 193 255 177 M191 221 Q231 237 261 225"),
        listOf("M160 260 Q157 213 163 174", "M163 178 Q123 138 162 85 Q204 137 163 178 Z", "M158 178 Q103 173 97 121 Q145 124 158 178 Z", "M167 178 Q217 175 229 123 Q183 123 167 178 Z", "M155 179 Q105 204 76 162 Q121 152 155 179 Z", "M168 179 Q214 204 248 162 Q204 151 168 179 Z", "M162 246 Q119 208 79 237 Q109 267 162 246 Z", "M50 277 Q108 266 146 278 M182 278 Q228 268 275 278"),
        listOf("M45 236 L114 119 L176 236 M116 236 L201 92 L278 236", "M90 161 L114 119 L141 166 L119 155 Z", "M178 130 L201 92 L226 135 L202 122 Z", "M45 251 Q99 243 147 251 M164 251 Q219 242 278 251", "M71 271 Q119 266 157 272 M186 272 L251 272", "M97 63 A27 27 0 1 1 96.9 63"),
        listOf("M75 275 Q125 202 181 104 Q201 82 246 61", "M126 203 Q100 165 70 139 M159 148 Q200 159 244 132", "M184 102 Q154 79 139 48", "M74 125 C58 100 92 100 83 122 C110 104 113 139 88 134 C106 159 71 165 74 140 C48 158 39 124 67 129 Z", "M140 50 C119 30 148 21 149 44 C165 20 182 49 158 55 C184 69 157 89 150 65 C136 89 113 69 140 59 Z", "M241 124 C225 98 256 96 251 119 C277 101 281 135 257 134 C274 157 241 166 242 142 C216 159 210 128 237 132 Z"),
        listOf("M160 111 Q154 157 160 213 Q166 165 160 111 Z", "M158 121 Q117 49 68 71 Q37 103 90 156 Q130 169 158 158", "M162 121 Q204 49 253 71 Q282 103 230 156 Q189 169 162 158", "M155 164 Q101 143 76 201 Q88 251 132 229 Q151 211 157 183", "M166 164 Q220 143 245 201 Q233 251 189 229 Q170 211 164 183", "M158 112 Q133 85 131 62 M163 112 Q186 87 189 62", "M98 99 Q119 98 137 129 M223 99 Q202 98 184 129"),
        listOf("M160 262 L45 126 Q160 13 275 126 L160 262 Z", "M160 262 L84 94 M160 262 L122 75 M160 262 L160 69 M160 262 L199 75 M160 262 L237 94", "M131 224 Q160 205 189 224", "M99 153 Q141 137 178 149 Q196 155 220 126", "M178 150 Q181 120 203 109", "M202 105 C183 91 205 78 209 97 C222 80 236 102 217 109 C237 120 214 137 208 119 C194 136 179 115 201 112 Z"),
        listOf("M115 66 Q160 54 205 66 L202 82 Q160 91 118 82 Z", "M119 83 C56 111 58 210 119 239 Q160 256 201 239 C264 210 264 111 201 83", "M136 87 Q101 160 136 244 M160 88 L160 248 M184 87 Q219 160 184 244", "M86 121 Q159 143 234 121 M86 204 Q160 183 234 204", "M119 239 L119 254 Q160 263 201 254 L201 239", "M160 58 L160 35 M146 259 L143 290 M160 261 L160 298 M174 259 L178 290"),
        listOf("M89 159 C112 90 211 91 240 143 C204 209 129 220 89 159 Z", "M89 159 L50 120 Q62 160 48 201 Z", "M200 114 Q183 154 207 181", "M216 138 A3 3 0 1 1 215.9 138", "M239 143 L249 147 L234 153", "M132 112 L158 79 L183 107 M132 199 L165 232 L186 195", "M122 141 Q136 151 125 166 M149 129 Q165 145 151 159 M163 164 Q177 177 166 190", "M43 257 Q78 233 116 254 T188 254 T269 254"),
        listOf("M186 103 C208 58 165 46 159 74 Q153 90 172 111 C184 137 172 150 142 157", "M185 75 L227 82 L186 86", "M171 74 A2 2 0 1 1 170.9 74", "M142 157 Q99 139 80 185 Q112 219 165 190 Q197 170 172 111", "M83 184 L53 206 L72 179", "M95 178 Q124 153 158 172 Q128 198 98 187 M110 181 L139 177", "M124 205 L124 267 L106 278 M151 201 L161 243 L144 269 L165 275", "M54 286 Q104 277 150 287 M183 286 Q222 277 269 286"),
        listOf("M127 142 Q160 135 193 142 L190 153 Q160 161 130 153 Z", "M132 157 L137 181 C81 211 104 272 127 278 L193 278 C216 272 239 211 183 181 L188 157", "M126 281 L125 288 L195 288 L194 281", "M160 141 Q141 94 172 48 M157 120 Q199 109 224 80", "M162 79 Q129 78 122 49 Q154 49 162 79 Z", "M166 97 Q193 73 204 46 Q176 48 166 97 Z", "M189 104 Q218 105 242 118 Q211 137 189 104 Z", "M120 224 Q160 207 200 224 M121 246 Q160 260 199 246")
    )

    private val TOKEN_REGEX = Regex("[MLQCATZmlqcatz]|-?\\d+(?:\\.\\d+)?")

    /**
     * Chuyển lệnh SVG (hệ 320x320) thành danh sách Path đã làm phẳng thành polyline sạch,
     * kẹp gọn bên trong khung canvasRect để Android StrokeDescription không bao giờ hủy nét.
     */
    fun buildStrokePaths(subjectIndex: Int, canvasRect: RectF): List<Path> {
        val rawList = SUBJECTS.getOrNull(subjectIndex) ?: return emptyList()
        val pad = 4f
        val safeLeft = canvasRect.left + pad
        val safeTop = canvasRect.top + pad
        val safeRight = (canvasRect.right - pad).coerceAtLeast(safeLeft + 10f)
        val safeBottom = (canvasRect.bottom - pad).coerceAtLeast(safeTop + 10f)
        val scaleX = (safeRight - safeLeft) / 320f
        val scaleY = (safeBottom - safeTop) / 320f
        val out = mutableListOf<Path>()

        for (raw in rawList) {
            val subpaths = raw.trim().split(Regex("(?=M)", RegexOption.IGNORE_CASE)).filter { it.isNotBlank() }
            for (sub in subpaths) {
                val tokens = TOKEN_REGEX.findAll(sub).map { it.value }.toList()
                val rawPath = Path()
                var i = 0
                var cmd = ""
                var curX = 0f
                var curY = 0f
                var startX = 0f
                var startY = 0f
                var lastQx = 0f
                var lastQy = 0f
                var lastCmd = ""
                var hasMove = false

                fun sx(x: Float) = (safeLeft + x * scaleX).coerceIn(safeLeft, safeRight)
                fun sy(y: Float) = (safeTop + y * scaleY).coerceIn(safeTop, safeBottom)
                fun nextNum(): Float? = tokens.getOrNull(i)?.toFloatOrNull()?.also { i++ }

                while (i < tokens.size) {
                    val tok = tokens[i]
                    if (tok.length == 1 && tok[0].isLetter()) {
                        cmd = tok
                        i++
                    }
                    when (cmd) {
                        "M" -> {
                            val x = nextNum() ?: break
                            val y = nextNum() ?: break
                            rawPath.moveTo(sx(x), sy(y))
                            curX = x; curY = y; startX = x; startY = y
                            hasMove = true
                            lastCmd = "M"
                            cmd = "L"
                        }
                        "L" -> {
                            val x = nextNum() ?: break
                            val y = nextNum() ?: break
                            rawPath.lineTo(sx(x), sy(y))
                            curX = x; curY = y; lastCmd = "L"
                        }
                        "Q" -> {
                            val x1 = nextNum() ?: break
                            val y1 = nextNum() ?: break
                            val x = nextNum() ?: break
                            val y = nextNum() ?: break
                            rawPath.quadTo(sx(x1), sy(y1), sx(x), sy(y))
                            lastQx = x1; lastQy = y1
                            curX = x; curY = y; lastCmd = "Q"
                        }
                        "T" -> {
                            val x = nextNum() ?: break
                            val y = nextNum() ?: break
                            val qx = if (lastCmd == "Q" || lastCmd == "T") 2f * curX - lastQx else curX
                            val qy = if (lastCmd == "Q" || lastCmd == "T") 2f * curY - lastQy else curY
                            rawPath.quadTo(sx(qx), sy(qy), sx(x), sy(y))
                            lastQx = qx; lastQy = qy
                            curX = x; curY = y; lastCmd = "T"
                        }
                        "C" -> {
                            val x1 = nextNum() ?: break
                            val y1 = nextNum() ?: break
                            val x2 = nextNum() ?: break
                            val y2 = nextNum() ?: break
                            val x = nextNum() ?: break
                            val y = nextNum() ?: break
                            rawPath.cubicTo(sx(x1), sy(y1), sx(x2), sy(y2), sx(x), sy(y))
                            curX = x; curY = y; lastCmd = "C"
                        }
                        "A" -> {
                            val rxRaw = nextNum() ?: break
                            val ryRaw = nextNum() ?: break
                            nextNum() // x-axis-rotation
                            nextNum() // large-arc-flag
                            nextNum() // sweep-flag
                            val x = nextNum() ?: break
                            val y = nextNum() ?: break
                            val rx = rxRaw.coerceAtLeast(3.5f)
                            val ry = ryRaw.coerceAtLeast(3.5f)
                            val cx = (curX + x) / 2f
                            val cy = (curY + y) / 2f + ry
                            val steps = if (rxRaw >= 10f) 24 else 10
                            for (s in 1..steps) {
                                val angle = -Math.PI / 2.0 + (2.0 * Math.PI * s / steps)
                                rawPath.lineTo(sx((cx + rx * cos(angle)).toFloat()), sy((cy + ry * sin(angle)).toFloat()))
                            }
                            curX = x; curY = y; lastCmd = "A"
                        }
                        "Z", "z" -> {
                            rawPath.lineTo(sx(startX), sy(startY))
                            curX = startX; curY = startY; lastCmd = "Z"
                        }
                        else -> i++
                    }
                }
                if (!hasMove) continue
                val flat = flattenPath(rawPath, safeLeft, safeTop, safeRight, safeBottom)
                if (flat != null) out.add(flat)
            }
        }
        return out
    }

    /**
     * Làm phẳng đường cong Bézier/Arc thành polyline ngắn sạch (tối đa 56 điểm) để dispatchGesture
     * trên mọi phiên bản Android WebView đều nhận ổn định, không bị onCancelled.
     */
    private fun flattenPath(src: Path, left: Float, top: Float, right: Float, bottom: Float): Path? {
        val pm = PathMeasure(src, false)
        val len = pm.length
        if (!len.isFinite() || len < 3f) return null

        val steps = (len / 9f).toInt().coerceIn(8, 56)
        val pos = FloatArray(2)
        val out = Path()
        var lastX = -9999f
        var lastY = -9999f
        var count = 0

        for (s in 0..steps) {
            val d = (len * s / steps).coerceIn(0f, len)
            if (!pm.getPosTan(d, pos, null)) continue
            val px = pos[0].coerceIn(left, right)
            val py = pos[1].coerceIn(top, bottom)
            if (count == 0) {
                out.moveTo(px, py)
                lastX = px
                lastY = py
                count++
            } else if (hypot((px - lastX).toDouble(), (py - lastY).toDouble()) >= 1.5) {
                out.lineTo(px, py)
                lastX = px
                lastY = py
                count++
            }
        }
        return if (count >= 2) out else null
    }
}
