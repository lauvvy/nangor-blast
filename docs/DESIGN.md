# DESIGN — Nangor Blast

How the game looks and reads on screen. It covers the terminal view, which is mandatory, and the libGDX window, which is bonus B01. Both draw the same `WorldSnapshot`, so a rule here applies to both unless it names one.

These values are a first proposal by the team lead. Change this file first, then the code.

## Look

Red Mountain is a volcanic mining area: dark rock, with orange, yellow, and red for anything that can hurt the player. Deeper is the only cool color on the map, so the player is always easy to find.

The desktop view presents the arenas as low-poly volcanic quarries.
Beveled slate tiles mark the walkable grid. Broad violet rock blocks show
small mineral chips, while golden crates have raised braces and scatter
fragments when destroyed. Crystal clusters frame the outside
corners, with small glints that rise and shrink at different intervals.
Lava pools show irregular hot seams and bubbles that swell, burst, and
send up sparks. Each pool uses its own timing.
The mine exit has a violet lamp when locked and a green lamp when open.
A fixed perspective camera faces the arena from the front and looks down
over the paths and hazards.

Deeper wears a softly curved hardhat, a wide visor with two lights, fitted coveralls,
and soled boots. His arms and boots swing on alternating steps, and his body leans into each move
and squashes as he plants his feet. He breathes gently while idle. Newly
placed bombs bounce and settle on their tiles. These poses use the GUI
animation clock and the current tile from each world snapshot.

