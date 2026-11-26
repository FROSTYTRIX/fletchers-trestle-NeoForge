# Fletcher's Trestle: 2.10.0

Wound Up. The **Bolt Warden** has been rebuilt. You make one like an iron golem
now, round a **gold block** with a **carved pumpkin** on top, and it stands up as
a **statue** that you **wind** by hand. Wardens run down over time and slump back
into statues you can pick up and move. They also stick up for you against other
players, and a sheet of **Garrison Orders** tells them who's a friend and who
isn't.

The rest is mostly about shooting. **Power** and **Punch** finally work on
modular arrows, and a long list of arrow bugs is fixed. Modular **crossbows**
now reload relative to the vanilla crossbow, faster or slower depending on
their woods and tuning, so tuning matters for them too. The **Black Hole** has
been redrawn as well, and it looks right under shader packs now.

---

## ⚙️ The Bolt Warden, Rebuilt

- You build a warden from stripped logs, one on each side of a **gold block** and
  one under it, with a carved pumpkin or jack o'lantern on top, the same way you
  build an iron golem. A dispenser can place the pumpkin. The Mechanical Trigger
  isn't part of the build any more (it still goes in the Crossbow Bench).
- A new build stands up as a **statue** of a warden in that wood, and it's yours.
  Break a statue and you get it back whole, with its wood, cracks, owner and
  name, so you can carry a warden off and set it down somewhere else. Sneak and
  use one with an empty hand to change its pose: at attention, saluting, at
  ease, on guard or slumped.
- To **wind** one up, use a statue or a warden with an empty hand and a clockwork
  dial opens. Hold use to wind the spring. Every so often a needle sweeps across
  the dial, and you press jump as it crosses the marked arc. Catch the bright end
  of the arc and the spring winds past full. Miss and the ratchet slips back a
  bit. The checks get faster as the spring gets tighter.
- Once it's wound, a statue comes to life where it stands and guards the area
  around it. A statue nobody built belongs to whoever winds it first.
- A full spring lasts two hours when the warden has nothing to do, and half an
  hour on duty. Every bolt it fires uses up a little more. When the spring gets
  low the warden slows down, and when it runs out it shrugs, slumps and turns
  back into a statue. Wind it up again before that happens.
- Planks repair statues as well as wardens. A destroyed warden now drops a **gold
  ingot or two** along with two of its logs, and no Mechanical Trigger.
- The T on the platform of a **Ranger's Watchtower** is now an old spruce warden
  that ran down a long time ago. It's cracked and belongs to nobody, so if you
  patch it up and wind it, the post is yours.
- With **Jade** or **WTHIT**, looking at a warden shows its spring, owner and
  orders. Looking at a statue shows its wood, owner, cracks and orders.
- Wardens built before this update keep working. They start fully wound and
  serve whoever built them.
- 🎄 Wardens have something special to wear at Christmas.

## 🛡️ Friend or Foe

- A warden now goes after a **player** who hurts it, hurts its owner or messes
  with one of its posts, and shoots at them for half a minute. It doesn't join
  in when its owner is the one who starts the fight.
- It never shoots its owner, players in creative or spectator mode, or anyone at
  all if the server has PvP turned off.
- Its owner's **teammates** count as owners, for vanilla teams and **FTB Teams**
  parties alike. If a vanilla team has friendly fire off, its own wardens never
  shoot its members.
- **Garrison Orders** is a new sheet, made from paper, an ink sac and a gold
  nugget. You write players' names on it and mark each one as a **friend** (never
  shot) or a **foe** (shot on sight). A switch decides what happens to everyone
  else: they get shot only if they attack, or on sight. Names autocomplete from
  the players online, and a name nobody has played under on the server gets a
  red question mark in case it's a typo. Wardens remember players by UUID, so
  changing your name won't fool them.
- Use the sheet on a warden or a statue to give it those orders. You keep the
  sheet, so one sheet can brief a whole garrison. Sneak while using it to copy a
  warden's orders back onto the sheet. Only the owner and their teammates can do
  either. Statues keep their orders, even when you pick them up.
- Wardens defend their friends the same way they defend their owner.
- Shooting on sight needs the server to allow it (`on_sight_orders`). Without
  that, friends are still left alone, and foes only get shot if they attack.

## 🔧 Server Options

All in `[garrison]`:

- `retaliate` (on): wardens shoot back at players, as above.
- `teammates_are_owners` (on): teammates count as friends.
- `on_sight_orders` (off): for PvP servers. Lets Garrison Orders send wardens
  after players on sight, the way they go after hostile mobs: the foes on the
  sheet, or everyone who isn't on it.
- `run_down` (on): turn it off and a wound warden never runs down.
- `spring_minutes` (120) and `spring_bolts` (256): how long a full spring lasts
  with nothing to do, and how many bolts it can fire.
- `winding_minigame` (on): turn it off and winding is just holding use, with no
  checks.

## 🏹 Arrows and Crossbows

- Modular **crossbows** now reload relative to the vanilla crossbow, the way bows
  already draw relative to the vanilla bow. A fully tuned oak crossbow loads in
  vanilla's 1.25 s, and the woods and tuning make it faster or slower by the
  same amount they change a bow's draw. Birch takes 0.65 s, dark oak 2.2 s, and
  an oak one tuned to 50% takes 2.5 s. Before this, every modular crossbow
  loaded in 1.25 s no matter what. Quick Charge still
  takes 20% off per level and a Magazine still doubles the time. Bolt Wardens
  reload their posts at the same speed, and the pull animation and loading
  sounds keep up with it. Pillagers load the way they always did.
- **Power** and **Punch** did nothing for modular arrows. Minecraft only applies
  them to arrows in its `#minecraft:arrows` tag, and modular arrows weren't in
  it. Now they are, so Power V more than doubles a modular arrow's damage, same
  as a normal arrow's, and Punch knocks back. Modular arrows also count for the
  Take Aim advancement now, and they break decorated pots, chorus flowers and
  dripstone tips like other arrows.
- An arrow could fly straight through a mob walking towards you. It happened
  when the mob stepped onto the spot the arrow was about to leave, because
  Minecraft only counts a hit where an arrow enters a hitbox. Modular arrows hit
  it now.
- The **copper riser**'s lightning added no damage, because it struck while the
  target was still recovering from the arrow. It now strikes half a second later
  and deals 5 damage on top of the arrow's. Only the target gets struck. Nothing
  around it catches fire, and a mob it kills keeps its drops.
- A **jungle shaft**'s bounce stopped the arrow dead. It left the wall with about
  a fifth of its speed and dropped a moment later, so a banked shot never reached
  anything round a corner. Now it keeps flying, and a bounce keeps 66% of the
  speed instead of 30%, so a banked shot hits about twice as hard. Modular arrows
  also played their thunk twice when they hit a block, which is fixed.
