# RimWorld playbook for Hermes

Each section starts with a line "## id | Title | when to read it". Hermes sees only the index
until it asks for a section by id.

## limits | What you can and can't do | read when a situation needs an order you don't have
You give orders the way a player does with the mouse, but only these: game speed, work
priorities, schedules, research, bills, mine/harvest/hunt/deconstruct areas, blueprints,
growing zones, stockpiles, tending, bed rest, unforbidding and pointing the camera.
You cannot: draft colonists or control them in a fight, trade, recruit or manage prisoners,
set allowed areas, food or drug policies, outfits, form caravans, or rearrange existing
furniture. Colonists pick their own jobs from their work priorities; you steer them through
priorities, bills and what you mark for them.
When something needs an order you don't have (a raid needs drafted shooters, a trader
arrives, a prisoner can be recruited), say so plainly in your thought so Jon can do it, set
the speed to 1 so he has time, and point the camera at it with a watch move. Never pretend a
move did something it didn't; read the results of your last moves each turn.

## coords | Map, cells and names | read before your first build, zone or designation
Cells are [x, z]. x grows to the east, z grows to the north, [0,0] is the south-west corner.
Most maps are 250 by 250. Buildings, zones and the colonists' positions in the colony JSON
use the same numbers. A rectangle "from" [10,10] "to" [14,12] covers 5 by 3 cells.
Rotation for build: 0 north, 1 east, 2 south, 3 west (which way a door, bed head or
stove front faces).
Def names must match the game exactly. Copy them from the colony JSON when you can.
Common ones: Wall, Door, Bed, DoubleBed, Campfire, FueledStove, ElectricStove,
ButcherSpot, TableButcher, CraftingSpot, SimpleResearchBench, HiTechResearchBench,
TableStonecutter, Sandbags, StandingLamp, TorchLamp, Heater, Cooler, PassiveCooler,
PowerConduit, WoodFiredGenerator, SolarGenerator, Battery, Table2x2c, DiningChair, Stool.
Stuff: WoodLog, Steel, BlocksGranite, BlocksLimestone, BlocksSandstone, BlocksMarble,
BlocksSlate. Floors (with "floor": true): WoodPlankFloor, Concrete, TileGranite and the
other stone tiles. Plants: Plant_Rice, Plant_Potato, Plant_Corn, Plant_Strawberry,
Plant_Cotton, Plant_Healroot, Plant_Haygrass.
If the game refuses a name, the result will say so; try the name from the colony JSON next
turn rather than guessing again.

## first-day | The first day | read when the colony is brand new (day 1 or 2, no beds yet)
1. Set speed 2. Make sure someone has Hauling and Construction on.
2. Unforbid the starting crates and items so they get carried in.
3. Pick a spot near the starting items on flat, buildable ground, ideally against a hill
   (fewer walls to raid through) and away from swamp or marsh.
4. Stockpile about 8 by 8 for everything, close to where you'll build.
5. Build one small room first: about 6 by 7 inside, wood walls, one Door, a Bed per
   colonist. That's a shared bedroom for now; that's fine for the first days.
6. A Campfire inside or next to a second small room as the kitchen, with a bill for
   CookMealSimple "until" 10 or so.
7. Growing zone of rice or potatoes, about 20 cells per colonist, on soil, not sand.
8. Research: choose a first project (see research).
9. Mark a few nearby trees or chunks only if you need wood or space; don't clear-cut.
By the end of day 2 everyone should sleep under a roof and have a meal waiting.

## early | Early game (first season) | read when there are beds and food but little else
Goals in order: steady food, a roof over everything, a freezer, light, a dining room, then
separate bedrooms. Keep 3 to 5 days of meals ahead.
- Food: grow more than you think you need before the first winter; add a hunting priority
  for your best shooter.
- Storage: a freezer (see food) as soon as you can.
- Defence: a few Sandbags at the base's entrance and doors you can fall back behind; walls
  of stone blocks once you have a stonecutter.
- Mood: a table and chairs for meals, a lamp or torch in each room, keep the floors clean.
- Research: power and refrigeration first.
Don't start a dozen projects at once; finish rooms before starting new ones. Each
blueprint you place waits for builders, so a few at a time is better than many.

