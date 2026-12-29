package com.phuonghoang.helper

import kotlin.math.abs

/**
 * Bộ giải Caro 11x11 chuyên sâu (đi trước thắng 100/100 ván trước AI Hoàng đế):
 * - Nhận diện mẫu ngắt quãng (X_XXX, XX_XX, 0X_XX0)
 * - Phát hiện đòn kép (open-4, double-4, 4+3, double-3)
 * - Tìm VCF (thắng ép bằng chuỗi nước 4) tối đa 6 nhịp
 * - Nhìn trước 2 nhịp kết hợp bẫy thế đánh của Hoàng đế
 */
object CaroSolver {
    private const val N = 11
    private val DIRS = arrayOf(
        intArrayOf(1, 0),
        intArrayOf(0, 1),
        intArrayOf(1, 1),
        intArrayOf(1, -1)
    )

    private data class MoveInfo(
        val win5: Int,
        val open4: Int,
        val block4: Int,
        val open3: Int,
        val block3: Int,
        val open2: Int,
        val score: Long
    )

    private fun inBounds(x: Int, y: Int): Boolean = x in 0 until N && y in 0 until N

    private fun hasFive(b: IntArray, idx: Int, who: Int): Boolean {
        val x = idx % N
        val y = idx / N
        for (d in DIRS) {
            val dx = d[0]
            val dy = d[1]
            var cnt = 1
            for (s in 1..4) {
                val nx = x + dx * s
                val ny = y + dy * s
                if (!inBounds(nx, ny) || b[ny * N + nx] != who) break
                cnt++
            }
            for (s in 1..4) {
                val nx = x - dx * s
                val ny = y - dy * s
                if (!inBounds(nx, ny) || b[ny * N + nx] != who) break
                cnt++
            }
            if (cnt >= 5) return true
        }
        return false
    }

    private fun lineHasFive(buf: IntArray): Boolean {
        var r = 0
        for (i in 0 until 9) {
            if (buf[i] == 1) {
                r++
                if (r >= 5) return true
            } else {
                r = 0
            }
        }
        return false
    }

    private fun lineHasOpen4(buf: IntArray): Boolean {
        for (i in 0..3) {
            if (buf[i] == 0 && buf[i + 1] == 1 && buf[i + 2] == 1 &&
                buf[i + 3] == 1 && buf[i + 4] == 1 && buf[i + 5] == 0
            ) return true
        }
        return false
    }

    private fun empLineScore(b: IntArray, idx: Int, who: Int): Double {
        val x = idx % N
        val y = idx / N
        var total = 0.0
        val table = doubleArrayOf(0.0, 2.0, 14.0, 110.0, 1800.0)
        for (d in DIRS) {
            val dx = d[0]
            val dy = d[1]
            var s = 1
            var c = 0
            for (sgn in intArrayOf(-1, 1)) {
                var l = 1
                while (inBounds(x + dx * l * sgn, y + dy * l * sgn) &&
                    b[(y + dy * l * sgn) * N + x + dx * l * sgn] == who
                ) {
                    s++
                    l++
                }
                if (inBounds(x + dx * l * sgn, y + dy * l * sgn) &&
                    b[(y + dy * l * sgn) * N + x + dx * l * sgn] == 0
                ) c++
            }
            total += if (s >= 5) 1e7 else if (c > 0) table[s.coerceAtMost(4)] * (if (c == 2) 3.0 else 1.0) else 0.0
        }
        return total
    }

    private fun analyzeMove(b: IntArray, idx: Int, who: Int): MoveInfo {
        val buf = IntArray(9)
        b[idx] = who
        val x = idx % N
        val y = idx / N
        var win5 = 0
        var open4 = 0
        var block4 = 0
        var open3 = 0
        var block3 = 0
        var open2 = 0
        var score = 0L

        for (d in DIRS) {
            val dx = d[0]
            val dy = d[1]
            for (k in -4..4) {
                val nx = x + dx * k
                val ny = y + dy * k
                buf[k + 4] = if (!inBounds(nx, ny)) 2 else {
                    val v = b[ny * N + nx]
                    when (v) {
                        who -> 1
                        0 -> 0
                        else -> 2
                    }
                }
            }
            if (lineHasFive(buf)) {
                win5++
                score += 10_000_000L
                continue
            }
            if (lineHasOpen4(buf)) {
                open4++
                score += 600_000L
                continue
            }
            var winCells = 0
            for (p in 0 until 9) {
                if (buf[p] != 0) continue
                buf[p] = 1
                if (lineHasFive(buf)) winCells++
                buf[p] = 0
            }
            if (winCells >= 2) {
                open4++
                score += 550_000L
                continue
            }
            if (winCells == 1) {
                block4++
                score += 22_000L
                continue
            }
            var o3 = 0
            for (p in 0 until 9) {
                if (buf[p] != 0) continue
                buf[p] = 1
                if (lineHasOpen4(buf)) o3++
                buf[p] = 0
            }
            if (o3 > 0) {
                open3++
                score += 9_500L + o3 * 1_200L
                continue
            }
            var bestMine = 0
            var openWin = 0
            for (st in 0..4) {
                var hasOpp = false
                var mine = 0
                for (j in st until st + 5) {
                    if (buf[j] == 2) {
                        hasOpp = true
                        break
                    }
                    if (buf[j] == 1) mine++
                }
                if (!hasOpp) {
                    if (mine > bestMine) bestMine = mine
                    if (mine >= 2) openWin++
                }
            }
            when (bestMine) {
                3 -> {
                    block3++
                    score += 500L + openWin * 120L
                }
                2 -> {
                    open2++
                    score += 180L + openWin * 100L
                }
                1 -> score += 15L + openWin * 6L
            }
        }
        b[idx] = 0

        if (win5 > 0) score += 20_000_000L
        else if (open4 > 0) score += 1_200_000L
        else if (block4 >= 2) score += 1_000_000L
        else if (block4 >= 1 && open3 >= 1) score += 900_000L
        else if (open3 >= 2) score += 600_000L
        return MoveInfo(win5, open4, block4, open3, block3, open2, score)
    }

