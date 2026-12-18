# A70 Root Research

Device-specific Android research for the Samsung Galaxy A70 (SM-A705FN), focused on compatibility analysis, safe diagnostics, and evaluating the feasibility and risks of temporary privilege elevation.

> **Current status:** this repository does not provide a working root method. The included Android app is a read-only Shizuku-based preflight tool. It reports device identity and selected environment properties; it does not obtain root, exploit the kernel, change SELinux, write kernel settings, or flash partitions.

## Target device profile

| Property | Observed target |
|---|---|
| Model | Samsung Galaxy A70 (SM-A705FN) |
| Device / product | `a70q` / `a70qxx` |
| Android | 11 (API 30) |
| Build fingerprint | `samsung/a70qxx/a70q:11/RP1A.200720.012/A705FNXXU5DXD2:user/release-keys` |
| Firmware / bootloader | `A705FNXXU5DXD2` |
| Kernel | `4.14.190-24363203-abA705FNXXU5DXD2` |
| ABI | `arm64-v8a` |
| SoC | Qualcomm Snapdragon 675 (SM6150) |

This is a device-and-firmware-specific research profile, not a claim that other A70 variants or firmware builds are compatible.

## Included app

The Android app connects to Shizuku and runs read-only checks for:
- exact build fingerprint, kernel, device/product, Android API and ABI;
- Shizuku UserService UID;
- bootloader and verified-boot properties;
- SELinux state and process context;
- selected procfs values;
- temporary-directory writability and basic helper availability.

The app labels unavailable values explicitly. A successful preflight means only that the listed checks passed; it does **not** prove exploitability, root access, or device safety for an exploit.

## Build

The project uses Android Gradle Plugin 8.7.3, Kotlin 2.0.21, JDK 17, and Shizuku API 13.1.5.

With Android SDK platform 35 and Gradle 8.9 installed:

```sh
gradle --no-daemon :app:assembleDebug
```

GitHub Actions builds a debug APK on pushes and pull requests. Build success is not equivalent to device testing.

## Development principles

- Keep diagnostics read-only by default.
- Never infer compatibility from a shared Android or kernel version alone.
- Record exact firmware identity and provenance for all device observations.
- Distinguish source review, compilation, emulator testing, and physical-device testing.
- Do not publish offsets, payloads, or instructions that turn an unverified privilege-escalation chain into an operational exploit.

## Project status

See [device profile](docs/DEVICE_PROFILE.md), [development status](docs/STATUS.md), and [safety notes](docs/SAFETY.md).

## Maintainer

Maintained by [@omar49382](https://github.com/omar49382). Contributions that improve safe diagnostics, reproducibility, documentation, and device compatibility reporting are welcome.
