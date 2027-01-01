# Let's Go Gambling! — KubeJS and FTB Quests

Server scripts can react to everything that happens at the casino and make a few checked calls into its books. Both are optional: Let's Go Gambling! never needs KubeJS or FTB Quests, and without them nothing here loads.

Tested with KubeJS **2101.7.2-build.377** and Rhino **2101.2.7-build.85** (NeoForge 1.21.1), FTB Quests **2101.1.36**,
FTB XMod Compat **21.1.12**, FTB Library 2101.1.37, FTB Teams 2101.1.11 and Architectury 13.0.11.

Contents: [Install](#install) · [Events](#events) · [The LetsGoGambling binding](#the-letsgogambling-binding) ·
[Server options](#server-options) · [What a script can and cannot do](#what-a-script-can-and-cannot-do) ·
[FTB Quests](#ftb-quests) · [Big wins on Discord](#big-wins-on-discord) · [The examples](#the-examples)

## Install

1. Install KubeJS (with Rhino) for NeoForge 1.21.1 next to this mod. On the server's log, `Found plugin source
   letsgogambling` says the bridge is on.
2. Copy the scripts you want from `server_scripts/` here to `<instance>/kubejs/server_scripts/` and run `/reload` (or
   restart).
3. For FTB Quests: install FTB Quests (with FTB Library, FTB Teams, Architectury). Its native casino task needs nothing
   else. For script-driven tasks and rewards, add FTB XMod Compat too. The example chapter goes from `ftbquests/chapters/`
   here to `<instance>/config/ftbquests/quests/chapters/`.

Everything here is server-side. FTB Quests and KubeJS must be on the clients as well, as those mods require.

## Events

Group `LetsGoGamblingEvents`, server scripts. Each one is a Game API event (`com.letsgogambling.api.event`, [API.md](../../API.md)) posted
after the money moved; a handler gets:

| Field | What it is |
|---|---|
| `e.event` | the Game API event; call its accessors: `e.event.game()`, `e.event.result().multiplier()` |
| `e.player` | the online player it concerns, or null (round start/end, a tournament's start/end, a casino ledger's line) |
| `e.playerId` | their UUID, or null |
| `e.server` | the server |

| Event | Game API event | Its accessors (`e.event.…()`) |
|---|---|---|
| `roundStart` | `GameEvent.RoundStart` | `game`, `table`, `round`, `tournament` |
| `betPlaced` | `GameEvent.BetPlaced` | `player`, `name`, `amount` (cents), `reason` ("bet:red", "double", ...) |
| `win` | `GameEvent.Win` | `result()`: `player`, `name`, `wagered`, `returned` (cents), `multiplier`, `counted`, `spectator` |
| `bigWin` | `GameEvent.BigWin` | as `win`, when the server's big-win rule says so (config `winCards.*`) |
| `jackpot` | `GameEvent.Jackpot` | `player`, `amount` (cents) |
| `roundEnd` | `GameEvent.RoundEnd` | `round`, `results()` (a list of results as in `win`) |
| `keyDrop` | `AccountEvent.KeyDrop` | `account`, `name`, `source` (mining, combat, fishing, loot_chest, structure, advancement, playtime, casino), `pity` |
| `crateOpen` | `AccountEvent.CrateOpen` | `account`, `name`, `crate`, `tier`, `prize` (a copy) |
| `transaction` | `AccountEvent.Transaction` | `account`, `name`, `tx`, `delta`, `balance` (cents), `reason`, `ref`, `player` (false: a casino ledger or the server) |
| `tournamentStart` | `TournamentEvent.Start` | `number`, `game`, `host`, `entrants`, `pool` |
| `tournamentResult` | `TournamentEvent.Result` | `number`, `player`, `name`, `place`, `prize`, `stack`, `rounds`, `keys`, `cosmetic` |
| `tournamentEnd` | `TournamentEvent.End` | `number`, `cancelled`, `reason` |
| `questComplete` | `QuestEvent.Complete` | `player`, `name`, `quest`, `period`, `chips` (the dollar reward, in cents; the name is kept), `keys`, `cosmetic` |

Amounts in events are **cents** (100 = $1; the balance is dollars). `counted()` is false for play the public boards leave out (a casino
owner's own bets at their casino, a tournament's virtual chips): rewards should skip it. Every game posts these events,
including addons' games. `transaction` covers every line of the books (bets, payouts, gifts, the shop, rewards, scripts).
It is posted at the end of the server tick the line was written in, so money a handler moves becomes a new transaction
for the next tick. A busy server writes many lines, so filter them.

**Won an arm wrestle** is the `win` event with `e.event.game()` `"arm_wrestle"` and `result().spectator()` false: its
result's `returned` is the pot less the rake, `wagered` the winner's stake (a draw gives both stakes back and is no win).
An onlooker whose bet in the spectators' pool won has a `win` there too, with `spectator()` true. A quest counts it with the
Casino task's mode `rounds_won` and game `arm_wrestle`, and a daily or weekly casino quest (a datapack's
`data/<ns>/letsgogambling/quests/*.json`) with `"task": "wins"` and `"game": "arm_wrestle"`; both count an onlooker's winning
pool bet as a round won at that game too.

```js
LetsGoGamblingEvents.bigWin(e => {
  const r = e.event.result()
  if (r.counted()) e.server.tell(Text.gold(`${r.name()} won ${r.multiplier().toFixed(1)}x at ${e.event.game()}!`))
})
```

## The LetsGoGambling binding

Server scripts get the global `LetsGoGambling` (the class `com.letsgogambling.economy.Scripts`). Amounts are **dollars** (12.5 is
twelve and a half). A player is a player object, a name or a UUID string, and must be online.

| Call | Returns | What it does |
|---|---|---|
| `apiVersion()` | "1.10.0" | the Game API version |
| `games()` | list | every table game's id |
| `balance(player)` | dollars | their balance (0 when offline) |
| `credit(player, dollars, reason)` | true / false | **creates** dollars in their balance, within `scripts.maxDollarsPerDay` (0 by default: always refused) |
| `debit(player, dollars, reason)` | true / false | takes dollars to the house: needs `scripts.allowDebit` and the balance; never during the player's break or self-exclusion |
| `grantKeys(player, n, reason)` | true / false | gives 1 to 64 Crate Keys, within `scripts.maxKeysPerDay` (0 by default: always refused) |
| `createTournament(game, rules, startMinutes)` | its number, or 0 | a tournament the server hosts, registering for 0 to 1,440 minutes; `rules` as `/letsgogambling tournament create` takes them ("fee=10 minutes=30 payout=top3"); no added money, keys or cosmetic from a script |
| `startTournament(number)` | true / false | starts a registering tournament now (it needs its minimum of entrants) |
| `leaderboard(board, game, n)` | list of `{name, value}` | the top 1 to 100: `top_winners`, `biggest_win`, `most_played`, `net_profit`, `tournament`; `game` "" for every game; values in dollars (rounds for most_played) |
| `leaderboard(board, game, n, period)` | list of `{name, value}` | the same for `period` `"all"`, `"week"` (this week) or `"season"` (this season) |
| `refusal()` | text | why the last refused call was refused (empty after one that went through) |

A **reason** is 1 to 32 characters of `A-Z a-z 0-9 _ . -`. Every credit, debit and key gift is one line of the books
(`script_credit:<reason>`, `script_debit:<reason>`, `script_keys:<n>:<reason>`). It shows in the player's transaction
history under Admin, in the audit log, and as a `transaction` event, and `/letsgogambling rollback` can reverse it like any
admin line. A refused call changes nothing and is logged (`[scripts] refused: ...`).

Refusals: `no_player`, `bad_reason`, `bad_amount` (not a positive multiple of $0.25, or past the books'
maximum), `not_server_thread`, `credit_off`, `credit_cap`, `keys_off`, `keys_cap`, `debit_off`, `player_paused`,
`insufficient`, `books`, `tournament_words`, `tournament_prizes`, a tournament refusal (`tournament_game`,
`tournament_fee`, `tournament_same_game`, `error.letsgogambling.tournament_too_few`, ...), `bad_board`, `bad_game`,
`no_server`.

```js
ServerEvents.basicCommand('bonus', e => {
  if (!LetsGoGambling.credit(e.player, 10, 'daily_bonus')) e.respond(Text.of('No bonus: ' + LetsGoGambling.refusal()))
})
```

## Server options

`letsgogambling-server.toml`, section `scripts` ([CONFIG_REFERENCE.md](../CONFIG_REFERENCE.md)), read live:

| Option | Default | Meaning |
|---|---|---|
| `maxDollarsPerDay` | 0 | dollars scripts may create for one player in a UTC day; **0: scripts never create money** |
| `maxKeysPerDay` | 0 | Crate Keys scripts may give one player in a UTC day; 0: none |
| `allowDebit` | true | scripts may charge a player (money goes to the house) |

The day's counts are saved with the world, so a restart does not reset them. Keys are never sold for dollars by default
(`crates.keyPurchase`). A script that charges dollars and then gives keys is selling them, so enable `maxKeysPerDay` only
for scripts you have read.

## What a script can and cannot do

- Money moves only through the casino's books, with the script's reason: never around them, never negative, never
  silently. Money is created only within the per-player day cap the operator set, which is off by default.
- The player's limits apply. A break or self-exclusion refuses a charge, as it refuses bets, shop buys and crate openings.
- A script's tournament follows the server's tournament rules: entry fee cap, rake cap, one per game, the active-tournament
  cap. It never puts up house money, keys or cosmetics. An operator's command can.
- **Not a sandbox.** A KubeJS server script is server code: it could reach the mod's internals through `Java.loadClass`, as
  any mod could. The checks above stop mistakes (a loop, a typo, a pack's script you have not read closely). They do not
  stop a deliberately hostile script. Install scripts you trust, as you would mods.

## FTB Quests

Two supported paths:

**1. The native task type `letsgogambling:casino`** (no script needed). In the quest book, add a task of type *Casino*:

| Field | Values |
|---|---|
| `mode` | `rounds_won`, `wagered` (dollars), `multiplier` (win this many times your stake in one round, once), `keys` (Crate Keys earned by playing) |
| `game` | a table game's id (`roulette`, `game_table`, ...), or empty for any game (ignored for keys) |
| `value` | the target: rounds, dollars, the multiplier (2 = 2x) or keys |

Progress comes from the Game API's events, from counted results only: never a casino owner's own bets at their casino,
never a tournament's virtual chips. Keys count only when earned by playing. The progress is the FTB team's, as with any FTB
Quests task. In a chapter file:

```
{ id: "4852000000000202", type: "letsgogambling:casino", mode: "wagered", value: 50.0d }
```

**2. KubeJS + FTB XMod Compat custom tasks and rewards**, for anything the native task does not count. A *Custom* task
gets its target from `FTBQuestsEvents.customTask('<task id>', e => e.setMaxProgress(n))`, and a script adds progress
from a casino event with `FTBQuests.getServerDataFromPlayer(player).addProgress('<task id>', n)`. A *Custom* reward runs
`FTBQuestsEvents.customReward('<reward id>', e => ...)`, where a dollar reward calls `LetsGoGambling.credit` and stays within
`scripts.maxDollarsPerDay`. See `server_scripts/letsgogambling_ftbquests.js` with the example chapter.

**Rewards:** Crate Keys are FTB Quests' own *Item* reward (`letsgogambling:crate_key`), and XP and items need nothing from
this mod. There is **no native dollar reward type**. FTB Quests marks a reward claimed whatever its claim does, so a dollar
reward refused by the operator's cap would be lost without a trace. The only way to create money from a quest is
therefore the scripted reward, which can tell the player and is held to the same cap as every script.

FTB Quests has no stable API for task types: they live in `dev.ftb.mods.ftbquests.quest.task`, outside its `api` package.
`TaskTypes.register` is public, and FTB's own addons and others use it. If a later FTB Quests changes it, Let's Go Gambling! logs
a warning and skips the native task instead of failing; the KubeJS path keeps working.

## Big wins on Discord

Let's Go Gambling! announces big wins and jackpots in the game's chat when `announcements.enabled` is on (config, off by
default). It has no network or Discord code, and a KubeJS script cannot open a network connection either
(KubeJS's class filter denies `java.net`). Two ways to get the announcements into a Discord channel:

1. **A chat bridge mod** you may already run (one that copies server messages to Discord): turn on
   `announcements.enabled`; the bridge posts the casino's lines with the rest of the chat. Check that your bridge relays
   system messages, not only players' chat.
2. **This folder's script and relay**, with nothing else installed:
   - `server_scripts/letsgogambling_discord.js` (KubeJS) writes each big win of at least `MIN_WIN` dollars and each jackpot
     to `<instance>/kubejs/data/letsgogambling_discord.json`, the latest 50, each with a growing id. Edit `MIN_WIN` at its top.
   - `discord_relay.py` (Python 3.8+, no packages) runs beside the server and posts every new one to a webhook. In
     Discord: the channel's settings, Integrations, Webhooks, New Webhook, Copy Webhook URL. Then:

     ```
     set LETSGOGAMBLING_DISCORD_WEBHOOK=https://discord.com/api/webhooks/...      (Windows; export ... on Linux)
     python discord_relay.py <instance folder>
     ```

     It checks the file every 5 seconds, posts with mentions switched off (a player called `everyone` pings nobody),
     waits when Discord says to slow down, and remembers the last id it posted in `letsgogambling_discord.json.posted`. On
     its first start it skips what was already there. `--once` posts what is new and exits (for cron or Task Scheduler).
   - `test_discord_relay.py` checks the relay against a fake webhook on your machine: `python test_discord_relay.py`.

The amounts are what the player won beyond their stake, after any winnings tax; a tournament's virtual chips and a
casino owner's own bets at their casino are never posted. Keep the webhook URL private: anyone who has it can post to
the channel.

## Crate prizes

A crate's prizes are data, not script events: KubeJS loads `kubejs/data` as a data pack, so a pack adds to a crate's pool
with a file there, in its own namespace, e.g. `kubejs/data/mypack/letsgogambling/crates/more_rares.json`:

```json
{"crate": "letsgogambling:crate_strongbox",
 "tiers": [{"id": "rare", "entries": [{"stack": {"id": "minecraft:diamond", "count": 3}, "weight": 2}]}]}
```

Its tiers' `entries` join the crate's tier of the same `id`; a tier with a new id (with `weight`, `colour`, `buyback` and
`shards`) goes after the crate's own. The Treasure Chest and the Jewel Case (`letsgogambling:crate_treasure`,
`letsgogambling:crate_jewel`) ship without prizes and are made of what a pack adds. `/reload` applies a change; the log
names a file with a mistake. The handbook's Data packs page has the crate file's fields.

## The examples

| File | What it shows |
|---|---|
| `server_scripts/letsgogambling_events.js` | every event, logged with `[hr-example]`; a big win, a jackpot and an arm wrestle won announced |
| `server_scripts/letsgogambling_commands.js` | the binding behind an operator command `/hrdemo api / balance / credit / debit / keys / top / tournament / start` |
| `server_scripts/letsgogambling_ftbquests.js` | a Custom task counted from wins and a Custom reward paid through `LetsGoGambling.credit` |
| `server_scripts/letsgogambling_discord.js` | big wins and jackpots written to an outbox file for `discord_relay.py` ([Big wins on Discord](#big-wins-on-discord)) |
| `ftbquests/chapters/high_roller.snbt` | an FTB Quests chapter: the Custom task quest and four native casino tasks |

The log's `[hr-example]` lines show each event and each answer.
