# Readiness checklist

## Source changes implemented
- Explicit fully-qualified manifest component names.
- Standard automatic debug signing; release key stays local.
- Central alarm payload, observable incoming alarm intents and repeat scheduling.
- One-time alarms disarm after triggering; boot restoration uses goAsync.
- Prevent duplicate challenge-completion callbacks and isolate practice/test sessions from streaks and pledges.
- Process-local serialization and stale-event checks for grace and recheck.
- Release has no shared Gemini key; missing/failed integrations have honest states.
- Shared Room database instance, preserve existing migrations; no destructive fallback.
- README/AGENTS instructions, setup, CI workflow and focused intent regression tests.

## Must verify before publishing a production APK/AAB
- [ ] CI: repository check, assembleDebug, testDebugUnitTest, lintDebug are green.
- [ ] Install clean APK; upgrade prior installed versions and verify Room migrations preserve historical records.
- [ ] Real device: exact alarms/notification settings, locked screen, background, reboot, repeat days, one-time alarms, notification tap while app already open.
- [ ] Test camera permission denied, camera unavailable, safe emergency stop, genuine rep counting, front/rear camera, audio stop, overlapping alarms.
- [ ] Test grace expiry/recheck including process death; confirm no duplicate or incorrectly attributed pledge entries.
- [ ] No real Gemini key in release bundle; production coach backend and account/abuse protections implemented and tested.
- [ ] Real billing entitlements, purchase/restore and sandbox tests if monetization is enabled.
- [ ] Use the existing registered upload key, verify release signing, store disclosures/privacy policy and Play requirements; obtain user approval before store submission.

Do not infer a passed gate from source edits. Record actual command/run results.
