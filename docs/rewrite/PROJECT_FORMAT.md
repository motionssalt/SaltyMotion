# Project file format and compatibility (M4)

Part A documents the **old** format (AbsentMotion 5.6.0 as used by the Salty Motion fork) from real code and fixtures. Part B specifies the **new** format. Part C recommends how to handle old projects.

## A. Old format (verified)

### A1. Container and storage
- A project is **one XML file** `<root>/projects/<id>.xml` (`library/ProjectStore.kt:38,397` `sceneFile(id)`), a thumbnail `<id>.png` next to it (`thumbnailFile`, line 389), an index `<root>/projects.index` and `links.index`, kept media under `<root>/media/<id>/` (`mediaDir`, line 261), crash recovery drafts under `<root>/recovery/<id>.xml` (line 134), version history via `library/ProjectVersions.kt`, templates as `<root>/templates/<name>/scene.xml`.
- Saves are atomic: `writeFileAtomically` writes `<name>.tmp` and renames (`ProjectStore.kt:485-487`), with an adaptive debounce in `ProjectSaver` (`SaveQueue.kt:64-72`).
- The file is plain text XML written by `XmlNode.writeXml` (`model/XmlNode.kt`), UTF-8, two-space indent, floats as `%.6f` strings, colours `#aarrggbb`.

### A2. Schema (root `<scene>`)
Attributes written by `Scene.create` (`model/Scene.kt:236-250`): `title, width, height, exportWidth, exportHeight, precompose="dynamicResolution", bgcolor, totalTime (ms, last frame inclusive-ish: fixtures use 4999 for 5 s), fps, depthOrder, amver, ffver, am, amplatform, retime ("freeze"...), retimeAdaptFPS`. `type="element"` marks reusable elements (`Scene.isElement`). Optional `exportWidth/exportHeight` differ from composition size.
Children, in document order:
| Element | Meaning | Example (from `testdata/scenes/media.xml`) |
|---|---|---|
| `<media uri filename title type size orientation duration fps infoUpdated width height>` | declaration of every imported file | `<media uri="testdata/media/test-video.mp4" type="video/mp4" duration="5000000" fps="30.00" width="1280" height="720"/>` (duration in microseconds) |
| `<bookmark t=ms [beat] [smColor]>` | timeline marker (Salty: `smColor`) | `<bookmark t="500"/>` (`testdata/scenes/audit.xml`) |
| `<shape id startTime endTime label fillType mediaFillMode s fillImage/fillVideo inTime outTime speed ...>` | vector shape **and** image/video (media fill) | see below |
| `<text id ... size font wrapWidth align>` with `<content>` | text layer | `font="googlefonts?name=Roboto&amp;weight=700"` |
| `<drawing>`, `<embedScene>`, `<camera>`, `<audio>`, `<nullobj>`, `<model>`, `<light>` | other layer tags (`Scene.LAYER_TAGS`) | |
Layer children: `<transform>` with `<location value="x,y,z"/>`, `<rotation value/>`, `<scale/>`, `<opacity value/>`, anchor etc.; `<property name type value>` (e.g. `size` vec2); `<fillColor value/>`, `<gradient .../>`, `<border direction id><color/><size/></border>`, `<effect id="absent.<key>" locallyApplied="true"> <property name type value | <kf .../>/></effect>`, masks, blend (`blend` attribute), pivot, layer styles.

### A3. Layer time
`startTime`/`endTime` in **milliseconds** on the parent timeline; `inTime/outTime/speed` for video trim and speed; `Scene.frameAt(ms)` converts with `fps`. Layer-local timing for animation uses the keyframe normalised time below.

