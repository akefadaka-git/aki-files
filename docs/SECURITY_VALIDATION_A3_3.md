# A3.3 Vault Security Validation

## Scope and evidence boundary

Passing emulator tests validates application behavior under test doubles; it does not prove hardware-backed Keystore behavior, biometric enrollment, device-credential fallback, or physical flash erasure.

## Automated instrumentation coverage

- Authentication-denied deletion preserves the encrypted file.
- Keystore key invalidation fails closed: export releases no plaintext and deletion does not remove the only encrypted copy.
- Vault ciphertext resides in the app-private no-backup directory and uses opaque UUID filenames.
- Logical deletion removes the vault directory entry.

## Physical-device acceptance matrix — outstanding

Run on API 28, API 29, and at least one API 30+ physical device. API 28-29 use secure device-credential confirmation for timed Keystore keys; biometric prompts are enabled only on API 30+ where the key is configured with authentication-type-aware timed authorization.

1. Fresh install and create/import a test vault item. Configure a secure PIN/password/pattern on every platform; enroll a strong biometric on API 30+.
2. On API 30+, unlock with BIOMETRIC_STRONG and confirm the real Keystore operation succeeds. On API 28-29, use secure device-credential confirmation; biometric authentication is not the configured unlock path for the legacy timed key.
3. On API 30+, repeat using device-credential fallback and confirm the system prompt offers the fallback and the vault operation succeeds. On API 28-29, device credential is the primary supported confirmation path.
4. Cancel the prompt; confirm no unlock is granted and no vault operation succeeds.
5. Present a non-matching biometric; confirm the prompt remains active or reports failure without granting access.
6. Wait beyond the authentication window; verify export and delete fail until re-authentication.
7. Background the app, lock the device, return; verify the UI session is locked and the Keystore independently rejects expired authorization.
8. Remove biometric enrollment / change secure lock configuration; verify invalidated-key behavior is fail-closed and recovery never silently replaces the key.
9. On API 28 and API 29, verify the app explicitly launches secure device-credential confirmation and does not report biometric-only success. Confirm the real Keystore operation succeeds after the credential result.
10. On API 30+, verify both strong biometric and device-credential fallback authorize the real Keystore operation.
11. Repeat cancellation, failed authentication, expiry, background/lock lifecycle, and key invalidation on each supported API family.

Record device model, Android build/API, security patch, biometric class/enrollment state, exact APK SHA, test date, and pass/fail evidence. Do not record biometric templates, PINs, passwords, or other secrets.

## Legacy unprotected-key migration — implementation and validation

The legacy A3.2 alias is com.akitech.akifiles.vault.master.v1 and was generated without user-authentication enforcement. The current A3.3 implementation deliberately refuses to reuse it. Migration must be an explicit, user-confirmed, authenticated re-encryption process:

- Keep the legacy alias and all original ciphertext intact until every item has been verified under the new authentication-bound key.
- Create a distinct versioned auth-bound key alias; never weaken or overwrite the legacy key policy in place.
- Require successful device authentication before migration starts. Re-encrypt each item to a same-directory temporary file, authenticate the complete GCM tag, then atomically replace the original.
- Persist a migration journal with per-item states so interruption/restart is safe and idempotent.
- On any failure, retain the legacy key and every not-yet-migrated ciphertext; never delete or regenerate the only usable key.
- Treat failure to delete any legacy backup as a migration failure; count every `.akv.legacy.bak` file as a remaining legacy artifact.
- Delete the legacy alias only after a complete inventory/reconciliation proves no legacy `.akv` ciphertext or legacy backup remains and the user confirms completion.
- Provide an explicit recovery/export path for devices where the legacy key is missing or invalidated. Do not claim data recovery where cryptographic key material is unavailable.

Implementation and migration tests are still required; this design note is not migration approval.

## Key invalidation and recovery policy

A missing, invalidated, permanently unavailable, or authentication-incompatible Keystore key must fail closed. Do not auto-create a replacement key when vault ciphertext already exists. Preserve ciphertext, expose a non-destructive recovery explanation, and allow reset only as a separate, explicit destructive action after warning that unrecoverable encrypted data will be lost.

## Lock lifecycle

The Android Keystore authentication window is authoritative for cryptographic operations. The Compose vaultUnlocked flag is presentation state only and must never authorize decryption or deletion. App background/stop should clear presentation state; returning to the app must require a fresh system authentication if the Keystore window has expired.

## Metadata isolation

The current vault stores encrypted payloads under noBackupFilesDir/aki-vault using opaque UUID filenames. This prevents ordinary Android backup and avoids names in filenames. Future indexes, thumbnails, tags, original filenames, and timestamps must remain encrypted or excluded from the vault's public file listing.

## Secure deletion limitation

Deleting a file removes its logical directory entry; it does not guarantee physical erasure on flash storage, copy-on-write filesystems, snapshots, or wear-levelled media. Do not describe ordinary file deletion as forensic secure erase. A stronger design would require per-item data-encryption keys and cryptographic erasure, with a reviewed key-wrapping and metadata format.
