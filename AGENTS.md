# Agent instructions — KnockOut Alarm

## Primary goal
Keep the native Android alarm dependable: schedule, ring, open the exercise, count genuine reps, stop safely and save only appropriate wake-up records. Preserve Kotlin/Compose and the existing package names, application ID and Room data.

## Start here
- Read README.md, docs/ARCHITECTURE.md and docs/ROADMAP.md.
- Inspect the current branch and git status. Do not overwrite changes from Google AI Studio or other agents.
- JDK 17, Android SDK 36.1, build-tools 36.0.0; Gradle wrapper 9.3.1. On Unix use `bash scripts/setup.sh`; Windows uses Android Studio/SDK Manager and `gradlew.bat`.
- Run `python3 scripts/check_repo.py`, then `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`. On Windows use gradlew.bat. Run instrumentation tests only with an authorized device or emulator.

## Boundaries
- Keep changes small, testable and backwards compatible. Preserve saved alarms, database history and app identity. Do not add destructive migrations.
- Use AlarmIntentContract for alarm payloads. Use AlarmScheduler for scheduling, AlarmRingingService for foreground sound, and AccountabilityStateLock for process-local pledge state mutations.
- Maintain an emergency stop even when permission is denied or pose tracking fails. Never count simulator or practice reps as real wake-up success. Keep simulator and mock subscription controls debug-only.
- Never commit keys, local.properties, signing files, API tokens or private user data. Direct Gemini keys are debug-only; release requires an authenticated backend. Do not expose a shared owner credential in an APK.
- The pledge ledger is local bookkeeping only; do not claim real charges or donations. Billing is not live; do not enable a payment processor without approval.
- Do not add external paid services, change prod resources, merge incompatible schema changes, or publish to an app store without Peter's instruction.
- For every change, report changed files, command results, failed/unrun checks, and physical-device cases that remain. Do not call a build or release ready without evidence.
