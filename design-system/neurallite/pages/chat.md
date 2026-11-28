# Chat Hub Spec (`pages/chat.md`)

Overrides/Specializations of `MASTER.md` for `ChatScreen`:

- **Top Bar Context:** Center active-model selector pill (dropdown sheet listing downloaded models with 1-tap `Load` / `Switch`, `Unload`, and `Browse Models` shortcut) + trailing `Clear` action when chat messages exist.
- **Empty States:**
  - Unloaded (`activeModelId == null`): Compact Obsidian card offering downloaded models ready for 1-tap load, or `"Browse Models"` CTA when none exist on disk.
  - Loaded & empty chat: Active model spec summary (`Quant · Context · Est. Speed` in mono) + 3 starter prompt chips (`48.dp` min height).
- **Conversation List (`LazyColumn`, stable `key = { it.id }`):**
  - **User Bubble:** Right-aligned `surfaceLevel3` (`#22222B`), `1.dp` `borderStrong` (`#383846`), `16.dp` corners, `textPrimary` (`#F4F4F5`).
  - **Assistant Card:** Left-aligned `surfaceLevel1` (`#121216`), `1.dp` `borderHairline` (`#272730`), `16.dp` corners, sans prose + fenced code blocks on `codeSurface` (`#0D0D11`, mono), `48.dp` Copy icon button, subtle GPU-composited emerald streaming dot while `isStreaming`, and mono telemetry footer (`"18.4 tok/s · 64 tok"`).
- **Non-Collision Banners:**
  - `isChatQueued`: Amber non-blocking status banner `"Queued — waiting for active HTTP server request…"`.
  - `chatError`: Dismissible rose error banner.
- **Thumb-Zone Composer:** Pinned above `imePadding()`, `surfaceLevel2` (`#1A1A20`) container with `borderStrong` on focus, multiline input, and `48.dp` primary `#FAFAFA` Send button (or `#F87171` Stop button while `isChatGenerating`).
