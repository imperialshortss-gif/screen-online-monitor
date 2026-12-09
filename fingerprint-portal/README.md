# Case Records & Fingerprint Portal

This is a standalone web portal in its own folder. The Android application and existing dashboard at the repository root are not changed by this project.

## Administrator login
The portal login screen uses a username and password. The username is `admin`; no real email address is shown or requested from the administrator.

Firebase Authentication uses a private internal sign-in alias, `admin@fingerprint-portal.test`, behind the scenes because Firebase's built-in password sign-in uses an email/password credential. This is not an email inbox and does not need to receive messages. In Firebase Console > Authentication > Users, create one Email/Password user with that internal alias and the password you choose. Do not enable public account creation. Never put the password in this repository.

## Services
- Firebase Authentication: administrator password sign-in.
- Cloud Firestore: case records and submission state.
- Firebase Storage: ten finger photographs per record (five fingers on each hand; no palm photographs).
- Vercel: static hosting. Set the Vercel project Root Directory to `fingerprint-portal`.

## Firebase setup
1. Create a Firebase project and register a Web App.
2. Enable Email/Password under Authentication > Sign-in method.
3. Under Authentication > Users, add `admin@fingerprint-portal.test` as an Email/Password user and set the password you choose. This is an internal Firebase login alias, not a real mailbox.
4. Create a Firestore database and enable Cloud Storage. Cloud Storage may require the Firebase Blaze billing plan; set a budget alert before use.
5. Copy the web app configuration into `firebase-config.js`.
6. Publish `firestore.rules` and `storage.rules` in Firebase Console.
7. Deploy this folder to Vercel.

## Capture flow
A record is looked up by its assigned ID. The capture workflow uses the device camera over HTTPS and guides the user through ten individual finger photographs: five left, five right. It does not request palm photographs. The green stored status appears after all ten images upload and the record submission update succeeds.

## Important
The Firebase web configuration is not a secret. Security depends on Authentication and the published Firestore/Storage Rules. The public workflow intentionally allows a person with a valid record ID to submit the photographs for that record; anyone who obtains that ID could attempt the same. For stronger identity assurance, add a per-record submission PIN or an administrator-approved upload link before production use. Camera photographs are ordinary photos, not scanner-grade fingerprint captures or biometric identity verification.
