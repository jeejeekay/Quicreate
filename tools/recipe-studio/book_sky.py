#!/usr/bin/env python3
"""One-time rebuild of the guide book from zero (2026-12-06): "The Sky", everything before the Moon.

Jake: the old book had too much going on. Start again with chapters by system (sifting, power, electricity...),
each with a page of context and its milestones, and no flavour or recipe pages (hover an item and press R / U).

  - deletes every category, entry, quest, lock, done-mark and reward of the old book (the progress root stays)
  - writes the tab "The Sky" and its chapters through the Book tab's own writer, so the result opens in the studio

Kept for reference. From here on the book is edited in the studio's Book tab.

    py -3 book_sky.py --apply      (needs the old book's entries for the 3D structure pages it reuses)
"""
import json
import shutil
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book as B  # noqa: E402

NS = "quicreate"
A = lambda step: f"{NS}:skyblock/{step}"      # the quest a step gets (step ids are unique across the book)

LANDING = ("Welcome to Quicreate Skyblock.$(br2)This book is your guide and your quest log. Each chapter covers one "
           "system and lists its milestones.$(br2)A milestone ticks itself the moment you have the item. A greyed "
           "chapter says what it needs.")

# 3D structure pages reused from the old book: name -> (old entry, page heading)
STRUCTURES = {
    "cobble": ("sky/cobblestone", "Cobblestone generator"),
    "heater": ("copper_iron/heater", "Heater"),
    "crafters": ("field_guide/electricity", "21 mechanical crafters"),
    "extruder": ("zinc_brass/mechnanical_extruder", "Extruder setup"),
    "generator": ("zinc_brass/generator_coil", "Generator"),
    "wiring": ("zinc_brass/generator_coil", "Wiring"),
    "stirling": ("zinc_brass/stirling_engine", "Heat to rotation"),
    "energiser": ("zinc_brass/energizer", "Energiser line"),
    "motor": ("improvements/motors", "Motor"),
    "reactor": ("improvements/reactor_rod", "A small reactor"),
}

