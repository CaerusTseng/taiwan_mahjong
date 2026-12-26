const WIND_NAMES = ["東", "南", "西", "北"];
const DEFAULT_SEAT_LABELS = ["東(0)", "南(1)", "西(2)", "北(3)"];
const RESULT_LABELS = { WIN: "胡牌", SELF_DRAW: "自摸", DRAW: "流局" };

const state = {
    sessionId: 1,
    summary: null,
    resultType: "WIN",
    winnerSeat: 0,
    loserSeat: 1,
    selectedRules: new Set(),
    allPlayers: [],
    selectedSeats: [null, null, null, null],
    taiRules: [] // 改由後端 GET /api/rules 動態載入
};

const $ = (id) => document.getElementById(id);

function getSeatLabel(seat) {
    const customName = state.summary?.seatNames?.[seat];
    if (customName) {
        return `${customName}(${WIND_NAMES[seat] ?? seat})`;
    }
    return DEFAULT_SEAT_LABELS[seat] ?? `座位${seat}`;
}

function showAlert(message, type = "error") {
    const box = $("alertBox");
    box.className = "rounded-xl px-4 py-3 text-sm border break-all " + (
        type === "success"
            ? "bg-emerald-950/70 border-emerald-700 text-emerald-200"
            : "bg-rose-950/70 border-rose-700 text-rose-200"
    );
    box.textContent = message;
    box.classList.remove("hidden");
}

function hideAlert() {
    $("alertBox").classList.add("hidden");
}

/**
 * 統一 API 呼叫封裝：含非 JSON 回應防呆，避免直接噴 JSON.parse 錯誤
 */
async function apiFetch(url, options = {}) {
    const res = await fetch(url, {
        headers: { "Content-Type": "application/json" },
        ...options
    });
    const text = await res.text();
    let data = null;

    if (text) {
        try {
            data = JSON.parse(text);
        } catch {
            throw new Error(`後端回傳非 JSON (HTTP ${res.status}): ${text.slice(0, 120)}`);
        }
    }

    if (!res.ok) {
        const msg = data?.message || `請求失敗 (HTTP ${res.status})`;
        throw new Error(data?.code ? `[${data.code}] ${msg}` : msg);
    }
    return data;
}

/* ==========================================
 * 從後端動態載入台數規則（單一真相來源）
 * ========================================== */
async function loadTaiRules() {
    try {
        const rules = await apiFetch("/api/rules");
        state.taiRules = rules.map((r) => ({
            code: r.code,
            name: `${r.name} (${r.taiValue})`,
            mutex: r.mutexGroup || null
        }));
    } catch (err) {
        showAlert(`載入規則失敗：${err.message}`);
        state.taiRules = [];
    }
    renderFormControls();
}

/* ==========================================
 * 玩家清單與東南西北互斥下拉選單
 * ========================================== */
async function loadPlayers() {
    try {
        state.allPlayers = await apiFetch("/api/players");
    } catch {
        state.allPlayers = [
            { id: 1, name: "IS" },
            { id: 2, name: "Ying" },
            { id: 3, name: "羅羅" },
            { id: 4, name: "舒妍" }
        ];
    }
    renderSeatSelects();
}

function renderSeatSelects() {
    document.querySelectorAll(".seat-select").forEach((select) => {
        const currentSeat = Number(select.dataset.seat);
        const currentPlayerId = state.selectedSeats[currentSeat];

        const usedByOthers = new Set(
            state.selectedSeats.filter((pid, idx) => idx !== currentSeat && pid !== null)
        );

        const options = [`<option value="">-- 請選擇 --</option>`];
        state.allPlayers.forEach((p) => {
            if (!usedByOthers.has(p.id)) {
                const selected = p.id === currentPlayerId ? "selected" : "";
                options.push(`<option value="${p.id}" ${selected}>${p.name}</option>`);
            }
        });

        select.innerHTML = options.join("");
    });
}

