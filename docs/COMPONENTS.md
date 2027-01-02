# Component library (`:design`)

The only module that may use Material3. The app has no Material3 dependency, and `tools/ci/check_ui.py` fails the build on any
raw use in `app/src/main` (allow-list: `tools/ci/ui_allow.txt`, `path: reason`). Gallery: Settings, About, hold "Version".
Tokens: `SaltyTheme(dark)`, `Space`, `Salty.colors`, `TextKind`, `Tone`.

| Component | Parameters | Example |
| --- | --- | --- |
| `SaltySheet` (standard sheet) | title, tag, onDismiss, content | `SaltySheet("Grid", "sheet_GRID", { open = false }) { ... }` |
| `SaltyDialog` | title, tag, confirm, onConfirm, onDismiss, content | `SaltyDialog("Rename", "renameDialog", "Rename", ::ok, ::close) { ... }` |
| `SaltyMenu` / `MenuEntry` | expanded, onDismiss, entries, tag | `SaltyMenu(open, { open = false }, listOf(MenuEntry("Loop", "menu_loop") { }), "play_menu")` |
| `SaltyButton` | label, onClick, modifier, kind (FILLED, TONAL, OUTLINED, TEXT), enabled | `SaltyButton("Create", ::create)` |
| `IconAction` | icon, description, onClick, enabled, active, activeColor | `IconAction(R.drawable.ic_grid, "Show grid", ::toggle, active = on)` |
| `HoldIconAction` | icon, description, onClick, onHold, tint | marker button |
| `RepeatIconAction` | icon, description, onStep | `RepeatIconAction(R.drawable.ic_skip_next, "Next frame", { step(1) })` |
| `PlayButton` | icon, description, onClick, onHold (animated icon changes) | play / pause / loop states |
| `PrimaryIconAction` | icon, description, onClick | main round action |
| `SaltyFab` | label, icon, onClick | `SaltyFab("New project", R.drawable.ic_add, ::create)` |
| `Choices` | labels, selected, onSelect | `Choices(listOf("Dark", "Light"), 0) { }` |
| `SwitchRow` | label, checked, onChange, tag | `SwitchRow("Show grid", on, ::set, "grid_switch")` |
| `Stepper` | label, value, range, onChange, tag | `Stepper("Cells", 8, 2..64, ::set, "grid_cells")` |
| `GradientSlider`, `SaltyDropdown`, `AspectTiles` | see Sheets.kt | colour sliders, sheet lists, shape tiles |
| `SaltySlider` | value, onChange, modifier, range, onDone | `SaltySlider(v, { v = it })` |
| `SaltyTextField` | value, onChange, label, number | `SaltyTextField(name, { name = it }, "Name")` |
| `ColorPicker`, `Swatch` | argb, onChange, withAlpha | `ColorPicker(color, { color = it })` |
| `SaltyScreen` (top bar, toast) | tag, title, onBack, backIcon, actions, fab, toast, content | every screen |
| `SectionHeader`, `ListRow`, `ItemCard`, `EmptyState`, `ErrorCard` | see source | `ListRow("About", onClick = ::about)` |
| `ProgressBar`, `Loader` | progress | `ProgressBar(0.4f)` |
| `BarSurface`, `ToolButton` | content / icon, label, onClick | bottom tool bar |
| `SaltyText`, `HoldText`, `DebugLabel`, `SaltyIcon` | text, kind, tone | `SaltyText("Hi", kind = TextKind.TITLE)` |
