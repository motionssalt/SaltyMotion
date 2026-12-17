# Salty Motion build checkpoint, 2026-12-18

Done: U0, U1, U2, P0. In progress: U3 (app shell to the AbsentMotion spec). Pending: P3 to P13 (including P8b, P8c). The build is far from finished; no stable release exists.

This session: added the Allow landscape and Tap-the-dimmed-background-to-close settings (model, persistence with a test, Settings > Editor switches, orientation lock, scrim dismissal). Strict CI run 50187121414 passed (unit tests, dependency allow-list); merged to private main. Earlier this week: New Layer Length setting and its use for new layers (CI 50179885900, 50181527117 green).

Still open in U3: Theme color, App font, media folder rows, Export detail pages, Add/Media popup restyle, Animate/Transition buttons, light-theme conformance capture. Known issues: not tested on a physical phone; Transform panel has no Skew tab; Fit/Fill/Stretch/Flip need an AbsentMotion location.

Latest signed APK pre-release: sm-0.5.13. No APK was published this session.

Needs Victor: 1. Rotate the GitHub token that was pasted in plaintext in the prompt.
