# Edit operations map (upstream v5.7.1)
## The single write path (read)
- `shared/kotlin/app/absentmotion/editor/EditorState.kt`:502 `EditorState.edit(key, pivot) { scene -> scene }`: every edit is a pure `Scene` to `Scene` change; a shared `key` merges a gesture into one undo step.
- `editSelected` :637; `undo` :668; `redo` :675; `apply` :682; `EditHistory` :752.
- A command layer can therefore wrap `EditorState.edit`. **Inferred:** some panels call `edit` directly, so their operations have no named function below (see the second list).
## Named operations (`fun EditorState.x`, 155 found; behaviour **inferred** from names)
| operation | file:line |
|---|---|
| addRecording | shared/kotlin/app/absentmotion/editor/AudioActions.kt:15 |
| addAudio | shared/kotlin/app/absentmotion/editor/AudioActions.kt:30 |
| extractAudio | shared/kotlin/app/absentmotion/editor/AudioActions.kt:46 |
| setGain | shared/kotlin/app/absentmotion/editor/AudioActions.kt:55 |
| applyBeatLinkHits | shared/kotlin/app/absentmotion/editor/BeatLinkActions.kt:10 |
| applyBeatLink | shared/kotlin/app/absentmotion/editor/BeatLinkActions.kt:65 |
| unlinkBeatLink | shared/kotlin/app/absentmotion/editor/BeatLinkActions.kt:82 |
| unlinkAllBeatLinks | shared/kotlin/app/absentmotion/editor/BeatLinkActions.kt:86 |
| toggleBookmark | shared/kotlin/app/absentmotion/editor/BookmarkActions.kt:26 |
| removeAllBookmarks | shared/kotlin/app/absentmotion/editor/BookmarkActions.kt:28 |
| applyBeatMarkers | shared/kotlin/app/absentmotion/editor/BookmarkActions.kt:89 |
| clearClipBookmarks | shared/kotlin/app/absentmotion/editor/BookmarkActions.kt:119 |
| markBeatsNote | shared/kotlin/app/absentmotion/editor/BookmarkActions.kt:132 |
| markBeats | shared/kotlin/app/absentmotion/editor/BookmarkActions.kt:143 |
| activeCropBox | shared/kotlin/app/absentmotion/editor/CropActions.kt:33 |
| openCrop | shared/kotlin/app/absentmotion/editor/CropActions.kt:38 |
| discardUntouchedAddedCrop | shared/kotlin/app/absentmotion/editor/CropActions.kt:59 |
| closeRealCrop | shared/kotlin/app/absentmotion/editor/CropActions.kt:65 |
| setCrop | shared/kotlin/app/absentmotion/editor/CropActions.kt:72 |
| toggleCropKeyframes | shared/kotlin/app/absentmotion/editor/CropActions.kt:77 |
| applyRealCrop | shared/kotlin/app/absentmotion/editor/CropActions.kt:163 |
| resetRealCrop | shared/kotlin/app/absentmotion/editor/CropActions.kt:174 |
| startFreehand | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:200 |
| editDrawing | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:205 |
| paintOnLayer | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:210 |
| maskBrush | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:215 |
| toggleMaskBrush | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:226 |
| drawOnLayer | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:237 |
| switchBrushMask | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:251 |
| cutBrushMask | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:253 |
| startVectorDrawing | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:262 |
| editPoints | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:268 |
| dropsOnLeave | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:274 |
| leaveDrawing | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:283 |
| convertToPoints | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:305 |
| requestPoints | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:314 |
| convertToOutline | shared/kotlin/app/absentmotion/editor/DrawingMode.kt:323 |
| goTo | shared/kotlin/app/absentmotion/editor/EditDescription.kt:60 |
| addShape | shared/kotlin/app/absentmotion/editor/EditorActions.kt:46 |
| stepBack | shared/kotlin/app/absentmotion/editor/EditorActions.kt:73 |
| openTransformTab | shared/kotlin/app/absentmotion/editor/EditorActions.kt:91 |
| deselectLayer | shared/kotlin/app/absentmotion/editor/EditorActions.kt:103 |
| switchLayer | shared/kotlin/app/absentmotion/editor/EditorActions.kt:123 |
| clearSelection | shared/kotlin/app/absentmotion/editor/EditorActions.kt:139 |
| selectAll | shared/kotlin/app/absentmotion/editor/EditorActions.kt:144 |
| deleteSelected | shared/kotlin/app/absentmotion/editor/EditorActions.kt:150 |
| duplicateSelected | shared/kotlin/app/absentmotion/editor/EditorActions.kt:156 |
| toggleHidden | shared/kotlin/app/absentmotion/editor/EditorActions.kt:163 |
| setLock | shared/kotlin/app/absentmotion/editor/EditorActions.kt:165 |
| toggleLock | shared/kotlin/app/absentmotion/editor/EditorActions.kt:167 |
| trimStart | shared/kotlin/app/absentmotion/editor/EditorActions.kt:172 |
| trimEnd | shared/kotlin/app/absentmotion/editor/EditorActions.kt:177 |
| trimChosen | shared/kotlin/app/absentmotion/editor/EditorActions.kt:182 |
| split | shared/kotlin/app/absentmotion/editor/EditorActions.kt:198 |
| skipBack | shared/kotlin/app/absentmotion/editor/EditorActions.kt:223 |
| skipForward | shared/kotlin/app/absentmotion/editor/EditorActions.kt:229 |
| jumpAlong | shared/kotlin/app/absentmotion/editor/EditorActions.kt:236 |
| resetTransform | shared/kotlin/app/absentmotion/editor/EditorActions.kt:244 |
| toggleKeyframe | shared/kotlin/app/absentmotion/editor/EditorActions.kt:266 |
| setEasing | shared/kotlin/app/absentmotion/editor/EditorActions.kt:284 |
| openEasing | shared/kotlin/app/absentmotion/editor/EditorActions.kt:290 |
| gotoStretch | shared/kotlin/app/absentmotion/editor/EditorActions.kt:300 |
| hasStretch | shared/kotlin/app/absentmotion/editor/EditorActions.kt:305 |
| copyCurve | shared/kotlin/app/absentmotion/editor/EditorActions.kt:323 |
| pasteCurve | shared/kotlin/app/absentmotion/editor/EditorActions.kt:327 |
| pasteCurveToAll | shared/kotlin/app/absentmotion/editor/EditorActions.kt:331 |
| flip | shared/kotlin/app/absentmotion/editor/EditorActions.kt:342 |
| addEffectToChosen | shared/kotlin/app/absentmotion/editor/EditorActions.kt:358 |
| removeAudioOfChosen | shared/kotlin/app/absentmotion/editor/EditorActions.kt:364 |
| pasteEffectsOnChosen | shared/kotlin/app/absentmotion/editor/EditorActions.kt:370 |
| moveChosen | shared/kotlin/app/absentmotion/editor/EditorActions.kt:396 |
| copySelected | shared/kotlin/app/absentmotion/editor/EditorActions.kt:404 |
| duplicateChosen | shared/kotlin/app/absentmotion/editor/EditorActions.kt:424 |
| deleteChosen | shared/kotlin/app/absentmotion/editor/EditorActions.kt:434 |
| pasteLayer | shared/kotlin/app/absentmotion/editor/EditorActions.kt:442 |
| changeSettings | shared/kotlin/app/absentmotion/editor/EditorActions.kt:475 |
| rename | shared/kotlin/app/absentmotion/editor/EditorActions.kt:478 |
| renameLayer | shared/kotlin/app/absentmotion/editor/EditorActions.kt:480 |
| addImage | shared/kotlin/app/absentmotion/editor/EditorActions.kt:482 |
| addSvg | shared/kotlin/app/absentmotion/editor/EditorActions.kt:490 |
| compositionArea | shared/kotlin/app/absentmotion/editor/EditorActions.kt:517 |
| saveToMyElements | shared/kotlin/app/absentmotion/editor/ElementActions.kt:41 |
| addElement | shared/kotlin/app/absentmotion/editor/ElementActions.kt:116 |
| unlinkElement | shared/kotlin/app/absentmotion/editor/ElementActions.kt:145 |
| setElementOption | shared/kotlin/app/absentmotion/editor/ElementActions.kt:147 |
| markIntroEnd | shared/kotlin/app/absentmotion/editor/ElementActions.kt:149 |
| markOutroStart | shared/kotlin/app/absentmotion/editor/ElementActions.kt:153 |
| pickFace | shared/kotlin/app/absentmotion/editor/FaceTrack.kt:232 |
| lookForFaces | shared/kotlin/app/absentmotion/editor/FaceTrack.kt:245 |
| runFaceTracking | shared/kotlin/app/absentmotion/editor/FaceTrack.kt:283 |
| runObjectTracking | shared/kotlin/app/absentmotion/editor/FaceTrack.kt:285 |
| canScreenshot | shared/kotlin/app/absentmotion/editor/FrameScreenshot.kt:48 |
| screenshotFrame | shared/kotlin/app/absentmotion/editor/FrameScreenshot.kt:51 |
| askUngroup | shared/kotlin/app/absentmotion/editor/GroupActions.kt:146 |
| ungroupSelected | shared/kotlin/app/absentmotion/editor/GroupActions.kt:151 |
| keepCopy | shared/kotlin/app/absentmotion/editor/KeepMedia.kt:20 |
| copyLater | shared/kotlin/app/absentmotion/editor/KeepMedia.kt:45 |
| copyKeyframes | shared/kotlin/app/absentmotion/editor/KeyframeCopy.kt:46 |
| pasteKeyframes | shared/kotlin/app/absentmotion/editor/KeyframeCopy.kt:54 |
| addKeyframe | shared/kotlin/app/absentmotion/editor/KeyframeCopy.kt:62 |
| setPivot | shared/kotlin/app/absentmotion/editor/PivotActions.kt:445 |
| resetPivot | shared/kotlin/app/absentmotion/editor/PivotActions.kt:460 |
| pointContours | shared/kotlin/app/absentmotion/editor/PointActions.kt:20 |
| toggleShapeKey | shared/kotlin/app/absentmotion/editor/PointActions.kt:31 |
| shapeKeyFrames | shared/kotlin/app/absentmotion/editor/PointActions.kt:35 |
| onionShape | shared/kotlin/app/absentmotion/editor/PointActions.kt:40 |
| moveSelectedTo | shared/kotlin/app/absentmotion/editor/PointActions.kt:56 |
| pullHandles | shared/kotlin/app/absentmotion/editor/PointActions.kt:69 |
| closePath | shared/kotlin/app/absentmotion/editor/PointActions.kt:76 |
| toggleCurve | shared/kotlin/app/absentmotion/editor/PointActions.kt:84 |
| toggleClosed | shared/kotlin/app/absentmotion/editor/PointActions.kt:93 |
| deletePoint | shared/kotlin/app/absentmotion/editor/PointActions.kt:103 |
| selectAdd | shared/kotlin/app/absentmotion/editor/PointActions.kt:126 |
| placePoint | shared/kotlin/app/absentmotion/editor/PointActions.kt:135 |
| gotoContour | shared/kotlin/app/absentmotion/editor/PointActions.kt:154 |
| savePreset | shared/kotlin/app/absentmotion/editor/PresetActions.kt:48 |
| applyPreset | shared/kotlin/app/absentmotion/editor/PresetActions.kt:54 |
| edgePicture | shared/kotlin/app/absentmotion/editor/SmartBrush.kt:252 |
| addSplitParts | shared/kotlin/app/absentmotion/editor/SplitActions.kt:36 |
| addNull | shared/kotlin/app/absentmotion/editor/StructureActions.kt:99 |
| addModel | shared/kotlin/app/absentmotion/editor/StructureActions.kt:105 |
| addCamera | shared/kotlin/app/absentmotion/editor/StructureActions.kt:117 |
| addLight | shared/kotlin/app/absentmotion/editor/StructureActions.kt:135 |
| addEmptyGroup | shared/kotlin/app/absentmotion/editor/StructureActions.kt:161 |
| groupLayers | shared/kotlin/app/absentmotion/editor/StructureActions.kt:166 |
| groupLayersCentred | shared/kotlin/app/absentmotion/editor/StructureActions.kt:176 |
| toggleClippingMask | shared/kotlin/app/absentmotion/editor/StructureActions.kt:222 |
| toggleIgnoreCamera | shared/kotlin/app/absentmotion/editor/StructureActions.kt:228 |
| setParent | shared/kotlin/app/absentmotion/editor/StructureActions.kt:546 |
| setParentOfChosen | shared/kotlin/app/absentmotion/editor/StructureActions.kt:577 |
| alignSelection | shared/kotlin/app/absentmotion/editor/StructureActions.kt:583 |
| distributeSelection | shared/kotlin/app/absentmotion/editor/StructureActions.kt:616 |
| alignClipTimes | shared/kotlin/app/absentmotion/editor/StructureActions.kt:634 |
| moveClipEdges | shared/kotlin/app/absentmotion/editor/StructureActions.kt:654 |
| endChosenAtPlayhead | shared/kotlin/app/absentmotion/editor/StructureActions.kt:685 |
| styleFontMissing | shared/kotlin/app/absentmotion/editor/StylePaste.kt:380 |
| openStylePaste | shared/kotlin/app/absentmotion/editor/StylePaste.kt:383 |
| pasteStyle | shared/kotlin/app/absentmotion/editor/StylePaste.kt:387 |
| pasteStyleOnChosen | shared/kotlin/app/absentmotion/editor/StylePaste.kt:390 |
| pasteStyleOn | shared/kotlin/app/absentmotion/editor/StylePaste.kt:393 |
| addText | shared/kotlin/app/absentmotion/editor/TextActions.kt:7 |
| startTracking | shared/kotlin/app/absentmotion/editor/TrackActions.kt:24 |
| setTrackPointCount | shared/kotlin/app/absentmotion/editor/TrackActions.kt:34 |
| runTracking | shared/kotlin/app/absentmotion/editor/TrackActions.kt:43 |
| addVideo | shared/kotlin/app/absentmotion/editor/VideoActions.kt:7 |
| retimeVideo | shared/kotlin/app/absentmotion/editor/VideoActions.kt:34 |
| stretchEndToPlayhead | shared/kotlin/app/absentmotion/editor/VideoActions.kt:51 |
| setVideoSpeed | shared/kotlin/app/absentmotion/editor/VideoActions.kt:66 |
| applySpeedCurve | shared/kotlin/app/absentmotion/editor/VideoActions.kt:77 |
| editKeyValue | shared/kotlin/app/absentmotion/editor/VideoActions.kt:93 |
| freezeFrame | shared/kotlin/app/absentmotion/editor/VideoActions.kt:101 |
| turnOnRemap | shared/kotlin/app/absentmotion/editor/VideoActions.kt:107 |
| turnOffRemap | shared/kotlin/app/absentmotion/editor/VideoActions.kt:115 |
| setRemapKeys | shared/kotlin/app/absentmotion/editor/VideoActions.kt:119 |
| reverseRemap | shared/kotlin/app/absentmotion/editor/VideoActions.kt:123 |

