Engine optimisation pre-release. Installs over the previous build (same app id and key).

- More accurate blur, glow and threshold effects are the normal behaviour, now including the tinted Soft Glow check.
- Pictures shrunk to less than half size no longer shimmer, also when cropped.
- Faster box blur, glows and export of effect-heavy clips (measured on an emulator only).
- Dragging the playhead draws at half size.
- Pre-render is limited by free storage only (1 GB is kept free). Its file is deleted on Clear (long press on Pre-render), on closing the project and when storage runs low.
- A single Gaussian blur layer and the radial blur are still slower than before.
- Not tried on a real phone. If something looks wrong: About, tap the version seven times, turn on Safe render mode, restart the app.

index.html (attached) compares old, new and reference images. PERF.md has the timings.