### A4. Keyframes
`model/Keyframes.kt`: keyframes are `<kf t v e [gen]>` children of the animated element (line 105: `children.filter { it.name == "kf" }`), attributes `t` (a float **normalised 0..1 across the layer's duration**, `%.6f`), `v` (value string: scalars or comma lists), `e` (easing string such as `cubicBezier 0.42 0 0.58 1`, `bounce 0.3 0.8`, ...; evaluated in C++ by `nativeEase`/`Anim::get`), `gen` (generated key marker). Unknown key attributes are preserved (`KnownKeyAttributes`, line 14, `n.attrs - KnownKeyAttributes`). A non-animated value is the `value="..."` attribute; setting keys removes `value` (line 112). Consequence: **trimming or moving a layer's duration rescales every keyframe** (hence `Scene.retime*` and `NestedScenes` code), a known design weakness the new format fixes by using absolute layer-local time.

### A5. Effects
`<effect id="absent.<key>">` where `<key>` is the file name of `shared/assets/effects/<key>.json`. Parameters are `<property name type value>` or keyed `<kf>` children, with types from the JSON (`float`, `angle`, `point`, `vec2`, `color`, `bool`, `choice`, `text`). Defaults come from the JSON definition, and only non-default values need to be written (inferred from fixtures: `effects-fixture.xml` writes explicit values; engine falls back to definition defaults via `LayerEffect::prop`).

### A6. Versioning and compatibility
`amver` attribute = `NATIVE_AMVER = "1002592"` for projects written by this app; `Scene.fromAlight` (`Scene.kt:16`) treats `am` starting with `com.alightcreative` or any other `amver` as an Alight Motion import (fixture `testdata/alight/effects-fixture.xml`: `amver="1028425" am="com.alightcreative.motion/5.0.273.1028425"`). `compat/EffectMigration.kt`, `ForeignEffectIds.kt`, `FlaImport.kt` translate foreign effect ids. There is **no per-feature schema version**; evolution is by tolerant parsing (unknown attributes/children are preserved by the generic `XmlNode` tree, which is also why upstream readers preserve `smColor`). Parse-time repairs: `withoutAnyValueLinks`, `withoutStrayBlends`, `withTextEffectsMigrated` (Salty, round 3), `uniqueIds` (`Scene.parse`, line 228).

### A7. What the Salty fork changed
- New effect ids: `absent.saltydeepglow`, `absent.smtimeslice`, `absent.smrgbsplit`, `absent.smjaws`, `absent.smripple`, `absent.smoptics`, `absent.smkinetictext`, `absent.smtextexplosion` (`SaltyNamingRuleTest.kt:16` lists the keys). They keep the `absent.` prefix so upstream parsers load the file and treat them as unknown effects.
- Marker colour: optional attribute `smColor` on `<bookmark>` (`salty/MarkerColors.kt:20`), omitted for Default.
- Text-effect parameters were migrated in round 3 (`TextEffectMigration.kt`, `Scene.parse`): older projects with per-unit curve parameters are rewritten on load.
- No other schema additions were found. Pre-render cache is not stored in the project (separate `PreviewCache` files).
- **Fixture quirk worth knowing:** `android/src/test/kotlin/app/absentmotion/editor/SaltyPreRenderCacheTest.kt:21-22` builds effect XML with `<property><key t value/></property>` while the real parser reads `<kf t v e>` (`Keyframes.kt:105`). That test checks cache invalidation rather than keyframe parsing, but it shows tests were written against hand-made XML, not real fixtures. The new app's format tests must use real serialised output.

### A8. Weaknesses for a rewrite
1. Everything is strings; no static types, no schema; invariants live in scattered helpers.
2. Keyframe time normalised to layer duration (A4).
3. Whole project in one file: every edit rewrites it (mitigated by atomic temp+rename and debounce).
4. Media referenced by `uri` strings (content://, file paths) with ad-hoc relink (`library/MediaRelink.kt`).
5. Effects identified by file-name keys with no version; changing an effect's parameters silently changes old projects.

## B. New format (`.smproj`), specification

Goals: typed, versioned, forward compatible, crash safe, fast to load, media by reference, stable effect ids, parameter values independent of layer duration.

### B1. Container
A **project folder** (not a single file) under app storage: `projects/<uuid>/`
```
project.json            main document (this spec), UTF-8 JSON, written atomically (temp + fsync + rename)
project.json.bak        previous good copy (rename on every successful save)
thumb.webp              project thumbnail
media/                  copies of imported media if the user chose "keep a copy" (optional)
proxies/                generated intra-frame proxies (rebuildable cache, never needed to open)
cache/                  pre-render segments (rebuildable)
history/                optional on-disk undo tree snapshots (rebuildable, can be dropped)
recovery/               autosave drafts
```
Export/share form: `*.smproj.zip` (or `.smproj` extension) = zip of `project.json`, `thumb.webp` and optionally `media/`. Opening zips is an import step into a new folder.
Reason for folder over single file: partial writes can never corrupt the whole project, proxies/caches live beside it and can be deleted without touching the document.

### B2. Top level (`project.json`)
| Field | Type | Notes |
|---|---|---|
| `format` | string | always `"salty-motion-project"` |
| `schema` | int | monotonically increasing schema version, starts at `1`. Readers refuse `schema > supported` unless `minReader <= supported` |
| `minReader` | int | lowest reader schema able to open it read-write without losing data |
| `appVersion` | string | writer version, informational |
| `id` | string (uuid) | stable project id |
| `title` | string | |
| `created`, `modified` | int64 | epoch ms |
| `canvas` | object | `{ "width": int, "height": int, "fps": {"num": int, "den": int}, "background": "#AARRGGBB", "exportWidth": int, "exportHeight": int }` |
| `duration` | int64 | microseconds (µs); all times in the file are int64 µs |
| `media` | array | media declarations (B3) |
| `tracks` | array | layer list in z-order bottom -> top (B4) |
| `markers` | array | `{ "t": µs, "color": "default|ruby|...|#AARRGGBB", "label": string?, "beat": bool }` |
| `playhead` | int64 | last position |
| `viewState` | object? | UI-only state (zoom, selected layer); ignorable |
| `x` | object | **extension bag**: any unknown top-level keys are kept verbatim on save (forward compat) |

### B3. Media declaration
`{ "id": "m1", "kind": "video|image|audio|gif|font", "uri": "content://... or relative path media/xyz.mp4", "name": string, "mime": string, "sizeBytes": int64, "contentHash": string?, "width": int, "height": int, "durationUs": int64, "fps": number?, "rotation": int, "hasAlpha": bool, "colorSpace": string?, "added": int64 }`. `contentHash` (cheap hash of first/last MB + size) powers relink (replaces `MediaRelink` heuristics). Layers refer to media by `id`, never by uri.

### B4. Layer
```json
{
  "id": "L12",                       // string, unique within project, stable across edits
  "type": "media|shape|text|group|composition|audio|null|adjustment|camera",
  "name": "Title",
  "start": 0, "end": 4999000,        // µs on the parent timeline
  "enabled": true, "locked": false, "solo": false,
  "blend": "normal",                 // stable string id from the blend catalogue
  "opacity": {"v": 1.0},             // every animatable value is an Animatable (B5)
  "transform": {"position": {"v": [540, 400]}, "scale": {"v": [1, 1]}, "rotation": {"v": 0}, "anchor": {"v": [0, 0]}, "skew": ..},
  "source": { "mediaId": "m3", "in": 0, "out": 5000000, "speed": 1.0, "fillMode": "fill" },   // media layers only
  "content": { ... },                // type-specific payload (shape geometry, text runs, nested composition id)
  "masks": [ ... ],
  "matte": {"layerId": "L3", "mode": "alpha|luma|inverted"},
  "effects": [ { "id": "sm.deepglow", "ver": 1, "enabled": true, "params": { "exposure": {"v": 2.0}, "radius": {"v": 220} } } ],
  "x": {}
}
```
- Layer-local time: **all keyframe times are µs relative to `start` of the layer** (not normalised), so trimming a layer does not move keys (fixes A4).
- Effects are an ordered array; `id` is a stable namespaced id (`sm.*` for Salty Motion's own effects, `lib.*` for community/extra), `ver` is the effect-definition version used to write the params so a changed definition can run a migration. Only non-default params are written; unknown params are preserved in a `x` bag.

### B5. Animatable
`{ "v": <static value> }` or `{ "keys": [ { "t": µs, "v": value, "ease": "linear|hold|bezier(x1,y1,x2,y2)|spring(...)|named", "in": {...}?, "out": {...}? } ] }`. Value shapes: number, `[x,y]`, `[x,y,z]`, `"#AARRGGBB"`, bool, enum string. Keys must be sorted by `t` and unique. Optional `"expr"` reserved for future use (not written in v1).

### B6. Compatibility rules
1. Writers always write `schema` and `minReader`. Adding optional fields does not bump `minReader`.
2. Readers ignore unknown keys and re-emit them (`x` bags and a lossless `JsonObject` extras on every typed class).
3. A breaking change bumps `schema` and `minReader`, and ships a migration `migrate(n -> n+1)` plus a golden file per schema version in the test suite.
4. Effect ids are never reused; a removed effect stays loadable as "missing effect" with its params kept.
5. Saves go through a single-writer queue with the atomic protocol of B1; load tries `project.json`, then `.bak`, then `recovery/`.
6. IDs: layer ids are never reused inside one project.

### B7. Size and speed
Estimated load cost: JSON parse of a 150-layer project (~0.2-0.5 MB) is a few ms on a phone (the measured desktop XML parse of a 181 KB scene was 2.06 ms, see PERFORMANCE_FINDINGS.md section 4; JSON with a streaming parser should be in the same range; hypothesis). Undo uses immutable typed values with structural sharing, so memory is proportional to edits, not project size.

## C. Importing old projects: recommendation and cost
Options and cost (builder-session estimate; one session = one focused AI-agent run of a phase):
| Option | What it covers | Cost | Recommendation |
|---|---|---|---|
| C0 No import | nothing | 0 | acceptable for v1 |
| C1 **Salty Motion fork projects only** (`am="app.absentmotion"`) | shapes, text, media layers, transform + keyframes, markers, SM effects and the effects that are ported in P1 | about 2 sessions: XML reader (`XmlNode`-like), mapping tables, keyframe re-timing (normalised -> absolute µs using layer duration), unknown-effect fallback ("missing effect" placeholder), golden fixtures from `testdata/scenes/*.xml` | **Recommended as a LATER item (phase P12), after v1 works.** Victor's own old projects are the only ones that matter |
| C2 Full AbsentMotion + Alight import | everything incl. 250 effects, styles, 3D, particles, model layers | 6+ sessions, ongoing | **No.** Effects will not all exist; partial fidelity creates bug reports |
Design hooks to keep C1 cheap: stable effect id mapping table `absent.smtimeslice -> sm.timeslice` etc.; `x` bag preserving unmapped data; keep `Scene.parse` repair order in mind (value links, stray blends, text-effect migration); read `testdata/scenes/*.xml` as importer golden inputs.
Licence note for the importer: the XML schema is an interface; reimplement the reader from this document (preferred, option a). If any upstream parser code is reused, keep the Apache-2.0 header and record it in `LICENSES_AND_ATTRIBUTION.md`.
