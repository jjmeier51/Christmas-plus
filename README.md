# Christmas+ 🎄

A holiday-themed app for **Amazon Fire TV** (it also works on Android TV / Google TV).
It brings together Christmas movies, TV specials, series, music videos and yule logs from many
streaming services. Christmas+ doesn't play or store any video: choosing a title opens it in the
official app (Netflix, Disney+, YouTube and so on).

## What's in it

- **Home** — a featured title, then rows: My List, Classics, Animated & Kids, Family, Romance,
  Comedy, TV Specials, Series, Free to Watch, 24/7 Holiday Channels, Music & Yule Logs, and one
  row per service.
- **Movies / TV & Specials / Free / Music & Yule Logs / My List** sections.
- **Search** by title, service, genre or year, with quick searches (Santa, Grinch, Scrooge…).
- **Title pages** with a "Watch on …" button for each service that has it, plus "Add to My List".
- **Settings → My Services**: mark the services you pay for. They're listed first, and you can
  hide everything you can't watch.
- A Christmas countdown, falling snow (can be turned off), and festive styling throughout.

Services: Netflix, Prime Video, Disney+, Hulu, HBO Max, Peacock, Paramount+, Apple TV, and the
free YouTube, Tubi and Pluto TV.

## Installing on a Fire TV

The app isn't in the Amazon Appstore, so it's installed ("sideloaded") as an APK file.

1. On the Fire TV: **Settings → My Fire TV → Developer Options**.
   - If you don't see Developer Options: **Settings → My Fire TV → About**, highlight your device
     name, and press the center button 7 times.
   - Turn on **Apps from Unknown Sources** (or, on newer models, **Install unknown apps** →
     allow **Downloader**).
2. Install the free **Downloader** app (by AFTVnews) from the Appstore.
3. Open Downloader and enter the code **2675612** (or the address
   `https://github.com/jjmeier51/Christmas-plus/releases/download/latest/ChristmasPlus.apk`).
   It always downloads the newest build from the `main` branch.
4. Choose **Install**. Christmas+ then appears under **Your Apps & Channels**; you can move it to
   the front of the home row.

Each new build installs over the old one, and your settings and My List are kept.

## Apple TV version

The `appletv/` folder holds the same app for Apple TV (SwiftUI, tvOS 17 or newer). It reads the
same `catalog.json`, so new titles show up on both. GitHub builds it on every change and saves
screenshots from the Apple TV simulator (Actions → "Build Apple TV app").

Apple doesn't allow installing apps from a link the way Fire TV does, so there are two ways in:

- **From a Mac (free):** install Xcode and XcodeGen (`brew install xcodegen`), then run
  `cd appletv && xcodegen && open ChristmasPlus.xcodeproj`. On the Apple TV, open
  **Settings → Remotes and Devices → Remote App and Devices** so the Mac can pair with it, pick the
  Apple TV as the run destination in Xcode, sign in with your Apple ID under *Signing &
  Capabilities*, and press Run. With a free Apple ID the app stops opening after 7 days and needs
  to be run from Xcode again; with a paid Apple Developer account it lasts a year.
- **TestFlight (best for family, needs a paid Apple Developer account):** upload a build to App
  Store Connect and invite family members by email. They install Apple's free **TestFlight** app
  on their Apple TV, accept the invite, and get updates automatically. Each build lasts 90 days.

Opening titles: the app tries each service's own link first, then its Apple TV app. Some apps
only open to their home screen, in which case Christmas+ shows which title to search for.

## Updating the content

The titles live in `app/src/main/assets/catalog.json`, which is generated from the research files
in `catalog/sources/` by:

```bash
python3 tools/build_catalog.py           # rebuild catalog.json
python3 tools/build_catalog.py --check   # validate only
```

The app also checks the copy of `catalog.json` on the `main` branch each time it starts. So once a
catalog update is merged to `main`, the TV picks it up on the next launch, without reinstalling.

What's streaming where changes all the time (especially licensed films), so the catalog should be
refreshed each season. Each entry in `catalog/sources/` records where its link was checked.
`catalog/featured.txt` chooses the titles that rotate through the home-screen banner.

## How "Watch" works

`launch/StreamLauncher.kt` sends the title's link to the service's app on the TV:

1. If the app isn't installed, the title page offers to open the Appstore to get it.
2. It tries the service's deep link (Netflix and YouTube have special formats).
3. If the app won't take the link, it opens the app's home screen and tells you which title to
   search for.

How well deep links work depends on each app. Netflix, YouTube, Disney+ and Tubi usually go straight
to the title; others may only open the app.

## Building

Built automatically by GitHub Actions (`.github/workflows/build.yml`) on every push. The APK can be
downloaded from the run's **Artifacts**. To build locally you need the Android SDK and JDK 17:

```bash
./gradlew assembleRelease     # -> app/build/outputs/apk/release/app-release.apk
```

The app is signed with `app/debug.keystore`, a throwaway key committed on purpose so every build
has the same signature and can be installed over the previous one. It isn't a secret and shouldn't
be used for anything else.

Tech: Kotlin, Jetpack Compose for TV (`androidx.tv:tv-material`), kotlinx.serialization, Coil.
