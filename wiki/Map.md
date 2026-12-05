# Map

With a Neroland map mod installed (such as NeroMaps, which needs Neroland Core 1.27.0 or later for everything below
but the two layers), NeroCompanion shows your companions on **your own** map. Nobody else sees any of it, and
NeroCompanion stores nothing new for it. The map mod is optional: NeroCompanion works the same without one.

## Layers

| Layer | What it shows |
|---|---|
| My companions | Your companions out in the world where they stand; out of range ones where they were last seen; lost ones at their last-known spot |
| Home Bays | The Bays your companions are parked in or call home, numbered like the app's Bay list, with how many are parked |

Parked companions show on their Bay, and a companion in a Capsule has no position.

## Battery range

The map can draw how far your companion can still travel on its battery. It uses your **active** companion
(out, loaded and not asleep) with the **lowest charge** in the dimension you are in:

- **Reach** = charge left / drain per second for what it is doing now (after chips) x travel speed.
- **Travel speed** is the companion's own speed, capped at your walking pace (about 4.3 blocks a second): a following
  companion keeps beside you, so it never travels further than you walk.
- **Warning** starts at the low-battery level (`lowBatteryPercent`, 10 % by default), where the companion heads home.
- **Recharge points** are your own Bays and Charging Pads: the ones your companions are parked in or call home,
  the four nearest to you.

The range is a guide, not a promise: climbing, detours and work cost more. It is labelled with the companion's
type ("Scout Drone battery"), never the name you gave it. Without an active companion in your dimension there is no
range.

## Located alerts

When one of your companions is **lost** (destroyed, or unseen long enough to count as stranded) or runs **low on
battery**, your map pins the spot as a warning, next to the app alert you may already get:

| Alert | Where | Clears when |
|---|---|---|
| Companion lost | Its last-known spot | It is found again, reclaimed, or parked again |
| Companion low on battery | Where it ran low | It is charged back above half, recalled, parked or lost |

Only the companion's owner gets these, only on the in-game map, and the map mod shows each for at most ten minutes.
They are not push notifications, so `/nscomp privacy push off` does not hide them. Nothing about them is stored.

## Companion cards

Click one of your companions on the map to open its card: the same row the NeroLink app's roster shows you (type,
name, mode, battery, bond level, where it roughly is). The card is asked as you, so it only ever shows your own
companion. It has no buttons: mode changes, recall and reclaim stay in game and in the app.

See also [Privacy](Privacy.md) and [NeroLink](NeroLink.md).