async function createSession() {
    hideAlert();
    if (state.selectedSeats.some((id) => id === null)) {
        showAlert("請先將 東、南、西、北 4 個座位都選擇完畢。");
        return;
    }

    const eastFeeType = $("eastFeeTypeSelect").value;
    const payload = {
        baseScore: Number($("baseScoreInput").value) || 0,
        taiScore: Number($("taiScoreInput").value) || 0,
        eastFeeType,
        eastFeeAmount: eastFeeType === "NONE" ? 0 : (Number($("eastFeeAmountInput").value) || 0),
        diceRuleEnabled: $("diceRuleCheck").checked,
        seatPlayerIds: [...state.selectedSeats]
    };

    try {
        const session = await apiFetch("/api/sessions", {
            method: "POST",
            body: JSON.stringify(payload)
        });
        state.sessionId = session.id;
        $("sessionIdInput").value = session.id;
        await loadSummary();
        showAlert(`已成功開新牌局 (Session ID: ${session.id})！`, "success");
    } catch (err) {
        showAlert(err.message);
    }
}

/* ==========================================
 * 載入與渲染牌局總結 / 歷史戰績
 * ========================================== */
async function loadSummary() {
    hideAlert();
    state.sessionId = Number($("sessionIdInput").value) || 1;
    try {
        const summary = await apiFetch(`/api/sessions/${state.sessionId}/summary`);
        state.summary = summary;
        renderSummary();
        renderFormControls();
    } catch (err) {
        showAlert(err.message);
    }
}

function formatRuleNames(selectedRulesStr) {
    if (!selectedRulesStr) return "-";
    return selectedRulesStr
        .split(",")
        .map((code) => code.trim())
        .filter(Boolean)
        .map((code) => {
            const matched = state.taiRules.find((r) => r.code === code);
            // 去掉後面的 (台數) 括號，只留純中文名稱
            return matched ? matched.name.replace(/\s*\(\d+\)\s*$/, "") : code;
        })
        .join("、");
}

function formatDelta(val) {
    if (val > 0) return `<span class="text-emerald-400 font-semibold">+${val}</span>`;
    if (val < 0) return `<span class="text-rose-400 font-semibold">${val}</span>`;
    return `<span class="text-slate-400">0</span>`;
}

