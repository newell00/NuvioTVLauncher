# Project rules

## 0. We're our own fork

Nuvio TV Launcher was built on Nuvio One and forked from **Nuvio One 1.2.0-beta.5.2** (`NUVIO_ONE_BASE`). We no longer
merge Nuvio One releases: all the code here is ours to fix, clean up or delete, wherever it came from.

- **Fix bugs where they are.** No hooks or workarounds around code that came from Nuvio One.
- **Bring in new things one at a time.** Watch Nuvio One and Nuvio + IPTV releases. Copy a commit (`git cherry-pick`
  from their repo) or rewrite the feature when it's worth having. Pick up fixes for outside breakage (add-ons, Trakt,
  TMDB, YouTube, streaming sites) quickly. Say where it came from in the commit message.
- **License and credit:** the app stays GPL-3.0, and keeps crediting Nuvio One and the forks it builds on.
- Older code has `Launcher:` and `Fork:` comments from the merge days; there's no need to add them now.

## 1. Where new code goes

| Kind of change | Put it in |
|---|---|
| New feature, screen, dialog, ViewModel, repository, service | A new file, in the same package family as the feature (`core/launcher`, `core/apps`, `ui/screens/apps`, `livetv/lists`, ...) |
| Strings | `res/values/strings_launcher.xml` for launcher strings |
| Manifest entries | `app/src/launcher/AndroidManifest.xml` where possible (merged into every build type by `launcher.gradle`) |
| Our app id, update repo, dependencies, size trims | `app/launcher.gradle` (Groovy, applied from the last line of `build.gradle.kts`) |
| Tests | Next to the code (`core/launcher/*Test`) |
| A file on the way to Home or used while it's open | Add its class pattern to `app/src/main/baselineProfiles/launcher-baseline-prof.txt`, so it's compiled at install |
| A timer or refresh loop | Wait on `LauncherInFront.await()` each round, so it stops while another app is in front |

## 2. Files that are entirely ours

`.gitattributes` marks files we own outright (README, privacy text, the issue-template config, app icons, banners,
logo and wordmark) with `merge=ours`, so a merge keeps our version. Run `scripts/setup-merge-drivers.sh` once per clone.

## 3. APK size

These are left out of every APK on purpose. The trims are in `app/launcher.gradle`, and `scripts/check-apk-size.sh` fails CI if any of them come back.

| Left out | How | If it comes back |
|---|---|---|
| x86 / x86_64 native libraries | `launcher.gradle` excludes them and rewrites Nuvio One's `lib/*/` pick-firsts per ARM ABI (a pick-first beats an exclude) | A new library with its own `lib/*/` rule: add it to the per-ABI rewrite |
| VLC (`libvlc.so`, `libvlcjni.so`) | Excluded in `launcher.gradle`; `LauncherVlc` hides the option. `-PincludeVlc=true` restores it | Check Nuvio One didn't rename the libraries |
| Audio sync speech engine (sherpa-onnx, ONNX Runtime) | The sherpa-onnx AAR is dropped in `launcher.gradle`; `SherpaRuntime` downloads the libraries with the speech model | **If `sherpaOnnxVersion` is bumped:** update `SherpaRuntime` (version, offsets, sizes, SHA-256) and the vendored API in `com/k2fsa/sherpa/onnx` to match |
| Usenet engine (`libnuvio_usenet.so`, about 9 MB) | Excluded in `launcher.gradle`, and its download/build tasks skipped, while `app/src/main/java/com/nuvio/tv/core/usenet` doesn't exist: it's packaged with nothing in the app starting it | Turns itself off once the package exists: check the feature works, then remove the exclude |
| Library translations for languages the app has none of | `launcher.gradle` keeps `resourceConfigurations` to the app's own `values-xx` folders and English (worked out from the folders, so a new language is kept) | Nothing to do |

Add new size trims to `launcher.gradle` and to the guard's pattern, not to `build.gradle.kts`.