- **Resonance Tip** arrows did no damage when they hit, only when they went off a
  second later. They now hurt on impact like any arrow, then again for 30%.
- A **Vex**-fletched arrow that slipped through a block could fly right past a mob
  standing just behind it. It now hits whatever's on the other side, and a wall
  more than one block thick stops it in the second block.
- **Spruce** and **birch** shafts said ×1.1 and ×0.9 gravity but really fell at
  ×1.3 and ×0.7. The labels now say ×1.3 and ×0.7, and the arrows fly exactly as
  before. Arrows from a Warped bow now fly dead straight with any shaft. Before,
  they still drooped a little with a spruce shaft and climbed with a birch one.
- For datapacks: a shaft's `gravity_multiplier` now means exactly what it says.
  Its difference from 1 used to count three times over (1.1 fell like 1.3), so a
  custom shaft now strays a third as far from normal gravity as it did.
- Barbed tip arrows looked exactly like weighted hook arrows, in hand and in
  flight. They have their own barbed head again.
- A weighted hook's rope could vanish. From some angles it was drawn edge-on, as
  a thin line or not at all, and it disappeared whenever the hook itself was off
  screen. Now it shows from every side as long as any of it is on screen,
  twisted like a lead and the same colour as rope blocks.
- In first person, an arrow you'd just shot was drawn over the middle of the
  screen for a few frames, its fletching filling the view. It only shows once
  it's 3 blocks out now.
- Glass Vial arrows made at the Fletching Table didn't show their potion's colour
  in the vial. Only arrows given with commands did.

## 🕳️ The Black Hole

- Redrawn, with light bending around it. You can see the far side of its disk
  above and below the middle, and the side spinning towards you is brighter.

## 🔊 Sound

- Wardens have new sounds for coming together, being wound, the skill checks,
  the ratchet slipping, a statue changing pose, and running down.
- Parts clunk into place when you put them in the Fletching Table's slots.
- You now hear a bullseye's bell however far away the target is.

## 🧩 Compatibility

- **Shader packs (Iris)**: the Black Hole now looks right with a shader pack, glow
  and all, even against a daytime sky. With a shader pack on, though, you can't
  see it through water or glass.
- **JEI**: the arrow tab now has a page for each arrow head, showing the item it's
  made from (an iron ingot for a Broadhead, a copper ingot for a Bodkin Point and
  so on). It used to be one page cycling through every head, shaft and fletching
  at once. Looking up an arrow shows its own parts, and looking up a shaft or
  fletching shows every head it goes with. JEI also tells modular arrows apart by
  their head and potion now.
- **Patchouli**: the Fletcher's Guide's lists of arrow heads, shafts and fletchings
  now name the item each one is made from.

## 🐛 Fixes

- The Fletcher could sell Black Hole arrows, which are meant to stay in creative
  (they're made from a barrier). Its arrow trade doesn't roll them any more, and a
  Fletcher that already sells them switches to another head the first time it
  loads, at the same price.
- For datapacks: a part tagged `#fletcherstrestle:never_random` never shows up in
  the Fletcher's trades or on a Trial Chamber bow. The tag works on all six
  material registries, and the black hole head is in it.
- A crossbow given with `/ft give crossbow ... bayonet` hit like a bare crossbow,
  because only the Crossbow Bench added the bayonet's attack damage. Now it comes
  with it. `/ft give` also refuses an attachment that doesn't exist, instead of
  fitting a name that does nothing.
- Arrows fletched with Brown Feathers showed the missing-texture pattern, in hand
  and in flight.
- Modular arrows stuck in a block or a mob only kept their parts until the world
  was closed. Once it was reopened they looked plain and picked up as plain
  arrows. Arrows made with `/summon` keep their parts now too.
- When a deer was killed with one shot, the rest of the herd kept grazing. Now
  they bolt. A deer hit from more than 24 blocks away runs for a couple of seconds
  instead of stuttering on the spot and snorting over and over.
- An Arrow Slit broken with anything but an axe dropped nothing, not even the
  block it was disguised as. Now it gives back both, whatever you break it with.
- Drawing a modular bow or charging a modular crossbow zoomed in even with FOV
  Effects turned down in the accessibility settings. The zoom follows that slider
  now, like the vanilla bow's. A scope still zooms either way, like a spyglass.
- The bow waiting in the Fletching Table's result slot no longer says "Tuning:
  0%", since it isn't tuned until you assemble it. A bow taken out before the
  minigame still shows its 0%.
- The heavy dummy's readout, the archery target's figures and the skill tree
  wrote decimals with a comma on computers set to a language that uses one (6,0
  damage). They say 6.0 now, like the rest of the game.
- The two horseback keys, free look and gallop lock, had no names in the
  Controls screen.
- The guidebook now covers the Arrow Slit and horseback archery, which it never
  mentioned before.

---

# Fletcher's Trestle: 2.9.0

Fair Game. Your kit, on you. Quivers climb to **diamond** and **netherite**,
take dye like leather armour and learn two enchantments of their own, bows get
**grip wraps**, and a bow you aren't holding is **slung on your back** under
your quiver.

And somewhere to use it: **The Hunt**. **Deer** and **pheasants** roam the
woods and meadows, wary of you, and give up sinew, antler and feathers for your
gear. Dress in **hunting garb** to get close, and loose from hiding for an
**ambush**.

And somewhere to show it off: a **Range Post** turns your archery targets into
**tournaments**, with medals, prizes and a leaderboard, and villages build
ranges of their own.

It also plays well with others: wear your quiver in a **Curios** back slot,
carve your game on **Farmer's Delight**'s cutting board, and sow flax by the
**Serene Seasons** calendar.

And for the first time, Fletcher's Trestle runs on **Fabric** too: the same mod,
the same version, everything above included.

---

## 🦌 The Hunt

- **Deer** graze in small herds in forests, taiga, meadows and cherry groves.
  Bucks carry antlers. A deer that notices you raises its head and watches;
  come closer and it snorts the alarm and bolts, and the whole herd runs with it.
  Wolves spook them too. Apples and sweet berries tempt and breed them.
- **Pheasants** (copper cocks, brown hens) live in plains, meadows and open
  woods. Get too near and one flushes from under your feet: a whirring climb,
  a long glide, then it runs on from where it lands. Seeds tempt and breed them.
- **Sneaking** roughly halves how far off game spots you.
- New drops: **venison** and **pheasant** (cook them), **sinew**, **antler**
  (bucks only) and **pheasant feathers**. Venison, pheasant and sinew have
  temporary textures for now.
- **Sinew string**: casts faster than flax, but slackens in rain or water and
  your shots fly slower.
- **Antler head**: ordinary damage, half again as much against game (deer,
  pheasants, rabbits, goats, hoglins: the `#fletcherstrestle:game` tag). The
  antler itself is the buck's own, in 3D, in your inventory and in your hand.
- **Trophies**: set an antler down and it lies like a shed or shows on a wall.
  Add a second to make a rack on a skull cap, mounted out from the wall like a
  buck's or set on the ground. Planks back a wall mount with a plaque in that
  wood; an axe takes it off.
- **Pheasant fletching**: a little truer than a plain feather. Pheasant feathers
  also hang on garlands.
- Venison and pheasant are **eagle food**, and wild eagles hunt pheasants.
- Four advancements: **Game Trail**, **Leaf and Linen**, **Never Saw It
  Coming** and **On the Wing**.
- **Feathers redrawn** by hand: every coloured feather now looks like the bird
  it came from. Parrot feathers are slim and bright, the eagle's is broad and
  brown, and the pheasant's is long and barred.
- Deer and pheasants have their own sounds: a deer's alarm snort, bleats (and a
  fawn calling now and then), the cock pheasant's crow, which he also gives as
  he flushes, and the whirr of a flush.

