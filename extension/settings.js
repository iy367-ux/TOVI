(() => {
  const $ = (id) => document.getElementById(id);
  const DOMAIN = /^[a-z0-9.-]+\.[a-z]{2,}$/;
  const clean = (raw) =>
    String(raw || "").trim().toLowerCase().replace(/^https?:\/\//, "").replace(/^www\./, "").split("/")[0];
  const lines = (id) => $(id).value.split(/\r?\n/).map((l) => l.trim()).filter(Boolean);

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

  chrome.runtime.sendMessage({ type: "get-state" }).then(fill).catch(() => {});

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
      dailyAllowanceMin: Number($("allowance").value)
    }).catch(() => null);
    msg.style.color = a?.ok && b?.ok ? "" : "var(--danger)";
    msg.textContent = a?.ok && b?.ok ? "Saved." : "Couldn’t save. Try again.";
    if (b?.state) fill(b.state);
  });
})();
