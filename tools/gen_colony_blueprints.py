#!/usr/bin/env python3
"""Generate NeroCompanion's colony building for NeroColonies: the Robot Workshop (a mod building).

Run from the repository root:

    python3 tools/gen_colony_blueprints.py           # write the JSON, then check it
    python3 tools/gen_colony_blueprints.py --check   # check the shipped JSON only (fails on drift)

NeroColonies builds blueprints another mod ships under ``data/<modid>/nerocolonies/blueprints/``. NeroCompanion ships one
chain there, levels I to III, with a duty file (NeroColonies 1.15.0 and later: a Mechanic mends companions and iron golems
near the workshop with iron from colony storage). All of it is data.

- Level I: 11 x 9, a small round-roofed garage whose front looks like a robot's face, with two Charging Pads.
- Level II: 15 x 13, a bigger hall with a back room for the benches and four Charging Pads.
- Level III: 23 x 17, a great hall between two side halls, with eight Charging Pads and a Companion Bay.

The pads and the Bay take Neroland energy from any side, so NeroColonies' power sharing charges them when the colony has a
power building. Neither has an owner of its own. Never placed: a Squad Beacon, which changes how many companions a player
may have out nearby.

The rules checked (``check``): only ``nerocompanion:`` blocks from the safe list, Neroland Core's plain cubes, NeroColonies'
planning table and air; every property and value one the block has; NeroColonies' size limits; a full floor; a south
entrance; every floor cell reachable on foot; block light of at least 1 on every roofed standing cell; no floating block;
upgrades never shrink, keep every fitting in its place and have a rising bill; and display names in ``en_us``.

Coordinates are plot cells: x runs west -> east, z runs north -> south, y up. The FRONT is the +Z (south) side, where the
entrance is. Layer 0 is the floor. The plot of the chain is its top level's footprint; a lower level stands centred on X
and flush with the plot's south edge, as NeroColonies places an upgrade. Standard library only.
"""
import json
import math
import os
import sys
from collections import deque

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "common", "src", "main", "resources")

OWN = "nerocompanion"
MOD = "NeroCompanion"
BUILDING = "robot_workshop"
DATA = os.path.join(RES, "data", OWN, "nerocolonies")
OUT_DIR = os.path.join(DATA, "blueprints")
LANG = os.path.join(RES, "assets", OWN, "lang", "en_us.json")
BLOCKSTATES = os.path.join(RES, "assets", OWN, "blockstates")
ITEMS = os.path.join(RES, "assets", OWN, "items")

AIR = "minecraft:air"
MAX_W, MAX_H = 32, 40          # NeroColonies' default maxBlueprintFootprint / maxBlueprintHeight
CLEAR_UP_TO = 3                # unset cells up to this layer are air (clears the level below on upgrade)
LEVELS = (1, 2, 3)
MAX_MORALE_BONUS = 10          # NeroColonies' MoraleBonusRules.MAX_BONUS


def ns(s):
    return OWN + ":" + s


def core(s):
    return "nerolandcore:" + s


def colony(s):
    return "nerocolonies:" + s


def rng(a, b):
    return range(min(a, b), max(a, b) + 1)


def block_id(state):
    return state.split("[")[0]


def props_of(state):
    if "[" not in state:
        return {}
    inner = state[state.index("[") + 1:-1]
    return dict(kv.split("=", 1) for kv in inner.split(",") if kv)


def bid_of(level):
    return "%s_%d" % (BUILDING, level)


SIDES = ("north", "east", "south", "west")
# Neroland Core's plain full cubes: no block entity, nothing that moves, spreads or ticks.
ALLOY = core("nero_alloy_block")
STARSTEEL = core("starsteel_block")
FERRO = core("ferronickel_block")
IRIDIUM = core("iridium_block")
GLASS = core("plasma_glass_block")      # a steady block light of 4
CRYSTAL = core("void_crystal_block")    # a steady block light of 6
CORE_BLOCKS = {"nero_alloy_block", "starsteel_block", "plasma_glass_block", "void_crystal_block", "ferronickel_block",
               "iridium_block"}

