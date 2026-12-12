/*
 * Elderly Dialer website logic.
 * You normally don't need to edit this file:
 * settings are in config.js, wording in lang/en.json and lang/ar.json.
 */
(function () {
  "use strict";

  var CONFIG = window.SITE_CONFIG || {};
  var LANGS = ["en", "ar"];
  var STORAGE_KEY = "ed-lang";
  var cache = {};
  var current = null;
  var strings = {};

  /* ---------- Icons for the feature cards (name -> SVG path) ---------- */
  var ICONS = {
    faces: '<rect x="3" y="3" width="8" height="8" rx="2"/><rect x="13" y="3" width="8" height="8" rx="2"/><rect x="3" y="13" width="8" height="8" rx="2"/><rect x="13" y="13" width="8" height="8" rx="2"/>',
    missed: '<circle cx="12" cy="12" r="8.5"/><path d="M12 7.5v5l3 2"/><circle cx="19" cy="5" r="2.5" fill="currentColor" stroke="none"/>',
    sections: '<path d="M4 6h16M4 12h16M4 18h10"/>',
    dialpad: '<circle cx="6" cy="5" r="1.6"/><circle cx="12" cy="5" r="1.6"/><circle cx="18" cy="5" r="1.6"/><circle cx="6" cy="11" r="1.6"/><circle cx="12" cy="11" r="1.6"/><circle cx="18" cy="11" r="1.6"/><circle cx="6" cy="17" r="1.6"/><circle cx="12" cy="17" r="1.6"/><circle cx="18" cy="17" r="1.6"/><circle cx="12" cy="22" r="0.6"/>',
    call: '<path d="M5 4h3.5l1.8 4.5-2.3 1.4a11 11 0 0 0 6.1 6.1l1.4-2.3L20 15.5V19a2 2 0 0 1-2 2A16 16 0 0 1 3 6a2 2 0 0 1 2-2z"/>',
    add: '<circle cx="10" cy="8" r="4"/><path d="M3 20c0-3.5 3-6 7-6s7 2.5 7 6"/><path d="M19 8v6M16 11h6"/>',
    caregiver: '<circle cx="12" cy="12" r="3"/><path d="M12 2.5v3M12 18.5v3M2.5 12h3M18.5 12h3M5.3 5.3l2.1 2.1M16.6 16.6l2.1 2.1M5.3 18.7l2.1-2.1M16.6 7.4l2.1-2.1"/>',
    language: '<circle cx="12" cy="12" r="9"/><path d="M3 12h18M12 3c2.5 2.6 3.8 5.6 3.8 9s-1.3 6.4-3.8 9c-2.5-2.6-3.8-5.6-3.8-9S9.5 5.6 12 3z"/>',
    privacy: '<path d="M12 3l7.5 3v5.5c0 4.6-3.2 8.2-7.5 9.5-4.3-1.3-7.5-4.9-7.5-9.5V6z"/><path d="M8.5 12l2.5 2.5 4.5-5"/>'
  };

  function icon(name) {
    var body = ICONS[name] || ICONS.faces;
    return '<svg viewBox="0 0 24 24" aria-hidden="true" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">' + body + "</svg>";
  }

  /* ---------- Helpers ---------- */
  function $(id) { return document.getElementById(id); }

  function get(obj, path) {
    return path.split(".").reduce(function (o, k) { return o == null ? undefined : o[k]; }, obj);
  }

  function esc(s) {
    return String(s == null ? "" : s)
      .replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");
  }

  function pickLanguage() {
    var fromUrl = new URLSearchParams(location.search).get("lang");
    if (LANGS.indexOf(fromUrl) > -1) return fromUrl;
    try {
      var saved = localStorage.getItem(STORAGE_KEY);
      if (LANGS.indexOf(saved) > -1) return saved;
    } catch (e) { /* private mode */ }
    if (LANGS.indexOf(CONFIG.defaultLanguage) > -1) return CONFIG.defaultLanguage;
    var nav = (navigator.languages && navigator.languages[0]) || navigator.language || "en";
    return nav.toLowerCase().indexOf("ar") === 0 ? "ar" : "en";
  }

  function loadLanguage(lang) {
    if (cache[lang]) return Promise.resolve(cache[lang]);
    return fetch("lang/" + lang + ".json", { cache: "no-cache" })
      .then(function (r) {
        if (!r.ok) throw new Error("lang/" + lang + ".json: HTTP " + r.status);
        return r.json();
      })
      .then(function (data) { cache[lang] = data; return data; });
  }

  /* ---------- Rendering ---------- */
  function applyStrings() {
    document.querySelectorAll("[data-i18n]").forEach(function (el) {
      var v = get(strings, el.getAttribute("data-i18n"));
      if (typeof v === "string") el.textContent = v;
    });
    document.querySelectorAll("[data-i18n-aria]").forEach(function (el) {
      var v = get(strings, el.getAttribute("data-i18n-aria"));
      if (typeof v === "string") el.setAttribute("aria-label", v);
    });
    if (strings.meta) {
      document.title = strings.meta.title || document.title;
      var d = document.querySelector('meta[name="description"]');
      if (d && strings.meta.description) d.setAttribute("content", strings.meta.description);
    }
  }

  function renderPrinciples() {
    var items = get(strings, "principles.items") || [];
    var colors = ["green", "red", "teal", "amber"];
    $("principleList").innerHTML = items.map(function (it, i) {
      return '<div class="principle principle-' + colors[i % colors.length] + '">' +
        '<span class="principle-num">' + (i + 1) + "</span>" +
        "<h3>" + esc(it.title) + "</h3><p>" + esc(it.text) + "</p></div>";
    }).join("");
  }

  function renderFeatures() {
    var items = get(strings, "features.items") || [];
    $("featureList").innerHTML = items.map(function (it) {
      return '<article class="feature">' +
        '<span class="feature-icon icon-' + esc(it.icon) + '">' + icon(it.icon) + "</span>" +
        "<h3>" + esc(it.title) + "</h3><p>" + esc(it.text) + "</p></article>";
    }).join("");
  }

  function renderScreenshots() {
    var list = CONFIG.screenshots || [];
    var captions = get(strings, "screenshots.captions") || {};
    var section = $("screenshots");
    section.hidden = list.length === 0;
    $("shotList").innerHTML = list.map(function (s) {
      var src = (current === "ar" && s.fileAr) ? s.fileAr : s.file;
      var cap = captions[s.id] || "";
      return '<figure class="shot">' +
        '<div class="shot-frame"><img src="' + esc(src) + '" alt="' + esc(cap) + '" loading="lazy" width="540" height="1230"></div>' +
        "<figcaption>" + esc(cap) + "</figcaption></figure>";
    }).join("");
  }

  function youtubeId(url) {
    if (!url) return "";
    var m = String(url).match(/(?:youtu\.be\/|v=|embed\/|shorts\/|live\/)([A-Za-z0-9_-]{11})/);
    if (m) return m[1];
    return /^[A-Za-z0-9_-]{11}$/.test(url) ? url : "";
  }

  function renderVideos() {
    // Show only the videos for the current language ("all" or no lang = both).
    var videos = (CONFIG.videos || []).filter(function (v) {
      var lang = String(v.lang || "all").toLowerCase();
      return youtubeId(v.youtube) && (lang === "all" || lang === current);
    });
    var show = CONFIG.showVideos === true && videos.length > 0;
    $("videos").hidden = !show;
    document.querySelectorAll("[data-videos-only]").forEach(function (el) { el.hidden = !show; });
    if (!show) return;

    var titles = get(strings, "videos.titles") || {};
    var playLabel = get(strings, "videos.play") || "Play";
    $("videoList").innerHTML = videos.map(function (v) {
      var id = youtubeId(v.youtube);
      var title = titles[v.id] || "";
      // Light placeholder: the real YouTube player loads only when tapped (fast page).
      return '<figure class="video">' +
        '<button type="button" class="video-poster" data-yt="' + id + '" aria-label="' + esc(playLabel + ": " + title) + '">' +
        '<img src="https://i.ytimg.com/vi/' + id + '/hqdefault.jpg" alt="" loading="lazy">' +
        '<span class="video-play"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M8 5v14l11-7z" fill="currentColor"/></svg></span>' +
        "</button><figcaption>" + esc(title) + "</figcaption></figure>";
    }).join("");
  }

  function renderSteps() {
    var steps = get(strings, "start.steps") || [];
    $("stepList").innerHTML = steps.map(function (s, i) {
      return '<li class="step"><span class="step-num">' + (i + 1) + "</span>" +
        "<div><h3>" + esc(s.title) + "</h3><p>" + esc(s.text) + "</p></div></li>";
    }).join("");
    var reqs = get(strings, "start.requirements") || [];
    $("requirementList").innerHTML = reqs.map(function (r) { return "<li>" + esc(r) + "</li>"; }).join("");
  }

  function applyConfig() {
    document.querySelectorAll("[data-apk-link]").forEach(function (a) {
      a.href = CONFIG.apkUrl || CONFIG.sourceCodeUrl || "#";
    });
    document.querySelectorAll("[data-config]").forEach(function (el) {
      var v = CONFIG[el.getAttribute("data-config")];
      if (v != null) el.textContent = v;
    });
    document.querySelectorAll("[data-config-href]").forEach(function (el) {
      var v = CONFIG[el.getAttribute("data-config-href")];
      if (v) el.href = v;
    });

    var playUrl = (CONFIG.googlePlayUrl || "").trim();
    document.querySelectorAll("[data-play-link]").forEach(function (a) {
      if (playUrl) {
        a.href = playUrl;
        a.classList.remove("is-inactive");
        a.setAttribute("target", "_blank");
        a.setAttribute("rel", "noopener");
      } else {
        a.href = "#";
        a.classList.add("is-inactive");
      }
    });
  }

  /* ---------- Toast ("Coming soon") ---------- */
  var toastTimer;
  function showToast(text) {
    var t = $("toast");
    t.textContent = text;
    t.classList.add("is-visible");
    clearTimeout(toastTimer);
    toastTimer = setTimeout(function () { t.classList.remove("is-visible"); }, 2600);
  }

  /* ---------- Language switch ---------- */
  function setLanguage(lang) {
    return loadLanguage(lang).then(function (data) {
      current = lang;
      strings = data;
      var html = document.documentElement;
      html.lang = lang;
      html.dir = lang === "ar" ? "rtl" : "ltr";
      try { localStorage.setItem(STORAGE_KEY, lang); } catch (e) { /* ignore */ }

      applyStrings();
      renderPrinciples();
      renderFeatures();
      renderScreenshots();
      renderVideos();
      renderSteps();
      document.body.classList.remove("is-loading");
    });
  }

  function bindEvents() {
    $("langToggle").addEventListener("click", function () {
      setLanguage(current === "ar" ? "en" : "ar");
    });

    document.addEventListener("click", function (e) {
      var play = e.target.closest("[data-play-link].is-inactive");
      if (play) {
        e.preventDefault();
        showToast(get(strings, "hero.comingSoon") || "Coming soon");
        return;
      }
      var poster = e.target.closest(".video-poster");
      if (poster) {
        var id = poster.getAttribute("data-yt");
        var frame = document.createElement("iframe");
        frame.src = "https://www.youtube-nocookie.com/embed/" + id + "?autoplay=1&rel=0&playsinline=1&hl=" + current;
        frame.title = poster.getAttribute("aria-label") || "YouTube video";
        frame.allow = "accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture";
        frame.allowFullscreen = true;
        poster.replaceWith(frame);
      }
    });

    function scrollShots(dir) {
      var track = $("shotList");
      var step = track.clientWidth * 0.8;
      // In RTL, "next" moves left visually.
      var rtl = document.documentElement.dir === "rtl";
      track.scrollBy({ left: (rtl ? -dir : dir) * step, behavior: "smooth" });
    }
    $("shotPrev").addEventListener("click", function () { scrollShots(-1); });
    $("shotNext").addEventListener("click", function () { scrollShots(1); });
  }

  /* ---------- Start ---------- */
  applyConfig();
  bindEvents();
  setLanguage(pickLanguage()).catch(function (err) {
    console.error("Could not load language file.", err);
    document.body.classList.remove("is-loading");
  });
  // Safety net: never leave the page hidden.
  setTimeout(function () { document.body.classList.remove("is-loading"); }, 2500);
})();