# (step id, heading, item shown, text[, options]). Options: sub=True (sub-milestone), rows=[task rows],
# show=[structure names], goal=True (start the text with the goal line, for amounts above 1).
CHAPTERS = [
    {"id": "getting_started", "name": "Getting Started", "icon": "minecraft:oak_sapling", "after": [],
     "context": "One island, one tree, one chest.$(li)Vein mine a whole tree with the ~ key."
                "$(li)Sneak next to a sapling to grow it faster.$(li)You keep your items when you die."
                "$(li)Hover an item in this book and press R for its recipe or U for its uses.",
     "steps": [
         ("logs", "Logs", "tag:minecraft:logs", "Break the tree and replant its saplings. It is all the wood you have.",
          {"rows": [{"kind": "tag", "tag": "minecraft:logs", "count": 1}]}),
         ("crafting_table", "Crafting Table", "minecraft:crafting_table", "Four planks."),
         ("cobblestone", "Cobblestone", "minecraft:cobblestone",
          "The chest holds one lava bucket. Lava flowing next to water makes cobblestone forever. Don't lose the lava.",
          {"show": ["cobble"]}),
         ("furnace", "Furnace", "minecraft:furnace", "Eight cobblestone. Smelt logs into charcoal."),
         ("andesite_alloy", "Andesite Alloy", "create:andesite_alloy",
          "Four cobblestone make andesite. Andesite and charcoal make the alloy every Create machine starts from."),
     ]},
    {"id": "power", "name": "Power", "icon": "create:water_wheel", "after": ["andesite_alloy"],
     "context": "Create machines run on rotation. A source makes it, shafts and cogwheels carry it, and machines "
                "use it.$(br2)Every source gives some stress and every machine uses some. Ask for more than the "
                "sources give and everything stops.",
     "steps": [
         ("shafts_cogwheels", "Shafts & Cogwheels", "create:shaft,create:cogwheel",
          "Shafts carry rotation. Cogwheels turn corners and change speed. Make one of each.",
          {"rows": [{"kind": "item", "item": "create:shaft", "count": 1},
                    {"kind": "item", "item": "create:cogwheel", "count": 1}]}),
         ("hand_crank", "Hand Crank", "create:hand_crank",
          "Your first rotation: hold right-click to turn it. Enough to try a machine, not to run one."),
         ("water_wheel", "Water Wheel", "create:water_wheel", "Free rotation from flowing water. Slow, but it never stops."),
         ("windmill", "Windmill", "create:windmill_bearing",
          "A windmill bearing with sails on it. Every 8 sails add power, and sails stick to each other without glue."),
     ]},
    {"id": "sifting", "name": "Sifting", "icon": "createsifter:sifter", "after": ["andesite_alloy"],
     "context": "A Millstone grinds cobblestone into gravel, gravel into sand and sand into dust.$(br2)Sift those "
                "with a mesh. Every block and mesh gives different drops, and each mesh is made from the one before "
                "it.$(br2)A sifter under water has its own drops.",
     "steps": [
         ("millstone", "Millstone", "create:millstone", "Cobblestone to gravel, gravel to sand, sand to dust."),
         ("string", "String", "minecraft:string", "Mill saplings. Opens Fishing.", {"sub": True}),
         ("sifter", "Sifter", "createsifter:sifter", "Holds a mesh and sifts the block you feed it. Needs rotation."),
         ("string_mesh", "String Mesh", "createsifter:string_mesh",
          "$(l)Gravel:$() iron and copper nuggets, coal, flint$(br)$(l)Dirt:$() seeds$(br)$(l)Wet dirt:$() saplings, "
          "bamboo"),
         ("iron", "Iron", "minecraft:iron_nugget", "Sift gravel. Nine nuggets make an ingot. Opens Machines.",
          {"sub": True}),
         ("copper", "Copper", "create:copper_nugget", "Sift gravel. Opens Heat.", {"sub": True}),
         ("andesite_mesh", "Andesite Mesh", "createsifter:andesite_mesh",
          "$(l)Sand:$() zinc nuggets$(br)$(l)Gravel:$() more iron and copper$(br)$(l)Wet gravel:$() clay, slime, "
          "rubber"),
         ("zinc", "Zinc", "create:zinc_nugget", "Sift sand. Opens Brass and Electricity.", {"sub": True}),
         ("zinc_mesh", "Zinc Mesh", "createsifter:zinc_mesh",
          "$(l)Sand:$() gold nuggets, quartz$(br)$(l)Dust:$() redstone, gunpowder$(br)$(l)Gravel:$() crushed copper "
          "and iron"),
         ("gold", "Gold", "minecraft:gold_nugget", "Sift sand.", {"sub": True}),
         ("redstone", "Redstone", "minecraft:redstone", "Sift dust.", {"sub": True}),
         ("brass_mesh", "Brass Mesh", "createsifter:brass_mesh",
          "$(l)Gravel:$() thorium$(br)$(l)Sand:$() emeralds, crushed gold$(br)$(l)Dust:$() glowstone, powdered "
          "obsidian"),
         ("thorium", "Thorium", "create_new_age:thorium", "Sift gravel. Opens Nuclear.", {"sub": True}),
     ]},
    {"id": "fishing", "name": "Fishing", "icon": "minecraft:fishing_rod", "after": ["string"],
     "context": "Fishing is the other road to resources. Ore fish shed scales and teeth that count as nuggets, and "
                "cooking one gives its raw ore.$(br2)Casting starts a dive. Tackle on the rod draws new fish, and "
                "any catch can turn up a kelpy ball of loot.",
     "steps": [
         ("fishing_rod", "Fishing Rod", "minecraft:fishing_rod",
          "Plain water needs no tackle: glass eel, fur-bearing trout and mudskipper."),
         ("fish_tank", "Fish Tank", "orefishfarm:fish_tank",
          "Fed fish shed what they are made of. Two fish a block; join blocks into a bigger aquarium."),
         ("squid_spinner", "Squid Spinner", "orefishfarm:squid_spinner",
          "Tackle 1. Draws the obsidmarlin. Tackle clips onto a rod carried next to it and wears a little each cast."),
         ("lava_rod", "Lava Rod", "orefishfarm:lava_rod",
          "Eight obsidian scales around a rod. Casts into lava, where the metal fish live."),
         ("shell_sinker", "Shell Sinker", "orefishfarm:shell_sinker",
          "Tackle 2. Bottom feeders: stonefish and sandshark in water, sturginc in lava."),
         ("puffloater", "Puffloater", "orefishfarm:puffloater", "Tackle 3. Draws the cuprum eel in lava."),
         ("skim_pickle", "Skim Pickle", "orefishfarm:skim_pickle", "Tackle 4. Draws the dorado in lava."),
     ]},
    {"id": "machines", "name": "Machines", "icon": "create:mechanical_press", "after": ["iron"],
     "context": "Machines turn rotation into work.$(br2)A Basin holds what the press or mixer above it works on. "
                "Heat under the basin opens more recipes: see Heat.",
     "steps": [
         ("mechanical_press", "Mechanical Press", "create:mechanical_press",
          "Presses ingots into sheets. Over a basin it compacts. Needs a block of iron."),
         ("basin", "Basin", "create:basin", "Holds items and fluids for the press or mixer above it."),
         ("mechanical_mixer", "Mechanical Mixer", "create:mechanical_mixer",
          "Mixes what is in the basin below. Brass and steel are mixed over heat."),
         ("mechanical_saw", "Mechanical Saw", "create:mechanical_saw", "Cuts logs and stone, and copper sheets into wire."),
     ]},
    {"id": "heat", "name": "Heat", "icon": "create_new_age:heater", "after": ["copper"],
     "context": "Blaze burners are out of reach in this pack. Heat comes from Create: New Age.$(br2)Solar plates "
                "collect heat in daylight, and a Heater under a basin turns it into heated or superheated mixing."
                "$(br2)Solar heat stops at night.",
     "steps": [
         ("solar_heating_plate", "Solar Heating Plate", "create_new_age:basic_solar_heating_plate",
          "Collects heat in daylight."),
         ("heater", "Heater", "create_new_age:heater", "Goes under a basin and heats what is mixed in it.",
          {"show": ["heater"]}),
         ("heat_pipes", "Heat Pipes & Pumps", "create_new_age:heat_pipe",
          "Pipes carry heat from the plates to the heater. Heat Pumps push it along."),
         ("steel", "Steel", "ad_astra:steel_ingot",
          "Iron and charcoal in a superheated mixer. Superheat takes strong solar or nuclear heat. Opens Rocketry."),
     ]},
    {"id": "brass", "name": "Brass", "icon": "create:brass_ingot", "after": ["zinc"],
     "context": "Brass is copper and zinc mixed over heat, so it needs a Mixer and a Heater first.$(br2)It builds "
                "the smarter machines: deployers, mechanical crafters and the extruder.",
     "steps": [
         ("brass_ingot", "Brass", "create:brass_ingot", "Copper and zinc ingots in a heated mixer."),
         ("deployer", "Deployer", "create:deployer",
          "A hand that uses items on blocks and on things passing by. Circuits are built with it."),
         ("precision_mechanism", "Precision Mechanism", "create:precision_mechanism",
          "A deployer works a golden sheet, five rounds. Opens Circuits."),
         ("mechanical_crafter", "Mechanical Crafters", "create:mechanical_crafter",
          "Crafters joined in a grid make the big recipes. The Generator Coil takes 21.", {"show": ["crafters"]}),
         ("mechanical_extruder", "Mechanical Extruder", "create_mechanical_extruder:mechanical_extruder",
          "Makes stone nonstop from lava and water. The block under it picks the stone.", {"show": ["extruder"]}),
         ("crushing_wheels", "Crushing Wheels", "create:crushing_wheel",
          "Crush crimsite, veridium, asurine and ochrum from the extruder into crushed ores."),
     ]},
    {"id": "electricity", "name": "Electricity", "icon": "create_new_age:generator_coil", "after": ["zinc"],
     "context": "A Generator Coil makes power while it spins next to Magnetite, up to 12 blocks a coil.$(br2)"
                "Carbon Brushes on the end of the coil collect the power, and Connectors carry it by wire.",
     "steps": [
         ("generator_coil", "Generator Coil", "create_new_age:generator_coil",
          "A 5x5 recipe on mechanical crafters: copper wire, iron and a zinc block.", {"show": ["generator"]}),
         ("carbon_brushes", "Carbon Brushes", "create_new_age:carbon_brushes",
          "Sit on the end of the coil and take the power out."),
         ("connector", "Connector", "create_new_age:electrical_connector",
          "Wire between connectors carries the power.", {"show": ["wiring"]}),
         ("stirling_engine", "Stirling Engine", "create_new_age:stirling_engine", "Turns spare heat into rotation.",
          {"show": ["stirling"]}),
         ("energizer", "Energizer", "create_new_age:basic_energiser",
          "Charges items passing under it. Overcharged iron and gold go into magnets and circuits.",
          {"show": ["energiser"]}),
         ("motor", "Motor", "create_new_age:basic_motor", "Power in through connectors, rotation out, anywhere.",
          {"show": ["motor"]}),
     ]},
    {"id": "circuits", "name": "Circuits", "icon": "create_new_age:copper_circuit", "after": ["precision_mechanism"],
     "context": "Circuits are built by sequenced assembly: deployers add parts to a base, round after round."
                "$(br2)Each circuit goes into the next one, and into most machines from here on.",
     "steps": [
         ("blank_circuit", "Blank Circuit", "create_new_age:blank_circuit",
          "Overcharged golden sheet, copper wire and plastic. Plastic is card bits and blaze powder, compacted over "
          "heat."),
         ("copper_circuit", "Copper Circuit", "create_new_age:copper_circuit",
          "A blank circuit, overcharged iron wire and quartz, three rounds."),
         ("emerald_circuit", "Emerald Circuit", "quicreate:emerald_circuit",
          "An emerald wafer, electron tubes and copper circuits, three rounds."),
     ]},
    {"id": "nuclear", "name": "Nuclear", "icon": "create_new_age:reactor_rod", "after": ["thorium"],
     "context": "Reactor rods make heat day and night.$(br2)Every side of a rod must touch a reactor part, and heat "
                "vents must carry the heat away or it builds up.",
     "steps": [
         ("reactor_casing", "Reactor Casing", "create_new_age:reactor_casing",
          "Energised bricks with an iron sheet, pressed. The shell of the reactor."),
         ("nuclear_fuel", "Nuclear Fuel", "create_new_age:nuclear_fuel",
          "Crush thorium into radioactive thorium, then press it onto an iron sheet."),
         ("reactor_rod", "Reactor Rod", "create_new_age:reactor_rod",
          "Burns nuclear fuel into heat. A Fuel Acceptor loads it and Heat Vents cool it.", {"show": ["reactor"]}),
     ]},
    {"id": "rocketry", "name": "Rocketry", "icon": "ad_astra:tier_1_rocket", "after": ["steel"],
     "context": "To leave the island you need:$(li)a full space suit with oxygen$(li)a rocket on a launch pad"
                "$(li)fuel, and fuel for the trip home$(br2)An Oxygen Loader fills suits and tanks from water.",
     "steps": [
         ("nasa_workbench", "NASA Workbench", "ad_astra:nasa_workbench", "Where the rocket is put together."),
         ("space_suit", "Space Suit", "ad_astra:space_suit",
          "Holds the oxygen you breathe. Wear the helmet, pants and boots with it."),
         ("rocket_fuel", "Rocket Fuel", "ad_astra:fuel_bucket",
          "Oil is rubber balls in a superheated mixer. A Fuel Refinery turns oil into fuel.",
          {"rows": [{"kind": "item", "item": "ad_astra:fuel_bucket", "count": 3}], "goal": True}),
         ("rocket", "Rocket", "ad_astra:tier_1_rocket",
          "Built on the NASA Workbench: nose cone, fins, steel tanks and a steel engine."),
         ("launch_pad", "Launch Pad", "ad_astra:launch_pad",
          "Stand the rocket on it, fuel it and climb in. Next stop: the Moon."),
     ]},
]


