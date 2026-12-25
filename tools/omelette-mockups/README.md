# Quicreate omelette mockups

[Compare all three stages at 10× and each whole omelette at 2×](preview.png).

- **v1** pairs thin pink crab shreds with folded cheese slices edged in gold.
- **v2** pairs plump crab knuckles with chunky cheese curds and toasted corners.
- **v3** scatters small lilac-tipped crab flakes and fine cheese crumbs across the egg.
- **v4** groups two pieces of split claw or two cheese wedges in the middle, leaving a few smaller pieces around them.

Run `python tools/omelette-mockups/gen_omelettes.py` with Pillow installed to rebuild the PNGs. The script reads the three jars from the Quicreate SortaSkyblock instance by default. Use `--mods "path/to/mods"` for another location.

Each pair of 16×16 grids in `LAYERS` puts crab on the left and cheese on the right. A dot preserves the original pixel. Each grid stays fixed across all three Neopian plain omelettes. The script leaves the rim and newly cut edges bare. The crab shades come from Cataclysm. The cheese uses Ad Astra’s palette with the yellow highlight lightened to cream for contrast.
