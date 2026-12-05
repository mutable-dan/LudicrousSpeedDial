---
name: sync-docs
description: Check docs/PROJECT.md and README.md against the current code and propose edits to fix anything stale. Use after code changes or when asked to update the docs.
---

Bring the docs in line with the code. The code is the source of truth.

1. Read `app/src/main/java/com/mutable_dan/lsd/*.kt`, `app/src/main/AndroidManifest.xml`, `app/build.gradle.kts`, `build.gradle.kts`, `gradle/wrapper/gradle-wrapper.properties` and `.github/workflows/release.yml`.
2. Read `docs/PROJECT.md` and `README.md`.
3. Check each of these against the code and list every mismatch:
   - Features table and the README feature list
   - Settings (`Prefs`): keys, types, defaults
   - Permissions and manifest features
   - Tech stack versions (Kotlin, Compose BOM, AGP, Gradle, SDK levels, Java)
   - Source layout tree (files added, removed or renamed)
   - The "How it works" details, including the drag-reorder `Modifier.padding` gotcha
   - Backlog: drop items that are now implemented
4. Show the mismatches as proposed diffs, each with a one-line reason, and wait for approval before editing.
5. Keep the existing style: short tables and bullets. The README is for end users, so keep implementation details in PROJECT.md.

If $ARGUMENTS names a specific change, start with that.