function renderSummary() {
    const s = state.summary;
    if (!s) return;

    const isFinished = s.status !== "IN_PROGRESS";
    $("statusSubtitle").textContent = isFinished ? "狀態：已結束 (FINISHED)" : "狀態：進行中 (IN_PROGRESS)";
    $("windText").textContent = `${WIND_NAMES[s.roundWind] ?? s.roundWind}風圈`;
    $("dealerText").textContent = getSeatLabel(s.dealerSeatIndex);
    $("streakText").textContent = `連 ${s.streakCount} 拉 ${s.streakCount}`;
    $("eastFeeText").textContent = s.totalEastFee ?? 0;

    $("submitBtn").disabled = isFinished;
    $("finishBtn").disabled = isFinished;
    $("undoBtn").disabled = isFinished || !s.hands || s.hands.length === 0;

    // 更新歷史表格表頭座位名稱
    for (let i = 0; i < 4; i++) {
        const th = $(`thSeat${i}`);
        if (th) th.textContent = getSeatLabel(i);
    }

    // 4 家記分卡（依照東南西北塞進牌桌對應格子）
    [0, 1, 2, 3].forEach((seat) => {
        const cardEl = $(`seatCard${seat}`);
        if (!cardEl) return;

        const total = s.totalScores?.[seat] ?? 0;
        const isDealer = s.dealerSeatIndex === seat;
        const borderClass = isDealer
            ? "border-amber-500/80 bg-slate-900 shadow-lg shadow-amber-500/10"
            : "border-slate-800 bg-slate-900/90";

        cardEl.innerHTML = `
      <div class="h-full rounded-2xl border ${borderClass} p-3.5 md:p-4 flex flex-col items-center justify-center text-center gap-1">
        <div class="flex items-center justify-center gap-1.5">
          <span class="text-sm text-slate-200 font-medium">${getSeatLabel(seat)}</span>
          ${isDealer ? `<span class="px-1.5 py-0.5 text-[10px] rounded-full bg-amber-500/20 text-amber-300 border border-amber-500/40">莊</span>` : ""}
        </div>
        <div class="text-2xl font-bold mt-0.5">${formatDelta(total)}</div>
      </div>
    `;
    });

    // 歷史戰績（由新到舊顯示在最上方）
    const hands = [...(s.hands || [])].reverse();
    if (hands.length === 0) {
        $("historyBody").innerHTML = `<tr><td colspan="11" class="py-6 text-center text-slate-500">目前尚無紀錄</td></tr>`;
        return;
    }

    $("historyBody").innerHTML = hands.map((h) => {
        const windDealer = `${WIND_NAMES[h.roundWind] ?? h.roundWind} / ${getSeatLabel(h.dealerSeatIndex)}`;
        let resultDesc = RESULT_LABELS[h.resultType] || h.resultType;
        if (h.resultType === "WIN") {
            resultDesc += ` (${getSeatLabel(h.winnerSeatIndex)} 胡 ${getSeatLabel(h.loserSeatIndex)})`;
        } else if (h.resultType === "SELF_DRAW") {
            resultDesc += ` (${getSeatLabel(h.winnerSeatIndex)})`;
        }

        const ruleNames = formatRuleNames(h.selectedRules);
        const eastFee = h.eastFeeCharged ? `<span class="text-cyan-300 font-medium">${h.eastFeeCharged}</span>` : `<span class="text-slate-600">-</span>`;

        // 組合骰點與倍率標籤
        const diceMulParts = [];
        if (h.diceTotal != null) diceMulParts.push(`骰${h.diceTotal}`);
        if (h.scoreMultiplier && h.scoreMultiplier > 1) diceMulParts.push(`<span class="text-amber-300 font-semibold">x${h.scoreMultiplier}</span>`);
        const diceMulText = diceMulParts.length > 0 ? diceMulParts.join(" ") : `<span class="text-slate-600">-</span>`;

        return `
      <tr class="hover:bg-slate-800/40">
        <td class="py-2 pr-3 text-slate-400">${h.handNumber}</td>
        <td class="py-2 pr-3 whitespace-nowrap">${windDealer}</td>
        <td class="py-2 pr-3 whitespace-nowrap">${resultDesc}</td>
        <td class="py-2 pr-3">${h.totalTai}</td>
        <td class="py-2 pr-3 text-xs text-slate-300 max-w-[200px] truncate" title="${ruleNames}">${ruleNames}</td>
        <td class="py-2 pr-3 text-center whitespace-nowrap">${eastFee}</td>
        <td class="py-2 pr-3 text-center whitespace-nowrap text-xs">${diceMulText}</td>
        <td class="py-2 px-2 text-right">${formatDelta(h.seatDeltas?.[0] ?? 0)}</td>
        <td class="py-2 px-2 text-right">${formatDelta(h.seatDeltas?.[1] ?? 0)}</td>
        <td class="py-2 px-2 text-right">${formatDelta(h.seatDeltas?.[2] ?? 0)}</td>
        <td class="py-2 pl-2 text-right">${formatDelta(h.seatDeltas?.[3] ?? 0)}</td>
      </tr>
    `;
    }).join("");
}

/* ==========================================
 * 快速記帳表單控制（已優化自摸/放槍/流局 UX）
 * ========================================== */
