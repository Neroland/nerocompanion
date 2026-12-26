# Squads and Orders

Group your companions into a squad, give the squad a short list of orders, and press **Go**. Each companion then works
out for itself which order fits right now: mine while there is work, unload when full, go home when the battery is low.

Press **N** to open the Squad screen (rebindable under Controls), or use a [Squad Beacon](#squad-beacon).

![The Squad screen with three companions and three orders](https://raw.githubusercontent.com/Neroland/nerocompanion/main/art/gallery/nerocompanion_gallery_12_squad_screen.png)

## Make a squad

1. Open the Squad screen and create a squad. You can have **three** of them.
2. Pick its callsign with the arrows and its colour with the coloured button.
3. Press **+** beside a companion on the left to add it, **-** to take it out. A companion is in one squad at a time.

A companion that is parked, in a Capsule or lost stays in its squad and joins in again when it is back out.

| Button | What it does |
|---|---|
| **Go** | Every companion follows the orders |
| **Hold** | Every companion stays where it is |
| **Stand down** | The orders rest and every companion goes back to the mode you gave it |
| **Recall** | Every companion of the squad comes home, the same as recalling each one |

A squad with orders to follow or hold shows as one line on the HUD strip: how many are out, the lowest battery and what
the squad is doing. Press **Disband** twice to remove a squad; its companions keep their own modes.

![A squad on hold beside its Squad Beacon](https://raw.githubusercontent.com/Neroland/nerocompanion/main/art/gallery/nerocompanion_gallery_13_squad_on_hold.png)

## Orders

A squad has up to **eight** orders. Each one is a *when* and a *do*. Companions read the list from the top, and the
**first order that fits wins**, so put the important ones first. Click a *when* or a *do* for the next choice,
right-click for the one before; the arrows move an order and **x** removes it.

| When | It fits while |
|---|---|
| Always | always; a good last line |
| Battery < 20% | the companion's charge is below the number (10 to 90, set with **-** and **+**) |
| Cargo full | every cargo slot is in use |
| You are hurt | you were just hurt by a creature, or have half your health or less |
| Enemy near | a hostile creature is within 12 blocks of the companion |
| Daytime / Night | it is day or night in that world |
| Mining done | a Mining Bot has no marked box left to dig |

| Do | What happens |
|---|---|
| Follow, Stay, Guard, Mine, Repair, Scout, Sleep | the companion works in that [mode](Modes.md) |
| Gather | the companion picks up loose items around you |
| Unload | a Carry Bot brings its cargo to the container it is bound to, or to you |
| Go home | the companion returns to its Charging Pad or Companion Bay and charges |

Orders never give a companion a new power. One that cannot do an order skips it and reads on, and an order nobody in the
squad can do is shown grey. Claims, the mining size limit and the combat rules apply as always.

An example for a Mining Bot, a Carry Bot and a Combat Bot:

1. Battery < 20%: Go home
2. Enemy near: Guard
3. Cargo full: Unload
4. Always: Mine
5. Always: Gather
6. Always: Follow

The Mining Bot mines, the Carry Bot cannot mine so it gathers, and the Combat Bot guards or follows you.

### Good to know

- An order is kept for at least five seconds before a calmer one replaces it, so companions do not dither. *You are
  hurt* and *Enemy near* act at once.
- An order a companion cannot get on with, such as a home it cannot reach, is left alone for 30 seconds.
- Giving one companion a mode yourself (Remote, screen or app) takes only that companion off the squad's orders until
  you press Go or Hold again.
- The [low-battery rule](Modes.md) still applies, and companions still sleep when you are far away.

## Working together

- **Hand-over:** a Carry Bot that is carrying for the squad fetches the load of a Mining Bot near it once that is half
  full, and takes it to the container the Carry Bot is bound to. The miner keeps digging.
- **Repairs:** a Repair Bot mends hurt squad mates near it before your gear.

## Order Card

![An Order Card in the gallery](https://raw.githubusercontent.com/Neroland/nerocompanion/main/art/gallery/nerocompanion_gallery_09_chips_and_items.png)

**Blank Chip and paper**, in any arrangement. **To card** copies the squad's orders onto an Order Card in your inventory,
and **From card** replaces the squad's orders with the ones on a card you carry. Hover the card to read it. Give it to a
friend or keep one per job: it holds the orders only, never who wrote them.

## Squad Beacon

![The Squad Beacon](https://raw.githubusercontent.com/Neroland/nerocompanion/main/art/gallery/nerocompanion_gallery_11_squad_beacon.png)

Glass pane, redstone torch, glass pane; iron ingot, Remote, iron ingot; Charging Pad, iron block, Charging Pad.

A player may have four companions out at once. Near a Squad Beacon that becomes **six**: deploy the extra ones within
24 blocks of the beacon. It lights up while a companion is in range, needs no power and helps every player near it. Using
it opens your own squads. An extra companion that leaves the beacon keeps working, but no more can be deployed until you
are under the limit again. The server's limit for one region still counts.

## For servers

Every number here is a [setting](Config.md#squads-server), and `squads.enabled=false` switches squads off without
deleting them. Squads are stored with your other companion data: see [Privacy](Privacy.md).
