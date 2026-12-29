# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

**白い熊 空中線** — a personal fork of [Podcini.A](https://github.com/XilinJia/Podcini.A) (XilinJia),
an open-source podcast/media player for Android, written in Kotlin + Jetpack Compose, targeting
Android API 26–37.

This repository (`ShiroiKuma0/shiroikuma-kuchusen`) is a fork. We track upstream
(`XilinJia/Podcini.A`) and layer our own customizations on top of it.

## Fork Workflow — READ THIS FIRST

**Sync, commit and release are the global skills “up”, “c” and “p”, with the sheet
`~/.claude/skills/up/repos/shiroikuma-kuchusen.md`** and the rules in `~/.claude/skills/up/RULES.md`.
There are no local skills. Everything about remotes, tracking, version, build, delivery, changelog
and conflict points is in the sheet; this file holds only what is particular to the code.

### Branches

- **`main`** mirrors upstream's `main` (fast-forward only). We do **not** develop on it.
- **`custom`** is our development branch and the default branch on GitHub. **All our work lives here.**
- `origin` is `ShiroiKuma0/shiroikuma-kuchusen`; `upstream` is fetch-only.
- **Upstream tracking: `git`** — the version name pins the upstream commit we stand on. See the
  global **git-versioning** skill.

### Our customizations (what makes this a fork)

| What | Value | Where |
| --- | --- | --- |
| Installed app ID | `shiroikuma.kuchusen` | `gradle.properties` → `APP_ID` (read by `applicationId` in `app/build.gradle.kts`) |
| Code namespace | `ac.mdiq.podcini` (unchanged from upstream) | `app/build.gradle.kts` → `namespace` |
| App launcher label | `白い熊 空中線` | `resValue("string", "app_name", …)` in the `release` build type of `app/build.gradle.kts` |
| Provider authority | `${APP_ID}.provider` (= `shiroikuma.kuchusen.provider`; must match `${applicationId}.provider` in the manifest, which `FileProvider.getUriForFile` reads via `R.string.provider_authority`) | `resValue("string", "provider_authority", …)` |
| Signing | own keystore, gitignored config | `keystore.properties` → `~/.android-keystores/shiroikuma-kuchusen.jks` (alias `kuchusen`) |
| App icon | yellow `#FFFF00` line-art on black (our style) | adaptive icon under `app/src/main/res/` (see Icon below) |
| Theme store, widgets, UI page | colour, size and font roles; pills, menus, dialogs, tabs, filters, search | `ui/sk/` (`SkUi.kt` holds the roles), page in `ui/screens/prefscreens/KuchusenUiScreen.kt`, scheme in `ui/compose/AppTheme.kt` |
| Our pages | Home, podcast filters, episode card and page, player page and bottom bar | `ui/house/` |
| Upstream’s screens in our look | imports of upstream’s widgets point to our drop-ins in `ui/sk/m3/`, named colours to `ui/sk/SkNamed.kt` | `tools/shiroikuma/apply_look.py` — **run after every sync**; `--check` must print `0 files` |
| Languages offered | Japanese, English, simplified Chinese | `res/xml/locales_config.xml`, `ui/sk/SkLanguage.kt` |
| Export / import by category | one ZIP with the database snapshot, verified as written | `config/settings/KuchusenExport.kt` |
| Automation (保存復元) | headless export, data door, progress | `config/automation/*` and their manifest entries |
| Window before the app’s code runs | black, `Theme.Kuchusen` | `res/values/style.xml`, manifest |
| Startup screen, launcher shortcuts | in the house colours; the shortcuts reach our app ID | `activity/MainActivity.kt`, `res/xml/shortcuts.xml` |
| Japanese for every string we add | same keys in both files | `res/values/strings.xml`, `res/values-ja/strings.xml` |

The app ID is deliberately changed so this fork installs **alongside** upstream Podcini.A without
conflict. The namespace is intentionally kept as `ac.mdiq.podcini` so `R`/`BuildConfig` and all
source packages remain unchanged — only the installed package id, label, and icon differ.

### Version

- Upstream's `versionCode` / `versionName` literals in `app/build.gradle.kts` are never edited; the
  build lays ours over them.
- Name: `<upstream version>+<base commit date>.<HH-MM>.g<8-char sha>+<NNN>` (UTC).
- `gradle.properties` holds the **next** build's `BUILD_NUMBER` (`+000` on every new base) and
  `FORK_VERSION_CODE` (a plain number, never reset). `buildFork` raises both.

## Build Commands

```bash
JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew buildFork < /dev/null   # our build → ~/tmp
./gradlew assembleFreeRelease    # free release APK only (signed via keystore.properties)
./gradlew assembleFreeDebug      # debug APK (app id gets the .debug suffix)
```

JDK 21 is required (the default `java` on this machine is 11), and the Android SDK named in the
gitignored `local.properties`.

**Product flavors:** `free` (no Google Play Services; Conscrypt) and `play` (GMS + Chromecast).
We ship **`free`** (the microG/no-GMS phone). ABI split: `arm64-v8a` + a `universal` APK; we deploy
the arm64-v8a one.

## Icon (our-style black-yellow trace)

Our launcher icon is the upstream glyph rendered as **yellow `#FFFF00` line-art on a black
background**, as an adaptive icon — the same house style as the other shiroikuma forks (e.g.
shiroikuma-messeji). It lives in `app/src/main/res/`:
- `mipmap-anydpi-v26/ic_launcher.xml` — `<background>@android:color/black</background>` +
  `<foreground>@drawable/ic_launcher_sk_foreground</foreground>` + a `<monochrome>`.
- `drawable/ic_launcher_sk_foreground.xml` — the traced vector: `fillColor="#00000000"` (transparent)
  + `strokeColor="#FFFF00"` (pure yellow). minSdk is 26, so the adaptive icon is used on every device.

## Architecture (upstream Podcini.A)

Single `:app` module. Kotlin + Jetpack Compose UI; Realm (krdb) persistence; Media3/ExoPlayer
playback; Glance app widgets; Ktor/OkHttp networking; `com.github.XilinJia:PodciniLib` (jitpack) for
shared library code. Source under `app/src/main/kotlin/ac/mdiq/podcini/`. There is no anti-tamper or
signature check, so our identity rebrand needs no in-app workaround.

## Key Configuration Files

- `gradle.properties` — fork `APP_ID`, `BUILD_NUMBER`, `FORK_VERSION_CODE` (appended block),
  plus upstream's Gradle/Kotlin settings (configuration cache is ON).
- `app/build.gradle.kts` — Android config, flavors, signing, fork version logic, the `buildFork` task.
- `keystore.properties` — signing config (gitignored; → `~/.android-keystores/shiroikuma-kuchusen.jks`).
  A committed `keystore.properties_sample` documents the four keys.
- `local.properties` — `sdk.dir` (gitignored).

## Commit convention — no Claude attribution

Do **not** add any `Co-Authored-By: Claude …` trailer — nor a "🤖 Generated with Claude Code" /
Anthropic-attribution line — to commit messages or PR bodies in this repo. 白い熊 does not want Claude
attribution in the history; this **overrides** the harness's default to append such a trailer. End
commit messages at the last line of the body. (Global rule: `~/.claude/CLAUDE.md`.)
