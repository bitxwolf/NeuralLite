# Drawer Hardware Tab Spec (`pages/drawer_hardware.md`)

Overrides/Specializations of `MASTER.md` for Drawer `HardwarePanel`:

- **Drawer Shell:** `ModalNavigationDrawer` sheet (`fillMaxWidth(0.86f)`, `widthIn(max = 360.dp)`), `canvas` (`#09090B`) / `surfaceLevel1` (`#121216`) with `1.dp` right `borderHairline`. Top segmented `[Hardware | Config]` toggle + `48.dp` Close button.
- **Scan Control:** Compact primary/outline `"Run Hardware Scan"` (`"Scanning…"` disabled state) — no giant pulsing circle.
- **Tier & Telemetry:** `TIER 1–4` `StatusPill`, `2x2` short-metric `MetricCard` grid (`Total RAM`, `CPU Cores`, `Available RAM`, `Free Storage`), full-width `GPU` `MetricCard` (up to 4 lines so long renderer strings never truncate awkwardly), `Model Capability Range` bar (`#34D399` emerald fill on `surfaceLevel3` track), and `Device Specs` card (`ABI`, `API Level` in mono).