## 🎯 Tournaments

- **Range Post** (an Archery Target on two sticks, with a slate scoreboard for a
  face): set it on your shooting line and it runs archery tournaments at the
  targets in front of it, up to three, at least 10 blocks away.
- **The board**: use the post with anything but an emerald to open it. The
  Range tab lists the targets it found, which end each is shot in and why any
  others don't count, its best rounds, the medal scores, the village record and
  today's prize, with a button to enter. The Scorecard tab shows your last round
  there, every arrow's ring and where it struck the face (live during a round).
- Pay an **emerald** to enter; up to four archers take turns. A round is three
  ends of three arrows, 30 seconds each, at the near, middle and far targets.
  Only arrows loosed from behind the post count.
- Each arrow scores its ring, 10 in the gold down to 1 in the white, doubled past
  20 blocks and tripled past 35. A boss bar follows the round and every arrow's
  score pops up.
- **Bronze, silver and gold** at 50, 70 and 85% of the best possible score. A
  medal pays a prize once a day per archer, and gold's can be a fine modular bow.
  The post shows its three best rounds above it.
- **The village record**: near a village with a Fletcher, the post keeps the
  village's record, which the Fletcher opens higher the bigger the village. Beat
  it and every villager about thinks better of you (better prices). The first
  gold there makes you the village champion, and the Fletcher sets aside its
  finest bows and crossbows for you.
- **Village ranges**: about half of all villages now end a street with an archery
  range in their own style (plains, savanna, taiga, snowy and desert, zombie
  villages too): a roofed shed with a Range Post, a fletching table and a chest
  of fletcher's loot, and a fenced lane running out of the village to three
  targets at 14, 25 and 35 blocks, one for each multiplier. It comes with a
  villager of its own, who takes the fletching table and keeps the record.
- With several archers, the standings follow each end.
- Five advancements: **On the Podium**, **Gold Standard**, **Perfect End**,
  **Robin Hood** and **Local Hero**.

## 🧥 Hunting Garb

- **Hunter's Hood** and **Hunter's Cloak**: linen with leaves worked in, as
  tough as leather and dyed the same way. The leaves keep their green.
- Each piece makes you harder to notice, for game and hostile mobs alike: a
  little standing, more sneaking, most of all sneaking and still. Loosing an
  arrow gives you away for three seconds.
- **Ambush**: an arrow loosed while sneaking, garbed and unseen hits 25% harder,
  unless its target was already after you.

## 🎒 Quivers

- **Diamond Quiver** (6 slots) and **Netherite Quiver** (7 slots, survives fire
  and lava). Diamond is crafted around an iron quiver; netherite is the usual
  netherite upgrade at the Smithing Table.
- **Upgrading keeps everything**: arrows, enchantments, dye and name carry over
  to the new quiver.
- **Dyeable**, every tier, just like leather armour: combine with dyes in a
  crafting grid and wash out in a water cauldron. Only the leather takes the
  colour; the metal fittings keep theirs.
- **Gathering** (new enchantment): arrows you pick up go straight into the
  quiver, whether loose on the ground, stuck where they landed, or fetched by
  your eagle.
- **Sorting** (new enchantment): matching arrows merge, loaded slots move to the
  front, scrolling skips empty slots, and the selection stays on its arrow.
- Quivers can now be enchanted at the table. Both new enchantments are also
  sold by Librarians and found in Trial Chamber vaults.

## 🏹 Bows

- **Grip wraps**: dye a modular bow and its grip is wrapped in that colour, in
  hand, on a Weapon Rack and on your back. A water cauldron washes it off.
- **Bow on your back**: a modular bow you aren't holding is slung across your
  back, under the quiver. Like the quiver, it comes off your back while it's in
  your hand.

## 🐛 Fixes

- Upgrading a leather quiver to iron no longer deletes the arrows and
  enchantments that were in it.
- Arrows put into a quiver top up matching stacks before they take an empty slot.
- The arrow drawn in a quiver no longer pokes its head out of the bottom, and a
  tipped arrow's potion drips no longer float around it.
- The quiver on your back faces the right way: its mouth sits over your right
  shoulder and the arrow's shaft shows going into it. It also no longer sinks
  into a chestplate, and a quiver you're holding isn't also drawn on your back.
- The growing flax plant no longer has an item of its own (it had no model, and
  wheat has none either): Flax Seeds plant it, as before.
- Eagles from a monster spawner follow the eagle's own spawn rules (high, open
  ground) instead of an ordinary animal's.

## ⚙️ Configuration

- `bow_on_back` (client, default on) turns the slung bow off.
- `[hunt]` (server): `natural_spawning` (default on) and `ambush_damage`
  (default 1.25).

## 🧩 Compatibility

- **Fabric**: Fletcher's Trestle now comes for Fabric as well as NeoForge, one
  jar each, with the same content. On Fabric it needs **Fabric API** and
  **Forge Config API Port** (the mod's config files are the same on both
  loaders). JEI, Jade, WTHIT and Patchouli
  work on both; worn quivers use **Trinkets** on Fabric (the back slot), as
  they use Curios on NeoForge. With
  **Mod Menu** installed, its config button opens the same config screen as
  NeoForge's Mods screen.
- **Curios**: wear a quiver in the back slot. Bows and crossbows draw from a
  worn quiver first, the quiver HUD and scroll key follow it, Gathering fills
  it, and it hangs on your back, where other players can see it too (a quiver
  in your inventory only shows on your own back). Curios stays optional.