function renderFormControls() {
    document.querySelectorAll(".result-btn").forEach((btn) => {
        const active = btn.dataset.result === state.resultType;
        btn.className = "result-btn py-2 rounded-xl border text-sm font-medium transition " + (
            active
                ? "border-emerald-500 bg-emerald-600/20 text-emerald-300"
                : "border-slate-700 bg-slate-800 text-slate-300 hover:border-slate-600"
        );
    });

    const isDraw = state.resultType === "DRAW";
    const isWin = state.resultType === "WIN";
    const isSelfDraw = state.resultType === "SELF_DRAW";

    const seatSelectors = $("seatSelectors");
    seatSelectors.classList.toggle("hidden", isDraw);
    $("rulesWrapper").classList.toggle("hidden", isDraw);
    $("loserSeatWrapper").classList.toggle("hidden", !isWin);

    // 自摸時只有單一排，拉滿整寬讓按鈕更好點；放槍時維持左右兩欄
    seatSelectors.classList.toggle("md:grid-cols-2", isWin);
    seatSelectors.classList.toggle("md:grid-cols-1", isSelfDraw);

    // 動態切換標籤文字與醒目樣式
    const winnerLabel = seatSelectors.querySelector("label");
    if (winnerLabel) {
        if (isSelfDraw) {
            winnerLabel.textContent = "自摸者座位（請點選是誰自摸）";
            winnerLabel.className = "block text-xs font-semibold text-emerald-300 mb-1.5";
        } else {
            winnerLabel.textContent = "胡牌者座位";
            winnerLabel.className = "block text-xs text-slate-400 mb-1.5";
        }
    }

    $("winnerSeats").innerHTML = [0, 1, 2, 3].map((seat) => {
        const active = state.winnerSeat === seat;
        return `<button type="button" onclick="selectWinner(${seat})" class="py-1.5 rounded-lg border text-xs font-medium transition ${
            active ? "border-emerald-500 bg-emerald-600/25 text-emerald-200" : "border-slate-700 bg-slate-800 text-slate-300"
        }">${getSeatLabel(seat)}</button>`;
    }).join("");

    $("loserSeats").innerHTML = [0, 1, 2, 3].map((seat) => {
        const active = state.loserSeat === seat;
        const disabled = state.winnerSeat === seat;
        return `<button type="button" ${disabled ? "disabled" : ""} onclick="selectLoser(${seat})" class="py-1.5 rounded-lg border text-xs font-medium transition ${
            disabled
                ? "border-slate-800 bg-slate-900 text-slate-600 cursor-not-allowed"
                : active
                    ? "border-rose-500 bg-rose-600/25 text-rose-200"
                    : "border-slate-700 bg-slate-800 text-slate-300"
        }">${getSeatLabel(seat)}</button>`;
    }).join("");

    // 依目前動態載入的 taiRules 計算互斥鎖定狀態
    const activeMutexMap = {};
    state.taiRules.forEach((r) => {
        if (r.mutex && state.selectedRules.has(r.code)) {
            activeMutexMap[r.mutex] = r.code;
        }
    });

    // 放槍 (WIN) 時隱藏 SELF_DRAW 與 MEN_QING_SELF_DRAW，避免誤按
    const hasBigFourWinds = state.selectedRules.has("BIG_FOUR_WINDS");

    $("ruleChips").innerHTML = state.taiRules
        .filter((r) => !(isWin && (r.code === "SELF_DRAW" || r.code === "MEN_QING_SELF_DRAW")))
        .map((r) => {
            const selected = state.selectedRules.has(r.code);
            const lockedByBigFourWinds = hasBigFourWinds && (r.code === "ROUND_WIND" || r.code === "SEAT_WIND");
            const lockedByOther =
                lockedByBigFourWinds ||
                (r.mutex && activeMutexMap[r.mutex] && activeMutexMap[r.mutex] !== r.code);
            return `<button type="button" ${lockedByOther ? "disabled" : ""} onclick="toggleRule('${r.code}')"
        class="px-3 py-1.5 rounded-full border text-xs font-medium transition ${
                selected
                    ? "border-emerald-500 bg-emerald-600/25 text-emerald-200"
                    : lockedByOther
                        ? "border-slate-800 bg-slate-900 text-slate-600 cursor-not-allowed"
                        : "border-slate-700 bg-slate-800 text-slate-300 hover:border-slate-500"
            }">${r.name}</button>`;
        }).join("");
}

window.selectWinner = (seat) => {
    state.winnerSeat = seat;
    if (state.loserSeat === seat) {
        state.loserSeat = (seat + 1) % 4;
    }
    renderFormControls();
};

