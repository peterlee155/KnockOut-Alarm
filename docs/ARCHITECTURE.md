# Architecture and feature boundaries

| Area | Code | Design |
| --- | --- | --- |
| Native Android | app/build.gradle.kts, com.example.MainActivity | Kotlin/Compose; applicationId remains com.aistudio.knockoutalarm.kbvfrt |
| Alarm delivery | alarm/AlarmScheduler.kt, AlarmReceiver.kt, AlarmRingingService.kt, BootReceiver.kt | AlarmManager, foreground service, notification, boot restore |
| Alarm payload | alarm/AlarmIntentContract.kt | One config for direct/notification launch; legacy extras readable |
| Exercise | vision/, ui/screens/FightArenaScreen.kt | CameraX and ML Kit, punch/push-up state machines, emergency stop, debug-only simulator |
| Local history | data/KnockoutDatabase.kt, AlarmRepository.kt | Room version 4, shared instance, existing migrations; no destructive fallback |
| Accountability | data/AccountabilityPreferences.kt, AccountabilityReceiver.kt, domain/, ViewModel | Local grace/recheck state, local pledge ledger; not a payment engine |
| UI | ui/screens/, ui/components/, com.example.ui.theme | Home, alarm editor, fight arena, stats, victory, calibration |
| AI | ai/GeminiCoachService.kt, ui/screens/CoachChatScreen.kt | Optional direct DEBUG-only integration, no release credential |
| Subscription | subscription/SubscriptionService.kt | Debug-only mock entitlements; real billing not integrated |

### Data and security

Core pose inference runs on-device. User-initiated AI requests are external and require a configured local debug key. Do not add shared secrets to an APK. Proof sharing is explicit. Avoid transmitting raw camera frames or identifiable user data without consent. Any production AI backend needs user identity/attestation, access control, rate limiting, quotas and an approved privacy policy.

### Known scope

Current design has one active grace window and one awake recheck window. Multiple overlapping real alarms and a process death during pledge update require further device/integration verification. A local pledge is never an actual charge. Real Google Play Billing/RevenueCat entitlement validation is separate work.
