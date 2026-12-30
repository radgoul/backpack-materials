# Backpack Materials

A Minecraft mod (NeoForge 1.21.1). Forgematica's material list doesn't see what is in your Sophisticated Backpacks. This counts it too, and shows how much of each item is in a backpack.

Only you need it, not the server.

**Status:** it builds against the exact versions below, but has not been checked much in the game yet.

## Play it with Miladycraft

This was made for [Miladycraft](https://github.com/remiliacorporation/miladycraft), Remilia's Minecraft pack, and matches the versions in pack 1.6.72 (checked 30 December 2026).

1. Install Miladycraft the way [its page](https://github.com/remiliacorporation/miladycraft#install) says, and start it once.
2. Close the game. Miladycraft has the backpacks but not Forgematica, so first add [Forgematica 0.4.2](https://modrinth.com/mod/forgematica/versions) and [MaFgLib 0.4.3](https://modrinth.com/mod/mafglib/versions). Put [`bpmaterials-1.1.0.jar`](dist/bpmaterials-1.1.0.jar) in the `mods` folder of your Miladycraft instance.
3. Start Miladycraft and play.

It is an extra that isn't part of the official pack. If an update of the pack removes it, put it back. If the game doesn't start after a big update, take it out again: it may need a new version.

Playing another pack? You need Forgematica 0.4.2, MaFgLib 0.4.3 and Sophisticated Backpacks 3.26.14.

## Details

### What it does
The Forgematica material list "Available" column also counts items inside the Sophisticated Backpacks you carry:
- backpacks directly in your inventory (main, armor, offhand) and in Curios slots
- only the outer backpack's own items; a backpack inside a backpack counts as one item, its contents aren't opened
- placed backpacks are never counted
- stacks above 64 (stack upgrades) are read with Sophisticated Core's oversized-stack codec, so full counts

On each row, after the Available number:
- `(N in bp)`: how much of that number is in backpacks
- `+?`: at least one carried backpack's contents aren't known yet (or it's a linked-storage backpack, which isn't supported), so the real total may be higher
- `*`: some backpack data may be out of date

At the top right of the material list screen, a status line says how many backpacks were counted, how many are still unknown,
how many may be out of date, and whether any hold other backpacks ("nested contents aren't counted").

### How it gets backpack contents
The client doesn't know what's in a backpack until the server sends it. This mod sends the same request Sophisticated
Backpacks' own shift tooltip sends (`RequestBackpackInventoryContentsPayload`) and reads the server's reply
(`BackpackContentsPayload`). It keeps its own copy of the reply and never changes Sophisticated Backpacks' client storage or any item.

Limits on requests:
- only while Forgematica recounts (material list screen open/refreshing, or the HUD, which recounts every 2 s)
- per backpack at most once every `refreshSeconds` (default 15), or every 2 s right after you closed a backpack screen
- at most 4 requests a second in total
- nothing is sent if the server doesn't have Sophisticated Backpacks' channel

A backpack with no reply yet is "unknown" (`+?`), never treated as empty. Data older than 2x `refreshSeconds`, or from before
you last closed a backpack screen, is marked `*` until a new reply arrives.

### HUD changes (1.1.0)
- `hideMaterialListChunkLines` (default on): hides the "Material List, remaining chunks (N)" info HUD lines.
  Only the material list's counting tasks are hidden; blocks in those unloaded chunks are still missing from the list until you go near them.
- `hudShowAll` (default on): the material list HUD shows every missing item instead of Forgematica's `materialListHudMaxLines`,
  and shrinks the text (never bigger than `materialListHudScale`) so the whole list fits the screen height.
- `hudMinScale` (default 0.4): smallest it shrinks to; if the list still doesn't fit, the remaining lines are cut.

Config: `config/bpmaterials-client.toml` (`enabled`, `refreshSeconds`, `hideMaterialListChunkLines`, `hudShowAll`, `hudMinScale`).

### Joining servers
`@Mod(dist = CLIENT)`, all mixins in the `client` list, no network channels, registry entries or blocks of its own.
The server doesn't need it and doesn't check for it.

### Versions it was built and checked against
Minecraft 1.21.1, NeoForge 21.1.264, FML 4.0.45, Mixin 0.8.7, Java 21 (class version 65),
Forgematica 0.4.2 (MaFgLib 0.4.3), Sophisticated Backpacks 3.26.14.2222, Sophisticated Core 1.5.17.2426, Curios 9.5.1 (optional).
Requires Forgematica `[0.4.2,0.5)`, Sophisticated Backpacks `[3.26.14,3.27)`, Sophisticated Core `[1.5.17,1.6)`. A newer version
outside those ranges stops the game from starting with a clear message; check the mixin targets again before widening them.

### Hooks (mixins)
- `MaterialListUtils.getInventoryItemCounts(Container)` RETURN: adds backpack contents when the container is the local player's inventory.
- `BackpackContentsPayload.handlePayload` HEAD: records replies (read only).
- `WidgetMaterialListEntry.render` TAIL: draws the `(N in bp)` text.
- Accessors: `WidgetMaterialListEntry.entry`, `header1`, `getColumnPosX`; `WidgetBase.y`.

### Not counted
- shulker boxes / bundles inside a backpack count as one item (their contents aren't opened)
- linked-storage backpacks
- backpacks in containers, placed backpacks, ender chest

### Build it yourself
Java 21 and a Prism Launcher instance with these mods. Set the instance name at the top of `build.ps1`, then run `powershell -ExecutionPolicy Bypass -File build.ps1`.

Licence: MIT. Not made by or connected to Forgematica, Sophisticated Backpacks or Remilia.

```
⠀  ⠀⣠⠶⠾⠟⠃⠀⠀⠀⠀⠀⠀⠈⠙⠳⣆
    ⣤ ⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀ ⢠ ⣶⣶
⠘⠁ ⢶⢾⣯⣍⡁⠀⠀⠀⠀  ⢰ ⣨⣿⢸⠄
⣠⢾ ⣾⣿⣿⣷⠀⠀⠀⠀     ⢠ ⣿⡿⡎
⠃⢹ ⢿⣿⡟⣹⠀⠀⠀     ⠀⠘ ⣉⣑⠁
  ⠀⠙ ⣤⠔⠋
```
