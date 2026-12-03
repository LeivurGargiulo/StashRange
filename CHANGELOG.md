# Changelog

## 0.2.0
- Inventory icon buttons (Quick stack, Restock, Panel) with tooltips, following the window.
- New panel (`K`): actions, clickable lock grid, server limits. The server sends its range, cap, cooldown and hotbar rule on join (new `StashInfo` packet; vanilla clients are unaffected).
- Options screen rebuilt on a responsive layout, with a new pickup-sound toggle. Texts in English and Spanish.
- Unit tests for the layout and lock-grid logic.

## 0.1.0
- Server-authoritative quick stack and restock, /quickstack and /restock, keybinds, Alt+click slot lock, flying-item effect.
