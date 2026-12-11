# Security Policy & Release Signing Migration Guide

## Reporting a Vulnerability

If you discover a security vulnerability in QuickSettings, please avoid posting exploitation details in public issues before maintainers can respond. Contact the repository maintainer directly or enable GitHub Private Vulnerability Reporting under **Repository Settings -> Security -> Private vulnerability reporting**.

---

## Release Signing Key Rotation Plan (Remediation for Exposed Keystore)

The release keystore (`app/fauyds-release-key.jks`) and its credentials were previously committed in git history (including tag `3.0` and earlier commits; see #4 and #5). Because a publicly exposed signing key allows anyone to sign malicious APKs with the same certificate identity, **the exposed keystore must be retired and rotated**.

### 1. Generate a New Private Release Keystore (Offline)
Generate a fresh key pair locally on a trusted machine — **never** commit the `.jks` file or passwords to Git:

```bash
keytool -genkeypair -v \
  -keystore quicksettings-release-v2.jks \
  -alias quicksettings-release \
  -keyalg RSA -keysize 4096 -validity 10000
```

### 2. Store Signing Material Exclusively in CI Secrets
1. Base64-encode the new keystore (`base64 -w0 quicksettings-release-v2.jks`) and store it in GitHub Actions Secrets as `RELEASE_KEYSTORE_BASE64`.
2. Store `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` in GitHub Actions Secrets.
3. Update `.github/workflows/build.yml` to decode `RELEASE_KEYSTORE_BASE64` into a temporary runner path only during the release job and delete it afterward.
4. Keep `.gitignore` blocking `*.jks` and `*.keystore` (remove any `!/app/fauyds-release-key.jks` exception).

### 3. Remove the Compromised Keystore from Git & History
1. Delete `app/fauyds-release-key.jks` from `main`.
2. Scrub the exposed keystore blob from git history using `git filter-repo`:
   ```bash
   git filter-repo --path app/fauyds-release-key.jks --invert-paths
   ```
   *(Also audit earlier commits of `app/build.gradle.kts` containing plaintext passwords and replace/rotate them.)*
3. Force-push rewritten history and notify contributors to re-clone.

### 4. User Migration & Trusted Distribution Guidance
* **Signature change notice for sideloaded users:** Android rejects in-place APK updates signed with a different certificate. In the first release signed with the new key, clearly document in the Release Notes that users must **uninstall the previous build (and export UI settings first via Settings -> Export Settings)** before installing the new release.
* **Publish SHA-256 verification & certificate fingerprints:** Include the release APK's SHA-256 digest and the new signing certificate's SHA-256 fingerprint in every GitHub Release.
* **Google Play App Signing (optional):** If distributing via Google Play, use Play App Signing so Google manages the app signing key while your upload key remains rotatable.
* **Google Play Protect:** Ensure unused network/Firebase dependencies remain removed so `INTERNET` is not merged into the manifest, then submit a developer appeal if legitimate builds continue to trigger warnings.