def structures(res):
    out = {}
    for key, (entry, name) in STRUCTURES.items():
        f = res / B.A_BOOK / "entries" / (entry + ".json")
        page = None
        if f.exists():
            page = next((p for p in B.read_json(f).get("pages", [])
                         if B.ptype(p) == "patchouli:multiblock" and p.get("name") == name), None)
        if page is None:   # after a regroup the page may sit in another entry: look everywhere
            for g in (res / B.A_BOOK / "entries").glob("*/*.json"):
                page = next((p for p in B.read_json(g).get("pages", [])
                             if B.ptype(p) == "patchouli:multiblock" and p.get("name") == name), None)
                if page:
                    break
        if page:
            out[key] = {k: v for k, v in page.items() if k not in ("anchor", "role", "advancement")}
    return out


def build(bk, index, log=print):
    res = bk.res
    shown = structures(res)
    missing = [k for k in STRUCTURES if k not in shown]
    # ---- everything of the old book goes
    for sub in ("categories", "entries", "templates"):
        shutil.rmtree(res / B.A_BOOK / sub, ignore_errors=True)
    for sub in ("side", "book_lock", "book_done"):
        shutil.rmtree(res / B.D_ADV / sub, ignore_errors=True)
    for f in (res / B.D_ADV / "skyblock").glob("*.json"):
        if f.stem != "root":
            f.unlink()
    shutil.rmtree(res / B.D_FN / "rewards", ignore_errors=True)
    # ---- book + tab
    bj = res / B.D_BOOK / "book.json"
    book = B.read_json(bj)
    book["landing_text"] = LANDING
    B.write_json(bj, book)
    (res / B.A_BOOK / "categories").mkdir(parents=True, exist_ok=True)
    B.write_json(res / B.A_BOOK / "categories" / "sky.json",
                 {"name": "The Sky", "description": "The island, from one tree to a rocket.",
                  "icon": "minecraft:oak_sapling", "sortnum": 0})
    names = getattr(index, "items", None) or {}
    item_name = lambda k: (names.get(k) or {}).get("n") or k.split(":")[-1].replace("_", " ").title()
    for n, ch in enumerate(CHAPTERS):
        tasks, steps = {}, []
        for row in ch["steps"]:
            sid, title, item, text = row[:4]
            opt = row[4] if len(row) > 4 else {}
            rows = opt.get("rows") or [{"kind": "item", "item": item, "count": 1}]
            if opt.get("goal"):
                goal = " ".join(f"$(l){r['count']}$() $(item){item_name(r['item'])}$()" for r in rows)
                text = f"$(l)Goal:$() {goal}$(br2){text}"
            pages = [{"type": B.STEP_PAGE, "title": title, "item": item, "text": text}]
            pages += [dict(shown[k]) for k in opt.get("show", []) if k in shown]
            adv = A(sid)
            tasks[adv] = {"adv": adv, "rows": rows, "mode": "all", "toast": True, "desc": "", "reward": None}
            steps.append({"id": sid, "pages": pages, "task": adv, "role": "sub" if opt.get("sub") else None})
        sec = {"id": f"sky/{ch['id']}", "tab": "sky", "name": ch["name"], "icon": ch["icon"], "sortnum": n,
               "vis": "locked" if ch["after"] else "open",
               "after": {"mode": "all", "advs": [A(a) for a in ch["after"]], "custom": None},
               "done": "all", "priority": False, "color": "",
               "intro": [{"type": "patchouli:text", "title": ch["name"], "text": ch["context"]}],
               "steps": steps, "outro": [], "extra": {}}
        bk.write_section(sec, tasks)
    bk.sync_extras()
    return {"chapters": len(CHAPTERS), "milestones": sum(len(c["steps"]) for c in CHAPTERS),
            "structures": sorted(shown), "structures_missing": missing}


def main():
    import studio
    cfg = studio.load_config()
    index = studio.Index(cfg)
    index.build()
    bk = B.Book(index, HERE / ".studio-cache")
    if "--apply" not in sys.argv:
        print(__doc__)
        return
    with bk.lock:
        bk.snapshot("before the rebuild from zero")
        print(json.dumps(build(bk, index), indent=1))


if __name__ == "__main__":
    main()
