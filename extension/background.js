const DEFAULTS = {
  schemaVersion: 4,
  dayKey: localDayKey(),
  dailyAllowanceSec: 7200,
  usedSec: 0,
  lastReconciledAt: Date.now(),
  remainderMs: 0,
  browserFocused: true,
  trackingInterval: {
    tabId: null,
    windowId: null,
    site: null,
    url: "",
    startedAt: null
  },
  mode: "balanced",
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
  activeSession: null,
  pendingPauseSession: null,
  ledger: [],
  cue: "You came here for a reason. Make room for what matters.",
  shieldEnabled: true,
  cosmeticCleanup: true,
  shieldBestEffort: true,
  roadmap: {
    androidSync: "upcoming",
    communityThemes: "roadmap",
    kidsMode: "roadmap"
  }
};

const VALID_MODES = new Set(["gentle", "balanced", "strict"]);
const DOMAIN_LABEL_RE = /^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$/;
const MAX_CUE_LENGTH = 160;
const MIN_ALLOWANCE_SEC = 5 * 60;
const MAX_ALLOWANCE_SEC = 720 * 60;
const MAX_EXTENSION_MIN = 15;
const DEFAULT_EXTENSION_MIN = 5;
const BLOCK_RULE_ID_BASE = 50000;
const BLOCK_RULE_ID_SPAN = 10000;
const ALLOW_RULE_ID_BASE = 60000;
const ALLOW_RULE_ID_SPAN = 10000;

let queueTail = Promise.resolve();

function enqueue(taskFn) {
  const run = queueTail.then(() => taskFn(), () => taskFn());
  queueTail = run.catch(() => {});
  return run;
}

function localDayKey(ts = Date.now()) {
  return new Date(ts).toLocaleDateString("en-CA");
}

function startOfLocalDayMs(ts = Date.now()) {
  const d = new Date(ts);
  return new Date(d.getFullYear(), d.getMonth(), d.getDate(), 0, 0, 0, 0).getTime();
}

function domainOf(url) {
  try {
    return new URL(url).hostname.replace(/^www\./, "").toLowerCase();
  } catch {
    return "";
  }
}

