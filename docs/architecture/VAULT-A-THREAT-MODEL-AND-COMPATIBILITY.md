# VAULT-A Threat Model and Compatibility Report

**Status:** Internal engineering assessment; not a security certification.  
**Audited baseline:** a7e102c5f244c9c8315cc758aa398e1ed779e0e5.

## Executive assessment

The existing vault stores opaque UUID-named encrypted files in app-private `noBackupFilesDir/aki-vault`. AKV1 uses Keystore alias `com.akitech.akifiles.vault.master.v1`; AKV2 uses `com.akitech.akifiles.vault.master.v2`. Both use AES-GCM, a 12-byte nonce and a 128-bit tag. AKV2 binds the item UUID as AAD; AKV1 uses the legacy key.

VAULT-B is additive. It writes only to `aki-vault-v3`, creates per-vault aliases, and uses AKV3. It never opens the legacy directory for writing, renames legacy files, or rotates/deletes legacy aliases.

**Existing risk:** current `migrateLegacyItems()` stages plaintext in a persistent `.plain.tmp` file. VAULT-B does not repeat this pattern: source streams directly into encrypted staging, and the original source remains untouched. Source retirement is a separate explicit action after verification and user authorization.

## Assets and objectives

- Plaintext contents/private metadata: no persistent plaintext staging; minimize in-process exposure.
- AKV1/AKV2 ciphertext: preserve byte-for-byte until separately authorized retirement.
- Legacy Keystore keys: no alias operation from VAULT-B.
- Per-vault keys: non-exportable, independently scoped and authentication-bound.
- Vault/item identities: stable random UUIDs authenticated as AAD.
- Journal/pending files: durable, privacy-minimal and recoverable after process death.
- Export destinations: explicit disclosure boundary.

## Threat model

| Threat/failure | Control | Residual risk |
|---|---|---|
| Other apps read files | App-private no-backup storage; non-exportable Keystore keys | Root/OS compromise is outside boundary |
| Ciphertext modification/substitution | AES-GCM; AAD binds version, vault UUID and item UUID | Unauthenticated metadata must not be trusted |
| Cross-vault substitution | Per-vault alias + vault UUID in AAD + separate namespace | Must be verified by negative tests |
| Process death/power loss | Encrypted staging, fsync, tag verification, atomic promotion, journal replay | Catastrophic filesystem failure can still destroy copies |
| Missing/invalidated key | Fail closed; never silently recreate over ciphertext | Permanent Keystore loss may make data unrecoverable |
| Concurrent operations | Per-vault serialized lock and unique IDs | Multi-process access is not supported yet |
| Plaintext staging | Direct source-to-encrypted stream | Plaintext transiently exists in process memory |
| Export leakage | Explicit export boundary | Destination handling is outside vault control |
| Fully compromised device | Keystore hardware backing where available; authentication | No app-only guarantee on compromised OS |

## Compatibility contract

| Existing element | VAULT-B behavior |
|---|---|
| AKV1/AKV2 files and IDs | Read-only compatibility; no in-place conversion |
| `noBackupFilesDir/aki-vault` | Unchanged; writes only to `aki-vault-v3` |
| Aliases `...master.v1` and `...master.v2` | Retained; never renamed, rotated or deleted |
| Existing `VaultStorage` and journal | Not reused or reinterpreted |
| Existing import/export | Unchanged; VAULT-B is additive |

## Transaction and interruption recovery

1. Validate vault/item UUIDs; require existing per-vault key and Keystore authorization.
2. Append and synchronize START before creating pending ciphertext.
3. Stream source through AES-GCM into a new-format encrypted pending file; no plaintext temp.
4. Flush and fsync encrypted bytes.
5. Re-open pending ciphertext and fully decrypt to a discard sink, forcing GCM tag verification.
6. Atomically promote verified ciphertext.
7. Append and fsync COMPLETE.
8. Keep source untouched; retirement is separate and explicit.

Recovery is idempotent: START with no final file discards only incomplete new-format staging and records ABORT; START with a final file authenticates it and records COMPLETE, or quarantines an invalid destination and reports failure. Missing key causes no mutation. Journal contains only state and opaque UUIDs, never names, plaintext, credentials or key material.

## Key and envelope design

- Stable random vault UUID; display name is never a cryptographic identity.
- Unique non-exportable AES-256 Keystore alias per vault.
- AKV3 magic, 12-byte GCM nonce and 128-bit tag.
- Canonical AAD: `AKV3|vaultUUID|itemUUID`.
- Missing key is a hard failure. Key creation is permitted only for a new vault before ciphertext exists.

## Required acceptance tests

API 28, 29, 35+ and physical SM-A165F / Android 17; wrong vault/item UUID; altered version/nonce/ciphertext/tag; truncation; cross-vault substitution; process death at every journal/write/flush/verify/rename/complete boundary; missing/invalidated key; canceled authentication; storage exhaustion; duplicate IDs; concurrent calls; byte-for-byte legacy fixture preservation; proof legacy aliases are unchanged; absence of plaintext temp files; idempotent journal replay.

**Recovery limitation:** process-interruption recovery relies on retaining the encrypted source and reconciling the destination transaction. Permanent loss of the only Android Keystore key requires a separately designed user-controlled recovery mechanism; this report does not claim otherwise.

**Status:** VAULT-A report complete as an internal artifact. VAULT-B foundation is additive and not security-certified. No merge, release, deployment, migration execution or physical-device acceptance is claimed.