# --------------------------------------------------------------------------- blocks

PAD = ns("charging_pad")
BAY = ns("companion_bay")
CRANK = ns("hand_crank_charger")
TABLE = colony("planning_table")
FIXTURES = {PAD, BAY, CRANK, TABLE}

LIGHTS = {CRYSTAL: 6, GLASS: 4}
# Floors a light may be set into, and the light itself.
FLOORS = (STARSTEEL, IRIDIUM, FERRO)
FLOOR_LIGHT = GLASS

# Every NeroCompanion or NeroColonies block the building may place, with the properties it may set and their values.
SAFE = {
    PAD: {"charging": ("false",), "powered": ("false",)},
    BAY: {"facing": SIDES},
    CRANK: {"facing": SIDES, "cranking": ("false",)},
    TABLE: {},
}

# --------------------------------------------------------------------------- the chain

CX = 11                        # the middle column: the door and the crane
# Each level's footprint in plot cells: (x0, z0, x1, z1). Centred on X, flush with the south edge.
FOOTPRINTS = {1: (6, 8, 16, 16), 2: (4, 4, 18, 16), 3: (0, 0, 22, 16)}
HEIGHT = {1: 12, 2: 14, 3: 17}

NAMES = {1: "Robot Workshop I", 2: "Robot Workshop II", 3: "Robot Workshop III"}
STAGE = {1: "settled", 2: "growing", 3: "thriving"}
CATEGORY = "industry"
PRIORITY = 74
ROLES = ()
CAPACITY = {"housing": 0, "storage": 0, "jobs": 0}
MORALE_BONUS = {}
DUTY = {"kind": "robots", "material": {"tag": "c:ingots/iron", "count": 1}}
EXTRA_FILES = {}


class B:
    """A voxel grid of one level, set in plot coordinates. Unset cells at or below CLEAR_UP_TO are air."""

    def __init__(self, level):
        self.level = level
        self.x0, self.z0, self.x1, self.z1 = FOOTPRINTS[level]
        self.w = self.x1 - self.x0 + 1
        self.d = self.z1 - self.z0 + 1
        self.h = HEIGHT[level]
        self.c = {}

    def set(self, px, y, pz, s):
        x, z = px - self.x0, pz - self.z0
        if not (0 <= x < self.w and 0 <= z < self.d and 0 <= y < self.h):
            raise SystemExit("%s: plot cell (%d,%d,%d) outside %dx%dx%d"
                             % (bid_of(self.level), px, y, pz, self.w, self.h, self.d))
        self.c[(x, y, z)] = s

    def get(self, px, y, pz):
        return self.c.get((px - self.x0, y, pz - self.z0), AIR)

    def box(self, x0, x1, y0, y1, z0, z1, s):
        """Fills a box; ``s`` is a state, or a function of (x, y, z) that may answer None to leave the cell."""
        for x in rng(x0, x1):
            for y in rng(y0, y1):
                for z in rng(z0, z1):
                    v = s(x, y, z) if callable(s) else s
                    if v is not None:
                        self.set(x, y, z, v)

    def walls(self, x0, x1, y0, y1, z0, z1, s):
        """The four walls of a room, in the same terms as :meth:`box`."""
        def edge(x, y, z):
            if x in (x0, x1) or z in (z0, z1):
                return s(x, y, z) if callable(s) else s
            return None
        self.box(x0, x1, y0, y1, z0, z1, edge)


def arch(half, wall):
    """The round roof over a hall ``2 * half + 1`` wide: for each column off the middle, its lowest and highest block."""
    top = [wall + int(round(math.sqrt((half + 0.35) ** 2 - dx * dx))) for dx in rng(0, half)] + [wall]
    return [(min(top[dx], top[dx + 1] + (dx == half)), top[dx]) for dx in rng(0, half)]


