# Movie Watch List

Write down films and shows you want to watch, tick them off when seen and rate them, all offline.

Free · Open source (MIT) · No ads · No trackers · No internet permission

<p align="center">
  <img src="docs/screenshots/01-added.png" width="220" alt="Watch list with a newly added title">
  <img src="docs/screenshots/02-duplicate.png" width="220" alt="Error shown when adding a title that is already on the list">
  <img src="docs/screenshots/03-watched.png" width="220" alt="Watched tab with a rated title">
</p>

## What it does

- Add a movie or a show by title, with an optional note such as who recommended it. Titles are capped at 120 characters and notes at 300.
- Duplicates are caught: adding a title that is already on the list (ignoring letter case) shows "Already on your list".
- Two tabs, **To watch** and **Watched**, with a search box that filters titles in the current tab.
- Mark a title as watched, give it a rating from 1 to 5 stars or skip the rating, and see the date it was marked.
- Move a watched title back to **To watch**. This clears its rating and date.
- Long press a title to delete it, after a confirmation prompt.
- **Pick one for me** chooses a random unwatched title, and **Pick again** picks a different one.

All lists are saved in a file on the phone. Nothing is synced or uploaded.

## Install

Download the APK from the [latest release](https://github.com/turhe123/movie-watch-list/releases/latest) and open it on your phone.

- Requires Android 8 or newer.
- The first time, Android will ask you to allow installing apps from your browser. Allow it for that browser, then open the APK again.
- You can also add this repository to [Obtainium](https://obtainium.imranr.dev/) to get updates automatically from the releases.

## Why this exists

Apps like TV Time, Trakt and Movie Watchlist are useful, but they show ads, require an account, or charge a subscription for an ad-free version and for extra lists. This is a free alternative that keeps your list on your phone and needs no account.

## Privacy

The app requests no internet permission, so the data you enter cannot leave the phone. It also requests no other permissions: none.

## Built with AI

This app was written by [Claude Code](https://claude.com/claude-code) inside an automated pipeline, from a plain-English spec, as a clean-room implementation: no code or assets from any other app. Before release it had to pass unit tests, Android Lint and scripted taps, rotation and random-tap tests on Android 8 and Android 16 emulators. It has had less human review than hand-written software, so please [report problems](https://github.com/turhe123/android-apps/issues/new?template=bug.yml).

## Support

If you find the app useful, you can [support it on Ko-fi](https://ko-fi.com/leodavidai). More free apps are at [turhe123.github.io/android-apps](https://turhe123.github.io/android-apps/).

## License

MIT © Or Davidai Bachar

More from the same author: [github.com/turhe123](https://github.com/turhe123)
