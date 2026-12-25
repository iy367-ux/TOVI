(() => {
  const $ = (id) => document.getElementById(id);
  const DOMAIN = /^[a-z0-9.-]+\.[a-z]{2,}$/;
  const clean = (raw) =>
    String(raw || "").trim().toLowerCase().replace(/^https?:\/\//, "").replace(/^www\./, "").split("/")[0];
  const lines = (id) => $(id).value.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);

  let currentState = null;
  let unlockId = null;
  let unlockTimer = null;

  function setLimitsDisabled(disabled) {
    ["allowance", "sitesBox", "blockedBox", "exceptionsBox"].forEach((id) => { $(id).disabled = disabled; });
    $("saveBtn").disabled = disabled;
  }

  function renderState(state) {
    currentState = state;
    $("strictUnlockGroup").hidden = state.mode !== "strict";
    setLimitsDisabled(state.mode === "strict");
    fill(state);
  }

  function fill(s) {
    $("shieldToggle").checked = s.shieldEnabled !== false;
    $("cosmeticToggle").checked = s.cosmeticCleanup !== false;
    $("allowance").value = Math.round((Number(s.dailyAllowanceSec) || 3600) / 60);
    $("sitesBox").value = (s.sites || [])
      .map((d) => `${d} ${Math.round((Number(s.siteLimitsSec?.[d]) || 1800) / 60)}`)
      .join("\n");
    $("blockedBox").value = (s.blockedSites || []).join("\n");
    $("exceptionsBox").value = (s.adBlockExceptions || []).join("\n");
  }

  chrome.runtime.sendMessage({ type: "get-state" }).then(renderState).catch(() => {});

  function stopUnlock(cancel = true) {
    if (unlockTimer) window.clearInterval(unlockTimer);
    unlockTimer = null;
    unlockId = null;
    if (cancel) chrome.runtime.sendMessage({ type: "cancel-strict-unlock" }).catch(() => {});
    $("strictUnlockBtn").disabled = false;
    $("strictUnlockBtn").textContent = "Start 60-second unlock";
    $("strictUnlockStatus").textContent = "";
    if (currentState?.mode === "strict") setLimitsDisabled(true);
  }

  $("strictUnlockBtn").addEventListener("click", async () => {
    stopUnlock(false);
    const started = await chrome.runtime.sendMessage({ type: "start-strict-unlock" }).catch(() => null);
    if (!started?.ok) {
      $("strictUnlockStatus").textContent = started?.error || "Couldn’t start the unlock.";
      return;
    }
    unlockId = started.state.strictUnlockId;
    const deadline = Number(started.state.strictUnlockUntil);
    $("strictUnlockBtn").disabled = true;
    setLimitsDisabled(true);
    const tick = () => {
      const left = Math.max(0, Math.ceil((deadline - Date.now()) / 1000));
      $("strictUnlockBtn").textContent = left ? `Unlocking in ${left}s` : "Unlock complete — save your changes";
      $("strictUnlockStatus").textContent = left ? "Stay on this page. Leaving resets the wait." : "You can now save your limit changes.";
      if (!left) {
        window.clearInterval(unlockTimer);
        unlockTimer = null;
        setLimitsDisabled(false);
      }
    };
    tick();
    unlockTimer = window.setInterval(tick, 250);
  });

  document.addEventListener("visibilitychange", () => {
    if (document.hidden && unlockId) stopUnlock(true);
  });
  window.addEventListener("pagehide", () => { if (unlockId) stopUnlock(true); });

  $("clearDataBtn").addEventListener("click", async () => {
    const status = $("privacyStatus");
    const confirmed = window.confirm(
      "Delete all TOVI data stored by this extension in this browser? Your usage totals, settings, notes, tasks, bookmarks and custom rules will be cleared. This cannot be undone."
    );
    if (!confirmed) return;

    status.textContent = "Deleting TOVI data…";
    const result = await chrome.runtime.sendMessage({ type: "clear-all-data" }).catch(() => null);
    if (!result?.ok) {
      status.textContent = "Could not clear all TOVI data. Please try again.";
      return;
    }

    try { localStorage.removeItem("quietTab"); } catch {}
    try { await chrome.storage.local.remove("toviCalmCfg"); } catch {}

    status.textContent = "TOVI data cleared. Reloading TOVI pages…";
    chrome.tabs.query({}).then((tabs) => {
      const prefix = `chrome-extension://${chrome.runtime.id}/`;
      for (const tab of tabs) {
        if (tab.id !== undefined && typeof tab.url === "string" && tab.url.startsWith(prefix)) {
          chrome.tabs.reload(tab.id);
        }
      }
    }).catch(() => {
      window.setTimeout(() => location.reload(), 700);
    });
  });

  $("saveBtn").addEventListener("click", async () => {
    const msg = $("statusMsg");
    const bad = [];
    const sites = [];
    const siteLimitsMin = {};
    for (const line of lines("sitesBox")) {
      const [rawDomain, rawMin] = line.split(/\s+/);
      const d = clean(rawDomain);
      if (!DOMAIN.test(d)) { bad.push(line); continue; }
      sites.push(d);
      if (rawMin && Number(rawMin) > 0) siteLimitsMin[d] = Number(rawMin);
    }
    const listOf = (id) => lines(id).map((l) => {
      const d = clean(l);
      if (!DOMAIN.test(d)) bad.push(l);
      return d;
    }).filter((d) => DOMAIN.test(d));

    const blockedSites = listOf("blockedBox");
    const adBlockExceptions = listOf("exceptionsBox");
    if (bad.length) {
      msg.style.color = "var(--danger)";
      msg.textContent = `Not saved. Check: ${bad.slice(0, 3).join(", ")}`;
      return;
    }
    const a = await chrome.runtime.sendMessage({
      type: "update-wellness",
      shieldEnabled: $("shieldToggle").checked,
      cosmeticCleanup: $("cosmeticToggle").checked
    }).catch(() => null);
    const b = await chrome.runtime.sendMessage({
      type: "update-settings",
      sites,
      siteLimitsMin,
      blockedSites,
      adBlockExceptions,
      dailyAllowanceMin: Number($("allowance").value),
      strictUnlockId: unlockId
    }).catch(() => null);
    msg.style.color = a?.ok && b?.ok ? "" : "var(--danger)";
    msg.textContent = a?.ok && b?.ok ? "Saved." : (b?.error || a?.error || "Couldn’t save. Try again.");
    if (b?.state) {
      if (unlockTimer) window.clearInterval(unlockTimer);
      unlockTimer = null;
      unlockId = null;
      renderState(b.state);
    }
  });
})();
