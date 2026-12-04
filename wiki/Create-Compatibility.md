# Create compatibility

NeroCompanion ships a small amount of optional data for the
[Create](https://github.com/Creators-of-Create/Create) mod. It is plain data, not code: NeroCompanion does not depend
on Create, and nothing changes when Create is not installed.

## What is added

- **Contraption tag.** The Companion Bay is in Create's `create:non_movable` block tag, so pistons, bearings,
  gantries, trains and other contraptions leave it in place.

The recovery ledger records each parked companion by the position of the Bay that holds it, and a companion whose
home is a Bay finds its way back by that position. A contraption picks the Bay up with its parked companions inside
and puts it down somewhere else, which would leave the ledger and the companions pointing at an empty spot. Keeping
the Bay still keeps parked companions where the ledger says they are.

To move a Bay, break it and place it again, like without Create: breaking a Bay hands its parked companions out as
Capsules (see [Charging & Bays](Charging-and-Bays.md)).

The Charging Pad and the Hand Crank Charger keep nothing tied to their position and move normally.

NeroCompanion adds no Create recipes.

## Versions

Create is available for Minecraft 1.20.1 (Forge, and Fabric through Create Fabric) and 1.21.1 (NeoForge). The tag
file ships in every NeroCompanion build; on a game without Create it is simply never read.
