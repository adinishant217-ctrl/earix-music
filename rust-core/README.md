# Earix Rust Core — Hybrid migration core

This crate contains the isolated Rust processing core for the hybrid migration. The Android/Kotlin adapter must call it only after native availability is verified and must retain the existing Kotlin implementation as a fallback.

## Current scope

- Parse standard LRC line-synced lyrics.
- Parse Enhanced LRC word timestamps only when the source actually provides them.
- Return flat, sorted lyric records suitable for a Kotlin/UniFFI adapter.
- Normalize and deduplicate search results while preserving provider order.
- Filter and rank local search candidates with stable tie ordering.
- Normalize metadata JSON while retaining unknown provider fields.
- Normalize playlist/collection batches with stable duplicate removal.
- Keep parsing independent of Android, Compose, Media3, networking and playback.

## Explicitly out of scope

This phase does not change or control:

- ExoPlayer / Media3 or the playback service.
- Audio focus, sessions, notifications or Bluetooth controls.
- Queue, next/previous, seek, stream URL resolution or refresh.
- Listen Together.
- Existing Kotlin lyrics providers, cache or UI.
- Existing Kotlin parsing fallback.

The app must continue using the current Kotlin path unless a later integration step explicitly enables the Rust parser and verifies a Kotlin fallback for every error or unavailable native library.

## Validation

Run:

```sh
cargo fmt --manifest-path rust-core/Cargo.toml -- --check
cargo test --manifest-path rust-core/Cargo.toml
```

The Android UniFFI binding and ABI packaging are intentionally a later step. They must be added without changing Media3 or playback-service code.