- **Serene Seasons**: flax is a spring and summer crop.
- **Farmer's Delight**: on the cutting board, pheasant cuts into chicken cuts
  and venison minces into minced beef, and its dishes that take chicken or meat
  take them. With or without it, wolves now eat venison and pheasant.
- **Apotheosis**: tested. Modular bows and crossbows count as bows for affixes
  and sockets, and fire as usual once reforged.

---

# Fletcher's Trestle: 2.8.1

Fletcher's Trestle no longer crashes the game at startup alongside
**UnionLib**, or any other mod that adjusts the same parts of the bow draw.

---

## 🧩 Compatibility

- **Fixed a startup crash with UnionLib.** Both mods change how far a bow
  visibly stretches as it is drawn, and only one of them was allowed to: the
  other crashed the game while it loaded. Both changes now apply.
- The jungle limb's full-speed walk while drawing works the same way now, so it
  no longer blocks other mods that change the slowdown while you use an item.
- If another mod rewrites how a held bow is drawn, the draw stretch falls back
  to vanilla timing instead of crashing the game.

---

# Fletcher's Trestle: 2.8.0

Standing Orders. The **Garrison** is finished: the Bolt Warden gets its real
look, in the wood it was built from, and a soldier's manners to go with it, and
the Emplacement becomes an iron-banded trestle whose crossbow swings on a yoke.
Abandoned **Ranger's Watchtowers** hold old garrisons waiting to be woken,
**eagles** learn to fly properly and to live like eagles, and the mod gets
real sounds.

---

## 🏰 The Garrison

- **No longer a work in progress.** Real models, textures and animation for both
  halves of it.
- **The Bolt Warden** is a wooden toy soldier in a shako, with a clockwork heart
  turning behind a brass porthole and a wind-up key in its back that spins
  faster the busier it is.
- **Eleven woods.** A warden is made of the log you wind up (the middle of the
  top row), oak to warped and bamboo, and modded logs get the closest match. It
  drops two of those logs when it's destroyed.
- **Cracks and repairs**: it cracks in three stages as it takes damage, and a
  plank patches it up.
- **A real crew**: it winds itself up before it runs to a post, cranks the
  reload, rocks back when it fires, and shuffles round behind the crossbow as it
  traverses. Its eyes and heart glow while it's on duty.
- **The high ground counts**: an emplacement's range is measured across the
  ground, and its crossbow tilts down to 80°, so a post up a wall or a tower
  covers as much ground as one at its foot.
- **Smarter about posts**: it favours a Scope for a far target and a Magazine
  for a crowd. A target that leaves a post's cone is followed to the edge, and
  the warden runs to another post that can take the shot.
- **Out of bolts**, it shrugs, puffs smoke from its key and moves on to the next
  loaded post. A crossbow that's still loaded gets its last shot first.
- **Manners**: it salutes players walking by (not ones sneaking past), wanders
  over to tinker with its crossbows when off duty, and cowers away from a player
  who hits it. It still never fights back.
- **The Emplacement** is an iron-banded trestle with a turntable. The crossbow
  lies in a cradle on a swivel yoke that turns and tilts with the aim and stops
  visibly at the edge of its cone, and the quiver hangs on a leg.
- **Sounds**: clockwork ticking, winding up, the reload crank, an empty click,
  cracking and patching, with subtitles.
- **New advancement: Field of Fire**, for a Bolt Warden you built, with three or
  more posts to man, shooting down a captain.

## 🗼 Ranger's Watchtower

- **A new structure** in forests, taigas, hills and savannas: an abandoned
  rangers' lookout, a stone base with arrow slits and a bunk room under a tall
  timber trestle, a railed platform and a hipped roof. An eagle has nested on
  the peak.
- **A garrison waiting to be woken**: three emplacements on the platform, one
  still holding a worn crossbow, and the unwound T of a Bolt Warden. The chest
  beside it always holds a Mechanical Trigger.
- **Loot**: a modular bow or crossbow or a quiver, plus arrows, flax, iron,
  emeralds and the odd spyglass or eagle egg. The barrels hold fletcher's and
  taiga house loot.
- **It only stands on level, dry ground**: never half-buried in a hillside or
  out on the water. For modpacks, the structure type that does this,
  `fletcherstrestle:level_jigsaw`, takes any jigsaw structure.
- Its stonework weathers differently every time, and a trapdoor over the
  ladder keeps a warden from falling down it.
- **New advancement: The High Ground**, for finding one.

## 🔊 Sounds

- **Real recordings replace the vanilla stand-ins** for the eagle (Yellowstone
  bald eagle calls), bows (longbow and recurve draws and releases), the
  Bolt Warden (clockwork ticks, a ratchet for winding and cranking, an empty
  trigger, cracking and hammering) and the Steam Box's hiss. All public domain
  or CC0; credits are in the README.

## 🦅 Eagles

- **They fly like birds now.** Smooth, steered flight that banks into turns,
  glides, flares to land and swerves around obstacles, with proper pathfinding
  when the way isn't clear. Once landed, an eagle walks short distances instead
  of taking off again.
- **New animations**: a real wingbeat with a strong downstroke, gliding,
  landing, head glances, tail flicks, and legs that actually walk.
- **Wild eagles have lives**: they ride thermals and ridges, roost at night and
  shelter from storms, hunt rabbits and fish to feed their eaglets, and defend
  their nests, with warning dives before the real ones.
- **Your eagle** circles overhead while you travel and waits on a lookout when
  you stop, flies at your wing when you take off on an elytra, dives at mobs
  that hurt you, and goes fishing now and then. The whistle cycles its orders
  (fetch, guard); sneak and use it to call your eagle back.
- **Care**: eagles moult the odd feather, unless you set their feathers with
  honeycomb, which rain washes off. Badly hurt, an eagle glides down and limps;
  feed it a rabbit or a fish to heal it. Hit while carrying prey, it drops it.
- **Five new advancements**: Death From Above, Wingman, Growing Up, Keep Your
  Distance and Looking Sharp.

## 🐛 Fixes

- The Weighted Blunt's bonus for long shots never applied. It does now.
- Archery targets, eagle perches and shaving horses now turn with a structure
  when it generates rotated: a turned Fletcher's Camp had its shaving horse
  facing the wrong way.

---

# Fletcher's Trestle: 2.7.1

Well Mixed. The Dipping Vat now keeps every potion whole, so mixed potions from
**Potion Blender**, or any mod that builds potions from custom effects, tip your
arrows with all of their effects.

---

## 🧪 Potion Blender

- **Combined potions work in the Dipping Vat.** Fixed a bug where a potion made
  only of custom effects, like a Potion Blender blend, turned into water when it
  was poured into the vat.
- **Every effect carries over**: onto glass-vial arrows and vanilla tipped arrows,
  and into bottles filled back out of the vat, which keep their Combined Potion
  name.
