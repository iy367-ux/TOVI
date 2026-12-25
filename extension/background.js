const STORAGE_KEY = "toviStateV13";
const BLOCK_RULE_ID_START = 10000;
const ALLOW_RULE_ID_START = 20000;

const DEFAULTS = {
  mode: "balanced",
  dailyAllowanceSec: 3600,
  usedSec: 0,
  activeSession: null,
  pendingPauseSession: null,
  ledger: [],
  cue: "You came here for a reason. Make room for what matters.",
  shieldEnabled: true,
  cosmeticCleanup: true,
  shieldBestEffort: true,
  newTabOverride: true,
  sites: ["youtube.com", "instagram.com", "tiktok.com", "facebook.com", "x.com", "reddit.com"],
  blockedSites: [],
  adBlockExceptions: [],
  siteLimitsSec: {
    "youtube.com": 3600,
    "instagram.com": 1800,
    "tiktok.com": 1200,
    "facebook.com": 1200,
    "x.com": 1200,
    "reddit.com": 1800
  },
  siteUsedSec: {},
  lastReconciledAt: Date.now(),
  remainderMs: 0,
  roadmap: {
    androidSync: "upcoming",
    communityThemes: "roadmap",
    kidsMode: "roadmap"
  }
};

const VALID_MODES = new Set(["gentle", "balanced", "strict"]);
let queueTail = Promise.resolve();

function enqueue(fn) {
  queueTail = queueTail.then(fn, fn);
  return queueTail;
}

function isExtensionPageUrl(url) {
  if (!url) return false;
  return url.startsWith("chrome-extension://") || url.startsWith("moz-extension://");
}

function domainOf(url) {
  try {
    const u = new URL(url);
    return u.hostname.replace(/^www\./i, "").toLowerCase();
  } catch {
    return "";
  }
}

