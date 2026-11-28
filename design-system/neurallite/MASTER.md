# Design System Master File — NeuralLite

> **Authoritative Single Source of Truth:** All Compose tokens in `NeuralliteTheme.kt` and all screens (`chat.md`, `models.md`, `server.md`, `drawer_hardware.md`, `drawer_config.md`) derive strictly from this document.

**Project:** NeuralLite (Android Jetpack Compose)
**Theme Direction:** Minimal Obsidian Monochrome + Soft Emerald
**Architecture:** 3 Bottom Hubs (`Chat`, `Models`, `Server`) + Segmented 2-Tab Slide-Over Drawer (`Hardware | Config`)

---

## Color Tokens

| Token Role | Hex | Contrast / Usage |
|---|---|---|
| `canvas` (`background`) | `#09090B` | Matte Obsidian root scaffold & system bars |
| `surfaceLevel1` (`surface`) | `#121216` | Top bar, bottom bar, section cards, assistant cards |
| `surfaceLevel2` (`surfaceVariant`) | `#1A1A20` | Metric sub-tiles, filter chips, inactive pills, composer track |
| `surfaceLevel3` | `#22222B` | User chat bubbles, focused fields, active switcher pills |
| `codeSurface` | `#0D0D11` | Inline / fenced code blocks in assistant replies |
| `borderHairline` (`outlineVariant`) | `#272730` | `1.dp` structural borders separating cards from `#09090B` |
| `borderStrong` (`outline`) | `#383846` | User chat bubble border, focused inputs, outline CTAs |
| `textPrimary` (`onBackground` / `onSurface`) | `#F4F4F5` | Primary copy (`~18:1` on `#09090B`) |
| `textSecondary` (`onSurfaceVariant`) | `#A1A1AA` | Descriptions, labels (`~7.5:1` on `#09090B`) |
| `textMuted` | `#8E8E98` | Timestamps, telemetry captions (`>= 5.3:1` on `#121216`) |
| `primary` / `onPrimary` | `#FAFAFA` / `#09090B` | Crisp monochrome primary CTAs (Send, Download, Load, Start) |
| `emeraldStatus` / `emeraldContainer` / `emeraldBorder` | `#34D399` / `#0E291F` / `#1B4D38` | Active running dots, `Active` / `Best Match` pills, `2xx` HTTP status |
| `amberWarning` / `amberContainer` / `amberBorder` | `#FBBF24` / `#2B210B` / `#4D3B12` | `Low RAM` badge, reload/restart advisories, queued banner, `4xx` HTTP status |
| `roseError` / `roseContainer` / `roseBorder` | `#F87171` / `#2C1215` / `#522126` | Errors, Stop, Delete, Clear All Models, `5xx` HTTP status |

## Typography Separation

- **UI & Prose (`FontFamily.SansSerif`):** Screen titles, card headers, labels, chat prose.
- **Telemetry & Code (`FontFamily.Monospace`):** `tok/s`, token counts, quantization (`Q8_0`), ports/URLs, API token, `Request Log`, `ABI` / `API Level`, fenced code blocks (`monoLarge`, `monoMedium`, `monoSmall`, `monoLabel`).

## Spacing, Radii & Borders

- **Spacing:** `4.dp` (`xs`), `8.dp` (`sm`), `12.dp` (`md`), `16.dp` (`lg`), `20.dp` (`xl`), `24.dp` (`xxl`)
- **Radii:** `4.dp` (`xs`), `8.dp` (`sm`), `12.dp` (`md`), `16.dp` (`lg`), `20.dp` (`pill`)
- **Border Width:** `1.dp` (`borderHairline` default, `borderStrong` focus/user bubble, semantic borders on status banners/cards)

## Motion & Accessibility

- **GPU-Composited Motion Only:** Animate `alpha`/`scale`/`translation` via `graphicsLayer`; never animate layout bounds during active streaming.
- **Timing:** `150ms–200ms` micro-interactions; `25ms` frame-window token batching on Chat stream updates.
- **Touch Targets:** Minimum `48.dp x 48.dp` interactive bounds on all icon buttons, pills, chips, and actions.
- **Vector-Only & No Color-Only Status:** Material vector icons only; zero animal mascots, zero emojis, zero giant pulsing circles; always pair semantic color with explicit icon or text label.
- **Safe Insets:** Edge-to-edge system bars (`#09090B`), `imePadding()` + `navigationBarsPadding()` clearance.