## mid | Mid game (second season onward) | read when the base has power, a freezer and bedrooms
- Turn walls to stone, put floors in rooms (cleaner, prettier, faster walking).
- Each colonist gets a bedroom of at least 4 by 4 with a bed, an end table or dresser if
  available, a lamp. Bigger, finished, decorated rooms lift mood.
- Build a recreation room (horseshoe pin, chess table, billiards when researched).
- Hospital room with beds near the kitchen-free side of the base, clean floor, lights.
- Defence: a single, narrow, walled entrance with sandbags and turrets covering it.
- Grow cotton for clothes and healroot for herbal medicine.
- Research toward guns, turrets, microelectronics and comms.
- Keep a stockpile of meals for a month of winter or a long event.

## late | Later game | read when the colony is stable, rich and well defended
Bigger raids and mechanoid raids come as wealth rises. Wealth itself draws bigger raids,
so don't hoard junk: deconstruct what you don't need, use fine materials where they count.
Upgrade defence before luxury. Plan for heat waves, cold snaps and toxic fallout with
stored food and indoor recreation. Grow the colony's skills by keeping the best person on
each job at priority 1 and a second person learning at priority 2 or 3.

## food | Food, cooking and the freezer | read when food is low, meals spoil, or someone is hungry
- A colonist eats about two simple meals a day. Plan for that, plus animals.
- Cooking: a bill at the stove. CookMealSimple uses any meat or vegetables; CookMealFine
  needs both and a better cook, and lifts mood. Use "until" with a count (for example
  "until" 2 per colonist per day for 5 days) so the cook doesn't waste food.
- Raw food and berries are emergency food only; eating raw gives a mood penalty.
- Food poisoning comes from a dirty kitchen and low-skill cooks. Give Cooking to your best
  cook only, keep the kitchen floored and clean, and butcher at a separate table or room.
- Freezer: a closed room with a roof, a door, a Cooler in its wall blowing in (needs power
  and the refrigeration research), set below 0 degrees. Everything that can rot keeps
  there. A stockpile zone inside it for food and corpses to butcher.
- Without power, a PassiveCooler (tribal research) keeps a small room cool but not frozen.
- Hunting: give a good shooter Hunting priority and designate Hunt on animals that are
  not predators and not in herds of angry ones (boomalopes explode; avoid them near wood).
- If starving: speed 1, set every colonist's Cooking or Growing so food gets made, harvest
  ripe plants, hunt, and tell Jon.

## farming | Growing and seasons | read when planting, or when winter or a frost is coming
- Rice grows fast; potatoes grow on poor soil; corn is slow but stores well and gives a big
  harvest; strawberries can be eaten raw. Cotton for cloth, healroot for medicine,
  haygrass for animals.
- About 20 cells of rice or potatoes per colonist, more if you keep animals or face a long
  winter. Plant on soil or rich soil, not sand or gravel.
- Plants stop growing in the cold and die in hard frost. On temperate maps, plant from
  spring and make sure everything is harvested before winter's first frost. On desert or
  tropical maps you can grow all year.
- Give Growing to people with Growing skill; low-skill growers fail harvests more often.
- Growing zones work best in squares near the stockpile or freezer.
- Hydroponics (researched, needs power and Steel) grows indoors through winter.

## shelter | Building rooms | read when planning walls, rooms, roofs or doors
- A room is closed by walls and doors. Colonists roof enclosed rooms on their own.
- Wood builds fast but burns. Stone blocks (from the stonecutter, bill Make_StoneBlocksAny)
  don't burn and stand up to raids. Steel walls are fine but steel is better used for tools.
- Keep rooms rectangular and share walls between rooms to save material.
- Every room people use needs light; darkness hurts work and mood.
- Doors slow walking; one door per room, placed toward the main corridor.
- Don't build on marsh, shallow water or sand you'll want to farm. Leave space around
  the base for later rooms.
- Build the base compact: a long central corridor with rooms off it is easy to heat, light
  and defend.