def vault(b, cx, half, wall, z0, z1, ribs):
    """A round-roofed hall, open inside: green ribs, white sheets between them and a strip of glass along the top."""
    for z in rng(z0, z1):
        rib = (z1 - z) % ribs == 0 or z == z0
        for dx, (low, high) in enumerate(arch(half, wall)):
            for x in {cx - dx, cx + dx}:
                for y in rng(low, high):
                    b.set(x, y, z, ALLOY if rib else GLASS if dx <= 1 else IRIDIUM)
        for x in (cx - half, cx + half):
            for y in rng(1, wall):
                b.set(x, y, z, ALLOY if rib or y == 1 else GLASS if y == 2 and half > 3 else IRIDIUM)


def gable(b, cx, half, wall, z, pick):
    """The flat end of a vault; ``pick(dx, y)`` names the block of each cell under the arch."""
    for dx, (low, high) in enumerate(arch(half, wall)):
        for side in {-1, 1}:
            for y in rng(1, low - 1 if dx < half else 0):
                b.set(cx + side * dx, y, z, pick(dx, y))


def face(b, half, wall, z):
    """The front of the great hall: a robot with a wide mouth for a door, two glowing eyes and an antenna."""
    eye = wall + 2

    def pick(dx, y):
        if dx <= 2 and y <= 3:
            return AIR                                     # the mouth
        if dx <= 3 and y <= 4:
            return STARSTEEL                               # its frame
        if y in (eye, eye + 1) and dx in (2, 3) or half < 5 and y == eye and dx == 2:
            return CRYSTAL if dx == 2 and y == eye else GLASS
        return IRIDIUM
    gable(b, CX, half, wall, z, pick)
    top = arch(half, wall)[0][1]
    b.box(CX, CX, top + 1, top + 2, z, z, STARSTEEL)       # the antenna
    b.set(CX, top + 3, z, CRYSTAL)
    for x in (CX - half - 1, CX + half + 1):               # the ears
        for zz in (z - 1, z):
            b.box(x, x, max(3, wall - 1), wall, zz, zz, STARSTEEL)
        b.set(x, wall + 1, z, CRYSTAL)


def crane(b, half, wall, z):
    """A gantry crane from wall to wall with a lamp on its hook."""
    b.box(CX - half + 1, CX + half - 1, wall + 1, wall + 1, z, z, FERRO)
    for x in (CX - 3, CX + 3):
        b.set(x, wall + 1, z, CRYSTAL)
    b.box(CX, CX, max(3, wall - 1), wall, z, z, lambda x, y, z: CRYSTAL if y == max(3, wall - 1) else STARSTEEL)


def pads(level):
    """The Charging Pads of a level, which keep their place in every later one."""
    out = [(9, 12), (13, 12)]
    if level > 1:
        out += [(9, 8), (13, 8)]
    if level > 2:
        out += [(3, 9), (19, 9), (3, 12), (19, 12)]
    return out


