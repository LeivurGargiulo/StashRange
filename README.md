# StashRange

![StashRange](docs/thumbnail.png)

**Report issues to:** https://github.com/LeivurGargiulo/StashRange/issues

Terraria-style **quick stack** and **restock** for Fabric (Minecraft 26.3, Java 25).

One keypress sends one packet. The server moves items between your inventory and every nearby container in the same tick — no menus opened, no round trip per chest. Default range is 32 blocks (config, hard cap 64).

- **Quick stack** (`V`): moves items you carry into containers that already hold that item type. Nearest container first.
- **Restock** (`B`): tops up your non-full stacks from nearby containers.
- **Works without the client mod** via `/quickstack` and `/restock`.
- **Alt+click** a slot in your inventory to lock it (red overlay); locked slots are never stacked. Hotbar is never stacked by default.
- Flying-item particles and a pickup sound show where items went (client mod only).

Skipped on purpose: chests with an unopened loot table, locked/blocked containers, spawn-protected areas, furnaces/hoppers/etc. (only the block entity ids in `containerTypes` count).

## Config
- Server: `config/stashrange.json` (`range`, `maxRange`, `cooldownTicks`, `stackHotbar`, `containerTypes`, `blacklist`, `commands`).
- Client: `config/stashrange-client.json` (`lockedSlots`, `animation`).

## Development
- `./gradlew build`
- `./gradlew runServerTest` — headless dedicated server, ~200 chests, checks item conservation, locked slots, loot-table skipping and timing.

Idea inspired by [stack-to-nearby-chests](https://github.com/xiaocihua/stack-to-nearby-chests) (client-only, opens each chest through the GUI). No code is copied from it.
