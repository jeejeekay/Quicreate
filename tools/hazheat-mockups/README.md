# Hazheat space suit mockups

- **v1 · Plated hazmat** pairs a yellow rubber shell with a short netherite breastplate, joint guards and twin tanks.
- **v2 · Sealed netherite** uses split plum armour, yellow compression seals, matching mask cartridges and a recessed tank gauge.
- **v3 · Heat worker** combines ochre canvas, a long heat apron, heavy gauntlets and amber furnace glass.
- **v4 · Rescue rig** pairs a high-visibility hood and yoke with a diagonal lifting harness and a single yellow air cylinder.
- **v5 · Tank harness** uses a closed mask and twin buckled straps to carry two horizontal tanks over a yellow rubber suit.
- **v6 · Pressure belt** pairs amber glass and a single upright tank with a blue gauge set into the waist plate.
- **v7 · Forge mantle** has a closed mask with amber goggles and a yellow seal under a broad plum shoulder plate.
- **v8 · Spine seal** combines pale yellow-green glass, a vertical yellow chest seal and a gauge beside the offset tank.
- **v9 · Blast jacket** pairs a closed mask and dark jacket with a yellow sling, rubber trousers and matching boots.
- **v10 · Flank guards** frames a dark breastplate with yellow sleeves, outer leg panels and twin tanks under a smoky blue visor.

[Compare the icons](preview_items.png) at 10× or [compare the worn suits](preview_worn.png) from the front and back. The fitting preview uses the supplied box pivots for the plain player and the inflated armour. It is an offline rendering.

Round two shows v1, v2 and v5–v10 as [item icons](preview_items_round2.png) and [worn suits](preview_worn_round2.png). The face under each glass visor appears only in the preview.

## Install one set

Use all five files from the chosen version. Paths on the right are relative to `src/main/resources/assets/quicreate/textures/`.

| Mockup | Install as |
| --- | --- |
| `hazheat_space_helmet.png` | `item/hazheat_space_helmet.png` |
| `hazheat_space_suit.png` | `item/hazheat_space_suit.png` |
| `hazheat_space_pants.png` | `item/hazheat_space_pants.png` |
| `hazheat_space_boots.png` | `item/hazheat_space_boots.png` |
| `hazheat_space_suit_worn.png` | `entity/armor/hazheat_space_suit.png` |

## Regenerate

Run `python -B tools/hazheat-mockups/gen_hazheat.py` from the repository root with Python 3.10+ and Pillow 10.1+. The generator reads the current Quicreate PNGs and the original Ad Astra 1.15.21 and Alex's Caves 2.0.2 jars. Pass `--mods PATH` to use another PrismLauncher mods directory. Use `--round2` to generate only v5–v10, the round two previews and this README without reading `src/`. The generator checks the icon silhouettes, including the combined Ad Astra visor and frame plus the small filters. It also checks the closed hoods, glass opacity and layer openings. Only changed files in this mockup folder are written. Use `--check` to compare all outputs in memory without writing.
