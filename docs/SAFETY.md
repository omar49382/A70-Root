# Safety and scope

This project concerns low-level Android security research on a specific Samsung Galaxy A70 firmware build.

The public repository intentionally contains the read-only diagnostic app and supporting documentation only. It does not contain kernel exploit payloads, device-specific exploit offsets, or a launcher for a privilege-escalation chain.

The preflight app:
- does not request or claim root;
- does not write kernel parameters;
- does not change SELinux enforcement;
- does not flash partitions or modify boot images;
- does not unlock the bootloader;
- does not make persistent system changes.

A passing diagnostic report is not evidence that a kernel exploit is safe or reliable. Any future security research must be independently reviewed, carefully scoped, and documented with clear test provenance. Avoid testing unverified low-level code on a daily-use device.
