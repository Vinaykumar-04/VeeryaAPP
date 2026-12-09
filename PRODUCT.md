# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Stack

Next.js (App Router) + TypeScript + Tailwind CSS in `web/`, configured with `output: "export"` to emit static GitHub Pages output into `docs/`.

## Users

Discipline-focused individuals and fitness enthusiasts in India seeking an all-in-one daily habit, streak, workout, nutrition/macro, and wellness companion on Android.

## Product Purpose

Veerya Charya (`com.aistudio.veeryacharya.kvnrqt`) unifies daily ritual & habit tracking (**Charya**), Katch-McArdle calorie & macro logging (**Fuel**), strength & bodyweight workout logging (**Train**), sleep/hydration/mood check-ins (**Wellness**), personal learning goals (**Grow**), and **Aacharya AI** coaching into a single pure-OLED Android app.

## Positioning

A local-first, zero-clutter Obsidian Liquid Glass Android companion built natively in Kotlin and Jetpack Compose, launching exclusively on **Indus Appstore** and **GitHub** (open-source / direct APK releases) on December 15, 2026 at 11:48 AM IST — no Google Play or Apple App Store badges.

## Operating Context

- Primary distribution: **Indus Appstore** (scheduled launch December 15, 2026 at 11:48 AM IST) and **GitHub** (`https://github.com/Vinaykumar-04/VeeryaAPP`) direct APK releases (`VeeryaCharya-v1.0.0.apk`).
- Privacy Policy hosted alongside the launch site at `/privacy.html` (`docs/privacy.html`), covering Firebase Authentication (Google Sign-In & Phone OTP), Cloud Firestore, and Razorpay (Pro trial/subscriptions).
- Support & data deletion contact: `vinayvadla2580@gmail.com`.

## Capabilities and Constraints

- Must preserve the Android project in the repository root (`app/`, `build.gradle.kts`, `gradle/`) untouched.
- Must preserve `docs/privacy.html` and `docs/downloads/.gitkeep` in the GitHub Pages output.
- Free core tracking with optional **Veerya Pro** trial/subscription via Razorpay inside the app.
- Strictly exclude Google Play and Apple App Store badges/links.

## Brand Commitments

- Brand name: **Veerya Charya** (monogram `V`).
- Signature aesthetic from the Android app (`Color.kt`): Pure OLED Black (`#000000`), Obsidian Liquid Glass surfaces (`#0C0C11`, `#15151C`), Crimson accent (`#EF233C` / `#FF4258`), Tapasya Gold (`#D4AF37`), and editorial serif display headings paired with clean sans-serif UI text.

## Evidence on Hand

- Real v1.0.0 Android screenshots in `docs/assets/`: `home.png`, `charya.png`, `train.jpg`, `fuel.jpg`, `wellness.jpg`.
- Android theme & feature truth in `app/src/main/java/com/example/ui/theme/Color.kt` and `README.md`.

## Product Principles

1. **Clarity over noise**: Every check-in—habits, macros, workouts, wellness—takes seconds on pure OLED surfaces.
2. **Honest availability**: Only show Indus Appstore and GitHub direct APK download paths; never fabricate store badges, fake user counts, or fake testimonials.
3. **Performance & restraint**: 60fps motion and subtle 3D depth that respect `prefers-reduced-motion` and mobile WebGL budgets.
4. **Local-first trust**: Fast offline-capable core with optional Firebase Cloud Sync and transparent privacy commitments.

## Accessibility & Inclusion

- High-contrast text on pure black (`#000000`) and dark glass (`#0C0C11`) surfaces (WCAG AA+ contrast).
- Full keyboard navigation, visible focus states, and `prefers-reduced-motion` fallbacks for all 3D canvases and scroll/spring animations.
