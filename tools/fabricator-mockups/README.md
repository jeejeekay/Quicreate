# Circuit Fabricator mockups

- **v1 · Brass Frame** pairs a bright casing rim with riveted sturdy sheet and a four-lamp emerald chase.
- **v2 · Obsidian Logic** puts a glowing chip and exposed green traces on dark armour with brass corners.
- **v3 · Precision Drive** uses polished brass, an andesite bearing and alternating green lamps.
- **v4 · Emerald Dynamo** sets a faceted emerald into the lid and sends twin light pulses out from the centre.

The calm sets have no shaft holes because the Circuit Fabricator runs on FE.

- **v5 · Brass Rim** frames a solid sturdy sheet base with a narrow brass rim.
- **v6 · Obsidian Chip** pairs a plain dark base with brass corners and a square green lamp.
- **v7 · Brass Trim** keeps the base plain and edges the lid in brass.
- **v8 · Sturdy Plate** keeps v7’s brass trim, adds lightly worn Sturdy Casing panels and blinks two emerald lamps. [Block views](preview_block_v8.png) · [Texture sheet](preview_sheet_v8.png) · Regenerate just this set with `--v8-only`.

**Install** by copying all nine files from one variant folder over `src/main/resources/assets/quicreate/textures/block/circuit_fabricator/`. Keep its `front.png`, `lights.png` and `lights.png.mcmeta` together.

[Block views](preview_block.png) show the press raised at idle and mid-stroke with lights frame 0. The shelf is empty to show the fixture. [Texture sheet](preview_sheet.png) shows each face and all four lamp frames at 12×. The checkerboard marks transparency.

To regenerate, run `python tools/fabricator-mockups/gen_variants.py` from the repository root with Pillow installed. Edit the palette, pixel rows or lamp cycles in the script to tweak the designs. It reads the model and animation timing from the project and writes only here.

**In the mod now (2026-12-29):** none of these as they are. `tools/fabricator_art.py` draws the machine (v8's colours, copper corner posts between brass bands) with a place on the sheet for every face, so the variant folders here no longer fit the model.