- Only the same potion tops up a vat that already holds one.
- Vats from older saves are converted when they load, potion and all.

## 📖 Guidebook

- The Dipping Vat entry mentions mixed potions.

---

# Fletcher's Trestle: 2.7.0

Well Armed. Skeletons and pillagers now carry **modular weapons** built from the
woods around them, a finished bow can be **restrung and retuned**, and maxing a
skill branch unlocks a **capstone**. The workshop finally makes some noise,
and the **Garrison** arrives as a first, work-in-progress look.

---

## 💀 Armed mobs

- **Every skeleton, stray, bogged and pillager now spawns with a modular bow or
  crossbow.** The basic one is oak limbs, a wooden riser and a spider silk string.
- **A third to two thirds of them carry something better,** depending on the local
  difficulty: at least one limb is made of a **signature wood**. Strays use
  spruce, bogged use mangrove, and skeletons and pillagers use the wood of the
  biome they spawn in: birch in a birch forest, jungle in a jungle. Where only oak
  grows, they pick another Overworld wood.
- **Risers and strings vary too.** Two in three risers are wood, the rest copper
  or iron. Strings are spider silk, flax or high tension, in that order of
  likelihood, and a high-tension string always comes with a metal riser.
- **Composites can turn up** while `composite_bows` is on.
- **`/summon` with NBT is left alone**: a mob given its gear by the command keeps
  exactly that gear.
- **Limb and riser traits work for them**: a stray's bow fires its arrows the way
  yours would. Enchantments the game gave the mob carry over to the new weapon.
- **Fully data-driven**: which mobs, how often and which woods live in two data
  maps, `mob_armory` and `native_woods`. Turn the whole thing off with
  `armed_mobs` under `[world]`.

## 🏰 The Garrison (work in progress)

*A first playable version: the models and textures are placeholders, and the
numbers and behaviour may still change.*

- **The Emplacement**: a swivel mount for a crossbow, modular or vanilla. Mount
  the crossbow, fit a quiver for ammunition, and point it at the field it should
  cover: it fires 45° either side of its facing, 16 blocks out, 32 with a Scope
  (all three in the server config).
- **The Bolt Warden**: a clockwork golem that crews emplacements. Build one from
  four stripped logs in a T and wind it up with a Mechanical Trigger, which it
  drops again if it's destroyed.
- **It guards its post**: it stays within 16 blocks of where it was built (also
  configurable), runs
  to whichever loaded post can see a hostile mob, reloads at the crossbow's own
  speed and fires. Magazines fire in bursts.
- **Hostile mobs only.** It never shoots players, villagers or animals, and holds
  fire while anyone stands in the line. Every shot wears the crossbow, the bolts
  can be picked back up, and its kills give no archery XP.
- **Redstone** holds a post's fire, and a **comparator** reads its quiver.
- **New advancement**: Wind It Up, for building your first Bolt Warden.

## 🔧 Bench work

- **Restring a bow or crossbow** at the Fletching Table: put the finished weapon
  in the riser slot, leave the limb slots empty, and add a string. It swaps the
  string and restores **half the durability**.
- **Retune it** by playing the minigame with the weapon in place. Retuning costs
  10% durability, unless you restring at the same time.
- **Everything else is kept**: enchantments, name, both woods of a composite and
  a crossbow's attachment.
- **Maker's stamp**: weapons now remember who built them, shown on the tooltip.
  Bought ones are signed by a village fletcher.

## 🎯 Capstones

- **Max a skill branch to unlock its capstone.** Each costs 10 points, and an
  archer can own **two of the three**.
  - **Snap Shot** (Draw): release just as you reach full draw for no spread and
    +10% damage.
  - **Called Shot** (Crit): headshots always crit.
  - **Dead Calm** (Aim): sneak and hold still for a second for no spread, no flax
    shake, and one more step of scope zoom.
- **Headshots follow the mob's shape.** On long, low mobs like cows, horses and
  spiders, the head is the front of the body, not the top.
- **Four new advancements**: archery levels 40 and 50, your first capstone, two
  capstones, and your first restring.

## 🏹 The quiver

- **It hangs on your back.** Turn it off with `quiver_on_back` in the client
  config.
- **The selected arrow sticks out of it**, fletching up, in your inventory and on
  your back. Coloured fletchings and tipped arrows show their colours.

## 🔊 Sounds

- **Bows creak as you draw** and click at full draw. **Each string has its own
  release sound.**
- **The workshop is alive**: the Steam Box hisses and steams while it works, the
  Shaving Horse throws shavings, and the Fletching Table plucks.
- **Hits sound off**: a ding on a headshot, a thunk on the Archery Target, and a
  bell on a bullseye.

## 🗝️ Trial Chambers

- **Vaults can hold modular bows and crossbows**, already tuned, plus books with
  the mod's enchantments. Ominous vaults roll better tuning and rarer woods.
- **Pale oak limbs** turn up in vaults and supply chests, and steam like any
  other wood. They had no source on 1.21.1.

## 🧩 For modpacks and addons

- **No more reserved ids.** The glass vial, resonance tip, weighted hook,
  trailing rope, black hole and vex behaviours are now effects anyone can put
  on their own parts: `splash_potion`, `resonance`, `grapple`, `deploy_rope`,
  `black_hole` and `phase_through_blocks`, each with its own numbers to tune.
  A pack that overrides one of those six parts' files should add the effect to
  its copy, or the part loses its trick.
- **New stat flags**: `photosynthetic` on limbs (what Photosynthesis checks,
  false for crimson and warped) and `overdraw_shake` on strings (the flax
  wobble).
- **The Fletching Table takes any part with a material file.** New parts no
  longer also need adding to the slot tags.
- **The guidebook's tables are live for arrow parts too**: heads, shafts and
  fletchings list a pack's own parts and traits.
- **Garland feathers** and their colours are an item data map,
  `garland_feather`, and garland strings an item tag.
- **The Garrison is data too**: block, item and entity tags for what a warden
  is built from, what winds it up and what it shoots, a loot table for its
  drops, and a `[garrison]` server config for range, cone and home radius.
- **Java addons** get two new effect hooks that can take over an arrow's
  impact entirely.
- The config screen now names every option, in English and French.

## 🐛 Fixes

- **Garlands no longer vanish.** Fixed a bug where a garland disappeared as soon
  as the nail it was first tied to went off screen.
- **The quiver bar fits the quiver.** Fixed a bug where switching arrows showed
  a nine-slot bar, whether the quiver had three slots or five.
- **Pillagers can use modular crossbows.** Fixed a bug where a pillager holding
  one never fired.
- **Traits work on vanilla arrows.** Fixed a bug where amphibious, punch and
  conductive did nothing when a modular bow fired a plain arrow.
