# Case Records & Fingerprint Portal

This is a standalone web portal in its own folder. The Android application and existing dashboard at the repository root are not changed by this project.

## Administrator login
The portal login screen uses a username and password. The username is `admin`; no real email address is shown or requested from the administrator.

Firebase Authentication uses a private internal sign-in alias, `admin@fingerprint-portal.test`, behind the scenes because Firebase's built-in password sign-in uses an email/password credential. This is not an email inbox and does not need to receive messages. In Firebase Console > Authentication > Users, create one Email/Password user with that internal alias and the password you choose. Do not enable public account creation. Never put the password in this repository.

## Services
- Firebase Authentication: administrator password sign-in.
- Cloud Firestore: case records and submission state.
- No fingerprint image storage: camera images are temporary in-memory previews and are discarded after each finger is accepted.
- Cloud Firestore: case records and the completion status/count only.
- Vercel: static hosting. Set the Vercel project Root Directory to `fingerprint-portal`.

## Firebase setup
1. Create a Firebase project and register a Web App.
2. Enable Email/Password under Authentication > Sign-in method.
3. Under Authentication > Users, add `admin@fingerprint-portal.test` as an Email/Password user and set the password you choose. This is an internal Firebase login alias, not a real mailbox.
4. Create a Firestore database. Cloud Storage is not required and must not be enabled for this workflow.
5. Copy the web app configuration into `firebase-config.js`.
6. Publish `firestore.rules` in Firebase Console.
7. Deploy this folder to Vercel.

## Capture flow
A record is looked up by its assigned ID. The capture workflow uses the device camera over HTTPS and guides the user through ten individual finger captures: five left, five right. It does not request palm photographs. A preview exists only temporarily in browser memory for the current capture; accepted images are discarded and never uploaded or retained. After all ten captures are accepted, Firestore stores only `fingerprintStatus: completed`, `captureCount: 10`, and the submission timestamp. The portal then displays “FINGERPRINT ADDED AND VERIFIED”. This confirms completion of the capture steps only; it is not biometric identity matching.

## Important
The Firebase web configuration is not a secret. Security depends on Authentication and the published Firestore Rules. The public workflow intentionally allows a person with a valid record ID to submit the photographs for that record; anyone who obtains that ID could attempt the same. For stronger identity assurance, add a per-record submission PIN or an administrator-approved upload link before production use. Camera photographs are ordinary photos, not scanner-grade fingerprint captures or biometric identity verification.
