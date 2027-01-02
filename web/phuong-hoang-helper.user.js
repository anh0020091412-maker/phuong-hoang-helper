// ==UserScript==
// @name         Phượng Hoàng Trùng Sinh — SUPER Auto → Hoàng hậu (v3.1)
// @namespace    https://trungsinhgame.com/
// @version      3.1.0
// @description  Bản SUPER Web v3.0: 1 chạm băng băng lên Hoàng hậu (tự qua mở đầu, tự giải thi Trí nhớ 3 vòng, tự vẽ tranh 10/10 đề, tự đánh đàn Guqin 5 sao, tự câu cá 5 sao, tự thắng Caro/XO 100/100, tự phối đồ Hoa khôi T6, tự nhận chiếu chỉ/đại lễ sắc phong/nhận con nuôi/thăng phẩm, tự né quảng cáo, cân bằng 7 chỉ số).
// @author       Phuong Hoang Helper
// @match        https://trungsinhgame.com/*
// @grant        none
// @run-at       document-idle
// ==/UserScript==

(() => {
  'use strict';

  const HOST_ID = 'ph-helper-root';
  if (document.getElementById(HOST_ID)) {
    document.getElementById(HOST_ID).style.display = '';
    return;
  }

  // 10 mẫu đường nét SVG (hệ tọa độ 320x320) trích trực tiếp từ game/painting.mjs
  const PAINTING_PATHS = [["M145 275 Q154 175 163 45", "M190 275 Q181 185 204 95", "M148 240 L158 241 M153 190 L162 190 M157 141 L167 143 M161 92 L171 93", "M154 183 Q111 163 90 126 M153 183 Q104 190 73 175 M160 130 Q203 109 224 69 M160 129 Q194 144 233 126", "M104 150 Q79 112 75 97 M114 160 Q83 151 67 139 M192 117 Q206 82 215 76 M195 137 Q224 155 246 151", "M194 222 Q234 193 255 177 M191 221 Q231 237 261 225"], ["M160 260 Q157 213 163 174", "M163 178 Q123 138 162 85 Q204 137 163 178 Z", "M158 178 Q103 173 97 121 Q145 124 158 178 Z", "M167 178 Q217 175 229 123 Q183 123 167 178 Z", "M155 179 Q105 204 76 162 Q121 152 155 179 Z", "M168 179 Q214 204 248 162 Q204 151 168 179 Z", "M162 246 Q119 208 79 237 Q109 267 162 246 Z", "M50 277 Q108 266 146 278 M182 278 Q228 268 275 278"], ["M45 236 L114 119 L176 236 M116 236 L201 92 L278 236", "M90 161 L114 119 L141 166 L119 155 Z", "M178 130 L201 92 L226 135 L202 122 Z", "M45 251 Q99 243 147 251 M164 251 Q219 242 278 251", "M71 271 Q119 266 157 272 M186 272 L251 272", "M97 63 A27 27 0 1 1 96.9 63"], ["M75 275 Q125 202 181 104 Q201 82 246 61", "M126 203 Q100 165 70 139 M159 148 Q200 159 244 132", "M184 102 Q154 79 139 48", "M74 125 C58 100 92 100 83 122 C110 104 113 139 88 134 C106 159 71 165 74 140 C48 158 39 124 67 129 Z", "M140 50 C119 30 148 21 149 44 C165 20 182 49 158 55 C184 69 157 89 150 65 C136 89 113 69 140 59 Z", "M241 124 C225 98 256 96 251 119 C277 101 281 135 257 134 C274 157 241 166 242 142 C216 159 210 128 237 132 Z"], ["M160 111 Q154 157 160 213 Q166 165 160 111 Z", "M158 121 Q117 49 68 71 Q37 103 90 156 Q130 169 158 158", "M162 121 Q204 49 253 71 Q282 103 230 156 Q189 169 162 158", "M155 164 Q101 143 76 201 Q88 251 132 229 Q151 211 157 183", "M166 164 Q220 143 245 201 Q233 251 189 229 Q170 211 164 183", "M158 112 Q133 85 131 62 M163 112 Q186 87 189 62", "M98 99 Q119 98 137 129 M223 99 Q202 98 184 129"], ["M160 262 L45 126 Q160 13 275 126 L160 262 Z", "M160 262 L84 94 M160 262 L122 75 M160 262 L160 69 M160 262 L199 75 M160 262 L237 94", "M131 224 Q160 205 189 224", "M99 153 Q141 137 178 149 Q196 155 220 126", "M178 150 Q181 120 203 109", "M202 105 C183 91 205 78 209 97 C222 80 236 102 217 109 C237 120 214 137 208 119 C194 136 179 115 201 112 Z"], ["M115 66 Q160 54 205 66 L202 82 Q160 91 118 82 Z", "M119 83 C56 111 58 210 119 239 Q160 256 201 239 C264 210 264 111 201 83", "M136 87 Q101 160 136 244 M160 88 L160 248 M184 87 Q219 160 184 244", "M86 121 Q159 143 234 121 M86 204 Q160 183 234 204", "M119 239 L119 254 Q160 263 201 254 L201 239", "M160 58 L160 35 M146 259 L143 290 M160 261 L160 298 M174 259 L178 290"], ["M89 159 C112 90 211 91 240 143 C204 209 129 220 89 159 Z", "M89 159 L50 120 Q62 160 48 201 Z", "M200 114 Q183 154 207 181", "M216 138 A3 3 0 1 1 215.9 138", "M239 143 L249 147 L234 153", "M132 112 L158 79 L183 107 M132 199 L165 232 L186 195", "M122 141 Q136 151 125 166 M149 129 Q165 145 151 159 M163 164 Q177 177 166 190", "M43 257 Q78 233 116 254 T188 254 T269 254"], ["M186 103 C208 58 165 46 159 74 Q153 90 172 111 C184 137 172 150 142 157", "M185 75 L227 82 L186 86", "M171 74 A2 2 0 1 1 170.9 74", "M142 157 Q99 139 80 185 Q112 219 165 190 Q197 170 172 111", "M83 184 L53 206 L72 179", "M95 178 Q124 153 158 172 Q128 198 98 187 M110 181 L139 177", "M124 205 L124 267 L106 278 M151 201 L161 243 L144 269 L165 275", "M54 286 Q104 277 150 287 M183 286 Q222 277 269 286"], ["M127 142 Q160 135 193 142 L190 153 Q160 161 130 153 Z", "M132 157 L137 181 C81 211 104 272 127 278 L193 278 C216 272 239 211 183 181 L188 157", "M126 281 L125 288 L195 288 L194 281", "M160 141 Q141 94 172 48 M157 120 Q199 109 224 80", "M162 79 Q129 78 122 49 Q154 49 162 79 Z", "M166 97 Q193 73 204 46 Q176 48 166 97 Z", "M189 104 Q218 105 242 118 Q211 137 189 104 Z", "M120 224 Q160 207 200 224 M121 246 Q160 260 199 246"]];

  // ===== Cấu hình mặc định =====
  const DEFAULT_CFG = {
    targetYear: 1,            // Năm đích (0 = không giới hạn)
    targetMonth: 6,           // Tháng đích (1–12, chỉnh được sau 6 tháng đầu)
    hpThreshold: 45,          // HP < ngưỡng này ưu tiên Y quan (trừ khi bật Buông xuôi)
    delayMs: 260,             // Tốc độ giữa các thao tác (ms)
    fastMonthOnly: false,     // Bật nếu muốn bấm thẳng +1 THÁNG (bỏ qua rèn luyện)
    giveUpMode: false,        // Chế độ Buông xuôi: tắt Y quan + chọn % THẤP NHẤT + spam +1 THÁNG
    autoEmpress: false,       // SUPER → băng băng lên Hoàng hậu (chỉ dừng khi lên Hoàng hậu!)
    autoMemory: true,         // Tự giải thi Ghi nhớ ngự vật (3 vòng)
    autoCoronation: true,     // Tự qua chiếu chỉ sắc phong / đại lễ / nhận con nuôi
    autoPaint: true,          // Tự vẽ tranh 10/10 đề
    autoSubmitPaint: true,    // Vẽ xong tự nộp tranh
    autoGuqin: true,          // Tự chơi Đánh đàn (Guqin)
    autoFish: true,           // Tự hỗ trợ câu cá (canh ô vàng 45–55% -> 5 sao)
    autoCaro: true,           // Tự chơi XO (Caro ngự uyển 11x11)
    autoSkipChests: true,     // Tự bỏ qua/nhận nhanh rương đồ & quà
    autoSkipNoRate: true,     // SK không có % -> tự bỏ qua
    autoFashionDress: true,   // T6 -> tự phối đồ Hoa khôi
    autoFashionSkip: true,    // Tự bấm Skip Miễn phí cảnh Hoa khôi
    alertFishing: true,       // Nếu tắt tự câu cá -> réo chuông báo
    alertSpecialEvents: true, // Réo to khi gặp Du hồ / Thị tẩm / Yêu phi / Bạch nguyệt quang / SK đặc biệt
    includeExtraStats: true,  // Dàn đều cả 7 tiêu chí (gồm Công trạng / Uy danh / Ân điển)
    soundAlert: true,         // Chuông báo
    collapsed: false,
  };

  const STORAGE_KEY = 'ph_helper_cfg_v310';
  const loadCfg = () => {
    try { return { ...DEFAULT_CFG, ...JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}') }; }
    catch { return { ...DEFAULT_CFG }; }
  };
  const saveCfg = () => {
    try { localStorage.setItem(STORAGE_KEY, JSON.stringify(cfg)); } catch {}
  };

  const cfg = loadCfg();
  let running = false;
  let timer = null;
  let lastActionKey = '';
  let stuckCount = 0;
  let noActivityTicks = 0;
  let lastMonthKey = '';
  let fashionMissed = false;
  let dressState = { mode: 'pick_robe', triedRobes: new Set(), triedHairs: new Set(), robeCount: 0, pageSteps: 0 };
  let memoryRoundKey = '';
  const memoryMap = new Map(); // index -> faceSignature
  let paintingBusy = false;
  let guqinRaf = null;
  let fishRaf = null;
  let lastFishClickMs = 0;
  let titleFlashTimer = null;
  const origDocTitle = document.title;
  const guqinHeld = new Set();
  const guqinTapped = new Set();
  const logs = [];

  const CORE_STATS = [
    { key: 'beauty', label: 'Dung mạo', action: 'activity', id: 'etiquette', actName: 'Lễ nghi' },
    { key: 'intelligence', label: 'Trí tuệ', action: 'activity', id: 'study', actName: 'Đọc sách' },
    { key: 'art', label: 'Tài nghệ', action: 'activity', id: 'art', actName: 'Tài nghệ' },
    { key: 'speech', label: 'Hoạt ngôn', action: 'activity', id: 'rest', actName: 'Đối đáp' },
  ];
  const EXTRA_STATS = [
    { key: 'merit', label: 'Công trạng', action: 'activity', id: 'duty', actName: 'Nhận việc' },
    { key: 'reputation', label: 'Uy danh', action: 'activity', id: 'reputation', actName: 'Lập danh' },
    { key: 'favor', label: 'Ân điển', action: 'activity', id: 'offer', actName: 'Dâng công' },
  ];

  // ===== Tiện ích DOM =====
  const norm = (s) => (s || '').replace(/\s+/g, ' ').trim();
  const normLow = (s) => norm(s).toLowerCase();
  const parseNum = (s) => { const m = String(s || '').match(/-?\d+/); return m ? parseInt(m[0], 10) : null; };

  const isVisible = (el) => {
    if (!el) return false;
    const r = el.getBoundingClientRect();
    return r.width > 0 && r.height > 0 && getComputedStyle(el).visibility !== 'hidden';
  };

  const isAdElement = (el) => {
    if (!el) return false;
    const txt = normLow(el.textContent || '');
    if (/xem quảng cáo|bỏ qua quảng cáo|đóng quảng cáo|watch ad|skip ad|rewarded ad|được tài trợ|adchoices|cài đặt ngay|tải ngay/.test(txt)) return true;
    const cls = `${el.id || ''} ${el.className || ''}`.toLowerCase();
    if (/adsbygoogle|ad-banner|ad-container|ad-slot|sponsored-ad|interstitial-ad/.test(cls)) return true;
    if (el.closest?.('ins.adsbygoogle, [class*="ad-banner"], [class*="ad-container"], [id*="ad-container"], [id*="ad_banner"]')) return true;
    return false;
  };

  const findBtn = (action, id) => {
    const sel = id != null
      ? `button[data-action="${action}"][data-id="${id}"]:not(:disabled)`
      : `button[data-action="${action}"]:not(:disabled)`;
    const el = document.querySelector(sel);
    return isVisible(el) && !isAdElement(el) ? el : null;
  };

  const findMonthBtn = () => {
    const el =
      findBtn('month') ||
      Array.from(document.querySelectorAll('button.month-button, button[aria-label="Qua một tháng"]'))
        .find((b) => !b.disabled && isVisible(b) && !isAdElement(b));
    return el || null;
  };

  const findAllBtns = (sel) => Array.from(document.querySelectorAll(sel)).filter((el) => !el.disabled && isVisible(el) && !isAdElement(el));

  function readCalendar() {
    const strip = document.querySelector('.calendar-strip');
    if (!strip) return null;
    const txt = norm(strip.textContent);
    const y = txt.match(/Năm\s*(\d+)/i);
    const m = txt.match(/Tháng\s*(\d+)/i);
    return m ? { year: y ? parseInt(y[1], 10) : 1, month: parseInt(m[1], 10) } : null;
  }

  function readStamina() {
    const wrap = document.querySelector('.quick-stamina[aria-label], .stamina [aria-label]');
    if (wrap) {
      const m = (wrap.getAttribute('aria-label') || '').match(/(\d+)\s*trên\s*(\d+)/i);
      if (m) return { cur: parseInt(m[1], 10), max: parseInt(m[2], 10) };
    }
    const quickText = document.querySelector('.quick-stamina b, .quick-stamina')?.textContent || '';
    const mq = quickText.match(/(\d+)\s*\/\s*(\d+)/);
    if (mq) return { cur: parseInt(mq[1], 10), max: parseInt(mq[2], 10) };
    const filled = document.querySelectorAll('.stamina i.filled').length;
    const total = document.querySelectorAll('.stamina i').length;
    return total > 0 ? { cur: filled, max: total } : null;
  }

  function readStats() {
    const out = {};
    document.querySelectorAll('.rail-stat, .stats-grid .stat').forEach((el) => {
      const span = el.querySelector('span');
      const b = el.querySelector('b');
      if (!span || !b) return;
      const name = normLow(span.textContent);
      const val = parseNum(b.childNodes[0]?.textContent || b.textContent);
      if (val === null) return;
      if (name.includes('dung mạo')) out.beauty = val;
      else if (name.includes('trí tuệ')) out.intelligence = val;
      else if (name.includes('tài nghệ')) out.art = val;
      else if (name.includes('hoạt ngôn')) out.speech = val;
      else if (name.includes('sức khỏe')) out.health = val;
      else if (name.includes('công trạng')) out.merit = val;
      else if (name.includes('uy danh')) out.reputation = val;
      else if (name.includes('ân điển')) out.favor = val;
    });
    return out;
  }

  function beep(freq = 740, times = 2, alarm = false) {
    if (!cfg.soundAlert) return;
    try {
      const ctx = new (window.AudioContext || window.webkitAudioContext)();
      const count = alarm ? Math.max(times, 5) : times;
      const gap = alarm ? 0.2 : 0.24;
      for (let i = 0; i < count; i++) {
        const osc = ctx.createOscillator();
        const gain = ctx.createGain();
        osc.type = alarm ? 'triangle' : 'sine';
        osc.frequency.value = alarm ? (i % 2 === 0 ? freq : Math.round(freq * 1.25)) : freq;
        gain.gain.value = alarm ? 0.16 : 0.08;
        osc.connect(gain);
        gain.connect(ctx.destination);
        const start = ctx.currentTime + i * gap;
        osc.start(start);
        osc.stop(start + (alarm ? 0.15 : 0.16));
      }
      setTimeout(() => ctx.close(), count * gap * 1000 + 250);
    } catch {}
  }

  function startTitleFlash(label) {
    stopTitleFlash();
    let on = false;
    titleFlashTimer = setInterval(() => {
      on = !on;
      document.title = on ? `🔔 ${label} — Phượng Hoàng` : origDocTitle;
    }, 650);
  }

  function stopTitleFlash() {
    if (titleFlashTimer) {
      clearInterval(titleFlashTimer);
      titleFlashTimer = null;
    }
    if (document.title !== origDocTitle) document.title = origDocTitle;
  }

  function addLog(msg, kind = 'info') {
    const time = new Date().toLocaleTimeString('vi-VN', { hour12: false });
    logs.unshift({ time, msg, kind });
    if (logs.length > 40) logs.pop();
    renderUI();
  }

  function setAlert(msg, style = 'warn') {
    const box = $('alertBox');
    if (!msg) {
      box.textContent = '';
      box.className = 'alert';
    } else {
      box.textContent = msg;
      box.className = `alert show ${style}`;
    }
  }

  function stopGuqinLoop() {
    if (guqinRaf) cancelAnimationFrame(guqinRaf);
    guqinRaf = null;
    guqinHeld.clear();
    guqinTapped.clear();
  }

  function stopFishLoop() {
    if (fishRaf) cancelAnimationFrame(fishRaf);
    fishRaf = null;
  }

  function ensureFishLoop() {
    if (fishRaf) return;
    addLog('🎣 Đang tự hỗ trợ câu cá (canh ô vàng 45–55% → 5 sao)...', 'win');
    const tick = () => {
      if (!running || !cfg.autoFish) {
        stopFishLoop();
        return;
      }
      const inFish = document.querySelector('.lake-fishing') || document.querySelector('[data-fish-time]');
      if (!inFish) {
        stopFishLoop();
        scheduleNext(350);
        return;
      }
      const overlay = document.querySelector('.fishing-overlay');
      const startBtn = document.querySelector('[data-fish-start]');
      if (overlay && !overlay.hidden && startBtn && isVisible(startBtn)) {
        const now = performance.now();
        if (now - lastFishClickMs > 450) {
          lastFishClickMs = now;
          startBtn.click();
          addLog('🎣 Bắt đầu / tiếp tục câu cá 30 giây!', 'win');
        }
        fishRaf = requestAnimationFrame(tick);
        return;
      }
      const track = document.querySelector('[data-fish-track]');
      const roller = document.querySelector('[data-fish-roller]');
      const reelBtn = document.querySelector('[data-fish-reel]');
      if (track && track.dataset.active === 'true' && roller && reelBtn && !reelBtn.disabled) {
        const pos = parseFloat(roller.style.left);
        const now = performance.now();
        if (Number.isFinite(pos) && pos >= 46 && pos <= 54 && now - lastFishClickMs > 650) {
          lastFishClickMs = now;
          reelBtn.click();
          addLog(`🎣 Giật cần chuẩn tại ${pos.toFixed(1)}% (ô vàng)!`, 'win');
        }
      }
      fishRaf = requestAnimationFrame(tick);
    };
    fishRaf = requestAnimationFrame(tick);
  }

  function stopAndNotify(msg, style = 'warn', freq = 660, times = 1, alarm = false) {
    running = false;
    stopGuqinLoop();
    stopFishLoop();
    if (timer) clearTimeout(timer);
    timer = null;
    addLog(msg, style === 'win' ? 'win' : 'warn');
    setAlert(msg, style);
    beep(freq, times, alarm);
    if (alarm) {
      startTitleFlash(msg.replace(/[^\p{L}\p{N}\s!\/·]/gu, '').trim().slice(0, 26) || 'SỰ KIỆN MỚI');
    }
    if (navigator.vibrate) {
      try {
        navigator.vibrate(alarm ? [220, 90, 220, 90, 260, 90, 320] : style === 'win' ? [150, 70, 150, 70, 220] : [120, 60, 120]);
      } catch {}
    }
    if (alarm && typeof Notification === 'function' && Notification.permission === 'granted') {
      try { new Notification('🔔 Phượng Hoàng Trợ Lý', { body: msg }); } catch {}
    }
    renderUI();
  }

  function resetDressState() {
    dressState = { mode: 'pick_robe', triedRobes: new Set(), triedHairs: new Set(), robeCount: 0, pageSteps: 0 };
  }

  function triggerClick(el, key) {
    if (key && key === lastActionKey) {
      stuckCount++;
      if (stuckCount >= 5) {
        stopAndNotify('Thao tác lặp 5 lần chưa đổi màn — đã tạm dừng để kiểm tra.');
        stuckCount = 0;
        return false;
      }
      if (stuckCount >= 2) {
        try {
          const r = el.getBoundingClientRect();
          const cx = r.left + r.width / 2;
          const cy = r.top + r.height / 2;
          el.dispatchEvent(new PointerEvent('pointerdown', { bubbles: true, cancelable: true, clientX: cx, clientY: cy, button: 0, buttons: 1 }));
          el.dispatchEvent(new PointerEvent('pointerup', { bubbles: true, cancelable: true, clientX: cx, clientY: cy, button: 0, buttons: 0 }));
        } catch {}
        addLog(`↻ 2 lần chưa qua màn → thử chạm lại tọa độ mới (#${stuckCount})`);
      }
    } else {
      lastActionKey = key || '';
      stuckCount = 0;
    }
    el.click();
    return true;
  }

  function scheduleNext(ms = cfg.delayMs) {
    if (!running) return;
    timer = setTimeout(step, Math.max(180, ms));
  }

  // ===== TỰ CHƠI ĐÁNH ĐÀN (GUQIN) =====
  function firePointerOnEl(el, type, pointerId = 1) {
    const r = el.getBoundingClientRect();
    const evt = new PointerEvent(type, {
      bubbles: true,
      cancelable: true,
      pointerId,
      pointerType: 'mouse',
      button: 0,
      buttons: type === 'pointerup' ? 0 : 1,
      clientX: r.left + r.width / 2,
      clientY: r.top + r.height / 2,
    });
    el.dispatchEvent(evt);
  }

  function ensureGuqinLoop() {
    if (guqinRaf) return;
    addLog('🎵 Bắt đầu tự đánh đàn (Guqin)...', 'win');
    let patchedStage = null;
    let origCap = null;
    let origRel = null;
    const restoreStage = () => {
      if (patchedStage) {
        if (origCap) patchedStage.setPointerCapture = origCap;
        if (origRel) patchedStage.releasePointerCapture = origRel;
        patchedStage = null; origCap = null; origRel = null;
      }
    };
    const tick = () => {
      const stage = document.querySelector('.qin-stage');
      if (!stage || !isVisible(stage)) {
        restoreStage();
        stopGuqinLoop();
        if (running) scheduleNext(350);
        return;
      }
      if (patchedStage !== stage) {
        restoreStage();
        patchedStage = stage;
        origCap = stage.setPointerCapture;
        origRel = stage.releasePointerCapture;
        stage.setPointerCapture = () => {};
        stage.releasePointerCapture = () => {};
      }
      const finishBtn = findBtn('guqin-finish');
      if (finishBtn) {
        for (const heldId of Array.from(guqinHeld)) {
          firePointerOnEl(stage, 'pointerup', Number(heldId) + 10);
          guqinHeld.delete(heldId);
        }
        restoreStage();
        stopGuqinLoop();
        addLog('🎵 Đánh đàn xong → Nhận kết quả!', 'win');
        finishBtn.click();
        if (running) scheduleNext(450);
        return;
      }
      const startBtn = document.querySelector('[data-qin-start]:not(:disabled)');
      if (startBtn && isVisible(startBtn)) {
        startBtn.click();
      }
      const activeIds = new Set();
      document.querySelectorAll('.qin-note').forEach((noteEl) => {
        const id = noteEl.dataset.note;
        if (!id) return;
        activeIds.add(id);
        const isHold = noteEl.classList.contains('hold-note');
        const onBeat = noteEl.classList.contains('on-beat');
        if (onBeat && !guqinTapped.has(id) && !guqinHeld.has(id)) {
          const pid = Number(id) + 10;
          if (isHold) {
            guqinHeld.add(id);
            firePointerOnEl(noteEl, 'pointerdown', pid);
          } else {
            guqinTapped.add(id);
            firePointerOnEl(noteEl, 'pointerdown', pid);
            firePointerOnEl(stage, 'pointerup', pid);
          }
        }
      });
      // Nhả những nốt hold đã hoàn thành / biến mất khỏi màn
      for (const heldId of Array.from(guqinHeld)) {
        if (!activeIds.has(heldId)) {
          firePointerOnEl(stage, 'pointerup', Number(heldId) + 10);
          guqinHeld.delete(heldId);
        }
      }
      guqinRaf = requestAnimationFrame(tick);
    };
    guqinRaf = requestAnimationFrame(tick);
  }

  // ===== TỰ CHƠI XO (CARO NGỰ UYỂN 11×11 — THẮNG 100/100 VÁN ĐI TRƯỚC) =====
  function pickBestCaroCell() {
    const N = 11;
    const cells = Array.from(document.querySelectorAll('.caro-board button[data-action="caro-move"]'));
    if (cells.length !== N * N) return null;

    const board = new Int8Array(N * N);
    const valid = new Set();
    let stoneCnt = 0;
    let oppFirst = -1;
    cells.forEach((btn, idx) => {
      if (btn.classList.contains('caro-x')) { board[idx] = 1; stoneCnt++; }
      else if (btn.classList.contains('caro-o')) { board[idx] = 2; stoneCnt++; oppFirst = idx; }
      else if (!btn.disabled && isVisible(btn)) valid.add(idx);
    });
    if (valid.size === 0) return null;
    if (stoneCnt === 0 && valid.has(60)) return cells[60];

    const DIRS = [[1, 0], [0, 1], [1, 1], [1, -1]];
    const inB = (x, y) => x >= 0 && y >= 0 && x < N && y < N;
    const buf = new Int8Array(9);

    const hasFive = (b, idx, who) => {
      const x = idx % N, y = Math.floor(idx / N);
      for (let d = 0; d < 4; d++) {
        const dx = DIRS[d][0], dy = DIRS[d][1];
        let cnt = 1;
        for (let s = 1; s <= 4; s++) { const nx = x + dx * s, ny = y + dy * s; if (!inB(nx, ny) || b[ny * N + nx] !== who) break; cnt++; }
        for (let s = 1; s <= 4; s++) { const nx = x - dx * s, ny = y - dy * s; if (!inB(nx, ny) || b[ny * N + nx] !== who) break; cnt++; }
        if (cnt >= 5) return true;
      }
      return false;
    };

    const lineHasFive = () => {
      let r = 0;
      for (let i = 0; i < 9; i++) { if (buf[i] === 1) { if (++r >= 5) return true; } else r = 0; }
      return false;
    };
    const lineHasOpen4 = () => {
      for (let i = 0; i <= 3; i++) {
        if (buf[i] === 0 && buf[i + 1] === 1 && buf[i + 2] === 1 && buf[i + 3] === 1 && buf[i + 4] === 1 && buf[i + 5] === 0) return true;
      }
      return false;
    };

    const empLine = (b, idx, who) => {
      const x = idx % N, y = Math.floor(idx / N);
      let a = 0;
      const tbl = [0, 2, 14, 110, 1800];
      for (let d = 0; d < 4; d++) {
        const dx = DIRS[d][0], dy = DIRS[d][1];
        let s = 1, c = 0;
        for (const sgn of [-1, 1]) {
          let l = 1;
          while (inB(x + dx * l * sgn, y + dy * l * sgn) && b[(y + dy * l * sgn) * N + x + dx * l * sgn] === who) { s++; l++; }
          if (inB(x + dx * l * sgn, y + dy * l * sgn) && b[(y + dy * l * sgn) * N + x + dx * l * sgn] === 0) c++;
        }
        a += s >= 5 ? 1e7 : c ? tbl[Math.min(s, 4)] * (c === 2 ? 3 : 1) : 0;
      }
      return a;
    };

    const analyze = (b, idx, who) => {
      b[idx] = who;
      const x = idx % N, y = Math.floor(idx / N);
      let win5 = 0, open4 = 0, block4 = 0, open3 = 0, block3 = 0, open2 = 0, score = 0;
      for (let d = 0; d < 4; d++) {
        const dx = DIRS[d][0], dy = DIRS[d][1];
        for (let k = -4; k <= 4; k++) {
          const nx = x + dx * k, ny = y + dy * k;
          if (!inB(nx, ny)) buf[k + 4] = 2;
          else { const v = b[ny * N + nx]; buf[k + 4] = v === who ? 1 : v === 0 ? 0 : 2; }
        }
        if (lineHasFive()) { win5++; score += 10000000; continue; }
        if (lineHasOpen4()) { open4++; score += 600000; continue; }
        let winCells = 0;
        for (let p = 0; p < 9; p++) { if (buf[p] !== 0) continue; buf[p] = 1; if (lineHasFive()) winCells++; buf[p] = 0; }
        if (winCells >= 2) { open4++; score += 550000; continue; }
        if (winCells === 1) { block4++; score += 22000; continue; }
        let o3 = 0;
        for (let p = 0; p < 9; p++) { if (buf[p] !== 0) continue; buf[p] = 1; if (lineHasOpen4()) o3++; buf[p] = 0; }
        if (o3 > 0) { open3++; score += 9500 + o3 * 1200; continue; }
        let bestMine = 0, openWin = 0;
        for (let st = 0; st <= 4; st++) {
          let opp = 0, mine = 0;
          for (let j = st; j < st + 5; j++) { if (buf[j] === 2) { opp = 1; break; } if (buf[j] === 1) mine++; }
          if (!opp) { if (mine > bestMine) bestMine = mine; if (mine >= 2) openWin++; }
        }
        if (bestMine === 3) { block3++; score += 500 + openWin * 120; }
        else if (bestMine === 2) { open2++; score += 180 + openWin * 100; }
        else if (bestMine === 1) score += 15 + openWin * 6;
      }
      b[idx] = 0;
      if (win5 > 0) score += 20000000;
      else if (open4 > 0) score += 1200000;
      else if (block4 >= 2) score += 1000000;
      else if (block4 >= 1 && open3 >= 1) score += 900000;
      else if (open3 >= 2) score += 600000;
      return { win5, open4, block4, open3, block3, open2, score };
    };

    const getCands = (b, radius = 2) => {
      const seen = new Uint8Array(N * N);
      const out = [];
      for (let i = 0; i < N * N; i++) {
        if (!b[i]) continue;
        const x = i % N, y = Math.floor(i / N);
        for (let dy = -radius; dy <= radius; dy++) for (let dx = -radius; dx <= radius; dx++) {
          const nx = x + dx, ny = y + dy;
          if (inB(nx, ny)) { const idx = ny * N + nx; if (!b[idx] && !seen[idx]) { seen[idx] = 1; out.push(idx); } }
        }
      }
      return out.length ? out : [60];
    };

    const findVCF = (b, who, depth, nodesLeft) => {
      if (depth <= 0 || nodesLeft[0] <= 0) return -1;
      nodesLeft[0]--;
      const opp = who === 1 ? 2 : 1;
      const cs = getCands(b, 2);
      for (const i of cs) { b[i] = who; const w = hasFive(b, i, who); b[i] = 0; if (w) return i; }
      for (const i of cs) { b[i] = opp; const w = hasFive(b, i, opp); b[i] = 0; if (w) return -1; }
      const fours = [];
      for (const i of cs) {
        const a = analyze(b, i, who);
        if (a.open4 > 0 || a.block4 >= 2) return i;
        if (a.block4 === 1) fours.push(i);
      }
      for (const mv of fours) {
        b[mv] = who;
        let blk = -1;
        for (const r of getCands(b, 1)) { b[r] = who; if (hasFive(b, r, who)) { blk = r; b[r] = 0; break; } b[r] = 0; }
        if (blk === -1) { b[mv] = 0; return mv; }
        b[blk] = opp;
        const won = !hasFive(b, blk, opp) && findVCF(b, who, depth - 1, nodesLeft) !== -1;
        b[blk] = 0; b[mv] = 0;
        if (won) return mv;
      }
      return -1;
    };

    if (stoneCnt === 2 && board[60] === 1 && oppFirst >= 0) {
      const ox = oppFirst % N, oy = Math.floor(oppFirst / N);
      const diags = [48, 50, 70, 72].filter((i) => !board[i] && valid.has(i));
      diags.sort((a, z) => (Math.abs((z % N) - ox) + Math.abs(Math.floor(z / N) - oy)) - (Math.abs((a % N) - ox) + Math.abs(Math.floor(a / N) - oy)));
      if (diags.length) return cells[diags[0]];
    }

    const cs = getCands(board, 2).filter((i) => valid.has(i));
    if (!cs.length) return cells[Array.from(valid)[0]];

    for (const i of cs) { board[i] = 1; if (hasFive(board, i, 1)) { board[i] = 0; return cells[i]; } board[i] = 0; }
    for (const i of cs) { board[i] = 2; if (hasFive(board, i, 2)) { board[i] = 0; return cells[i]; } board[i] = 0; }

    const vcf = findVCF(board, 1, 6, [120]);
    if (vcf !== -1 && valid.has(vcf)) return cells[vcf];

    const my = new Array(N * N), op = new Array(N * N);
    for (const i of cs) { my[i] = analyze(board, i, 1); op[i] = analyze(board, i, 2); }

    const myKill = cs.filter((i) => my[i].open4 > 0 || my[i].block4 >= 2 || (my[i].block4 >= 1 && my[i].open3 >= 1));
    if (myKill.length) { myKill.sort((a, z) => my[z].score - my[a].score); return cells[myKill[0]]; }

    const oppKill = cs.filter((i) => op[i].open4 > 0 || op[i].block4 >= 2 || (op[i].block4 >= 1 && op[i].open3 >= 1));
    if (oppKill.length) { oppKill.sort((a, z) => (op[z].score + my[z].score * 0.6) - (op[a].score + my[a].score * 0.6)); return cells[oppKill[0]]; }

    for (const i of cs) {
      if (my[i].open3 >= 2) {
        board[i] = 1;
        const oppHas4 = cs.some((r) => r !== i && !board[r] && analyze(board, r, 2).open4 > 0);
        board[i] = 0;
        if (!oppHas4) return cells[i];
      }
    }

    const oppD3 = cs.filter((i) => op[i].open3 >= 2);
    if (oppD3.length) { oppD3.sort((a, z) => (my[z].score * 1.1 + op[z].score) - (my[a].score * 1.1 + op[a].score)); return cells[oppD3[0]]; }

    const ranked = cs.map((i) => {
      const m = my[i], o = op[i];
      const center = 40 - (Math.abs((i % N) - 5) + Math.abs(Math.floor(i / N) - 5)) * 3.5;
      const forkPot = (m.open2 >= 2 ? 15000 : 0) + (m.open3 >= 1 && m.open2 >= 1 ? 22000 : 0) + (m.open3 >= 1 && m.block3 >= 1 ? 16000 : 0);
      const defW = (o.open3 >= 1 || o.block4 >= 1) ? 1.05 : 0.78;
      return { i, base: m.score * 1.45 + forkPot + o.score * defW + center };
    }).sort((a, z) => z.base - a.base).slice(0, 12);

    let bestI = ranked[0].i, bestV = -1e15;
    for (const { i, base } of ranked) {
      board[i] = 1;
      const rc = getCands(board, 2);
      let oppMax = 0, oppReply = -1, empBest = -1;
      for (const r of rc) {
        const oa = analyze(board, r, 2);
        const ov = oa.win5 ? 2e7 : oa.open4 ? 1.2e6 : (oa.block4 >= 2 || (oa.block4 >= 1 && oa.open3 >= 1)) ? 9e5 : oa.open3 >= 2 ? 5e5 : oa.score;
        if (ov > oppMax) oppMax = ov;
        const es = empLine(board, r, 2) + empLine(board, r, 1) * 1.1 + (11 - Math.abs((r % N) - 5) - Math.abs(Math.floor(r / N) - 5)) * 0.1;
        if (es > empBest) { empBest = es; oppReply = r; }
      }
      let trapBonus = 0;
      if (oppReply !== -1 && oppMax < 9e5) {
        board[oppReply] = 2;
        if (findVCF(board, 1, 3, [35]) !== -1) trapBonus = 320000;
        else {
          for (const m2 of getCands(board, 2)) {
            const ma = analyze(board, m2, 1);
            if (ma.open4 > 0 || ma.block4 >= 2 || (ma.block4 >= 1 && ma.open3 >= 1)) { trapBonus = 280000; break; }
            if (ma.open3 >= 2) trapBonus = Math.max(trapBonus, 180000);
          }
        }
        board[oppReply] = 0;
      }
      board[i] = 0;
      const penalty = oppMax >= 9e5 ? 1500000 : oppMax >= 450000 ? 500000 : oppMax * 0.65;
      const total = base + trapBonus - penalty;
      if (total > bestV) { bestV = total; bestI = i; }
    }
    return cells[bestI];
  }

  const PAINTING_NAMES = [
    'trúc bên hiên', 'sen đầu hạ', 'núi và trăng', 'mai đón xuân', 'cánh bướm',
    'quạt ngắm hoa', 'đèn lồng đêm hội', 'cá chép vượt sóng', 'hạc bên đầm', 'bình ngọc cắm cành',
  ];
  const PAINTING_VERSES = [
    'cành trúc thẳng', 'hoa sen mở cánh', 'trăng tròn ở xa', 'cành mai, ba đóa hoa', 'hai cánh cân xứng',
    'chiếc quạt xòe', 'đèn lồng tròn', 'cá chép cong mình', 'hạc thanh mảnh', 'bình cổ thanh nhã',
  ];
  const foldVi = (s) => String(s || '').normalize('NFD').replace(/[\u0300-\u036f]/g, '').replace(/[đĐ]/g, 'd').toLowerCase().replace(/\s+/g, ' ').trim();

  // ===== TỰ VẼ TRANH ĐẦU GAME / BÀI HỌA / ĐẠI KHẢO / THÊU TÚI =====
  function detectPaintingSubject() {
    const scopeText = [
      document.querySelector('.exam-modal')?.textContent,
      document.querySelector('.painting-reference')?.textContent,
      document.querySelector('.modal-content')?.textContent,
      document.body.textContent,
    ].filter(Boolean).join(' ');
    const nfc = scopeText.normalize('NFC');
    const m = nfc.match(/Đề\s*(\d+)\s*\/\s*10/i);
    if (m) {
      const idx = parseInt(m[1], 10) - 1;
      if (idx >= 0 && idx < PAINTING_PATHS.length) return idx;
    }
    const folded = foldVi(nfc);
    const mf = folded.match(/\bde\s*(\d+)\s*\/\s*10/);
    if (mf) {
      const idx = parseInt(mf[1], 10) - 1;
      if (idx >= 0 && idx < PAINTING_PATHS.length) return idx;
    }
    const byName = PAINTING_NAMES.findIndex((name) => folded.includes(foldVi(name)));
    if (byName >= 0) return byName;
    const byVerse = PAINTING_VERSES.findIndex((v) => folded.includes(foldVi(v)));
    return byVerse >= 0 ? byVerse : null;
  }

  function splitSubpaths(d) {
    return String(d || '').trim().split(/(?=M)/i).map((s) => s.trim()).filter(Boolean);
  }

  function drawPaintingAuto(autoSubmit = cfg.autoSubmitPaint) {
    const initialCanvas = document.getElementById('drawing');
    const refCanvas = document.getElementById('reference');
    if (!initialCanvas || !refCanvas || !isVisible(initialCanvas)) return false;

    const subject = detectPaintingSubject();
    if (subject === null) {
      stopAndNotify('Thấy bảng vẽ nhưng không đọc được số Đề (1–10) — hãy tự vẽ nhé.');
      return true;
    }

    paintingBusy = true;
    addLog(`🖌 Tự vẽ tranh Đề ${subject + 1}/10 theo nét mẫu...`, 'win');

    let didRerender = false;
    const brushBtn = findBtn('paint-tool', 'brush');
    if (brushBtn && !brushBtn.classList.contains('selected')) {
      brushBtn.click();
      didRerender = true;
    }
    const clearBtn = findBtn('clear-paint');
    if (clearBtn) {
      clearBtn.click();
      didRerender = true;
    }

    const executeStrokes = () => {
      const canvas = document.getElementById('drawing');
      if (!canvas || !isVisible(canvas)) {
        paintingBusy = false;
        stopAndNotify('Mất vùng vẽ #drawing sau khi xóa nét — bấm "🖌 Tự vẽ tranh ngay" để thử lại.');
        return;
      }

      const sizeInput = document.getElementById('brush-size');
      if (sizeInput && sizeInput.value !== '4') {
        sizeInput.value = '4';
        sizeInput.dispatchEvent(new Event('input', { bubbles: true }));
        sizeInput.dispatchEvent(new Event('change', { bubbles: true }));
      }

      const rect = canvas.getBoundingClientRect();
      const toClient = (x320, y320) => ({
        clientX: rect.left + (x320 / 320) * rect.width,
        clientY: rect.top + (y320 / 320) * rect.height,
      });

      const SVG_NS = 'http://www.w3.org/2000/svg';
      const tmpSvg = document.createElementNS(SVG_NS, 'svg');
      tmpSvg.setAttribute('viewBox', '0 0 320 320');
      const tmpPath = document.createElementNS(SVG_NS, 'path');
      tmpSvg.appendChild(tmpPath);

      const origCapture = canvas.setPointerCapture;
      const origRelease = canvas.releasePointerCapture;
      canvas.setPointerCapture = () => {};
      canvas.releasePointerCapture = () => {};

      let strokeCount = 0;
      let pointCount = 0;
      try {
        for (const rawPath of PAINTING_PATHS[subject]) {
          for (const sub of splitSubpaths(rawPath)) {
            tmpPath.setAttribute('d', sub);
            let len = 0;
            try { len = tmpPath.getTotalLength(); } catch { continue; }
            if (!len || !Number.isFinite(len)) continue;

            const stepLen = Math.max(3, len / Math.min(90, Math.max(12, Math.ceil(len / 4))));
            const pts = [];
            for (let d = 0; d < len; d += stepLen) pts.push(tmpPath.getPointAtLength(d));
            pts.push(tmpPath.getPointAtLength(len));

            const fire = (type, pt) => {
              const c = toClient(pt.x, pt.y);
              const evt = new PointerEvent(type, {
                bubbles: true, cancelable: true, pointerId: 1, pointerType: 'mouse',
                button: 0, buttons: type === 'pointerup' ? 0 : 1,
                clientX: c.clientX, clientY: c.clientY,
              });
              try {
                Object.defineProperty(evt, 'getCoalescedEvents', { value: () => [evt], configurable: true });
              } catch {}
              canvas.dispatchEvent(evt);
              pointCount++;
            };

            fire('pointerdown', pts[0]);
            for (let i = 1; i < pts.length; i++) fire('pointermove', pts[i]);
            fire('pointerup', pts[pts.length - 1]);
            strokeCount++;
          }
        }
      } finally {
        canvas.setPointerCapture = origCapture;
        canvas.releasePointerCapture = origRelease;
      }

      addLog(`🖌 Đã vẽ xong ${strokeCount} nét / ${pointCount} điểm (Đề ${subject + 1}/10)!`, 'win');
      paintingBusy = false;

      if (autoSubmit) {
        setTimeout(() => {
          const submitBtn = findBtn('submit-paint');
          if (submitBtn) {
            addLog('Nộp tranh · Chấm điểm!', 'win');
            submitBtn.click();
          }
          if (running) scheduleNext(500);
        }, 320);
      }
    };

    if (didRerender) setTimeout(executeStrokes, 160);
    else executeStrokes();
    return true;
  }

  // ===== Xử lý phối đồ Hoa khôi Tháng 6 (tổ hợp Y phục × Trang sức) =====
  function handleFashionDress() {
    const enterBtn = findBtn('fashion-enter');
    if (enterBtn) {
      addLog('Hoa khôi T6: Đủ điều kiện phối đồ → Bấm Tham gia!', 'win');
      resetDressState();
      enterBtn.click();
      return true;
    }

    const activeTabId = () => {
      const robeTab = document.querySelector('button[data-action="fashion-tab"][data-id="robe"]');
      const hairTab = document.querySelector('button[data-action="fashion-tab"][data-id="hair"]');
      if (robeTab && (robeTab.getAttribute('aria-pressed') === 'true' || robeTab.classList.contains('active') || robeTab.classList.contains('selected'))) return 'robe';
      if (hairTab && (hairTab.getAttribute('aria-pressed') === 'true' || hairTab.classList.contains('active') || hairTab.classList.contains('selected'))) return 'hair';
      const firstItem = document.querySelector('button[data-action="fashion-outfit"]');
      if (firstItem?.dataset.type === 'robe' || firstItem?.dataset.type === 'hair') return firstItem.dataset.type;
      return 'robe';
    };

    const findPageBtn = (dir) => {
      const ariaSel = dir === 'prev'
        ? 'button[data-action="fashion-page"][aria-label="Trang trước"]:not(:disabled)'
        : 'button[data-action="fashion-page"][aria-label="Trang sau"]:not(:disabled)';
      const exact = document.querySelector(ariaSel);
      if (exact && isVisible(exact)) return exact;
      return findAllBtns('button[data-action="fashion-page"]').find((b) =>
        dir === 'prev'
          ? norm(b.textContent) === '‹' || /trước|prev/i.test(b.getAttribute('aria-label') || '')
          : norm(b.textContent) === '›' || /sau|next/i.test(b.getAttribute('aria-label') || '')
      ) || null;
    };

    const ensureTab = (target) => {
      if (activeTabId() === target) return true;
      const tabBtn = findBtn('fashion-tab', target);
      if (tabBtn) {
        addLog(`Hoa khôi T6: Chuyển sang tab ${target === 'robe' ? 'Y phục' : 'Trang sức'}...`);
        tabBtn.click();
        return false;
      }
      return true;
    };

    const itemKey = (btn) => btn.dataset.id || norm(btn.textContent) || '__none__';

    for (let guard = 0; guard < 3; guard++) {
      if (dressState.mode === 'rewind_hair') {
        if (!ensureTab('hair')) return true;
        const prevBtn = findPageBtn('prev');
        if (prevBtn && dressState.pageSteps < 6) {
          dressState.pageSteps += 1;
          prevBtn.click();
          return true;
        }
        dressState.mode = 'scan_hair';
        dressState.pageSteps = 0;
        continue;
      }

      if (dressState.mode === 'scan_hair') {
        if (!ensureTab('hair')) return true;
        const hairs = findAllBtns('button[data-action="fashion-outfit"]');
        const untriedHair = hairs.find((b) => !dressState.triedHairs.has(itemKey(b)));
        if (untriedHair && dressState.triedHairs.size < 24) {
          const key = itemKey(untriedHair);
          dressState.triedHairs.add(key);
          addLog(`Hoa khôi T6: Thử trang sức "${norm(untriedHair.textContent).slice(0, 24)}"`);
          untriedHair.click();
          return true;
        }
        const nextBtn = findPageBtn('next');
        if (nextBtn && dressState.pageSteps < 8 && dressState.triedHairs.size < 24) {
          dressState.pageSteps += 1;
          nextBtn.click();
          return true;
        }
        dressState.mode = 'rewind_robe';
        dressState.pageSteps = 0;
        if (!ensureTab('robe')) return true;
        continue;
      }

      if (dressState.mode === 'rewind_robe') {
        if (!ensureTab('robe')) return true;
        const prevBtn = findPageBtn('prev');
        if (prevBtn && dressState.pageSteps < 6) {
          dressState.pageSteps += 1;
          prevBtn.click();
          return true;
        }
        dressState.mode = 'pick_robe';
        dressState.pageSteps = 0;
        continue;
      }

      // dressState.mode === 'pick_robe'
      if (!ensureTab('robe')) return true;
      if (dressState.robeCount >= 18) break;
      const robes = findAllBtns('button[data-action="fashion-outfit"]');
      const untriedRobe = robes.find((b) => !dressState.triedRobes.has(itemKey(b)));
      if (untriedRobe) {
        const key = itemKey(untriedRobe);
        dressState.triedRobes.add(key);
        dressState.robeCount += 1;
        dressState.triedHairs.clear();
        dressState.mode = 'rewind_hair';
        dressState.pageSteps = 0;
        addLog(`Hoa khôi T6: Thử y phục #${dressState.robeCount} "${norm(untriedRobe.textContent).slice(0, 24)}"`);
        untriedRobe.click();
        return true;
      }
      const nextBtn = findPageBtn('next');
      if (nextBtn && dressState.pageSteps < 8) {
        dressState.pageSteps += 1;
        addLog('Hoa khôi T6: Sang trang Y phục tiếp theo...');
        nextBtn.click();
        return true;
      }
      break;
    }

    resetDressState();
    stopAndNotify('Đã thử hết tổ hợp Y phục × Trang sức nhưng chưa đạt chủ đề Hoa khôi — bạn hãy kiểm tra màu sắc / độ xa hoa nhé.');
    return false;
  }

  // ===== Xử lý sự kiện có % tỉ lệ (CAO NHẤT bình thường / THẤP NHẤT khi Buông xuôi) =====
  function handleChoiceButtons() {
    const choiceBtns = findAllBtns('button[data-action="choose"]');
    if (choiceBtns.length === 0) return false;

    const parsed = choiceBtns.map((btn, idx) => {
      const small = btn.querySelector('small')?.textContent || btn.textContent || '';
      const m = small.match(/Thuận lợi\s*(\d+)\s*%/i) || small.match(/(\d+)\s*%/);
      return { btn, idx, rate: m ? parseInt(m[1], 10) : null, label: norm(btn.querySelector('strong')?.textContent || btn.textContent) };
    });

    const withRate = parsed.filter((x) => x.rate !== null);
    if (withRate.length > 0) {
      if (cfg.giveUpMode) {
        // Chế độ Buông xuôi: chọn tỉ lệ % THẤP NHẤT để dễ mất HP / tự chết
        withRate.sort((a, b) => a.rate - b.rate);
        const worst = withRate[0];
        addLog(`💀 Buông xuôi: Chọn "${worst.label.slice(0, 30)}" (${worst.rate}% thấp nhất)`, 'warn');
        worst.btn.click();
      } else {
        withRate.sort((a, b) => b.rate - a.rate);
        const best = withRate[0];
        addLog(`Sự kiện: Chọn "${best.label.slice(0, 32)}" (${best.rate}% cao nhất)`, 'win');
        best.btn.click();
      }
      return true;
    }

    // Ưu tiên dự thi họa thay vì "Đứng xem để học hỏi" khi bật tự vẽ tranh (và không ở chế độ Buông xuôi)
    if (!cfg.giveUpMode && cfg.autoPaint) {
      const examBtn = parsed.find((x) => /nhận giấy,\s*dự thi|xin dự thi họa|thi họa để thăng phẩm/i.test(x.label));
      if (examBtn) {
        noActivityTicks = 0;
        addLog(`🖌 Thi họa: Chọn "${examBtn.label.slice(0, 30)}" (sẽ tự vẽ luôn!)`, 'win');
        examBtn.btn.click();
        return true;
      }
    }

    if (!cfg.autoSkipNoRate) {
      stopAndNotify('Sự kiện không có lựa chọn tỉ lệ % — đã dừng theo cài đặt của bạn.');
      return true;
    }

    const skipBtn = choiceBtns.find((b) => /bỏ qua|từ chối|rời đi|không|thôi|lùi lại|tránh/i.test(norm(b.textContent)));
    const pick = skipBtn || choiceBtns[choiceBtns.length - 1];
    noActivityTicks = 0;
    addLog(`Sự kiện không có % → Bỏ qua ("${norm(pick.textContent).slice(0, 28)}")`);
    pick.click();
    return true;
  }

  // ===== Đọc phẩm vị hiện tại để biết đã lên Hoàng hậu chưa (loại trừ NPC khác) =====
  function readCurrentRank() {
    const els = document.querySelectorAll('.player-rank, .role-line, .hero-meta, .identity-rank, .top-role');
    for (const el of els) {
      if (el.closest?.('.npc-card, .ceremony-guest, .npc-coronation-scene, .modal')) continue;
      const t = norm(el.textContent);
      if (/hoàng thái hậu|hoàng hậu/i.test(t)) return t;
      const m = t.match(/(Hoàng Quý Phi|Quý Phi|Phi|Tần|Quý nhân|Thường tại|Đáp ứng|Thải nữ|Ngự nữ|Bảo lâm|Cung nữ)/i);
      if (m) return m[1];
    }
    const header = document.querySelector('main > header, .game-header, .top-bar, .hero-header');
    if (header) {
      const ht = norm(header.textContent);
      const m = ht.match(/(Hoàng Thái Hậu|Hoàng hậu|Hoàng Quý Phi|Quý Phi|Phi|Tần|Quý nhân|Thường tại|Đáp ứng|Thải nữ|Ngự nữ|Bảo lâm|Cung nữ)/i);
      if (m) return m[1];
    }
    return '';
  }

  function isMyEmpressDecree() {
    const dec = document.querySelector('.empress-decree');
    if (!dec || !isVisible(dec)) return false;
    if (dec.closest?.('.npc-coronation-scene')) return false;
    const txt = normLow(dec.textContent);
    if (txt.includes('nghe lời nương nương')) return false;
    return txt.includes('chiếu lập hoàng hậu');
  }

  // ===== TỰ GIẢI THI TRÍ NHỚ 3 VÒNG (Ghi nhớ ngự vật — dùng dataset.face chuẩn 100/100) =====
  function handleMemoryExam() {
    const grid = document.querySelector('.memory-grid');
    if (!grid || !isVisible(grid)) return false;

    const roundTxt = norm(document.querySelector('[data-memory-round]')?.textContent || '');
    if (roundTxt && roundTxt !== memoryRoundKey) {
      memoryRoundKey = roundTxt;
      memoryMap.clear();
    }

    const nextBtn = findBtn('memory-next');
    if (nextBtn && nextBtn.getAttribute('aria-hidden') !== 'true') {
      const btnTxt = normLow(nextBtn.textContent);
      // Nếu là "Sang vòng X" hoặc "Tổng kết · Nhận kết quả" -> mới xóa bộ nhớ vòng cũ
      // Nếu là "Úp lại hai thẻ" -> GIỮ NGUYÊN memoryMap để nhớ vị trí 2 thẻ vừa lật!
      if (/sang vòng|tổng kết|nhận kết quả/.test(btnTxt)) {
        memoryMap.clear();
        memoryRoundKey = '';
        addLog('🧠 Thi trí nhớ: Qua vòng / nhận kết quả!', 'win');
      }
      nextBtn.click();
      return true;
    }

    const cards = Array.from(grid.querySelectorAll('button.memory-card')).filter((c) => !c.hidden);
    if (cards.length === 0) return false;

    // Ưu tiên đọc data-face chính xác từ client.mjs (L40421)
    const getFaceSig = (card) => {
      if (card.dataset.face != null && card.dataset.face !== '') return `f:${card.dataset.face}`;
      const face = card.querySelector('.memory-card-face');
      if (!face) return '';
      return `${card.style.getPropertyValue('--memory-y') || ''}|${getComputedStyle(face).backgroundPosition || ''}`.trim();
    };

    const isFlipped = (card) => card.classList.contains('flipped');
    const isMatched = (card) => card.classList.contains('matched');

    // Ghi nhớ mọi thẻ có data-face / đang ngửa
    cards.forEach((c) => {
      const idx = c.dataset.index;
      if (idx == null) return;
      const sig = getFaceSig(c);
      if (sig && sig !== '|') memoryMap.set(idx, sig);
    });

    const activeFlipped = cards.filter((c) => isFlipped(c) && !isMatched(c));
    if (activeFlipped.length >= 2) return true;

    const unmatched = cards.filter((c) => !isMatched(c) && !c.disabled && isVisible(c));
    if (unmatched.length === 0) return true;

    if (activeFlipped.length === 1) {
      const openIdx = activeFlipped[0].dataset.index;
      const openSig = memoryMap.get(openIdx) || getFaceSig(activeFlipped[0]);
      if (openSig) {
        const pair = unmatched.find((c) => c.dataset.index !== openIdx && memoryMap.get(c.dataset.index) === openSig);
        if (pair) {
          pair.click();
          return true;
        }
      }
      const next = unmatched.find((c) => c.dataset.index !== openIdx && !memoryMap.has(c.dataset.index))
        || unmatched.find((c) => c.dataset.index !== openIdx);
      next?.click();
      return true;
    }

    // Ghép ngay 1 cặp đã biết chắc chắn
    const bySig = new Map();
    for (const c of unmatched) {
      const sig = memoryMap.get(c.dataset.index);
      if (!sig) continue;
      if (!bySig.has(sig)) bySig.set(sig, []);
      bySig.get(sig).push(c);
    }
    for (const arr of bySig.values()) {
      if (arr.length >= 2) {
        arr[0].click();
        return true;
      }
    }

    (unmatched.find((c) => !memoryMap.has(c.dataset.index)) || unmatched[0])?.click();
    return true;
  }

  // ===== TỰ XỬ LÝ TẤT CẢ CÁC MODAL & SỰ KIỆN TRÊN ĐƯỜNG LÊN HOÀNG HẬU (đối chiếu 174 action trong client.mjs) =====
  function handleSuperEmpressModals() {
    if (!cfg.autoEmpress && !cfg.autoCoronation) return false;

    const clickFirst = (list, labelFn) => {
      for (const sel of list) {
        const el = typeof sel === 'string' ? findBtn(sel) : sel;
        if (el && isVisible(el) && !el.disabled && !isAdElement(el)) {
          if (labelFn) addLog(labelFn(el), 'win');
          el.click();
          return true;
        }
      }
      return false;
    };

    // 1. Mở đầu kiếp mới (begin = "Nhận thân phận kiếp này", entry-story-next = "Một đời mới / Nhập cung")
    if (clickFirst(['begin', 'entry-story-next'], (el) => `✨ Bắt đầu: "${norm(el.textContent).slice(0, 26)}"`)) return true;

    // 2. Tất cả các chiếu chỉ / thông báo / thưởng / kết quả (14 action xác nhận từ client.mjs)
    const acceptActions = [
      'accept-dowry', 'accept-rank-decree', 'accept-npc-investiture', 'accept-decree',
      'accept-adoption-decree', 'accept-birth-notice', 'accept-rewards',
      'accept-moon-medical', 'accept-moon-notice', 'accept-moon-retaliation',
      'accept-female-notice', 'child-accept', 'date-finish', 'ack',
    ];
    if (cfg.autoSkipChests || cfg.autoEmpress) {
      if (clickFirst(acceptActions)) return true;
    }

    // 3. Đại lễ sắc phong (coronation)
    if (clickFirst(['npc-coronation-skip'], () => '⏭ Xin vắng mặt lễ phong NPC khác cho nhanh.')) return true;
    const envNone = findBtn('coronation-envelopes', 'none');
    if (envNone) {
      addLog('💰 Đại lễ: Chọn Không phát phong bao (tiết kiệm bạc).');
      envNone.click();
      return true;
    }
    if (clickFirst(['coronation-next'], (el) => `👑 Đại lễ sắc phong: "${norm(el.textContent).slice(0, 26)}"`)) return true;

    // 4. Tuyến Khế ước (pact-choice) — LUÔN đồng ý (tránh bị cắn -50 HP & mất linh thú!)
    const pactBtns = findAllBtns('button[data-action="pact-choice"]');
    if (pactBtns.length > 0 && !cfg.giveUpMode) {
      const ok = pactBtns.find((b) => !/refuse|cự tuyệt|từ chối/i.test(`${b.dataset.id || ''} ${norm(b.textContent)}`)) || pactBtns[0];
      addLog(`🐾 Khế ước: Chọn "${norm(ok.textContent).slice(0, 26)}"`, 'win');
      ok.click();
      return true;
    }

    // 5. Vô sinh -> tự nhận con nuôi / con đỡ đầu để còn lên Hoàng Thái Hậu!
    if (!cfg.giveUpMode && (findBtn('adoption-choice', 'royal') || findBtn('adoption-choice', 'godchild'))) {
      const adoptBtn = findBtn('adoption-choice', 'royal') || findBtn('adoption-choice', 'godchild');
      addLog('👶 Ân chỉ nhận con: Tự nhận hoàng nhi / con đỡ đầu!', 'win');
      adoptBtn.click();
      return true;
    }

    // 6. Bí mật dưới hàng liễu (imperial-secret)
    if (clickFirst(['secret-next'], () => '🌿 Bí mật dưới hàng liễu: Tiếp tục.')) return true;
    const secBtns = findAllBtns('button[data-action="secret-choice"]');
    if (secBtns.length > 0 && !cfg.giveUpMode) {
      const pick = secBtns.find((b) => /keep|giữ kín|agree|nhận lời|accept/i.test(`${b.dataset.id || ''} ${norm(b.textContent)}`)) || secBtns[0];
      addLog(`🌿 Bí mật: "${norm(pick.textContent).slice(0, 26)}"`);
      pick.click();
      return true;
    }

    // 7. Các lựa chọn cốt truyện thăng phẩm / lập Hoàng hậu (story-choice)
    const storyBtns = findAllBtns('button[data-action="story-choice"]');
    if (storyBtns.length > 0 && !cfg.giveUpMode) {
      const findById = (id) => storyBtns.find((b) => b.dataset.id === id);
      const findByText = (rx) => storyBtns.find((b) => rx.test(norm(b.textContent)));

      const exam = findById('exam');
      if (exam && !/chưa đủ/i.test(norm(exam.textContent))) {
        addLog('🖌 Đại khảo: Vào thi họa để thăng phẩm!', 'win');
        exam.click();
        return true;
      }
      const play = findById('play');
      if (play && cfg.autoEmpress && (cfg.autoGuqin || cfg.autoCaro)) {
        addLog(`🎮 Tự nhận lời: "${norm(play.textContent).slice(0, 26)}"`, 'win');
        play.click();
        return true;
      }
      const accept = findById('accept');
      if (accept && /đại thần|đại lễ|lĩnh chỉ|lập hậu|du hồ|thị tẩm/i.test(norm(accept.textContent))) {
        addLog(`👑 Nhận lời: "${norm(accept.textContent).slice(0, 28)}"`, 'win');
        accept.click();
        return true;
      }
      const reveal = findById('reveal');
      if (reveal) { addLog('👑 Nghe kết quả nghị bàn lập hậu!', 'win'); reveal.click(); return true; }
      const leave = findById('leave');
      if (leave) { addLog('⏳ Chưa đủ phiếu — lui về chờ dịp lập hậu sau.'); leave.click(); return true; }

      const contest = findById('contest');
      if (contest) {
        const m = norm(contest.textContent).match(/(\d+)\s*%/);
        const odds = m ? parseInt(m[1], 10) : 0;
        if (odds >= 65) {
          addLog(`👑 Tranh đoạt phụng vị (${odds}% đủ cao)!`, 'win');
          contest.click();
          return true;
        }
        const skip = findById('skip');
        if (skip) {
          addLog(`🛡 Tỉ lệ tranh ngôi ${odds}% hơi thấp → bỏ qua chờ cao hơn!`, 'warn');
          skip.click();
          return true;
        }
      }
      const guard = findById('guard');
      if (guard) { addLog('🛡 Báo thù: Thuê hộ vệ (+20% chặn sát thủ)!', 'win'); guard.click(); return true; }
      const defend = findById('defend');
      if (defend) { defend.click(); return true; }
      const bribe = findById('bribe');
      if (bribe) {
        const m = norm(bribe.textContent).match(/(\d+)\s*%/);
        const odds = m ? parseInt(m[1], 10) : 0;
        if (odds >= 60) { addLog(`💰 Hối lộ thăng chức (${odds}%)!`, 'win'); bribe.click(); return true; }
        const skip = findById('skip');
        if (skip) { skip.click(); return true; }
      }
      if (cfg.autoEmpress) {
        const stay = findById('stay') || findById('skip') || findByText(/từ chối|ở lại trong cung|hẹn kỳ sau|giữ phẩm vị/i);
        if (stay) {
          addLog(`👑 Giữ lộ trình lên Hoàng hậu: "${norm(stay.textContent).slice(0, 26)}"`);
          stay.click();
          return true;
        }
      }
    }

    // 8. Khi bật SUPER → Hoàng hậu: TỰ CHẠY QUA tất cả sự kiện đặc biệt để không bao giờ bị kẹt!
    if (cfg.autoEmpress && !cfg.giveUpMode) {
      // Tuyến Yêu phi (favored-choice)
      const favBtns = findAllBtns('button[data-action="favored-choice"]');
      if (favBtns.length > 0) {
        const pick = favBtns.find((b) => ['accept', 'next', 'consort', 'skip'].includes(b.dataset.id))
          || favBtns.find((b) => !/sacrifice|temple|assassinate/i.test(b.dataset.id || ''))
          || favBtns[0];
        addLog(`🌸 Yêu phi: "${norm(pick.textContent).slice(0, 26)}"`, 'win');
        pick.click();
        return true;
      }

      // Thị tẩm (imperial-night)
      const nightContra = findAllBtns('button[data-action="night-contraception"]');
      if (nightContra.length > 0) {
        // Không uống thuốc tránh thai -> tăng cơ hội có Hoàng tử lên Hoàng hậu!
        const keep = nightContra.find((b) => /không|bỏ qua|từ chối|no|skip/i.test(`${b.dataset.id || ''} ${norm(b.textContent)}`)) || nightContra[nightContra.length - 1];
        addLog('🌙 Thị tẩm: Không dùng thuốc tránh thai (tăng cơ hội có Hoàng tử).');
        keep.click();
        return true;
      }
      if (clickFirst(['night-enter', 'night-finish'], (el) => `🌙 Thị tẩm: "${norm(el.textContent).slice(0, 24)}"`)) return true;

      // Du hồ (lake)
      const ambushBtns = findAllBtns('button[data-action="lake-ambush"]');
      if (ambushBtns.length > 0) {
        const hp = readStats().health ?? 80;
        const rescue = ambushBtns.find((b) => b.dataset.id === 'rescue');
        const hide = ambushBtns.find((b) => b.dataset.id === 'hide');
        const pick = (hp >= 55 && rescue) ? rescue : (hide || ambushBtns[0]);
        addLog(`🌊 Thích khách trên hồ (HP ${hp}): "${norm(pick.textContent).slice(0, 24)}"`, 'warn');
        pick.click();
        return true;
      }
      if (clickFirst(['lake-enter', 'lake-reward', 'lake-leave'], (el) => `🌊 Du hồ: "${norm(el.textContent).slice(0, 24)}"`)) return true;

      // Tiệc đầu năm (festival)
      if (clickFirst(['festival-accept', 'festival-enter', 'festival-wish', 'festival-draw', 'festival-leave'], (el) => `🎆 Tiệc đầu năm: "${norm(el.textContent).slice(0, 24)}"`)) return true;

      // Hồ ước nguyện (wishing-pool)
      if (clickFirst(['wish-leave'], () => '✨ Rời hồ ước nguyện cho nhanh.')) return true;

      // Sự kiện phụ (side-event) & Tỷ muội (sister-event)
      const sideBtns = findAllBtns('button[data-action="side-choice"]');
      if (sideBtns.length > 0) {
        const pick = sideBtns.find((b) => /receive|accept|nhận|đồng ý|giữ|bỏ qua|rời/i.test(`${b.dataset.id || ''} ${norm(b.textContent)}`)) || sideBtns[0];
        addLog(`📌 SK phụ: "${norm(pick.textContent).slice(0, 26)}"`);
        pick.click();
        return true;
      }
      const sisBtns = findAllBtns('button[data-action="sister-choice"]');
      if (sisBtns.length > 0) {
        const pick = sisBtns.find((b) => /accept|agree|help|yes|đồng ý|nhận|giúp/i.test(`${b.dataset.id || ''} ${norm(b.textContent)}`)) || sisBtns[0];
        addLog(`🤝 Tỷ muội: "${norm(pick.textContent).slice(0, 26)}"`);
        pick.click();
        return true;
      }

      // Làm hộp trà (tea) nếu lỡ mở
      if (clickFirst(['tea-pack'], () => '🍵 Đóng hộp trà.')) return true;
      // Nút vào kỳ thi (examination)
      if (clickFirst(['examination'], () => '📝 Vào kỳ thi!')) return true;
    }

    return false;
  }

  // ===== Vòng lặp quyết định chính =====
  function step() {
    if (!running || paintingBusy) return;

    // 0. Nếu đang bật SUPER → Hoàng hậu và ĐÃ LÊN HOÀNG HẬU -> dừng & réo chúc mừng!
    if (cfg.autoEmpress && !cfg.giveUpMode) {
      const rank = readCurrentRank();
      if (/^hoàng hậu$|^hoàng thái hậu$/i.test(rank) || (isMyEmpressDecree() && !findBtn('coronation-next'))) {
        cfg.autoEmpress = false;
        saveCfg();
        stopAndNotify(`👑 CHÚC MỪNG! ĐÃ BĂNG BĂNG LÊN "${(rank || 'HOÀNG HẬU').toUpperCase()}" THÀNH CÔNG!`, 'win', 1040, 8, true);
        return;
      }
    }

    // 0a. Sự kiện CÂU CÁ (minigame trên hồ): tự canh ô vàng 45–55% -> 5 sao, hoặc réo báo
    if (document.querySelector('.lake-fishing') || document.querySelector('[data-fish-time]')) {
      if (cfg.autoFish) {
        ensureFishLoop();
        return;
      }
      if (cfg.alertFishing) {
        stopAndNotify('🎣 CÓ SỰ KIỆN CÂU CÁ! Mời bạn vào tự câu nhé!', 'win', 880, 5, true);
        return;
      }
    }

    // 0b. Tự chơi ĐÁNH ĐÀN (Guqin)
    if (document.querySelector('.qin-stage')) {
      const finishBtn = findBtn('guqin-finish');
      if (finishBtn) {
        stopGuqinLoop();
        addLog('🎵 Nhận kết quả khúc đàn!', 'win');
        finishBtn.click();
        return scheduleNext(450);
      }
      if (cfg.autoGuqin) {
        ensureGuqinLoop();
        return;
      }
      stopAndNotify('🎵 GẶP SỰ KIỆN ĐÁNH ĐÀN! Bật "Tự chơi Đánh đàn" hoặc tự chơi nhé.', 'win', 880, 5, true);
      return;
    }

    // 0c. Tự chơi XO (Caro ngự uyển 11x11)
    if (document.querySelector('.caro-board')) {
      const caroFinish = document.querySelector('button[data-action="caro-finish"].primary:not(:disabled)');
      if (caroFinish && isVisible(caroFinish)) {
        addLog('⭕ Caro xong ván → Bấm Tiếp tục!', 'win');
        caroFinish.click();
        return scheduleNext(450);
      }
      if (cfg.autoCaro) {
        const moveBtn = pickBestCaroCell();
        if (moveBtn) {
          moveBtn.click();
          return scheduleNext(280);
        }
        return scheduleNext(350);
      }
      stopAndNotify('❌⭕ Gặp ván Caro ngự uyển — bật "Tự chơi XO" hoặc tự đánh nhé.', 'warn', 760, 4, true);
      return;
    }

    // 0d. Tự vẽ tranh đầu game / tuyển tú / đại khảo / thêu túi
    if (document.getElementById('drawing') && document.getElementById('reference')) {
      if (cfg.autoPaint) {
        if (drawPaintingAuto(cfg.autoSubmitPaint)) return;
      } else {
        stopAndNotify('Đang ở màn vẽ tranh — bấm nút "🖌 Tự vẽ tranh ngay" trên panel.', 'warn', 740, 3, true);
        return;
      }
    }

    // 0d2. Tự giải thi Ghi nhớ ngự vật (3 vòng) & tự qua mở đầu / đại lễ sắc phong / lập hậu
    if (cfg.autoMemory && handleMemoryExam()) {
      return scheduleNext(280);
    }
    if (handleSuperEmpressModals()) {
      return scheduleNext(Math.max(cfg.delayMs, 260));
    }

    // 0e. Réo to khi gặp DU HỒ, THỊ TẨM & các sự kiện đặc biệt (bỏ qua khi bật SUPER → Hoàng hậu để đi băng băng!)
    if (!cfg.giveUpMode && !cfg.autoEmpress && cfg.alertSpecialEvents) {
      if (document.querySelector('.lake-trip, .lake-ambush, .lake-dressing, .lake-reward')) {
        stopAndNotify('🔔 SỰ KIỆN DU HỒ! Vào tự chọn / ngắm cảnh / nhận thưởng ngay!', 'win', 920, 6, true);
        return;
      }
      if (document.querySelector('.imperial-night, .night-dressing, .consort-night-fullscreen, .pact-night')) {
        stopAndNotify('🔔 SỰ KIỆN THỊ TẨM! Vào tự chơi ngay!', 'win', 960, 6, true);
        return;
      }
      const activeModal = document.querySelector('#modal-root, .modal, dialog[open]');
      if (activeModal && isVisible(activeModal)) {
        const mt = normLow(activeModal.textContent);
        const modalAlerts = [
          [/triệu kiến\s*·\s*du hồ|nhận lời\s*·\s*du hồ|thích khách trên hồ|y phục du hồ|ở bên hoàng đế đêm nay/, '🔔 SỰ KIỆN DU HỒ! Vào tự quyết định ngay!'],
          [/hoàng đế lật thẻ bài|nhận lời thị tẩm|mật lệnh\s*·\s*thân vương nhắc hẹn|kỳ ngộ\s*·\s*lệnh triệu kiến|tỵ tử thang/, '🔔 SỰ KIỆN THỊ TẨM / TRIỆU KIẾN! Vào tự chơi ngay!'],
          [/yêu phi hoạ quốc|hoàng đế triệu kiến|ngự giá ghé thăm/, '🎉 GẶP TUYẾN YÊU PHI / HOÀNG ĐẾ!'],
          [/bạch nguyệt quang.*(trở về|vu oan|bên hồ)/, '⚠ SỰ KIỆN BẠCH NGUYỆT QUANG! Vào tự xử lý!'],
          [/kỳ ngộ bên rèm ngọc|một lần đặc tuyển|bí mật dưới hàng liễu/, '🔔 KỲ NGỘ ĐẶC BIỆT! Vào xem ngay!'],
          [/sắc lập hoàng hậu|ý chỉ lập hậu|đại lễ sắc phong|chiếu chỉ sắc phong/, '👑 SẮC PHONG / LẬP HẬU! Vào tự quyết định!'],
          [/cùng người du ngoạn thiên hạ/, '🔔 HOÀNG ĐẾ RỦ DU NGOẠN THIÊN HẠ!'],
          [/một lời cầu hôn|mật thư ngoài cửa son|mật thư dưới gối/, '💌 SỰ KIỆN CẦU HÔN / MẬT THƯ!'],
          [/hỏa hoạn trong cung|linh miêu trong vườn vắng|huyền thú trả thù/, '⚠ BIẾN CỐ NGUY HIỂM! Vào xử lý ngay!'],
          [/khó sinh\s*·\s*tin từ tẩm điện|tin mừng trong cung|sinh hoàng tự|ân thưởng sau sinh/, '👶 TIN MỪNG / SINH NỞ TRONG CUNG!'],
        ];
        // Không réo nhầm ở màn phối đồ Hoa khôi T6
        if (!document.querySelector('.fashion-dressing')) {
          for (const [rx, msg] of modalAlerts) {
            if (rx.test(mt)) {
              stopAndNotify(msg, 'win', 920, 5, true);
              return;
            }
          }
        }
      }
    }

    // 1. Màn kết thúc Hoa khôi (winner / skip-result) -> CHECK ĐƯỢC SỦNG HAY KHÔNG
    const claimBtn = findBtn('fashion-claim');
    if (claimBtn) {
      const txt = norm(claimBtn.textContent);
      const isFavored = /thị tẩm|rương ngọc|trở về viện/i.test(txt);
      if (isFavored && !cfg.giveUpMode) {
        fashionMissed = false;
        stopAndNotify(`🎉 ĐƯỢC SỦNG! Thắng Hoa khôi T6 ("${txt}"). Vào nói chuyện với Hoàng đế ngay!`, 'win', 960, 6, true);
        return;
      }
      fashionMissed = true;
      addLog(`Hoa khôi T6: KHÔNG được sủng ("${txt}")`, 'warn');
      claimBtn.click();
      if (cfg.giveUpMode) return scheduleNext(450);
      stopAndNotify('Không được sủng ở Hoa khôi T6! Bấm nút đỏ "💀 Buông xuôi (chọn % thấp cho tự chết)" nếu muốn HP tự tụt về 0.', 'lose', 360, 3, true);
      return;
    }

    // 2. Xác nhận bỏ qua cảnh Hoa khôi
    const skipConfirm = document.querySelector('.fashion-skip-confirm button.primary, .fashion-skip-confirm button[data-action]');
    if (skipConfirm && isVisible(skipConfirm) && !skipConfirm.disabled) {
      addLog('Hoa khôi T6: Xác nhận Skip miễn phí.');
      skipConfirm.click();
      return scheduleNext(350);
    }

    // 3. Màn Hoa khôi đang chiếu (scene / awards)
    if (cfg.autoFashionSkip) {
      const skipBtn = findBtn('fashion-skip');
      if (skipBtn) {
        addLog('Hoa khôi T6: Bấm Skip Miễn phí.');
        skipBtn.click();
        return scheduleNext(350);
      }
    }
    const fashionNext = findBtn('fashion-next');
    if (fashionNext) {
      fashionNext.click();
      return scheduleNext(280);
    }

    // 4. Màn phối đồ Hoa khôi (dress)
    if (document.querySelector('.fashion-dressing')) {
      if (!cfg.autoFashionDress) {
        stopAndNotify('Lễ hội Hoa khôi T6 đã mở phối đồ — hãy tự chọn trang phục.', 'warn', 760, 3, true);
        return;
      }
      if (handleFashionDress()) scheduleNext(320);
      return;
    }

    // 5. Lời mời Hoa khôi (invite) -> tự vào phối đồ
    const fashionInvite = document.querySelector('.fashion-invitation');
    if (fashionInvite && isVisible(fashionInvite)) {
      if (!cfg.autoFashionDress) {
        stopAndNotify('Lễ hội Hoa khôi T6 đã gửi lời mời.', 'warn', 760, 3, true);
        return;
      }
      const goBtn = fashionInvite.querySelector('button.primary:not(:disabled), button[data-action]:not(:disabled)');
      if (goBtn) {
        resetDressState();
        addLog('Hoa khôi T6: Tự động vào phối đồ dự hội!', 'win');
        goBtn.click();
        return scheduleNext(450);
      }
    }

    // 6. Tuyến Yêu phi / Hoàng đế triệu kiến -> ĐƯỢC SỦNG! (bỏ qua nếu đang Buông xuôi hoặc SUPER → Hoàng hậu)
    if (!cfg.giveUpMode && !cfg.autoEmpress && document.querySelector('.favored-cg, .favored-question, [data-favored-cg], button[data-action="favored-choice"]')) {
      stopAndNotify('🎉 GẶP TUYẾN YÊU PHI! Hãy vào nói chuyện với Hoàng đế!', 'win', 960, 6, true);
      return;
    }

    // 7. Sự kiện / Biến cố đang mở -> CAO NHẤT (hoặc THẤP NHẤT khi Buông xuôi)
    if (handleChoiceButtons()) {
      return scheduleNext(cfg.delayMs);
    }

    // 8. Tự bỏ qua / nhận nhanh RƯƠNG ĐỒ, quà & các thông báo kết quả
    if (cfg.autoSkipChests) {
      for (const act of ['ack', 'accept-birth-notice', 'accept-moon-medical', 'accept-moon-notice', 'accept-moon-retaliation', 'accept-female-notice']) {
        const b = findBtn(act);
        if (b) {
          b.click();
          return scheduleNext(260);
        }
      }
      const closeBtn = findBtn('close');
      if (closeBtn && /^(đã nhận|đóng|hiểu rồi|xong|tiếp tục|bỏ qua|nhận|mở rương)$/i.test(norm(closeBtn.textContent))) {
        closeBtn.click();
        return scheduleNext(260);
      }
    }

    // 9. Nút sự kiện chờ (resume)
    const resumeBtn = findBtn('resume');
    if (resumeBtn) {
      const label = norm(resumeBtn.textContent);
      const low = label.toLowerCase();
      // Nếu là rương đồ / quà -> tự mở/nhận cho nhanh
      if (cfg.autoSkipChests && /nhận rương|mở rương|nhận quà/.test(low)) {
        addLog(`🎁 Bỏ qua nhanh: "${label.slice(0, 30)}"`);
        resumeBtn.click();
        return scheduleNext(320);
      }
      // Nếu đã qua đời / xem kết cục ở chế độ Buông xuôi -> dừng báo thành công
      if (cfg.giveUpMode && /kiếp này đã khép|xem kết cục/.test(low)) {
        cfg.giveUpMode = false;
        saveCfg();
        stopAndNotify('💀 Nhân vật đã tự qua đời (về 0 HP)! Bấm "Xem kết cục" để nhận +1 điểm luân hồi.', 'win', 880, 4, true);
        return;
      }
      // Réo to cho Du hồ / Thị tẩm / Hoàng đế / Bạch nguyệt quang / Sắc phong / Cầu hôn / Bỏ trốn / Buổi hẹn / Sinh nở
      if (!cfg.giveUpMode && !cfg.autoEmpress && cfg.alertSpecialEvents && (
        resumeBtn.classList.contains('imperial-pending') ||
        /du hồ|thị tẩm|lật thẻ bài|mật lệnh|cầu hôn|mật thư|bạch nguyệt quang|yêu phi|đặc tuyển|rèm ngọc|hàng liễu|sắc phong|lập hậu|du ngoạn|hỏa hoạn|linh miêu|huyền thú|khó sinh|tin mừng|hoàng tự|ân chỉ|kim lan|buổi hẹn|thái y bẩm báo/.test(low)
      )) {
        stopAndNotify(`🔔 SỰ KIỆN ĐẶC BIỆT: "${label}"! Vào tự chơi ngay!`, 'win', 940, 6, true);
        return;
      }
      addLog(`Mở sự kiện chờ: "${label.slice(0, 32)}"`);
      resumeBtn.click();
      return scheduleNext(300);
    }

    // 10. Đọc lịch & chỉ số
    const cal = readCalendar();
    const stats = readStats();
    const stamina = readStamina();
    const monthBtn = findMonthBtn();

    // Kiểm tra Năm/Tháng đích (không dừng nếu đang ở chế độ Buông xuôi, SUPER → Hoàng hậu, hoặc targetYear = 0)
    if (cal) {
      const mKey = `${cal.year}-${cal.month}`;
      if (mKey !== lastMonthKey) {
        lastMonthKey = mKey;
        noActivityTicks = 0;
      }
    }
    if (
      !cfg.giveUpMode &&
      !cfg.autoEmpress &&
      cal &&
      cfg.targetYear > 0 &&
      (cal.year > cfg.targetYear || (cal.year === cfg.targetYear && cal.month > cfg.targetMonth))
    ) {
      stopAndNotify(`⏰ Đã qua mốc Năm ${cfg.targetYear} · Tháng ${cfg.targetMonth} (hiện tại Năm ${cal.year} · T${cal.month}). Chỉnh lại Năm/Tháng đích để chạy tiếp!`, 'win', 760, 2);
      return;
    }

    // Chế độ Buông xuôi HOẶC chế độ bấm thẳng +1 THÁNG -> bỏ qua rèn luyện & Y quan
    if ((cfg.giveUpMode || cfg.fastMonthOnly) && monthBtn) {
      const label = cal ? `T${cal.month}` : 'Đổi màn';
      const hpTxt = typeof stats.health === 'number' ? ` (HP: ${stats.health})` : '';
      addLog(`${cfg.giveUpMode ? '💀 Buông xuôi' : label}: Bấm +1 THÁNG${hpTxt}`, cfg.giveUpMode ? 'warn' : 'month');
      monthBtn.click();
      return scheduleNext(Math.max(cfg.delayMs, 380));
    }

    // Hoạt động hàng tháng khi bình thường và còn thể lực
    if (cal) {
      const hasStamina = stamina ? stamina.cur > 0 : !!document.querySelector('button[data-action="activity"]:not(:disabled)');
      if (hasStamina) {
        if (typeof stats.health === 'number' && stats.health < cfg.hpThreshold) {
          const treatBtn = findBtn('treat', 'medicine');
          if (treatBtn) {
            noActivityTicks = 0;
            addLog(`T${cal.month}: HP ${stats.health} < ${cfg.hpThreshold} → Y quan`, 'heal');
            if (triggerClick(treatBtn, `treat:${cal.month}:${stats.health}`)) scheduleNext();
            return;
          }
          addLog(`T${cal.month}: Hết bạc / Y quan khóa → bỏ qua Y quan, rèn tiếp!`, 'warn');
        }
        const pool = cfg.includeExtraStats ? [...CORE_STATS, ...EXTRA_STATS] : CORE_STATS;
        const available = pool
          .map((s) => ({ ...s, val: typeof stats[s.key] === 'number' ? stats[s.key] : 999, btn: findBtn(s.action, s.id) }))
          .filter((s) => s.btn);
        if (available.length > 0) {
          noActivityTicks = 0;
          available.sort((a, b) => a.val - b.val);
          const pick = available[0];
          addLog(`T${cal.month}: ${pick.actName} (${pick.label}: ${pick.val === 999 ? '?' : pick.val})`);
          if (triggerClick(pick.btn, `act:${cal.month}:${pick.id}:${pick.val}`)) scheduleNext();
          return;
        }
        // CHỐNG BỎ THÁNG SỚM: còn thể lực nhưng nút rèn chưa hiện -> chờ thay vì bấm +1 THÁNG!
        noActivityTicks++;
        if (stamina && stamina.cur > 0) {
          if (noActivityTicks >= 8) {
            noActivityTicks = 0;
            stopAndNotify(`⚠ T${cal.month} còn ${stamina.cur} thể lực nhưng chưa thấy nút rèn điểm — đã tạm dừng để tránh hụt điểm.`);
            return;
          }
          return scheduleNext(Math.max(cfg.delayMs, 380));
        }
      }
    }

    // 11. Hết thể lực / đổi màn -> chỉ bấm +1 THÁNG khi đã chắc chắn hết thể lực
    if (stamina && stamina.cur > 0) {
      return scheduleNext(Math.max(cfg.delayMs, 420));
    }
    if (!stamina && noActivityTicks < 3) {
      noActivityTicks++;
      return scheduleNext(Math.max(cfg.delayMs, 420));
    }
    noActivityTicks = 0;
    if (monthBtn) {
      const label = cal ? `T${cal.month}` : 'Đổi màn';
      addLog(`${label}: Bấm +1 THÁNG`, 'month');
      monthBtn.click();
      return scheduleNext(Math.max(cfg.delayMs, 450));
    }

    scheduleNext(Math.max(cfg.delayMs, 520));
  }

  // ===== Giao diện nổi (Shadow DOM) =====
  const host = document.createElement('div');
  host.id = HOST_ID;
  host.style.cssText = 'position:fixed;right:12px;bottom:14px;z-index:2147483640;';
  document.body.appendChild(host);

  const shadow = host.attachShadow({ mode: 'open' });
  shadow.innerHTML = `
    <style>
      :host { all: initial; }
      * { box-sizing: border-box; font-family: system-ui, -apple-system, 'Segoe UI', Roboto, sans-serif; }
      .fab {
        display: flex; align-items: center; gap: 6px;
        background: linear-gradient(135deg, #5c1f24, #8b2f35);
        color: #fdf6e7; border: 1px solid #d4a657;
        border-radius: 999px; padding: 9px 14px;
        font-size: 13px; font-weight: 600; cursor: pointer;
        box-shadow: 0 6px 20px rgba(0,0,0,0.35);
      }
      .fab .dot { width: 8px; height: 8px; border-radius: 50%; background: #d4a657; }
      .fab.on .dot { background: #4ade80; box-shadow: 0 0 8px #4ade80; }
      .panel {
        width: min(344px, calc(100vw - 24px));
        background: #1a1212; color: #f7efe2;
        border: 1px solid rgba(212, 166, 87, 0.55);
        border-radius: 14px; overflow: hidden;
        box-shadow: 0 12px 32px rgba(0,0,0,0.52);
        font-size: 12.5px;
      }
      .hd {
        display: flex; align-items: center; justify-content: space-between;
        padding: 10px 12px;
        background: linear-gradient(135deg, #4b181d, #2d1417);
        border-bottom: 1px solid rgba(212,166,87,0.3);
      }
      .hd strong { font-size: 13px; color: #f3d28c; }
      .icon-btn {
        background: rgba(255,255,255,0.08); color: #f7efe2; border: 1px solid rgba(255,255,255,0.12);
        border-radius: 7px; padding: 3px 8px; font-size: 12px; cursor: pointer;
      }
      .bd { padding: 10px 12px; display: flex; flex-direction: column; gap: 7px; max-height: 78vh; overflow-y: auto; }
      .status-bar {
        padding: 6px 8px; border-radius: 8px; background: rgba(255,255,255,0.05);
        color: #e6d8c3; font-size: 12px;
      }
      .alert { display: none; padding: 8px 10px; border-radius: 8px; line-height: 1.35; font-size: 12px; }
      .alert.show { display: block; }
      .alert.warn { background: rgba(217,119,6,0.2); border: 1px solid rgba(245,158,11,0.65); color: #fde68a; }
      .alert.win { background: rgba(22,163,74,0.24); border: 1px solid rgba(74,222,128,0.75); color: #bbf7d0; font-weight: 600; }
      .alert.lose { background: rgba(185,28,28,0.24); border: 1px solid rgba(248,113,113,0.75); color: #fecaca; font-weight: 600; }
      .row { display: grid; grid-template-columns: 1fr 1fr; gap: 8px; }
      label.field { display: flex; flex-direction: column; gap: 3px; color: #d7c7b0; font-size: 11.5px; }
      input[type="number"] {
        width: 100%; background: #2c1f1f; color: #fff; border: 1px solid rgba(212,166,87,0.35);
        border-radius: 7px; padding: 5px 8px; font-size: 12.5px;
      }
      .checks { display: flex; flex-direction: column; gap: 3.5px; font-size: 11.8px; color: #e6d8c3; }
      .checks label { display: flex; align-items: center; gap: 6px; cursor: pointer; }
      .actions { display: flex; gap: 6px; }
      .btn-main {
        flex: 1; padding: 9px 10px; border-radius: 9px; border: none; cursor: pointer;
        font-size: 13px; font-weight: 700;
        background: linear-gradient(135deg, #c9973e, #e2b862); color: #24130f;
      }
      .btn-main.stop { background: linear-gradient(135deg, #b91c1c, #dc2626); color: #fff; }
      .btn-sub {
        padding: 9px 9px; border-radius: 9px; border: 1px solid rgba(212,166,87,0.4);
        background: transparent; color: #f3d28c; font-size: 12px; cursor: pointer; white-space: nowrap;
      }
      .btn-paint {
        width: 100%; padding: 7px 10px; border-radius: 9px; border: 1px solid #60a5fa;
        background: rgba(37,99,235,0.22); color: #dbeafe;
        font-size: 12px; font-weight: 600; cursor: pointer;
      }
      .btn-super {
        width: 100%; padding: 9px 10px; border-radius: 9px; border: 1px solid #fde047;
        background: linear-gradient(135deg, #b45309, #eab308); color: #1c1008;
        font-size: 12.6px; font-weight: 800; cursor: pointer;
        box-shadow: 0 3px 12px rgba(234,179,8,0.28);
      }
      .btn-super.active { background: linear-gradient(135deg, #ca8a04, #facc15); box-shadow: 0 0 0 2px rgba(253,224,71,0.7); }
      .btn-giveup {
        width: 100%; padding: 9px 10px; border-radius: 9px; border: 1px solid #f87171;
        background: linear-gradient(135deg, #7f1d1d, #b91c1c); color: #fff;
        font-size: 12.2px; font-weight: 700; cursor: pointer;
      }
      .btn-giveup.active { background: linear-gradient(135deg, #dc2626, #ef4444); box-shadow: 0 0 0 2px rgba(248,113,113,0.55); }
      .btn-giveup.pulse { box-shadow: 0 0 0 2px rgba(248,113,113,0.45); }
      .log {
        max-height: 104px; overflow-y: auto; font-size: 11.2px; line-height: 1.4;
        background: rgba(0,0,0,0.28); border-radius: 8px; padding: 6px 8px;
        border: 1px solid rgba(255,255,255,0.08);
      }
      .log-item { color: #d6c8b6; margin-bottom: 2px; }
      .log-item.warn { color: #fcd34d; font-weight: 600; }
      .log-item.win { color: #86efac; font-weight: 600; }
      .log-item.heal { color: #86efac; }
      .log-item.month { color: #93c5fd; }
      .hidden { display: none !important; }
    </style>
    <button class="fab hidden" id="fab"><span class="dot"></span><span id="fabText">SUPER v3.0</span></button>
    <div class="panel" id="panel">
      <div class="hd">
        <strong>👑 Phượng Hoàng · SUPER v3.0</strong>
        <div style="display:flex;gap:5px;">
          <button class="icon-btn" id="btnCollapse" title="Thu gọn">–</button>
          <button class="icon-btn" id="btnHide" title="Ẩn">×</button>
        </div>
      </div>
      <div class="bd">
        <div class="status-bar" id="statusBar">Mở màn hình chính của game</div>
        <div class="alert" id="alertBox"></div>
        <button class="btn-super" id="btnSuperHH">👑 SUPER → Băng băng lên Hoàng hậu</button>
        <div class="row">
          <label class="field">Năm đích (0 = tự do)
            <input type="number" id="inTargetYear" min="0" max="50" value="${cfg.targetYear}">
          </label>
          <label class="field">Tháng đích (1–12)
            <input type="number" id="inTargetMonth" min="1" max="12" value="${cfg.targetMonth}">
          </label>
        </div>
        <div class="row">
          <label class="field">Ngưỡng Y quan (HP &lt;)
            <input type="number" id="inHp" min="5" max="95" value="${cfg.hpThreshold}">
          </label>
          <label class="field">Tốc độ (ms/bước)
            <input type="number" id="inDelay" min="180" max="2000" step="20" value="${cfg.delayMs}">
          </label>
        </div>
        <div class="checks">
          <label><input type="checkbox" id="chkMemory" ${cfg.autoMemory ? 'checked' : ''}> 🧠 Tự giải thi Ghi nhớ ngự vật (3 vòng)</label>
          <label><input type="checkbox" id="chkCoronation" ${cfg.autoCoronation ? 'checked' : ''}> 👑 Tự qua mở đầu / chiếu chỉ / đại lễ / nhận con nuôi</label>
          <label><input type="checkbox" id="chkExtra" ${cfg.includeExtraStats ? 'checked' : ''}> ⚖️ Dàn đều cả 7 tiêu chí (gồm Công trạng/Uy danh/Ân điển)</label>
          <label><input type="checkbox" id="chkFastMonth" ${cfg.fastMonthOnly ? 'checked' : ''}> ⚡ Bấm thẳng +1 THÁNG (bỏ qua rèn luyện)</label>
          <label><input type="checkbox" id="chkPaint" ${cfg.autoPaint ? 'checked' : ''}> 🖌 Tự vẽ tranh &amp; nộp (10/10 đề)</label>
          <label><input type="checkbox" id="chkGuqin" ${cfg.autoGuqin ? 'checked' : ''}> 🎵 Tự chơi Đánh đàn (Guqin)</label>
          <label><input type="checkbox" id="chkAutoFish" ${cfg.autoFish ? 'checked' : ''}> 🎣 Tự hỗ trợ câu cá 5 sao (ô vàng 45–55%)</label>
          <label><input type="checkbox" id="chkCaro" ${cfg.autoCaro ? 'checked' : ''}> ❌⭕ Tự chơi XO (Caro 11×11 thắng 100/100)</label>
          <label><input type="checkbox" id="chkChests" ${cfg.autoSkipChests ? 'checked' : ''}> 🎁 Bỏ qua nhanh nhận rương đồ &amp; quà</label>
          <label><input type="checkbox" id="chkFishing" ${cfg.alertFishing ? 'checked' : ''}> 🎣 Tắt tự câu thì réo chuông báo Câu cá</label>
          <label><input type="checkbox" id="chkSpecialEvents" ${cfg.alertSpecialEvents ? 'checked' : ''}> 🔔 Réo to SK lớn (tự tắt khi bật SUPER → Hoàng hậu)</label>
          <label><input type="checkbox" id="chkSkipNoRate" ${cfg.autoSkipNoRate ? 'checked' : ''}> SK không có % thì tự bỏ qua</label>
          <label><input type="checkbox" id="chkDress" ${cfg.autoFashionDress ? 'checked' : ''}> T6 tự phối đồ thi Hoa khôi</label>
          <label><input type="checkbox" id="chkSkipCg" ${cfg.autoFashionSkip ? 'checked' : ''}> Tự bấm Skip Miễn phí cảnh Hoa khôi</label>
          <label><input type="checkbox" id="chkSound" ${cfg.soundAlert ? 'checked' : ''}> Chuông réo + nháy tiêu đề tab khi có sự kiện</label>
        </div>
        <div class="actions">
          <button class="btn-main" id="btnToggle">▶ Chạy Auto</button>
          <button class="btn-sub" id="btnStep">1 bước</button>
        </div>
        <button class="btn-paint" id="btnPaintNow">🖌 Tự vẽ tranh ngay (nếu đang ở màn vẽ)</button>
        <button class="btn-giveup" id="btnGiveUp">💀 Buông xuôi (chọn % thấp cho tự chết)</button>
        <div class="log" id="logBox"></div>
      </div>
    </div>
  `;

  const $ = (id) => shadow.getElementById(id);

  function renderUI() {
    $('fab').classList.toggle('hidden', !cfg.collapsed);
    $('panel').classList.toggle('hidden', cfg.collapsed);
    $('fab').classList.toggle('on', running);
    $('fabText').textContent = cfg.autoEmpress && running ? '👑 SUPER → HH…' : cfg.giveUpMode && running ? '💀 Buông xuôi…' : running ? 'Đang auto…' : 'SUPER v3.0';

    const btn = $('btnToggle');
    btn.textContent = running ? '⏸ Tạm dừng' : '▶ Chạy Auto';
    btn.classList.toggle('stop', running);

    const sBtn = $('btnSuperHH');
    sBtn.classList.toggle('active', cfg.autoEmpress && running);
    sBtn.textContent = cfg.autoEmpress && running
      ? '👑 ĐANG BĂNG BĂNG LÊN HOÀNG HẬU — Bấm để tắt'
      : '👑 SUPER → Băng băng lên Hoàng hậu';

    const gBtn = $('btnGiveUp');
    gBtn.classList.toggle('active', cfg.giveUpMode);
    gBtn.classList.toggle('pulse', fashionMissed && !cfg.giveUpMode);
    gBtn.textContent = cfg.giveUpMode
      ? '💀 ĐANG BUÔNG XUÔI (% thấp + bỏ Y quan) — Bấm để tắt'
      : '💀 Buông xuôi (chọn % thấp cho tự chết)';

    const cal = readCalendar();
    const st = readStats();
    const stam = readStamina();
    const rank = readCurrentRank();
    const onPaint = !!(document.getElementById('drawing') && document.getElementById('reference'));
    $('statusBar').textContent = onPaint
      ? `Đang ở màn vẽ tranh (Đề ${(detectPaintingSubject() ?? -1) + 1 || '?'}/10)`
      : cal
        ? `Năm ${cal.year} · T${cal.month} | TL: ${stam ? stam.cur + '/' + stam.max : '?'} | HP: ${st.health ?? '?'}${rank ? ' | ' + rank : ''}`
        : `Đang ở cảnh sự kiện / minigame${rank ? ' (' + rank + ')' : ''}`;

    $('logBox').innerHTML = logs.length
      ? logs.map((l) => `<div class="log-item ${l.kind}">[${l.time}] ${l.msg.replace(/</g, '&lt;')}</div>`).join('')
      : '<div class="log-item">Bấm "👑 SUPER → Băng băng lên Hoàng hậu" để auto trọn gói tới ngôi Hoàng hậu!</div>';
  }

  $('btnCollapse').onclick = () => { cfg.collapsed = true; saveCfg(); renderUI(); };
  $('fab').onclick = () => { cfg.collapsed = false; saveCfg(); renderUI(); };
  $('btnHide').onclick = () => { running = false; stopGuqinLoop(); stopFishLoop(); stopTitleFlash(); if (timer) clearTimeout(timer); host.style.display = 'none'; };

  $('inTargetYear').onchange = (e) => { cfg.targetYear = Math.max(0, parseInt(e.target.value, 10) || 0); saveCfg(); };
  $('inTargetMonth').onchange = (e) => { cfg.targetMonth = Math.min(12, Math.max(1, parseInt(e.target.value, 10) || 6)); saveCfg(); };
  $('inHp').onchange = (e) => { cfg.hpThreshold = Math.min(95, Math.max(5, parseInt(e.target.value, 10) || 45)); saveCfg(); };
  $('inDelay').onchange = (e) => { cfg.delayMs = Math.max(180, parseInt(e.target.value, 10) || 260); saveCfg(); };
  $('chkMemory').onchange = (e) => { cfg.autoMemory = e.target.checked; saveCfg(); };
  $('chkCoronation').onchange = (e) => { cfg.autoCoronation = e.target.checked; saveCfg(); };
  $('chkExtra').onchange = (e) => { cfg.includeExtraStats = e.target.checked; saveCfg(); };
  $('chkFastMonth').onchange = (e) => { cfg.fastMonthOnly = e.target.checked; saveCfg(); };
  $('chkPaint').onchange = (e) => { cfg.autoPaint = e.target.checked; saveCfg(); };
  $('chkGuqin').onchange = (e) => { cfg.autoGuqin = e.target.checked; saveCfg(); };
  $('chkAutoFish').onchange = (e) => { cfg.autoFish = e.target.checked; saveCfg(); };
  $('chkCaro').onchange = (e) => { cfg.autoCaro = e.target.checked; saveCfg(); };
  $('chkChests').onchange = (e) => { cfg.autoSkipChests = e.target.checked; saveCfg(); };
  $('chkFishing').onchange = (e) => { cfg.alertFishing = e.target.checked; saveCfg(); };
  $('chkSpecialEvents').onchange = (e) => { cfg.alertSpecialEvents = e.target.checked; saveCfg(); };
  $('chkSkipNoRate').onchange = (e) => { cfg.autoSkipNoRate = e.target.checked; saveCfg(); };
  $('chkDress').onchange = (e) => { cfg.autoFashionDress = e.target.checked; saveCfg(); };
  $('chkSkipCg').onchange = (e) => { cfg.autoFashionSkip = e.target.checked; saveCfg(); };
  $('chkSound').onchange = (e) => { cfg.soundAlert = e.target.checked; saveCfg(); };

  $('btnPaintNow').onclick = () => {
    setAlert('');
    if (!drawPaintingAuto(false)) setAlert('Hiện chưa thấy màn vẽ tranh (#drawing / #reference).', 'warn');
  };

  $('btnSuperHH').onclick = () => {
    cfg.autoEmpress = !cfg.autoEmpress;
    if (cfg.autoEmpress) {
      cfg.giveUpMode = false;
      cfg.autoMemory = true;
      cfg.autoCoronation = true;
      cfg.autoPaint = true;
      cfg.autoSubmitPaint = true;
      cfg.autoGuqin = true;
      cfg.autoFish = true;
      cfg.autoCaro = true;
      cfg.autoFashionDress = true;
      cfg.autoFashionSkip = true;
      cfg.includeExtraStats = true;
      cfg.fastMonthOnly = false;
      saveCfg();
      stopTitleFlash();
      fashionMissed = false;
      running = true;
      stuckCount = 0;
      setAlert('👑 Đang chạy SUPER → Hoàng hậu! Tự vẽ, đàn, XO, câu cá, thi trí nhớ, sắc phong & chỉ dừng khi lên Hoàng hậu.', 'win');
      addLog('👑 Bật chế độ SUPER → Băng băng lên Hoàng hậu!', 'win');
      step();
    } else {
      saveCfg();
      setAlert('');
      addLog('Đã tắt chế độ SUPER → Hoàng hậu.');
      renderUI();
    }
  };

  $('btnGiveUp').onclick = () => {
    cfg.giveUpMode = !cfg.giveUpMode;
    if (cfg.giveUpMode) cfg.autoEmpress = false;
    saveCfg();
    stopTitleFlash();
    if (cfg.giveUpMode) {
      fashionMissed = false;
      running = true;
      setAlert('💀 Đang ở Chế độ Buông xuôi: bỏ Y quan, chọn % thấp nhất & bấm +1 THÁNG chờ HP về 0.', 'lose');
      addLog('Bật chế độ Buông xuôi (chọn % thấp nhất cho tự chết).', 'warn');
      step();
    } else {
      setAlert('');
      addLog('Đã tắt chế độ Buông xuôi.');
      renderUI();
    }
  };

  $('btnToggle').onclick = () => {
    running = !running;
    stopTitleFlash();
    if (running) {
      fashionMissed = false;
      setAlert('');
      stuckCount = 0;
      addLog(`Bắt đầu auto (${cfg.autoEmpress ? 'SUPER → Hoàng hậu' : cfg.giveUpMode ? 'Buông xuôi' : 'Năm ' + cfg.targetYear + ' · T' + cfg.targetMonth}).`);
      step();
    } else {
      stopGuqinLoop();
      stopFishLoop();
      if (timer) clearTimeout(timer);
      addLog('Đã tạm dừng.');
      renderUI();
    }
  };

  $('btnStep').onclick = () => {
    setAlert('');
    const prev = running;
    running = true;
    const oldTimer = timer;
    step();
    if (!prev) {
      running = false;
      if (timer && timer !== oldTimer) clearTimeout(timer);
    }
    renderUI();
  };

  setInterval(() => { if (!running) renderUI(); }, 1500);
  renderUI();
})();