def design(level):
    """One level of the workshop, in plot coordinates."""
    b = B(level)
    x0, z0, x1, z1 = FOOTPRINTS[level]
    half = {1: 4, 2: 5, 3: 5}[level]
    wall = {1: 3, 2: 4, 3: 6}[level]
    back = {1: 9, 2: 5, 3: 1}[level]
    for x in rng(x0, x1):
        for z in rng(z0, z1):
            lane = abs(x - CX) == 2 and z > back
            b.set(x, 0, z, ALLOY if lane else FERRO if abs(x - CX) < 2 else STARSTEEL if z == z1 or abs(x - CX) < half
                  else FERRO)
    if level == 3:
        for cx in (3, 19):                                 # the side halls, entered from the great hall
            vault(b, cx, 3, 3, 6, 15, 3)
            gable(b, cx, 3, 3, 6, lambda dx, y: GLASS if dx <= 1 and y > 1 else IRIDIUM)
            gable(b, cx, 3, 3, 15, lambda dx, y: GLASS if 1 < y < 5 and dx <= 1 else IRIDIUM)
    vault(b, CX, half, wall, back, 15, {1: 3, 2: 5, 3: 7}[level])
    gable(b, CX, half, wall, back, lambda dx, y: GLASS if dx in (1, 2) and 2 <= y <= wall + 1 else
          ALLOY if y == 1 else IRIDIUM)
    face(b, half, wall, 15)
    if level == 3:
        for x in (6, 16):
            for z in (10, 11):
                b.box(x, x, 1, 3, z, z, AIR)
            b.box(x, x, 4, 4, 9, 12, STARSTEEL)
            b.box(x, x, 1, 2, 3, 3, AIR)                   # side doors to the yard
            b.set(x, 3, 3, CRYSTAL)
    for x, z in pads(level):
        b.set(x, 1, z, PAD + "[charging=false,powered=false]")
    b.set(14, 1, 10, TABLE)
    b.set(8, 1, 10, CRANK + "[cranking=false,facing=east]")
    crane(b, half, wall, 12 if level == 1 else 10)
    if level == 2:
        for x in (7, 15):                                  # work benches along the back
            b.box(x, x, 1, 1, 6, 6, FERRO)
            b.set(x, 2, 6, CRYSTAL)
    if level == 3:
        b.set(CX, 1, 3, BAY + "[facing=south]")
        for x in (CX - 1, CX + 1):                         # the Bay's alcove
            b.box(x, x, 1, 2, 3, 3, STARSTEEL)
        b.box(CX - 1, CX + 1, 3, 3, 3, 3, STARSTEEL)
        for x in (7, 15):
            b.box(x, x, 1, 1, 5, 6, FERRO)
            b.set(x, 2, 5, CRYSTAL)
        for x, tall in ((2, 4), (20, 3)):                  # parts stacked in the yard
            b.box(x, x, 1, tall - 1, 2, 2, ALLOY)
            b.set(x, tall, 2, CRYSTAL)
            b.box(x, x, 1, 1, 3, 3, STARSTEEL)
    return b


def check_data():
    """The pads keep their place and only ever get more."""
    bad = []
    for level in (1, 2):
        if not set(pads(level)) < set(pads(level + 1)):
            bad.append("pads: level %d does not add to level %d" % (level + 1, level))
    return bad


# --------------------------------------------------------------------------- materials

def materials_for(states, lower_states):
    """The bill. Fittings are priced for what this level adds over the level below, one item each. Lights and glass one for
    one; bulk building blocks at 45 % (rounded up), as NeroColonies prices its own. Largest first."""
    def tally(cells):
        out = {}
        for s in cells:
            bid = block_id(s)
            if bid == AIR:
                continue
            out[bid] = out.get(bid, 0) + 1
        return out
    counts = tally(states)
    before = tally(lower_states)
    out = []
    for bid, n in counts.items():
        if bid in FIXTURES:
            cnt = n - before.get(bid, 0)
        elif bid in LIGHTS:
            cnt = n
        else:
            cnt = max(1, int(math.ceil(n * 0.45)))
        if cnt > 0:
            out.append((bid, cnt))
    out.sort(key=lambda t: (-t[1], t[0]))
    return [{"item": bid, "count": cnt} for (bid, cnt) in out]


# --------------------------------------------------------------------------- emit

POOL = "#ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789$%&+=-~<>/|!?:;@,'`()[]{}"


def cells(b):
    grid = dict(b.c)
    for x in range(b.w):
        for z in range(b.d):
            for y in range(1, CLEAR_UP_TO + 1):
                grid.setdefault((x, y, z), AIR)
    return grid


def to_doc(level, b, lower_states):
    W, D = b.w, b.d
    grid = cells(b)
    states = sorted(set(grid.values()), key=lambda s: (s != AIR, s))
    palette = {}
    pool = [ch for ch in POOL if ch != "."]
    for s in states:
        palette[s] = "_" if s == AIR else pool.pop(0)
    layers = []
    for y in range(b.h):
        rows = []
        for z in range(D):
            rows.append("".join(palette[grid[(x, y, z)]] if (x, y, z) in grid else "." for x in range(W)))
        layers.append(rows)
    doc = {"name": "blueprint.%s.%s" % (OWN, bid_of(level)), "category": CATEGORY, "stage": STAGE[level],
           "priority": PRIORITY + level, "max": 1, "level": level}
    if level < 3:
        doc["upgrade_to"] = "%s:%s" % (OWN, bid_of(level + 1))
    doc["unlocks"] = []
    doc["roles"] = list(ROLES)
    doc["capacity"] = dict(CAPACITY)
    doc["palette"] = {ch: s for s, ch in sorted(palette.items(), key=lambda kv: kv[1])}
    doc["layers"] = layers
    doc["materials"] = materials_for(grid.values(), lower_states)
    doc["rotate"] = True
    return doc