The motion reference is the [official Stumble Guys Steam trailer](https://www.youtube.com/watch?v=pqXx6V7XSiM).
Deeper's model and animations are built in code for Nangor Blast.

### Desktop lobby

The desktop lobby pairs an animated Deeper preview with Start Game,
Customize, Audio, Mode, How to Play, and Exit. Buttons respond with a short
bounce when activated. Start Game opens Red Mountain. Mode switches
between Solo and local Co-op. The wardrobe has separate Skin, Color, Outfit, and
Helmet tabs. Skin selects a solid finish, stripes, or a mosaic pattern.
Color uses a draggable hue strip and saturation/value palette. Enter
applies the six-digit HEX code typed or pasted into the text field. Miner,
Surveyor, and Guard outfits have distinct equipment silhouettes. Drag
the preview sideways to inspect the character from every angle.
Changes apply live and save for the next launch. In local Co-op, each
player can customize and save a separate appearance. Arrow keys or Tab
change focus, Enter activates a control, and Esc or Backspace returns
from the wardrobe.

The menu and character panels have a beveled face and a shaded base.
Deeper stands on a stepped podium with a cyan light around its top rim.
The suit has a capsule silhouette and smooth, curved arms. The black
face plate sits inside a rounded bezel.

The turquoise and coral 3D title uses original artwork generated with
built-in ImageGen. [Nangor Blast wordmark](../src/gui/resources/art/nangor-blast-wordmark.png)

> Create an original 3D arcade game title wordmark. The exact and only words are NANGOR BLAST, stacked with NANGOR above BLAST. Spell N A N G O R and B L A S T exactly. Use chunky 3D display letters with softly beveled edges, clearly visible dimensional colored extrusion down-right, a few individually tilted letters, and a gentle playful bounce in the baseline. Give NANGOR a bright turquoise-mint face and BLAST a warm coral-peach face. Use deep indigo-violet extrusion with soft studio side lighting and small cream highlights. Soft toy-like satin finish, legible letterforms, lively and handmade without looking like inflated balloons. Clean silhouette, compact wide 2:1 composition, fill the image with a small safety margin. Genuine transparent alpha around all lettering. No characters, panels, scenery, extra words, existing logos, or watermark.

### Backdrop artwork

The desktop window has a moonlit volcanic landscape with animated lava
highlights and drifting embers. The backdrop covers the window while
preserving the illustration's aspect ratio. Tall windows frame the volcano
and the waterfalls on its side. Generated with built-in
ImageGen. [Red Mountain backdrop](../src/gui/resources/art/red-mountain-backdrop.png)

> Create a wide landscape background plate for an original stylized 3D arcade game set in the Red Mountain volcanic quarry. Show a moonlit basin seen from above, with chunky, rounded, low-poly basalt cliffs stepping in from the left and right, distant violet peaks, soft purple mist, a few amethyst outcrops at the edges, and warm orange lava streams tracing the outskirts. Keep the center and lower middle broad, dark, and low-contrast for a separate 3D game board. Keep the upper center calm for a HUD. Put the most interesting shapes and lantern-like lava glow in the outer margins and corners, with enough depth and color to make the window feel inhabited. Render clean toy-like bevels, rich indigo and mauve layers, and restrained peach highlights. Landscape framing, approximately 16:10. Background scenery only. No game board, tiles, characters, text, symbols, logos, or UI.

### Desktop HUD

Three filled hearts show starting lives. Losing a life leaves an outline,
and a Heart power-up can add more filled hearts up to five. In Co-op,
P1 and P2 have separate rows.

### Desktop audio

Quarry Lights loops in the lobby, wardrobe, and How to Play. Ember Run
loops during a match and fades to a lower level in the pause and results
menus. The desktop plays short cues for menu selections, footsteps, bomb
placement, kicks, explosions, power-ups, Hades warnings, and lava warnings
and eruptions. A blast plays once when a group of new explosion tiles appears.
Losing a life plays a hit cue, and using up the last life plays a separate
player-down cue in either Solo or Co-op. Game Over and victory each play a
distinct jingle once, including when bomb damage or lava ends the round.

The lobby and pause menu open the same Audio Settings panel. Music and
SFX each have a saved level from 0 to 100. Setting a level to 0 immediately
mutes music or stops sound effects in that category.

The original music and effects are shipped as WAV files in
[`src/gui/resources/audio`](../src/gui/resources/audio). To regenerate
them, run `node tools/render-desktop-audio.mjs` from the repository root.

## Glyphs and colors

The first table is the legend from the specification (F07.2) for what exists on Red Mountain. Do not change the glyphs.

| Thing | Glyph | Color | Notes |
| --- | --- | --- | --- |
| Indestructible Block | `#` | `#5C4A42` | |
| Destructible Block | `D` | `#A9713F` | |
| Reinforced Block | `R` | `#7C7F86` | Not on the Red Mountain layout. Used by the Map Maker. |
| Walkable space | `.` | `#3B2A24` | `EntityKind.FLOOR`, implemented by `FloorTile`. Floor terrain is held in `GameMap`; the CLI also draws it beneath occupants. |
| Player | `P` | `#4FC3F7` | Shown dimmed, `#2A6F8E`, while invulnerable. |
| Player 2 (bonus B04) | `P` | `#FFB74D` | Second player in a two-player game. The HUD shows lives as `3/2`. |
| Normal Enemy | `E` | `#B565D8` | |
| Boss | `B` | `#E53935` | Shown brighter while vulnerable. |
| Exit | `X` | `#6D6D6D` locked, `#66BB6A` open | Open once every enemy and the boss are defeated. |
| Lava Tile, DORMANT | `H` | `#8C2F14` | |
| Explosion | `*` | `#FFD54F` | Shown for 0.5 seconds. |
| Warning | `!` | `#FFEB3B` | Boss attack warning, shown for 1 second. |
| Power-Up Bomb Up | `+` | `#26C6DA` | |
| Power-Up Fire Up | `f` | `#26C6DA` | |
| Power-Up Speed Up | `s` | `#26C6DA` | |
| Power-Up Remote Detonator | `r` | `#26C6DA` | |
| Power-Up Heart | `h` | `#26C6DA` | |

The specification has no glyph for these. The team defines them.

| Thing | Glyph | Color | Notes |
| --- | --- | --- | --- |
| Normal Bomb | `o` | `#ECEFF1` | |
| Pumped Bomb | `O` | `#ECEFF1` | |
| Remote Bomb | `@` | `#ECEFF1` | |
| Lava Tile, WARNING | `!` | `#F2A20C` | Reuses the warning glyph on purpose. The tile is about to hurt. |
| Lava Tile, ERUPTING | `^` | `#FF4B1F` | |

Other colors: background `#1A1210`, text `#F5EDE6`, secondary text `#B8A79C`, error and low timer `#FF5252`.

The terminal uses the nearest color it supports. Every state also has its own glyph or brightness, so the game stays readable when a terminal shows few colors.

The 3D quarry has a dark stone base (`#292640`), a violet stratum
(`#764D8B`), a cyan frame (`#83BCD8`), and slate-blue floor variants
(`#4C6898`, `#5270A0`, `#5677A9`). Lavender walls rise above the grid
and cast soft contact shadows, as do crates and moving entities. Crates use
`#D4843E` with dark straps and brass studs, and the corner crystals use
`#B85BB4` and `#F987BD` with pale pink glints (`#F8BAE8`).
The exit lamps use `#C1A6E5` and `#76E0A0`.
Lava has a dark rim (`#642E48`) with red dormant pools
(`#C74A48`, `#FF9950`, `#FFB65E`), amber warning pools
(`#F28A35`, `#FFD85B`), and bright erupting pools
(`#FF5632`, `#FFE080`).

## Draw priority

Each tile shows one thing. When several are on the same tile, the highest in this list is drawn:

1. Explosion
2. Warning
3. Player
4. Boss
5. Normal Enemy
6. Bomb
7. Power-up
8. Block
9. Exit
10. Lava Tile
11. Floor

## Screen layout

- **HUD** — one line above the map. From left to right: lives, selected bomb type, score, timer. The timer turns to the error color below 30 seconds.
- **Map** — 14 columns by 10 rows, below the HUD.
- **Message line** — one line below the map, for a failed action such as placing a bomb at full capacity. It clears after 2 seconds.
- **Menus** — Main Menu, How to Play, Pause, and Game Over are centered panels. The map behind Pause and Game Over stays visible and dimmed.

## Size and scaling

- **Terminal** — each tile is two characters wide, so tiles look square. The game needs at least 48 columns by 13 rows. A smaller terminal shows a message asking to enlarge it. The screen is redrawn when the terminal is resized.
- **GUI** — each tile spans one world unit on the X/Z plane. The camera adjusts its distance to fit the full arena, including the wall tops and base, inside the available viewport. Scene2D tables reserve a top band for the HUD. The lobby and wardrobe use side-by-side panels in wide windows and stack them in tall windows. Pause, How to Play, and the results use a centered panel on a dimmed stage.
- **GUI text** — FreeType uses Chewy for headings, primary menu actions, wardrobe tabs, and HUD values. Supporting labels use Fredoka Medium. The control table and text inputs use JetBrains Mono. Each font's license is bundled in `src/gui/resources/fonts/`.
- **GUI models** — low-poly geometry uses the color palette above. Player movement interpolates between tile centers over the full step interval with a gentle lift. Enemies ease between adjacent tile centers. An explosion grows into a gold cross and shrinks as its embers rise. A boss warning uses a yellow outline and a rising marker. Dormant lava stays low with pulsing cracks, warning lava turns amber with a marker, and erupting lava adds a raised orange plume. The effects freeze on pause and use the states published by the engine.

## Menus

- Every screen opens with one choice selected. The selected choice is marked with `>` in the terminal and a highlighted background in the GUI.
- Up and down move the selection, confirm chooses it, and back returns to the previous screen. In the terminal, typing a choice's number chooses it at once.
- An input that matches no choice shows an error on the message line and the menu stays open.
- Controls shown in How to Play are read from the key bindings, so they are never out of date.

## Feedback

- Every boss attack and every eruption shows its warning for the full 1 second before it can hurt.
- Only the affected tiles change. The whole screen never flashes.
- Losing a life, collecting a power-up, and a refused action each show a short text on the message line.

## Rules

- **Do** add a glyph and a GUI color in the same change when a new `EntityKind` is added.
- **Do** keep warm colors for danger and cool colors for the player and pickups.
- **Don't** use a color that is not in this file. Add it here first.
- **Don't** change a glyph from the specification's legend.
- **Don't** put a game rule in drawing code.
