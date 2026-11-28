# Drawer Config Tab Spec (`pages/drawer_config.md`)

Overrides/Specializations of `MASTER.md` for Drawer `ConfigPanel`:

- **Gesture Safety:** Disable drawer swipe-to-close while `Config` tab is active (`gesturesEnabled = !drawerState.isOpen || activeDrawerTab == DrawerTab.HARDWARE`) so horizontal drags on `Temperature` `Slider` never accidentally close the drawer.
- **Sections (`surfaceLevel1` + `1.dp` `borderHairline` cards, `imePadding()`):**
  - `Inference`: `Context Window`, `CPU Threads`, `Temperature` slider (`onValueChangeFinished`), `Max Tokens`, amber reload advisory.
  - `Server`: `Port` `OutlinedTextField` (`1024–65535` inline validation `"Port must be 1024–65535"`), `CORS Headers`, `mDNS / Bonjour`, `Wake Lock`, amber restart advisory.
  - `App Info`: `Version`, `Package`, `Model Path` (mono values).
  - `Danger Zone`: `roseContainer` + `roseBorder` card with `"Clear All Models"` button + confirmation dialog.
