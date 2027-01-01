# Colony Robot Workshop

The **Robot Workshop** is a building for [NeroColonies](https://www.curseforge.com/minecraft/mc-mods/nerocolonies).
Its Mechanic mends damaged companions, and its Charging Pads fill their batteries. It needs NeroColonies 1.15.0 or
later. Without NeroColonies nothing changes: the building is only data, and NeroCompanion gets no new block or item
from it.

![The three levels of the Robot Workshop](https://raw.githubusercontent.com/Neroland/nerocompanion/main/art/colony/nerocompanion_robot_workshop.png)

## The building

| Level | Size (W x D x H) | Colony stage | What is new |
| --- | --- | --- | --- |
| Robot Workshop I | 11 x 9 x 12 | Settled | A garage with two Charging Pads, a Hand Crank Charger and a crane |
| Robot Workshop II | 15 x 13 x 14 | Growing | A bigger hall with four Charging Pads and work benches |
| Robot Workshop III | 23 x 17 x 17 | Thriving | Two side halls, eight Charging Pads and a Companion Bay |

![Inside the Robot Workshop](https://raw.githubusercontent.com/Neroland/nerocompanion/main/art/colony/nerocompanion_robot_workshop_inside.png)

The colony builds it when everything on the bill is in storage: Neroland Core's metals and glass, and the chargers,
which you craft. A colony can have one Robot Workshop.

## Mending

The Mechanic looks after every damaged companion and iron golem within 12 blocks of the workshop. One iron ingot from
the colony's storage mends 5 hearts, every 15 seconds. It doesn't matter whose companion it is.

The owner can switch the job off with `/nerocolonies jobs switch robots off`.

## Charging

The Charging Pads and the Bay work like any others, see [Charging & Bays](Charging-and-Bays.md). When the colony has a
building that makes power, such as NeroPower's Power House, it shares that power with the workshop and the pads charge
by themselves. You can also run a cable to them.

Without power the pads stay dark. The Hand Crank Charger always works.

## Good to know

- Send your companions here with **Stay** when you go somewhere dangerous without them. A companion charged on a pad
  makes it its home and comes back by itself when its battery runs low.
- The Companion Bay keeps its usual rule: only a companion's owner can take it out.
- NeroCompanion stores nothing for the building.

## For pack makers

The files are in `data/nerocompanion/nerocolonies/blueprints/` and
`data/nerocompanion/nerocolonies/duties/robot_workshop.json`. A data pack can replace any of them. To have your own
robots mended too, add them to the entity tag `nerocolonies:repairable`.
