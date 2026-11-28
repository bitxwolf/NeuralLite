# Models Hub Spec (`pages/models.md`)

Overrides/Specializations of `MASTER.md` for `ModelsScreen`:

- **Storage Summary Card:** `surfaceLevel1` + `1.dp` `borderHairline`, mono storage readouts (`used / free`), `#FAFAFA` progress bar on `surfaceLevel3` track.
- **Filter Chips:** `All`, `Downloaded`, `Compatible` (`>= 48.dp` touch target), `#FAFAFA` active / `surfaceLevel2` inactive with `borderHairline`. Clean empty state if filtered subset is empty.
- **Hardware Scan Prompt:** Shown when `hardwareProfile == null`; clickable card that opens the Slide-Over Drawer directly to the `Hardware` tab.
- **ModelCard:**
  - `surfaceLevel1` (`#121216`) with `1.dp` `borderHairline` (or `emeraldBorder` when `ModelState.Loaded`).
  - Header: Display name (`SansSerif` bold), parameter size (`mono`), `Active` or `Best Match` `StatusPill`.
  - Badges: Quantization mono chip (`Q8_0`), non-blocking amber `Low RAM` `StatusPill`.
  - Metadata: `Size`, `Speed`, `Context` in monospace + muted `surfaceLevel2` tag chips.
  - State Actions (`AnimatedContent`, `>= 48.dp` targets): `#FAFAFA` primary `Download` / `Load Model`, `Cancel` + progress bar when `Downloading`, `Active` + `Unload` + `Delete` when `Loaded`, `Retry` + `Delete` on `Error`.
