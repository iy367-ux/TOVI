(() => {
  "use strict";

  const $ = (s) => document.querySelector(s);

  const defaults = {
    name: "",
    engine: "Google",
    theme: "tovi",
    accent: "#81c79b",
    walletMinutes: 60,
    walletUsed: 0,
    focusMode: "Balanced",
    returnCue: "Ready for deep focus",
    notes: "",
    clocks: [
      { city: "Local", zone: Intl.DateTimeFormat().resolvedOptions().timeZone || "UTC", flag: "🕒" }
    ],
    apps: [
      { name: "Google", url: "https://google.com", category: "Recently Used", icon: "google" },
      { name: "Office", url: "https://microsoft365.com", category: "Recently Used", icon: "office" },
      { name: "Zoom", url: "https://zoom.us", category: "Recently Used", icon: "zoom" },
      { name: "Dropbox", url: "https://dropbox.com", category: "Personal", icon: "dropbox" },
      { name: "Slack", url: "https://slack.com", category: "Work", icon: "slack" },
      { name: "GitHub", url: "https://github.com", category: "Work", icon: "github" }
    ],
    todos: [],
    events: []
  };

  const ZONE_ALIASES = {
    "nairobi": "Africa/Nairobi",
    "africa/nairobi": "Africa/Nairobi",
    "kenya": "Africa/Nairobi",
    "eat": "Africa/Nairobi",
    "utc+3": "Africa/Nairobi",
    "gmt+3": "Africa/Nairobi",
    "utc+03:00": "Africa/Nairobi",
    "gmt+03:00": "Africa/Nairobi",
    "belgrade": "Europe/Belgrade",
    "serbia": "Europe/Belgrade",
    "europe/belgrade": "Europe/Belgrade",
    "shanghai": "Asia/Shanghai",
    "beijing": "Asia/Shanghai",
    "china": "Asia/Shanghai",
    "asia/shanghai": "Asia/Shanghai",
    "ljubljana": "Europe/Ljubljana",
    "slovenia": "Europe/Ljubljana",
    "europe/ljubljana": "Europe/Ljubljana",
    "oslo": "Europe/Oslo",
    "norway": "Europe/Oslo",
    "europe/oslo": "Europe/Oslo",
    "new york": "America/New_York",
    "new_york": "America/New_York",
    "nyc": "America/New_York",
    "america/new_york": "America/New_York",
    "london": "Europe/London",
    "uk": "Europe/London",
    "europe/london": "Europe/London",
    "tokyo": "Asia/Tokyo",
    "japan": "Asia/Tokyo",
    "asia/tokyo": "Asia/Tokyo",
    "dubai": "Asia/Dubai",
    "uae": "Asia/Dubai",
    "asia/dubai": "Asia/Dubai"
  };

  const FLAG_RULES = [
    { match: ["nairobi", "kenya", "eat"], flag: "🇰🇪" },
    { match: ["belgrade", "serbia"], flag: "🇷🇸" },
    { match: ["shanghai", "beijing", "china"], flag: "🇨🇳" },
    { match: ["ljubljana", "slovenia"], flag: "🇸🇮" },
    { match: ["oslo", "norway"], flag: "🇳🇴" },
    { match: ["new_york", "new york", "nyc", "chicago", "los_angeles", "los angeles", "america/"], flag: "🇺🇸" },
    { match: ["london", "europe/london", "uk"], flag: "🇬🇧" },
    { match: ["tokyo", "japan"], flag: "🇯🇵" },
    { match: ["dubai", "uae", "emirates"], flag: "🇦🇪" }
  ];

  let data = readSaved();
  let activeTab = "Recently Used";
  let activeClockTab = 0;
  let draft = null;

  function readSaved() {
    try {
      const raw = localStorage.getItem("quietTab");
      if (!raw) return structuredClone(defaults);
      const parsed = JSON.parse(raw);
      return parsed && typeof parsed === "object" ? merge(defaults, parsed) : structuredClone(defaults);
    } catch {
      return structuredClone(defaults);
    }
  }

  function merge(base, saved) {
    const out = { ...base, ...saved };
    for (const key of ["clocks", "apps", "todos", "events"]) {
      if (!Array.isArray(saved[key])) {
        out[key] = structuredClone(base[key]);
      }
    }
    return out;
  }

  function persist() {
    try {
      localStorage.setItem("quietTab", JSON.stringify(data));
    } catch {}
    if (typeof chrome !== "undefined" && chrome.storage?.local) {
      chrome.storage.local.set({ toviCalmCfg: data }).catch(() => {});
    }
  }

  function esc(v) {
    return String(v ?? "").replace(/[&<>"']/g, (c) => ({
      "&": "&amp;",
      "<": "&lt;",
      ">": "&gt;",
      '"': "&quot;",
      "'": "&#39;"
    }[c]));
  }

  function isValidIanaZone(zone) {
    if (!zone || typeof zone !== "string") return false;
    try {
      new Intl.DateTimeFormat(undefined, { timeZone: zone }).format(new Date());
      return true;
    } catch {
      return false;
    }
  }

  function resolveTimeZone(rawZone, fallbackCity = "") {
    const cleaned = String(rawZone ?? "").trim();
    const cityCleaned = String(fallbackCity ?? "").trim();
    const candidate = cleaned || cityCleaned;
    if (!candidate) return null;

    const lower = candidate.toLowerCase().replace(/\s+/g, " ");
    if (ZONE_ALIASES[lower]) {
      const aliased = ZONE_ALIASES[lower];
      if (isValidIanaZone(aliased)) return aliased;
    }

    const offsetMatch = lower.match(/^(?:utc|gmt)\s*([+-])\s*(\d{1,2})(?::?(\d{2}))?$/i);
    if (offsetMatch) {
      const sign = offsetMatch[1];
      const hours = Number(offsetMatch[2]);
      const mins = Number(offsetMatch[3] || "0");
      if (mins === 0 && hours >= 0 && hours <= 14) {
        const invertedSign = sign === "+" ? "-" : "+";
        const etcZone = `Etc/GMT${invertedSign}${hours}`;
        if (isValidIanaZone(etcZone)) return etcZone;
      }
    }

    const slashNormalized = candidate.replace(/\s*\/\s*/g, "/").replace(/\s+/g, "_");
    if (isValidIanaZone(slashNormalized)) return slashNormalized;

    const parts = slashNormalized.split("/").filter(Boolean);
    if (parts.length === 2) {
      const cased = `${parts[0].charAt(0).toUpperCase()}${parts[0].slice(1).toLowerCase()}/${parts[1]
        .split("_")
        .map((w) => w.charAt(0).toUpperCase() + w.slice(1).toLowerCase())
        .join("_")}`;
      if (isValidIanaZone(cased)) return cased;
    }

    if (cleaned && cityCleaned) {
      const cityKey = cityCleaned.toLowerCase();
      if (ZONE_ALIASES[cityKey] && isValidIanaZone(ZONE_ALIASES[cityKey])) {
        return ZONE_ALIASES[cityKey];
      }
    }
    return null;
  }

  function inferFlag(rawFlag, city = "", zone = "") {
    const trimmed = String(rawFlag ?? "").trim();
    if (trimmed) return trimmed;
    const haystack = `${city} ${zone}`.toLowerCase();
    for (const rule of FLAG_RULES) {
      if (rule.match.some((token) => haystack.includes(token))) {
        return rule.flag;
      }
    }
    return "🌐";
  }

  function normalizeUrl(raw) {
    const trimmed = String(raw ?? "").trim();
    if (!trimmed) return null;
    const withScheme = /^[a-zA-Z][a-zA-Z\d+\-.]*:/.test(trimmed) ? trimmed : `https://${trimmed}`;
    try {
      const parsed = new URL(withScheme);
      return /^https?:$/.test(parsed.protocol) ? parsed.href : null;
    } catch {
      return null;
    }
  }

  function getDomain(urlStr) {
    try {
      return new URL(urlStr).hostname || "";
    } catch {
      return "";
    }
  }

  function getFaviconUrl(urlStr) {
    const domain = getDomain(urlStr);
    if (!domain) return "";
    if (typeof chrome === "undefined" || !chrome.runtime?.getURL) return "";
    return `${chrome.runtime.getURL("/_favicon/")}?pageUrl=${encodeURIComponent(urlStr)}&size=64`;
  }

  function hexRgb(hex) {
    const clean = String(hex || "#81c79b").replace("#", "").trim();
    const expanded = clean.length === 3
      ? clean.split("").map((ch) => ch + ch).join("")
      : clean.padEnd(6, "0").slice(0, 6);
    const num = parseInt(expanded, 16);
    if (Number.isNaN(num)) return "129,199,155";
    return `${(num >> 16) & 255},${(num >> 8) & 255},${num & 255}`;
  }

  function darkenRgb(rgbStr, factor) {
    const [r, g, b] = rgbStr.split(",").map((n) => Number(n) || 0);
    return [r, g, b].map((c) => Math.max(0, Math.min(255, Math.round(c * factor)))).join(",");
  }

  function applyTheme(themeKey, accentHex) {
    const palettes = {
      tovi: { bg: "#17211b", card: "#1d2a22", ink: "#e8efe9", muted: "#8fa699" },
      wine: { bg: "#3b2229", card: "#4a2b34", ink: "#f7ecef", muted: "#cbb0b8" },
      plum: { bg: "#332531", card: "#463342", ink: "#f5ecf3", muted: "#c2adc0" },
      night: { bg: "#22252f", card: "#303442", ink: "#edf0f7", muted: "#a6afc4" }
    };
    const pal = palettes[themeKey] || palettes.tovi;
    const acc = /^#[0-9a-f]{3}([0-9a-f]{3})?$/i.test(accentHex || "") ? accentHex : "#81c79b";
    const [ar, ag, ab] = hexRgb(acc).split(",");
    const bgRgb = hexRgb(pal.bg);
    const cardRgb = hexRgb(pal.card);
    const modalFieldRgb = darkenRgb(bgRgb, 0.72);

    const rootStyle = document.documentElement.style;
    rootStyle.setProperty("--bg", pal.bg);
    rootStyle.setProperty("--card", `rgb(${cardRgb})`);
    rootStyle.setProperty("--modal-bg", pal.bg);
    rootStyle.setProperty("--modal-field", `rgb(${modalFieldRgb})`);
    rootStyle.setProperty("--line", `rgba(${ar}, ${ag}, ${ab}, 0.18)`);
    rootStyle.setProperty("--ink", pal.ink);
    rootStyle.setProperty("--muted", pal.muted);
    rootStyle.setProperty("--accent", acc);

    document.body.style.background = "";
  }

  function setTheme() {
    applyTheme(data.theme, data.accent);
  }

  function fallbackSvg(type, label) {
    const paths = {
      google: '<path fill="#4285F4" d="M43.6 24.5c0-1.4-.1-2.8-.4-4.1H24v7.8h11a9.4 9.4 0 0 1-4.1 6.2v5.1h6.6c3.9-3.6 6.1-8.8 6.1-15z"/><path fill="#34A853" d="M24 44c5.5 0 10.1-1.8 13.5-4.9l-6.6-5.1c-1.8 1.2-4 2-6.9 2-5.3 0-9.8-3.6-11.4-8.4H5.8v5.3A20 20 0 0 0 24 44z"/><path fill="#FBBC05" d="M12.6 27.6a12 12 0 0 1 0-7.2v-5.3H5.8a20 20 0 0 0 0 17.8z"/><path fill="#EA4335" d="M24 12c3 0 5.7 1 7.8 3.1l5.8-5.8A19.4 19.4 0 0 0 24 4 20 20 0 0 0 5.8 15.1l6.8 5.3C14.2 15.6 18.7 12 24 12z"/>',
      asana: '<circle cx="16" cy="14" r="8" fill="#f06a6a"/><circle cx="32" cy="14" r="8" fill="#f06a6a"/><circle cx="24" cy="32" r="8" fill="#f06a6a"/>',
      office: '<path fill="#e65fbd" d="M10 10 29 3l10 5v32l-10 5-19-7z"/><path fill="#258fdf" d="M18 15 30 11v26l-12-4z"/><path fill="#fff" d="M18 15v18l10 3V12z"/>',
      zoom: '<rect x="4" y="9" width="30" height="30" rx="15" fill="#168de2"/><path fill="#168de2" d="M33 18 44 12v24l-11-6z"/><rect x="13" y="17" width="16" height="14" rx="4" fill="white"/>',
      square: '<rect x="8" y="8" width="32" height="32" rx="5" fill="none" stroke="#24252b" stroke-width="4"/><rect x="16" y="16" width="16" height="16" rx="2" fill="none" stroke="#24252b" stroke-width="3"/>',
      deputy: '<path fill="#e66c73" d="M5 28 17 5l6 3-8 16 13-7 3 6-24 12zM43 20 31 43l-6-3 8-16-13 7-3-6 24-12z"/>',
      salesforce: '<path fill="#18a8d5" d="M14 34a9 9 0 1 1 3-18 11 11 0 0 1 20 4 7 7 0 0 1 0 14z"/><text x="24" y="29" font-size="7" text-anchor="middle" fill="white" font-weight="bold">salesforce</text>',
      mailchimp: '<path fill="#24252b" d="M11 19c-7-7 2-14 9-7 7-9 20-4 16 5 8 5 5 19-4 20H13C2 37 2 22 11 19z"/><path fill="none" stroke="#fff" stroke-width="2" d="M17 20h3v3h-3zm11 0h3v3h-3zM19 29q5 5 10 0"/>',
      dropbox: '<path fill="#168bd2" d="m14 6 10 6-10 7-10-7zm20 0 10 6-10 7-10-7zM14 21l10 7-10 7-10-7zm20 0 10 7-10 7-10-7zM24 31l10 7-10 7-10-7z"/>',
      slack: '<g stroke-width="7" stroke-linecap="round"><path stroke="#36c5f0" d="M15 6v20M6 15h20"/><path stroke="#2eb67d" d="M33 22v20M22 33h20"/><path stroke="#e01e5a" d="M42 15H22M33 6v20"/><path stroke="#ecb22e" d="M6 33h20M15 22v20"/></g>',
      github: '<path fill="#24252b" d="M24 4a20 20 0 0 0-6 39c1 .2 2-.4 2-1.4v-4.8c-7 1.5-8-3-8-3-1-2-2-2-2-2-2-1 .2-1 .2-1 2 .1 3 2 3 2 2 3 5 2 6 1 .2-1 1-2 1-2-6-1-12-3-12-12 0-3 1-5 3-7 0-1-1-4 .3-7 0 0 3-1 7 3a24 24 0 0 1 12 0c4-4 7-3 7-3 1 3 .3 6 .1 7 2 2 3 4 3 7 0 9-6 11-12 12 1 1 2 2 2 4v6c0 1 1 2 2 1A20 20 0 0 0 24 4z"/>'
    };
    const initial = esc((label || type || "?").trim().slice(0, 1).toUpperCase() || "?");
    const letterSvg = `<text x="24" y="33" font-size="26" text-anchor="middle" font-weight="700" fill="#23372b">${initial}</text>`;
    return `<svg viewBox="0 0 48 48" aria-hidden="true">${paths[type] || letterSvg}</svg>`;
  }

  function getWalletRemaining() {
    const cap = Math.max(5, Number(data.walletMinutes) || 60);
    const used = Math.max(0, Math.min(cap, Number(data.walletUsed) || 0));
    return Math.max(0, cap - used);
  }

  function fmtMinutes(min) {
    const m = Math.max(0, Math.round(min));
    if (m < 60) return `${m} minute${m === 1 ? "" : "s"}`;
    const h = Math.floor(m / 60);
    const r = m % 60;
    return r ? `${h} h ${r} min` : `${h} hour${h === 1 ? "" : "s"}`;
  }

  function renderToviReadouts() {
    const cap = Math.max(5, Number(data.walletMinutes) || 60);
    const left = getWalletRemaining();
    const mode = data.focusMode || "Balanced";
    const cue = (data.returnCue || "").trim();

    const line = $("#walletLine");
    line.textContent = "";
    if (left > 0) {
      const em = document.createElement("em");
      em.textContent = fmtMinutes(left);
      line.append("You have ", em, ` left of your ${fmtMinutes(cap)} today.`);
    } else {
      line.textContent = "You’ve used today’s time. What happens next is your call.";
    }
    $("#dayLineFill").style.width = `${Math.min(100, Math.max(0, (left / cap) * 100))}%`;
    $("#toviModeText").textContent = `${mode} mode`;
    $("#returnCueText").textContent = cue;
  }

  function renderGreeting() {
    const h = new Date().getHours();
    const hello = h < 12 ? "Good morning" : h < 18 ? "Good afternoon" : "Good evening";
    $("#greetingLine").textContent = data.name ? `${hello}, ${data.name}.` : `${hello}.`;
  }

  function formatOffset(now, zone) {
    const parts = new Intl.DateTimeFormat("en-US", {
      timeZone: zone,
      timeZoneName: "longOffset"
    }).formatToParts(now);
    const rawOffset = parts.find((p) => p.type === "timeZoneName")?.value;
    if (rawOffset && rawOffset !== "GMT") return rawOffset;
    if (rawOffset === "GMT") return "GMT+00:00";

    const utcDate = new Date(now.toLocaleString("en-US", { timeZone: "UTC" }));
    const tzDate = new Date(now.toLocaleString("en-US", { timeZone: zone }));
    const diffMin = Math.round((tzDate - utcDate) / 60000);
    const sign = diffMin >= 0 ? "+" : "-";
    const absMin = Math.abs(diffMin);
    const hh = String(Math.floor(absMin / 60)).padStart(2, "0");
    const mm = String(absMin % 60).padStart(2, "0");
    return `GMT${sign}${hh}:${mm}`;
  }

  function renderClocks() {
    const row = $("#clockRow");
    row.innerHTML = "";
    const total = data.clocks.length;
    if (!total) return;

    const maxCards = Math.min(4, total);
    let start = 0;
    if (total > maxCards) {
      const safeIdx = Math.max(0, Math.min(total - 1, activeClockTab));
      start = Math.max(0, Math.min(total - maxCards, safeIdx - (maxCards - 1)));
    }

    const visibleClocks = data.clocks.slice(start, start + maxCards);
    visibleClocks.forEach((c) => {
      const resolvedZone = resolveTimeZone(c.zone, c.city);
      const displayFlag = inferFlag(c.flag, c.city, resolvedZone || c.zone);
      const el = document.createElement("article");
      el.className = "clock";
      el.dataset.zone = resolvedZone || c.zone || "";
      el.dataset.city = c.city || "";
      el.innerHTML = `
        <div class="clock-top">
          <span>${esc(c.city)}</span>
          <span class="flag" role="img" aria-label="${esc(c.city)} country flag">${esc(displayFlag)}</span>
        </div>
        <div class="clock-time">--:--</div>
        <div class="clock-zone">GMT+00:00</div>
      `;
      row.append(el);
    });
    tickClocks();
  }

  function tickClocks() {
    const now = new Date();
    document.querySelectorAll(".clock").forEach((el) => {
      const resolvedZone = resolveTimeZone(el.dataset.zone, el.dataset.city);
      if (!resolvedZone) {
        el.querySelector(".clock-time").textContent = "--:--";
        el.querySelector(".clock-zone").textContent = "Timezone unavailable";
        return;
      }
      try {
        el.querySelector(".clock-time").textContent = new Intl.DateTimeFormat("en-GB", {
          timeZone: resolvedZone,
          hour: "2-digit",
          minute: "2-digit",
          hour12: false
        }).format(now);
        el.querySelector(".clock-zone").textContent = formatOffset(now, resolvedZone);
      } catch {
        el.querySelector(".clock-time").textContent = "--:--";
        el.querySelector(".clock-zone").textContent = "Timezone unavailable";
      }
    });
  }

  function renderTabs() {
    const cats = ["Recently Used", "Personal", "Work"];
    if (!cats.includes(activeTab)) activeTab = cats[0];
    $("#tabs").innerHTML = cats
      .map((c) => `<button class="tab ${activeTab === c ? "active" : ""}" data-category="${esc(c)}">${esc(c)}</button>`)
      .join("");
    $("#tabs").querySelectorAll("button").forEach((b) => {
      b.addEventListener("click", () => {
        activeTab = b.dataset.category;
        renderTabs();
        renderApps();
      });
    });
  }

  function renderApps() {
    const grid = $("#appGrid");
    grid.innerHTML = "";
    const apps = data.apps.filter((a) => (a.category || "Recently Used") === activeTab);
    if (!apps.length) {
      grid.innerHTML = '<div class="empty">No bookmarks in this group yet.</div>';
      return;
    }

    apps.forEach((a) => {
      const url = normalizeUrl(a.url);
      const link = document.createElement("a");
      link.className = "app";
      link.href = url || "#";
      link.target = "_blank";
      link.rel = "noopener noreferrer";

      const tile = document.createElement("span");
      tile.className = "app-tile";

      const faviconSrc = url ? getFaviconUrl(url) : "";
      const fallbackMarkup = fallbackSvg(a.icon || findIcon(a.name), a.name);

      if (faviconSrc) {
        const img = document.createElement("img");
        img.className = "favicon-img";
        img.src = faviconSrc;
        img.alt = "";
        img.loading = "lazy";
        img.addEventListener("error", () => {
          tile.innerHTML = fallbackMarkup;
        }, { once: true });
        tile.append(img);
      } else {
        tile.innerHTML = fallbackMarkup;
      }

      const label = document.createElement("span");
      label.className = "app-label";
      label.textContent = a.name || "Bookmark";

      link.append(tile, label);
      if (!url) {
        link.addEventListener("click", (e) => e.preventDefault());
      }
      grid.append(link);
    });
  }

  function renderTodos() {
    const list = $("#todoList");
    list.innerHTML = "";
    if (!data.todos.length) {
      list.innerHTML = '<div class="empty">No tasks yet. Add one in Settings.</div>';
      return;
    }
    data.todos.forEach((t, i) => {
      const row = document.createElement("div");
      row.className = "todo" + (t.done ? " done" : "");
      row.innerHTML = `
        <input class="check" type="checkbox" aria-label="Mark ${esc(t.title)} complete" ${t.done ? "checked" : ""}>
        <div class="todo-main">
          <div class="todo-title">${esc(t.title)}</div>
          <div class="chips">
            ${t.date ? `<span class="chip">${esc(t.date)}</span>` : ""}
            ${t.priority ? '<span class="chip chip-priority">Priority</span>' : ""}
          </div>
        </div>
      `;
      row.querySelector("input").addEventListener("change", (e) => {
        data.todos[i].done = e.target.checked;
        persist();
        renderTodos();
      });
      list.append(row);
    });
  }

  function renderEvents() {
    const list = $("#eventList");
    list.innerHTML = "";
    if (!data.events.length) {
      list.innerHTML = '<div class="empty">Nothing scheduled. Add events in Settings.</div>';
      return;
    }
    data.events.forEach((e) => {
      const row = document.createElement("div");
      row.className = "event";
      const barColor = /^#[0-9a-f]{6}$/i.test(e.color || "") ? e.color : "#68a7bc";
      row.innerHTML = `
        <span class="event-bar" style="background:${barColor}"></span>
        <div>
          <div class="event-title">${esc(e.title)}</div>
          <div class="event-time">${esc(e.time)}</div>
        </div>
      `;
      list.append(row);
    });
  }

  function renderAll() {
    renderGreeting();
    renderToviReadouts();
    renderClocks();
    renderTabs();
    renderApps();
    renderTodos();
    renderEvents();
    setTheme();
    $("#engineSelect").value = data.engine;
  }

  function editorRow(fields, removeText = "Remove") {
    const row = document.createElement("div");
    row.className = "editor-row";
    row.innerHTML = `<div class="row-fields">${fields}</div><button class="remove" type="button">${esc(removeText)}</button>`;
    row.querySelector(".remove").addEventListener("click", () => row.remove());
    return row;
  }

  function setZoneHint(message = "") {
    const hint = $("#clockZoneHint");
    if (!message) {
      hint.textContent = "";
      hint.hidden = true;
    } else {
      hint.textContent = message;
      hint.hidden = false;
    }
  }

  function fillEditor() {
    draft = structuredClone(data);
    setZoneHint("");

    $("#nameField").value = draft.name || "";
    $("#engineField").value = draft.engine || "Google";
    $("#themeField").value = draft.theme || "tovi";
    $("#accentField").value = draft.accent || "#81c79b";
    $("#walletMinutesField").value = Number(draft.walletMinutes) || 60;
    $("#focusModeField").value = draft.focusMode || "Balanced";
    $("#returnCueField").value = draft.returnCue || "";
    $("#notesField").value = draft.notes || "";

    const clocks = $("#clockEditor");
    clocks.innerHTML = "";
    draft.clocks.forEach((c) => {
      clocks.append(
        editorRow(
          `<input data-k="city" placeholder="City or country" aria-label="Country or city" value="${esc(c.city)}">` +
          `<input data-k="zone" placeholder="Africa/Nairobi or Nairobi" aria-label="Time zone" value="${esc(c.zone)}">`
        )
      );
    });

    const apps = $("#appEditor");
    apps.innerHTML = "";
    draft.apps.forEach((a) => {
      apps.append(
        editorRow(
          `<input aria-label="Bookmark name" data-k="name" value="${esc(a.name)}" placeholder="Name">` +
          `<input aria-label="Bookmark URL" data-k="url" value="${esc(a.url)}" placeholder="https://…">` +
          `<select aria-label="Category" data-k="category">` +
            `<option value="Recently Used" ${a.category === "Recently Used" ? "selected" : ""}>Recently Used</option>` +
            `<option value="Personal" ${a.category === "Personal" ? "selected" : ""}>Personal</option>` +
            `<option value="Work" ${a.category === "Work" ? "selected" : ""}>Work</option>` +
          `</select>`
        )
      );
    });

    const todos = $("#todoEditor");
    todos.innerHTML = "";
    draft.todos.forEach((t) => {
      todos.append(
        editorRow(
          `<input aria-label="Task title" data-k="title" value="${esc(t.title)}" placeholder="Task">` +
          `<input aria-label="Date" data-k="date" value="${esc(t.date || "")}" placeholder="Date">` +
          `<select aria-label="Priority" data-k="priority">` +
            `<option value="false" ${!t.priority ? "selected" : ""}>Normal</option>` +
            `<option value="true" ${t.priority ? "selected" : ""}>Priority</option>` +
          `</select>`
        )
      );
    });

    const events = $("#eventEditor");
    events.innerHTML = "";
    draft.events.forEach((e) => {
      events.append(
        editorRow(
          `<input aria-label="Event title" data-k="title" value="${esc(e.title)}" placeholder="Event">` +
          `<input aria-label="Time" data-k="time" value="${esc(e.time)}" placeholder="11:00-12:00">` +
          `<input aria-label="Event color" data-k="color" type="color" value="${esc(e.color || "#68a7bc")}" style="max-width:45px;padding:3px">`
        )
      );
    });
  }

  function collectRows(id) {
    return [...$(id).children]
      .map((row) => {
        const out = {};
        row.querySelectorAll("[data-k]").forEach((el) => {
          let val = el.value;
          if (el.dataset.k === "priority") val = val === "true";
          out[el.dataset.k] = val;
        });
        return out;
      })
      .filter((o) => Object.values(o).some((v) => v !== "" && v !== false));
  }

  function findIcon(name) {
    const key = String(name || "").toLowerCase().replace(/[^a-z]/g, "");
    return ["google", "asana", "office", "zoom", "square", "deputy", "salesforce", "mailchimp", "dropbox", "slack", "github"].includes(key)
      ? key
      : "";
  }

  function closeSettingsModal() {
    setTheme();
    $("#settingsDialog").close();
  }

  async function syncFromBackground() {
    if (typeof chrome === "undefined" || !chrome.runtime?.sendMessage) return;
    try {
      const s = await chrome.runtime.sendMessage({ type: "get-state" });
      if (!s || typeof s !== "object" || typeof s.dailyAllowanceSec !== "number") return;
      data.walletMinutes = Math.max(5, Math.round(s.dailyAllowanceSec / 60));
      data.walletUsed = Math.max(0, Math.round((Number(s.usedSec) || 0) / 60));
      if (s.mode) data.focusMode = s.mode.charAt(0).toUpperCase() + s.mode.slice(1);
      if (s.cue) data.returnCue = s.cue;
      renderToviReadouts();
    } catch {}
  }

  $("#toviStatusPill").addEventListener("click", syncFromBackground);

  $("#openSettings").addEventListener("click", () => {
    fillEditor();
    $("#settingsDialog").showModal();
  });

  $("#closeSettings").addEventListener("click", closeSettingsModal);
  $("#cancelSettings").addEventListener("click", closeSettingsModal);

  $("#themeField").addEventListener("change", (e) => {
    if (draft) draft.theme = e.target.value;
    applyTheme(e.target.value, $("#accentField").value);
  });

  $("#accentField").addEventListener("input", (e) => {
    if (draft) draft.accent = e.target.value;
    applyTheme($("#themeField").value, e.target.value);
  });

  $("#addClock").addEventListener("click", () => {
    $("#clockEditor").append(
      editorRow(
        '<input data-k="city" placeholder="City or country" aria-label="Country or city">' +
        '<input data-k="zone" placeholder="Africa/Nairobi or Nairobi" aria-label="Time zone">' 
      )
    );
  });

  $("#addApp").addEventListener("click", () => {
    $("#appEditor").append(
      editorRow(
        '<input data-k="name" placeholder="Name" aria-label="Bookmark name">' +
        '<input data-k="url" placeholder="https://…" aria-label="Bookmark URL">' +
        '<select data-k="category" aria-label="Category"><option value="Recently Used">Recently Used</option><option value="Personal">Personal</option><option value="Work">Work</option></select>'
      )
    );
  });

  $("#addTodo").addEventListener("click", () => {
    $("#todoEditor").append(
      editorRow(
        '<input data-k="title" placeholder="Task" aria-label="Task title">' +
        '<input data-k="date" placeholder="Date" aria-label="Date">' +
        '<select data-k="priority" aria-label="Priority"><option value="false">Normal</option><option value="true">Priority</option></select>'
      )
    );
  });

  $("#addEvent").addEventListener("click", () => {
    $("#eventEditor").append(
      editorRow(
        '<input data-k="title" placeholder="Event" aria-label="Event title">' +
        '<input data-k="time" placeholder="11:00-12:00" aria-label="Time">' +
        '<input data-k="color" type="color" value="#68a7bc" aria-label="Event color" style="max-width:45px;padding:3px">'
      )
    );
  });

  $("#saveSettings").addEventListener("click", () => {
    const next = draft ? structuredClone(draft) : structuredClone(data);
    const prevAppKeys = new Set(
      data.apps.map((a) => `${(a.name || "").trim().toLowerCase()}|${normalizeUrl(a.url) || ""}|${a.category || "Recently Used"}`)
    );
    const prevClockKeys = new Set(
      data.clocks.map((c) => `${(c.city || "").trim().toLowerCase()}|${resolveTimeZone(c.zone, c.city) || (c.zone || "").trim().toLowerCase()}`)
    );

    next.name = $("#nameField").value.trim();
    next.engine = $("#engineField").value;
    next.theme = $("#themeField").value;
    next.accent = $("#accentField").value;
    next.walletMinutes = Math.max(5, Math.min(480, Number($("#walletMinutesField").value) || 60));
    if (Number(next.walletUsed) > next.walletMinutes) {
      next.walletUsed = next.walletMinutes;
    }
    next.focusMode = $("#focusModeField").value || "Balanced";
    next.returnCue = $("#returnCueField").value.trim() || "Ready for deep focus";
    next.notes = $("#notesField").value;
    if (typeof chrome !== "undefined" && chrome.runtime?.sendMessage) {
      chrome.runtime.sendMessage({ type: "update-settings", dailyAllowanceMin: next.walletMinutes }).catch(() => {});
      chrome.runtime.sendMessage({
        type: "update-wellness",
        mode: String(next.focusMode).toLowerCase(),
        cue: next.returnCue
      }).catch(() => {});
    }

    const clockRows = [...$("#clockEditor").children];
    let hasInvalidZone = false;
    const parsedClocks = [];

    clockRows.forEach((row) => {
      const cityInput = row.querySelector('[data-k="city"]');
      const zoneInput = row.querySelector('[data-k="zone"]');
      const flagInput = row.querySelector('[data-k="flag"]');
      const rawCity = (cityInput?.value || "").trim();
      const rawZone = (zoneInput?.value || "").trim();
      const rawFlag = (flagInput?.value || "").trim();

      zoneInput?.classList.remove("zone-invalid");
      if (!rawCity && !rawZone && !rawFlag) return;

      const resolved = resolveTimeZone(rawZone, rawCity);
      if (!resolved) {
        hasInvalidZone = true;
        zoneInput?.classList.add("zone-invalid");
        return;
      }

      const cleanCity = rawCity || resolved.split("/").pop().replace(/_/g, " ");
      const cleanFlag = inferFlag(rawFlag, cleanCity, resolved);
      parsedClocks.push({ city: cleanCity, zone: resolved, flag: cleanFlag });
    });

    if (hasInvalidZone) {
      setZoneHint('Could not recognize one or more timezones. Use an IANA zone like "Africa/Nairobi" or a city/offset like "Nairobi" or "UTC+3".');
      return;
    }
    setZoneHint("");

    const newlyAddedClockIdx = parsedClocks.findIndex(
      (c) => !prevClockKeys.has(`${c.city.toLowerCase()}|${c.zone}`)
    );
    if (newlyAddedClockIdx !== -1) {
      activeClockTab = newlyAddedClockIdx;
    } else if (activeClockTab >= parsedClocks.length) {
      activeClockTab = Math.max(0, parsedClocks.length - 1);
    }

    next.clocks = parsedClocks;

    const validCategories = ["Recently Used", "Personal", "Work"];
    const parsedApps = collectRows("#appEditor")
      .map((a) => {
        const cleanUrl = normalizeUrl(a.url);
        const cleanName = String(a.name || "").trim() || getDomain(cleanUrl || "");
        const cleanCat = validCategories.includes(a.category) ? a.category : "Recently Used";
        return {
          name: cleanName,
          url: cleanUrl,
          category: cleanCat,
          icon: findIcon(cleanName)
        };
      })
      .filter((a) => a.name && a.url);

    const newlyAddedApp = parsedApps.find(
      (a) => !prevAppKeys.has(`${a.name.toLowerCase()}|${a.url}|${a.category}`)
    );
    if (newlyAddedApp) {
      activeTab = newlyAddedApp.category;
    }

    next.apps = parsedApps;
    next.todos = collectRows("#todoEditor")
      .filter((t) => t.title)
      .map((t) => ({
        ...t,
        done: data.todos.find((old) => old.title === t.title)?.done || false
      }));
    next.events = collectRows("#eventEditor").filter((e) => e.title && e.time);

    data = next;
    persist();
    renderAll();
    $("#settingsDialog").close();
  });

  $("#searchForm").addEventListener("submit", (e) => {
    e.preventDefault();
    const q = $("#searchInput").value.trim();
    if (!q) return;
    const isDirectUrl =
      /^(https?:\/\/)/i.test(q) ||
      (/^[\w.-]+\.[a-z]{2,}(\/.*)?$/i.test(q) && !/\s/.test(q));
    if (isDirectUrl) {
      const target = normalizeUrl(q);
      if (target) location.href = target;
      return;
    }
    const engines = {
      Google: "https://www.google.com/search?q=",
      DuckDuckGo: "https://duckduckgo.com/?q=",
      Brave: "https://search.brave.com/search?q=",
      Startpage: "https://www.startpage.com/sp/search?query="
    };
    location.href = (engines[data.engine] || engines.Google) + encodeURIComponent(q);
  });

  $("#engineSelect").addEventListener("change", (e) => {
    data.engine = e.target.value;
    persist();
  });

  document.addEventListener("keydown", (e) => {
    if (e.key === "Escape" && $("#settingsDialog").open) {
      closeSettingsModal();
    }
  });

  if (typeof chrome !== "undefined" && chrome.storage?.local) {
    chrome.storage.local.get("toviCalmCfg").then((res) => {
      if (res?.toviCalmCfg && typeof res.toviCalmCfg === "object") {
        data = merge(data, res.toviCalmCfg);
        renderAll();
      }
    }).catch(() => {});
  }

  renderAll();
  syncFromBackground();
  setInterval(syncFromBackground, 30000);
  setInterval(tickClocks, 15000);
})();
