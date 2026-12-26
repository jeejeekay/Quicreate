# Making another boss

Most of a new boss is its moves. Everything round them is shared.

## The short way
1. **A body.** Pick one and give it a build (sizes and weights): `Gait` (four legs; `Beast` hangs the pieces on it), `Strider` (any number of legs, plus arms) (fliers and crawlers are in `bag/shared_0.18.0`). For something odd, write a small simulation like `TurtleBody` or `MoleBody` (a trunk standing in the ground that pulls itself along by its hands). Plain maths only: it runs on both sides, and outside the game.
2. **A pose for each move**, in `<Name>Body.pose(...)`: it only fills the body's *cues* (how high, where the head or a hand should be). The body gets there in its own time.
3. **A model of loose pieces** in `tools/bestiary.py`: each built round its own joint, length along -z, back toward -y. Then `python3 tools/make_models.py`.
4. **The boss**, a class that extends `Quarry`. Each move is a `LairMove` field; making one is enough for it to be known.
5. **Its arena**, a class that extends `Arena`: one function that says which block belongs at x, y, z. The same function serves the command, the tests and the world.
6. **One line in `BESTIARY`** in `tools/make_data.py`: names, trophy, drops, biome, where it generates, advancement. Then `python3 tools/make_data.py` and `tools/make_art.py`.
7. **Tests** with `Fight` (builds, every move ends, it can be killed, it goes home) and **pictures** with `Stage`.

`earth/Wreckhermit` is a good one to copy. Something that walks on walls: `body/Cling`, as `venus/Toxolotl` uses it.

```java
private final LairMove<MyBoss> slam = new LairMove<>(this, "slam", 20, 6, 16, 12) {      // windup, active, recover, rest
    @Override public void windup(int t) {
        boss.turnTo(prey(), 6);
        if (t == 0) warn(boss.position(), 3, 22);                                        // full grown as the blow lands
    }
    @Override public void active(int t) {
        if (t != 2) return;
        hit(near(boss.position(), 3, -1), 10, 1, 0.4);
        boss.quake(boss.position(), 9, 5);
    }
};
```

| Class | What it is |
|---|---|
| `PhasedBoss` | Moves, acts, boss bar, telling the clients, dying |
| `LairBoss` | Asleep at home until someone comes; running, prowling, flying; putting the room back (`mess`) |
| `Quarry` | Picks moves by weight (`may`, `pick`), takes blows through one method (`suffers`), clears up after itself |
| `Paired` | Two bodies, one life |
| `Act` | A third of the fight: until which share of health, what to choose from, what it does in between, how it opens |
| `BossPart` | A box on it; `struck()` says which one was hit |

