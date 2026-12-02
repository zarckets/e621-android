# E621 for Android

an unofficial android client for [e621.net](https://e621.net), written in kotlin with jetpack compose. no webview, no wrapper around the site, it talks to `posts.json` directly and renders everything natively.

not affiliated with e621 or its staff. it is your own api key and your own account

# What is this?

Basically, a E621, but for Android.

## Contact

https://t.me/zarckets

## what works so far

- infinite feed with order + date filters, and a blacklist that supports `*` / `?` wildcards
- post view: pinch/double-tap zoom, gif and webm playback, voting, favouriting, tag cloud, comments, pools
- comic reader: swipe or scrub through a pool, and it remembers where you stopped
- search with live tag suggestions, recent searches and popular tags grouped by category
- favourites, artist pages, watched tags with background checks and notifications
- sign in with an api key for favourites/votes/comments; browse anonymously otherwise (anonymous mode hides `young*`, `cub` and friends on its own)
- first-run setup for ratings, safe mode and a starting blacklist
- material 3 expressive ui, light/dark/dynamic colour, reduced motion honoured

## screenshots

| feed | post | search | settings | profile |
| --- | --- | --- | --- | --- |
| ![](docs/screenshots/01-feed.png) | ![](docs/screenshots/02-post.png) | ![](docs/screenshots/03-search.png) | ![](docs/screenshots/04-settings.png) | ![](docs/screenshots/05-profile.png) |


## building

you need the android sdk + jdk 17 or newer. no android studio required, gradlew does everything.

1. clone the repo
2. create `local.properties` in the root folder:

```
sdk.dir=C:/Users/you/AppData/Local/Android/Sdk
```

3. build:

```
gradlew.bat assembleDebug
```

the apk ends up in `app/build/outputs/apk/debug/`

4. install on a phone:

```
adb install -r app\build\outputs\apk\debug\app-debug.apk
```

tests run with `gradlew.bat testDebugUnitTest` (147 of them, pure jvm, no device needed)

## notes

- min sdk 26, target 37, single `:app` module
- the release build reuses the debug keystore on purpose: it updates the installed app in place, so settings, watched tags and the api key survive. swap in a real keystore before any store upload
- e621 allows two requests per second per account/ip, so every request goes through one shared rate limiter
- no tracking, no analytics, no crash reporting. diagnostics stay on the device until you press "share log" yourself
- `desktop/` is a separate compose-multiplatform build of the same data layer, not part of the android app

## roadmap (roughly)

- replying to comments
- tablet layout
- baseline profile so the first scroll is warmer

## license

code: do whatever. e621's own logo and artwork belong to their authors; the logo is used here to point at the site it is a client for