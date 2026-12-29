# Video playback, before and after (emulator, software decoders; not a phone)

## Before (18915c93d, run 52482349195)
| clip | exact seeks right/shown | seek median/max ms | play frames/due | play longest gap ms | scrub frames | scrub longest gap ms | error |
|---|---|---|---|---|---|---|---|
| audio_only.m4a | -/- | 0/0 | -/- | 0 | - | 0 |  |
| h264_1080p30.mp4 | 50/50 | 264/814 | 159/180 | 468 | 118 | 2072 |  |
| h264_1080p60.mp4 | 50/50 | 554/1050 | 254/360 | 375 | 0 | 6017 |  |
| h264_4k30.mp4 | 50/50 | 912/2000 | 5/120 | 1649 | 0 | 6019 |  |
| hevc10_1080p.mp4 | -/- | 0/0 | -/- | 0 | - | 0 | IllegalStateException: Pending dequeue output buffer request cancelled
; IllegalStateException: Pending dequeue output buffer request cancelled
; IllegalStateException: Pending dequeue output buffer request cancelled
 |
| hevc8_1080p.mp4 | 50/50 | 348/604 | 167/180 | 349 | 2 | 4080 |  |
| longgop_1080p.mp4 | 50/50 | 1577/4211 | 172/181 | 234 | 0 | 6014 |  |
| odd_853x481.mp4 | 50/50 | 128/306 | 178/180 | 45 | 178 | 3013 |  |
| rotated_720p.mp4 | 50/50 | 223/474 | 174/180 | 189 | 157 | 831 |  |
| vfr_720p.mp4 | 50/50 | 277/526 | 96/104 | 242 | 108 | 1587 |  |

## After seek and starvation fixes (0d7c6517e, run 52482290631)
| clip | exact seeks right/shown | seek median/max ms | play frames/due | play longest gap ms | scrub frames | scrub longest gap ms | error |
|---|---|---|---|---|---|---|---|
| audio_only.m4a | -/- | 0/0 | -/- | 0 | - | 0 |  |
| h264_1080p30.mp4 | 50/50 | 262/701 | 173/180 | 266 | 145 | 750 |  |
| h264_1080p60.mp4 | 50/50 | 417/922 | 329/360 | 253 | 12 | 891 |  |
| h264_4k30.mp4 | 50/50 | 702/1573 | 7/120 | 1160 | 8 | 1388 |  |
| hevc10_1080p.mp4 | -/- | 0/0 | -/- | 0 | - | 0 | IllegalStateException: Invalid to call at Released state; only valid in executing state
; IllegalStateException: Pending dequeue output buffer request cancelled
; IllegalStateException:  |
| hevc8_1080p.mp4 | 50/50 | 279/483 | 173/180 | 196 | 137 | 734 |  |
| longgop_1080p.mp4 | 50/50 | 793/2798 | 174/181 | 174 | 10 | 2052 |  |
| odd_853x481.mp4 | 50/50 | 99/246 | 178/180 | 43 | 318 | 541 |  |
| rotated_720p.mp4 | 50/50 | 176/344 | 176/180 | 104 | 186 | 551 |  |
| vfr_720p.mp4 | 50/50 | 204/384 | 99/104 | 240 | 116 | 674 |  |

10-bit HEVC fails both before and after with codec state errors; unconfirmed whether this is emulator only. Play and scrub call the decoder directly, so proxies are not exercised.