## What it can use
| | |
|---|---|
| `Shot` | anything thrown: `.waits .homes .bounces .pierces .lands(...)`; `Shot.lob` aims an arc |
| `warn`, `lane`, `fan` | the red teeth for a spot, a strip for something that comes along a line, a slice for something that sweeps. Never a row of marks. **Every blow has one**, 12 ticks or more before it lands, and **only once the aim is fixed**: turn first, then warn, then do not turn |
| `Shot.froth`, `spreads`, `brief` | floor that is something else for a while (ice, acid), and then itself again |
| `Field` | on the ground: `ring` (jump it), `pool` (don't stand in it), `column`; `.of(FIRE)` and so on says what it looks like |
| `Mote` | a square of light in any colour: the particle to use when none of Minecraft's fits |
| `Pack` | another mod's effect or particle, or one of Minecraft's where that mod is missing |
| `Ray` | a line that burns: a rope of light, a jet (`wet()`) or one smooth beam (`plain()`). Nothing of it shows before it burns, so put a red mark on the floor |
| `Enters` | how all of these get into the world: at the end of the tick, once they are completely described. Never add an effect with `addFreshEntity` |
| `Field.ripple` | the floor itself runs out in a wave: real blocks lifted. Jump it |
| `Pieces.lifts`, pieces called `"#"` | real blocks of whatever ground is there, drawn as part of the creature |
| `tugs(...)` | pulls players without fighting their own steps: call it on both sides, in `tick()` |
| `Prop` | a solid thing of its own in the room: struck (`broken`), used (`touched`), sprung off |
| `Critter` | small fry; `.turned()` ones are on your side |
| `GroundSpike` | things coming up out of the ground |

## The pattern of a fight
1. **Teach** one idea that is only this boss's: a crown you must bounce to, light you can turn round, two halves that must go down together.
2. **Turn it round**: the same idea, a new rule.
3. **Take something away.**

- One idea per boss. If two bosses would be beaten the same way, change one.
- **One opening, and the player makes it happen**: a shield in the right place, a lure into something hard. Not every missed blow: a boss that keeps falling over is no threat.
- **It never lets itself be farmed**: `makesRoom()` returns a quick move that shoves and does no harm (`shove(reach, cone, up)`; to a spot of your own, `hurls(who, to, up)`). It comes by itself when it is crowded, or when somebody keeps to its flank, even in the middle of a recovery.
- **A throw has a place it is meant for.** `shove` always sends people to `landing(who)`: some eleven blocks in front of the boss (`likes()`), on open floor, never into a wall. `sends(who, spot, up)` does it for any other spot, whatever the planet pulls. `punishes()` is what it does to them there.
- **A move is only picked where it makes sense**: end it with `.suits(least, most, from, to)` (how far off, and how many degrees round from straight ahead; it reckons with where they are going).
- **One thing leads to the next.** Recoveries are short (`BossMove` cuts them, but not for the ids in `WHOLE`), rests hardly there, and what somebody is thrown, dragged or driven into is the next move.
- **While one part of it lies there to be hit, the rest goes on.** Nothing it does by itself may be a better opening than the stun.
- **Half of what it aims is for where they will be**: `ahead(ticks)`. Not `getDeltaMovement()`, which is nothing for players on the server.
- **What turns blows aside is smaller than it looks**: test with `meets(source, spot, radius)`, not with the whole box.
- A guard is anything `guards(e, from)` says it is, so other mods' blocking swords count.
- Wind up for 12 ticks or more, with a sound and a pose of its own. Show where it will land before it does.
- Every act opens with something not seen before, and the second one opens at **four fifths** of its health, the third at **half**.
- **Never:** heal the boss, blind the player, or push and pull them about for long. One jolt is fine.
- Few shots, large ones, far apart. One that waits in the air grows there (`.waits(20)`), so give it time to be seen.
- It backs off when someone is in its face: `prowl` does that by itself, `back` and `givesGround` do it by hand.
- No safe spot at the edge: aim with `inside(at, 1)`, not 3.
- When it is helpless, `dizzy()` says where the stars go. Let it last `STUN` ticks (six seconds) and end it on `comesRound()` (a tenth of its health).
- `glances(source, at)` for a blow that does nothing. Keep it for shots (`shot(source)`); steel always counts, unless the armour is the fight.
- No text on the screen: no hints, no chat, no tooltips.

## Looks
- 60 to 110 boxes: big shapes first, then joints, rims, teeth and plates. Two or three turned boxes do more than ten straight ones.
- Every material has marks of its own (scales, locks of hair, plates with rivets), on broad light and shadow. No speckle, and not flat either: see `paint_face` in `tools/modelkit.py`.
- Effects are particles. Nothing is drawn by hand but the red teeth and the stars.
- Arenas use blocks the pack already has: `other("alexscaves:galena", Blocks.TUFF)`. A new block only if it does something.

## Weight (a rule for every boss)
Nothing swivels round on the spot.

- Turn with `turnTo(point, topSpeed)` every tick, never by setting the yaw. It gathers speed, brakes before the mark and follows through. `turnWeight()` is how many ticks it takes to get going: 4 for a newt, 7 for a crab in a ship.
- Feet that are down stay down; the body goes on without them until they have to step. The front leads, the back is towed, tails and trunks come last.
- Four legs: `Gait.stride`. `HOOVES` walks in four beats, trots in diagonals and gallops, each growing out of the last; `SPRAWL` is for things that go on their belly.
- Swings coil first, then travel outward.
- `Fight.chooses` also reports `hits per use`: how often each move hit somebody who only keeps walking round. A move that never does has no zone, or no aim.
- The self-test measures it: how far a planted foot slid (nothing), how far the back bent, the most it turned in one tick.

## Many legs, by hand
`bag/cratersting/Rig` came before `Strider` and has more to it: legs that can be broken, and turning that depends on how hard the feet can push. Copy it when that is what the fight is about.

## Colours that change in the game
A piece's name may end in `;` and a colour as a plain number (`"seg;16711680"`): `LooseRenderer` dyes it. Paint such a piece in a material without a colour of its own (`pearl`, `lunar`, `spot` in `modelkit`), and the body's maths can run a rainbow down it (`moon/ShearBody`) or turn it from night to full moon (`moon/RayBody`).
