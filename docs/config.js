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
  // its link below (Shorts links work as they are).
  //   id:      links to the title in lang/en.json and lang/ar.json
  //            (under "videos" > "titles").
  //   lang:    "en" = shown only on the English site,
  //            "ar" = shown only on the Arabic site,
  //            "all" = shown on both.
  //   youtube: the YouTube link.
  // To remove a video, delete its whole line.
  showVideos: true,
  videos: [
    // { id: "intro", lang: "all", youtube: "https://www.youtube.com/watch?v=VIDEO_ID" },

    // English videos
    { id: "video1", lang: "en", youtube: "https://youtube.com/shorts/pLP-BGXFn8E" },  // Every family has a tech guy… then Grandma needed me
    { id: "video2", lang: "en", youtube: "https://youtube.com/shorts/1tEt9BMzsOY" },  // Grandma called the butcher by mistake… and ordered meat
    { id: "video3", lang: "en", youtube: "https://youtube.com/shorts/Kmqigyw_FQM" },  // I searched Google Play for Grandma… not one worked
    { id: "video4", lang: "en", youtube: "https://youtube.com/shorts/WXaMlmFJIdM" },  // I'd never built an app… I learned for Grandma's smile
    { id: "video5", lang: "en", youtube: "https://youtube.com/shorts/mmTIF1z7Snw" },  // Why is this app free? What's the catch?
    { id: "video6", lang: "en", youtube: "https://youtube.com/shorts/SsEuZmYxfZM" },  // His glasses need glasses… one tap fixes it 👓
    { id: "video7", lang: "en", youtube: "https://youtube.com/shorts/ZYLHxEdn3UE" },  // Race: who can add a contact faster? ⏱️
    { id: "video8", lang: "en", youtube: "https://youtube.com/shorts/HUdDitFDZ14" },  // Grandma shouldn't learn the phone. It should learn her 👓
    { id: "video9", lang: "en", youtube: "https://youtube.com/shorts/JmoC6f-gYp8" },  // 3 missed calls… and Grandma never saw them 📵
    { id: "video10", lang: "en", youtube: "https://youtube.com/shorts/WGcDCfIbBhY" },  // My phone still rings… but now for a better reason ❤️

    // Arabic videos
    { id: "video1", lang: "ar", youtube: "https://youtube.com/shorts/ue-Z9lE16QY" },  // كل عيلة فيها تقني… وستّي احتاجتني
    { id: "video2", lang: "ar", youtube: "https://youtube.com/shorts/WZJwodBrOPE" },  // ستّي اتصلت باللحّام بالغلط… وطلبت كيلو لحمة
    { id: "video3", lang: "ar", youtube: "https://youtube.com/shorts/5ChNeE55k_A" },  // دوّرت بـ Google Play على تطبيق لستّي… ولا واحد
    { id: "video4", lang: "ar", youtube: "https://youtube.com/shorts/FCAgaAphRNY" },  // ما عمري عملت تطبيق… بس عملتو مشان ضحكة ستّي
    { id: "video5", lang: "ar", youtube: "https://youtube.com/shorts/aUaTayBhNoM" },  // ليش التطبيق ببلاش؟ وين اللعبة؟
    { id: "video6", lang: "ar", youtube: "https://youtube.com/shorts/KelmDlZV5BQ" },  // نضّاراتو بدها نضّارات… والحل بكبسة وحدة 👓
    { id: "video7", lang: "ar", youtube: "https://youtube.com/shorts/dXmE63P_Jf8" },  // سباق: مين بيضيف رقم أسرع؟ ⏱️
    { id: "video8", lang: "ar", youtube: "https://youtube.com/shorts/b_AkwIfmcck" },  // ستّي ما لازم تتعلّم التلفون… التلفون لازم يتعلّمها 👓
    { id: "video9", lang: "ar", youtube: "https://youtube.com/shorts/70FLq0B3lCU" },  // خالتي اتصلت 3 مرّات… وستّي ما شافت ولا وحدة 📵
    { id: "video10", lang: "ar", youtube: "https://youtube.com/shorts/IpoVWfyWX94" }   // تلفوني لسّا بيرن… بس هلّق لسبب تاني ❤️
  ],

  // ---------- Links ----------
  sourceCodeUrl: "https://github.com/j3farsale7/Elderly-Dialer",
  portfolioUrl: "https://jaafarsaleh.dev"
};
