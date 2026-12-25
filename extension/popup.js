(() => {
  const $ = (id) => document.getElementById(id);
  const MODES = ["gentle", "balanced", "strict"];
  const MODE_NOTES = {
    gentle: "A pause at your limit, then your choice.",
    balanced: "A pause at your limit, then your choice.",
    strict: "The site stays paused once you hit your limit."
  };

  let lastState = null;
  let msgTimer = null;

  const fmt = (min) => {
    const m = Math.max(0, Math.round(min));
    const h = Math.floor(m / 60);
    const r = m % 60;
    return h ? (r ? `${h}h ${r}m` : `${h}h`) : `${r}m`;
  };

  function setMsg(text) {
    const el = $("popupMsg");
    if (!el) return;
    el.textContent = text || "";
    clearTimeout(msgTimer);
    if (text) msgTimer = setTimeout(() => { el.textContent = ""; }, 3500);
  }

  function setMode(mode) {
    const v = MODES.includes(mode) ? mode : "balanced";
    $("modeSelect").value = v;
    document.querySelectorAll(".seg button").forEach((b) => {
      const on = b.dataset.mode === v;
      b.classList.toggle("on", on);
      b.setAttribute("aria-pressed", String(on));
    });
    $("modeNote").textContent = MODE_NOTES[v];
  }

  function renderState(s) {
    if (!s) return;
    lastState = s;
    const allowance = Number(s.dailyAllowanceSec) || 3600;
    const used = Number(s.usedSec) || 0;
    const left = Math.max(0, allowance - used);
    $("walletLeft").textContent = fmt(left / 60);
    $("walletOf").textContent = `of ${fmt(allowance / 60)} today`;
    $("meterFill").style.width = `${Math.max(0, Math.min(100, (left / allowance) * 100))}%`;

    if (s.activeSession && s.activeSession.endsAt > Date.now()) {
      const remMin = Math.max(1, Math.ceil((s.activeSession.endsAt - Date.now()) / 60000));
      $("sessionStatus").textContent = `Focusing on ${s.activeSession.site}, ${remMin} min left.`;
    } else {
      $("sessionStatus").textContent = "No focus session running.";
    }

    setMode(s.mode);
    if (document.activeElement !== $("cueInput")) $("cueInput").value = s.cue || "";
    $("popupShieldToggle").checked = s.shieldEnabled !== false;
    $("popupCosmeticToggle").checked = s.cosmeticCleanup !== false;
  }

  async function save() {
    const res = await chrome.runtime.sendMessage({
      type: "update-wellness",
      mode: $("modeSelect").value,
      cue: $("cueInput").value,
      shieldEnabled: $("popupShieldToggle").checked,
      cosmeticCleanup: $("popupCosmeticToggle").checked,
      strictUnlockId: lastState?.strictUnlockId || null
    }).catch(() => null);
    if (res?.state) {
      renderState(res.state);
      setMsg("Saved.");
    } else {
      setMsg("Couldn’t save. Try again.");
    }
  }

  chrome.runtime.sendMessage({ type: "get-state" }).then(renderState).catch(() => {});

  document.querySelectorAll(".seg button").forEach((b) =>
    b.addEventListener("click", () => { setMode(b.dataset.mode); save(); })
  );
  ["popupShieldToggle", "popupCosmeticToggle", "cueInput"].forEach((id) =>
    $(id).addEventListener("change", save)
  );

  $("quickSessionBtn").addEventListener("click", async () => {
    const tracked = lastState?.sites || [];
    let targetSite = tracked[0];
    try {
      const [tab] = await chrome.tabs.query({ active: true, currentWindow: true });
      const host = new URL(tab?.url || "").hostname.replace(/^www\./i, "").toLowerCase();
      targetSite = tracked.find((d) => host === d || host.endsWith("." + d)) || targetSite;
    } catch {}
    if (!targetSite) {
      setMsg("Add a site to watch in Settings first.");
      return;
    }
    const res = await chrome.runtime.sendMessage({
      type: "start-session",
      site: targetSite,
      durationSec: 900,
      intention: $("cueInput").value || "Focused session"
    }).catch(() => null);
    if (res?.ok && res.state) {
      renderState(res.state);
      setMsg(`15 minutes on ${targetSite}. Go on.`);
    } else {
      setMsg(res?.error || "Couldn’t start a session.");
    }
  });

  $("checkpointBtn").addEventListener("click", async () => {
    const res = await chrome.runtime.sendMessage({
      type: "log-checkpoint",
      note: `Breath (${$("cueInput").value || "no cue"})`
    }).catch(() => null);
    if (res?.state) {
      renderState(res.state);
      setMsg("Logged. Carry on when you’re ready.");
    }
  });

  $("openOptions").addEventListener("click", () => chrome.runtime.openOptionsPage());
  $("openNewTab").addEventListener("click", () => chrome.tabs.create({ url: "chrome://newtab" }));
})();