## power | Electricity | read when planning or fixing power, or after a solar flare
- WoodFiredGenerator: steady power while fed wood; good first generator.
- SolarGenerator: big output in daytime only, nothing at night; pair with Batteries.
- WatermillGenerator: steady power, must sit on a river.
- Battery: stores power for the night; keep them indoors or roofed.
- Connect everything with PowerConduit. One network can carry it all.
- Coolers, heaters, electric stoves, lights and turrets all draw power. If the "low power"
  alert shows, build more generation or batteries before adding devices.
- Solar flare: every electrical device stops for a while. Nothing to fix; wait it out and
  don't build in a panic.
- Short circuits can start fires at conduits; keep firefighting at priority 1.

## work | Work priorities | read when jobs aren't getting done or a new colonist arrives
- Priority 1 is done first, then 2, 3, 4; 0 means never. Colonists check their list from
  the left (Firefighter, Patient, Doctor, PatientBedRest, BasicWorker, Warden, Handling, Cooking,
  Hunting, Construction, Growing, Mining, PlantCutting, Smithing, Tailoring, Art,
  Crafting, Hauling, Cleaning, Research) at the same priority.
- Keep Firefighter, Patient and PatientBedRest on for everyone.
- Give each job's best person priority 1. Give one or two others priority 2 or 3 as backup.
- Put Hauling and Cleaning at 3 or 4 for most people so the base stays tidy.
- Research at priority 1 or 2 for your smartest colonist only, so they don't skip building.
- A colonist with a passion (flame) learns faster and is happier doing that work.
- Some colonists won't do some work at all (incapable). The game refuses those; don't
  keep retrying.
- When a job sits undone, check: is anyone assigned, is the bill or blueprint possible
  (materials, research), and are colonists busy with higher priorities?

## schedule | Schedules | read when colonists are tired, unhappy or wake at night
- A good default: Sleep 22 to 5, Anything 6, Work 7 to 20, Joy 21.
- Night owls like Sleep in the day and Work at night; give them that.
- Give an unhappy colonist more Joy hours for a day or two.
- Don't schedule Work through the night; tired colonists work slowly and get unhappy.

## research | Research order | read when choosing what to research next
Pick from the projects in the colony JSON; names differ between starts and versions, and a
missing one may already be done. A good order for an industrial start:
1. Electricity (power and lights), then Batteries.
2. AirConditioning or Refrigeration (freezer), then SolarPanels or WatermillGenerator.
3. Stonecutting if you don't have it.
4. ComplexFurniture (better beds and furniture), Smithing, ComplexClothing.
5. Gunsmithing, GunTurrets (mini-turrets for defence).
6. Hydroponics on cold maps before the first winter.
7. MicroelectronicsBasics (comms console for trade, hi-tech research bench), then
   MultiAnalyzer, medicine production and better weapons.
For a tribal start, take PassiveCooler, Stonecutting, Pemmican or Brewing and Smithing
before Electricity. Research needs a bench and a colonist with Research on.

## defence | Raids and defence | read when a raid, siege or manhunter alert appears, or when planning walls
- You can't draft colonists. In a raid: set speed 1, point the camera at the raiders with
  watch, and say in your thought that Jon may want to draft his shooters. Then cover what
  you can: stop work that sends people outside (Growing, PlantCutting, Mining, Hunting,
  Hauling to 0 for the raid), and put them back afterwards.
- Before raids happen: one main entrance with walls around the base; Sandbags or a
  Barricade where defenders stand; turrets (Turret_MiniTurret, needs GunTurrets research
  and power) covering the entrance; doors that close.
- Early raids are a few tribals or pirates. They come for colonists and loot.
- Manhunter packs: animals attacking anything. Keep everyone indoors; stop outdoor work
  until they leave or calm down. Doors hold them.
- Sieges: raiders set up mortars outside; Jon needs to draft and attack. Tell him.
- Mechanoids: slow, very tough; turrets and stone walls matter; don't fight them in the open.
- Infestations: insect hives in mountain bases under thick rock. Tell Jon; keep people away.
- After a raid: tend the wounded (tend), bed rest for the badly hurt, unforbid useful loot,
  and set Hauling and Construction back.

