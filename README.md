# Screen Online Monitor

Android app that uses Android's own screen-capture approval and on-device text recognition to detect the exact visible word **ONLINE**.

## Build
GitHub Actions builds the APK. Open **Actions → Build Android APK → Run workflow** (or wait for the push build), then download the artifact named `screen-online-monitor-debug-apk`.

## Use
1. Install the APK on the Android phone.
2. Open the app and tap **Start screen monitoring**.
3. Approve Android's screen-capture prompt.
4. Switch to the WhatsApp contact chat and keep the phone screen awake.
5. The app records ONLINE after two consecutive detections and OFFLINE after three consecutive misses. OCR failures are ignored.
6. Stop monitoring from the app's notification/service by returning to the app and tapping **Stop monitoring**.

Only OCR text is evaluated. Screen frames are processed locally and discarded; no screenshots, chats, or contact details are uploaded. Android requires the screen-capture approval each time monitoring starts. The first version stores event history locally on the phone; web dashboard/cloud sync is a later step.
