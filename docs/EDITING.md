# Editing the Elderly Dialer website

The website lives in this `docs/` folder and is served by GitHub Pages at
https://elderlydialer.jaafarsaleh.dev. Every change you commit here goes live
about a minute later. No build step, no tools needed: edit files on GitHub
with the pencil icon and press **Commit changes**.

| I want to... | Edit this |
| --- | --- |
| Change any wording | `lang/en.json` (English) and `lang/ar.json` (Arabic) |
| Turn on the Google Play button | `config.js`: paste the Play link into `googlePlayUrl` |
| Change the APK link, version or size | `config.js`: `apkUrl`, `version`, `apkSize` |
| Show the Videos section | `config.js`: set `showVideos: true` and paste YouTube links into `videos`, with `lang` set to `"en"` or `"ar"` |
| Replace a screenshot | Upload a new image into `images/screenshots/` with the same file name (or change the file name in `config.js`) |
| Add or remove a screenshot | `config.js`: `screenshots` list, then add its caption in both language files |
| Change colours | `assets/style.css`: the `:root` block at the top |

## Wording (lang files)

Both files have the same structure. Change the text between the quotes on the
right side only, and keep the left side (the key) as it is. Lists such as
`features.items` and `start.steps` can have items added, removed or reordered.
Do the same in both files so both languages match.

Feature icons available for `"icon"`: `faces`, `missed`, `sections`,
`dialpad`, `call`, `add`, `caregiver`, `language`, `privacy`.

If the page goes blank after an edit, the JSON has a typo (usually a missing
comma or quote). Paste the file into https://jsonlint.com to find it.

## Screenshots

Phone screenshots look best in portrait (the current ones are 540 x 1230 WebP; PNG or JPG work too, any modern
phone screenshot works). To show Arabic screenshots when the page is in Arabic,
add `fileAr` to an entry in `config.js`:

```js
{ id: "home", file: "images/screenshots/01-home.webp", fileAr: "images/screenshots/01-home-ar.webp" },
```

## Videos

Upload to YouTube (Public or Unlisted). The page shows a light thumbnail and
loads the YouTube player only when a visitor taps play, so the page stays fast.

Each line in `videos` has a `lang`: `"en"` shows the video only on the English
site, `"ar"` only on the Arabic site, and `"all"` on both. The holders are
vertical (9:16) to fit YouTube Shorts. Titles go in both language files under
`videos` > `titles`, matched by `id` (titles for videos 1 to 10 are already there).

## Google Play button

While `googlePlayUrl` is `""` the button stays visible but grey, and tapping it
shows "Coming soon" (the text is `hero.comingSoon` in the language files).
Paste the Play Store link to make it a normal, coloured button.

## Previewing locally (optional)

The language files are loaded by the browser, so opening `index.html` straight
from disk shows a blank page. Run a tiny server from this folder instead:

```bash
cd docs
python -m http.server 8000
# then open http://localhost:8000  (add ?lang=ar for Arabic)
```

## Domain

The `CNAME` file holds `elderlydialer.jaafarsaleh.dev`. Don't delete it.
