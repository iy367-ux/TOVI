(() => {
  const params = new URLSearchParams(location.search);
  const rawSite = (params.get("site") || "").toLowerCase();
  const site = /^[a-z0-9.-]+\.[a-z]{2,}$/.test(rawSite) ? rawSite : "";
  const reason = params.get("reason") || "pause";
  const label = site || "this site";
  const $ = (id) => document.getElementById(id);

  const copy = {
    blocked: {
      title: `${label} is closed for now.`,
      msg: "You chose to keep it blocked. You can change that in Settings whenever you like."
    },
    limit: {
      title: `That’s your time on ${label} today.`,
      msg: "You can stop here, or take 15 more minutes on purpose."
    },
    daily: {
      title: "That’s your time for today.",
      msg: "You’ve used your daily allowance. You can stop here, or take 15 more minutes on purpose."
    },
    pause: {
      title: "Pause for a moment.",
      msg: "What did you come here to do?"
    }
  };
  const c = copy[reason] || copy.pause;
  $("pauseTitle").textContent = c.title;
  $("pauseMsg").textContent = c.msg;
  document.title = "TOVI — a moment";

  const startBtn = $("startBtn");
  if (reason === "blocked" || !site) startBtn.hidden = true;
  else if (reason === "pause") startBtn.textContent = "Start 15 minutes";

  startBtn.addEventListener("click", async () => {
    $("errMsg").textContent = "";
    const res = await chrome.runtime
      .sendMessage({ type: "start-session", site, durationSec: 900, intention: `Intentional visit to ${site}` })
      .catch(() => null);
    if (res?.ok) {
      location.href = `https://${site}`;
    } else {
      $("errMsg").textContent = res?.error || "Couldn’t start a session right now.";
    }
  });

  $("calmBtn").addEventListener("click", () => {
    location.href = chrome.runtime.getURL("newtab.html");
  });
})();