## UI files that call edit/editSelected directly
- `shared/kotlin/app/absentmotion/ui/editor/AudioEffectsPanel.kt`: lines 110, 114, 140, 149, 177, 196, 200, 207, 214
- `shared/kotlin/app/absentmotion/ui/editor/CameraUi.kt`: lines 93
- `shared/kotlin/app/absentmotion/ui/editor/DrawingEditor.kt`: lines 455, 457, 492, 719, 722
- `shared/kotlin/app/absentmotion/ui/editor/EditorMenus.kt`: lines 342, 486
- `shared/kotlin/app/absentmotion/ui/editor/EditorScreen.kt`: lines 255
- `shared/kotlin/app/absentmotion/ui/editor/EditorTopBar.kt`: lines 151
- `shared/kotlin/app/absentmotion/ui/editor/HistoryNotes.kt`: lines 98
- `shared/kotlin/app/absentmotion/ui/editor/LayerTools.kt`: lines 274
- `shared/kotlin/app/absentmotion/ui/editor/LoopSheet.kt`: lines 119, 128
- `shared/kotlin/app/absentmotion/ui/editor/MissingMedia.kt`: lines 131
- `shared/kotlin/app/absentmotion/ui/editor/MotionSheets.kt`: lines 230, 297
- `shared/kotlin/app/absentmotion/ui/editor/PresetScreen.kt`: lines 162
- `shared/kotlin/app/absentmotion/ui/editor/Preview.kt`: lines 335, 474, 483, 492, 504, 509, 515, 524, 530, 563, 595, 601, 838
- `shared/kotlin/app/absentmotion/ui/editor/StretchSheet.kt`: lines 109
- `shared/kotlin/app/absentmotion/ui/editor/TextEditor.kt`: lines 97, 165, 204, 208, 219, 253, 328, 373, 374, 379
- `shared/kotlin/app/absentmotion/ui/editor/Timeline.kt`: lines 560, 561, 1545, 1776, 1884, 1905, 1906, 2001
- `shared/kotlin/app/absentmotion/ui/editor/WideEditor.kt`: lines 242
- `shared/kotlin/app/absentmotion/ui/editor/desk/DeskEmbed.kt`: lines 46
- `shared/kotlin/app/absentmotion/ui/editor/desk/DeskProject.kt`: lines 152
- `shared/kotlin/app/absentmotion/ui/editor/effects/AiMarkRow.kt`: lines 60
- `shared/kotlin/app/absentmotion/ui/editor/effects/EffectBrowser.kt`: lines 396, 412, 416
- `shared/kotlin/app/absentmotion/ui/editor/effects/QuickEffectsPalette.kt`: lines 263, 276, 284
- `shared/kotlin/app/absentmotion/ui/editor/panels/BlendingPanel.kt`: lines 130, 165
- `shared/kotlin/app/absentmotion/ui/editor/panels/BoneDynamicsSheet.kt`: lines 97, 106, 110
- `shared/kotlin/app/absentmotion/ui/editor/panels/BorderShadowPanel.kt`: lines 288, 306, 307, 329, 341, 342, 458, 465, 502, 511, 526, 543, 569
- `shared/kotlin/app/absentmotion/ui/editor/panels/CameraPanel.kt`: lines 107, 128, 133, 135, 143, 145, 158, 164, 233, 259
- `shared/kotlin/app/absentmotion/ui/editor/panels/ColorFillPanel.kt`: lines 137, 152, 153, 156, 161, 212, 293
- `shared/kotlin/app/absentmotion/ui/editor/panels/EdgePanel.kt`: lines 51
- `shared/kotlin/app/absentmotion/ui/editor/panels/EditShapePanel.kt`: lines 116, 151, 155
- `shared/kotlin/app/absentmotion/ui/editor/panels/EffectSettings.kt`: lines 122, 138, 273, 469, 799
- `shared/kotlin/app/absentmotion/ui/editor/panels/EffectsPanel.kt`: lines 130, 174, 238, 332, 367, 385, 391, 447, 474, 477, 481, 487
- `shared/kotlin/app/absentmotion/ui/editor/panels/FramePanel.kt`: lines 37, 47
- `shared/kotlin/app/absentmotion/ui/editor/panels/GradientPanel.kt`: lines 50
- `shared/kotlin/app/absentmotion/ui/editor/panels/LightPanel.kt`: lines 52, 69
- `shared/kotlin/app/absentmotion/ui/editor/panels/ModelPanel.kt`: lines 41
- `shared/kotlin/app/absentmotion/ui/editor/panels/ModelPosePanel.kt`: lines 116, 122
- `shared/kotlin/app/absentmotion/ui/editor/panels/ModelTexturesPanel.kt`: lines 115, 146, 148
- `shared/kotlin/app/absentmotion/ui/editor/panels/MoveTransformPanel.kt`: lines 171, 178, 181, 239, 244, 259, 510, 538, 581, 599, 613, 637, 754, 760, 774, 790, 822, 842, 864, 872, 888, 910, 918, 1055, 1073, 1082
- `shared/kotlin/app/absentmotion/ui/editor/panels/PathPins.kt`: lines 84, 99, 139, 193, 205, 224, 233
- `shared/kotlin/app/absentmotion/ui/editor/panels/SpeedPanel.kt`: lines 372
- `shared/kotlin/app/absentmotion/ui/editor/panels/SpriteControllerPanel.kt`: lines 362, 504, 508, 612, 624, 625
- `shared/kotlin/app/absentmotion/ui/editor/panels/Turning.kt`: lines 130, 146
- `shared/kotlin/app/absentmotion/ui/tutorial/TourActions.kt`: lines 153, 163, 187, 208, 226, 235, 243, 250
