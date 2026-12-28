# Earix Hybrid Rust Core

This crate is the isolated Rust processing engine for the Earix hybrid migration. Kotlin remains
the application/domain layer and is always the fallback when the Android native library is absent
or a Rust call fails.

## Implemented Rust operations

- Parse standard LRC into sorted line records; Enhanced LRC word timings are emitted only when
  timestamps are present in the source.
- Export parsed lyric lines as platform-neutral JSON for the existing Kotlin lyrics model.
- Normalize and stably deduplicate search results by provider ID, with a normalized title/artist
  fallback key.
- Filter and rank search candidates while retaining stable order for ties.
- Normalize metadata fields and derive duration seconds without discarding unknown provider fields.
- Normalize playlist/collection batches while preserving every entry, repeated tracks, and source order.

## Kotlin / Android integration

- UniFFI generates Kotlin bindings for the shared `core/common` module.
- Android native libraries are built for `arm64-v8a`, `armeabi-v7a`, and `x86_64`.
- The existing Kotlin lyrics parser remains the fallback. Enhanced/word-synced lyrics continue
  through the existing Kotlin rich-sync parser.
- Search and playlist adapters use Rust only for larger batches; small batches stay on Kotlin to
  avoid unnecessary JSON/FFI overhead.
- iOS and Desktop currently use Kotlin fallbacks until their Rust binaries are packaged.

## Protected boundaries

Rust does not perform networking, YouTube stream extraction, Media3/ExoPlayer control, playback
service work, audio focus, queue mutation, Bluetooth/session work, or Listen Together. Compose UI,
lyrics timing/display, and playback remain Kotlin-owned.

The existing Room/SQLite database remains the durable cache. Rust does not introduce a duplicate
database or a second persistent cache.

## Validation

Run:

```sh
cargo fmt --manifest-path rust-core/Cargo.toml -- --check
cargo test --manifest-path rust-core/Cargo.toml
cargo bench --manifest-path rust-core/Cargo.toml --bench processing
```

The benchmark reports repeatable processing timings for 1,000-item batches. It is a measurement
smoke test, not a claim that Rust is faster on every device; native acceleration stays behind
batch-size thresholds and Kotlin fallback.
