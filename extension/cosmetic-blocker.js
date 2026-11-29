(() => {
  "use strict";
  const KEY = "toviStateV13";
  const STYLE_ID = "tovi-cosmetic-shield";
  const SELECTORS = [
    ".adsbox", ".ad-box", ".ad-banner", ".ad-slot", ".ad-unit", ".ad-wrapper",
    ".adsbygoogle", "ins.adsbygoogle", "[id^='div-gpt-ad']", "[id^='google_ads_']",
    "[data-ad-slot]", "[data-ad-client]", ".sponsored-ad", ".banner-ad",
    "#ad-container", "#ads-container", ".ad-placeholder", ".ad-container"
  ];
  const host = location.hostname.replace(/^www\./i, "").toLowerCase();
  const matches = (list) => (list || []).some((d) => host === d || host.endsWith("." + d));
  let enabled = false;

  const sync = () => {
    const existing = document.getElementById(STYLE_ID);
    if (!enabled) {
      existing?.remove();
      return;
    }
    if (existing) return;
    const style = document.createElement("style");
    style.id = STYLE_ID;
    style.textContent = `${SELECTORS.join(", ")} { display: none !important; }`;
    (document.head || document.documentElement).appendChild(style);
  };

  const apply = (s) => {
    s = s || {};
    enabled = s.shieldEnabled !== false && s.cosmeticCleanup !== false && !matches(s.adBlockExceptions);
    sync();
  };

  chrome.storage.local.get(KEY).then((r) => apply(r?.[KEY])).catch(() => apply({}));
  chrome.storage.onChanged.addListener((changes, area) => {
    if (area === "local" && changes[KEY]) apply(changes[KEY].newValue);
  });
  // Re-attach if the page swaps <head>; direct children only, so this stays cheap.
  new MutationObserver(sync).observe(document.documentElement, { childList: true });
})();
