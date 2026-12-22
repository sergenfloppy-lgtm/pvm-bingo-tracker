# PvM Bingo Tracker

RuneLite plugin that keeps a 25-tile PvM bingo card for you.

- A side panel shows the card: a tile turns green when you receive a drop that counts for it.
- Tile 2 (Giant Mole) counts your kills from the first kill the plugin sees, up to 100.
- Tile 21 (any boss pet) is completed when the pet message arrives together with boss loot,
  or when a boss pet is added to your collection log.
- Completed tiles can be posted to a Discord webhook, with a screenshot.
- Right-click a tile in the panel to mark it by hand or to reset it.

Progress is stored per RuneScape account.

## Setup

1. Keep the built-in **Loot Tracker** plugin enabled: without it, loot from chests (Barrows, raids, Moons of Peril) is not seen.
2. Paste your Discord webhook URL in the plugin settings (optional).

## Shared standings (free for all)

Every player has their own card. The standings are kept in one Discord message that all clients read and edit.

1. The organiser creates a webhook for the bingo channel and pastes its URL in the plugin settings.
2. The organiser clicks **Create standings message** in the bingo panel. The message appears in the channel
   and its ID is filled in automatically.
3. Every other player pastes the same webhook URL and that message ID in their settings.

The standings refresh every minute and right after a tile is completed. They are ordered by tiles,
then by completed lines (rows, columns, diagonals).

## Rules the plugin cannot check

"No on-task bosses", the Slayer level cap and the Defence rule of the bingo are not checked.
The screenshot in Discord is the proof.
