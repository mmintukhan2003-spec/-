# RUMIVO — Android Social Voice Party App

Native Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, **Firebase** (Auth, Firestore, Storage, Cloud Messaging, App Check, AI Logic), **ZegoCloud Express Audio**, and **Razorpay Checkout**.

- **Application ID (Play Store / Firebase):** `com.aistudio.rumivo.krmvqz`
- **Source Namespace:** `com.example` (kept intentionally for generated `R` class stability)

## Required Secrets (Do NOT commit keys)

Add these in **AI Studio Secrets** (or **GitHub Repository Secrets** for CI builds):

| Secret Name | Purpose |
| --- | --- |
| `ZEGO_APP_ID` | ZegoCloud Express Audio numeric AppID |
| `ZEGO_APP_SIGN` | Full ZegoCloud AppSign string |
| `RAZORPAY_KEY_ID` | Public Razorpay Key ID (`rzp_test_...` or `rzp_live_...`) — keep Key Secret strictly on your backend server |
| `GOOGLE_SERVICES_JSON` | Optional (GitHub Actions only): full contents of `app/google-services.json` if not committed |

## Build APK via GitHub Actions

1. Push this repository to GitHub.
2. Open the **Actions** tab and run **Android APK Build** (also runs automatically on every push to `main`).
3. Download the **`RUMIVO-debug-apk`** artifact once the build finishes.

## Firebase Console Checklist

Enable these services on project `gen-lang-client-0864439027`:
- **Authentication:** Google Sign-In, Phone Auth (SMS OTP), and optionally Facebook Auth
- **Firestore Database:** Already configured with `firestore.rules`
- **Firebase Storage:** Enable bucket for cross-device profile DPs, room DPs, moments, and chat images
- **Cloud Messaging (FCM):** Enable for background push notifications
