# Case Records & Fingerprint Portal

This is a standalone web portal in its own folder. The Android application and existing dashboard at the repository root are not changed by this project.

## Services
- Firebase Authentication: administrator sign-in (create the administrator account in Firebase Console; public sign-up is not provided).
- Cloud Firestore: case records and submission state.
- Firebase Storage: ten finger photographs per record (five fingers on each hand; no palm photographs).
- Vercel: static hosting. Set the Vercel project Root Directory to `fingerprint-portal`.

## Firebase setup
1. Create a Firebase project and register a Web App.
2. Enable Email/Password under Authentication > Sign-in method. Create the administrator account yourself in Authentication > Users.
3. Create a Firestore database and enable Cloud Storage. Cloud Storage may require the Firebase Blaze billing plan; set a budget alert before use.
4. Copy the web app configuration into `firebase-config.js`.
5. Replace `REPLACE_WITH_ADMIN_EMAIL` in both rules files with the administrator email, then publish `firestore.rules` and `storage.rules` in Firebase Console.
6. In Firebase Authentication, add the administrator account. Do not enable public account creation.
7. Deploy this folder to Vercel.

## Capture flow
A record is looked up by its assigned ID. The capture workflow uses the device camera over HTTPS and guides the user through ten individual finger photographs: five left, five right. It does not request palm photographs. The green stored status appears after all ten images upload and the record submission update succeeds.

## Important
The Firebase web configuration is not a secret. Security depends on Authentication and the published Firestore/Storage Rules. The public workflow intentionally allows a person with a valid record ID to submit the photographs for that record; anyone who obtains that ID could attempt the same. For stronger identity assurance, add a per-record submission PIN or an administrator-approved upload link before production use. Camera photographs are ordinary photos, not scanner-grade fingerprint captures or biometric identity verification.
