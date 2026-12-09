> [!NOTE]
> **This is a community fork of [shub39/Rush](https://github.com/shub39/Rush) maintained by [@thejaustin](https://github.com/thejaustin).**
> It fixes bugs and restores features removed upstream. Releases are available at [thejaustin/Rush](https://github.com/thejaustin/Rush/releases).
> To follow the upstream project or report issues there, visit the [original repo](https://github.com/shub39/Rush).

## What this fork changes

I keep this fork close to upstream and merge new upstream releases when they land. Sometimes a fix I want isn't out upstream yet, or something I use got removed, so those changes live here. I build it on my phone with AI help, so expect the odd rough edge.

Last synced with upstream **7.5.4**. Fork versions look like `7.5.4-p1`: the upstream version plus my patch number.

| Area | Upstream 7.5.4 | This fork |
|---|---|---|
| Genius lyrics in GitHub builds | Needs a private API key that only the Play build has ([#317](https://github.com/shub39/Rush/issues/317) is still open) | Loads the song page in a built-in browser view on Android, no key needed. If that fails there's an "Open on Genius" button |
| False `[INSTRUMENTAL]` lyrics saved by older versions ([#313](https://github.com/shub39/Rush/issues/313)) | Stay saved | Fetched again the next time you open Genius lyrics |
| Chat share card | Removed | Kept |
| Share card fit option | Not available | Scale a card to fit across all text share card themes (including Quote, Couplet, Brat, Chat, and Messy), plus auto-fit inside fullscreen 9:16 exports |
| Lines on a share card | Always unlimited | Configurable Max Lines slider (2–16 or Unlimited) with live selection count badge |
| Share card preview | Long cards can sit behind the toolbar | Leaves room for the toolbar |
| App UI style toggles | Single layout | Toggle Progressive Blur vs Classic Solid app bars, and Floating vs Classic Top Saved page toolbar |
| Lyrics visual & reading options | Removed / not present | Optional Word-by-Word highlight for line-synced lyrics, Audio-Reactive Glow on action buttons, Duet View, Section Labels, Word-Level Romanization, Pinch-to-Zoom font size, and configurable Double-Tap actions |
| Spotify song detection | Delayed check isn't cancelled if another player takes over | Cancelled and deduplicated cleanly, plus background session re-scan on resume |

Same as upstream: word-synced lyrics from LyricsPlus are gone, because those servers no longer respond. Songs you already saved keep theirs.

Comparison last checked 2026-12-08. Anything here can stop being true once upstream catches up, and when it does I'll drop my version.

![](fastlane/metadata/android/en-US/images/featureGraphic.png)

[<img alt="Get it on github" src="badges/github.png" width="180px">](https://github.com/thejaustin/Rush/releases)

## Screenshots

## Phone
| ![1](fastlane/metadata/android/en-US/images/phoneScreenshots/1.png) | ![2](fastlane/metadata/android/en-US/images/phoneScreenshots/2.png) |
|:-------------------------------------------------------------------:|:-------------------------------------------------------------------:|
| ![3](fastlane/metadata/android/en-US/images/phoneScreenshots/3.png) | ![4](fastlane/metadata/android/en-US/images/phoneScreenshots/4.png) |

## Tablets and Desktop
| ![1](fastlane/metadata/android/en-US/images/phoneScreenshots/7.png) | ![2](fastlane/metadata/android/en-US/images/phoneScreenshots/8.png)  |
|:-------------------------------------------------------------------:|:--------------------------------------------------------------------:|
| ![3](fastlane/metadata/android/en-US/images/phoneScreenshots/9.png) | ![4](fastlane/metadata/android/en-US/images/phoneScreenshots/10.png) |

Checkout planned changes in [RoadMap](https://github.com/shub39/Rush/discussions/113)

## Motivation 

Spotify removed its feature to see and share lyrics from its free tier just to bring it back again. 
So, I made this app to get and store lyrics for my favorite songs from Genius and share them like 
Spotify, all in Material 3 look. As an audiophile, This has now become my way to listen to complete 
albums with lyrics without dealing with genius's "UI".

## Translations 

Translations are done via weblate, you can contribute there!
[<img src="https://hosted.weblate.org/widget/rush/multi-auto.svg" alt="Translation status" />](https://hosted.weblate.org/engage/rush/)
[<img src="https://hosted.weblate.org/widget/rush/287x66-grey.png" alt="Translation status" />](https://hosted.weblate.org/engage/rush/)

## Inspiration and Tech used

- [Fastlyrics](https://github.com/TecCheck/FastLyrics)
- [SongSync](https://github.com/Lambada10/SongSync)
- [LrcLib](https://lrclib.net/) 
- [LyricsPlus](https://github.com/ibratabian17/lyricsplus)
- Spotify Lyrics UI
- Kotlin and Jetpack Compose 🖤
- [MaterialKolor](https://github.com/jordond/MaterialKolor)
- [ColorPicker Compose](https://github.com/skydoves/colorpicker-compose)
- [Revenuecat Android SDK](https://github.com/RevenueCat/purchases-android)
- [FileKit](https://github.com/vinceglb/filekit)
- [KSoup](https://github.com/fleeksoft/ksoup)
- [Landscapist](https://github.com/skydoves/landscapist)
- [Kmpalette](https://github.com/jordond/kmpalette)
- [Zoomable](https://github.com/usuiat/Zoomable)

# Contributing

Please read [CONTRIBUTING.md](CONTRIBUTING.md) for details on our code of conduct, and the process for
submitting pull requests.

# Security

SHA-256 fingerprint for the signing certificate used for GitHub releases
```text
0F:E1:B9:F4:4A:4D:B9:7E:C5:09:48:F5:18:9F:6B:43:00:71:6C:C6:D4:84:3F:56:98:D6:14:A2:15:2E:21:88
```