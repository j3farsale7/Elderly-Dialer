/*
 * ============================================================
 *  Elderly Dialer website: SETTINGS
 * ============================================================
 *  This is the only file you need for switches and links.
 *  Wording lives in lang/en.json and lang/ar.json.
 *
 *  Edit on GitHub: open this file, click the pencil icon,
 *  change a value, then "Commit changes". The site updates
 *  about a minute later.
 *
 *  Rules: keep the quotes "" around text, and keep the commas
 *  at the end of lines.
 * ============================================================
 */
window.SITE_CONFIG = {

  // ---------- Download (APK) ----------
  // This link always gives the newest APK from GitHub Releases,
  // as long as the file in the release is named app-release.apk.
  apkUrl: "https://github.com/j3farsale7/Elderly-Dialer/releases/latest/download/app-release.apk",

  // Small facts shown under the buttons.
  version: "1.0",
  apkSize: "46 MB",

  // ---------- Google Play ----------
  // Leave "" (empty) while the app is not on Google Play:
  // the button stays visible but grey, and shows "Coming soon" when tapped.
  // To turn it on, paste the Play Store link between the quotes, e.g.
  // "https://play.google.com/store/apps/details?id=com.example.elderlydialer"
  googlePlayUrl: "",

  // ---------- Language ----------
  // "auto" follows the visitor's phone/browser language.
  // Use "en" or "ar" to force one.
  defaultLanguage: "auto",

  // ---------- Screenshots ----------
  // Put image files in the images/screenshots/ folder.
  // "id" links to the caption in lang/en.json and lang/ar.json
  // (under "screenshots" > "captions").
  // "fileAr" is optional: an Arabic version of the same screen,
  // shown when the site is in Arabic.
  // To remove a screenshot, delete its whole line.
  screenshots: [
    { id: "home",     file: "images/screenshots/01-home.webp" },
    { id: "recent",   file: "images/screenshots/02-recent.webp" },
    { id: "dialpad",  file: "images/screenshots/03-dialpad.webp" },
    { id: "incoming", file: "images/screenshots/04-incoming.webp" },
    { id: "incall",   file: "images/screenshots/05-incall.webp" },
    { id: "add",      file: "images/screenshots/06-add-contact.webp" },
    { id: "search",   file: "images/screenshots/07-search.webp" },
    { id: "settings", file: "images/screenshots/08-settings.webp" },
    { id: "modes",    file: "images/screenshots/09-modes.webp" }
  ],

  // ---------- Videos ----------
  // Set showVideos to true to show the Videos section.
  // Upload each video to YouTube (Public or Unlisted), then paste
  // its link below. Titles are in the language files under
  // "videos" > "titles", matched by "id".
  showVideos: false,
  videos: [
    { id: "intro", youtube: "https://www.youtube.com/watch?v=VIDEO_ID" }
  ],

  // ---------- Links ----------
  sourceCodeUrl: "https://github.com/j3farsale7/Elderly-Dialer",
  portfolioUrl: "https://jaafarsaleh.dev"
};
