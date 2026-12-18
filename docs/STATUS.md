# Development status

## Read-only preflight

The current app version is 0.7.0. It connects to Shizuku, verifies the UserService UID, and collects device/build information plus selected read-only environment checks.

The report keeps two concepts separate:
- `PROFILE` checks the exact configured device, firmware fingerprint, kernel, Android API, and ABI.
- `ENVIRONMENT` summarizes temporary-directory writability and required helper availability.

This prevents a missing helper or a storage permission issue from being misreported as a device/firmware mismatch. Individual checks remain visible in the report.

A reported preflight run returned:
- `PROFILE=PASS`
- `UID=PASS value=2000 expected=2000`
- matching A70 DXD2 fingerprint and kernel
- `SELINUX_ENFORCE=1`
- `SELINUX_CONTEXT=u:r:shell:s0`
- temporary storage and helper checks passing
- `CORE_PATTERN=<unavailable:FileNotFoundException>`

The unavailable core-pattern value is a failed read of that procfs path in the app's current context, not proof of an empty value and not a preflight profile failure.

## Root status

No working temporary-root method is currently demonstrated by this public project. The diagnostic APK does not attempt root. No claim of successful root on the physical device is made.

## Verification terminology

- **Source inspected:** code was reviewed.
- **CI built:** GitHub Actions produced an APK.
- **Installed:** APK was installed on a device.
- **Device tested:** behavior was observed on the physical target.
- **Root verified:** an independent UID/capability check confirmed root.

These are separate milestones and must not be conflated.
