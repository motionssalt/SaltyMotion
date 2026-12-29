Early test build of the video fixes. **This is not the finished checkpoint:** part of PART A and all of PART B are still to do.

Changed:
- Scrubbing and playing clips with few keyframes no longer restarts decoding from the first frame.
- A slow clip now keeps updating while you scrub.
- The preview waits for the surface to finish resizing before drawing (the canvas flash).

Not done yet: automatic low-resolution proxy for unsupported clips, test-clip reproduction on an emulator, video pre-render fix, the playback report button, and the SM effects.

Not tried on a real phone. Please install over your current build (use the universal APK) and try the clip that failed.
