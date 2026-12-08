# Nuvio TV Launcher

Android TV launcher, forked from Nuvio One 1.2.0-beta.5.2 and maintained on its own (`LAUNCHER_RULES.md` section 0). Kotlin, Compose for TV, Hilt.

## Finding code
Read `docs/INDEX.md` (task → files, packages) and `docs/MAP.md` (our files and declarations) before searching. Grep only inside the package they point to. Never sweep the whole repo.

## Hard rules
- All code is ours, including what came from Nuvio One: fix bugs where they are. We don't merge Nuvio One; bring in its changes one at a time (`LAUNCHER_RULES.md` section 0).
- Changes must work from a plain APK install (no ADB) and need nothing hosted in this repo.
- APK size trims live in `app/launcher.gradle`, and CI fails if they regress (`LAUNCHER_RULES.md` section 3).
- After adding or removing a file, run `scripts/gen_map.py`. CI fails if `docs/MAP.md` is stale.
- Don't trigger builds or push unless asked.

## Working rules
- State assumptions. If a request is ambiguous, ask instead of guessing.
- Do the simplest thing that meets the request. Add no speculative features, options or abstractions.
- Make surgical changes. Touch only what the task needs: no drive-by reformatting, renaming or refactoring.
- Define what "done" means and verify it (build, test, or reason through the exact code path) before claiming it.

## Keep the code small
- Look for an existing helper or component before writing a new one.
- Delete code your change made unused.
- Keep files under about 800 lines. Don't add to one already past that: split it by responsibility first.
