const params = new URLSearchParams(location.search);
const siteParam = (params.get("site") || "").trim().toLowerCase();
const reasonParam = (params.get("reason") || "allowance").trim();
const rawTabId = Number(params.get("tabId"));
const tabIdParam = Number.isInteger(rawTabId) && rawTabId >= 0 ? rawTabId : null;
const returnUrlParam = params.get("returnUrl") || "";

let busy = false;

function setBusy(isBusy) {
  busy = isBusy;
  document.querySelectorAll("button").forEach((btn) => {
    btn.disabled = isBusy;
  });
}

function capitalise(str) {
  return str ? str.charAt(0).toUpperCase() + str.slice(1) : "";
}

function showFeedback(text) {
  let el = document.getElementById("pause-feedback");
  if (!el) {
    el = document.createElement("p");
    el.id = "pause-feedback";
    el.style.cssText = "margin: 12px 0 0; font-size: 12px; color: #F6A45A;";
    document.querySelector(".pause-card")?.appendChild(el);
  }
  el.textContent = text;
}

async function renderPause() {
  const s = await chrome.runtime.sendMessage({ type: "get-state" });
  if (!s) return;

  const pending = s.pendingPauseSession || null;
  const active = s.activeSession || null;
  const sessionRef =
    pending && (!siteParam || pending.site === siteParam)
      ? pending
      : active && (!siteParam || active.site === siteParam)
        ? active
        : null;

  const site = sessionRef?.site || siteParam || "tracked site";
  const reason = sessionRef?.reason || reasonParam;
  const mode = s.mode || "balanced";

  const walletLeftSec = Math.max(0, Number(s.dailyAllowanceSec || 7200) - Number(s.usedSec || 0));
  const siteCapSec = Math.max(0, Number(s.siteLimitsSec?.[site] ?? 1800));
  const siteLeftSec = Math.max(0, siteCapSec - Number(s.siteUsedSec?.[site] || 0));
  const maxExtMin = Math.floor(Math.min(walletLeftSec, siteLeftSec) / 60);

  const isBlockedSite = reason === "blocked_site";
  const isSessionEnd = reason === "session_end";
  const isSiteCap = reason === "site_cap_reached";

  document.getElementById("pause-tag-text").textContent = isBlockedSite
    ? "Distractive site blocked"
    : isSessionEnd
      ? "Purposeful session ended"
      : isSiteCap
        ? "Site limit reached"
        : "Daily wallet reached";

  document.getElementById("pause-heading").textContent = isBlockedSite
    ? `${site} is blocked by TOVI.`
    : isSessionEnd
      ? "Your purposeful session ended."
      : isSiteCap
        ? `You reached your ${site} limit.`
        : "Your daily allowance is used up.";

  document.getElementById("pause-copy").textContent = isBlockedSite
    ? "You added this domain to your hard-blocked list in Settings. Step back or edit your list anytime."
    : s.cue || "You came here for a reason. Make room for what matters.";

  document.getElementById("stat-site").textContent = site;
  document.getElementById("stat-left").textContent = `${Math.ceil(walletLeftSec / 60)}m`;
  document.getElementById("stat-mode").textContent = capitalise(mode);

  const actions = document.getElementById("pause-actions");
  actions.innerHTML = "";

  const homeBtn = document.createElement("button");
  homeBtn.className = "btn-primary";
  homeBtn.type = "button";
  homeBtn.innerHTML = `<svg class="ico" viewBox="0 0 24 24"><path d="M19 12H5"></path><path d="M12 19l-7-7 7-7"></path></svg><span>Return to TOVI Home</span>`;
  homeBtn.addEventListener("click", async () => {
    if (busy) return;
    setBusy(true);
    try {
      if (!isBlockedSite) {
        await chrome.runtime.sendMessage({
          type: "end-session",
          site,
          reason,
          tabId: sessionRef?.tabId ?? tabIdParam
        });
      }
      location.href = chrome.runtime.getURL("newtab.html");
    } catch {
      setBusy(false);
      showFeedback("Could not complete action. Please try again.");
    }
  });
  actions.appendChild(homeBtn);

  const canOfferExtension =
    !isBlockedSite &&
    Boolean(sessionRef) &&
    isSessionEnd &&
    maxExtMin >= 1 &&
    mode !== "strict" &&
    (mode === "gentle" || (mode === "balanced" && Number(sessionRef.extensions || 0) < 1));

  if (canOfferExtension) {
    const extMin = Math.min(5, maxExtMin);
    const extBtn = document.createElement("button");
    extBtn.className = "btn-secondary";
    extBtn.type = "button";
    extBtn.textContent = `Extend +${extMin} minutes`;
    extBtn.addEventListener("click", async () => {
      if (busy) return;
      setBusy(true);
      try {
        const res = await chrome.runtime.sendMessage({
          type: "extend-session",
          site,
          minutes: extMin,
          tabId: sessionRef?.tabId ?? tabIdParam,
          returnUrl: sessionRef?.returnUrl || returnUrlParam
        });

        if (!res?.ok) {
          setBusy(false);
          showFeedback(res?.error || "Extension not permitted.");
          await renderPause();
          return;
        }

        const destination = res.returnUrl || `https://${site}`;
        if (typeof sessionRef?.tabId === "number") {
          try {
            await chrome.tabs.update(sessionRef.tabId, { url: destination });
            return;
          } catch {}
        }
        location.href = destination;
      } catch {
        setBusy(false);
        showFeedback("Unable to extend session right now.");
      }
    });
    actions.appendChild(extBtn);
  }
}

renderPause();
