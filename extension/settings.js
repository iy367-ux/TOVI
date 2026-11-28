const MIN_ALLOWANCE_MIN = 5;
const MAX_ALLOWANCE_MIN = 720;
const MAX_CUE_LENGTH = 160;
const DOMAIN_LABEL_RE = /^[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?$/;

let initialLoaded = false;
let saving = false;
let statusTimerId = null;
let statusSeq = 0;

function setSaveButtonState() {
  const btn = document.getElementById("save-btn");
  if (!btn) return;
  btn.disabled = !initialLoaded || saving;
}

function setStatus(text, isError = false) {
  const el = document.getElementById("save-msg");
  if (!el) return;

  if (statusTimerId !== null) {
    clearTimeout(statusTimerId);
    statusTimerId = null;
  }

  const currentSeq = ++statusSeq;
  el.textContent = text;
  el.style.color = isError ? "#F6A45A" : "#C5D6C7";

  if (text) {
    statusTimerId = setTimeout(() => {
      if (currentSeq === statusSeq) {
        el.textContent = "";
      }
    }, 3200);
  }
}

function parseAllowanceMinutes(rawValue) {
  const trimmed = String(rawValue ?? "").trim();
  if (!trimmed) {
    return {
      ok: false,
      error: `Enter a daily allowance between ${MIN_ALLOWANCE_MIN} and ${MAX_ALLOWANCE_MIN} minutes.`
    };
  }
  if (!/^\d+$/.test(trimmed)) {
    return { ok: false, error: "Daily allowance must be a whole number of minutes." };
  }
  const minutes = Number(trimmed);
  if (!Number.isSafeInteger(minutes) || minutes < MIN_ALLOWANCE_MIN || minutes > MAX_ALLOWANCE_MIN) {
    return {
      ok: false,
      error: `Daily allowance must be between ${MIN_ALLOWANCE_MIN} and ${MAX_ALLOWANCE_MIN} minutes.`
    };
  }
  return { ok: true, minutes };
}

function normalizeAndValidateDomain(rawEntry) {
  const token = String(rawEntry ?? "").trim().toLowerCase();
  if (!token) return { ok: true, domain: null };

  if (/\s/.test(token) || /[/?#:@]/.test(token)) {
    return {
      ok: false,
      error: `Invalid domain "${token}". Enter bare hostnames like youtube.com or instagram.com.`
    };
  }

  const host = token.startsWith("www.") ? token.slice(4) : token;
  const parts = host.split(".");
  if (parts.length < 2) {
    return {
      ok: false,
      error: `Invalid domain "${token}". Include a top-level domain like example.com.`
    };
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

function parseTrackedDomains(rawInput) {
  const rawList = String(rawInput ?? "").split(",");
  const unique = [];
  const seen = new Set();

  for (const item of rawList) {
    const res = normalizeAndValidateDomain(item);
    if (!res.ok) {
      return { ok: false, error: res.error };
    }
    if (res.domain && !seen.has(res.domain)) {
      seen.add(res.domain);
      unique.push(res.domain);
    }
  }

  return { ok: true, sites: unique };
}

function populateFormFromState(s) {
  const allowanceSec = Number(s.dailyAllowanceSec);
  const mins = Number.isFinite(allowanceSec) && allowanceSec > 0 ? Math.round(allowanceSec / 60) : 120;
  document.getElementById("allowance-input").value = String(mins);
  document.getElementById("mode-select").value = ["gentle", "balanced", "strict"].includes(s.mode)
    ? s.mode
    : "balanced";
  document.getElementById("sites-input").value = Array.isArray(s.sites) ? s.sites.join(", ") : "";
  document.getElementById("blocked-sites-input").value = Array.isArray(s.blockedSites)
    ? s.blockedSites.join(", ")
    : "";
  document.getElementById("exceptions-input").value = Array.isArray(s.adBlockExceptions)
    ? s.adBlockExceptions.join(", ")
    : "";
  document.getElementById("shield-enabled-input").checked = s.shieldEnabled !== false;
  document.getElementById("cosmetic-cleanup-input").checked = s.cosmeticCleanup !== false;
  document.getElementById("cue-input").value = typeof s.cue === "string" ? s.cue : "";
}

async function loadSettings() {
  initialLoaded = false;
  setSaveButtonState();

  try {
    const s = await chrome.runtime.sendMessage({ type: "get-state" });
    if (!s || s.error) {
      setStatus(s?.error || "Could not load saved preferences.", true);
      return;
    }
    populateFormFromState(s);
    initialLoaded = true;
    setStatus("");
  } catch (err) {
    setStatus(err?.message || "Failed to communicate with TOVI background service.", true);
  } finally {
    setSaveButtonState();
  }
}

document.getElementById("save-btn").addEventListener("click", async () => {
  if (!initialLoaded || saving) return;

  const allowanceCheck = parseAllowanceMinutes(document.getElementById("allowance-input").value);
  if (!allowanceCheck.ok) {
    setStatus(allowanceCheck.error, true);
    return;
  }

  const mode = document.getElementById("mode-select").value;
  if (!["gentle", "balanced", "strict"].includes(mode)) {
    setStatus("Select a valid focus mode.", true);
    return;
  }

  const domainsCheck = parseTrackedDomains(document.getElementById("sites-input").value);
  if (!domainsCheck.ok) {
    setStatus(domainsCheck.error, true);
    return;
  }

  const blockedCheck = parseTrackedDomains(document.getElementById("blocked-sites-input").value);
  if (!blockedCheck.ok) {
    setStatus(blockedCheck.error, true);
    return;
  }

  const exceptionsCheck = parseTrackedDomains(document.getElementById("exceptions-input").value);
  if (!exceptionsCheck.ok) {
    setStatus(exceptionsCheck.error, true);
    return;
  }

  const shieldEnabled = document.getElementById("shield-enabled-input").checked;
  const cosmeticCleanup = document.getElementById("cosmetic-cleanup-input").checked;

  const cue = document.getElementById("cue-input").value.trim();
  if (!cue) {
    setStatus("Personal return cue cannot be empty.", true);
    return;
  }
  if (cue.length > MAX_CUE_LENGTH) {
    setStatus(`Your return cue must be ${MAX_CUE_LENGTH} characters or fewer.`, true);
    return;
  }

  saving = true;
  setSaveButtonState();

  try {
    const res = await chrome.runtime.sendMessage({
      type: "save",
      data: {
        dailyAllowanceSec: allowanceCheck.minutes * 60,
        mode,
        sites: domainsCheck.sites,
        blockedSites: blockedCheck.sites,
        adBlockExceptions: exceptionsCheck.sites,
        shieldEnabled,
        cosmeticCleanup,
        cue
      }
    });

    if (!res || !res.ok) {
      setStatus(res?.error || "Could not save preferences.", true);
      return;
    }

    if (res.state) {
      populateFormFromState(res.state);
    }
    setStatus("Preferences saved", false);
  } catch (err) {
    setStatus(err?.message || "Error saving preferences.", true);
  } finally {
    saving = false;
    setSaveButtonState();
  }
});

loadSettings();
