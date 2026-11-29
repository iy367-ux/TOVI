(() => {
  "use strict";
  // Runs as an isolated-world content script so it can honour TOVI's toggles and exceptions.
  const KEY = "toviStateV13";
  const STYLE_ID = "tovi-yt-cleanup";
  const CSS =
    "ytd-ad-slot-renderer, ytd-banner-promo-renderer, ytd-display-ad-renderer, " +
    "ytd-in-feed-ad-layout-renderer, ytd-promoted-sparkles-web-renderer, #player-ads, " +
    ".ytp-ad-overlay-slot { display: none !important; }";
  const host = location.hostname.replace(/^www\./i, "").toLowerCase();
  const matches = (list) => (list || []).some((d) => host === d || host.endsWith("." + d));

  let timer = null;
  let saved = null; // { video, muted, rate } captured before an ad is sped up

  const restore = () => {
    if (!saved) return;
    try {
      saved.video.muted = saved.muted;
      saved.video.playbackRate = saved.rate;
    } catch {}
    saved = null;
  };

  const tick = () => {
    const player = document.querySelector(".html5-video-player");
    const video = player?.querySelector("video.html5-main-video") || document.querySelector("video");
    if (!player || !video) return;
    if (player.classList.contains("ad-showing")) {
      document
        .querySelector(".ytp-skip-ad-button, .ytp-ad-skip-button, .ytp-ad-skip-button-modern")
        ?.click();
      if (!saved) saved = { video, muted: video.muted, rate: video.playbackRate };
      video.muted = true;
      video.playbackRate = 16;
    } else {
      restore();
    }
  };

  const setEnabled = (on) => {
    const style = document.getElementById(STYLE_ID);
    if (on && !style) {
      const el = document.createElement("style");
      el.id = STYLE_ID;
      el.textContent = CSS;
      (document.head || document.documentElement).appendChild(el);
    } else if (!on) {
      style?.remove();
    }
    if (on && !timer) timer = setInterval(tick, 250);
    if (!on && timer) {
      clearInterval(timer);
      timer = null;
      restore();
    }
  };

  const apply = (s) => {
    s = s || {};
    setEnabled(s.shieldEnabled !== false && s.cosmeticCleanup !== false && !matches(s.adBlockExceptions));
  };

  chrome.storage.local.get(KEY).then((r) => apply(r?.[KEY])).catch(() => apply({}));
  chrome.storage.onChanged.addListener((changes, area) => {
    if (area === "local" && changes[KEY]) apply(changes[KEY].newValue);
  });
})();
