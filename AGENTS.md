# AGENTS.md

Android camera app (Kotlin, Jetpack Compose). See `.github/instructions.md` for build and workflow rules.

- Follow `DESIGN.md` for all graphics, colors, and launcher assets. Do not modify files in `design/` without maintainer feedback.
- Build: `.\gradlew.bat assembleDebug`; tests: `.\gradlew.bat testDebugUnitTest`.
- Never commit secrets (`.env`, keystores).
