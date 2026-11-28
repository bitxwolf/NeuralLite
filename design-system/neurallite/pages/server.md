# Server Hub Spec (`pages/server.md`)

Overrides/Specializations of `MASTER.md` for `ServerScreen`:

- **Compact Server Status Card:** Replaces giant pulsing circle with a horizontal `surfaceLevel1` + `borderHairline` card (`emeraldBorder` when running):
  - Leading GPU-pulsing emerald indicator dot (running) or muted dot (stopped).
  - `"Server Running · :$displayPort"` / `"Server Stopped"`, active model mono badge, `"Chat active"` badge when `isChatGenerating`.
  - Right-aligned `Start` (`#FAFAFA`) / `Stop` (`surfaceLevel2` + `borderStrong`) button (`>= 48.dp` height, explicit `"Start"` / `"Stop"` content description/label).
  - Conditional `"Stop Active Inference"` rose button row when `isServerInferring` (or `isInferring`).
- **Endpoints & API Token Cards:** `surfaceLevel1` + `1.dp` `borderHairline`; URLs and token rendered strictly in `FontFamily.Monospace`; `48.dp` touch targets for Copy, Visibility, and Regenerate.
- **Metrics & Request Log:** 2-column `MetricCard`s (`Requests`, `Avg tok/s`), `Request Log` terminal header + `Clear` action + `RequestLogRow` list (`2xx` emerald, `4xx` amber, `5xx` rose).