window.selectLoser = (seat) => {
    state.loserSeat = seat;
    renderFormControls();
};

window.toggleRule = (code) => {
    if (state.selectedRules.has(code)) {
        state.selectedRules.delete(code);
    } else {
        state.selectedRules.add(code);
        // 勾選大四喜時，自動取消圈風與門風
        if (code === "BIG_FOUR_WINDS") {
            state.selectedRules.delete("ROUND_WIND");
            state.selectedRules.delete("SEAT_WIND");
        }
    }
    renderFormControls();
};

/* ==========================================
 * 事件綁定
 * ========================================== */
document.querySelectorAll(".seat-select").forEach((select) => {
    select.addEventListener("change", (e) => {
        const seatIdx = Number(e.target.dataset.seat);
        state.selectedSeats[seatIdx] = e.target.value ? Number(e.target.value) : null;
        renderSeatSelects();
    });
});

$("toggleCreateBtn").addEventListener("click", () => {
    $("createSessionPanel").classList.toggle("hidden");
});

$("eastFeeTypeSelect").addEventListener("change", (e) => {
    const isNone = e.target.value === "NONE";
    $("eastFeeAmountInput").disabled = isNone;
    if (isNone) $("eastFeeAmountInput").value = "0";
});

$("createSessionBtn").addEventListener("click", createSession);

document.querySelectorAll(".result-btn").forEach((btn) => {
    btn.addEventListener("click", () => {
        state.resultType = btn.dataset.result;
        if (state.resultType === "SELF_DRAW") {
            state.selectedRules.add("SELF_DRAW");
            state.selectedRules.delete("PING_HU");
        } else if (state.resultType === "WIN") {
            state.selectedRules.delete("SELF_DRAW");
            state.selectedRules.delete("MEN_QING_SELF_DRAW");
        }
        renderFormControls();
    });
});

$("clearRulesBtn").addEventListener("click", () => {
    state.selectedRules.clear();
    renderFormControls();
});

$("loadBtn").addEventListener("click", loadSummary);

$("submitBtn").addEventListener("click", async () => {
    hideAlert();
    const diceVal = $("diceInput").value.trim();
    const payload = {
        resultType: state.resultType,
        winnerSeatIndex: state.resultType === "DRAW" ? null : state.winnerSeat,
        loserSeatIndex: state.resultType === "WIN" ? state.loserSeat : null,
        ruleCodes: state.resultType === "DRAW" ? [] : Array.from(state.selectedRules),
        diceTotal: diceVal ? Number(diceVal) : null,
        scoreMultiplier: Number($("multiplierInput").value) || 1,
        advanceGame: $("advanceGameCheck").checked
    };

    try {
        await apiFetch(`/api/sessions/${state.sessionId}/hands`, {
            method: "POST",
            body: JSON.stringify(payload)
        });
        state.selectedRules.clear();
        $("diceInput").value = "";
        $("multiplierInput").value = "1";
        $("advanceGameCheck").checked = true;
        renderFormControls();
        await loadSummary();
        showAlert("結算完成！已更新戰績。", "success");
    } catch (err) {
        showAlert(err.message);
    }
});

$("undoBtn").addEventListener("click", async () => {
    if (!confirm("確定要復原上一把紀錄嗎？")) return;
    hideAlert();
    try {
        await apiFetch(`/api/sessions/${state.sessionId}/hands/undo`, { method: "POST" });
        await loadSummary();
        showAlert("已復原上一把並還原桌況。", "success");
    } catch (err) {
        showAlert(err.message);
    }
});

$("finishBtn").addEventListener("click", async () => {
    if (!confirm("結束牌局後將無法再記帳或復原，確定結束嗎？")) return;
    hideAlert();
    try {
        await apiFetch(`/api/sessions/${state.sessionId}/finish`, { method: "POST" });
        await loadSummary();
        showAlert("牌局已結束。", "success");
    } catch (err) {
        showAlert(err.message);
    }
});

// 初始化
renderFormControls();
loadTaiRules();
loadPlayers();
loadSummary();