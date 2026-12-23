# Engine seam

The app talks to rendering through `RenderEngine`. The current engine (`NativeEngine`, amengine + Skia) is its
first implementation. With nothing switched, every call goes straight to it.

## Layers
| Piece | File | Role |
|---|---|---|
| `EngineThread` | android `engine/` | Owns the engine thread. UI and model code use this facade. |
| `RenderEngine` | android `engine/RenderEngine.kt` | One renderer instance: scene, media, frames, hit tests, stills. |
| `RenderEngineFactory` | android `engine/EngineParts.kt` | Creates renderers and answers instance-free questions. |
| `EffectSandbox` | shared `engine/EffectSandbox.kt` | The small part shared code may use (effect previews). |
| `EngineMath` | shared `engine/EngineMath.kt` | Easing, shape outlines, text blip times. |

## Switchable parts
| Part | Switch | When it takes effect |
|---|---|---|
| One effect (blur, bloom, glow and so on are effects) | `EngineParts.effects[id] = replacementXml` | After `EngineThread.restart()` |
| Whole renderer, including compositing | `EngineParts.renderer = factory` | After `EngineThread.restart()` |
| Video export | `EngineParts.videoExport = exporter` | Next export |
| Engine maths | `EngineMath.current = impl` | Next call (results already cached stay) |
| Audio export | `EngineParts.audioExport = exporter` | Next export |
| Demuxer, still-frame grabber | `MediaReadersPart.demuxer` / `.grabber` | Next media opened |
| Video frame queue | `DecodedFramesPart.replacement = factory` | Next decoder opened |

To compare a new part with the old one: render the same project with the switch off, turn it on, render again,
turn it off. The `swap` job in `android/src/debug/.../Chunk3Check.kt` does exactly this for `absent.invert` on an
emulator and requires the third frame to equal the first.

## Not behind a switch yet
- Compositing and blend modes can only be replaced together with the whole renderer.
- Video and audio codecs (MediaCodec, Ffamp decode), audio FX, and the AI and tracking native libraries are
  still called directly. Add a switch here before replacing one of them.
- The desktop and iOS stand-ins keep their own engines and are not part of the Android seam.
