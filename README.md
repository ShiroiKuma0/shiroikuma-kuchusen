<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="120" alt="白い熊 空中線 icon" />

# 白い熊 空中線

**A podcast & media player redrawn from the ground up in black and yellow, with every filter on the page, themable live, backing itself up in one file — by hand or on command.**

A fork of [Podcini.A](https://github.com/XilinJia/Podcini.A) with **major additions**: a complete redesign of every page, a Home page, filters that unfold on the page instead of in dialogs, a live theming page where every kind of item has its own colour, its own file and share dialogs, a library made for the car, podcasts that need a login, a one-file category backup that includes the whole listening database, an automation interface that lets a sister app trigger that backup headlessly, a data door that hands the whole backup to a caller it can identify — so a wiped phone can be put back — and a black-yellow line-art identity.

Installs **side-by-side** with Podcini.A (app id `shiroikuma.kuchusen`).

**📥 Latest release: [`12.29.3+2026-12-24.12-51.gab0d2a73+011`](https://github.com/ShiroiKuma0/shiroikuma-kuchusen/releases/latest)** — [all releases & APK downloads »](https://github.com/ShiroiKuma0/shiroikuma-kuchusen/releases)

</div>

---

## 🖤 Redrawn from the ground up — black and yellow

The blurred covers and grey sheets are gone. Every page sits on true black, every button is an outlined pill, and every icon is coloured by what it does, so a menu is read by colour before it is read by word. The app opens on a **Home** page — “Continue”, “New episodes”, “Podcasts” and “Add podcast”. The podcast page has a head that folds away as you scroll, the player and the episode page have controls you can tell apart, and queues are cards you drag by a handle. The launcher icon, the startup screen, the toasts and the widget all follow.

## 🔎 Filters on the page, not in dialogs

One way to narrow a list, everywhere: a search field with a live count, a coloured bar that shows how many episodes are new, in progress or played, a row of tokens for what is switched on, and all groups unfolding in place. The podcast page, Facets, Search, Online search, the Library and Queues all work this way, and Statistics and History choose their period — all time, this month, this year, or from one month to another — in a row on the page.

## 🎨 Live whole-app theming — the 白い熊 空中線 UI page

One page themes everything, live. Each kind of item — button text, menu icon, tab frame, episode state — has a colour of its own; sizes and fonts are set beside it, with external `.ttf`/`.otf` import. Folding sections with previews, an index you can rearrange and a search field keep the page quick to use, and any colour can be reset alone or all at once. The language of the app is chosen here too: Japanese, English or simplified Chinese, with a complete Japanese translation of the whole app. Long-press the drawer’s settings line to jump straight to the page.

## 🎧 Playback and podcasts that just work

Podcasts that stood still at 0:00 on Huawei’s EMUI now play, because the app decodes the audio itself. Playback errors name the episode and the reason in plain words. A podcast is added by name or by pasting its address; a feed that needs a **login** asks for it and uses it only with the podcast’s own servers, and sharing warns you before a private address leaves the phone.

## 🗂️ Its own file and share dialogs

Choosing a file or a directory no longer throws you into the system’s picker: one dialog in the app’s own look serves every export, import, font and local podcast, with recent directories, five ways to show a list and a search by name, tag or pattern. Sharing has a dialog of its own too. Hold an app and drag it to where you want it, give any pill another name, icon or colour, and add **direct targets** inside other apps, so that a link goes straight to one chat.

## 🚗 A library made for the car

Android Auto and other media browsers find four tabs: “Continue listening”, “New episodes”, “Downloaded”, and “Queues and podcasts”. Each episode carries how far you heard it, titles can be searched, and lists follow what changes on the phone. An episode chosen in the car goes on where you left it.

## 📦 Export / Import — the whole app in one file, by category

The “Export / Import” section of the UI page backs the app up into a single ZIP: **Subscribed feeds, Database, Colours, Typography & fonts, Shape & borders, App settings** — all preselected. Settings travel as plain per-category JSON (plus your imported fonts); the **Database** category carries a transactionally consistent snapshot of the listening database itself — episodes, play positions, queues, ratings — so one file is a real restore point, not a settings dump. Every archive is decompressed again as it is written and checked entry by entry, so an export either produces a backup that reads back or refuses out loud — it never reports success on a file that cannot be restored. Set an export directory once and the page answers "Last export: …" every time it opens; settings imports merge (never wipe) and skip feeds you already have, while a restored database takes effect on the restart the app then insists on.

## 🤖 Backup on command — headless

The app answers a broadcast from a sister automation app and exports itself with no UI at all: it writes the same one ZIP, optionally into a directory the caller names, reports progress as **real counts** while it works (`Category 3/6 — Colours`, `Database 24.0 MB / 61.3 MB` — never a meaningless percentage), and replies with the written path, its exact byte size and the category count. It runs in a foreground service with a wakelock, because a real library's database snapshot takes minutes and nothing shorter-lived survives that; a 中止 from the panel unwinds it at the next file boundary and leaves the backup directory exactly as it was found. The switch ships **on** and sits inside the Export/Import section where backup lives, with an optional token underneath it for when you want callers to prove themselves.

## 🚪 The data door — restoring a wiped phone

A second, stricter entrance exists for the app that rebuilds a phone from nothing. It hands the whole backup over a file descriptor the caller opened — never a path — and it will only talk to a caller it can name, whose uid the kernel confirms and whose signing certificate matches a pinned fingerprint. That is what lets your subscriptions, play positions and queues come back on a freshly wiped device, where no token has ever been pasted and nothing has been configured yet. Restores land on disk before the app reports success, so a backup that says it worked did.

---

## Built on Podcini.A

A fork of [Podcini.A](https://github.com/XilinJia/Podcini.A) by XilinJia (app id `shiroikuma.kuchusen`, so it coexists with the official build). Podcini.A is an open-source, extensible podcast and media instrument handling podcasts, local media, and external source providers — all of its functionality is inherited here. The code remains under [GPL-3.0](LICENSE).

## Building

```bash
git clone git@github.com:ShiroiKuma0/shiroikuma-kuchusen.git
cd shiroikuma-kuchusen
# needs JDK 21 and the Android SDK (platform 37.2, build-tools 37.0.0, NDK 30.0.16248370)
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew buildFork
```

`buildFork` assembles the signed arm64-v8a `free` release APK as `shiroikuma-kuchusen_<version>_arm64-v8a.apk`, whose version names the upstream commit it stands on — the build counter zero-padded to three digits, so builds sort in order — and bumps the counter. Development happens on the `custom` branch; `main` mirrors upstream.
