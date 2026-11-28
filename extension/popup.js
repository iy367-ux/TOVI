let modeSaving = false;

function fmtHMS(totalSec) {
  const s = Math.max(0, Math.floor(totalSec));
  const h = String(Math.floor(s / 3600)).padStart(2, "0");
  const m = String(Math.floor((s % 3600) / 60)).padStart(2, "0");
  const r = String(s % 60).padStart(2, "0");
  return `${h}:${m}:${r}`;
}

async function initPopup() {
  const s = await chrome.runtime.sendMessage({ type: "get-state" });
  if (!s || s.error) return;

  const shieldOn = s.shieldEnabled !== false;
  const tagEl = document.getElementById("shield-tag");
  tagEl.textContent = shieldOn ? "AD BLOCK ON" : "AD BLOCK OFF";
  tagEl.classList.toggle("is-off", !shieldOn);

  const capSec = Math.max(60, Number(s.dailyAllowanceSec || 7200));
  const usedSec = Math.max(0, Number(s.usedSec || 0));
  const leftSec = Math.max(0, capSec - usedSec);
  const pctLeft = Math.round((leftSec / capSec) * 100);
  const isLowWallet = pctLeft <= 20;

  const clockEl = document.getElementById("wallet-hms");
  const pctEl = document.getElementById("pct-label");
  const barEl = document.getElementById("wallet-bar");

  clockEl.textContent = fmtHMS(leftSec);
  clockEl.classList.toggle("is-low", isLowWallet);

  pctEl.textContent = `${pctLeft}%`;
  pctEl.classList.toggle("is-low", isLowWallet);

  barEl.style.width = `${Math.min(100, (usedSec / capSec) * 100)}%`;
  barEl.classList.toggle("is-low", isLowWallet);

  document.getElementById("wallet-sub").textContent = `${Math.floor(usedSec / 60)}m used of ${Math.round(
    capSec / 60
  )}m daily allowance`;

  const todayCount = (s.ledger || []).filter((item) => item.dayKey === s.dayKey).length;
  document.getElementById("session-summary").textContent = `${todayCount} logged`;

  const blockedCount = (s.blockedSites || []).length;
  document.getElementById("blocked-summary").textContent = `${blockedCount} ${blockedCount === 1 ? "site" : "sites"}`;

  const modeSelect = document.getElementById("mode-select");
  modeSelect.value = s.mode || "balanced";
  modeSelect.addEventListener("change", async () => {
    if (modeSaving) return;
    modeSaving = true;
    modeSelect.disabled = true;
    try {
      await chrome.runtime.sendMessage({
        type: "save",
        data: { mode: modeSelect.value }
      });
    } finally {
      modeSaving = false;
      modeSelect.disabled = false;
    }
  });

  document.getElementById("open-home").addEventListener("click", () => {
    chrome.tabs.create({ url: chrome.runtime.getURL("newtab.html") });
  });
}

initPopup();
