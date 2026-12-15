# Veerya Charya v1.0.0

Official `v1.0.0` Android release (`com.aistudio.veeryacharya.kvnrqt`) — **December 15, 2026 (11:48 AM IST)**.

## Download

- **Direct Signed Android APK:** [`VeeryaAPP.apk`](https://github.com/vinaykumar-04/VeeryaAPP/releases/download/v1.0.0/VeeryaAPP.apk)
- **Indus Appstore:** Pending review (Coming Soon)

> [!IMPORTANT]
> **Note for early pre-release testers:** Please uninstall any older debug or test build before installing `VeeryaAPP.apk` (`v1.0.0`) so Android cleanly installs the production release signature and database baseline.

## What's in v1.0.0

### Train
- Structured workout logging with sets, reps, weight tracking, bodyweight quick routines, and daily step integration.
- Milestone and PR micro-celebrations during active sets and workout completion (`SessionCompleteScreen`).
- Interactive 9:16 workout/daily summary share card (`TrainShareCardOverlay`) with photo background support, clean clipping bounds, and Instagram Stories / system share export.

### Fuel
- Katch-McArdle calorie and macro calculator tailored for Cut, Bulk, Fat Loss, or Maintenance targets with 7-day averages.
- **Calorie Estimation Reliability Fix:** Refreshes Firebase Auth sessions with forced ID token refresh (`getIdToken(true)`) and automatic retry, plus an automatic AI-to-local fallback so meal calorie estimates continue working offline or on transient cloud/auth errors.

### Charya & Daily Discipline
- Daily, weekly-target, and custom-day rituals with automatic streak tracking, live completion gauges, and strict timeline locking.
- Context-aware streak, time-of-day, and recovery quotes (respecting quiet hours and user humor preferences) plus Wellness check-ins (sleep, hydration, mood, and journal notes).

## Verification & Links

- **Release Tag:** https://github.com/vinaykumar-04/VeeryaAPP/releases/tag/v1.0.0
- **Privacy Policy:** https://vinaykumar-04.github.io/VeeryaAPP/privacy
