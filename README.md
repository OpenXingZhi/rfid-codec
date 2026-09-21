# XingZhi RFID Codec

RFID tag codecs for XingZhi library applications. The library is organized by
frequency band and by the standard each codec implements.

| Band | Air protocol | Standard | What this library does |
| --- | --- | --- | --- |
| **HF** | ISO 15693 | [ISO 28560-2](https://www.iso.org/standard/59467.html) (data elements from ISO 28560-1) | Decode compact user-memory objects to `Iso28560Tag` |
| **UHF** | EPC Gen2 / ISO 18000-6C | 高校图书馆UHF-RFID技术联盟标准 第四版 (CULTU) | Decode the full EPC layout to `CultuTag`; encode/decode 96 / 128 / 144-bit item identifiers |

Out of scope (planned or left to applications): reader/device drivers, GS1 TDS
EPC schemes, ISO 28560 encode, CULTU USER-bank elements, and type-of-usage /
shelf-layer classification (those belong in the backend, not the EPC).

## Package layout

```text
com.xingzhi.rfid
├── Hex
├── hf.iso28560
│   ├── Iso28560
│   ├── Iso28560Tag
│   └── Iso28560FormatException
└── uhf.cultu
    ├── CultuTagCodec      # full EPC (framework header + payload)
    ├── CultuTag
    ├── EpcCodec           # Annex A payload only (8 or 12 bytes)
    └── CultuFormatException
```

## Dependency

Coordinates: `com.xingzhi:rfid-codec:2.2.0`

```kotlin
maven {
    url = uri("https://maven.pkg.github.com/OpenXingZhi/rfid-codec")
    credentials(PasswordCredentials::class)
}

implementation("com.xingzhi:rfid-codec:2.2.0")
```

GitHub Packages requires a GitHub username and a token with `read:packages`
(local `~/.gradle/gradle.properties` `GitHubPackagesUsername` /
`GitHubPackagesPassword`, or `GITHUB_ACTOR` / `GITHUB_TOKEN` in CI).

## HF — ISO 28560-2 user memory

Package `com.xingzhi.rfid.hf.iso28560`. Input is user-memory bytes only; UID,
AFI, and DSFID come from the air protocol and are not decoded here.

```kotlin
import com.xingzhi.rfid.hf.iso28560.Iso28560

val tag = Iso28560.decode(userMemory)
val barcode = tag.primaryItemIdentifier
val fast = Iso28560.decodePrimaryItemIdentifier(userMemory)
```

Malformed or truncated user memory throws `Iso28560FormatException`.

## UHF — CULTU full EPC

Package `com.xingzhi.rfid.uhf.cultu`. Implements 高校图书馆UHF-RFID技术联盟标准
第四版 (China University Library UHF-RFID Technology Union Standard, 4th
edition), application guide §7 / §9 and Annex A.

A 96-bit CULTU EPC is 12 bytes:

```text
[framework header 4 bytes] + [Annex A payload 8 bytes]
 byte 0..3                    byte 4..11
```

| Bytes | Field |
| --- | --- |
| 0 | security bit 7, reserved bits 6–5, sorting bits 4–0 |
| 1 | coding type bits 7–6, data-model version bits 5–0 |
| 2–3 | content index, unsigned 16-bit big-endian |
| 4… | item identifier |

The first four bytes are the **framework header** (security, sorting, coding
type, model version, content index). The remaining bytes are the **item
identifier payload** encoded by Annex A.

`CultuTagCodec` handles the complete EPC. `EpcCodec` handles only the payload
bytes and knows nothing about the framework header.

Coding type `00` is a 12-byte (96-bit) EPC whose 8-byte payload is Annex A
compressed. Type `01` is a 16-byte (128-bit) EPC with a 12-byte Annex A
payload. Type `10` is a 144-bit-or-above EPC: the identifier is 14 raw
ISO/IEC 646 bytes in the first 18 bytes, right-padded with `NUL`; extra
capacity beyond 18 bytes is ignored. Type `11` is reserved and rejected.

Type of usage (document vs shelf/layer) is not an EPC field.

```kotlin
import com.xingzhi.rfid.uhf.cultu.CultuTag
import com.xingzhi.rfid.uhf.cultu.CultuTagCodec

val tag = CultuTagCodec.decode(epc)
val barcode = tag.itemIdentifier
val onLoan = tag.security
val model = tag.modelVersion

val written = CultuTagCodec.encode(
    CultuTag(
        security = false,
        reserved = 0,
        sorting = 0,
        codingType = 0,
        modelVersion = 4,
        contentIndex = 0,
        itemIdentifier = "ABC0123456789_",
    ),
)
```

Malformed or reserved EPCs throw `CultuFormatException`.

### UHF — Annex A payload only

```kotlin
import com.xingzhi.rfid.uhf.cultu.EpcCodec

val epc96 = EpcCodec.encode96("ABC0123456789_")
val hex96 = EpcCodec.encode96Hex("ABC0123456789_")
val barcode = EpcCodec.decode96(epc96)

val epc128 = EpcCodec.encode128("ABC0123456789_")
```

## Test vectors

Tests use golden vectors from two sources:

| Source | Count | What it covers |
| --- | --- | --- |
| C reference (`docs/Java/TestEpcCodec.java`, ported from `src/C/iRFID_96bit.c` / `iRFID_128bit.c`) | 14 barcodes × 2 widths | Annex A payload encode/decode and round-trip |
| EpcCodecDemo 96-bit report (`96-bit.html`) | 25 full 12-byte EPCs | Framework header `A1 04 00 00` + payload decode and round-trip via `CultuTagCodec` |

The C reference vectors exercise payload bytes only. The EpcCodecDemo vectors
exercise the default deployment header (security on-loan, reserved 1, sorting 1,
model version 4, content index 0) together with short and long barcodes,
boundary lengths, and mixed alphanumeric identifiers.

HF tests include RobotDroid and Inventory user-memory fixtures.

Run tests locally:

```bash
./gradlew :rfid-codec:test
```

Java 17 is required for the Gradle toolchain.

## Development

This repository publishes a plain JVM library through GitHub Actions
(`OpenXingZhi/AndroidCI/.github/workflows/gradle-library.yml`).

```bash
./gradlew :rfid-codec:build
./gradlew :rfid-codec:publishToMavenLocal   # optional local install
```

Tag releases as `v*.*.*` to trigger CI publish to GitHub Packages.
