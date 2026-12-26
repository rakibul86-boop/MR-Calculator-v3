# Privacy Policy — CalcX Pro (MR Calculator)

**Effective Date:** December 25, 2026
**Policy Version:** 3.0

CalcX Pro (MR Calculator) is built with privacy-by-design and local-first storage.

1. **Local Calculations & History**: All calculations, scientific evaluations, tool outputs, preferences, pending feedback queue items, and history entries are processed and stored locally on your device using Room and DataStore. No calculation history is transmitted to external servers.
2. **Secure File Vault**: Files imported into the Secure File Vault are encrypted locally using AES-256-GCM with keys protected by PBKDF2-SHA256 (120,000 iterations) and Android Keystore. CalcX Pro never uploads, reads, or backs up your vault files or passwords. Encrypted vault data is excluded from Android Auto Backup and device-to-device transfer.
3. **Optional Questions & Bug Reports**: Only if you explicitly check consent and tap Submit inside **Ask a Question** or **Bug Report** does CalcX Pro upload your message, optional contact email (omitted when anonymous is enabled), optional screenshot filename reference note, and (if toggled on) app version, Android version, and device model to Firebase Firestore (`/feedback_submissions`) for administrator review. Raw image files are never automatically uploaded.
4. **File Manager & Photo Picker Permissions**: The File Manager, File Vault, and Bug Report screenshot selector use Android's Storage Access Framework (SAF) and Photo Picker. CalcX Pro never requests broad storage scanning permissions.
5. **Network Access**: Internet permission is used for:
   - Refreshing optional currency exchange rates from `open.er-api.com`.
   - Syncing published app metadata, policies, links, feature flags, and open-source licenses from Firebase Firestore.
   - Checking optional GitHub Release metadata when you tap **Check for Updates** in Download Center.
   - Sending optional questions or bug reports you explicitly submit.
   No advertising SDKs or analytics trackers are included.
6. **Biometrics**: Optional biometric unlock relies on Android's system `BiometricPrompt`. Biometric templates never leave your device's secure hardware.
7. **Data Deletion**: Deleting a file from the vault securely overwrites and deletes the encrypted local copy. Clearing history, deleting local queued feedback, or uninstalling the app removes local data. To request deletion of an already-submitted support ticket, contact the developer through the support email shown in About App.
