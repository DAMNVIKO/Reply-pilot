(function (root) {
  "use strict";

  var HOSTING_BASE_URL = "https://gen-lang-client-0964631349.web.app";

  // Level M QR Version specs (ISO/IEC 18004 Table 9, Versions 1..11)
  var VERSION_SPECS_M = [
    { version: 1, total: 26, ecPerBlock: 10, g1Blocks: 1, g1Data: 16, g2Blocks: 0, g2Data: 0, align: [] },
    { version: 2, total: 44, ecPerBlock: 16, g1Blocks: 1, g1Data: 28, g2Blocks: 0, g2Data: 0, align: [6, 18] },
    { version: 3, total: 70, ecPerBlock: 26, g1Blocks: 1, g1Data: 44, g2Blocks: 0, g2Data: 0, align: [6, 22] },
    { version: 4, total: 100, ecPerBlock: 18, g1Blocks: 2, g1Data: 32, g2Blocks: 0, g2Data: 0, align: [6, 26] },
    { version: 5, total: 134, ecPerBlock: 24, g1Blocks: 2, g1Data: 43, g2Blocks: 0, g2Data: 0, align: [6, 30] },
    { version: 6, total: 172, ecPerBlock: 16, g1Blocks: 4, g1Data: 27, g2Blocks: 0, g2Data: 0, align: [6, 34] },
    { version: 7, total: 196, ecPerBlock: 18, g1Blocks: 4, g1Data: 31, g2Blocks: 0, g2Data: 0, align: [6, 22, 38] },
    { version: 8, total: 242, ecPerBlock: 22, g1Blocks: 2, g1Data: 38, g2Blocks: 2, g2Data: 39, align: [6, 24, 42] },
    { version: 9, total: 292, ecPerBlock: 22, g1Blocks: 3, g1Data: 36, g2Blocks: 2, g2Data: 37, align: [6, 26, 46] },
    { version: 10, total: 346, ecPerBlock: 26, g1Blocks: 4, g1Data: 43, g2Blocks: 1, g2Data: 44, align: [6, 28, 50] },
    { version: 11, total: 404, ecPerBlock: 30, g1Blocks: 1, g1Data: 50, g2Blocks: 4, g2Data: 51, align: [6, 30, 54] }
  ];

  var GF_EXP = new Int32Array(512);
  var GF_LOG = new Int32Array(256);
  (function initGalois() {
    var x = 1;
    for (var i = 0; i < 255; i++) {
      GF_EXP[i] = x;
      GF_LOG[x] = i;
      x = x << 1;
      if ((x & 0x100) !== 0) x ^= 0x11D;
    }
    for (var j = 255; j < 512; j++) {
      GF_EXP[j] = GF_EXP[j - 255];
    }
  })();

  function gfMul(a, b) {
    if (a === 0 || b === 0) return 0;
    return GF_EXP[GF_LOG[a] + GF_LOG[b]];
  }

  function buildRsGenerator(degree) {
    var poly = [1];
    for (var i = 0; i < degree; i++) {
      var root = GF_EXP[i];
      var next = new Array(poly.length + 1).fill(0);
      for (var j = 0; j < poly.length; j++) {
        next[j] ^= poly[j];
        next[j + 1] ^= gfMul(poly[j], root);
      }
      poly = next;
    }
    return poly;
  }

  function computeRsRemainder(data, generator, ecCount) {
    var rem = new Array(ecCount).fill(0);
    for (var i = 0; i < data.length; i++) {
      var factor = data[i] ^ rem[0];
      for (var k = 0; k < ecCount - 1; k++) {
        rem[k] = rem[k + 1];
      }
      rem[ecCount - 1] = 0;
      if (factor !== 0) {
        for (var j = 0; j < ecCount; j++) {
          rem[j] ^= gfMul(generator[j + 1], factor);
        }
      }
    }
    return rem;
  }

  function utf8Bytes(str) {
    if (typeof TextEncoder !== "undefined") {
      return Array.from(new TextEncoder().encode(str));
    }
    var out = [];
    for (var i = 0; i < str.length; i++) {
      var c = str.charCodeAt(i);
      if (c < 0x80) out.push(c);
      else if (c < 0x800) out.push(0xc0 | (c >> 6), 0x80 | (c & 0x3f));
      else out.push(0xe0 | (c >> 12), 0x80 | ((c >> 6) & 0x3f), 0x80 | (c & 0x3f));
    }
    return out;
  }

  function encodeQrMatrix(content) {
    var text = (content && String(content).trim()) || HOSTING_BASE_URL;
    var bytes = utf8Bytes(text);

    var spec = null;
    for (var i = 0; i < VERSION_SPECS_M.length; i++) {
      var cand = VERSION_SPECS_M[i];
      var totalData = cand.g1Blocks * cand.g1Data + cand.g2Blocks * cand.g2Data;
      var countBits = cand.version <= 9 ? 8 : 16;
      var maxBytes = Math.floor((totalData * 8 - 4 - countBits) / 8);
      if (bytes.length <= maxBytes) {
        spec = cand;
        break;
      }
    }
    if (!spec) {
      throw new Error("QR URL exceeds maximum supported length (" + bytes.length + " bytes)");
    }

    var totalDataCw = spec.g1Blocks * spec.g1Data + spec.g2Blocks * spec.g2Data;
    var countBitsLen = spec.version <= 9 ? 8 : 16;
    var bits = [];
    function pushBits(val, len) {
      for (var b = len - 1; b >= 0; b--) {
        bits.push((val >>> b) & 1);
      }
    }
    pushBits(4, 4); // Byte mode
    pushBits(bytes.length, countBitsLen);
    for (var bi = 0; bi < bytes.length; bi++) {
      pushBits(bytes[bi] & 0xff, 8);
    }
    var capacityBits = totalDataCw * 8;
    var term = Math.min(4, capacityBits - bits.length);
    for (var ti = 0; ti < term; ti++) bits.push(0);
    while (bits.length % 8 !== 0) bits.push(0);

    var dataCw = new Array(totalDataCw);
    var cwIdx = 0;
    for (var bitPos = 0; bitPos < bits.length && cwIdx < totalDataCw; bitPos += 8) {
      var v = 0;
      for (var k = 0; k < 8; k++) v = (v << 1) | bits[bitPos + k];
      dataCw[cwIdx++] = v;
    }
    var padToggle = true;
    while (cwIdx < totalDataCw) {
      dataCw[cwIdx++] = padToggle ? 0xec : 0x11;
      padToggle = !padToggle;
    }

    // Reed-Solomon per block + interleaving
    var gen = buildRsGenerator(spec.ecPerBlock);
    var blocksData = [];
    var blocksEcc = [];
    var offset = 0;
    for (var g1 = 0; g1 < spec.g1Blocks; g1++) {
      var b1 = dataCw.slice(offset, offset + spec.g1Data);
      offset += spec.g1Data;
      blocksData.push(b1);
      blocksEcc.push(computeRsRemainder(b1, gen, spec.ecPerBlock));
    }
    for (var g2 = 0; g2 < spec.g2Blocks; g2++) {
      var b2 = dataCw.slice(offset, offset + spec.g2Data);
      offset += spec.g2Data;
      blocksData.push(b2);
      blocksEcc.push(computeRsRemainder(b2, gen, spec.ecPerBlock));
    }

    var finalCw = [];
    var maxDataLen = Math.max(spec.g1Data, spec.g2Data);
    for (var ci = 0; ci < maxDataLen; ci++) {
      for (var bi2 = 0; bi2 < blocksData.length; bi2++) {
        if (ci < blocksData[bi2].length) finalCw.push(blocksData[bi2][ci]);
      }
    }
    for (var ei = 0; ei < spec.ecPerBlock; ei++) {
      for (var bi3 = 0; bi3 < blocksEcc.length; bi3++) {
        finalCw.push(blocksEcc[bi3][ei]);
      }
    }

    var size = 17 + 4 * spec.version;
    var fnMask = new Uint8Array(size * size);
    var base = new Uint8Array(size * size);

    function setFn(x, y, dark) {
      if (x < 0 || x >= size || y < 0 || y >= size) return;
      var idx = y * size + x;
      base[idx] = dark ? 1 : 0;
      fnMask[idx] = 1;
    }

    function placeFinder(sx, sy) {
      for (var dy = -1; dy <= 7; dy++) {
        for (var dx = -1; dx <= 7; dx++) {
          var x = sx + dx;
          var y = sy + dy;
          if (x < 0 || x >= size || y < 0 || y >= size) continue;
          var dark =
            dx >= 0 &&
            dx <= 6 &&
            dy >= 0 &&
            dy <= 6 &&
            (dx === 0 || dx === 6 || dy === 0 || dy === 6 || (dx >= 2 && dx <= 4 && dy >= 2 && dy <= 4));
          setFn(x, y, dark);
        }
      }
    }

    placeFinder(0, 0);
    placeFinder(size - 7, 0);
    placeFinder(0, size - 7);

    // Timing patterns
    for (var t = 8; t < size - 8; t++) {
      var darkTiming = t % 2 === 0;
      setFn(t, 6, darkTiming);
      setFn(6, t, darkTiming);
    }

    // Alignment patterns
    for (var ayi = 0; ayi < spec.align.length; ayi++) {
      for (var axi = 0; axi < spec.align.length; axi++) {
        var cx = spec.align[axi];
        var cy = spec.align[ayi];
        var overlaps = (cx <= 8 && cy <= 8) || (cx >= size - 9 && cy <= 8) || (cx <= 8 && cy >= size - 9);
        if (overlaps) continue;
        for (var ady = -2; ady <= 2; ady++) {
          for (var adx = -2; adx <= 2; adx++) {
            var dist = Math.max(Math.abs(adx), Math.abs(ady));
            setFn(cx + adx, cy + ady, dist === 0 || dist === 2);
          }
        }
      }
    }

    // Dark module
    setFn(8, 4 * spec.version + 9, true);

    // Reserve format info
    for (var fi = 0; fi <= 8; fi++) {
      if (fi !== 6) {
        fnMask[8 * size + fi] = 1;
        fnMask[fi * size + 8] = 1;
      }
    }
    for (var fb = 0; fb < 7; fb++) {
      fnMask[(size - 1 - fb) * size + 8] = 1;
    }
    for (var ft = 0; ft < 8; ft++) {
      fnMask[8 * size + (size - 8 + ft)] = 1;
    }

    // Version info for V7+
    if (spec.version >= 7) {
      var vRem = spec.version << 12;
      var vGen = 0x1f25;
      for (var vs = 5; vs >= 0; vs--) {
        if ((vRem & (1 << (vs + 12))) !== 0) vRem ^= vGen << vs;
      }
      var vBits = (spec.version << 12) | vRem;
      for (var vi = 0; vi < 18; vi++) {
        var vDark = ((vBits >>> vi) & 1) !== 0;
        var va = size - 11 + (vi % 3);
        var vb = Math.floor(vi / 3);
        setFn(va, vb, vDark);
        setFn(vb, va, vDark);
      }
    }

    // Place codewords
    var totalBits = finalCw.length * 8;
    var bIdx = 0;
    for (var right = size - 1; right >= 1; right -= 2) {
      if (right === 6) right--;
      for (var vert = 0; vert < size; vert++) {
        for (var j = 0; j <= 1; j++) {
          var x = right - j;
          var upward = ((right + 1) & 2) === 0;
          var y = upward ? size - 1 - vert : vert;
          var idx = y * size + x;
          if (!fnMask[idx] && bIdx < totalBits) {
            var cw = finalCw[bIdx >>> 3];
            var shift = 7 - (bIdx & 7);
            base[idx] = (cw >>> shift) & 1;
            bIdx++;
          }
        }
      }
    }

    function applyFormat(mods, mask) {
      // Level M = 00
      var data = mask & 0x7;
      var rem = data << 10;
      var fGen = 0x537;
      for (var s = 4; s >= 0; s--) {
        if ((rem & (1 << (s + 10))) !== 0) rem ^= fGen << s;
      }
      var fBits = ((data << 10) | rem) ^ 0x5412;
      for (var i = 0; i <= 5; i++) mods[i * size + 8] = (fBits >>> i) & 1;
      mods[7 * size + 8] = (fBits >>> 6) & 1;
      mods[8 * size + 8] = (fBits >>> 7) & 1;
      mods[8 * size + 7] = (fBits >>> 8) & 1;
      for (var j = 9; j < 15; j++) mods[8 * size + (14 - j)] = (fBits >>> j) & 1;

      for (var k = 0; k <= 7; k++) mods[8 * size + (size - 1 - k)] = (fBits >>> k) & 1;
      for (var m = 8; m < 15; m++) mods[(size - 15 + m) * size + 8] = (fBits >>> m) & 1;
    }

    function maskMatches(m, x, y) {
      switch (m) {
        case 0: return (y + x) % 2 === 0;
        case 1: return y % 2 === 0;
        case 2: return x % 3 === 0;
        case 3: return (y + x) % 3 === 0;
        case 4: return (Math.floor(y / 2) + Math.floor(x / 3)) % 2 === 0;
        case 5: return ((y * x) % 2) + ((y * x) % 3) === 0;
        case 6: return (((y * x) % 2) + ((y * x) % 3)) % 2 === 0;
        case 7: return (((y + x) % 2) + ((y * x) % 3)) % 2 === 0;
        default: return false;
      }
    }

    function penaltyScore(mods) {
      var score = 0;
      for (var r = 0; r < size; r++) {
        var rc = mods[r * size];
        var rl = 1;
        for (var c = 1; c < size; c++) {
          var cur = mods[r * size + c];
          if (cur === rc) rl++;
          else {
            if (rl >= 5) score += 3 + (rl - 5);
            rc = cur;
            rl = 1;
          }
        }
        if (rl >= 5) score += 3 + (rl - 5);
      }
      for (var c2 = 0; c2 < size; c2++) {
        var cc = mods[c2];
        var cl = 1;
        for (var r2 = 1; r2 < size; r2++) {
          var cur2 = mods[r2 * size + c2];
          if (cur2 === cc) cl++;
          else {
            if (cl >= 5) score += 3 + (cl - 5);
            cc = cur2;
            cl = 1;
          }
        }
        if (cl >= 5) score += 3 + (cl - 5);
      }
      for (var r3 = 0; r3 < size - 1; r3++) {
        for (var c3 = 0; c3 < size - 1; c3++) {
          var v = mods[r3 * size + c3];
          if (v === mods[r3 * size + c3 + 1] && v === mods[(r3 + 1) * size + c3] && v === mods[(r3 + 1) * size + c3 + 1]) {
            score += 3;
          }
        }
      }
      var pA = [1, 0, 1, 1, 1, 0, 1, 0, 0, 0, 0];
      var pB = [0, 0, 0, 0, 1, 0, 1, 1, 1, 0, 1];
      for (var r4 = 0; r4 < size; r4++) {
        for (var c4 = 0; c4 <= size - 11; c4++) {
          var mA = true, mB = true;
          for (var k = 0; k < 11; k++) {
            var val = mods[r4 * size + c4 + k];
            if (val !== pA[k]) mA = false;
            if (val !== pB[k]) mB = false;
          }
          if (mA || mB) score += 40;
        }
      }
      for (var c5 = 0; c5 < size; c5++) {
        for (var r5 = 0; r5 <= size - 11; r5++) {
          var mA2 = true, mB2 = true;
          for (var k2 = 0; k2 < 11; k2++) {
            var val2 = mods[(r5 + k2) * size + c5];
            if (val2 !== pA[k2]) mA2 = false;
            if (val2 !== pB[k2]) mB2 = false;
          }
          if (mA2 || mB2) score += 40;
        }
      }
      var darkCount = 0;
      for (var di = 0; di < mods.length; di++) if (mods[di]) darkCount++;
      var pct = Math.floor((darkCount * 100) / mods.length);
      score += Math.floor(Math.abs(pct - 50) / 5) * 10;
      return score;
    }

    var bestMask = 0;
    var bestPenalty = Infinity;
    var bestModules = null;
    for (var mask = 0; mask < 8; mask++) {
      var candMods = new Uint8Array(base);
      for (var y = 0; y < size; y++) {
        for (var x = 0; x < size; x++) {
          var i2 = y * size + x;
          if (!fnMask[i2] && maskMatches(mask, x, y)) {
            candMods[i2] = candMods[i2] ? 0 : 1;
          }
        }
      }
      applyFormat(candMods, mask);
      var p = penaltyScore(candMods);
      if (p < bestPenalty) {
        bestPenalty = p;
        bestMask = mask;
        bestModules = candMods;
      }
    }

    return {
      version: spec.version,
      size: size,
      mask: bestMask,
      modules: bestModules,
      isDark: function (row, col) {
        if (row < 0 || row >= size || col < 0 || col >= size) return false;
        return bestModules[row * size + col] === 1;
      }
    };
  }

  function safeHttpUrl(raw) {
    if (!raw || typeof raw !== "string") return null;
    var trimmed = raw.trim();
    if (!trimmed) return null;
    try {
      var base = (typeof window !== "undefined" && window.location && window.location.origin && window.location.origin !== "null")
        ? window.location.origin
        : HOSTING_BASE_URL;
      var parsed = new URL(trimmed, base);
      if (parsed.protocol === "https:" || parsed.protocol === "http:") {
        return parsed.toString();
      }
      return null;
    } catch (_) {
      return null;
    }
  }

  function safeTelUrl(raw) {
    if (!raw || typeof raw !== "string") return null;
    var trimmed = raw.trim();
    if (!trimmed) return null;
    var hasPlus = trimmed.charAt(0) === "+";
    var digits = trimmed.replace(/\D/g, "");
    if (digits.length < 5 || digits.length > 20) return null;
    return "tel:" + (hasPlus ? "+" : "") + digits;
  }

  function isActiveDispatch(orderStatus, deliveryStatus, riderName) {
    if (!riderName || typeof riderName !== "string" || !riderName.trim()) return false;
    var ord = String(orderStatus || "").trim().toUpperCase();
    if (ord === "COMPLETED" || ord === "CANCELLED") return false;
    var del = String(deliveryStatus || "").trim().toUpperCase();
    if (
      del === "DELIVERED" ||
      del === "CASH_COLLECTED" ||
      del === "PARTIALLY_REMITTED" ||
      del === "FULLY_REMITTED" ||
      del === "CANCELLED"
    ) {
      return false;
    }
    var activeStates = [
      "DISPATCHED",
      "ASSIGNED",
      "EN_ROUTE",
      "AT_DROPOFF",
      "IN_TRANSIT",
      "OUT_FOR_DELIVERY"
    ];
    return activeStates.indexOf(del) !== -1 || ord === "DISPATCHED";
  }

  function fieldStr(fields, key, fallback) {
    var f = fields && fields[key];
    if (!f) return fallback !== undefined ? fallback : "";
    return typeof f.stringValue === "string" ? f.stringValue : (fallback !== undefined ? fallback : "");
  }

  function fieldNum(fields, key, fallback) {
    var f = fields && fields[key];
    if (!f) return fallback !== undefined ? fallback : 0;
    if (f.integerValue !== undefined) return Number(f.integerValue);
    if (f.doubleValue !== undefined) return Number(f.doubleValue);
    return fallback !== undefined ? fallback : 0;
  }

  function parseBrandRgb(hex) {
    if (typeof hex !== "string") return [0.09, 0.42, 0.30];
    var m = /^#?([0-9a-fA-F]{6})$/.exec(hex.trim());
    if (!m) return [0.09, 0.42, 0.30];
    var intVal = parseInt(m[1], 16);
    return [
      ((intVal >> 16) & 255) / 255,
      ((intVal >> 8) & 255) / 255,
      (intVal & 255) / 255
    ];
  }

  function parseLineItems(rawJson, itemsSummary, totalKobo) {
    if (rawJson) {
      try {
        var arr = JSON.parse(rawJson);
        if (Array.isArray(arr) && arr.length > 0) {
          return arr.slice(0, 25).map(function (it) {
            var q = Math.max(1, Number(it.q || it.quantity || 1));
            var u = Math.max(0, Number(it.u || it.unitPriceKobo || 0));
            var t = Number(it.t);
            return {
              name: String(it.n || it.productName || "Item"),
              qty: q,
              unitKobo: u,
              totalKobo: Number.isFinite(t) ? Math.max(0, t) : u * q
            };
          });
        }
      } catch (_) {}
    }

    if (itemsSummary) {
      var parts = itemsSummary.split(",").map(function (s) { return s.trim(); }).filter(Boolean);
      if (parts.length === 1) {
        var mSingle = /^(\d+)\s*x\s*(.+)$/i.exec(parts[0]);
        var qSingle = mSingle ? Math.max(1, Number(mSingle[1])) : 1;
        var nSingle = mSingle ? mSingle[2].trim() : parts[0];
        var unitGuess = qSingle > 0 ? Math.round((totalKobo || 0) / qSingle) : (totalKobo || 0);
        return [{ name: nSingle, qty: qSingle, unitKobo: unitGuess, totalKobo: totalKobo || 0 }];
      }
      if (parts.length > 1) {
        return parts.slice(0, 20).map(function (part) {
          var m = /^(\d+)\s*x\s*(.+)$/i.exec(part);
          return {
            name: m ? m[2].trim() : part,
            qty: m ? Math.max(1, Number(m[1])) : 1,
            unitKobo: 0,
            totalKobo: 0
          };
        });
      }
    }

    return [{ name: "Order Items", qty: 1, unitKobo: totalKobo || 0, totalKobo: totalKobo || 0 }];
  }

  function parseReceiptData(fields, docId, trackingUrl) {
    var f = fields || {};
    var currency = fieldStr(f, "currency", "₦");
    var totalKobo = Math.max(0, fieldNum(f, "totalKobo", 0));
    var outKobo = Math.max(0, fieldNum(f, "outstandingKobo", 0));
    var paidRaw = f.amountPaidKobo ? fieldNum(f, "amountPaidKobo", -1) : -1;
    var amountPaidKobo = paidRaw >= 0 ? paidRaw : Math.max(0, totalKobo - outKobo);
    var itemsSummary = fieldStr(f, "itemsSummary", "Order items");
    var lineItems = parseLineItems(fieldStr(f, "lineItemsJson", ""), itemsSummary, totalKobo);
    var subtotalRaw = f.subtotalKobo ? fieldNum(f, "subtotalKobo", 0) : 0;
    var subtotalKobo = subtotalRaw > 0
      ? subtotalRaw
      : lineItems.reduce(function (sum, it) { return sum + (it.totalKobo || 0); }, 0) || totalKobo;
    var discountKobo = Math.max(0, fieldNum(f, "discountKobo", 0));
    var deliveryFeeKobo = Math.max(0, fieldNum(f, "deliveryFeeKobo", 0));

    var bizId = fieldStr(f, "businessId", "");
    var canonicalUrl = safeHttpUrl(trackingUrl);
    if (!canonicalUrl) {
      if (bizId && docId && docId.indexOf(bizId + "_") === 0) {
        var tok = docId.slice(bizId.length + 1);
        canonicalUrl = HOSTING_BASE_URL + "/track?biz=" + encodeURIComponent(bizId) + "&token=" + encodeURIComponent(tok);
      } else if (docId) {
        canonicalUrl = HOSTING_BASE_URL + "/track?id=" + encodeURIComponent(docId);
      } else {
        canonicalUrl = HOSTING_BASE_URL;
      }
    }

    var lat = f.deliveryLat ? (f.deliveryLat.doubleValue !== undefined ? Number(f.deliveryLat.doubleValue) : Number(f.deliveryLat.integerValue)) : null;
    var lng = f.deliveryLng ? (f.deliveryLng.doubleValue !== undefined ? Number(f.deliveryLng.doubleValue) : Number(f.deliveryLng.integerValue)) : null;

    var riderNameVal = fieldStr(f, "riderName", "");
    var orderStatusVal = fieldStr(f, "orderStatus", "PENDING");
    var deliveryStatusVal = fieldStr(f, "deliveryStatus", "PENDING_DISPATCH");
    var riderPhoneVal = fieldStr(f, "riderPhone", "") || fieldStr(f, "dispatchPhone", "");
    var dispatchActive = isActiveDispatch(orderStatusVal, deliveryStatusVal, riderNameVal);
    var riderTelUrl = dispatchActive ? safeTelUrl(riderPhoneVal) : null;

    return {
      docId: docId || "",
      businessId: bizId,
      businessName: fieldStr(f, "businessName", "ReplyPilot Store"),
      businessCategory: fieldStr(f, "businessCategory", "Commerce"),
      businessState: fieldStr(f, "businessState", fieldStr(f, "deliveryState", "Nigeria")),
      brandPrimaryHex: fieldStr(f, "brandPrimaryHex", "#176B4D"),
      orderNumber: fieldStr(f, "orderNumber", "-"),
      customerFirstName: fieldStr(f, "customerFirstName", "Customer"),
      itemsSummary: itemsSummary,
      lineItems: lineItems,
      currency: currency,
      subtotalKobo: subtotalKobo,
      discountKobo: discountKobo,
      deliveryFeeKobo: deliveryFeeKobo,
      totalKobo: totalKobo,
      amountPaidKobo: amountPaidKobo,
      outstandingKobo: outKobo,
      orderStatus: orderStatusVal,
      paymentStatus: fieldStr(f, "paymentStatus", outKobo <= 0 ? "PAID" : "UNPAID"),
      paymentMethod: fieldStr(f, "paymentMethod", "Bank Transfer"),
      orderDateLabel: fieldStr(f, "orderDateLabel", new Date().toISOString().slice(0, 10)),
      bankSummary: fieldStr(f, "bankSummary", ""),
      deliveryState: fieldStr(f, "deliveryState", "Nigeria"),
      deliveryStatus: deliveryStatusVal,
      riderName: riderNameVal,
      riderPhone: riderPhoneVal,
      activeDispatch: dispatchActive,
      riderTelUrl: riderTelUrl,
      etaMinutes: Math.max(0, fieldNum(f, "etaMinutes", 0)),
      deliveryLat: Number.isFinite(lat) ? lat : null,
      deliveryLng: Number.isFinite(lng) ? lng : null,
      checkoutUrl: outKobo > 0 ? safeHttpUrl(fieldStr(f, "checkoutUrl", "")) : null,
      whatsappSupportUrl: safeHttpUrl(fieldStr(f, "whatsappSupportUrl", "")),
      trackingUrl: canonicalUrl
    };
  }

  function formatMoneyAscii(kobo, symbol) {
    var cur = (symbol || "NGN ").replace(/₦/g, "NGN ");
    var naira = Math.round((kobo || 0) / 100);
    return cur + naira.toLocaleString("en-US");
  }

  function escapePdfText(raw) {
    var s = String(raw == null ? "" : raw)
      .replace(/₦/g, "NGN ")
      .replace(/·/g, "|")
      .replace(/—/g, "-")
      .replace(/[^\x20-\x7E]/g, " ");
    return s.replace(/\\/g, "\\\\").replace(/\(/g, "\\(").replace(/\)/g, "\\)");
  }

  function buildReceiptFileName(receipt) {
    var isReceipt = (receipt.outstandingKobo || 0) <= 0;
    var prefix = isReceipt ? "Receipt" : "Invoice";
    var cleanBiz = String(receipt.businessName || "ReplyPilot")
      .replace(/[^a-zA-Z0-9]+/g, "_")
      .replace(/^_+|_+$/g, "")
      .slice(0, 18) || "ReplyPilot";
    var cleanOrd = String(receipt.orderNumber || "Order").replace(/[^a-zA-Z0-9_-]+/g, "_");
    return cleanBiz + "_" + prefix + "_" + cleanOrd + ".pdf";
  }

  function buildSalesReceiptPdfBytes(receipt, qrMatrix) {
    var W = 595;
    var H = 842;
    var M = 36;
    var isReceipt = (receipt.outstandingKobo || 0) <= 0;
    var cur = receipt.currency || "NGN ";
    var brandRgb = parseBrandRgb(receipt.brandPrimaryHex);
    var br = brandRgb[0].toFixed(3), bg = brandRgb[1].toFixed(3), bb = brandRgb[2].toFixed(3);

    var cmds = [];
    function fillRgb(r, g, b) { cmds.push(r + " " + g + " " + b + " rg"); }
    function strokeRgb(r, g, b) { cmds.push(r + " " + g + " " + b + " RG"); }
    function rectFill(x, yTop, w, h) {
      var yPdf = H - yTop - h;
      cmds.push(x.toFixed(2) + " " + yPdf.toFixed(2) + " " + w.toFixed(2) + " " + h.toFixed(2) + " re f");
    }
    function rectStroke(x, yTop, w, h) {
      var yPdf = H - yTop - h;
      cmds.push(x.toFixed(2) + " " + yPdf.toFixed(2) + " " + w.toFixed(2) + " " + h.toFixed(2) + " re S");
    }
    function line(x1, y1Top, x2, y2Top) {
      cmds.push("0.7 w " + x1.toFixed(2) + " " + (H - y1Top).toFixed(2) + " m " + x2.toFixed(2) + " " + (H - y2Top).toFixed(2) + " l S");
    }
    function drawText(fontKey, size, x, yBaselineTop, text) {
      cmds.push("BT /" + fontKey + " " + size + " Tf 1 0 0 1 " + x.toFixed(2) + " " + (H - yBaselineTop).toFixed(2) + " Tm (" + escapePdfText(text) + ") Tj ET");
    }

    // Top branded header banner
    fillRgb("0.078", "0.145", "0.118");
    rectFill(M, M, W - 2 * M, 92);

    // Badge box on right side
    fillRgb(br, bg, bb);
    rectFill(W - M - 150, M + 16, 134, 24);
    fillRgb("1", "1", "1");
    drawText("F2", 18, M + 18, M + 36, String(receipt.businessName || "ReplyPilot Store").slice(0, 32));
    drawText("F1", 9.5, M + 18, M + 54, String(receipt.businessCategory || "Commerce") + " | " + String(receipt.businessState || "Nigeria"));
    drawText("F1", 9, M + 18, M + 70, "Verified Web Sales Receipt Portal");

    drawText("F2", 9.5, W - M - 138, M + 32, isReceipt ? "OFFICIAL RECEIPT" : "SALES INVOICE");
    drawText("F2", 9.5, W - M - 138, M + 58, "Order: " + String(receipt.orderNumber || "-").slice(0, 22));
    drawText("F1", 8.8, W - M - 138, M + 72, "Date: " + String(receipt.orderDateLabel || "-").slice(0, 22));

    var y = M + 110;

    // Customer & Payment Info Card
    fillRgb("0.965", "0.976", "0.969");
    rectFill(M, y, W - 2 * M, 68);
    strokeRgb("0.855", "0.886", "0.871");
    rectStroke(M, y, W - 2 * M, 68);

    fillRgb(br, bg, bb);
    drawText("F2", 9, M + 14, y + 18, "BILLED TO");
    drawText("F2", 9, W / 2 + 12, y + 18, "PAYMENT & DISPATCH");

    fillRgb("0.09", "0.14", "0.12");
    drawText("F2", 11, M + 14, y + 36, String(receipt.customerFirstName || "Customer").slice(0, 34));
    drawText("F2", 10.5, W / 2 + 12, y + 36, String(receipt.paymentStatus || "UNPAID") + " | " + String(receipt.paymentMethod || "Transfer").slice(0, 22));

    fillRgb("0.37", "0.44", "0.41");
    drawText("F1", 9, M + 14, y + 52, "Zone: " + String(receipt.deliveryState || "Nigeria").slice(0, 32));
    var delLine = (receipt.riderName ? receipt.riderName + " | " : "") +
      (receipt.etaMinutes > 0 ? "ETA " + receipt.etaMinutes + " min" : String(receipt.deliveryStatus || "").replace(/_/g, " "));
    drawText("F1", 9, W / 2 + 12, y + 52, delLine.slice(0, 42));

    y += 86;

    // Table Header
    fillRgb("0.902", "0.957", "0.933");
    rectFill(M, y, W - 2 * M, 24);
    fillRgb(br, bg, bb);
    drawText("F2", 9, M + 10, y + 16, "ITEM DESCRIPTION");
    drawText("F2", 9, W - M - 195, y + 16, "QTY");
    drawText("F2", 9, W - M - 140, y + 16, "UNIT");
    drawText("F2", 9, W - M - 65, y + 16, "TOTAL");

    y += 30;
    var items = Array.isArray(receipt.lineItems) ? receipt.lineItems.slice(0, 14) : [];
    for (var idx = 0; idx < items.length; idx++) {
      var item = items[idx];
      if (idx % 2 === 1) {
        fillRgb("0.98", "0.988", "0.984");
        rectFill(M, y - 3, W - 2 * M, 20);
      }
      fillRgb("0.11", "0.145", "0.13");
      drawText("F1", 9.5, M + 10, y + 11, String(item.name || "Item").slice(0, 42));
      drawText("F1", 9.5, W - M - 190, y + 11, String(item.qty || 1));
      drawText("F1", 9.5, W - M - 140, y + 11, item.unitKobo > 0 ? formatMoneyAscii(item.unitKobo, cur) : "-");
      drawText("F2", 9.5, W - M - 65, y + 11, item.totalKobo > 0 ? formatMoneyAscii(item.totalKobo, cur) : "-");
      y += 22;
    }

    y += 8;
    strokeRgb("0.855", "0.886", "0.871");
    line(M, y, W - M, y);
    y += 18;

    // Left: Scannable QR Code Verification Card; Right: Financial Summary
    var qrBoxTop = y;
    var matrix = qrMatrix || encodeQrMatrix(receipt.trackingUrl || HOSTING_BASE_URL);
    var qrBoxSize = 112;
    fillRgb("1", "1", "1");
    rectFill(M, qrBoxTop, qrBoxSize, qrBoxSize);
    strokeRgb("0.855", "0.886", "0.871");
    rectStroke(M, qrBoxTop, qrBoxSize, qrBoxSize);

    var quietPx = 8;
    var cell = (qrBoxSize - quietPx * 2) / matrix.size;
    fillRgb("0", "0", "0");
    for (var qr = 0; qr < matrix.size; qr++) {
      for (var qc = 0; qc < matrix.size; qc++) {
        if (matrix.isDark(qr, qc)) {
          rectFill(M + quietPx + qc * cell, qrBoxTop + quietPx + qr * cell, cell + 0.08, cell + 0.08);
        }
      }
    }
    fillRgb(br, bg, bb);
    drawText("F2", 8.5, M, qrBoxTop + qrBoxSize + 14, "SCAN QR FOR LIVE TRACKING & RECEIPT");
    fillRgb("0.37", "0.44", "0.41");
    drawText("F1", 7.8, M, qrBoxTop + qrBoxSize + 26, String(receipt.trackingUrl || HOSTING_BASE_URL).slice(0, 62));

    var sumX = W - M - 230;
    var sy = qrBoxTop + 6;
    var rows = [
      ["Subtotal", formatMoneyAscii(receipt.subtotalKobo, cur)]
    ];
    if (receipt.discountKobo > 0) rows.push(["Discount", "-" + formatMoneyAscii(receipt.discountKobo, cur)]);
    if (receipt.deliveryFeeKobo > 0) rows.push(["Delivery Fee", formatMoneyAscii(receipt.deliveryFeeKobo, cur)]);
    rows.push(["Order Total", formatMoneyAscii(receipt.totalKobo, cur)]);
    rows.push(["Amount Paid", formatMoneyAscii(receipt.amountPaidKobo, cur)]);

    for (var rIdx = 0; rIdx < rows.length; rIdx++) {
      fillRgb("0.37", "0.44", "0.41");
      drawText("F1", 9.5, sumX, sy, rows[rIdx][0]);
      fillRgb("0.11", "0.145", "0.13");
      drawText("F2", 9.5, W - M - 88, sy, rows[rIdx][1]);
      sy += 18;
    }

    if (isReceipt) {
      fillRgb("0.902", "0.957", "0.933");
    } else {
      fillRgb("0.992", "0.945", "0.875");
    }
    rectFill(sumX - 8, sy - 4, 238, 26);
    if (isReceipt) fillRgb(br, bg, bb);
    else fillRgb("0.62", "0.23", "0.15");
    drawText("F2", 10, sumX, sy + 13, isReceipt ? "BALANCE DUE (PAID)" : "BALANCE DUE");
    drawText("F2", 10, W - M - 88, sy + 13, formatMoneyAscii(receipt.outstandingKobo, cur));

    var afterSectionY = Math.max(qrBoxTop + qrBoxSize + 44, sy + 42);
    if (receipt.bankSummary) {
      fillRgb("0.965", "0.976", "0.969");
      rectFill(M, afterSectionY, W - 2 * M, 34);
      strokeRgb("0.855", "0.886", "0.871");
      rectStroke(M, afterSectionY, W - 2 * M, 34);
      fillRgb(br, bg, bb);
      drawText("F2", 8.5, M + 12, afterSectionY + 13, "PAYMENT DETAILS");
      fillRgb("0.11", "0.145", "0.13");
      drawText("F1", 9, M + 12, afterSectionY + 26, String(receipt.bankSummary).slice(0, 82));
    }

    fillRgb("0.42", "0.49", "0.46");
    drawText("F1", 8.5, M + 95, H - 28, "Thank you for shopping with " + String(receipt.businessName || "ReplyPilot").slice(0, 32) + " | Powered by ReplyPilot");

    var contentStream = cmds.join("\n") + "\n";
    var objs = [
      "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n",
      "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n",
      "3 0 obj\n<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Contents 4 0 R /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> >>\nendobj\n",
      "4 0 obj\n<< /Length " + contentStream.length + " >>\nstream\n" + contentStream + "endstream\nendobj\n",
      "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n",
      "6 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n"
    ];

    var pdf = "%PDF-1.4\n";
    var offsets = [];
    for (var oi = 0; oi < objs.length; oi++) {
      offsets.push(pdf.length);
      pdf += objs[oi];
    }
    var xrefOffset = pdf.length;
    pdf += "xref\n0 " + (objs.length + 1) + "\n";
    pdf += "0000000000 65535 f \n";
    for (var xi = 0; xi < offsets.length; xi++) {
      var offStr = String(offsets[xi]);
      while (offStr.length < 10) offStr = "0" + offStr;
      pdf += offStr + " 00000 n \n";
    }
    pdf += "trailer\n<< /Size " + (objs.length + 1) + " /Root 1 0 R >>\n";
    pdf += "startxref\n" + xrefOffset + "\n%%EOF\n";

    var out = new Uint8Array(pdf.length);
    for (var pi = 0; pi < pdf.length; pi++) {
      out[pi] = pdf.charCodeAt(pi) & 0xff;
    }
    return out;
  }

  var api = {
    HOSTING_BASE_URL: HOSTING_BASE_URL,
    encodeQrMatrix: encodeQrMatrix,
    safeHttpUrl: safeHttpUrl,
    safeTelUrl: safeTelUrl,
    isActiveDispatch: isActiveDispatch,
    parseReceiptData: parseReceiptData,
    buildSalesReceiptPdfBytes: buildSalesReceiptPdfBytes,
    buildReceiptFileName: buildReceiptFileName,
    escapePdfText: escapePdfText,
    formatMoneyAscii: formatMoneyAscii
  };

  if (typeof module !== "undefined" && module.exports) {
    module.exports = api;
  }
  root.ReplyPilotPortal = api;
})(typeof window !== "undefined" ? window : globalThis);
