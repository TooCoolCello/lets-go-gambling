# Let's Go Gambling! — Game API

`api_version`: **2.7.0** (`com.letsgogambling.api.LetsGoGamblingApi.VERSION`)

**Terms for addon authors.** This API and the Coin Flip sample are MIT ([LICENSE](LICENSE)): copy the sample,
build on the API and ship your addon under any licence you like; keep the copyright line where you copy our code. The rest
of the mod is not MIT: don't copy its code, art or sounds into your addon.

**Money unit.** Every amount in the API is a `long` in **cents of a dollar**: the player's balance is called "dollars"
everywhere a player reads it, and "chips" means only the physical chips on a felt (a `chips()` game's stakes, `Draw.chips`)
or a tournament's virtual stack. Method names that say "chips" (`chips()`, `Draw.chips`) keep their names; their amounts
are dollars too. Show an amount with `LetsGoGamblingApi.dollars(cents)`: `"$1,250.50"`, `"$1,250"` when there are no cents.

Another mod adds a table game to Let's Go Gambling! through the public package `com.letsgogambling.api`; a data pack adds a
simple game with one JSON file. The framework runs the table: the block and item, the seats and stools, the round's
escrow, the player's limits, a player casino's bankroll exposure, rate limits, the provably fair commitment, history,
statistics and leaderboards, and the events. A game only decides outcomes, through the `Round` it is handed, and every
call it makes is checked. The sample addon in `examples/coinflip` is a complete game built this way; the sections below use it.

Contents: [Compatibility policy](#compatibility-policy) · [Getting started](#getting-started) ·
[Registering a game](#registering-a-game) · [The round](#the-round) · [Actions](#actions) · [Payouts](#payouts) ·
[Fairness](#fairness) · [Physics](#physics) · [UI](#ui) · [Models and animation](#models-and-animation) · [Sounds](#sounds) · [Events](#events) ·
[Threading rules](#threading-rules) · [Security model](#security-model) · [A world without your mod](#a-world-without-your-mod) ·
[Data-driven games (JSON)](#data-driven-games-json)

## Compatibility policy

- Semantic versioning of the package `com.letsgogambling.api` (and only of it: everything else in the mod is internal and
  may change in any release). `LetsGoGamblingApi.MAJOR / MINOR / PATCH`; `LetsGoGamblingApi.atLeast(major, minor)` checks for an
  optional feature at run time.
- **PATCH**: fixes only. **MINOR**: additions only (a new method with a default, a new event, a new enum constant, a new
  builder option); an addon built against 1.x runs on any later 1.y. **MAJOR**: anything that can break an addon (a removed
  or changed signature, a changed meaning).
- Deprecation: a member to be removed is marked `@Deprecated` with its replacement for at least one MINOR release before
  the MAJOR that removes it.
- Declare the dependency in your `neoforge.mods.toml` with a version range on `letsgogambling` and `ordering = "AFTER"`.
- History: **1.0.0** the Game API. **1.1.0** the physics library `com.letsgogambling.api.physics`.
  **1.2.0** for the mod's newer games, which are built on the API like an addon (Plinko first): `Round.betsChanged`, `Hud.pointer` / `clicked` / `picked`,
  `Draw.effect` / `sound`, `GameClient.houseEdge`; with Mines `Draw.model(id, argb, white)`; with Dice
  `Hud.held` and `GameClient.hands`. Each new member has a default (`betsChanged` false, `pointer` null, `clicked` -1,
  `picked` null, `effect` / `sound` nothing, the tinted `model` the plain one, `held` -1, `hands` null), so a 1.1 addon and
  its test doubles compile and run unchanged. **1.3.0** for Craps: `Game.change` (a chips game's say over a stake
  changing), `Round.move` (a bet travels to another spot), `Round.keep` (a win paid and the bet left up), `Round.ready`
  (every seated player pressed Ready) and `GameClient.dealer` (the table's dealer posed by the game). Defaults: `change`
  null (every change allowed), `move` false (nothing moves), `keep` a plain `settle` (0: nothing kept), `ready` false,
  `dealer` null (the dealer stands at rest), so a 1.2 addon and its test doubles compile and run unchanged. A fix with it: `Dice`'s nearest release is at least 1.2 sizes from the
  thrower's end, so a table shorter than 30 never launches a die inside that wall (tables 30 or longer throw exactly as
  before). With the Prize Wheel, still 1.3.0: `Round.siren(amount)` (the casino's jackpot siren and lights
  for a big win, at most once a round) and `View.reducedMotion()` (the player's reduced-motion option, for a game's own
  camera moves). Defaults: `siren` nothing, `reducedMotion` false.
  **1.4.0** for Texas Hold'em, a MINOR release because a whole new way to hold money comes with it: **table
  stakes** (`GameType.Builder.stacks()`, the record's new last component `stacks`, the old constructor kept) with
  `Round.stack`, `buyIn`, `cashOut`, `botBuyIn`, `pot`, `online`, `commit` and the constant `Round.MAX_RAKE_BP`;
  `Game.heldFor(seat)`; on the client `GameClient.amount`, `actionsWidth`, `actions`, `Hud.amount(cents)`, `Draw.card`,
  `Draw.chips` and `View.playCamera()`. Defaults: `stack` 0, `buyIn` "error.letsgogambling.unsupported", `cashOut` 0,
  `botBuyIn` 0, `pot` refused, `online` false, `commit` nothing, `heldFor` null, `amount` null (the type's own limits),
  `actionsWidth` -1 (the framework's bar), `actions` / `Hud.amount` / `card` / `chips` nothing, `playCamera` null; a 1.3
  addon and its test doubles compile and run unchanged.
  **1.5.0** for tournaments, additions only: `GameEvent.tournament()` (the tournament whose table it is, else null)
  and the events `com.letsgogambling.api.event.TournamentEvent.Start`, `Result` and `End` ([Events](#events)). A game needs
  nothing to be played in a tournament: at a table that plays for one, the framework routes every `Round` call that moves
  money (stake, settle, payouts, the balance shown) to the tournament's virtual chips, so a 1.4 game runs unchanged in a
  tournament, and the table refuses anyone who did not enter. Table-stakes games (`stacks()`, poker) are not tournament
  games.
  **1.6.0** for quests, an addition only: the event `com.letsgogambling.api.event.QuestEvent.Complete`
  ([Events](#events)). A game needs nothing for its rounds to count toward quests: they count from its `RoundEnd`.
  **1.7.0** for the scripting hooks, additions only: the events `com.letsgogambling.api.event.AccountEvent.Transaction`,
  `KeyDrop` and `CrateOpen` ([Events](#events)). KubeJS scripts get every event of this package through the
  `LetsGoGamblingEvents` group.
  **1.8.0** for Win Cards: `GameEvent.BigWin` follows the server's big-win rule, the config's `winCards.*` (by
  default 10x the stake having won at least 10, or 5,000 won whatever the multiplier), the same rule that makes a
  player's win chip (the Win Card then) and counts for big-win quests; until 1.8 it was 10x the stake alone (`BigWin.MULTIPLIER`, kept as the
  default). One addition: `GameClient.View.afterTax(stake, returned)` ([UI](#ui)), default `returned`, so a 1.7 addon and
  its test doubles compile and run unchanged.
  **1.9.0** for accessibility, an addition only: `GameClient.View.colours(set)` ([UI](#ui)), default `set`. The
  framework also leaves out a `Draw.model` flash toward white for a player with the photosensitivity option, and the
  keyboard pointer's hold key reads as your `Hud.held` button: nothing to do for either.
  **Integration pass, still 1.9.0**: no change to `com.letsgogambling.api`. The mod's own Dice game
  (`letsgogambling:dice`, its Dice Table block and item) is removed: `LetsGoGamblingApi.type("dice")` now returns null and
  `LetsGoGamblingApi.games()` no longer lists it. Everything it shared with Craps stays: the dice physics (`Dice`, including
  the plain lane preset `Dice.table()`), `Hud.held`, `GameClient.hands` and the manual toss (`games/toss`, internal).
  **1.10.0** for digital games, an addition only: `GameType.Builder.balanceOnly()` (the record's
  new last component `balanceOnly`, the 1.4 constructor kept, default false). A balance-only game is played from the
  balance like a machine: the HUD's bet picker and Bet control, and the table draws no chips for its bets (no stacks, no
  payout stacks, nothing swept). It cannot be combined with `chips()` or `stacks()`. The mod's Plinko, Mines and Wheel of
  Fortune use it; the Prize Wheel was a `chips()` game until now (its bets are picked in the HUD). With Mines' new
  look `GameClient.View.reducedEffects()` ([UI](#ui)), default false; with the dice's gesture
  `GameClient.View.gesture()` and `GameClient.Hud.grab()` ([UI](#ui)), defaults the plain gesture and null; with the
  colour-blind cues `GameClient.View.cues()` ([UI](#ui)), default false. A 1.9 addon and its test doubles compile
  and run unchanged. **1.11.0**, an addition only: `LetsGoGamblingApi.dollars(cents)`, an amount as players read
  it (the balance is dollars). A 1.10 addon compiles and runs unchanged. **1.12.0**, an addition
  only: `Round.latency(player)`, the player's round trip in milliseconds (0 when not connected; default 0), for a timed
  input stamped with the player's own clock ([Actions](#actions)), and `GameClient.Hud.narrate(text)`, an event within a phase
  said by the narrator when the player wants the casino's events said ([UI](#ui); default nothing). A 1.11 addon and its test
  doubles compile and run unchanged. **1.13.0**, additions only, for spectators' bets
  ([A spectator pool](#a-spectator-pool-113)): `ActionSpec.alsoStanding()` and its record component `standing` (the 8-value
  constructor stays, `standing` false), `Act.standing()`, `Round.openPool`, `poolBet`, `closePool`, `settlePool`,
  `refundPool`, `pool()` and the record `Round.PoolView` (defaults: refused, nothing, null), and the record component
  `GameEvent.Result.spectator` (the 5-value constructor stays, `spectator` false). A watcher's client now sends a standing
  action and shows the game's buttons and Bet control while watching. A 1.12 addon and its test doubles compile and run
  unchanged. **1.14.0**, an addition only: `GameClient.Draw.readout(screen, leftLabel, left, rightLabel,
  right, font)`, two values under their labels painted on one of the table model's screens ([Models and animation](#models-and-animation);
  default nothing). A 1.13 addon and its test doubles compile and run unchanged. **1.15.0**, an addition
  only: `GameClient.View.skin()` and `skinLayout()`, the machine skin an arcade cabinet shows and its live layout
  ([Models and animation](#models-and-animation); defaults "classic" and an empty object). A 1.14 addon and its test doubles
  compile and run unchanged. **1.16.0**, an addition only: `GameClient.Hud.press(cap)` and
  `reach(x, y, z)`, this player's arm pressing a button cap of the table's model or reaching for a point of it, seen by
  everyone nearby ([Models and animation](#models-and-animation); defaults nothing). A 1.15 addon and its test doubles
  compile and run unchanged. **1.17.0**, an addition only: `GameClient.Hud.button(..., key)`, a button a
  table key presses too ("go", "bet", "cash_out", "back", "up", "down", "left", "right", "double", "rebet", "undo",
  "clear"), its label naming the bound key where it fits (defaults the plain button). A 1.16 addon and its test doubles
  compile and run unchanged. **1.18.0**, an addition only: `GameClient.dealerAt(view)`, where the
  dealer is this frame, standing or seated, even at a layout without one ([Models and animation](#models-and-animation);
  defaults the layout's spot). A 1.17 addon and its test doubles compile and run unchanged.
  **1.19.0**, an addition only: `GameClient.Draw.later(type)`, a buffer held to the end of
  the block entities, one batch with every table's of that type this frame instead of a draw call at each change of
  type; for opaque and cutout types (a print, a model's texture) and light asked for after what it lies over
  (defaults `buffers().getBuffer(type)`). A 1.18 addon and its test doubles compile and run unchanged.
  **1.20.0**, an addition only: `GameClient.betColour(view, key)`, a bet type's colour as a swatch
  beside its name in the bet picker (the Prize Wheel's segments; defaults none). A 1.19 addon and its test doubles compile
  and run unchanged.
  **1.21.0**, an addition only: `Round.stakeApart(act, key, amount)`, a stake that is always a bet
  of its own (its own id, settled on its own, the bet type's limits on it alone) where `stake` adds to the player's bet on
  that key: Plinko's ball a press, each paid as it lands (defaults `stake`, for a 1.20 test double). The framework's change
  for every game: a table of one seat has no countdown, its betting stays open until the player presses Ready, which plays
  at once. A 1.20 addon and its test doubles compile and run unchanged.
  **1.22.0**, an addition only: `GameClient.Hud.size()`, the HUD's width and height in the units
  `panel` and `text` use, for drawing in the middle of the view (arm wrestling's gauge; defaults the GUI's size). A 1.21
  addon and its test doubles compile and run unchanged.
  **1.23.0**, an addition only: arms bent at the elbow. `GameClient.hands` may return twelve values,
  each elbow's point after the two hands', and a `Dealer` hand six, its elbow's after it: the arm bends toward it, the fist's
  middle on the hand's point (arm wrestling's arms, the fist round a handle). Six and three values keep straight arms. A
  1.22 addon and its test doubles compile and run unchanged.
  **1.24.0**, an addition only: auto betting. `GameClient.autoBets(view)` offers it (the framework's
  Auto button after the game's buttons; null none, false greyed), `GameClient.auto(view, hud, start)` plays each frame of a
  run (play on what is down; while `start`, make the next bet and return true), `GameClient.Hud.ready()` places the Bet
  control's bet and readies, as the bottom bar's Ready. The framework runs the run: its length (10 to 1,000 bets or until
  stopped), its panel (bets, profit, staked, best win, won and lost) and its end (the length, the player's stop, a refused
  bet, money short of the next). Plinko and Mines use it. A 1.23 addon and its test doubles compile and run unchanged.
  **1.25.0**, an addition only: a turned upper body. `GameClient.hands` may return a thirteenth value
  and a `Dealer`'s right hand a seventh: the upper body turns about its upright that many degrees (+ the right shoulder
  forward, at most 45), the shoulders and head with it (arm wrestling's shoulder in behind the clasp). Fewer values keep the
  body square. A 1.24 addon and its test doubles compile and run unchanged.
  **1.26.0**, an addition and a wider envelope: `Dice.LOB`. A throw's forward speed is now
  `SPEED_LOW` 0.62 to `SPEED_HIGH` 1.2 of √(g·length) (was 0.8 to 1.05), and its lift a band sliding with the speed:
  `LOB` of √(g·length) at the softest, `DOWN`..`UP` (0 to 0.03, was 0.12) of the forward speed at the hardest. `Dice.input`
  maps the fractions onto it as before (the upwards fraction now picks within that band). Every allowed throw stays
  exactly fair. A 1.25 addon and its test doubles compile and run unchanged; one that reads the old constants' values
  sees the new ones.
  **1.27.0**, an addition only: a dealer fading away. `GameClient.dealerAt` may return a fifth number,
  0..1, how much of the dealer shows (0 draws none): arm wrestling's house champion fades from its stool once beaten. Four
  numbers draw the dealer whole. A 1.26 addon and its test doubles compile and run unchanged.
  **1.28.0**, additions only: `GameClient.Hud.autoRunning`, whether this player's auto run is on
  at the table (Mines' tiles are picked for it only then), and `Hud.ready` in the results: Ready alone, and the results
  end once everyone seated is Ready (an auto run's next round without the wait). A 1.27 addon and its test doubles compile
  and run unchanged.
  **1.29.0**, additions only: a game's own control bar just above the bottom bar, centred over its
  bet group, for the settings that are the game's own. `GameClient.controlsWidth` (its inside width, 0 for none) and
  `GameClient.controls` (its controls, a caption line then 22 px), `GameClient.picker` (false hides the bet picker where
  the bar picks the bet; A / D still step it), and for the bar `Hud.pick` (the bet picker on a bet type), `Hud.option` (a
  choice: a box in a colour with two lines, or a button's look, framed in gold when picked) and `Hud.caption`. The side
  columns stop above the bar. A 1.28 addon and its test doubles compile and run unchanged.
  **1.30.0**, a change of rule, not of shape: `Round.ready` is true once more than half the seated
  players have pressed Ready since betting opened (it took every one of them), and the framework's betting and results
  end on it; the table's banner counts the ready players. `LetsGoGamblingApi.MINOR` now matches the version (it had stayed at
  19 since 1.20). A 1.29 addon and its test doubles compile and run unchanged.
  **2.0.0**, names only: the mod is Let's Go Gambling!, its id `letsgogambling` (it was `highroller`),
  this package `com.letsgogambling.api` (it was `com.highroller.api`) and its entry point `LetsGoGamblingApi` (it was
  `HighRollerApi`). An addon changes its imports and its `neoforge.mods.toml` dependency to `modId="letsgogambling"`,
  then recompiles; no type, method or rule changed. Also renamed: the lang prefix of a game's name,
  `game.letsgogambling.<id>` (it was `game.highroller.<id>`); a data pack's game folder, `data/<ns>/letsgogambling/games/`
  (it was `data/<ns>/highroller/games/`); and the KubeJS event group and binding, `LetsGoGamblingEvents` and
  `LetsGoGambling` (they were `HighRollerEvents` and `HighRoller`). `LetsGoGamblingApi.atLeast(1, n)` is false on 2.0
  (`atLeast` takes the major version exactly): replace such a guard with `atLeast(2, 0)`.
  **2.1.0**, an addition only: `GameClient.View.slowMotion(moment, ticks)`, bullet time at the
  table's deciding moment for this player. The table's `View.time()` runs a little fast for a few seconds, then plays the
  last `ticks` before `moment` at about a third of their speed while the screen's edges darken, and reaches the moment
  exactly on time (nothing on the server moves; the Prize Wheel asks for its last pegs on a spin the player has money on).
  Ask a few seconds ahead; a moment under two seconds off is left alone; off with the player's cinematics skipped. Default
  nothing. And `client.Trail.draw(pose, buffers().getBuffer(Trail.TYPE), points, n, width, argb)`: a glowing
  ribbon through points from a fast thing's head to its tail (sample them from your own animation), narrowing and fading
  toward the tail, two strips crossed so it reads from above and from the side, light added over what is behind it (its
  buffer is drawn after the felts and cards); `Trail.BLEND`, the same light blended instead of added (a gold halo on a
  green felt stays gold), and `Trail.halo(pose, buffer, x0, z0, x1, z1, y, spread, argb)`, a soft halo round a flat
  rectangle such as a card. A 2.0 addon and its test doubles compile and run unchanged.
  **2.1.1**, a fix only: `View.slowMotion` does nothing and is deprecated; `View.time()` always runs at the game's
  own speed (the casino plays no slow motion). An addon that asks for it compiles and runs unchanged.
  **2.2.0**, an addition only: `Draw.card(code, back, faceUp, argb)`, a card tinted (each channel multiplied; poker
  greys a folded hand with it). By default the plain card, so a 2.1 addon and its test doubles compile and run unchanged.
  **2.3.0**, an addition only: `Draw.pile(cents, chip, x, y, z, seed)`, chips of one value (the largest at most `chip` cents) in columns of up to 10
  side by side (at most 60), so a pile grows with its amount (poker's stacks, bets and pots). By default `Draw.chips`, so
  a 2.2 addon and its test doubles compile and run unchanged.
  **2.4.0**, an addition only: `Round.sound(id, x, y, z, volume, pitch)`, a sound at a point of the table (model
  pixels, 16 = 1 block) rather than its middle, so a chip lands where it is heard. By default the plain `sound`, so a 2.3
  addon and its test doubles compile and run unchanged.
  **2.5.0**, an addition only: `client.Trail.halo(..., spread, corner, argb)`, a halo round a rectangle with rounded
  corners (a playing card's). The halo without `corner` keeps square corners.
  **2.6.0**, an addition only: `client.GameClient.Hud.tile(x, y, w, tone, icon, name, sub, enabled, onClick, key)`, a tile of
  the control bar told apart by its picture and its colour (`GameClient.Tone`: `GO`, `KEEP`, `MORE`, `SPECIAL`, `STOP`,
  `QUIET`); `GameClient.question(view)` and `questionEnds(view)`, what the game waits for this player to decide and until when
  (the bottom bar then holds only that and your `actions`), `idle(view)`, nothing to press now, `limits(view)`, a table-stakes game's limits as shown while
  `amount(view)` is null, and `go()`, the picture and
  the verb of the framework's Ready tile ("Spin", "Roll"; a `GameClient.Go(icon, name)`). By default a button, no question,
  false and "Ready", so a 2.5 addon and its test doubles compile and run unchanged. `actionsWidth` may be up to 460 (was 300).
  **2.7.0**, an addition only: `Round.paused(player)`, why a player may start nothing new now (staff froze their account, a
  break, a self-exclusion), ready to `tell` them, or null. A table-stakes game asks it before each new hand. By default null,
  so a 2.6 addon and its test doubles compile and run unchanged.

## Getting started

The sample addon, `examples/coinflip` (mod id `coinflip`): a two-seat table where the players back heads or tails and a
coin from the round's committed seed decides; the winning side returns 1.98x (a 1 % edge).

```
examples/coinflip/
  src/main/java/com/example/coinflip/
    CoinFlipMod.java      @Mod("coinflip"): the GameType, registered from the constructor
    CoinFlip.java         the rules (Game): draw, toss, settle, save, view
    CoinFlipClient.java   @Mod(value = "coinflip", dist = CLIENT): the coin, a HUD panel, the fair check (GameClient)
  src/main/resources/
    META-INF/neoforge.mods.toml                         its own mod; depends on letsgogambling [1.0.0,) AFTER
    coinflip/tables/coin_flip.json                      the table layout: footprint, seats, stools, camera, felt
    coinflip/shapes/coin_flip_table.json                the tight hitboxes
    assets/coinflip/blockstates, models, textures       the table (2 cells), the coin, the felt print, the item
    assets/coinflip/lang/en_us.json                     names, bet and phase labels, its HUD's strings
    assets/coinflip/handbook/en_us/play/coin_flip.md    its How to Play chapter in the Casino Handbook
    data/coinflip/loot_table                            the table drops itself (no recipe: a developer sample)
  art/                    the Blockbench project (coin_flip_table.bbmodel) and the Aseprite sources
```

The sample is its own Gradle project: its README says how to build and run it.

**In your own project** (MDG): the mod's jar in `libs/` as an `implementation` dependency, as the sample's
`build.gradle` has it (your runs load it too), the `[[dependencies.<yourmod>]]` entry on `letsgogambling`, and `LetsGoGamblingApi.register` in your
constructor. Import only `com.letsgogambling.api.*` (and, client side, `com.letsgogambling.api.client.*`): nothing else is
covered by the compatibility policy. Copy the sample's resources and rename the namespace
(see [Models and animation](#models-and-animation)).

## Registering a game

```java
// in your mod's constructor (the tables' blocks are registered right after mod construction; a later call throws)
LetsGoGamblingApi.register(GameType.builder("mymod", "coin_flip")
        .camera(Camera.SHARED)
        .bet(new BetType("heads", 100, 100_000, 198))   // cents: 1.00 to 1,000.00; returns at most 1.98x its stake
        .bet(new BetType("tails", 100, 100_000, 198))
        .bettingSeconds(15)
        .logic(CoinFlip::new)
        .build());
```

Resources of the registering mod: the table layout `/<namespace>/tables/<id>.json` (seats, stool, cameras, felt), the hitboxes `/<namespace>/shapes/<block>.json`, the blockstate and part models of `<namespace>:<block>`, `textures/felt/<id>.png` unless `noFelt()`,
lang `game.letsgogambling.<id>` and `block.<namespace>.<block>`, a loot table and a recipe. Add the block to `minecraft:wither_immune` and
`minecraft:dragon_immune` too, as the mod's own tables are, or those bosses can end a round. Game ids are global: choose one no
other mod uses (the registration of a duplicate throws). The framework registers the table's block and item; the Let's Go Gambling!
creative tab lists only the mod's own tables, so add your item to a tab of your own
(`BuildCreativeModeTabContentsEvent`) if you want one. The sample addon ships no recipe and no tab entry on purpose: it is
a developer reference (`/give @s coinflip:coin_flip_table`).

The builder: `block` (default `<id>_table`), `camera` (`SHARED` one view for every seat; `SEAT` one per seat, the layout's
`seatCameras`; `FOLLOW` the shared one moved by `GameClient.camera`), `chips()` (chips on the felt through `Game.locate`
instead of the HUD's bet picker), `balanceOnly()` (1.10: a digital game, its bets drawn as no chips at the table; not with
`chips()` or `stacks()`), `bet`, `action`, `bettingSeconds` (1..600, default 20), `resultSeconds` (0..60, default 4),
`noFelt()`, `logic` (one new `Game` per table, also made on clients, where none of its hooks run).

## The round

```
           someone sits                  timer runs out with bets            your hooks
  idle ──────────────────▶ betting ──────────────────────────────────▶ play ─────────────▶ [your phases] ───┐
   ▲      opened(round):     │  (2 s once every seated player is READY)   play(round):      phase(name,      │
   │      new seed, its      │                                            draw and settle,  ticks, betting)  │
   │      SHA-256 shown      │ no bets: the same commitment stays         or phase(...)     phaseEnded(...)  │
   │                         ▼                                                                               │
   │                      betting ◀──────────────────── results (resultSeconds) ◀───── finish(): seed ◀──────┘
   └────── nobody seated, no bets                                                       revealed, open bets
                                                                                        refunded
```

- Betting opens with a new seed whose SHA-256 is published (`Round.commitment()`) before any stake is taken; `Round.rng()`
  is that seed's HMAC-SHA256 stream; the seed is revealed when the round finishes, so anyone can replay it
  (`Fair.verify`, `Fair.replay`). A stake without a committed round is refused: provably fair is the only way.
- A hook that leaves the round where it was (no phase, no finish) has it finished for it; a hook that throws calls the
  round off. Either way every open bet is refunded and the table goes on.
- `tick(round)` runs every tick while a round is open; `phaseEnded(round, phase)` when your phase's ticks run out.
- `fastForward` (the table unloads, breaks or the server stops mid-round): settle what the drawn state decides; the rest
  is refunded. A table that loads with its round in flight is fast-forwarded, not resumed: save what decides it (the coin
  flip saves its drawn coin) so `fastForward` can settle it.
- `Round.betsChanged()` (1.2): a table setting your `bets()` depend on changed (Plinko's rows: the multipliers, so each
  bet type's `pays`); the framework reads the bet types again. Only while betting is open with no bet on the table (true),
  so no stake ever changes its terms; otherwise false and nothing is read: put the setting back and tell the player.
- A round may span several of your own phases with betting open between them (`phase(name, ticks, true)`: Craps bets
  between rolls and its round lasts until a roll leaves no bet open; the point and the shooter are the game's state, saved
  with it). `Round.ready()` (1.3) says every seated player pressed Ready since betting last opened: shorten your phase.
  A player's Ready with nothing down first puts their last round's bets down again (one key plays the
  same again), through the same checks as Rebet, `Game.change` included; refused, they are not ready.
- **Chips games** (`GameType.chips()`): the framework places, removes, undoes, clears, rebets and doubles the chips;
  `Game.change(round, who, key, from, to)` (1.3) is asked before any of them changes a stake (`from` and `to` in cents, 0:
  no bet) and returns null or a translation key the player is told: Craps keeps a line bet with a point on it (a clear or
  undo leaves it, the rest comes down), takes come bets only while a point is on and caps odds at their multiple. A hook
  that throws refuses the change. A player who leaves in the framework's betting phase gets every bet back; in your own
  phases their bets stay, and refunding what may come down is yours (Craps gives back all but the contracts).
- `Round.move(id, spot)` (1.3): an open bet goes to another key of this round's bet types and stands at the spot's x, z
  (a come bet travelling to its number), only to a key that pays no more than its own and on which its owner has no open
  bet; false, refused (and counted as a fault), otherwise. `Round.keep(id, returned)` (1.3): `settle` a win and stake the
  same amount again on the same key for the same player from what they were paid (their limits and a casino's exposure
  checked as for any stake): the new bet's id, 0 when the win was paid but the bet could not stay up (the player is told),
  -1 refused (not a win, not an open bet). A place bet that wins stays up this way: every return is still a settled bet.
- `Round.siren(amount)` (1.3): a natural jackpot was just paid (`amount` in cents, what it paid): the casino's siren
  and lights go off at the table, as for the built-in games' big wins (the casino's own rules decide how loud). At
  most once a round and only for an amount over 0; a second call, or 0, is refused and counted as a fault. The Wheel of
  Fortune calls it when the wheel stops on its top segment and a bet on it won.
- `save` / `load` keep your state with the table; `writeView` is what every client sees (never a hidden card: send those to
  their owner with `Round.sendPrivate`, at most 8 KB, which `GameClient.privateData` receives). A client's `View.bets()`
  holds every bet of the round, except that a round holding more than 32 shows only its open bets and those settled in
  the last 10 s (a long craps hand); an update carries only what changed (the bet types when they did, the new and
  changed bets, the ids of those gone) and the client keeps the rest.

### Table stakes (1.4)
A cash game such as poker keeps each player's money at the table between rounds: `GameType.builder(...).stacks()` (no
bet types, no chips; the betting phase stays open, untimed, until the game moves it on). The framework holds every stack
in an escrow of the table's session (a table that loads gives every stack back) and the game moves money only through
these calls, each one checked:
- `Round.buyIn(act, cents)`: inside the player's own action only, in steps of $0.25, from their balance into their stack (their
  limits and the casino's open hours apply): null or the refusal's key. `Round.stack(player)`: their chips at the table.
  `Round.cashOut(player)`: the whole stack back to their balance (a bot's back to the house): the amount.
- `Round.pot(in, out)`: one hand: `in` each player's contribution (at most their stack), `out` what each gets back (only
  to those in `in`, a contribution of 0 included: a walk); the difference is the rake, 0 to `Round.MAX_RAKE_BP` (10 %) of the pot, the house's (a linked
  casino's). All or nothing: null, or refused (nothing moves, a fault is counted). Each player's hand is a settled bet in
  their history and statistics (`bet.<ns>.<game>.hand`); no winnings tax (the pot is the players' money).
- `Round.botBuyIn(bot, name, cents)`: a stack the house puts up for a bot (an id no seated player has): from the admin
  house without limit, from a linked casino only within its exposure limit (the bots' whole stacks, what they won included,
  are reserved on its bankroll while they play and released when they cash out); 0 when refused. What the players win from the house's bots and lose
  to them is the house's; bots never touch a player's escrow.
- `Round.online(player)`: whether a player is on the server (a dropped player's seat may wait for them:
  `Game.heldFor(seat)` names who it is held for, and nobody else can sit there). `Round.commit(secret)` (1 to 64 bytes):
  the round's commitment becomes SHA-256 of your own secret, revealed at the end (poker commits a hash of its deck's
  salted card hashes and reveals only the cards shown).
- `Round.paused(player)` (2.7): `buyIn` refuses a player who is frozen, on a break or self-excluded, but `pot` does not ask: before
  each new hand, leave out whoever this is not null for and `tell` them why. The hand in play goes on, `cashOut` always works.
- The client: `GameClient.amount(view)` sets the Bet control's range, `actions(view, hud, x, y)` (with `actionsWidth`)
  draws your own action bar in the bottom bar, `Hud.amount(cents)` sets the amount (bet-sizing shortcuts),
  `Draw.card(code, back, faceUp)` (2.2: `Draw.card(code, back, faceUp, argb)`, tinted) and `Draw.chips(cents, x, y, z, seed)` draw the casino's own cards and chip stacks;
  `View.playCamera()` is where this player's play camera is (model space) while it is engaged here, so a game can leave
  out what it draws between the camera and the felt (poker's bots on the stools beside you; the framework fades seated
  players there itself).

The coin flip in full:

```java
public void play(Round round) {                      // betting closed with bets on the table
    coin = round.rng().nextInt(2);                   // the committed stream
    round.sound("chip_place", 0.8f, 1.7f);
    round.phase("flip", FLIP_TICKS, false);          // 2 s in the air, no betting; clients animate it
    round.changed();
}

public void phaseEnded(Round round, String phase) {  // it landed
    if (coin >= 0) {
        settle(round);                               // every open bet: 1.98x on the side that came up, else 0
    }
    round.finish();                                  // the seed is revealed; whatever is still open is refunded
}

public void fastForward(Round round) {               // stopped mid-flip: the coin is drawn, so the bets are decided
    if (coin >= 0) {
        settle(round);
    }
}
```

## Actions

The framework's own bet (the bet picker and Bet control, index -1) needs no declaration. Anything else a seated player
can ask is an `ActionSpec`: its name, the phases it is valid in (`"*"`: any), an amount range in cents, a whole-number
argument range and up to 8 floats (each finite, at most `range` from 0). A request passes every check below before
`Game.action` sees it, and the `Act` it receives is the player's consent: `Round.stake(act, key, amount)` takes money
only from that act's player, only while that act is being handled (onto their bet on `key`; `stakeApart` (1.21), always a
bet of its own: the newest of `bets()`).

```
 client                      server (Net, TableBlockEntity, ApiGame)                            your Game           books
 GameClient.Hud.send(name,   GameAction(table, index, amount, arg, ≤ 8 floats)
   amount, arg, values) ───▶  decodes (a 9th float fails), the table within 16 blocks and loaded,
                              the shared action rate limit, the player seated there and present,
                              index: -1 the framework's bet, else the type's action:
                              ActionSpec.check(phase, amount, arg, values) ──── refused: toast, nothing moves
                                                                     │ passes
                                                                     ▼
                                                              action(round, act) ──▶ round.stake(act, key, n)
                                                                                      checked: the act's player,
                                                                                      a key of this round, its
                                                                                      min/max, $0.25 steps, a
                                                                                      committed round ─────────▶ Books.stake:
                                                                                                                 balance, limits,
                                                                                                                 exposure, closed
                              ◀── null, or a translation key the player is told ◀───┘
```

**Timed input (1.12).** The framework stamps nothing: a game that judges when a player acted (arm wrestling's clicks)
has the client send its own clock in a value (ticks into the game's phase, `GameClient.View.time()` minus the phase's start)
and takes it within a window before the tick the request is handled: never later than now, never earlier than
`Round.latency(player)` (the round trip, in ms; a click seen on the client's screen arrives about one round trip after the
server's time it shows) plus a tick, and never earlier than the game's own cap. A modified client can choose its time within
that window, so keep the cap small and make the choice worth little (arm wrestling: 200 ms, and a miss costs the combo).

**Standing actions (1.13).** `ActionSpec.of(...).alsoStanding()` lets a player who is not seated send the action too: one
standing within `ActionSpec.STANDING_RANGE` (12) blocks of the table's middle (a Sable sub-level's table measured where it
is), alive, with a Wallet where the server requires one, at a table that is playing and not a tournament's. Their `Act`'s
seat is -1 (`act.standing()`); the rate limit and `ActionSpec.check` apply as to anyone. A watcher's client (the Watch
key) sends standing actions and draws the game's buttons with the Bet control; every other request stays on the client.
A standing player's money goes through the pool (`poolBet`): `stake` from a standing `Act` is refused as a violation, and a pool bet is refused to anyone with a stake down, a buy-in to anyone holding a pool bet.

### A spectator pool (1.13)

A round can hold one parimutuel pool for its onlookers: they back one of 2 to 8 outcomes, and those who backed the winner
share everything staked less a rake. The framework holds the money and does the arithmetic; the game opens, closes and
settles the pool.

| Call | What it does |
|---|---|
| `openPool(sides, minBet, maxPerPlayer, maxPool)` | Opens the round's pool (cents; `minBet` whole quarters, `maxPerPlayer` at most `BetType.MAX_STAKE`, `maxPool` at most ten times it). False with no round in play, over a pool holding bets, or after one settled. |
| `poolBet(act, side, cents)` | In a standing action only, from a player not seated at the table: adds to their bet on `side` (one side a player), within the limits, from their balance into the round's escrow (their limits, a closed table and a casino's link apply). Null, or why not. |
| `closePool()` | No more bets (the event begins). |
| `settlePool(winner, rakeBp, minPool)` | Once: under `minPool`, nobody on `winner` or nobody against: every bet back (`"refunded"`). Else the losing bets go to the house, then each winning bet gets stake x (pool - rake) / the winners' stakes, rounded down; the rake is `rakeBp` of the pool (at most `MAX_RAKE_BP`) but never more than the losers staked, so a winner always gets their stake back. Null when paid. |
| `refundPool()` | Every open bet back and the pool closed (the event called off); returns how many. |
| `pool()` | `PoolView`: each side's total, the bettors, open, settled, the limits; null with no pool this round. |

The pool's bets are the round's bets on keys `"pool:<side>"` with seat -1 (`Round.bets()` shows them; `settle`, `move` and
`keep` refuse them). They are in the round's statistics, history and events like any bet; their results carry
`GameEvent.Result.spectator()` true (a player who also played the round: false). A round that finishes with the pool still
open gives its bets back (a violation, as any bet left open), and so does a table that stops. Money rules: never more paid
than the pool less the rake, one settlement, each bet paid to its owner.

## Payouts

- A `BetType`'s `pays` (hundredths, stake included: 198 is 1.98x) is the most a bet of that type may return; declare the
  true maximum: it is also what a player casino's bankroll reserves for the bet (its exposure limit).
- `Round.settle(id, returned)` pays a bet's owner `returned` cents once (0: lost; its stake: a push), at most
  `amount × pays / 100` rounded down; it returns what the player received (after a casino's winnings tax), or -1, refused.
  There is no call that pays anyone but a bet's owner.
- `Round.refund(id)` gives an open bet back. `finish()`, a hook that throws or forgets the round, and `fastForward` refund
  whatever is still open, so escrow never outlives a round.
- Every movement is a books transaction (journal, history line, audit) and every finished round counts in the statistics,
  leaderboards and history under the game's id.

## Fairness

- The commitment exists before the first stake; `Round.rng()` is the only randomness a game should use (`nextInt`
  rejection-samples, `nextDouble` has 53 bits, `shuffle` is Fisher-Yates): its draws replay exactly from the revealed seed
  and client seed (`Fair.replay(seed, clientSeed)`, the same calls in the same order).
- Clients check it in `GameClient.verify(view)`: true when the revealed seed matches the commitment shown before
  (`Fair.verify(seed, commitment)`) and replays the outcome on screen; the provably fair badge turns green or red.
- Tie the outcome to its round: the coin flip writes the commitment of the round its last flip came from and checks only
  that round's seed (a round called off before its draw reveals a seed that drew nothing):

```java
public Boolean verify(View view) {
    int[] flips = view.data().getIntArray("flips");
    if (view.lastSeed().isEmpty() || flips.length == 0 || !view.lastCommitment().equals(view.data().getString("commit"))) {
        return null;                                 // nothing to check yet
    }
    return Fair.verify(view.lastSeed(), view.lastCommitment())
            && Fair.replay(view.lastSeed(), view.lastClientSeed()).nextInt(2) == flips[0];
}
```

## Physics

Since 1.1.0, `com.letsgogambling.api.physics` is the deterministic physics the mod's own physical games use:
the roulette ball, the prize wheel, Plinko, the dice. A game whose outcome is where something physical comes to rest
draws the *launch* (the initial conditions) from the round's committed stream and lets a `Solver` turn it into the
outcome; it never draws the outcome itself. The package is pure Java (no Minecraft class), so the server, the render
thread and your tests run the same code.

- **The contract** (`Solver`): `launch(rng, input, out)` clamps the player's input to what the game allows, then draws the
  seed's perturbations (always the same draws in the same order); `run(launch, track)` simulates with a fixed timestep,
  IEEE doubles and `StrictMath` (`StrictTrig` for sin and cos: the same bits without Java 21's allocation) and returns
  the outcome or `Solver.NO_ROLL` (past its step cap, a non-finite value, out of its world). `resolve(rng, input, launch)`
  draws launches until one comes to a result, at most `Solver.MAX_ATTEMPTS` (8): the stream simply continues, so a
  verifier replaying the revealed seed makes the same attempts. `NO_ROLL` from `resolve` (never seen) means: call the
  round off (refund every bet with `Round.refund`, then `finish`).
- **Server** (in `play` or your own phase): resolve with `round.rng()`, settle on the outcome, put `Solver.bits(launch)`
  (a `long[]`) in your view.
- **Clients**: `Solver.fromBits(bits, launch)` (false: draw nothing), `run(launch, track)` once with a `Track` you keep
  (`solver.newTrack()`), then each frame `track.at(seconds, out)` for the pose and, as the clock passes `eventTime[i]`, a
  sound for `eventKind[i]` at a volume from `eventSpeed[i]`. The replay ends in the server's outcome: same code, same
  doubles. Show the server's outcome regardless.
- **Verify** (`GameClient.verify`): `resolve(Fair.replay(seed, clientSeed), input, launch)` must give the outcome shown,
  with the same input the server used (put it in the view too).
- **Cost and threads**: a solver keeps its state in fields: one per thread (or per table on the server thread); not
  thread-safe. A run allocates nothing and is bounded (its step cap times at most 64 sub-steps a step): a wheel spin
  about 0.3 ms, a Plinko ball 0.04–0.06 ms, a roulette throw 0.15 ms, a throw of two dice 0.55–0.67 ms (PERFORMANCE.md).

The solvers (model units, 1/16 block):

| Solver | Input | Outcome | Frames, events | Fairness |
|---|---|---|---|---|
| `FortuneWheel(segments, pegCircle)` | strength 0..1 | the segment under the flapper's tip | wheel and flapper angles at 120 Hz; `TICK` per peg, `STOP` | every segment exactly equally likely (uniform start angle, equal segments): show the wheel at `launch[ANGLE]` as it lets go; a multiplier's chance is its segment count over the total |
| `Plinko(rows, gap)` | drop position −1..1 (±0.5 gap) | the bin, 0..rows | the ball's x, y at 240 Hz; `PEG`, `WALL`, `LAND` | the distribution depends on the drop position: derive multipliers from the positions you allow |
| `Dice.craps()`, `Dice.table()`, `Dice(count, size, length, width, wall, diamonds, backWallRule)` | the release point and the hand's velocity, table frame (`input(fractions)`: −1..1 per axis into the envelope) | the faces: `Dice.face(outcome, i)` is die i's, 1..6 | per die x, y, z and the drawn die's quaternion (w, x, y, z) at 120 Hz; `FELT`, `WALL`, `CLICK` | each die exactly uniform for any throw; never let the thrower set the dice |

**Dice**: the table frame has the felt at y = 0, x across (rails at ±width/2), z from the thrower's end (0) to
the back wall (length). Map the player's hand and throw onto `dice.input(across, height, distance, aim, upwards, speed)`
(each −1..1) and send that; the server's `launch` clamps whatever arrives into the same envelope. Draw a die model numbered
as `Dice.FACE` (the number on its +x, −x, +y, −y, +z, −z face: 1 up, opposite faces summing to 7) at each frame's position
and quaternion (normalise it after `Track.at`'s interpolation); show the dice leaving the hand at the launch's pose. A
no roll has a `reason` (`OFF_TABLE`, `COCKED`, `SHORT` for a die that never touched the back wall where `backWallRule`,
`BROKEN`): `resolve` quietly throws again from the stream; a game that wants players to see a die leave the table calls
`launch` and `run` itself per attempt (the verifier must make the same attempts).

`Ball` (a sphere with spin and impulse contacts: restitution, friction, rolling resistance) and `Track` are there to
write your own solver; `RouletteSim.solver` is an internal example. A wheel's spin, server side:

```java
FortuneWheel wheel = new FortuneWheel(54, 22);     // keep it (one per table)
double[] launch = new double[wheel.launchSize()];
int segment = wheel.resolve(round.rng(), new double[]{strength}, launch);
if (segment == Solver.NO_ROLL) { /* refund every open bet, then round.finish() */ }
spin = Solver.bits(launch);    // writeView: tag.putLongArray("spin", spin): clients replay it; settle on `segment`
```

## UI

The framework draws every table's play screen with the design system: the provably fair badge, the
players list, Balance, the phase banner, the results, Leave, the hidden-panels button and, unless the type takes
`chips()`, the bet picker (a row per bet type: its label, `x<pays>`, your stake) with the Bet control, Bet (E) and
Ready (Space). A game adds to it with a `GameClient`, registered from a client-only entry point:

```java
@Mod(value = "coinflip", dist = Dist.CLIENT)
public final class CoinFlipClient implements GameClient {
    public CoinFlipClient() {
        GameClient.register("coin_flip", this, COIN);  // in the constructor: its models are added before models load
    }

    public void hud(View view, Hud hud) {
        float[] at = hud.panel(TITLE, 150, 44);        // the whole panel; null when the right column is full
        if (at != null) {                              // its inner rectangle {x, y, w, h}: 16 narrower, 24 shorter
            hud.text(Component.literal(line), at[0], at[1], at[2], Role.INK);
        }
    }
}
```

- `Hud`: `panel` (docked in the right column, hidden with the stats panels), `text` (fitted to its width, the system's
  `Role` colours: TITLE, INK, MUTED, WIN, LOSS, INFO), `button` (the bottom bar's style), `send` (one of your actions; the
  server checks it all), `amount` (the Bet control's amount), `colour`; since 1.22 `size()` (the HUD's width and height:
  the middle of the view is half of each, where arm wrestling draws its gauge). Since 1.2: `pointer()` (the mouse as a ray in
  model space, null while it is over the HUD or a menu: aim at your table), `clicked()` (a mouse button pressed on the
  world, not on the HUD, since the last frame) and `picked()` (the bet type picked in the bet picker). Plinko aims its drop
  with them: the ray meets the board's plane, the nearest allowed drop position is sent as an action on a click, and the
  server checks it as any other. Since 1.2 `held()`: the button pressed on the world and still held down (-1 none);
  with `clicked` it makes a hold-and-release (the dice toss: hold to shake, let go to throw; 1.10's `grab()` reads the mouse's speed). A `chips()` game's world clicks are its
  own while betting is closed (while it is open a click on the layout is a chip).
- `GameClient.houseEdge()` (1.2): the edge the handbook's facts show for your game (`{edge:<id>}`), e.g. `"3%"`.
- `View.reducedMotion()` (1.3): the player asked for less motion (the mod's reduced-motion option): keep your
  `camera` shots calm (the Prize Wheel's push-in on the flapper goes only part way and does not drift).
- `View.afterTax(stake, returned)` (1.8): what a win of `returned` on `stake` would pay this player at this table,
  less the winnings tax of its casino. For a figure shown before the payout (Mines' cash-out button); a settled bet's
  `BetView.returned` already is what was paid.
- `View.colours(set)` (1.9): your colours that tell things apart by hue (each seat's ball, a tier) as this player's
  colour-blind mode draws them: the same array when that vision tells them apart, else colour-blind-safe ones. Keep the
  array (the answer is cached by it). Arm Wrestling's seats use it. Add a shape, a letter or a number too where a colour means
  something: the mode cannot see your art.
- `View.cues()` (1.10): this player's colour-blind mode is on: draw those marks now (the mod's tables draw theirs only
  then). Plinko numbers each ball, and each seat's drop position, with the seat.
- `View.reducedEffects()` (1.10): the player asked for fewer effects (the mod's reduced-effects option): leave out
  your particles, flashes and flourishes and show the result plainly. Mines then shows a gem or a TNT block at once,
  still, with no sparkle, flash or blast.
- `Hud.grab()` and `View.gesture()` (1.10): a mouse gesture. Called every frame while the gesture lasts, `grab()`
  keeps the cursor (and so the view) where it was and returns the mouse's movement since the last call, `{dx, dy,
  seconds}` in screen heights (dy down the screen); stop calling it and the mouse is the player's again. `gesture()` is the
  player's settings for it: `minToss` (what letting go without moving gives, 0..1 of the throw's range: the client's
  `dice.minTossSpeed`), `maxToss` (the hardest, `dice.maxTossSpeed`) and `mouseScale` (how much the mouse's speed counts;
  at 1 three screen heights a second is the hardest: `dice.mouseSpeedScale`). The dice toss holds the mouse while the left
  button is down and throws when it is let go, by the speed over the last 150 ms (`games/toss/Release`). 1.10's first
  `Gesture` (a flick's `minFlick`, `releaseThrows`) was never released and is gone.
- `Hud.narrate(text)` (1.12): an event within a phase said by Minecraft's narrator, when the player has it on and wants
  the casino's events said; the framework already says each new phase's `phaseLabel`. Call it once per event (arm
  wrestling says the countdown, each change of the lead, ten seconds left and sudden death).
- Labels without code: `bet.<namespace>.<id>.<key>` (the bet picker), `phase.<namespace>.<id>.<phase>` (the banner in your
  phases), `game.letsgogambling.<id>` (the game's name everywhere), `block.<namespace>.<block>`; or `betLabel` /
  `phaseLabel` in code. `betColour` (1.20) puts a colour swatch beside a bet's name, when a bet is a colour on the table.
- The table's "How to play" opens `assets/<namespace>/handbook/<lang>/play/<id>.md` (the handbook's Markdown, en_us as the
  fallback), listed in How to Play after the built-in games.
- Every frame the HUD is checked by the same audit as the built-in games' (`uiaudit` in the scripts: text inside its
  panel, no overlap, nothing off screen).

## Models and animation

- **The table**: its blockstate names one part model per cell (`part=0..`, facing south; the framework turns it), only the
  parts the table has: a file copied from the old sample (parts 0 to 63, `diagonal`) gets a warning a line in the log
  since net protocol 19, and works. The sample's two parts,
  its felt print (`textures/felt/<id>.png`, drawn by the table renderer above the felt bed, and a 256 px copy in the
  model) and its Blockbench project (`art/coin_flip_table.bbmodel`) are a start for yours.
- **The hitboxes** (`<namespace>/shapes/<block>.json`): boxes for each cell. The mod makes its own from the models with a
  tool that is not public; start from the sample's file and keep the boxes close to your model.
- **The layout** (`<namespace>/tables/<id>.json`): `footprint`, `anchor`, `feltY`, `feltRect`, `seats` (x, z, yaw in model
  units), `stool` (the built-in stool, the same size at every table), `camera` / `seatCameras`. The chips are one size at
  every table, the mod's and every addon's, like the stool: the layout has no chip size, and an old `chipScale` is
  ignored. A chip is 1.1 model units across (its radius is `TableSpec.CHIP_SCALE`, 0.55): size your bet spots for it.
- **Drawing** (`GameClient.render(view, draw)`, after the felt, before the chips): model space is 1/16 block with the
  table's centre at the origin and the players on +Z. `draw.model(id)` draws a standalone model registered with
  `GameClient.register` (block units: 16 model units a block; translate by -8 to centre it; since 1.2 `draw.model(id, argb,
  white)` tints it, 0xFFFFFFFF as painted, and washes it `white` 0..1 toward white as vanilla flashes a primed TNT: Mines
  dims a board's end and primes its TNT with it), `draw.text` lays text on the
  felt; animate from `view.time()` (game time with the partial tick) and `view.phaseStart()` / `phaseEnd()`. Skip the
  detail far away (`draw.distanceSq()`): a table is drawn out to 96 blocks (40 in the performance mode), and past 64 the
  casino draws only what its games' models leave out (vanilla stopped at 64), so draw there only what a far player
  would otherwise see as a hole, if anything. Since 1.2, `draw.effect(id, x, y, z, tint, scale)` plays one of the VFX layer's
  effects (`assets/<namespace>/vfx/<id>.json`) at a model point and
  `draw.sound(id, x, y, z, volume, pitch)` a sound for this player alone: what a client's own replay hits (Plinko's pegs and
  bins: the server sends the seed, not the flight). Since 1.14, `draw.readout(screen, leftLabel, left, rightLabel, right,
  font)` paints two values under their labels on a screen of the table's model: the table file's `layout.screens.readouts[screen]`
  (or `screens.readout`, a table with one), each an `origin`, `right`, `down`, `normal`, `offset` and its size in pixels `px`;
  the labels in the casino's label face, the values in the font `font` (a null value is a dim dash), drawn in model space
  once `render` returns, at most eight a table, within 8 blocks. Plinko and Mines show a
  player's bet and win with it, the wheel each seat's, each readout in the colours of the skin the cabinet shows. Since
  1.15, `view.skin()` is that skin's id ("classic" for the plain cabinet and on a table without skins) and `view.skinLayout()`
  its live layout from the art: what the game paints itself in that skin's look under the art's keys (Plinko's `board`, the
  Mines `mines.colours`, the wheel's `wheel.colours`, each skin's `palette`) and `parts`, its moving parts' models by name,
  registered for `draw.model` (the wheel's `hub` and `flapper`, the Mines `tile`); keep what you make of it by `skin()`. Since 1.16, `hud.press(cap)` presses one of the seat's button caps (`layout.caps`, `{"1": {"bet": [x, y, z]}}`:
  each seat's caps' top centres, which the casino draws): the player's arm reaches
  out and the cap sinks, everyone nearby seeing it; `hud.reach(x, y, z)` reaches for any point (Mines taps the tile
  clicked). Press them with the action, not instead: they are only looks. The framework presses `bet` for the Bet
  control's bet and `drop` or `spin` for a Ready. `draw.buffers()` / `pose()` draw anything else (Plinko's balls:
  one buffer of quads for every ball in flight). The coin flip tosses its coin in a parabola, turning over six times and a half
  or six, so it lands on the drawn side.
- **The players' hands** (1.2): `GameClient.hands(view, seat)` returns two points in model space, `{right x, y, z,
  left x, y, z}`, for that seated player's palms, or null (the default: the stool's sitting pose). The framework poses the
  player's model on every client as it draws it: each arm aimed from its shoulder at its palm, the body leaning from the
  waist when a palm is out of reach, the head following; a posed body is never faded to a ghost in the play view, and your
  own head is not drawn while the play camera shows your posed body. Craps holds the dice in the shooter's hands with it
  (`games/toss/TossClient.hands`): send the aim as an action so every client poses the same.
- **The dealer** (1.3): a table type whose layout names a `dealer` (its spot and heading) draws the mod's dealer there,
  in the table's dealer look (one of eight, changed by its placer or an operator sneaking and using it).
  `GameClient.dealer(view)` poses him: `Dealer(right, left, look, lean, bow)` (model-space points his hands reach for and
  his head looks at, any null for its rest pose; how far he leans in, 0 to 0.5 radians, and a nod), or null for `Dealer.REST`. Craps'
  stickman reaches his stick hand toward the dice and watches them. Since 1.18, `GameClient.dealerAt(view)` moves him for
  the frame (`{x, z, yaw}`, and a fourth number other than 0 to seat him on a stool as a seated player sits), and draws
  one at a layout that names no dealer, only while it returns a spot: arm wrestling's house champion sits on the free
  stool for a practice bout (`games/armwrestle/ArmWrestleClient.dealerAt`).
- **The camera**: the layout's poses; `Camera.FOLLOW` and `GameClient.camera(view)` move it per frame (a `Shot` in model
  space).

## Sounds

`Round.sound(id, volume, pitch)` plays at the table for everyone near: one of the mod's sound ids without a namespace
(`assets/letsgogambling/sounds.json`: `chip_place`, `chip_stack`, `chips_payout`, `card_flip`, `dice_felt`, `dice_rattle`,
`wheel_spin`, `ball_drop`, `reel_stop`, `win_small`, `win_big`, `bets_closed`, …; the subtitles come with them) or any
registered sound event as `"namespace:path"` (your own `sounds.json`). An unknown id plays nothing and counts as the
game's error. The framework plays the chips of a bet placed or taken back; the round's other cues are the game's (the
coin flip: the toss, the landing, then `chips_payout` when someone won, else `chips_sweep`).

## Events

`com.letsgogambling.api.event.GameEvent` on `NeoForge.EVENT_BUS`, for every table game: `RoundStart`, `BetPlaced`, `Win`,
`BigWin` (the server's big-win rule since 1.8: config `winCards.bigWinMultiplier` times the stake having won at least
`bigWinMinimum`, or `bigWinAmount` won; by default 10x with 10 won, or 5,000), `Jackpot` (posted just before its round's
`Win`; its `amount` is the jackpot before any winnings tax), `RoundEnd`. A `Result`'s `returned` is what the player was
paid, after any winnings tax of the table's casino. `Result.counted()` is false for play the public boards
leave out (a casino owner's own bets, a tournament's virtual chips): rewards should skip it. Every event carries `game()`
(your id), `level()` and `table()`, and since 1.5 `tournament()`: the tournament the table plays for (its amounts are
virtual tournament chips), or null for real money. They are read-only and fire after the money moved. Since 1.13
`Result.spectator()` is true for a player whose round was only bets in its spectator pool (an arm wrestle's onlookers):
"won an arm wrestle" is a `Win` at `arm_wrestle` with `spectator()` false.

`com.letsgogambling.api.event.TournamentEvent` (1.5), on the same bus: `Start` (entrants, the prize pool in cents) when a
tournament begins; one `Result` per entrant when it finishes (`player`, `name`, `place` (0: not qualified), `prize` in
cents as received, the final virtual `stack`, `rounds` played, the Crate `keys` and the `cosmetic` won, if any), then `End`
(`cancelled` false). A cancelled tournament posts only `End` (`cancelled` true and its `reason`: "operator", "too_few",
"nobody_qualified", "host_closed", "server_down", "disabled", "host"); every fee was given back. Each carries `server()`,
`tournament()` (its id), `number()` (what players type), `game()` and `host()` (the casino ledger, null for the server).

`com.letsgogambling.api.event.QuestEvent` (1.6), on the same bus: `Complete` when a player's daily or weekly quest is
complete and its reward has been given (at once, or at the login that pays a quest completed while they were away; once
per quest and period): `player()`, `name()`, `quest()` (its id in the data packs' pool), `period()` ("daily" or
"weekly"), the `chips()` (cents) and `keys()` given after the server's caps, and the `cosmetic()` unlocked (null: none, or
already owned). The mod's own quests count from the events above (a result with `counted()` false never does, except
tournament rounds for a quest that takes them).

`com.letsgogambling.api.event.AccountEvent` (1.7), on the same bus, for an account away from the tables: `Transaction`
for every line of the books (`account()`, `name()`, `tx()`, `delta()` and `balance()` in cents, `reason()`, `ref()`,
`player()` false for a casino ledger's or the server's own line), in the order written, **posted at the end of the server
tick** it was written in (never inside a money movement: what a listener moves becomes a transaction of the next tick);
`KeyDrop` when a player earns a Crate Key by playing (`source()`: mining, combat, fishing, loot_chest, structure,
advancement, playtime, casino; `pity()`); `CrateOpen` when a crate's prize is handed to the player (`crate()`, `tier()`,
`prize()`: when the strip stops, or at their next login).

```java
NeoForge.EVENT_BUS.addListener(GameEvent.Win.class, e -> {
    if (e.game().equals("coin_flip") && e.result().counted()) { /* a quest step */ }
});
```

## Threading rules

- **Registration**: `LetsGoGamblingApi.register` from your mod's constructor (any thread FML constructs mods on: it is
  synchronized); after the blocks are registered it throws.
- **Server thread only**: every `Game` hook, the `Round` calls, `GameEvent` listeners. Use the `Round` you are handed
  inside that hook (a call after the round finished is refused). A hook runs inside the server tick: keep it short and
  never block (no I/O, no waiting on other threads).
- **Render thread only**: `com.letsgogambling.api.client` (`GameClient` and its `View`, `Draw`, `Hud`); register it from a
  client-only `@Mod(dist = Dist.CLIENT)` entry point. A `View` is the client's copy of what the server sent; never reach
  the integrated server's objects from the render thread. `Hud.send` is the only way to ask the server for anything.
- **Data packs** (JSON games) load with the server's data on the server thread; a reload applies between rounds.

## Security model

The framework assumes hostile clients and checks everything itself; a game cannot opt out.

| A game (or a client) tries to | The framework |
|---|---|
| pay more than a bet type's `pays` | refuses the settlement (-1), logs it, moves nothing |
| settle a bet twice, settle a bet that was never staked, pay anyone but the bet's owner | refuses (there is no call that pays a player directly) |
| take a player's money outside that player's own action | refuses (`stake` needs the `Act` being handled) |
| stake past the balance, the player's own limits, a casino's exposure limit, a closed table | the books refuse it (one checkpoint for every game) |
| stake before the round's seed is committed, or draw outside a round | refuses (provably fair is the only way) |
| act out of phase, out of range, with too many or non-finite values | the action is refused before the game sees it |
| send a malformed or oversized action packet, from afar, from another seat or not seated | dropped on decode or refused before the game |
| flood actions | each player's actions share one rate limit with the built-in games |
| leave money in escrow | finishing, aborting and fast-forwarding refund every open bet; a table gone at start-up gives its escrow back |
| throw from a hook or never move the round on | the round is called off and refunded; the table goes on |

Every movement is a books transaction (journal, history line, audit); every refused call is logged as the game's error
and counted (`ApiGame.violations`), and stays refused. The mod's own tests play a malicious game
against these rules, and the sample addon with every balance checked to the cent.

What it is not: a sandbox. The checks bind every call through the API; an addon is Java code in the same JVM, and one that
reaches into the mod's internals by reflection is outside them (as with any mod, install addons you trust). The
compatibility policy covers `com.letsgogambling.api` only.

## A world without your mod

A world saved with an addon's tables and loaded without the addon:

- NeoForge warns once: `coinflip (version 1.0.0 -> MISSING)`. The table's blocks load as air (vanilla logs "Recoverable
  errors when loading section … Unknown registry key … coin_flip_table -> using default" for each chunk section that held
  one) and its saved state is skipped ("Skipping BlockEntity with id letsgogambling:table"). Built-in tables are untouched.
- Money: a clean stop has already settled or refunded every round (fast-forward). A stake left in escrow by a crash is
  given back at start-up ("[escrow] round … has no table any more: … given back"), so no balance is lost.
- A player seated at such a table stands up; its items vanish from inventories (vanilla); history lines keep the game's id
  (shown as the id when its name is gone); leaderboards set to the game show every game; its per-game statistics stay in
  the save and come back with the addon.
- Putting the addon back does not bring the tables back (they were saved as air): place them again.

## Data-driven games (JSON)

A data pack adds a game with `data/<namespace>/letsgogambling/games/<name>.json`; it is played on the **Game Table** (its
manager picks the game with sneak + use, between rounds). Example (shipped: `high_low.json`, `gem_wheel.json`):

```json
{
  "name": "High or Low",
  "draw": { "pick": 10 },
  "bets": [
    { "key": "low", "label": "Low 1-5", "wins": "1-5", "pays": "1.94", "min": "1", "max": "1000" },
    { "key": "seven", "label": "Lucky 7", "wins": [7], "pays": "9.7", "max": "250" }
  ]
}
```

- `name`: 1 to 32 characters, shown in the HUD and on the felt.
- `draw`: `{"pick": N}` (a number 1..N, N 2..1000) or `{"outcomes": [{"id": "coal", "weight": 50, "label": "Coal"}, ...]}` (2..64 outcomes,
  weights 1..1,000,000, ids `[a-z0-9_]`, a label up to 24 characters: by default the id
  capitalised); one draw a round from the committed stream.
- `bets` (1..24): `key` (`[a-z0-9_]`), `label` (up to 24 characters), `wins` (numbers and `"a-b"` ranges for a pick,
  outcome ids otherwise), `pays` (the return per 1 staked, stake included, at most two decimals, 1 to 10,000), `min` /
  `max` (default 1 and 1,000; multiples of 0.25).
- Every bet returns at most 100%: P(win) x pays <= 1. A file breaking any rule is left out, with the reason in the log.
- Limits: one draw per round, no decisions after betting closes, fixed payouts, no jackpots, bets picked in the HUD (no
  felt layout), the name and labels are literal text (a data pack cannot add translations). Anything more is a mod.