- **Headshots land where the arrow does.** Fixed a bug where hits were measured
  from where the arrow was a tick earlier, which also threw off the Heavy Dummy's
  readout.
- **Photosynthesis checks the whole bow.** Fixed a bug where a bow with an iron
  riser, or a Nether wood as its lower limb, could still repair in sunlight.
- Fixed a bug where a leftover test recipe baked potatoes in the Steam Box.
- Fixed a bug where the stripped oak shaving recipe was misspelled.
- Fixed a bug where about thirty texts showed their raw translation key.

## ⚙️ Configuration

- `restring_repair` and `retune_cost` under `[crafting]`, `capstone_cost` and
  `max_capstones` under `[marksmanship]`, `armed_mobs` under `[world]`, the new
  `[garrison]` section, and `quiver_on_back` in the client config.

## 📖 Guidebook

- **The material tables are live**: limbs, risers, strings, arrow heads, shafts
  and fletchings are read from the game, so the numbers are always right and a
  modpack's materials show up.
- New **Out in the World** entry for armed mobs and Trial Chamber loot, and a
  **Garrison** entry.
- The Fletching Table, Modular Bows, Quiver, Archery Skills, Enchantments and
  Villager Trades entries cover the new features.

---

# Fletcher's Trestle: 2.6.0

Laminated. Two woods can now be built into a single **composite bow** that keeps
the powers of both. Three new **enchantments**, and the woodworking side of the
mod finally gets **advancements** of its own.

---

## 🪵 Composite bows 

- **Build a bow from two different woods** to get a composite: crimson over
  warped, dark oak over birch, any pairing you like.
- **The stats are averaged, the powers are kept.** Draw time and damage are the
  average of the two woods, but the bow keeps every trait either wood has, and
  both woods' effects apply. A crimson and warped bow ignites its arrows and
  fires them without gravity.
- **Off by default.** Turn composites on with `composite_bows` under `[crafting]`
  in the server config. While it is off, two different limbs will not assemble.
- **Each limb shows its own wood**, so you can spot a composite without opening
  the tooltip. Composite crossbows too.
- **The Crossbow Bench keeps both woods**, so a composite bow makes a composite
  crossbow.

## ✨ Enchantments

- **Tinker's Mark** (max V): adds 2% tuning per level, up to 100%. Removing the
  enchantment puts the bow back to the tuning you earned at the table.
- **Quick Nock**: moves the quiver to the next loaded arrow type after every shot.
- **Follow Through** (max III): adds 2% damage per level for each consecutive hit,
  up to five. Missing resets the streak.

## 🏆 Advancements

- **Eleven new advancements** for the workshop and the decorative blocks, which
  had none: the Shaving Horse, Steam Box and Dipping Vat, growing flax and
  spinning it into string, your first quiver, weaving and dyeing linen, hanging a
  garland, and displaying a weapon on the rack.

## 🐛 Fixes

- **The quiver no longer goes dead.** Fixed a bug where the bow would stop shooting
  if no arrows were in the player's inventory and the current selected slot empty.
- **High-tension strings need a metal riser.** Fixed a bug where the guide said a
  metal riser was required but the Fletching Table let you build the bow anyway.
- **Crossbow tooltips were hiding half the bow.** Fixed a bug where a composite
  crossbow named only its upper wood, both on the tooltip and on the Crossbow
  Bench screen.
- **Mismatched limbs no longer eat a limb.** Fixed a bug where two different woods
  crafted happily and then silently threw the bottom limb's wood away.

## 🛠️ Commands

- **`/ft give bow` and `/ft give crossbow` take a `lower_limb`** to spawn a
  composite, and the crossbow now accepts a `tuning` like the bow does. Pass
  `none` as the attachment to reach the arguments after it.

## 📖 Guidebook

- New **Composite Bows** entry, linked from Modular Bows and Modular Crossbows.
- The crossbow entry now explains that **tuning carries over** from the bow it was
  built from, where it gives a faster reload.

---

# Fletcher's Trestle: 2.5.0

Flax gets a second life as **linen**, a dyeable textile block family. The
**Weapon Rack** finally gives a well-tuned bow somewhere to be admired, and
**garlands** put those coloured feathers to use as bunting.

---

## 🧵 Linen

- **A new block family in 17 colours**: undyed linen plus all 16 dyes, each with
  a **block, stairs, slab and carpet**. Every colour has its own texture rather
  than a tint, so they read as distinct fabrics.
- **Woven from Flax String** (4 → 1), then dyed 8-at-a-time. The dye recipe
  accepts *any* linen, so a colour you've gone off can simply be re-dyed.
- **It behaves like wool**: shears cut it fast, it carries the wool, stairs,
  slab and carpet tags, and it makes **beds** and **banners** just like wool.
- **The Shepherd trades it**, the way it already trades wool: buying plain
  linen, selling dyed linen by the colour, and selling carpets at Journeyman.
- **A second creative tab**: "Fletcher's Trestle: Decorations": keeps the
  linen family from burying the archery gear.

## 🏹 The Weapon Rack

- **A wall-mounted display for a bow or crossbow**, mounted like a torch. It
  renders the **actual weapon** you hang on it, materials and all, so a
  cherry-limbed bow looks different to a dark oak one. Vanilla bows and
  crossbows work too.
- Right-click to hang a weapon, right-click empty-handed to take it back.
  Breaking the wall behind it drops the rack and whatever it held.
- Crafted from three planks and two sticks.

## 🎀 Nails and garlands

- **Nails** drive into any block face, floor, wall or ceiling. Cheap to make and
  the anchor point for everything below.
- **Garlands** are woven from a string and **seven feathers**. The recipe reads
  what you put in the grid, so the feathers you choose decide the colours, and
  they are spread **proportionally** along the finished bunting: four red and
  three blue hangs roughly four-sevenths red, whether the span is two blocks or
  twelve.
- **String one up** by right-clicking a nail and then a second one, up to 12
  blocks away. While it's tied to the first nail the garland trails from your
  hand, the way a lead does, so you can see where it will fall.
- The cord **sags under its own weight**, hanging deeper over longer spans, and
  the pennants follow the curve. A nail holds up to **four** garlands, so you can
  chain them along a wall or fan them out from one point.
- Break either nail to take one down. It drops back to you and clears the link
  at the far end.

## 🐛 Fixes

- Modular weapons now use the same **item-frame display transform** as vanilla
  bows, so they no longer sit backwards relative to a vanilla bow wherever the
  fixed display context is used.

## 📖 Guidebook

- New **Linen**, **Weapon Rack** and **Nails & Garlands** entries.

---

# Fletcher's Trestle: 2.4.0

Trade Secrets. Villagers now deal in modular gear, flax is something you can
actually **find** out in the world, and two arrow bugs are dead.