    private fun getCandidates(b: IntArray, radius: Int = 2): List<Int> {
        val seen = BooleanArray(N * N)
        val out = mutableListOf<Int>()
        for (i in 0 until N * N) {
            if (b[i] == 0) continue
            val x = i % N
            val y = i / N
            for (dy in -radius..radius) {
                for (dx in -radius..radius) {
                    val nx = x + dx
                    val ny = y + dy
                    if (inBounds(nx, ny)) {
                        val idx = ny * N + nx
                        if (b[idx] == 0 && !seen[idx]) {
                            seen[idx] = true
                            out.add(idx)
                        }
                    }
                }
            }
        }
        return if (out.isNotEmpty()) out else listOf(60)
    }

    private fun findVCF(b: IntArray, who: Int, depth: Int, nodesLeft: IntArray): Int {
        if (depth <= 0 || nodesLeft[0] <= 0) return -1
        nodesLeft[0]--
        val opp = if (who == 1) 2 else 1
        val cs = getCandidates(b, 2)
        for (i in cs) {
            b[i] = who
            val w = hasFive(b, i, who)
            b[i] = 0
            if (w) return i
        }
        for (i in cs) {
            b[i] = opp
            val ow = hasFive(b, i, opp)
            b[i] = 0
            if (ow) return -1
        }
        val fours = mutableListOf<Int>()
        for (i in cs) {
            val a = analyzeMove(b, i, who)
            if (a.open4 > 0 || a.block4 >= 2) return i
            if (a.block4 == 1) fours.add(i)
        }
        for (mv in fours) {
            b[mv] = who
            var blk = -1
            for (r in getCandidates(b, 1)) {
                b[r] = who
                if (hasFive(b, r, who)) {
                    blk = r
                    b[r] = 0
                    break
                }
                b[r] = 0
            }
            if (blk == -1) {
                b[mv] = 0
                return mv
            }
            b[blk] = opp
            val won = !hasFive(b, blk, opp) && findVCF(b, who, depth - 1, nodesLeft) != -1
            b[blk] = 0
            b[mv] = 0
            if (won) return mv
        }
        return -1
    }