function strictCanonicalDomain(rawValue) {
  const token = String(rawValue ?? "").trim().toLowerCase();
  if (!token) return { ok: false, error: "Empty domain." };
  if (/\s/.test(token) || /[/?#:@]/.test(token)) {
    return { ok: false, error: `Invalid domain "${token}".` };
  }
  const host = token.startsWith("www.") ? token.slice(4) : token;
  const parts = host.split(".");
  if (parts.length < 2) {
    return { ok: false, error: `Invalid domain "${token}".` };
  }
  for (const label of parts) {
    if (!label || !DOMAIN_LABEL_RE.test(label)) {
      return { ok: false, error: `Invalid domain "${token}".` };
    }
  }
  const tld = parts[parts.length - 1];
  if (!/^[a-z]{2,24}$/.test(tld)) {
    return { ok: false, error: `Invalid domain "${token}".` };
  }
  return { ok: true, domain: host };
}

function canonicalSite(input, sites) {
  if (!input || typeof input !== "string") return null;
  const trimmed = input.trim();
  const host = domainOf(trimmed.includes("://") ? trimmed : `https://${trimmed.replace(/^\/+/, "")}`);
  if (!host) return null;
  return (sites || []).find((s) => host === s || host.endsWith("." + s)) || null;
}

function isExtensionPageUrl(url) {
  return typeof url === "string" && url.startsWith(chrome.runtime.getURL(""));
}

function isSafeReturnUrlForSite(url, site) {
  if (!url || typeof url !== "string" || isExtensionPageUrl(url)) return false;
  try {
    const parsed = new URL(url);
    if (parsed.protocol !== "https:" && parsed.protocol !== "http:") return false;
    const host = parsed.hostname.replace(/^www\./, "").toLowerCase();
    return host === site || host.endsWith("." + site);
  } catch {
    return false;
  }
}

function dedupeDomains(list) {
  if (!Array.isArray(list)) return [];
  const out = [];
  const seen = new Set();
  for (const item of list) {
    const res = strictCanonicalDomain(item);
    if (res.ok && !seen.has(res.domain)) {
      seen.add(res.domain);
      out.push(res.domain);
    }
  }
  return out;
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
      .filter(
        (id) =>
          (id >= BLOCK_RULE_ID_BASE && id < BLOCK_RULE_ID_BASE + BLOCK_RULE_ID_SPAN) ||
          (id >= ALLOW_RULE_ID_BASE && id < ALLOW_RULE_ID_BASE + ALLOW_RULE_ID_SPAN)
      );

    const blockRules = cleanBlocked.slice(0, 450).map((domain, idx) => ({
      id: BLOCK_RULE_ID_BASE + idx,
      priority: 10,
      action: { type: "block" },
      condition: {
        urlFilter: `||${domain}^`,
        resourceTypes: ["main_frame", "sub_frame", "script", "xmlhttprequest", "image", "media", "ping"]
      }
    }));

    const allowRules = cleanExceptions.slice(0, 450).map((domain, idx) => ({
      id: ALLOW_RULE_ID_BASE + idx,
      priority: 25,
      action: { type: "allow" },
      condition: {
        initiatorDomains: [domain],
        resourceTypes: ["script", "image", "xmlhttprequest", "sub_frame", "media", "ping"]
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
    const focusedWin = wins.find((w) => w.focused && w.type === "normal") || wins.find((w) => w.focused);
    if (!focusedWin) {
      return { browserFocused: false, tab: null, windowId: null };
    }
    const activeTab = (focusedWin.tabs || []).find((t) => t.active) || null;
    return {
      browserFocused: true,
      tab: activeTab,
      windowId: focusedWin.id ?? null
    };
  } catch {
    return { browserFocused: true, tab: null, windowId: null };
  }
}

async function readStoredState() {
  const raw = await chrome.storage.local.get(null);
  const mode = VALID_MODES.has(raw.mode) ? raw.mode : DEFAULTS.mode;
  const sites = Array.isArray(raw.sites) ? dedupeDomains(raw.sites) : [...DEFAULTS.sites];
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
    siteLimitsSec,
    siteUsedSec: { ...(raw.siteUsedSec || {}) },
    trackingInterval: { ...DEFAULTS.trackingInterval, ...(raw.trackingInterval || {}) },
    ledger: Array.isArray(raw.ledger) ? [...raw.ledger] : [],
    roadmap: { ...DEFAULTS.roadmap, ...(raw.roadmap || {}) }
  };
}

function appendLedgerUnique(ledger, entry) {
  if (!entry || !entry.id) return ledger;
  if (ledger.some((item) => item.id === entry.id)) return ledger;
  return [entry, ...ledger].slice(0, 300);
}

async function accountElapsedTime(now = Date.now()) {
  const s = await readStoredState();
  const prevTs = Number(s.lastReconciledAt || now);
  const safeFrom = now >= prevTs ? prevTs : now;

  const priorFocused = Boolean(s.browserFocused);
  const prevInterval = s.trackingInterval || DEFAULTS.trackingInterval;
  const priorSiteCheck =
    priorFocused && prevInterval.site ? strictCanonicalDomain(prevInterval.site) : null;
  const priorBillableSite =
    priorSiteCheck?.ok &&
    s.sites.includes(priorSiteCheck.domain) &&
    !(s.shieldEnabled && s.blockedSites.includes(priorSiteCheck.domain))
      ? priorSiteCheck.domain
      : null;

  let usedSec = Math.max(0, Number(s.usedSec || 0));
  let siteUsedSec = { ...(s.siteUsedSec || {}) };
  let dayKey = s.dayKey || localDayKey(safeFrom);
  let remainderMs = Math.max(0, Number(s.remainderMs || 0));
  let activeSession = s.activeSession ? { ...s.activeSession } : null;
  let pendingPauseSession = s.pendingPauseSession ? { ...s.pendingPauseSession } : null;
  let ledger = [...(s.ledger || [])];

  if (now > safeFrom) {
    let cursor = safeFrom;
    while (cursor < now) {
      const segDayKey = localDayKey(cursor);
      if (dayKey !== segDayKey) {
        if (activeSession) {
          activeSession.crossedMidnight = true;
        }
        dayKey = segDayKey;
        usedSec = 0;
        siteUsedSec = {};
        remainderMs = 0;
      }

      const nextMidnightMs = startOfLocalDayMs(cursor + 24 * 3600 * 1000);
      const segEnd = Math.min(now, nextMidnightMs);

      if (priorBillableSite) {
        const capSec = Math.max(0, Number(s.siteLimitsSec?.[priorBillableSite] ?? 1800));
        const walletLeftSec = Math.max(0, Number(s.dailyAllowanceSec || 7200) - usedSec);
        const siteLeftSec = Math.max(0, capSec - Number(siteUsedSec[priorBillableSite] || 0));
        const maxBillableSec = Math.min(walletLeftSec, siteLeftSec);

        if (maxBillableSec > 0) {
          const totalMs = remainderMs + (segEnd - cursor);
          const billableSec = Math.min(maxBillableSec, Math.floor(totalMs / 1000));
          remainderMs = billableSec >= maxBillableSec ? 0 : totalMs - billableSec * 1000;

          if (billableSec > 0) {
            usedSec += billableSec;
            siteUsedSec[priorBillableSite] = Number(siteUsedSec[priorBillableSite] || 0) + billableSec;
          }
        } else {
          remainderMs = 0;
        }
      } else {
        remainderMs = 0;
      }

      cursor = segEnd;
    }
  }

  if (activeSession && now >= Number(activeSession.endsAt || 0)) {
    pendingPauseSession = {
      ...activeSession,
      expiredAt: Number(activeSession.endsAt || now),
      reason: "session_end"
    };
    activeSession = null;
  }

  if (pendingPauseSession && now - Number(pendingPauseSession.expiredAt || now) > 900000) {
    const endedAt = Number(pendingPauseSession.expiredAt || now);
    const startedAt = Number(pendingPauseSession.startedAt || endedAt);
    ledger = appendLedgerUnique(ledger, {
      id: pendingPauseSession.id,
      dayKey: localDayKey(startedAt),
      site: pendingPauseSession.site,
      purpose: pendingPauseSession.purpose || "Purposeful session",
      startedAt,
      endedAt,
      durationSec: Math.max(0, Math.floor((endedAt - startedAt) / 1000)),
      outcome:
        pendingPauseSession.reason === "session_end"
          ? "session_completed"
          : pendingPauseSession.reason || "paused",
      mode: s.mode,
      crossedMidnight: Boolean(pendingPauseSession.crossedMidnight)
    });
    pendingPauseSession = null;
  }

  const { browserFocused, tab: focusedTab, windowId: focusedWindowId } = await getFocusedWindowTab();
  const curHost =
    browserFocused && focusedTab?.url && !isExtensionPageUrl(focusedTab.url)
      ? domainOf(focusedTab.url)
      : "";

  const matchedBlocked =
    s.shieldEnabled && curHost
      ? s.blockedSites.find((d) => curHost === d || curHost.endsWith("." + d)) || null
      : null;

  const matchedTracked =
    curHost && !matchedBlocked
      ? s.sites.find((d) => curHost === d || curHost.endsWith("." + d)) || null
      : null;

  const isAdException =
    s.shieldEnabled && curHost
      ? (s.adBlockExceptions || []).some((d) => curHost === d || curHost.endsWith("." + d))
      : false;

  const nextTrackingInterval =
    browserFocused && matchedTracked && typeof focusedTab?.id === "number"
      ? {
          tabId: focusedTab.id,
          windowId: focusedWindowId,
          site: matchedTracked,
          url: focusedTab.url,
          startedAt: now
        }
      : {
          tabId: null,
          windowId: browserFocused ? focusedWindowId : null,
          site: null,
          url: "",
          startedAt: null
        };

  const persistedPatch = {
    dayKey,
    usedSec,
    siteUsedSec,
    remainderMs,
    lastReconciledAt: now,
    browserFocused,
    trackingInterval: nextTrackingInterval,
    activeSession,
    pendingPauseSession,
    ledger
  };

  await chrome.storage.local.set(persistedPatch);

  return {
    ...s,
    ...persistedPatch,
    _focusedTab: focusedTab,
    _currentSite: matchedTracked,
    _blockedSite: matchedBlocked,
    _isAdException: isAdException
  };
}

async function evaluateAndEnforce(now = Date.now(), stateOverride = null) {
  const s = stateOverride || (await readStoredState());
  const browserFocused = Boolean(s.browserFocused);

  let focusedTab = s._focusedTab || null;
  let currentSite = s._currentSite !== undefined ? s._currentSite : null;
  let blockedSite = s._blockedSite !== undefined ? s._blockedSite : null;
  let isAdException = s._isAdException !== undefined ? s._isAdException : false;

  if (!focusedTab && browserFocused) {
    const winInfo = await getFocusedWindowTab();
    focusedTab = winInfo.tab;
    const host =
      focusedTab?.url && !isExtensionPageUrl(focusedTab.url) ? domainOf(focusedTab.url) : "";
    blockedSite =
      s.shieldEnabled && host
        ? (s.blockedSites || []).find((d) => host === d || host.endsWith("." + d)) || null
        : null;
    currentSite =
      host && !blockedSite
        ? (s.sites || []).find((d) => host === d || host.endsWith("." + d)) || null
        : null;
    isAdException =
      s.shieldEnabled && host
        ? (s.adBlockExceptions || []).some((d) => host === d || host.endsWith("." + d))
        : false;
  }

  if (!browserFocused || typeof focusedTab?.id !== "number") {
    const { _focusedTab, _currentSite, _blockedSite, _isAdException, ...cleanState } = s;
    return cleanState;
  }

  if (blockedSite) {
    await redirectToPausePage({
      tabId: focusedTab.id,
      site: blockedSite,
      reason: "blocked_site",
      returnUrl: focusedTab.url
    });
    const { _focusedTab, _currentSite, _blockedSite, _isAdException, ...cleanState } = s;
    return cleanState;
  }

  if (s.shieldEnabled && s.cosmeticCleanup && !isAdException) {
    await injectCosmeticCleanup(focusedTab.id);
    if (currentSite === "youtube.com" || (focusedTab?.url && domainOf(focusedTab.url).endsWith("youtube.com"))) {
      await injectYouTubeAdHandler(focusedTab.id);
    }
  }

  if (!currentSite) {
    if (s.shieldEnabled && s.cosmeticCleanup && !isAdException) {
      await injectCosmeticCleanup(focusedTab.id);
    }
    const { _focusedTab, _currentSite, _blockedSite, _isAdException, ...cleanState } = s;
    return cleanState;
  }

  const walletCapSec = Math.max(0, Number(s.dailyAllowanceSec || 7200));
  const usedSec = Math.max(0, Number(s.usedSec || 0));
  const walletLeftSec = Math.max(0, walletCapSec - usedSec);

  const siteCapSec = Math.max(0, Number(s.siteLimitsSec?.[currentSite] ?? 1800));
  const siteUsedSec = Math.max(0, Number(s.siteUsedSec?.[currentSite] || 0));
  const siteLeftSec = Math.max(0, siteCapSec - siteUsedSec);

  let activeSession = s.activeSession ? { ...s.activeSession } : null;
  let pendingPauseSession = s.pendingPauseSession ? { ...s.pendingPauseSession } : null;

  if (walletLeftSec <= 0 || siteLeftSec <= 0) {
    const reason = walletLeftSec <= 0 ? "wallet_exhausted" : "site_cap_reached";

    if (activeSession && activeSession.site === currentSite) {
      pendingPauseSession = {
        ...activeSession,
        expiredAt: now,
        reason
      };
      activeSession = null;
      await chrome.storage.local.set({ activeSession, pendingPauseSession });
    } else if (
      pendingPauseSession &&
      pendingPauseSession.site === currentSite &&
      pendingPauseSession.reason === "session_end"
    ) {
      pendingPauseSession = { ...pendingPauseSession, reason };
      await chrome.storage.local.set({ pendingPauseSession });
    }

    await redirectToPausePage({
      tabId: focusedTab.id,
      site: currentSite,
      reason,
      returnUrl: focusedTab.url
    });

    const { _focusedTab, _currentSite, _blockedSite, _isAdException, ...cleanState } = s;
    return { ...cleanState, activeSession, pendingPauseSession };
  }

  if (
    pendingPauseSession &&
    pendingPauseSession.reason === "session_end" &&
    pendingPauseSession.site === currentSite
  ) {
    await redirectToPausePage({
      tabId: focusedTab.id,
      site: currentSite,
      reason: "session_end",
      returnUrl: focusedTab.url
    });

    const { _focusedTab, _currentSite, _blockedSite, _isAdException, ...cleanState } = s;
    return cleanState;
  }

  const hasValidSession = Boolean(
    activeSession &&
      activeSession.site === currentSite &&
      Number(activeSession.endsAt || 0) > now &&
      (typeof activeSession.tabId !== "number" || activeSession.tabId === focusedTab.id)
  );

  if (s.mode === "strict" && !hasValidSession) {
    await injectStrictPurposeGate(focusedTab.id, {
      site: currentSite,
      cue: s.cue,
      walletLeftSec,
      siteLeftSec
    });
  } else {
    await injectIdempotentScrollCheck(focusedTab.id, {
      site: currentSite,
      cue: s.cue,
      mode: s.mode
    });
  }

  const { _focusedTab, _currentSite, _blockedSite, _isAdException, ...cleanState } = s;
  return cleanState;
}

async function reconcileState(now = Date.now()) {
  const accounted = await accountElapsedTime(now);
  return await evaluateAndEnforce(now, accounted);
}

async function redirectToPausePage({ tabId, site, reason, returnUrl }) {
  try {
    const tab = await chrome.tabs.get(tabId);
    if (!tab || isExtensionPageUrl(tab.url)) return;
  } catch {
    return;
  }

  const safeReturn = isSafeReturnUrlForSite(returnUrl, site) ? returnUrl : "";
  const pauseUrl =
    chrome.runtime.getURL("pause.html") +
    `?site=${encodeURIComponent(site)}` +
    `&reason=${encodeURIComponent(reason)}` +
    `&tabId=${encodeURIComponent(String(tabId))}` +
    (safeReturn ? `&returnUrl=${encodeURIComponent(safeReturn)}` : "");

  try {
    await chrome.tabs.update(tabId, { url: pauseUrl });
  } catch {}
}


async function injectYouTubeAdHandler(tabId) {
  try {
    await chrome.scripting.executeScript({
      target: { tabId, allFrames: true },
      func: () => {
        if (!document.getElementById("__tovi_yt_ad_style")) {
          const style = document.createElement("style");
          style.id = "__tovi_yt_ad_style";
          style.textContent = `
            ytd-ad-slot-renderer,
            ytd-banner-promo-renderer,
            ytd-statement-banner-renderer,
            ytd-in-feed-ad-layout-renderer,
            ytd-display-ad-renderer,
            ytd-promoted-sparkles-web-renderer,
            ytd-promoted-video-renderer,
            #masthead-ad,
            #player-ads,
            .ytp-ad-overlay-slot,
            .ytp-ad-module {
              display: none !important;
            }
          `;
          (document.head || document.documentElement).append(style);
        }

        const handlePlayerAds = () => {
          const player = document.querySelector("#movie_player, .html5-video-player");
          const video = document.querySelector("video.html5-main-video, video");
          const isAdPlaying = Boolean(
            player &&
            (player.classList.contains("ad-showing") ||
             player.classList.contains("ad-interrupting") ||
             document.querySelector(".ytp-ad-player-overlay, .ytp-ad-player-overlay-instream-info, .ytp-ad-skip-button-modern, .ytp-skip-ad-button"))
          );

          if (isAdPlaying && video) {
            try {
              video.muted = true;
              video.playbackRate = 16;
              if (Number.isFinite(video.duration) && video.duration > 0) {
                video.currentTime = Math.max(video.currentTime, video.duration - 0.1);
              }
            } catch {}

            const skipSelectors = [
              ".ytp-skip-ad-button",
              ".ytp-ad-skip-button-modern",
              ".ytp-ad-skip-button",
              "button[class*=\"skip\" i]"
            ];
            for (const sel of skipSelectors) {
              const btn = document.querySelector(sel);
              if (btn && typeof btn.click === "function") {
                try { btn.click(); } catch {}
              }
            }
          } else if (video && video.dataset.toviMutedAd === "1") {
            video.muted = false;
            video.playbackRate = 1;
            delete video.dataset.toviMutedAd;
          }

          if (isAdPlaying && video) {
            video.dataset.toviMutedAd = "1";
          }
        };

        handlePlayerAds();
        if (!window.__toviYtAdInterval) {
          window.__toviYtAdInterval = setInterval(handlePlayerAds, 400);
        }
      }
    });
  } catch {}
}

async function injectCosmeticCleanup(tabId) {
  try {
    await chrome.scripting.executeScript({
      target: { tabId, allFrames: true },
      func: () => {
        
        const neutralizeAdScripts = () => {
          const scripts = document.querySelectorAll("script[src]");
          for (const sc of scripts) {
            const srcAttr = (sc.getAttribute("src") || "").toLowerCase();
            if (srcAttr.includes("ads.js") || (srcAttr.includes("pagead.js") || srcAttr.includes("pageads.js")) || srcAttr.includes("2o7.net") || srcAttr.includes("112.207.net")) {
              sc.type = "javascript/blocked";
              sc.remove();
            }
          }
        };
        neutralizeAdScripts();

        const hideBaitNodes = () => {
          const selectors = [
            ".adbox.banner_ads.adsbox",
            ".adbox",
            ".banner_ads",
            ".adsbox",
            ".textads",
            ".adsbygoogle",
            ".sponsored-label",
            "[data-ad-slot]",
            "[data-ad-unit]",
            "[data-testid*=\"ad-slot\" i]",
            "[data-testid*=\"advertisement\" i]",
            "[id*=\"google_ads_iframe\" i]",
            "[id*=\"div-gpt-ad\" i]",
            "[class*=\"ad-box\" i]",
            "[class*=\"ad_box\" i]",
            "[id*=\"ad-banner\" i]"
          ];
          for (const sel of selectors) {
            document.querySelectorAll(sel).forEach((el) => {
              el.style.setProperty("display", "none", "important");
              el.style.setProperty("visibility", "hidden", "important");
            });
          }
        };
        hideBaitNodes();
        
        const hideExactTurtlecuteBait = () => {
          const exactNodes = document.querySelectorAll(".adbox.banner_ads.adsbox, .adbox, .banner_ads, .adsbox, .textads");
          for (const el of exactNodes) {
            el.style.setProperty("display", "none", "important");
            el.style.setProperty("visibility", "hidden", "important");
            el.style.setProperty("opacity", "0", "important");
            el.style.setProperty("height", "0px", "important");
            el.style.setProperty("width", "0px", "important");
          }
        };
        hideExactTurtlecuteBait();
            nukeDynamicAdNodes();
        
        const nukeDynamicAdNodes = () => {
          const all = document.querySelectorAll("div, section, aside, ins, iframe, span");
          for (const el of all) {
            if (
              el.id === "__tovi_purpose_gate" ||
              el.id === "__tovi_soft_check" ||
              el.id === "__tovi_yt_ad_style" ||
              el.closest("#__tovi_purpose_gate, #__tovi_soft_check")
            ) {
              continue;
            }
            const cls = typeof el.className === "string" ? el.className.toLowerCase() : "";
            const idAttr = (el.id || "").toLowerCase();
            const dataAttrs = Array.from(el.attributes || [])
              .filter((a) => a.name.startsWith("data-"))
              .map((a) => `${a.name}=${a.value}`.toLowerCase())
              .join(" ");

            const matchesAdToken =
              /\bad[-_]?box\b|\bbanner[_-]?ads\b|\badsbox\b|\btextads\b|\bdynamic[-_]?ad\b|\bad[-_]?slot\b|\bad[-_]?container\b|\bad[-_]?wrapper\b|\bsponsored\b|\badvertisement\b/.test(cls) ||
              /\bdynamic[-_]?ad\b|\bad[-_]?banner\b|\bgoogle_ads_iframe\b|\bdiv-gpt-ad\b/.test(idAttr) ||
              /data-ad|data-google-query-id|advertisement/.test(dataAttrs);

            if (matchesAdToken) {
              el.style.setProperty("display", "none", "important");
              el.style.setProperty("visibility", "hidden", "important");
              el.style.setProperty("opacity", "0", "important");
              el.style.setProperty("width", "0px", "important");
              el.style.setProperty("height", "0px", "important");
              el.style.setProperty("max-height", "0px", "important");
              el.style.setProperty("overflow", "hidden", "important");
              el.setAttribute("aria-hidden", "true");
            }
          }
        };
        nukeDynamicAdNodes();


        if (!document.getElementById("__tovi_cosmetic_style")) {
          const style = document.createElement("style");
          style.id = "__tovi_cosmetic_style";
          style.textContent = `
            [data-ad-slot],
            [data-ad-unit],
            [data-testid*="ad-slot" i],
            [data-testid*="advertisement" i],
            [id*="google_ads_iframe" i],
            [id*="div-gpt-ad" i],
            .adsbygoogle,
            .sponsored-label,
            [class*="ad-box" i],
            [class*="ad_box" i],
            [id*="ad-banner" i] {
              display: none !important;
            }
          `;
          (document.head || document.documentElement).append(style);
        }

        const hideDynamicAds = () => {
          const dynSelectors = [
            "[data-ad]",
            "[data-ads]",
            "[data-ad-client]",
            "[data-ad-slot]",
            "[data-ad-unit]",
            "[data-ad-name]",
            "[data-google-query-id]",
            "[data-testid*=\"ad\" i]",
            "[aria-label*=\"advertisement\" i]",
            "[class*=\"dynamic-ad\" i]",
            "[class*=\"dynamic_ad\" i]",
            "[id*=\"dynamic-ad\" i]",
            "[id*=\"dynamic_ad\" i]",
            ".ad-container",
            ".ad_container",
            ".ad-slot",
            ".ad_slot",
            ".ad-wrapper",
            ".ad_wrapper",
            ".advert",
            ".advertisement",
            ".sponsored"
          ];
          for (const sel of dynSelectors) {
            document.querySelectorAll(sel).forEach((el) => {
              if (el.id === "__tovi_purpose_gate" || el.id === "__tovi_soft_check") return;
              el.style.setProperty("display", "none", "important");
              el.style.setProperty("visibility", "hidden", "important");
            });
          }
        };
        hideDynamicAds();

        const sweepEmptyAdFrames = () => {
          const frames = document.querySelectorAll("iframe");
          for (const frame of frames) {
            const rect = frame.getBoundingClientRect();
            const src = (frame.getAttribute("src") || "").toLowerCase();
            if (
              src.includes("doubleclick") ||
              src.includes("googlesyndication") ||
              (rect.width === 0 && rect.height === 0 && frame.hasAttribute("src"))
            ) {
              frame.style.setProperty("display", "none", "important");
              const parent = frame.parentElement;
              if (
                parent &&
                parent !== document.body &&
                parent !== document.documentElement &&
                parent.children.length === 1 &&
                !parent.textContent.trim()
              ) {
                parent.style.setProperty("display", "none", "important");
              }
            }
          }
        };

        hideDynamicAds();
          sweepEmptyAdFrames();
        if (!window.__toviAdObserver) {
          window.__toviAdObserver = new MutationObserver(() => {
            hideDynamicAds();
            neutralizeAdScripts();
            sweepEmptyAdFrames();
          });
          window.__toviAdObserver.observe(document.documentElement, {
            childList: true,
            subtree: true
          });
        }
      }
    });
  } catch {}
}

async function injectStrictPurposeGate(tabId, payload) {
  try {
    await chrome.scripting.executeScript({
      target: { tabId, allFrames: true },
      func: (data) => {
        const existing = document.getElementById("__tovi_purpose_gate");
        if (existing && existing.dataset.site === data.site) return;
        existing?.remove();

        const wrap = document.createElement("div");
        wrap.id = "__tovi_purpose_gate";
        wrap.dataset.site = data.site;
        Object.assign(wrap.style, {
          position: "fixed",
          inset: "0",
          zIndex: "2147483647",
          background: "rgba(23, 33, 27, 0.94)",
          display: "grid",
          placeItems: "center",
          padding: "20px",
          fontFamily: "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif",
          color: "#F2F6F1"
        });

        const card = document.createElement("div");
        Object.assign(card.style, {
          width: "min(440px, 100%)",
          padding: "28px",
          borderRadius: "22px",
          background: "#1D2A22",
          border: "1px solid rgba(195, 212, 197, 0.2)",
          boxShadow: "0 24px 64px rgba(0, 0, 0, 0.45)"
        });

        const tag = document.createElement("div");
        tag.textContent = "STRICT MODE · PURPOSEFUL SESSION";
        Object.assign(tag.style, {
          display: "inline-block",
          fontFamily: "ui-monospace, SFMono-Regular, Menlo, monospace",
          fontSize: "10px",
          letterSpacing: "0.09em",
          color: "#F6A45A",
          background: "rgba(240, 146, 63, 0.15)",
          border: "1px solid rgba(240, 146, 63, 0.34)",
          padding: "4px 10px",
          borderRadius: "999px",
          marginBottom: "14px"
        });

        const h = document.createElement("h2");
        h.textContent = `What brings you to ${data.site}?`;
        Object.assign(h.style, {
          margin: "0 0 8px",
          fontSize: "24px",
          lineHeight: "1.2",
          letterSpacing: "-0.03em"
        });

        const p = document.createElement("p");
        p.textContent = data.cue;
        Object.assign(p.style, {
          margin: "0 0 14px",
          fontSize: "13px",
          lineHeight: "1.55",
          color: "#C5D6C7"
        });

        const maxMin = Math.floor(Math.min(data.walletLeftSec, data.siteLeftSec) / 60);
        const allowedPresets = [5, 10, 15, 25].filter((m) => m <= maxMin);

        const input = document.createElement("input");
        input.type = "text";
        input.placeholder = "State your specific purpose (e.g., watch lecture clip)";
        Object.assign(input.style, {
          width: "100%",
          boxSizing: "border-box",
          padding: "11px 12px",
          borderRadius: "10px",
          border: "1px solid rgba(195, 212, 197, 0.2)",
          background: "#17211B",
          color: "#F2F6F1",
          fontSize: "13px",
          marginBottom: "10px"
        });

        const select = document.createElement("select");
        Object.assign(select.style, {
          width: "100%",
          boxSizing: "border-box",
          padding: "11px 12px",
          borderRadius: "10px",
          border: "1px solid rgba(195, 212, 197, 0.2)",
          background: "#17211B",
          color: "#F2F6F1",
          fontSize: "13px",
          marginBottom: "14px"
        });

        for (const m of allowedPresets) {
          const opt = document.createElement("option");
          opt.value = String(m);
          opt.textContent = `${m} minutes`;
          select.appendChild(opt);
        }

        const startBtn = document.createElement("button");
        startBtn.type = "button";
        startBtn.disabled = allowedPresets.length === 0;
        startBtn.textContent =
          allowedPresets.length > 0 ? "Start session" : "No allowance remaining";
        Object.assign(startBtn.style, {
          width: "100%",
          padding: "12px",
          borderRadius: "11px",
          border: "0",
          background: allowedPresets.length > 0 ? "#526B59" : "#24342B",
          color: "#F2F6F1",
          fontWeight: "700",
          fontSize: "13px",
          cursor: allowedPresets.length > 0 ? "pointer" : "not-allowed",
          marginBottom: "8px"
        });

        startBtn.addEventListener("click", () => {
          if (startBtn.disabled) return;
          startBtn.disabled = true;
          chrome.runtime.sendMessage(
            {
              type: "start-session",
              site: data.site,
              purpose: input.value.trim() || "Intentional visit",
              minutes: Number(select.value),
              returnUrl: location.href
            },
            (res) => {
              if (res?.ok) {
                wrap.remove();
              } else {
                startBtn.disabled = false;
              }
            }
          );
        });

        const leaveBtn = document.createElement("button");
        leaveBtn.type = "button";
        leaveBtn.textContent = "Step back to TOVI Home";
        Object.assign(leaveBtn.style, {
          width: "100%",
          padding: "11px",
          borderRadius: "11px",
          border: "1px solid rgba(195, 212, 197, 0.2)",
          background: "transparent",
          color: "#F2F6F1",
          fontWeight: "600",
          fontSize: "13px",
          cursor: "pointer"
        });
        leaveBtn.addEventListener("click", () => {
          leaveBtn.disabled = true;
          location.href = chrome.runtime.getURL("newtab.html");
        });

        card.append(tag, h, p, input);
        if (allowedPresets.length > 0) card.append(select);
        card.append(startBtn, leaveBtn);
        wrap.append(card);
        document.documentElement.append(wrap);
      },
      args: [payload]
    });
  } catch {}
}

async function injectIdempotentScrollCheck(tabId, payload) {
  try {
    await chrome.scripting.executeScript({
      target: { tabId, allFrames: true },
      func: (data) => {
        if (window.__toviScrollSite === data.site) return;
        window.__toviScrollSite = data.site;
        let accum = 0;
        let lastY = window.scrollY;
        let lastPromptAt = 0;
        const threshold = data.mode === "strict" ? 2400 : data.mode === "balanced" ? 4200 : 6800;

        window.addEventListener(
          "scroll",
          () => {
            const dy = Math.abs(window.scrollY - lastY);
            lastY = window.scrollY;
            accum += dy;
            const now = Date.now();
            if (accum >= threshold && now - lastPromptAt > 60000) {
              accum = 0;
              lastPromptAt = now;
              chrome.runtime.sendMessage({ type: "request-soft-pause", site: data.site });
            }
          },
          { passive: true }
        );
      },
      args: [payload]
    });
  } catch {}
}

async function renderSoftScrollOverlay(tabId, payload) {
  try {
    await chrome.scripting.executeScript({
      target: { tabId, allFrames: true },
      func: (data) => {
        if (document.getElementById("__tovi_soft_check")) return;

        const wrap = document.createElement("div");
        wrap.id = "__tovi_soft_check";
        Object.assign(wrap.style, {
          position: "fixed",
          inset: "0",
          zIndex: "2147483647",
          background: "rgba(23, 33, 27, 0.9)",
          display: "grid",
          placeItems: "center",
          padding: "20px",
          fontFamily: "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, sans-serif",
          color: "#F2F6F1"
        });

        const card = document.createElement("div");
        Object.assign(card.style, {
          width: "min(420px, 100%)",
          padding: "26px",
          borderRadius: "22px",
          background: "#1D2A22",
          border: "1px solid rgba(195, 212, 197, 0.2)",
          boxShadow: "0 24px 64px rgba(0, 0, 0, 0.45)"
        });

        const tag = document.createElement("div");
        tag.textContent = "SOFT PAUSE · SCROLL CHECK-IN";
        Object.assign(tag.style, {
          display: "inline-block",
          fontFamily: "ui-monospace, SFMono-Regular, Menlo, monospace",
          fontSize: "10px",
          letterSpacing: "0.09em",
          color: "#F6A45A",
          background: "rgba(240, 146, 63, 0.15)",
          border: "1px solid rgba(240, 146, 63, 0.34)",
          padding: "4px 10px",
          borderRadius: "999px",
          marginBottom: "12px"
        });

        const h = document.createElement("h2");
        h.textContent = `A deliberate pause on ${data.site}`;
        Object.assign(h.style, {
          margin: "0 0 8px",
          fontSize: "22px",
          lineHeight: "1.2",
          letterSpacing: "-0.03em"
        });

        const p = document.createElement("p");
        p.textContent = data.cue;
        Object.assign(p.style, {
          margin: "0 0 18px",
          fontSize: "13px",
          lineHeight: "1.55",
          color: "#C5D6C7"
        });

        const keepBtn = document.createElement("button");
        keepBtn.type = "button";
        keepBtn.textContent = "Continue intentionally";
        Object.assign(keepBtn.style, {
          width: "100%",
          padding: "11px 14px",
          borderRadius: "11px",
          border: "0",
          background: "#526B59",
          color: "#F2F6F1",
          fontWeight: "700",
          fontSize: "13px",
          cursor: "pointer",
          marginBottom: "8px"
        });
        keepBtn.addEventListener("click", () => {
          keepBtn.disabled = true;
          chrome.runtime.sendMessage(
            { type: "log-checkpoint", site: data.site, decision: "continued_intentionally" },
            () => wrap.remove()
          );
        });

        const stopBtn = document.createElement("button");
        stopBtn.type = "button";
        stopBtn.textContent = "Step back to TOVI Home";
        Object.assign(stopBtn.style, {
          width: "100%",
          padding: "11px 14px",
          borderRadius: "11px",
          border: "1px solid rgba(195, 212, 197, 0.2)",
          background: "transparent",
          color: "#F2F6F1",
          fontWeight: "600",
          fontSize: "13px",
          cursor: "pointer"
        });
        stopBtn.addEventListener("click", () => {
          stopBtn.disabled = true;
          chrome.runtime.sendMessage(
            { type: "log-checkpoint", site: data.site, decision: "stepped_away" },
            () => {
              location.href = chrome.runtime.getURL("newtab.html");
            }
          );
        });

        card.append(tag, h, p, keepBtn, stopBtn);
        wrap.append(card);
        document.documentElement.append(wrap);
      },
      args: [payload]
    });
  } catch {}
}

async function opStartSession(msg, sender, now) {
  const s = await reconcileState(now);

  if (s.activeSession && Number(s.activeSession.endsAt || 0) > now) {
    return {
      ok: false,
      code: "SESSION_ALREADY_ACTIVE",
      error: `A session for ${s.activeSession.site} is already running. End it before starting another.`
    };
  }

  const site = canonicalSite(msg?.site || sender?.tab?.url || "", s.sites);
  if (!site) {
    return { ok: false, code: "INVALID_SITE", error: "Site is not in your tracked list." };
  }

  if (s.shieldEnabled && (s.blockedSites || []).includes(site)) {
    return { ok: false, code: "SITE_BLOCKED", error: `${site} is currently set to hard block.` };
  }

  const walletLeftSec = Math.max(0, Number(s.dailyAllowanceSec || 7200) - Number(s.usedSec || 0));
  const siteCapSec = Math.max(0, Number(s.siteLimitsSec?.[site] ?? 1800));
  const siteLeftSec = Math.max(0, siteCapSec - Number(s.siteUsedSec?.[site] || 0));
  const maxMin = Math.floor(Math.min(walletLeftSec, siteLeftSec) / 60);

  if (maxMin < 1) {
    return {
      ok: false,
      code: "NO_ALLOWANCE",
      error: "No allowance remaining for this site or your daily wallet."
    };
  }

  const requestedMin = Math.max(1, Math.min(180, Number(msg?.minutes || 15)));
  const grantedMin = Math.min(requestedMin, maxMin);

  const senderTabId = typeof sender?.tab?.id === "number" ? sender.tab.id : null;
  const returnUrl = isSafeReturnUrlForSite(msg?.returnUrl, site)
    ? msg.returnUrl
    : sender?.tab?.url && isSafeReturnUrlForSite(sender.tab.url, site)
      ? sender.tab.url
      : `https://${site}`;

  const session = {
    id: `sess_${now}_${Math.random().toString(36).slice(2, 7)}`,
    site,
    purpose: String(msg?.purpose || "Intentional visit").trim().slice(0, 140) || "Intentional visit",
    startedAt: now,
    endsAt: now + grantedMin * 60000,
    tabId: senderTabId,
    returnUrl,
    extensions: 0,
    crossedMidnight: false
  };

  await chrome.storage.local.set({
    activeSession: session,
    pendingPauseSession: null,
    lastReconciledAt: now
  });

  return { ok: true, session, grantedMinutes: grantedMin };
}

async function opExtendSession(msg, sender, now) {
  const s = await reconcileState(now);
  const mode = s.mode || "balanced";

  if (mode === "strict") {
    return { ok: false, code: "STRICT_MODE_DENIED", error: "Strict mode does not allow extensions." };
  }

  const candidate =
    s.pendingPauseSession && s.pendingPauseSession.reason === "session_end"
      ? { ...s.pendingPauseSession }
      : s.activeSession && Number(s.activeSession.endsAt || 0) > now
        ? { ...s.activeSession }
        : null;

  if (!candidate) {
    return { ok: false, code: "NO_ELIGIBLE_SESSION", error: "No active or expired session to extend." };
  }

  if (candidate.reason && candidate.reason !== "session_end") {
    return { ok: false, code: "ALLOWANCE_EXHAUSTED", error: "Allowance limit reached; extension denied." };
  }

  const requestedSite = canonicalSite(msg?.site || "", s.sites);
  if (requestedSite && requestedSite !== candidate.site) {
    return { ok: false, code: "SITE_MISMATCH", error: "Requested site does not match the session." };
  }

  const senderTabId = typeof sender?.tab?.id === "number" ? sender.tab.id : null;
  const paramTabId =
    typeof msg?.tabId === "number" && Number.isInteger(msg.tabId) && msg.tabId >= 0 ? msg.tabId : null;
  const effectiveTabId = senderTabId !== null ? senderTabId : paramTabId;

  if (
    typeof candidate.tabId === "number" &&
    effectiveTabId !== null &&
    effectiveTabId !== candidate.tabId
  ) {
    return { ok: false, code: "TAB_MISMATCH", error: "Tab does not match the paused session." };
  }

  const extensionsUsed = Number(candidate.extensions || 0);
  if (mode === "balanced" && extensionsUsed >= 1) {
    return {
      ok: false,
      code: "EXTENSION_LIMIT",
      error: "Balanced mode allows one extension per session."
    };
  }

  const walletLeftSec = Math.max(0, Number(s.dailyAllowanceSec || 7200) - Number(s.usedSec || 0));
  const siteCapSec = Math.max(0, Number(s.siteLimitsSec?.[candidate.site] ?? 1800));
  const siteLeftSec = Math.max(0, siteCapSec - Number(s.siteUsedSec?.[candidate.site] || 0));
  const maxExtMin = Math.floor(Math.min(walletLeftSec, siteLeftSec) / 60);

  if (maxExtMin < 1) {
    return {
      ok: false,
      code: "INSUFFICIENT_WALLET",
      error: "Not enough time remaining in wallet or site limit to extend."
    };
  }

  const requestedExtMin = Math.max(1, Math.min(MAX_EXTENSION_MIN, Number(msg?.minutes || DEFAULT_EXTENSION_MIN)));
  const grantedExtMin = Math.min(requestedExtMin, maxExtMin);

  const safeReturnUrl = isSafeReturnUrlForSite(msg?.returnUrl, candidate.site)
    ? msg.returnUrl
    : isSafeReturnUrlForSite(candidate.returnUrl, candidate.site)
      ? candidate.returnUrl
      : `https://${candidate.site}`;

  const resumedSession = {
    id: candidate.id,
    site: candidate.site,
    purpose: candidate.purpose || "Extended purposeful session",
    startedAt: candidate.startedAt || now,
    endsAt: now + grantedExtMin * 60000,
    tabId: typeof candidate.tabId === "number" ? candidate.tabId : effectiveTabId,
    returnUrl: safeReturnUrl,
    extensions: extensionsUsed + 1,
    crossedMidnight: Boolean(candidate.crossedMidnight)
  };

  await chrome.storage.local.set({
    activeSession: resumedSession,
    pendingPauseSession: null,
    lastReconciledAt: now
  });

  return {
    ok: true,
    session: resumedSession,
    grantedMinutes: grantedExtMin,
    returnUrl: safeReturnUrl
  };
}

async function opEndSession(msg, sender, now) {
  const s = await reconcileState(now);
  let ledger = [...(s.ledger || [])];

  const pauseReason = String(msg?.reason || "");
  const isAllowancePause = pauseReason === "wallet_exhausted" || pauseReason === "site_cap_reached";
  const requestedSite = canonicalSite(msg?.site || "", s.sites);

  let activeSession = s.activeSession ? { ...s.activeSession } : null;
  let pendingPauseSession = s.pendingPauseSession ? { ...s.pendingPauseSession } : null;

  const pendingMatchesSite =
    Boolean(pendingPauseSession) &&
    (!requestedSite || pendingPauseSession.site === requestedSite);

  const activeMatchesSite =
    Boolean(activeSession) &&
    (!requestedSite || activeSession.site === requestedSite);

  if (pendingMatchesSite) {
    const endedAt = Math.min(now, Number(pendingPauseSession.expiredAt || pendingPauseSession.endsAt || now));
    const startedAt = Number(pendingPauseSession.startedAt || endedAt);
    const durationSec = Math.max(0, Math.floor((endedAt - startedAt) / 1000));

    if (!isAllowancePause) {
      const outcome =
        pauseReason === "session_end" ||
        msg?.outcome === "session_completed" ||
        now >= Number(pendingPauseSession.endsAt || 0)
          ? "session_completed"
          : "ended_early";

      ledger = appendLedgerUnique(ledger, {
        id: pendingPauseSession.id,
        dayKey: localDayKey(startedAt),
        site: pendingPauseSession.site,
        purpose: pendingPauseSession.purpose || "Purposeful session",
        startedAt,
        endedAt,
        durationSec,
        outcome,
        mode: s.mode,
        crossedMidnight: Boolean(pendingPauseSession.crossedMidnight)
      });
    }
    pendingPauseSession = null;
  }

  if (activeMatchesSite) {
    const endedAt = Math.min(now, Number(activeSession.endsAt || now));
    const startedAt = Number(activeSession.startedAt || endedAt);
    const durationSec = Math.max(0, Math.floor((endedAt - startedAt) / 1000));

    if (!isAllowancePause) {
      const outcome =
        msg?.outcome === "session_completed" || now >= Number(activeSession.endsAt || 0)
          ? "session_completed"
          : "ended_early";

      ledger = appendLedgerUnique(ledger, {
        id: activeSession.id,
        dayKey: localDayKey(startedAt),
        site: activeSession.site,
        purpose: activeSession.purpose || "Purposeful session",
        startedAt,
        endedAt,
        durationSec,
        outcome,
        mode: s.mode,
        crossedMidnight: Boolean(activeSession.crossedMidnight)
      });
    }
    activeSession = null;
  }

  await chrome.storage.local.set({
    activeSession,
    pendingPauseSession,
    ledger,
    lastReconciledAt: now
  });

  return { ok: true };
}

async function opSaveSettings(msg, now) {
  const accounted = await accountElapsedTime(now);
  const data = msg?.data || {};

  const patch = {
    lastReconciledAt: now,
    usedSec: accounted.usedSec
  };

  if (data.dailyAllowanceSec !== undefined) {
    const sec = data.dailyAllowanceSec;
    if (
      !Number.isSafeInteger(sec) ||
      sec < MIN_ALLOWANCE_SEC ||
      sec > MAX_ALLOWANCE_SEC
    ) {
      return {
        ok: false,
        error: "Daily allowance must be between 5 and 720 whole minutes."
      };
    }
    patch.dailyAllowanceSec = sec;
  }

  if (data.mode !== undefined) {
    if (typeof data.mode !== "string" || !VALID_MODES.has(data.mode)) {
      return { ok: false, error: "Invalid focus mode." };
    }
    patch.mode = data.mode;
  }

  let nextSites = accounted.sites;
  if (data.sites !== undefined) {
    if (!Array.isArray(data.sites)) {
      return { ok: false, error: "Tracked sites must be a list of domains." };
    }
    const cleaned = [];
    const seen = new Set();
    for (const item of data.sites) {
      const check = strictCanonicalDomain(item);
      if (!check.ok) {
        return { ok: false, error: check.error };
      }
      if (!seen.has(check.domain)) {
        seen.add(check.domain);
        cleaned.push(check.domain);
      }
    }
    nextSites = cleaned;
    patch.sites = cleaned;

    const prunedLimits = {};
    for (const site of cleaned) {
      const existing = accounted.siteLimitsSec?.[site];
      prunedLimits[site] =
        typeof existing === "number" && Number.isFinite(existing) ? existing : 1800;
    }
    patch.siteLimitsSec = prunedLimits;
  }

  let nextBlockedSites = accounted.blockedSites || [];
  if (data.blockedSites !== undefined) {
    if (!Array.isArray(data.blockedSites)) {
      return { ok: false, error: "Blocked sites must be a list of domains." };
    }
    const cleanedBlocked = [];
    const seenBlocked = new Set();
    for (const item of data.blockedSites) {
      const check = strictCanonicalDomain(item);
      if (!check.ok) {
        return { ok: false, error: check.error };
      }
      if (!seenBlocked.has(check.domain)) {
        seenBlocked.add(check.domain);
        cleanedBlocked.push(check.domain);
      }
    }
    nextBlockedSites = cleanedBlocked;
    patch.blockedSites = cleanedBlocked;
  }

  let nextAdBlockExceptions = accounted.adBlockExceptions || [];
  if (data.adBlockExceptions !== undefined) {
    if (!Array.isArray(data.adBlockExceptions)) {
      return { ok: false, error: "Ad-block exceptions must be a list of domains." };
    }
    const cleanedExceptions = [];
    const seenExceptions = new Set();
    for (const item of data.adBlockExceptions) {
      const check = strictCanonicalDomain(item);
      if (!check.ok) {
        return { ok: false, error: check.error };
      }
      if (!seenExceptions.has(check.domain)) {
        seenExceptions.add(check.domain);
        cleanedExceptions.push(check.domain);
      }
    }
    nextAdBlockExceptions = cleanedExceptions;
    patch.adBlockExceptions = cleanedExceptions;
  }

  let nextShieldEnabled = accounted.shieldEnabled;
  if (data.shieldEnabled !== undefined) {
    if (typeof data.shieldEnabled !== "boolean") {
      return { ok: false, error: "Shield toggle must be true or false." };
    }
    nextShieldEnabled = data.shieldEnabled;
    patch.shieldEnabled = data.shieldEnabled;
  }

  if (data.cosmeticCleanup !== undefined) {
    if (typeof data.cosmeticCleanup !== "boolean") {
      return { ok: false, error: "Cosmetic cleanup setting must be true or false." };
    }
    patch.cosmeticCleanup = data.cosmeticCleanup;
  }

  if (data.siteLimitsSec !== undefined) {
    if (
      !data.siteLimitsSec ||
      typeof data.siteLimitsSec !== "object" ||
      Array.isArray(data.siteLimitsSec)
    ) {
      return { ok: false, error: "Invalid site limits map." };
    }

    const allowedSet = new Set(nextSites);
    const baseLimits = { ...(patch.siteLimitsSec || accounted.siteLimitsSec || {}) };
    const updatedLimits = {};

    for (const [rawDomain, rawSec] of Object.entries(data.siteLimitsSec)) {
      const check = strictCanonicalDomain(rawDomain);
      if (!check.ok) {
        return { ok: false, error: check.error };
      }
      if (!allowedSet.has(check.domain)) {
        return {
          ok: false,
          error: `Site limit supplied for an untracked domain: ${check.domain}`
        };
      }
      if (!Number.isSafeInteger(rawSec) || rawSec < 60 || rawSec > MAX_ALLOWANCE_SEC) {
        return {
          ok: false,
          error: `Site limit for ${check.domain} must be between 1 and 720 whole minutes.`
        };
      }
      updatedLimits[check.domain] = rawSec;
    }

    const finalLimits = {};
    for (const site of nextSites) {
      finalLimits[site] =
        updatedLimits[site] ??
        (typeof baseLimits[site] === "number" && Number.isFinite(baseLimits[site])
          ? baseLimits[site]
          : 1800);
    }
    patch.siteLimitsSec = finalLimits;
  }

  if (data.cue !== undefined) {
    if (typeof data.cue !== "string") {
      return { ok: false, error: "Personal return cue must be text." };
    }
    const cue = data.cue.trim();
    if (!cue) {
      return { ok: false, error: "Personal return cue cannot be empty." };
    }
    if (cue.length > MAX_CUE_LENGTH) {
      return {
        ok: false,
        error: `Your return cue must be ${MAX_CUE_LENGTH} characters or fewer.`
      };
    }
    patch.cue = cue;
  }

  await chrome.storage.local.set(patch);
  await syncShieldAndBlockedRules(nextShieldEnabled, nextBlockedSites, nextAdBlockExceptions);

  const nextState = { ...accounted, ...patch };
  const enforcedState = await evaluateAndEnforce(now, nextState);
  return { ok: true, state: enforcedState };
}

chrome.runtime.onInstalled.addListener(() => {
  enqueue(async () => {
    const now = Date.now();
    const s = await readStoredState();
    await chrome.storage.local.set({
      ...s,
      lastReconciledAt: now,
      remainderMs: 0
    });
    await syncShieldAndBlockedRules(s.shieldEnabled, s.blockedSites, s.adBlockExceptions);
    chrome.alarms.create("tovi-reconcile", { periodInMinutes: 1 });
  }).catch(() => {});
});

chrome.runtime.onStartup.addListener(() => {
  enqueue(async () => {
    const s = await reconcileState(Date.now());
    await syncShieldAndBlockedRules(s.shieldEnabled, s.blockedSites, s.adBlockExceptions);
    chrome.alarms.create("tovi-reconcile", { periodInMinutes: 1 });
  }).catch(() => {});
});

chrome.alarms.onAlarm.addListener((alarm) => {
  if (alarm.name === "tovi-reconcile") {
    enqueue(() => reconcileState(Date.now())).catch(() => {});
  }
});

chrome.tabs.onActivated.addListener(() => {
  enqueue(() => reconcileState(Date.now())).catch(() => {});
});

chrome.tabs.onUpdated.addListener((_tabId, changeInfo, tab) => {
  if (changeInfo.status === "complete" && tab?.active) {
    enqueue(() => reconcileState(Date.now())).catch(() => {});
  }
});

chrome.windows.onFocusChanged.addListener((windowId) => {
  enqueue(async () => {
    await accountElapsedTime(Date.now());
    const focused = windowId !== chrome.windows.WINDOW_ID_NONE;
    await chrome.storage.local.set({ browserFocused: focused });
    await evaluateAndEnforce(Date.now());
  }).catch(() => {});
});

chrome.runtime.onMessage.addListener((msg, sender, sendResponse) => {
  if (msg?.type === "save") {
    enqueue(async () => {
      const result = await opSaveSettings(msg, Date.now());
      sendResponse(result);
    }).catch((err) => {
      sendResponse({
        ok: false,
        error: err?.message || "Could not save settings."
      });
    });
    return true;
  }

  enqueue(async () => {
    const now = Date.now();
    switch (msg?.type) {
      case "get-state":
        sendResponse(await reconcileState(now));
        break;
      case "start-session":
        sendResponse(await opStartSession(msg, sender, now));
        break;
      case "extend-session":
        sendResponse(await opExtendSession(msg, sender, now));
        break;
      case "end-session":
        sendResponse(await opEndSession(msg, sender, now));
        break;
      case "request-soft-pause": {
        const s = await reconcileState(now);
        const tabId = sender?.tab?.id;
        const site = canonicalSite(msg?.site || sender?.tab?.url || "", s.sites);
        if (typeof tabId === "number" && site) {
          await renderSoftScrollOverlay(tabId, { site, cue: s.cue });
        }
        sendResponse({ ok: true });
        break;
      }
      case "log-checkpoint": {
        const s = await reconcileState(now);
        const site = canonicalSite(msg?.site || sender?.tab?.url || "", s.sites) || "tracked site";
        const ledger = appendLedgerUnique(s.ledger || [], {
          id: `chk_${now}_${Math.random().toString(36).slice(2, 6)}`,
          dayKey: s.dayKey,
          site,
          purpose: "Soft pause check-in",
          startedAt: now,
          endedAt: now,
          durationSec: 0,
          outcome: String(msg?.decision || "checked_in"),
          mode: s.mode,
          crossedMidnight: false
        });
        await chrome.storage.local.set({ ledger, lastReconciledAt: now });
        sendResponse({ ok: true });
        break;
      }
      default:
        sendResponse({ ok: false, error: "Unknown message type." });
    }
  }).catch((err) => {
    sendResponse({ ok: false, error: err?.message || "State engine error." });
  });

  return true;
});