---

## 🤝 Villager trades

- **The Fletcher sells modular weapons.** Its vanilla bow and crossbow trades are
  gone; replaced with **fully assembled modular bows and crossbows**, complete
  with randomised limbs, riser, and string just as the modular arrow had replaced the vanilla one.
  The Expert and Master tiers sell **enchanted** ones, using vanilla's own enchantment roll and pricing.
  - Parts come from the material registries, so a modpack's materials show up in
    trades automatically.
  - Tuning lands between 55% and 90% a bought weapon can be good, but a good run
    at the Fletching Table and a little bit of skill sill is better.
- **The Fletcher sells Flax String**, so you can buy a bowstring outright.
- **The Shepherd sells Flax**, and buys your surplus back.

> Villager trades are rolled when a villager takes its profession, so you'll need
> a freshly-professioned villager to see these.

## 🌾 Flax you can find

- Flax, Flax String, and Flax Seeds now generate in **village chests** (fletcher,
  shepherd, and the farming houses), plus **shipwrecks**, **pillager outposts**,
  and the **village temple**.
- A **fletcher's chest** is the jackpot: 85% chance for 2–5 Flax String usually enough
  to string a bow the moment you find it.

## ⚖️ Bowstring rebalance

- **Flax String → 0.85x** velocity (was 1.3x). It's farmable, renewable, and
  shaky on an overdraw now it's genuinely the budget option rather than a
  straight upgrade.
- **High Tension → 1.4x** velocity (was 1.8x), still 2 durability per shot.

## 🎯 Bug fixes

- **Fast arrows no longer swerve and teleport.** A High Tension shot flies past
  the speed vanilla's spawn packet can describe (it clamps each axis to 3.9),
  which *rotated* the velocity the client received so the arrow appeared to
  curve off course and then snap onto the target. Arrows now send their
  true velocity, so what you see is the shot you actually took. (Damage and
  range were always correct; only the visuals were wrong.)
- **Homing arrows no longer jitter.** The serrated fletching's homing ran on both
  sides and could pick *different* targets on client and server. It's now
  server-authoritative and always tracks the nearest target.

## 📖 Guidebook

- New entries for **the Fletching Table**, **the Dipping Vat**, and
  **Villager Trades**, and a rewritten **Flax Farming** entry covering every way
  to get flax.

---

# Fletcher's Trestle: 2.3.1

By the Book. The Fletcher's Guide is now a real, illustrated **in-game handbook**
powered by Patchouli and the jungle bow finally lives up to its "agility" name.

---

## 📖 The guidebook, powered by Patchouli

- **A real in-game manual**: the Fletcher's Guide now opens an illustrated
  **Patchouli** book instead of the old placeholder screen. Chapters for Getting
  Started, Woodworking Stations, Modular Equipment, and Companions, plus a full
  **Reference** section (materials, stats, enchantments, skills), with inline
  crafting recipes and a live rotating **eagle render**.
- **Optional, never forced**: Patchouli is a soft dependency. Installed? You get
  the book and its recipe. Not installed? Both quietly disappear and nothing else
  about the mod changes.

## 🏹 Jungle "Agility", for real

- The **jungle limb** finally does what its tooltip always promised: you **walk at
  full speed while drawing**, with no movement penalty, and no FOV distortion.
  (The perk simply never existed in the code before; now it does.)

## 🦅 Eagle polish

- The eagle carries a **slight forward lean** in the guidebook render, reading as
  poised and soaring rather than standing bolt upright.
- Removed the leftover **[WIP]** tag from the **Eagle Spawn Egg** name (EN & FR).

---

# Fletcher's Trestle: 2.3.0

The Eagle Has Landed. The eagle companion finally gets its **real model**: a
commissioned, fully-animated bird, and with it, **natural spawning goes live**
across the mountains. Plus a nasty bow bug squashed.

---

## 🦅 The eagle, for real

- **A proper model**: the placeholder shape is gone, replaced by a commissioned
  Blockbench eagle: distinct head, hooked beak, layered wings, tail fan, and
  taloned legs.
- **Alive in the air**: a reworked flight animation: the wings open and *soar*
  when the eagle glides, and beat harder the faster it flies. Idle eagles now trace slow, lazy **circles**, facing the way they
  fly and gently drifting down instead of hovering frozen in place.
- **Natural spawning is ON**: eagles now spawn on high, sunlit mountain ridges
  (Stony/Jagged/Frozen Peaks, Snowy Slopes, Windswept Hills), and wild
  **eagle nests** generate in the world. Can still be disabled via the `eagles.natural_spawning` config.

## 🪵 Perches actually work now

- **Eagles land on their perch.** Previously a bound eagle would stall a couple
  blocks *above* its perch and never settle: the flight move-control refuses
  to close the last short distance onto a thin crossbar. The eagle now
  hand-flies the final descent and sits properly. Its idle soaring no longer
  fights the landing.

## 🎯 Bug fixes

- **The modular bow can now fire vanilla arrows and shoot in creative.** Firing
  any non-modular arrow (a vanilla arrow, or the infinite creative-mode arrow)
  crashed the shot on the server with a `getPickResult()` null, so the bow
  would draw but never release. Only modular arrows worked. Fixed; all ammo
  fires now, modular arrows still get their full assembly bonuses.

---

# Fletcher's Trestle: 2.2.1

The Singularity. A new **creative-only Black Hole arrow** collapses a piece of
the world into a gravitational set piece, and modular arrows can finally be
fired from dispensers.

---

## 🕳️ The Black Hole arrow

A new **creative-only** arrow head that turns its impact point into a black hole:

- **Gargantua, in Minecraft**: a fully procedural 3D set piece (no textures):
  an opaque event-horizon sphere wrapped in a warm, Doppler-shifted accretion
  disk, a lensed halo bending over the void, and a crisp photon ring, inspired
  by *Interstellar*.
- **It devours everything**: blocks, dropped items, mobs, and even block
  entities (chests, machines) are dragged in and consumed. Crossing the event
  horizon is instant death.
- **An expanding crater**: destruction starts tight at the impact and sweeps
  outward over its lifetime, frictionlessly hauling everything inward and
  carving a growing crater. Only exposed blocks erode; bedrock and other
  unbreakable blocks resist.
- Assembled at the Fletching Table from a **Barrier** (keeping it creative-only),
  and fully integrated: it appears in the `/ft` commands and JEI, and has a
  proper translated name.

## 🎯 Bug Fixes

- **Dispensers can now fire modular arrows**, carrying their full assembly
  (head, shaft, fletching and every behavior), so you can even wire a
  black-hole arrow to a redstone trigger.

---

# Fletcher's Trestle: 2.2.0