def dumps(doc):
    lines = ["{"]
    keys = list(doc.keys())
    for i, k in enumerate(keys):
        v = doc[k]
        comma = "," if i < len(keys) - 1 else ""
        if k == "palette":
            lines.append('  "palette": {')
            items = list(v.items())
            for j, (ch, s) in enumerate(items):
                lines.append("    %s: %s%s" % (json.dumps(ch), json.dumps(s), "," if j < len(items) - 1 else ""))
            lines.append("  }" + comma)
        elif k == "layers":
            lines.append('  "layers": [')
            for j, layer in enumerate(v):
                lines.append("    [")
                for r, row in enumerate(layer):
                    lines.append("      %s%s" % (json.dumps(row), "," if r < len(layer) - 1 else ""))
                lines.append("    ]" + ("," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        elif k == "materials":
            lines.append('  %s: [' % json.dumps(k))
            for j, m in enumerate(v):
                lines.append("    %s%s" % (json.dumps(m), "," if j < len(v) - 1 else ""))
            lines.append("  ]" + comma)
        else:
            lines.append("  %s: %s%s" % (json.dumps(k), json.dumps(v), comma))
    lines.append("}")
    return "\n".join(lines) + "\n"


def listed(key, rows):
    """A list with one short line for each entry."""
    lines = ['  %s: [' % json.dumps(key)]
    for i, row in enumerate(rows):
        lines.append("    %s%s" % (json.dumps(row), "," if i < len(rows) - 1 else ""))
    lines.append("  ]")
    return "\n".join(lines)


def duty_text():
    """The job the building gives (NeroColonies 1.15.0 and later)."""
    parts = [listed("buildings", ["%s:%s" % (OWN, bid_of(level)) for level in LEVELS]),
             '  "kind": %s' % json.dumps(DUTY["kind"])]
    for key, value in DUTY.items():
        if key == "kind":
            continue
        parts.append(listed(key, value) if isinstance(value, list) else "  %s: %s" % (json.dumps(key), json.dumps(value)))
    return "{\n" + ",\n".join(parts) + "\n}\n"


def morale_text():
    rows = [{"building": "%s:%s" % (OWN, bid_of(level)), "bonus": MORALE_BONUS[level]} for level in LEVELS]
    return "{\n" + listed("buildings", rows) + "\n}\n"


def data_files():
    """Every data file beside the blueprints: path under the mod's NeroColonies folder, then its text."""
    out = {os.path.join(DATA, "duties", BUILDING + ".json"): duty_text()}
    if MORALE_BONUS:
        out[os.path.join(DATA, "morale", BUILDING + ".json")] = morale_text()
    out.update(EXTRA_FILES)
    return out


# --------------------------------------------------------------------------- checks

ALLOWED_NS = (OWN, "nerolandcore", "nerocolonies")
MOD_AIR = {"minecraft:air", "minecraft:cave_air", "minecraft:void_air"}
STAGES = ("settled", "growing", "thriving")
STEP = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}


def grid_of(doc):
    pal = doc["palette"]
    g = {}
    for y, layer in enumerate(doc["layers"]):
        for z, row in enumerate(layer):
            for x, ch in enumerate(row):
                if ch in pal:
                    g[(x, y, z)] = pal[ch]
    return g


def dims(doc):
    L = doc["layers"]
    return len(L[0][0]), len(L[0]), len(L)


def passable(s):
    return s is None or block_id(s) in MOD_AIR


def stand_fn(g, W, D):
    def stand(x, y, z):
        if not (0 <= x < W and 0 <= z < D) or y < 1:
            return False
        if not passable(g.get((x, y, z))) or not passable(g.get((x, y + 1, z))):
            return False
        below = g.get((x, y - 1, z))
        return below is not None and block_id(below) not in MOD_AIR
    return stand


def standing_cells(doc, g):
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    return [(x, y, z) for x in range(W) for z in range(D) for y in range(1, Hh) if stand(x, y, z)]


def walk(doc):
    """Cells a walker reaches from the south edge, stepping up or down one block. Every block is in the way."""
    g = grid_of(doc)
    W, D, _ = dims(doc)
    stand = stand_fn(g, W, D)
    seen = set()
    q = deque()
    for x in range(W):
        if stand(x, 1, D - 1):
            seen.add((x, 1, D - 1))
            q.append((x, 1, D - 1))
    while q:
        x, y, z = q.popleft()
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for dy in (0, 1, -1):
                n = (x + dx, y + dy, z + dz)
                if n in seen:
                    continue
                if dy == 1 and not passable(g.get((x, y + 2, z))):
                    continue
                if stand(*n):
                    seen.add(n)
                    q.append(n)
    return seen, g


def light_at(lights, x, y, z):
    """Block light at a cell: the brightest light less its Manhattan distance (occlusion ignored; walls
    are thin)."""
    best = 0
    for (lx, ly, lz), lv in lights:
        best = max(best, lv - abs(lx - x) - abs(ly - y) - abs(lz - z))
    return best


def lights_of(g):
    return [(p, LIGHTS[block_id(s)]) for p, s in g.items() if block_id(s) in LIGHTS]


def dark_cells(doc, g):
    """Every roofed cell a mob could stand on, reachable or not, whose feet get no block light."""
    W, D, Hh = dims(doc)
    stand = stand_fn(g, W, D)
    lights = lights_of(g)
    out = []
    for x in range(W):
        for z in range(D):
            for y in range(1, Hh - 1):
                if not stand(x, y, z):
                    continue
                roofed = any(g.get((x, yy, z)) is not None and block_id(g[(x, yy, z)]) not in MOD_AIR
                             for yy in range(y + 2, Hh))
                if roofed and light_at(lights, x, y, z) < 1:
                    out.append((x, y, z))
    return out


def light_up(level, b, lower_states):
    """Sets lights into the floor until no roofed standing cell is dark, each time under the open cell nearest the
    darkest one (never under a fitting)."""
    for _ in range(200):
        doc = to_doc(level, b, lower_states)
        g = grid_of(doc)
        dark = dark_cells(doc, g)
        if not dark:
            return doc
        lights = lights_of(g)
        x, y, z = min(dark, key=lambda c: (light_at(lights, *c), c))
        spots = [(abs(fx - x) + abs(fz - z), fx, fz) for fx in range(1, b.w - 1) for fz in range(1, b.d - 1)
                 if b.c.get((fx, 1, fz), AIR) == AIR and b.c.get((fx, 0, fz)) in FLOORS]
        if not spots:
            break
        _, fx, fz = min(spots)
        b.c[(fx, 0, fz)] = FLOOR_LIGHT
    raise SystemExit("%s: could not light every roofed cell" % bid_of(level))


def item_known(item):
    nsp, name = item.split(":", 1)
    if nsp == OWN:
        return os.path.exists(os.path.join(ITEMS, name + ".json"))
    return nsp == "nerolandcore" and name in CORE_BLOCKS or nsp == "nerocolonies" and item in SAFE


def check(bid, doc, lang, all_docs):
    problems = []
    pal = doc["palette"]
    W, D, Hh = dims(doc)
    if doc.get("stage") not in STAGES:
        problems.append("stage %r (settled, growing or thriving; never founding)" % doc.get("stage"))
    if not doc.get("materials"):
        problems.append("no materials")
    if doc.get("roles") != list(ROLES):
        problems.append("roles %r, not %r" % (doc.get("roles"), ROLES))
    if W > MAX_W or D > MAX_W or Hh > MAX_H:
        problems.append("size %dx%dx%d over %dx%dx%d" % (W, D, Hh, MAX_W, MAX_W, MAX_H))
    for k, s in pal.items():
        if len(k) != 1:
            problems.append("palette key %r" % k)
        b = block_id(s)
        if b in MOD_AIR:
            continue
        nsp, name = b.split(":", 1)
        if nsp not in ALLOWED_NS:
            problems.append("impure block %s" % b)
        elif nsp == OWN:
            if not (os.path.exists(os.path.join(BLOCKSTATES, name + ".json"))
                    and os.path.exists(os.path.join(ITEMS, name + ".json"))):
                problems.append("unknown %s block or block without an item: %s" % (MOD, b))
            elif b not in SAFE:
                problems.append("%s block %s is not safe for a colony to place" % (MOD, b))
            else:
                for p, v in props_of(s).items():
                    if p not in SAFE[b]:
                        problems.append("%s has no property %s" % (b, p))
                    elif v not in SAFE[b][p]:
                        problems.append("%s: %s=%s is not a value" % (b, p, v))
        elif nsp == "nerolandcore" and name not in CORE_BLOCKS:
            problems.append("unchecked Neroland Core block %s" % b)
        elif nsp == "nerocolonies" and b not in SAFE:
            problems.append("unchecked NeroColonies block %s" % b)
    for m in doc.get("materials", []):
        if m["item"].split(":", 1)[0] not in ALLOWED_NS:
            problems.append("impure material %s" % m["item"])
        elif not item_known(m["item"]):
            problems.append("unknown material %s" % m["item"])
        if m.get("count", 0) <= 0:
            problems.append("material %s with no count" % m["item"])
    if not any(m["item"].startswith(OWN + ":") for m in doc.get("materials", [])):
        problems.append("no %s material on the bill" % MOD)
    up = doc.get("upgrade_to")
    if up:
        if not up.startswith(OWN + ":"):
            problems.append("upgrade_to %s leaves the namespace" % up)
        target = all_docs.get(up.split(":", 1)[1])
        if target is None:
            problems.append("upgrade_to %s missing" % up)
        else:
            tw, td, _ = dims(target)
            if tw < W or td < D:
                problems.append("upgrade_to %s shrinks" % up)
    g = grid_of(doc)
    for x in range(W):
        for z in range(D):
            s = g.get((x, 0, z))
            if s is None or block_id(s) in MOD_AIR:
                problems.append("floor hole at %d,%d" % (x, z))
    for (x, y, z), s in g.items():
        if y == 0 or block_id(s) in MOD_AIR:
            continue
        if not any((g.get(p) is not None and block_id(g[p]) not in MOD_AIR) for p in (
                (x + a, y + b2, z + c2) for a in (-1, 0, 1) for b2 in (-1, 0, 1) for c2 in (-1, 0, 1)
                if (a, b2, c2) != (0, 0, 0))):
            problems.append("%s at %d,%d,%d floats" % (block_id(s), x, y, z))
    if not any(block_id(s) in LIGHTS for s in pal.values()):
        problems.append("no light")
    dark = dark_cells(doc, g)
    if dark:
        problems.append("%d roofed standing cells at block light 0, e.g. %d,%d,%d" % ((len(dark),) + dark[0]))
    seen, g = walk(doc)
    if not seen:
        problems.append("no south (+Z) entrance")
    cut_off = [c for c in standing_cells(doc, g) if c[1] == 1 and c not in seen]
    if cut_off:
        problems.append("%d floor cells cannot be reached on foot, e.g. %d,%d,%d" % ((len(cut_off),) + cut_off[0]))
    if doc["name"] not in lang:
        problems.append("display name %s missing from en_us" % doc["name"])
    return problems


def fittings(doc):
    return sum(1 for s in grid_of(doc).values() if block_id(s) in FIXTURES)


def fitting_cells(level, doc):
    """Every fitting of a level, in plot cells."""
    x0, z0 = FOOTPRINTS[level][:2]
    return {(x + x0, y, z + z0): s for (x, y, z), s in grid_of(doc).items() if block_id(s) in FIXTURES}


def check_chain(docs):
    """The top level fills the plot; each level keeps every fitting of the one below in its place (an upgrade never
    replaces a block entity) and has a higher bill."""
    problems = []
    for level in LEVELS[1:]:
        doc, below = docs[bid_of(level)], docs[bid_of(level - 1)]
        here = fitting_cells(level, doc)
        for cell, state in fitting_cells(level - 1, below).items():
            if here.get(cell) != state:
                problems.append("%s: %s at plot cell %r moved or changed" % (bid_of(level), block_id(state), cell))
        if sum(m["count"] for m in doc["materials"]) <= sum(m["count"] for m in below["materials"]):
            problems.append("%s: the bill does not rise" % bid_of(level))
        a, b = FOOTPRINTS[level - 1], FOOTPRINTS[level]
        if a[3] != b[3] or a[0] + a[2] != b[0] + b[2]:
            problems.append("%s: not centred on the level below and flush with its south edge" % bid_of(level))
    return problems


def check_morale():
    if not MORALE_BONUS:
        return []
    bonuses = [MORALE_BONUS[level] for level in LEVELS]
    if any(not 1 <= v <= MAX_MORALE_BONUS for v in bonuses) or any(b <= a for a, b in zip(bonuses, bonuses[1:])):
        return ["morale: bonuses %r must rise per level, 1 to %d" % (bonuses, MAX_MORALE_BONUS)]
    return []


def load_lang():
    with open(LANG, encoding="utf-8") as f:
        return json.load(f)


def summary(docs):
    print("%-20s %-8s %-9s %-8s %5s %s" % ("id", "cat", "stage", "WxDxH", "bill", "fittings"))
    for bid in sorted(docs):
        d = docs[bid]
        W, D, Hh = dims(d)
        print("%-20s %-8s %-9s %-8s %5d %d" % (
            bid, d["category"], d["stage"], "%dx%dx%d" % (W, D, Hh), sum(x["count"] for x in d["materials"]),
            fittings(d)))


def build():
    docs = {}
    lower_states = []
    for level in LEVELS:
        doc = light_up(level, design(level), lower_states)
        docs[bid_of(level)] = doc
        lower_states = list(grid_of(doc).values())
    return docs


def main(argv):
    check_only = "--check" in argv
    docs = build()
    texts = {os.path.join(OUT_DIR, bid + ".json"): dumps(doc) for bid, doc in docs.items()}
    extra = data_files()
    drift = 0
    if check_only:
        for path, text in sorted(list(texts.items()) + list(extra.items())):
            if not os.path.exists(path) or open(path, encoding="utf-8").read() != text:
                print("DRIFT %s" % os.path.relpath(path, ROOT))
                drift += 1
        if os.path.isdir(OUT_DIR):
            for f in sorted(os.listdir(OUT_DIR)):
                if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                    print("DRIFT %s (no longer generated)" % os.path.relpath(os.path.join(OUT_DIR, f), ROOT))
                    drift += 1
    else:
        os.makedirs(OUT_DIR, exist_ok=True)
        for path in extra:
            os.makedirs(os.path.dirname(path), exist_ok=True)
        for f in os.listdir(OUT_DIR):
            if f.endswith(".json") and os.path.join(OUT_DIR, f) not in texts:
                os.remove(os.path.join(OUT_DIR, f))
        for path, text in list(texts.items()) + list(extra.items()):
            with open(path, "w", encoding="utf-8", newline="\n") as f:
                f.write(text)
        print("wrote %d blueprints and %d data files" % (len(docs), len(extra)))
    for path in list(texts) + list(extra):
        if os.path.exists(path):
            with open(path, encoding="utf-8") as f:
                json.load(f)
    lang = load_lang()
    names = {"blueprint.%s.%s" % (OWN, bid_of(level)): NAMES[level] for level in LEVELS}
    missing = 0
    for k, v in sorted(names.items()):
        if lang.get(k) != v:
            print("LANG en_us needs %s: %s"
                  % (json.dumps(k), json.dumps(v)))
            missing += 1
    summary(docs)
    failed = drift + missing
    for bid in sorted(docs):
        for p in check(bid, docs[bid], lang, docs):
            print("ERROR %s: %s" % (bid, p))
            failed += 1
    for p in check_chain(docs) + check_morale() + check_data():
        print("ERROR %s" % p)
        failed += 1
    print("%d blueprints, %d problems" % (len(docs), failed))
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