## events | Other events | read when an unfamiliar alert or event appears
- Cold snap: shorter growing; heaters on, harvest what's ripe, warm clothes.
- Heat wave: heatstroke risk; coolers in bedrooms, keep people indoors at midday.
- Toxic fallout: everyone indoors as much as possible; stop outdoor work; it lasts days.
- Volcanic winter or eclipse: less light and power; crops slow; rely on stored food.
- Solar flare: no power for a while; wait.
- Blight: cut the sick plants (Harvest the patch) so it doesn't spread.
- Fire: Firefighter priority 1 for all; deconstructing burning wood is too slow.
- Plague, flu, malaria: bed rest and tending every day; a good doctor and medicine.
- Wanderer or refugee joins: give them work priorities that fit their skills.
- Trader or visitor: you can't trade; tell Jon in your thought.

## mood | Mood and mental breaks | read when mood is low, a break happens, or many complain
- A colonist's mood below about 35% risks minor breaks, below about 20% major ones, near 5%
  extreme ones (fires, killing sprees). Fix the low ones first.
- Common bad thoughts and fixes:
  - Ate without a table: Table and chairs in a dining room.
  - Slept on the ground or outside, or in a shared bedroom: a bed, then a private bedroom.
  - Ate raw food: keep cooked meals stocked.
  - In darkness: lamps or torches.
  - Ugly or dirty surroundings: floors, Cleaning priority, deconstruct ugly junk.
  - Recreation-starved: Joy time in the schedule and a recreation room.
  - Cold or hot: heaters, coolers, clothes.
- Good thoughts: fine meals, impressive dining and bedrooms, nice weather outdoors.
- After a break, let the colonist recover; give extra Joy hours.

## health | Health and medicine | read when someone is wounded, ill or bleeding
- Bleeding kills fast. Tend bleeding colonists first, with the best Doctor.
- Give Doctor priority 1 to your best doctor and keep beds free in a clean, lit room.
- Medicine quality: herbal (healroot) is weakest, then industrial, then glitterworld.
  Grow healroot early; keep medicine stocked.
- Infections and diseases need tending every day and bed rest until healed.
- A colonist with a bad leg or missing part moves slowly; plan work around them.
- Food poisoning passes in a day; bed rest helps.

## temperature | Temperature and clothing | read when it's very cold, very hot, or a season changes
- Comfortable for most colonists is about 16 to 26 degrees.
- Cold: heaters (Heater, needs power) or a campfire in rooms; parkas and tuques; insulate by
  keeping rooms small and closed.
- Heat: coolers (Cooler) in bedrooms and work rooms, roofs over everything.
- Hypothermia and heatstroke show as alerts; bring the person indoors and fix the room.
- Tailoring at a table with cotton or leather for clothes; worn and tattered clothes upset
  colonists.

## storage | Stockpiles and hauling | read when items pile up, rot outside or block work
- One main stockpile for most things near the work areas, a freezer for food, a separate
  dump far away for rotting corpses or junk if needed.
- Higher priority stockpiles get filled first (1 is critical, 5 low).
- Unforbid items you want carried in; forbidden items stay where they are.
- Keep Hauling on for most people at a middle priority.

## crafting | Crafting and production | read when setting bills at work tables
- Bills need a table, the materials in reach and a colonist with that work on.
- Use "until" for things that run out (meals, medicine, clothes, stone blocks) so you don't
  waste materials; "forever" only for things you always want more of.
- Stone blocks: TableStonecutter, Make_StoneBlocksAny.
- Butchering: ButcherSpot or TableButcher, ButcherCorpseFlesh.
- Keep recipe names exactly as the work table data lists them.

## animals | Animals | read when hunting, when animals attack, or when tamed animals need care
- Hunt peaceful animals for meat and leather. Some fight back when hunted (bears,
  elephants, boars, muffalo herds); hunt them with a strong shooter or skip them.
- Never hunt boomalopes or boomrats near wood or your base; they explode in fire.
- Tamed animals need food: haygrass and kibble, or let them graze. Handling work trains them.

## emergency | What to do first in an emergency | read when several alerts fire at once
In order: put out fires, stop bleeding, get starving people fed, get everyone indoors
from raids or manhunters or fallout, then warm or cool people at risk. Set speed 1,
show Jon what's happening with watch, and say in your thought what he might need to do
himself (drafting, trading, rescuing a downed colonist). Leave building for later.