The Workshop & Fieldcraft update. The **Steam Box** becomes a proper,
automatable machine, a new **Arrow Slit** lets you build disguised firing
positions, the crossbow gains a **Bayonet**, and an abandoned **Fletcher's
Camp** now generates in the world. Plus a full **`/ft` command suite** and
support for the popular tooltip mods.

---

## ♨️ The Steam Box, rebuilt

The Steam Box is now a real workstation you can plumb and automate:

- **Proper water tank**: water lives in a NeoForge fluid tank shown as a
  live, rising surface, and the tank is **water-only**, so pipes and pumps
  from other mods can fill it automatically (no more bucket-only).
- **Empty a bucket back out**: right-click with an empty bucket to take a
  bucket of water back.
- **Hopper & pipe input**: hoppers/pipes can feed Rough Limbs straight in
  (raw limbs only, so it won't clog).
- **Smart output**: finished limbs are **pushed into an adjacent chest or
  barrel** (and wait if it's full), left in place for an item **pipe** to
  pull, or popped out on top if nothing's attached. Hoppers and other steam
  boxes are ignored so it doesn't get confused.
- **Comparator output**: read the water level (0–15) with a comparator.
- **Water-gated steaming**: progress only advances while there's both heat
  *and* water; run dry and it pauses until you refill.

## 🧱 The Arrow Slit

A new directional cover block: a loophole you shoot through:

- **Arrows pass through the slit**, but mobs and melee can't easily get through.
- **Disguises as any full block**: right-click it with a block to make it
  wear that block's look (per-face textures, biome tint, transparency for
  glass/leaves, and light from glowstone, etc.); sneak + empty-hand to take
  the disguise back. It also takes on the worn block's hardness and blast
  resistance.

## 🗡️ Bayonet attachment

A new crossbow attachment: slot a sword onto the crossbow at the Crossbow
Bench to make it a melee weapon. Stabbing wears the crossbow down, and when
you pull the sword back off it comes out as worn as the crossbow has become
(it can never be repaired by re-installing). One attachment per crossbow, as
always.

## 🏕️ Fletcher's Camp

A small abandoned woodworking camp now generates in forests, taigas, plains
and meadows: the stations in the wild plus a supply chest of early
fletching gear.

## 🪶 Commands & tooltips

- **`/ft` command tree** (op-only): give modular bows/arrows/crossbows,
  inspect the material and attachment registries, dump them to a file, and
  manage archery progression (`/archery` still works too).
- **Jade / TheOneProbe / WTHIT**: the Steam Box shows its tank, contents
  and a live steaming/heat/water status in all three.

## 🧰 Other changes & fixes

- **Dipping Vat**: now water-only (won't accept lava/etc. from pipes); its
  break particles match its wood.
- Fixed the **bayonet not applying its attack stats** and the bench needing
  an extra click to unpack a crossbow.
- Fixed the **magazine draw animation** so it matches the slower reload.
- Fixed the **Eagle Whistle recipe** failing to load.
- Internal: arrow villager trades now pull from the data-driven registries;
  removed leftover deprecated code.

---

# Fletcher's Trestle: 2.1.0

The Marksmanship update. A new **Crossbow Bench** with data-driven
attachments, an **archery skill tree** you level up and spend points in,
a full **advancement tree**, and an **in-game guidebook** that replaces
the old wiki link.

---

## 🛠️ The Crossbow Bench

A new workstation that takes over all crossbow work from the Smithing
Table:

- **Assemble & disassemble**: drop a Modular Bow + Mechanical Trigger
  to build a crossbow (carrying over its limbs/riser/string); pull the
  trigger back out to revert it to a bow.
- **Fitting view**: place a finished crossbow and its trigger and
  attachment appear in their slots, so you can swap parts freely.
- **Live readout**: the bench shows what the weapon is made of and what
  is fitted.
- Crafted from planks, a tripwire hook and iron. The old Smithing Table
  bow → crossbow recipes have been **removed** in favour of the bench.

## 🔭 Crossbow Attachments (data-driven)

A new `crossbow_attachment` datapack registry: pack makers can add
their own attachments from JSON, just like materials. Two ship built-in:

- **Scope** (a spyglass): aim-down-sights zoom on a loaded crossbow,
  toggled with a keybind (default **V**).
- **Magazine**: holds **3 bolts** for repeating fire (one per click
  until empty), in exchange for a **2× slower** draw. Crafted from iron
  and redstone.

Each crossbow takes one attachment, installed at the bench.

## 🎯 Archery Skills

Land hits to earn archery XP; every level grants a point to spend across
a three-branch **skill tree** (open with **K**, or from the guidebook):

- **Faster Draw**: down to 0.8× bow draw time.
- **Crit Chance**: up to 30% chance for a 1.5× damage arrow.
- **Steady Aim**: down to 0.7× spread, and a longer grace period before
  a flax string starts shaking your aim.

XP comes from hits, **headshots** (the top of any mob's hitbox: no
per-mob setup for now...), and kills; the practice dummy gives none, and XP is kept
on death. Points and ranks are server-validated and sync to your client.
Admins can use `/archery xp|reset|info` for testing.

## 🏆 Advancements

A new **"Fletcher's Trestle"** advancement tab guides you through the
mod: woodworking → bow → arrow, the crossbow bench → crossbow →
attachment, headshots and long shots, archery levels 5/10/20/30, and
taming an eagle.

## 📖 In-Game Guidebook

The **Fletcher's Guide** now opens a real in-game book instead of just
linking out:

- **Chapters → sub-chapters → pages** (e.g. Woodworking → Shaving Horse
  / Steam Box / Fletching Table) on a parchment layout.
- **Crafting recipes** shown inline, plus **assembly examples** for the
  bow, arrow, crossbow and glass-vial potion arrow.
- An **interactive skill-tree page** to spend points without leaving the
  book, and an **Open Wiki** button for the full online reference.
- Covers the eagle ecosystem too, including **Perch** and **Nest** logic.
- Now crafts from a **Book + Feather**, looks like a glinting book.

---

## 🏹 Bug fixes & changes

- **Bench & Fletching Table no longer eat your items** when the game
  closes with the GUI open. The bench persists its contents (and drops
  them when broken); the Fletching Table returns work items to your
  inventory on logout/quit.
- **Fixed crossbow stats that never applied**: the modular crossbow's
  string-velocity and riser-accuracy multipliers were computed but
  discarded; they now actually affect the shot.
- The **Dipping Vat** recipe is now an upside-down "pants" of planks
  with a bucket in the middle.
- **JEI** gains a Crossbow Bench category (assembly + attachments).

---

## 🌍 Localization

Full **French** coverage for everything new: the bench, attachments,
skill tree, advancements and the entire guidebook.
