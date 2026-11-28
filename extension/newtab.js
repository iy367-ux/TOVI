const $ = (id) => document.getElementById(id);

let latestState = null;
let actionBusy = false;

function fmtHMS(totalSec) {
  const s = Math.max(0, Math.floor(totalSec));
  const h = String(Math.floor(s / 3600)).padStart(2, "0");
  const m = String(Math.floor((s % 3600) / 60)).padStart(2, "0");
  const r = String(s % 60).padStart(2, "0");
  return `${h}:${m}:${r}`;
}

function fmtMS(totalSec) {
  const s = Math.max(0, Math.floor(totalSec));
  const m = String(Math.floor(s / 60)).padStart(2, "0");
  const r = String(s % 60).padStart(2, "0");
  return `${m}:${r}`;
}

function capitalise(str) {
  return str ? str.charAt(0).toUpperCase() + str.slice(1) : "";
}

function tickClock() {
  const now = new Date();
  $("clock").textContent = now.toLocaleTimeString([], {
    hour: "2-digit",
    minute: "2-digit",
    hour12: false
  });
  $("date-label").textContent = now.toLocaleDateString([], {
    weekday: "short",
    day: "numeric",
    month: "short"
  });
}

function renderFromState(s) {
  if (!s) return;
  const now = Date.now();
  const capSec = Math.max(60, Number(s.dailyAllowanceSec || 7200));
  const usedSec = Math.max(0, Number(s.usedSec || 0));
  const leftSec = Math.max(0, capSec - usedSec);
  const pctLeft = Math.round((leftSec / capSec) * 100);
  const isLowWallet = pctLeft <= 20;

  const walletClock = $("wallet-clock");
  const walletPct = $("wallet-pct");
  const walletBar = $("wallet-bar");

  walletClock.textContent = fmtHMS(leftSec);
  walletClock.classList.toggle("is-low", isLowWallet);

  walletPct.textContent = `${pctLeft}% left`;
  walletPct.classList.toggle("is-low", isLowWallet);

  walletBar.style.width = `${Math.min(100, (usedSec / capSec) * 100)}%`;
  walletBar.classList.toggle("is-low", isLowWallet);

  $("wallet-used").textContent = `${Math.floor(usedSec / 60)}m used`;
  $("wallet-cap").textContent = `${Math.round(capSec / 60)}m daily`;
  $("mode-pill").textContent = capitalise(s.mode || "balanced");
  $("cue-text").textContent = s.cue || "You came here for a reason. Make room for what matters.";

  const blockedSet = new Set(s.shieldEnabled ? s.blockedSites || [] : []);
  const selectableSites = (s.sites || []).filter((d) => !blockedSet.has(d));

  const siteSelect = $("session-site");
  const prevSite = siteSelect.value;
  siteSelect.innerHTML = selectableSites.map((d) => `<option value="${d}">${d}</option>`).join("");
  if (prevSite && selectableSites.includes(prevSite)) {
    siteSelect.value = prevSite;
  }

  const sessionStateEl = $("session-state");
  const sessionTimerEl = $("session-timer");
  const sessionBarEl = $("session-bar");
  const sessionProgressLabel = $("session-progress-label");

  const active = s.activeSession && Number(s.activeSession.endsAt || 0) > now ? s.activeSession : null;
  if (active) {
    const startedAt = Number(active.startedAt || now);
    const endsAt = Number(active.endsAt || now);
    const totalMs = Math.max(1000, endsAt - startedAt);
    const leftMs = Math.max(0, endsAt - now);
    const elapsedPct = Math.min(100, Math.max(0, Math.round(((totalMs - leftMs) / totalMs) * 100)));
    const isEndingSoon = leftMs <= 120000;

    sessionStateEl.textContent = active.site;
    sessionStateEl.classList.toggle("pill-accent", isEndingSoon);
    sessionStateEl.classList.toggle("is-low", isEndingSoon);

    sessionTimerEl.textContent = fmtMS(leftMs / 1000);
    sessionTimerEl.classList.toggle("is-ending", isEndingSoon);

    sessionBarEl.style.width = `${elapsedPct}%`;
    sessionBarEl.classList.add("is-active");
    sessionBarEl.classList.toggle("is-ending", isEndingSoon);

    sessionProgressLabel.textContent = `${elapsedPct}% elapsed`;
    $("session-desc").textContent = active.purpose || "Purposeful session active";
    $("start-session-btn").disabled = true;
    $("stop-session-btn").disabled = actionBusy;
  } else {
    sessionStateEl.textContent = "Idle";
    sessionStateEl.classList.remove("pill-accent", "is-low");

    sessionTimerEl.textContent = "00:00";
    sessionTimerEl.classList.remove("is-ending");

    sessionBarEl.style.width = "0%";
    sessionBarEl.classList.remove("is-active", "is-ending");

    sessionProgressLabel.textContent = "Ready";
    $("session-desc").textContent = selectableSites.length
      ? "Choose a tracked site and duration before opening a feed."
      : "All tracked sites are currently hard-blocked in Settings.";
    $("start-session-btn").disabled = actionBusy || selectableSites.length === 0;
    $("stop-session-btn").disabled = true;
  }

  const todayEntries = (s.ledger || []).filter((item) => item.dayKey === s.dayKey);
  const blockedCount = (s.blockedSites || []).length;
  $("session-count").textContent = `${todayEntries.length} logged · ${blockedCount} blocked`;
  $("ledger-list").innerHTML = todayEntries.length
    ? todayEntries
        .slice(0, 3)
        .map(
          (entry) =>
            `<div class="ledger-item"><span>${entry.site} · ${entry.outcome.replaceAll("_", " ")}</span><strong>${Math.max(
              1,
              Math.round((entry.durationSec || 0) / 60)
            )}m</strong></div>`
        )
        .join("")
    : `<p class="empty-copy">${
        s.shieldEnabled
          ? `Ad block active (${blockedCount} hard-blocked domains). No sessions logged yet today.`
          : "Ad block paused. No sessions logged yet today."
      }</p>`;
}