function strictCanonicalDomain(raw) {
  const s = String(raw || "").trim().toLowerCase().replace(/^https?:\/\//, "").replace(/^www\./, "").split("/")[0];
  if (!s || !/^[a-z0-9.-]+\.[a-z]{2,}$/.test(s)) {
    return { ok: false, error: `Invalid domain: ${raw}` };
  }
  return { ok: true, domain: s };
}

function dedupeDomains(list) {
  const out = [];
  const seen = new Set();
  for (const item of list || []) {
    const res = strictCanonicalDomain(item);
    if (res.ok && !seen.has(res.domain)) {
      seen.add(res.domain);
      out.push(res.domain);
    }
  }
  return out;
}

function scheduleMidnightResetAlarm(now = Date.now()) {
  const next = new Date(now);
  next.setHours(24, 0, 0, 0);
  chrome.alarms.create("tovi-midnight-reset", { when: next.getTime() });
}

async function syncShieldAndBlockedRules(shieldEnabled = true, blockedSites = [], adBlockExceptions = []) {
  try {
    await chrome.declarativeNetRequest.updateEnabledRulesets({
      enableRulesetIds: shieldEnabled ? ["tovi_base"] : [],
      disableRulesetIds: shieldEnabled ? [] : ["tovi_base"]
    });
  } catch {}

  const cleanBlocked = shieldEnabled ? dedupeDomains(blockedSites) : [];
  const cleanExceptions = shieldEnabled ? dedupeDomains(adBlockExceptions) : [];

  try {
    const existing = await chrome.declarativeNetRequest.getDynamicRules();
    const removeRuleIds = existing
      .map((r) => r.id)
      .filter((id) => (id >= BLOCK_RULE_ID_START && id < ALLOW_RULE_ID_START) || id >= ALLOW_RULE_ID_START);

    const blockRules = cleanBlocked.map((domain, idx) => ({
      id: BLOCK_RULE_ID_START + idx,
      priority: 2,
      action: {
        type: "redirect",
        redirect: { extensionPath: `/pause.html?site=${encodeURIComponent(domain)}&reason=blocked` }
      },
      condition: {
        urlFilter: `||${domain}^`,
        resourceTypes: ["main_frame"]
      }
    }));

    const allowRules = cleanExceptions.map((domain, idx) => ({
      id: ALLOW_RULE_ID_START + idx,
      priority: 10,
      action: { type: "allow" },
      condition: {
        urlFilter: `||${domain}^`,
        resourceTypes: ["main_frame", "script", "image", "xmlhttprequest", "sub_frame", "media", "ping"]
      }
    }));

    await chrome.declarativeNetRequest.updateDynamicRules({
      removeRuleIds,
      addRules: [...blockRules, ...allowRules]
    });
  } catch {}
}

async function getFocusedWindowTab() {
  try {
    const wins = await chrome.windows.getAll({ populate: true });
    const focused = wins.find((w) => w.focused) || wins[0];
    if (!focused || !Array.isArray(focused.tabs)) return { focused: false, tab: null };
    const active = focused.tabs.find((t) => t.active) || null;
    return { focused: Boolean(focused.focused), tab: active };
  } catch {
    return { focused: false, tab: null };
  }
}

function normalizeState(raw = {}, now = Date.now()) {
  const mode = VALID_MODES.has(raw.mode) ? raw.mode : DEFAULTS.mode;
  const sites = Array.isArray(raw.sites) && raw.sites.length ? dedupeDomains(raw.sites) : [...DEFAULTS.sites];
  const blockedSites = Array.isArray(raw.blockedSites) ? dedupeDomains(raw.blockedSites) : [...DEFAULTS.blockedSites];
  const adBlockExceptions = Array.isArray(raw.adBlockExceptions)
    ? dedupeDomains(raw.adBlockExceptions)
    : [...DEFAULTS.adBlockExceptions];

  const siteLimitsSec = { ...DEFAULTS.siteLimitsSec, ...(raw.siteLimitsSec || {}) };
  for (const s of sites) {
    if (typeof siteLimitsSec[s] !== "number" || !Number.isFinite(siteLimitsSec[s])) {
      siteLimitsSec[s] = 1800;
    }
  }

  return {
    ...DEFAULTS,
    ...raw,
    mode,
    sites,
    blockedSites,
    adBlockExceptions,
    shieldEnabled: typeof raw.shieldEnabled === "boolean" ? raw.shieldEnabled : DEFAULTS.shieldEnabled,
    cosmeticCleanup: typeof raw.cosmeticCleanup === "boolean" ? raw.cosmeticCleanup : DEFAULTS.cosmeticCleanup,
    newTabOverride: typeof raw.newTabOverride === "boolean" ? raw.newTabOverride : DEFAULTS.newTabOverride,
    siteLimitsSec,
    siteUsedSec: { ...(raw.siteUsedSec || {}) },
    trackingInterval: raw.trackingInterval || null,
    lastReconciledAt: typeof raw.lastReconciledAt === "number" ? raw.lastReconciledAt : now,
    remainderMs: typeof raw.remainderMs === "number" ? raw.remainderMs : 0
  };
}

async function reconcileState(now = Date.now(), resetDay = false) {
  const stored = await chrome.storage.local.get(STORAGE_KEY);
  const s = normalizeState(stored?.[STORAGE_KEY] || {}, now);

  const priorInterval = s.trackingInterval;
  const elapsedMs = Math.max(0, now - (s.lastReconciledAt || now)) + (s.remainderMs || 0);
  const elapsedSec = Math.floor(elapsedMs / 1000);
  const remainderMs = elapsedMs % 1000;

  const priorSiteCheck = priorInterval?.domain ? strictCanonicalDomain(priorInterval.domain) : null;
  const priorBillableSite =
    priorSiteCheck?.ok &&
    s.sites.includes(priorSiteCheck.domain) &&
    !(s.shieldEnabled && s.blockedSites.includes(priorSiteCheck.domain))
      ? priorSiteCheck.domain
      : null;

  let usedSec = Math.max(0, Number(s.usedSec || 0));
  let siteUsedSec = { ...(s.siteUsedSec || {}) };

  if (elapsedSec > 0 && priorBillableSite) {
    usedSec += elapsedSec;
    siteUsedSec[priorBillableSite] = (Number(siteUsedSec[priorBillableSite]) || 0) + elapsedSec;
  }

  if (resetDay) {
    usedSec = 0;
    siteUsedSec = {};
  }

  // Expire finished focus sessions.
  let activeSession = s.activeSession;
  let ledger = s.ledger || [];
  if (activeSession && Number(activeSession.endsAt) <= now) {
    ledger = [
      ...ledger,
      { id: `sess-${now}`, site: activeSession.site, endedAt: now, outcome: "expired" }
    ].slice(-100);
    activeSession = null;
  }

  const base = { ...s, usedSec, siteUsedSec, activeSession, ledger, lastReconciledAt: now, remainderMs };

  let idleState = "active";
  try {
    idleState = await chrome.idle.queryState(120);
  } catch {}

  const { focused: browserFocused, tab: focusedTab } = await getFocusedWindowTab();
  if (!browserFocused || idleState !== "active" || typeof focusedTab?.id !== "number") {
    const nextState = { ...base, trackingInterval: null };
    await chrome.storage.local.set({ [STORAGE_KEY]: nextState });
    return nextState;
  }

  let currentSite = null;
  if (focusedTab.url && !isExtensionPageUrl(focusedTab.url)) {
    const host = domainOf(focusedTab.url);
    const blockedSite =
      s.shieldEnabled && host
        ? (s.blockedSites || []).find((d) => host === d || host.endsWith("." + d)) || null
        : null;
    currentSite =
      host && !blockedSite
        ? (s.sites || []).find((d) => host === d || host.endsWith("." + d)) || null
        : null;
  }

  if (!currentSite) {
    const nextState = { ...base, trackingInterval: null };
    await chrome.storage.local.set({ [STORAGE_KEY]: nextState });
    return nextState;
  }

  // Enforce limits: over a site limit or the daily allowance without a live session => pause page.
  const allowance = Number(s.dailyAllowanceSec) || 3600;
  const siteLimit = Number(s.siteLimitsSec?.[currentSite]) || 0;
  const overDaily = usedSec >= allowance;
  const overSite = siteLimit > 0 && (siteUsedSec[currentSite] || 0) >= siteLimit;
  const sessionOk = Boolean(activeSession && activeSession.site === currentSite && activeSession.endsAt > now);

  if ((overDaily || overSite) && !sessionOk) {
    const nextState = { ...base, trackingInterval: null };
    await chrome.storage.local.set({ [STORAGE_KEY]: nextState });
    const reason = overDaily ? "daily" : "limit";
    try {
      await chrome.tabs.update(focusedTab.id, {
        url: chrome.runtime.getURL(`pause.html?site=${encodeURIComponent(currentSite)}&reason=${reason}`)
      });
    } catch {}
    return nextState;
  }

  const nextState = {
    ...base,
    trackingInterval: { domain: currentSite, tabId: focusedTab.id, startedAt: now }
  };
  await chrome.storage.local.set({ [STORAGE_KEY]: nextState });
  return nextState;
}

async function handleMessage(msg, sender) {
  const now = Date.now();
  const type = msg?.type;
  switch (type) {
    case "get-state": {
      return await reconcileState(now);
    }
    case "start-strict-unlock": {
      const state = await reconcileState(now);
      if (state.mode !== "strict") return { ok: false, error: "Strict mode is not enabled." };
      const strictUnlockId = `${now}-${Math.random().toString(36).slice(2)}`;
      const next = { ...state, strictUnlockId, strictUnlockUntil: now + 60000, lastReconciledAt: now };
      await chrome.storage.local.set({ [STORAGE_KEY]: next });
      return { ok: true, state: next };
    }
    case "cancel-strict-unlock": {
      const state = await reconcileState(now);
      const next = { ...state, strictUnlockId: null, strictUnlockUntil: 0, lastReconciledAt: now };
      await chrome.storage.local.set({ [STORAGE_KEY]: next });
      return { ok: true, state: next };
    }
    case "start-session": {
      const s = await reconcileState(now);
      const site = strictCanonicalDomain(msg?.site || "").domain;
      if (!site || !s.sites.includes(site)) {
        return { ok: false, code: "INVALID_SITE", error: "Site is not in your tracked list." };
      }
      if (s.shieldEnabled && (s.blockedSites || []).includes(site)) {
        return { ok: false, code: "SITE_BLOCKED", error: `${site} is currently set to hard block.` };
      }
      const walletLeftSec = Math.max(0, Number(s.dailyAllowanceSec || 3600) - Number(s.usedSec || 0));
      if (walletLeftSec <= 0 && s.mode === "strict") {
        return { ok: false, code: "WALLET_EXHAUSTED", error: "Daily allowance is exhausted." };
      }
      const siteLimit = Number(s.siteLimitsSec?.[site]) || 0;
      if (s.mode === "strict" && siteLimit > 0 && (s.siteUsedSec?.[site] || 0) >= siteLimit) {
        return { ok: false, code: "SITE_LIMIT_REACHED", error: `${site} has reached its limit for today.` };
      }
      const durationSec = Math.max(60, Math.min(7200, Number(msg?.durationSec) || 900));
      const activeSession = {
        site,
        startedAt: now,
        endsAt: now + durationSec * 1000,
        durationSec,
        intention: String(msg?.intention || "").trim().slice(0, 120)
      };
      const next = { ...s, activeSession, pendingPauseSession: null, lastReconciledAt: now };
      await chrome.storage.local.set({ [STORAGE_KEY]: next });
      return { ok: true, state: next };
    }
    case "extend-session": {
      const s = await reconcileState(now);
      if (!s.activeSession) return { ok: false, error: "No active session." };
      const addSec = Math.max(60, Math.min(3600, Number(msg?.addSec) || 300));
      const activeSession = { ...s.activeSession, endsAt: s.activeSession.endsAt + addSec * 1000 };
      const next = { ...s, activeSession, lastReconciledAt: now };
      await chrome.storage.local.set({ [STORAGE_KEY]: next });
      return { ok: true, state: next };
    }
    case "end-session": {
      const s = await reconcileState(now);
      const ledger = [
        ...(s.ledger || []),
        {
          id: `sess-${now}`,
          site: s.activeSession?.site || "session",
          endedAt: now,
          outcome: msg?.outcome || "completed"
        }
      ].slice(-100);
      const next = { ...s, activeSession: null, pendingPauseSession: null, ledger, lastReconciledAt: now };
      await chrome.storage.local.set({ [STORAGE_KEY]: next });
      return { ok: true, state: next };
    }
    case "request-soft-pause": {
      const s = await reconcileState(now);
      const pendingPauseSession = {
        site: strictCanonicalDomain(msg?.site || "").domain || "youtube.com",
        requestedAt: now,
        tabId: sender?.tab?.id ?? null
      };
      const next = { ...s, pendingPauseSession, lastReconciledAt: now };
      await chrome.storage.local.set({ [STORAGE_KEY]: next });
      return { ok: true, state: next };
    }
    case "update-wellness": {
      const s = await reconcileState(now);
      const nextMode = VALID_MODES.has(msg?.mode) ? msg.mode : s.mode;
      if (s.mode === "strict" && nextMode !== "strict" &&
          !(s.strictUnlockId && msg?.strictUnlockId === s.strictUnlockId && Number(s.strictUnlockUntil) >= now)) {
        return { ok: false, code: "STRICT_UNLOCK_REQUIRED", error: "Strict mode is locked. Open Settings and complete the 60-second unlock first." };
      }
      const nextCue = typeof msg?.cue === "string" && msg.cue.trim() ? msg.cue.trim().slice(0, 140) : s.cue;
      const nextShield = typeof msg?.shieldEnabled === "boolean" ? msg.shieldEnabled : s.shieldEnabled;
      const nextCosmetic = typeof msg?.cosmeticCleanup === "boolean" ? msg.cosmeticCleanup : s.cosmeticCleanup;
      const next = {
        ...s,
        mode: nextMode,
        strictUnlockId: nextMode === "strict" ? s.strictUnlockId : null,
        strictUnlockUntil: nextMode === "strict" ? s.strictUnlockUntil : 0,
        cue: nextCue,
        shieldEnabled: nextShield,
        cosmeticCleanup: nextCosmetic,
        lastReconciledAt: now
      };
      await chrome.storage.local.set({ [STORAGE_KEY]: next });
      await syncShieldAndBlockedRules(next.shieldEnabled, next.blockedSites, next.adBlockExceptions);
      return { ok: true, state: next };
    }
    case "update-settings": {
      const s = await reconcileState(now);
      const editsLimits = Array.isArray(msg?.sites) ||
        Number.isFinite(Number(msg?.dailyAllowanceMin)) ||
        (msg?.siteLimitsMin && typeof msg.siteLimitsMin === "object");
      if (s.mode === "strict" && editsLimits &&
          !(s.strictUnlockId && msg?.strictUnlockId === s.strictUnlockId && Number(s.strictUnlockUntil) >= now)) {
        return { ok: false, code: "STRICT_UNLOCK_REQUIRED", error: "Strict mode is locked. Complete the 60-second unlock before changing limits." };
      }
      const sites = Array.isArray(msg?.sites) ? dedupeDomains(msg.sites) : s.sites;
      const blockedSites = Array.isArray(msg?.blockedSites) ? dedupeDomains(msg.blockedSites) : s.blockedSites;
      const adBlockExceptions = Array.isArray(msg?.adBlockExceptions)
        ? dedupeDomains(msg.adBlockExceptions)
        : s.adBlockExceptions;
      const clampMin = (v, lo, hi) => Math.max(lo, Math.min(hi, Math.round(Number(v))));
      let dailyAllowanceSec = s.dailyAllowanceSec;
      if (Number.isFinite(Number(msg?.dailyAllowanceMin)) && Number(msg.dailyAllowanceMin) > 0) {
        dailyAllowanceSec = clampMin(msg.dailyAllowanceMin, 5, 1440) * 60;
      }
      const siteLimitsSec = { ...s.siteLimitsSec };
      if (msg?.siteLimitsMin && typeof msg.siteLimitsMin === "object") {
        for (const [raw, mins] of Object.entries(msg.siteLimitsMin)) {
          const c = strictCanonicalDomain(raw);
          if (c.ok && Number.isFinite(Number(mins)) && Number(mins) > 0) {
            siteLimitsSec[c.domain] = clampMin(mins, 1, 1440) * 60;
          }
        }
      }
      const next = {
        ...s,
        sites: sites.length ? sites : s.sites,
        blockedSites,
        adBlockExceptions,
        dailyAllowanceSec,
        siteLimitsSec,
        strictUnlockId: editsLimits ? null : s.strictUnlockId,
        strictUnlockUntil: editsLimits ? 0 : s.strictUnlockUntil,
        lastReconciledAt: now
      };
      await chrome.storage.local.set({ [STORAGE_KEY]: next });
      await syncShieldAndBlockedRules(next.shieldEnabled, next.blockedSites, next.adBlockExceptions);
      return { ok: true, state: next };
    }
    case "clear-all-data": {
      // Remove only TOVI-owned local state and dynamic rules. The bundled static
      // ad/tracker ruleset is configuration, not user data, and remains installed.
      await chrome.storage.local.remove([STORAGE_KEY, "toviCalmCfg"]);
      try {
        const dynamicRules = await chrome.declarativeNetRequest.getDynamicRules();
        const removeRuleIds = dynamicRules
          .map((rule) => rule.id)
          .filter((id) => id >= BLOCK_RULE_ID_START);
        if (removeRuleIds.length) {
          await chrome.declarativeNetRequest.updateDynamicRules({ removeRuleIds });
        }
      } catch {
        return { ok: false, error: "TOVI could not clear its custom blocking rules." };
      }
      return { ok: true };
    }
    case "log-checkpoint": {
      const s = await reconcileState(now);
      const ledger = [
        ...(s.ledger || []),
        {
          id: `chk-${now}`,
          note: String(msg?.note || "Checkpoint").slice(0, 140),
          at: now
        }
      ].slice(-100);
      const next = { ...s, ledger, lastReconciledAt: now };
      await chrome.storage.local.set({ [STORAGE_KEY]: next });
      return { ok: true, state: next };
    }
    default:
      return await reconcileState(now);
  }
}

chrome.runtime.onInstalled.addListener(() => {
  enqueue(async () => {
    const now = Date.now();
    const s = await reconcileState(now);
    await chrome.storage.local.set({
      [STORAGE_KEY]: {
        ...s,
        siteUsedSec: {},
        lastReconciledAt: now,
        remainderMs: 0
      }
    });
    await syncShieldAndBlockedRules(s.shieldEnabled, s.blockedSites, s.adBlockExceptions);
    chrome.alarms.create("tovi-reconcile", { periodInMinutes: 1 });
    scheduleMidnightResetAlarm(now);
  }).catch(() => {});
});

chrome.runtime.onStartup.addListener(() => {
  enqueue(async () => {
    const now = Date.now();
    const s = await reconcileState(now);
    await syncShieldAndBlockedRules(s.shieldEnabled, s.blockedSites, s.adBlockExceptions);
    chrome.alarms.create("tovi-reconcile", { periodInMinutes: 1 });
    scheduleMidnightResetAlarm(now);
  }).catch(() => {});
});

chrome.alarms.onAlarm.addListener((alarm) => {
  if (alarm.name === "tovi-reconcile") {
    enqueue(async () => {
      const now = Date.now();
      const s = await reconcileState(now);
      await syncShieldAndBlockedRules(s.shieldEnabled, s.blockedSites, s.adBlockExceptions);
    }).catch(() => {});
  } else if (alarm.name === "tovi-midnight-reset") {
    enqueue(async () => {
      const now = Date.now();
      const s = await reconcileState(now, true);
      await syncShieldAndBlockedRules(s.shieldEnabled, s.blockedSites, s.adBlockExceptions);
      scheduleMidnightResetAlarm(now);
    }).catch(() => {});
  }
});

chrome.tabs.onActivated.addListener(() => {
  enqueue(() => reconcileState(Date.now())).catch(() => {});
});

chrome.tabs.onUpdated.addListener((_tabId, changeInfo) => {
  if (changeInfo.status === "complete" || changeInfo.url) {
    enqueue(() => reconcileState(Date.now())).catch(() => {});
  }
});

chrome.windows.onFocusChanged.addListener(() => {
  enqueue(() => reconcileState(Date.now())).catch(() => {});
});

chrome.runtime.onMessage.addListener((msg, sender, sendResponse) => {
  enqueue(() => handleMessage(msg, sender))
    .then((res) => sendResponse(res))
    .catch((err) => sendResponse({ ok: false, error: err?.message || String(err) }));
  return true;
});
