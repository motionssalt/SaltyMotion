# Salty Motion build report, 2026-12-17 (session 5)

The rebuild is NOT finished.

## Done
- R0, U0, U1, U2, P0.
- U3 (in progress): Home, New Project, project settings, editor frame, Layer Tools page, Add popup.

## Remaining
- U3: app Settings, Add popup media gallery and tab icons, Animate/Transition buttons, menus, timeline row header, New Project extras, emulator side-by-side capture.
- P3 to P13 (including P8b and P8c) in the new queue. P3 to P5 engine work exists from attempt 1 but has not been re-verified against the new UI.

## Verified
- Unit, gesture and golden tests: run 50034039332.
- Signed, obfuscated release with certificate check: run 50034818508.
- Install and basic navigation on an Android emulator: run 50036478489. No physical-phone test.

## Latest APKs
https://github.com/motionssalt/SaltyMotion/releases/tag/sm-0.5.11
Most phones: arm64-v8a. Older 32-bit phones: armeabi-v7a. Unsure: universal.

## Known issues
- Settings, Export, Media tab and layer panels still have the old styling.
- Several tool tiles are disabled until their features are built.
- Export is a placeholder; audio and pre-render are not built.

## The fork
Preserved in the private repo and re-published as "Salty Motion Classic (archived build)".