async function syncState() {
  const s = await chrome.runtime.sendMessage({ type: "get-state" });
  if (s && !s.error) {
    latestState = s;
    renderFromState(s);
  }
}

$("search-form").addEventListener("submit", (e) => {
  e.preventDefault();
  const q = $("search-input").value.trim();
  if (!q) return;
  const isUrl = /^(https?:\/\/|[a-z0-9-]+\.[a-z]{2,})/i.test(q);
  location.href = isUrl
    ? q.startsWith("http")
      ? q
      : "https://" + q
    : "https://www.google.com/search?q=" + encodeURIComponent(q);
});

$("start-session-btn").addEventListener("click", async () => {
  if (actionBusy) return;
  const site = $("session-site").value;
  const minutes = Number($("session-mins").value || 15);
  const rawPurpose = prompt("What is your intention for this session?", "Specific check");
  if (rawPurpose === null) return;

  actionBusy = true;
  renderFromState(latestState);
  try {
    const res = await chrome.runtime.sendMessage({
      type: "start-session",
      site,
      minutes,
      purpose: rawPurpose.trim() || "Specific check"
    });
    if (!res?.ok) {
      $("session-desc").textContent = res?.error || "Could not start session.";
    }
    await syncState();
  } finally {
    actionBusy = false;
    renderFromState(latestState);
  }
});

$("stop-session-btn").addEventListener("click", async () => {
  if (actionBusy) return;
  actionBusy = true;
  renderFromState(latestState);
  try {
    await chrome.runtime.sendMessage({
      type: "end-session",
      outcome: "ended_early"
    });
    await syncState();
  } finally {
    actionBusy = false;
    renderFromState(latestState);
  }
});

$("edit-cue-btn").addEventListener("click", async () => {
  if (actionBusy) return;
  const nextCue = prompt("Update your personal return cue:", $("cue-text").textContent);
  if (nextCue === null || !nextCue.trim()) return;

  actionBusy = true;
  try {
    await chrome.runtime.sendMessage({
      type: "save",
      data: { cue: nextCue.trim() }
    });
    await syncState();
  } finally {
    actionBusy = false;
  }
});

$("settings-btn").addEventListener("click", () => {
  location.href = "settings.html";
});

document.addEventListener("visibilitychange", () => {
  if (document.visibilityState === "visible") {
    tickClock();
    syncState();
  }
});

tickClock();
syncState();
setInterval(tickClock, 15000);
setInterval(() => {
  if (latestState) renderFromState(latestState);
}, 1000);
setInterval(() => {
  if (document.visibilityState === "visible") syncState();
}, 30000);