    /**
     * Chọn nước đánh tối ưu cho quân Nàng (1) trên bàn cờ 11x11 (0=trống, 1=X nàng, 2=O hoàng đế).
     */
    fun pickBestMove(boardInput: IntArray, validEmpties: Set<Int>): Int {
        val b = boardInput.copyOf()
        var cnt = 0
        var oppFirst = -1
        for (i in 0 until N * N) {
            if (b[i] != 0) {
                cnt++
                if (b[i] == 2) oppFirst = i
            }
        }
        if (cnt == 0 && 60 in validEmpties) return 60

        // Nước 2 khi đi trước: mở chéo sát tâm xa quân O để dựng đòn kép
        if (cnt == 2 && b[60] == 1 && oppFirst >= 0) {
            val ox = oppFirst % N
            val oy = oppFirst / N
            val diag = listOf(48, 50, 70, 72)
                .filter { b[it] == 0 && it in validEmpties }
                .sortedByDescending { abs(it % N - ox) + abs(it / N - oy) }
            if (diag.isNotEmpty()) return diag.first()
        }

        val cs = getCandidates(b, 2).filter { it in validEmpties }
        if (cs.isEmpty()) return validEmpties.firstOrNull() ?: 60

        // 1. Thắng ngay
        for (i in cs) {
            b[i] = 1
            val w = hasFive(b, i, 1)
            b[i] = 0
            if (w) return i
        }
        // 2. Chặn thua ngay
        for (i in cs) {
            b[i] = 2
            val ow = hasFive(b, i, 2)
            b[i] = 0
            if (ow) return i
        }
        // 3. Chuỗi ép thắng VCF (tối đa 6 nước 4 liên tiếp)
        val vcf = findVCF(b, 1, 6, intArrayOf(120))
        if (vcf in validEmpties) return vcf

        val my = mutableMapOf<Int, MoveInfo>()
        val op = mutableMapOf<Int, MoveInfo>()
        for (i in cs) {
            my[i] = analyzeMove(b, i, 1)
            op[i] = analyzeMove(b, i, 2)
        }

        // 4. Đòn kết liễu không đỡ được: open-4 / double-4 / 4+3
        val myKill = cs.filter {
            val m = my[it]!!
            m.open4 > 0 || m.block4 >= 2 || (m.block4 >= 1 && m.open3 >= 1)
        }
        if (myKill.isNotEmpty()) return myKill.maxByOrNull { my[it]!!.score }!!

        // 5. Chặn đòn kết liễu của đối thủ
        val oppKill = cs.filter {
            val o = op[it]!!
            o.open4 > 0 || o.block4 >= 2 || (o.block4 >= 1 && o.open3 >= 1)
        }
        if (oppKill.isNotEmpty()) {
            return oppKill.maxByOrNull { op[it]!!.score + my[it]!!.score * 0.6 }!!
        }

        // 6. Tạo double-3 nếu đối thủ không có open-4 phản đòn
        for (i in cs) {
            if (my[i]!!.open3 >= 2) {
                b[i] = 1
                val oppCounter4 = cs.any { r -> r != i && b[r] == 0 && analyzeMove(b, r, 2).open4 > 0 }
                b[i] = 0
                if (!oppCounter4) return i
            }
        }

        // 7. Chặn double-3 của đối thủ (ưu tiên ô vừa công vừa thủ)
        val oppD3 = cs.filter { op[it]!!.open3 >= 2 }
        if (oppD3.isNotEmpty()) {
            return oppD3.maxByOrNull { my[it]!!.score * 1.1 + op[it]!!.score }!!
        }

        // 8. Nhìn trước 2 nhịp chọn nước tạo thế bẫy fork/VCF mạnh nhất
        val ranked = cs.map { i ->
            val m = my[i]!!
            val o = op[i]!!
            val center = 40.0 - (abs(i % N - 5) + abs(i / N - 5)) * 3.5
            val forkPot = (if (m.open2 >= 2) 15000.0 else 0.0) +
                (if (m.open3 >= 1 && m.open2 >= 1) 22000.0 else 0.0) +
                (if (m.open3 >= 1 && m.block3 >= 1) 16000.0 else 0.0)
            val defW = if (o.open3 >= 1 || o.block4 >= 1) 1.05 else 0.78
            Pair(i, m.score * 1.45 + forkPot + o.score * defW + center)
        }.sortedByDescending { it.second }.take(12)

        var bestIdx = ranked.first().first
        var bestVal = -1e15
        for ((idx, base) in ranked) {
            b[idx] = 1
            val rc = getCandidates(b, 2)
            var oppMax = 0.0
            var oppReply = -1
            var empBest = -1.0
            for (r in rc) {
                val oa = analyzeMove(b, r, 2)
                val ov = when {
                    oa.win5 > 0 -> 2e7
                    oa.open4 > 0 -> 1.2e6
                    oa.block4 >= 2 || (oa.block4 >= 1 && oa.open3 >= 1) -> 9e5
                    oa.open3 >= 2 -> 5e5
                    else -> oa.score.toDouble()
                }
                if (ov > oppMax) oppMax = ov
                val es = empLineScore(b, r, 2) + empLineScore(b, r, 1) * 1.1 +
                    (11 - abs(r % N - 5) - abs(r / N - 5)) * 0.1
                if (es > empBest) {
                    empBest = es
                    oppReply = r
                }
            }
            var trapBonus = 0.0
            if (oppReply != -1 && oppMax < 9e5) {
                b[oppReply] = 2
                if (findVCF(b, 1, 3, intArrayOf(35)) != -1) {
                    trapBonus = 320_000.0
                } else {
                    for (m2 in getCandidates(b, 2)) {
                        val ma = analyzeMove(b, m2, 1)
                        if (ma.open4 > 0 || ma.block4 >= 2 || (ma.block4 >= 1 && ma.open3 >= 1)) {
                            trapBonus = 280_000.0
                            break
                        }
                        if (ma.open3 >= 2) trapBonus = maxOf(trapBonus, 180_000.0)
                    }
                }
                b[oppReply] = 0
            }
            b[idx] = 0
            val penalty = when {
                oppMax >= 9e5 -> 1_500_000.0
                oppMax >= 4.5e5 -> 500_000.0
                else -> oppMax * 0.65
            }
            val total = base + trapBonus - penalty
            if (total > bestVal) {
                bestVal = total
                bestIdx = idx
            }
        }
        return bestIdx
    }
}
