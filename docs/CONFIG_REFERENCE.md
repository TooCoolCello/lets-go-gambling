# Let's Go Gambling!: configuration reference

Files: `config/letsgogambling-server.toml` (a copy in `<world>/serverconfig/` overrides it for that world; sent to each
client when it joins), `config/letsgogambling-common.toml` and `config/letsgogambling-client.toml` (each player's own).
A value that is not allowed is replaced when the file loads (a number out of range by the nearest bound, anything
else by the default) and the server log names the option, the value, what is allowed and what is used.

**Takes effect.** *live*: at once when the file is reloaded (an edit on disk, the mod's config screen, a preset);
*next round*: tables take the game rules up between rounds, never into a round in flight; *next join*: a client
reads the server's values when it joins (singleplayer at once); */reload*: read with the data packs; *restart*:
read when the server starts. Client options take effect at once.

## Presets

`/letsgogambling preset` shows the active preset (`preset.active`), the options set by hand since, the presets loaded
and any warnings; `/letsgogambling preset <name>` (or `<name> dry-run`) lists every option it would change (old -> new,
when it takes effect); `<name> apply` writes them to the config file, keeping the options set by hand (their value
differs from the active preset's) unless `<name> apply force`. Permission level 2; every apply is in the audit log.
A preset names only the options it sets; any other option takes its default, so `standard` is exactly the
defaults. Presets manage only the options some preset names (marked in the tables below); a data pack replaces a
preset with a file of the same name (`data/letsgogambling/letsgogambling/presets/<name>.json`) or adds one.

| Preset | Intent |
|---|---|
| `standard` | The defaults: every option as the mod ships it. Applying it puts back what a preset changed (hand-tuned options stay unless forced). |
| `casual` | A friendly server: small stakes, keys come a little easier, no tax, player casinos kept well covered, player limits on (each player sets their own). |
| `hardcore` | A survival economy: chip plaques drop on death, keys are scarce, crates give fewer vanilla rewards, player casinos pay a 1% turnover tax. |
| `high_roller` | Big money: table limits ten times the standard ones, a casino key needs a real stake, player casinos may take bigger bets against their bankroll and pay a 5% tax on what their players win. |
| `large_server` | Many players: every client in its performance mode (simpler distant tables, reduced effects), fewer table actions per second, idle seats freed sooner, no baccarat card squeeze, a shorter transaction history per player, packed sooner when idle (memory). |

## Server (`letsgogambling-server.toml`)

### `general`: General casino behaviour

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `keepChipsOnDeath` (preset) | true, false | live | true | true | **false** | true | true | Chip plaques (bearer chips) stay in the inventory when a player dies (like a soulbound item). Balances never drop. |
| `idleRoundsBeforeStandUp` (preset) | 0 ~ 1000 | next round | 12 | 12 | 12 | 12 | **6** | Seated players who place no bet for this many rounds are stood up (0 = never). |
| `actionsPerSecond` (preset) | 2 ~ 100 | live | 14 | 14 | 14 | 14 | **10** | Rate limit for table actions per player (excess packets are dropped). |
| `seatRange` | 2.0 ~ 16.0 | live | 5.0 | 5.0 | 5.0 | 5.0 | 5.0 | Max distance (blocks) from a seat to sit down. |
| `minimumHouseEdgePercent` | -100.0 ~ 50.0 | next round | 0.5 | 0.5 | 0.5 | 0.5 | 0.5 | Configurations whose house edge falls below this percentage are rejected (logged, defaults used). |
| `giveHandbookOnFirstJoin` | true, false | live | true | true | true | true | true | Give each player a Casino Handbook the first time they join the world. |
| `jackpotCue` | true, false | live | false | false | false | false | false | When a jackpot is won, a quiet siren for every player farther than 48 blocks from the machine or in another dimension (everyone within 48 blocks always hears it and sees its lights) |

### `currency`: Money: every player has an account balance in dollars on the server; chip plaques are its bearer form

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `provider` | AUTO, BUILTIN, NUMISMATIC, LIGHTMANS | restart | AUTO | AUTO | AUTO | AUTO | AUTO | Where balances live: AUTO (Numismatic Overhaul's purses when that mod is installed and the casino's own accounts hold no money yet, kept from then on in this world; otherwise the casino's own accounts), BUILTIN (the casino's own accounts), NUMISMATIC (the players' Numismatic Overhaul purses; needs its NeoForge port or the Fabric original through Sinytra Connector) or LIGHTMANS (the players' Lightman's Currency bank accounts; needs the mod). One per server; change it only with the server stopped, then move balances with /letsgogambling migrate. |
| `lightmansChain` | any text | restart | main | main | main | main | main | Lightman's Currency coin chain the casino uses |
| `lightmansUnitsPerDollar` | 1 ~ 1000000000 | restart | 100 | 100 | 100 | 100 | 100 | Value of one dollar in that chain's smallest coin (core units). It must turn the smallest casino amount ($0.25) into whole coins: a multiple of 4. Under a multiple of 100 a payout that is no whole coin is rounded down. |
| `numismaticBronzePerDollar` | 1 ~ 1000000000 | restart | 100 | 100 | 100 | 100 | 100 | Numismatic Overhaul: bronze coins (its smallest; 100 bronze = 1 silver, 100 silver = 1 gold) a dollar is worth. 100: a dollar is a silver coin and a cent a bronze one |
| `numismaticRounding` | EXACT, HOUSE | restart | EXACT | EXACT | EXACT | EXACT | EXACT | Numismatic Overhaul: an amount that is no whole number of bronze is EXACT (refused) or HOUSE (rounded the house's way: a stake up, a payout down). Every casino amount, payouts included, converts exactly when numismaticBronzePerDollar is a multiple of 100; any other rate needs HOUSE |
| `migrationRate` | 1.0E-4 ~ 10000.0 | live | 1.0 | 1.0 | 1.0 | 1.0 | 1.0 | /letsgogambling migrate: dollars credited in the target currency per built-in dollar |
| `creativeDeposits` | true, false | live | false | false | false | false | false | Chip plaques deposited by players in creative mode count (off: a creative inventory cannot mint money) |
| `legacyChips` | true, false | live | false | false | false | false | false | Chips without a serial (from old worlds, or made by commands) are deposited at face value. Off (the default), only plaques minted by withdrawals count: turn it on for a world with old chips still to spend. |

### `wallet`: Wallet (the item that shows your balance on the screen)

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `required` | true, false | live | false | false | false | false | false | Players must wear a wallet to sit at a table or machine |
| `autoDeposit` | true, false | live | true | true | true | true | true | Chip plaques picked up while wearing a wallet go straight into the balance |

### `casino`: Player-run casinos: tables linked to a Casino Ledger pay from its bankroll

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `exposureFraction` (preset) | 0.01 ~ 1.0 | live | 0.25 | **0.2** | 0.25 | **0.5** | 0.25 | A bet at a linked table is accepted only if the worst case of every open bet on its ledger, this one included, stays within this share of the bankroll, so a casino can always pay |
| `excludeOwnerBets` | true, false | live | true | true | true | true | true | Bets by a casino's owner (or its team) at their own tables count only in the casino's own statistics: not on the leaderboards, for advancements or for Crate Key chances (anti wash trading) |
| `singleplayerOwnerIsAdmin` | true, false | live | true | true | true | true | true | Tables placed by the singleplayer (or LAN host) owner are admin tables (the infinite house bankroll), as an operator's are; off: they need a Casino Ledger like any player's (unlinked player tables are not playable) |
| `operatorMachineSkins` | OPERATORS, PLAYERS | live | OPERATORS | OPERATORS | OPERATORS | OPERATORS | OPERATORS | Who decides what skin operators' machines (admin tables) show. OPERATORS: whoever manages the machine, and it stays. PLAYERS: a machine takes the skin of the player at it and keeps it until one with another skin sits down, unless its own settings say "Always one look". At a player's casino its owner decides this for each machine |
| `linkRange` | 1 ~ 512 | live | 64 | 64 | 64 | 64 | 64 | How far (blocks) a table may stand from the Casino Ledger it is linked to |
| `houseName` | any text | live | (empty) | (empty) | (empty) | (empty) | (empty) | The name the admin house's tables print on their felts (a linked table prints its casino's: the name its managers set on the Casino Ledger, else "<owner>'s Casino"); empty: "Grand Casino" in the player's language. At most 32 characters |

### `casinoRadio`: Casino Radio: links to music, played by whoever is near the radio. Each player's own game opens the link, so the site it is on sees their IP address, as with any web page they open (each player can turn links off for themselves: audio.playRadioLinks)

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `allowLinks` | true, false | live | true | true | true | true | true | A radio can play a link to an MP3 or Ogg file, a web radio or a YouTube video; off: radios are silent |
| `linkSites` | a list of texts | live | archive.org, dropbox.com, dropboxusercontent.com, drive.google.com, cdn.discordapp.com, raw.githubusercontent.com, somafm.com, radioparadise.com, youtube.com, youtu.be | archive.org, dropbox.com, dropboxusercontent.com, drive.google.com, cdn.discordapp.com, raw.githubusercontent.com, somafm.com, radioparadise.com, youtube.com, youtu.be | archive.org, dropbox.com, dropboxusercontent.com, drive.google.com, cdn.discordapp.com, raw.githubusercontent.com, somafm.com, radioparadise.com, youtube.com, youtu.be | archive.org, dropbox.com, dropboxusercontent.com, drive.google.com, cdn.discordapp.com, raw.githubusercontent.com, somafm.com, radioparadise.com, youtube.com, youtu.be | archive.org, dropbox.com, dropboxusercontent.com, drive.google.com, cdn.discordapp.com, raw.githubusercontent.com, somafm.com, radioparadise.com, youtube.com, youtu.be | The sites a player's link may be on, parts of a site included ("dropbox.com" is also "dl.dropbox.com"). Operators and the singleplayer (or LAN host) owner may link to any site |

### `economy.tax`: A server tax on player-run casinos' tables only (the admin house's tables are never taxed)

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `mode` (preset) | NONE, WINNINGS, TURNOVER | live | NONE | NONE | **TURNOVER** | **WINNINGS** | NONE | NONE; WINNINGS: withheld from what a winning bet wins beyond its stake; TURNOVER: taken from the casino's bankroll on every stake it settles (reserved with the bet) |
| `rate` (preset) | 0.0 ~ 50.0 | live | 0.0 | 0.0 | **1.0** | **5.0** | 0.0 | Tax rate (percent) of what the mode taxes; 0 collects nothing |

### `economy.history`: Transaction history: each player's and casino's recent transactions, saved with the books; a round is one line

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `maxEntries` (preset) | 20 ~ 2000 | live | 200 | 200 | 200 | 200 | **100** | The most lines each account keeps; older ones are dropped (memory: about 120 bytes a line in use, about 6 while packed) |
| `maxDays` | 1 ~ 365 | live | 30 | 30 | 30 | 30 | 30 | Lines older than this many days are dropped |
| `idleMinutes` (preset) | 1 ~ 1440 | live | 10 | 10 | 10 | 10 | **3** | Minutes an account's lines stay unpacked in memory after it was last read or written; then they are kept compressed (a few KB an account) until it is again |

### `economy`: Economy

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `auditDays` | 0 ~ 3650 | restart | 90 | 90 | 90 | 90 | 90 | Days of the audit log (a file a day in <world>/letsgogambling/audit/) kept: older files are deleted at the first entry after a start and at each new day (UTC). /letsgogambling audit and the staff log read the last 31 files (0: every file, forever) |

### `playerLimits`: Player limits: optional limits each player sets for themselves (and operators set for them) on losses, wagers and session time, a break and a self-exclusion: /letsgogambling limits and the Limits screen

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `enabled` (preset) | true, false | live | false | **true** | false | false | false | Turn the limits on. Off: nothing is counted or checked, and the Limits screen and commands say so |
| `raiseDelayHours` | 0 ~ 720 | live | 24 | 24 | 24 | 24 | 24 | Hours before a player's own limit raised (or removed) takes effect; lowering one takes effect at once |
| `dayBoundary` | UTC, SERVER | live | UTC | UTC | UTC | UTC | UTC | When the daily limits start over: UTC (midnight UTC) or SERVER (midnight in the server's time zone) |

### `gifts`: Gifts: money a player gives another (sneak + use with a wallet), balance to balance

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `confirmThreshold` (preset) | 0 ~ 1000000000 | live | 1000 | **250** | **500** | **10000** | 1000 | Gifts of at least this many dollars ask the sender to confirm on a dialog that shows the amount and the recipient (at ten times this its Give button waits 3 seconds); 0 never asks |
| `recipientMustAccept` (preset) | true, false | live | false | false | **true** | false | **true** | A confirmed gift then waits for the recipient to accept it, its money held by the books meanwhile; declined, timed out, either player leaving or the server restarting: it goes back to the sender |
| `timeoutSeconds` | 10 ~ 600 | live | 60 | 60 | 60 | 60 | 60 | Seconds the sender has to confirm, and the recipient to accept; then nothing is given (held money goes back) |

### `tournaments`: Tournaments: an entry fee into a prize pool, the same virtual starting stack for everyone at the tournament's tables for a time limit, prizes by final stack (/letsgogambling tournament, the Casino Ledger's screen)

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `enabled` | true, false | live | true | true | true | true | true | Tournaments can be created, scheduled and joined. Off: none starts (running ones finish) |
| `schedule` | a list of texts | live | (empty) | (empty) | (empty) | (empty) | (empty) | Scheduled tournaments hosted by the server, one per line: "<days> <HH:mm> <game> [key=value ...]", days "daily" or a list like "mon,wed,fri"; keys: fee, stack, added, minutes, payout, rounds, min, max, rake (percent), keys, cosmetic, name, register (minutes of registration before the start). Example: "daily 20:00 roulette fee=10 minutes=30 payout=top3" |
| `timeZone` | a time zone id (UTC, Europe/Berlin, America/New_York, ...) | live | UTC | UTC | UTC | UTC | UTC | The time zone of the schedule's times (a zone id such as UTC, Europe/Berlin, America/New_York) |
| `registerMinutes` | 1 ~ 1440 | live | 10 | 10 | 10 | 10 | 10 | Minutes of registration before a tournament starts (a scheduled one's, and a new one's by default) |
| `startingStack` | 1 ~ 1000000 | live | 1000 | 1000 | 1000 | 1000 | 1000 | The starting stack every entrant gets, in tournament chips (virtual: never their balance) |
| `maxEntryFee` | 0 ~ 1000000000 | live | 100000 | 100000 | 100000 | 100000 | 100000 | The highest entry fee, in dollars (0: free tournaments only) |
| `minutes` | 1 ~ 1440 | live | 30 | 30 | 30 | 30 | 30 | How long a tournament plays by default, in minutes |
| `minRounds` | 0 ~ 1000 | live | 10 | 10 | 10 | 10 | 10 | Rounds an entrant must play to qualify for a prize, by default (anti-abuse: no prize for sitting out) |
| `minPlayers` | 1 ~ 100 | live | 2 | 2 | 2 | 2 | 2 | Entrants needed for a tournament to start; with fewer it is cancelled and every fee given back |
| `maxPlayers` | 2 ~ 1000 | live | 64 | 64 | 64 | 64 | 64 | The most entrants a tournament takes, by default |
| `payout` | winner, top3, top5, top10pct, or percentages from first place down summing to 100 (60,25,15) | live | top3 | top3 | top3 | top3 | top3 | The default payout: winner, top3, top5, top10pct, or percentages from first place down such as "60,25,15" |
| `maxRakePercent` | 0 ~ 50 | live | 10 | 10 | 10 | 10 | 10 | The most a host may keep of the entry fees, in percent (0: every dollar paid in is paid out) |
| `maxActive` | 1 ~ 64 | live | 8 | 8 | 8 | 8 | 8 | Tournaments registering or playing at once, server-wide |
| `closingGraceSeconds` | 0 ~ 600 | live | 60 | 60 | 60 | 60 | 60 | Seconds the rounds in flight when time runs out may take to finish; then any still open is void |
| `maxDowntimeMinutes` | 0 ~ 1440 | live | 15 | 15 | 15 | 15 | 15 | A tournament playing when the server stopped resumes with its clock paused, unless the server was down longer than this many minutes: then it is cancelled and every fee given back (0: always cancelled) |
| `maxKeyPrize` | 0 ~ 64 | live | 3 | 3 | 3 | 3 | 3 | The most Crate Keys an operator's tournament may give each paid place (keys are never bought with dollars) |

### `quests`: Daily and weekly quests: a set drawn by date from the data packs' quest pool (data/<ns>/letsgogambling/quests/*.json), the same for everyone; progress from real play, rewards within caps

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `enabled` | true, false | live | true | true | true | true | true | Quests count progress and give rewards. Off: nothing counts, nothing is paid |
| `timeZone` | a time zone id (UTC, Europe/Berlin, America/New_York, ...) | live | UTC | UTC | UTC | UTC | UTC | The time zone of the reset time (a zone id such as UTC, Europe/Berlin, America/New_York). Changing it, or the reset time or day, can move today or this week to another date: its quests are then drawn again and start from 0 |
| `resetTime` | a time of day, HH:mm (00:00 to 23:59) | live | 00:00 | 00:00 | 00:00 | 00:00 | 00:00 | When a new day's quests start, HH:mm in the time zone (a new week's too, on its day) |
| `weeklyResetDay` | MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, SUNDAY | live | MONDAY | MONDAY | MONDAY | MONDAY | MONDAY | The day a new week's quests start |
| `dailyCount` | 0 ~ 10 | live | 3 | 3 | 3 | 3 | 3 | Quests drawn for each day (from the pool's daily ones; fewer when the pool has fewer). From the next day |
| `weeklyCount` | 0 ~ 10 | live | 3 | 3 | 3 | 3 | 3 | Quests drawn for each week (from the pool's weekly ones). From the next week |
| `minStake` | a dollar amount, 0 or more (25, 2.5, 1k) | live | 5 | 5 | 5 | 5 | 5 | A round counts toward quests only with at least this much staked by the player in it (a quest may ask more) |
| `roundsPerMinute` | 1 ~ 600 | live | 12 | 12 | 12 | 12 | 12 | At most this many rounds a minute count toward a player's quests (the rest count for none) |
| `maxDollarsPerDay` | 0 ~ 1000000 | live | 250 | 250 | 250 | 250 | 250 | The most dollars quest rewards pay a player in a day (quests make this money; 0: no dollars, keys and cosmetics only) |
| `maxDollarsPerWeek` | 0 ~ 10000000 | live | 1500 | 1500 | 1500 | 1500 | 1500 | The most dollars quest rewards pay a player in a week |
| `maxKeysPerDay` | 0 ~ 64 | live | 3 | 3 | 3 | 3 | 3 | The most Crate Keys quest rewards give a player in a day |
| `maxKeysPerWeek` | 0 ~ 640 | live | 10 | 10 | 10 | 10 | 10 | The most Crate Keys quest rewards give a player in a week |
| `starterKeys` | 0 ~ 64 | live | 1 | 1 | 1 | 1 | 1 | First steps: Crate Keys for a player's first three counted rounds at each game, once a game, beside the caps above (0: no first steps) |

### `winCards`: Win Chips: a big win tosses its player a chip and keeps it in their Win Album (/letsgogambling album, the album key). This rule is also the Game API's BigWin event's and the big-win quests'

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `enabled` | true, false | live | true | true | true | true | true | Big wins make Win Chips (off: no chip and no album entry; the rule below still decides what a big win is) |
| `bigWinMultiplier` | 0.0 ~ 1000000.0 | live | 10.0 | 10.0 | 10.0 | 10.0 | 10.0 | A win is big when it paid this many times its stake or more (0: never by multiplier) |
| `bigWinMinimum` | a dollar amount, 0 or more (25, 2.5, 1k) | live | 10 | 10 | 10 | 10 | 10 | ...and won at least this much beyond its stake (dollars): no win chip for 10x a tiny stake |
| `bigWinAmount` | a dollar amount, 0 or more (25, 2.5, 1k) | live | 5000 | 5000 | 5000 | 5000 | 5000 | A win of at least this much beyond its stake (dollars) is big whatever its multiplier (0: never by amount) |
| `albumSize` | 1 ~ 200 | live | 50 | 50 | 50 | 50 | 50 | Win chips each player's Win Album keeps; past it the smallest win makes way |
| `photoSeconds` | 0 ~ 600 | live | 60 | 60 | 60 | 60 | 60 | With the Exposure camera mod: a photo taken within this many seconds of a big win, of its winner or by them, carries that win's chip (0: never; a win chip can still be attached from the album) |

### `announcements`: Big-win announcements: a line in everyone's chat when a player wins big or hits a jackpot, once their table has shown it: who, which game, and what they won beyond their stake after any winnings tax. Never a tournament's virtual chips nor a casino owner's own bets at their casino. The mod has no network code: a chat bridge mod can carry these lines to Discord, or see docs/kubejs (Big wins on Discord)

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `enabled` | true, false | live | false | false | false | false | false | Announce big wins (the Win Chips' rule, winCards.*) to everyone in chat |
| `jackpots` | true, false | live | true | true | true | true | true | ...and every jackpot, whatever its size (while enabled is on) |
| `minimumWin` | a dollar amount, 0 or more (25, 2.5, 1k) | live | 100 | 100 | 100 | 100 | 100 | Only a big win of at least this much beyond its stake (dollars) is announced (0: every big win) |

### `freePlay`: Free play: a switch at every table's seat to play with practice dollars instead of the balance. Practice dollars are nobody's money: they live only while the server runs, refill themselves, show nowhere (the HUD keeps the balance, which free play never moves) and count nowhere (no statistics, boards, quests, keys, advancements, Win Chips or jackpot). Never at a buy-in table or in a spectator pool

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `enabled` | true, false | live | true | true | true | true | true | Offer free play (off: the switch is gone, and a player still on it can only switch back) |
| `dollars` | any text | live | 10000 | 10000 | 10000 | 10000 | 10000 | The practice dollars a free-play bet can always take: each player's are filled back up to this when a bet needs more |

### `seasons`: Weekly and seasonal boards: besides every round since the casino opened, a Leaderboard can show this week's and this season's, counted from the same public rounds. The week is the quests' week (quests.timeZone, resetTime, weeklyResetDay). A finished week or season is archived (/letsgogambling season past), its boards start again at 0

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `weeklyBoards` | true, false | live | true | true | true | true | true | Count this week's boards |
| `seasonWeeks` | 0 ~ 52 | live | 4 | 4 | 4 | 4 | 4 | Weeks in a season (0: no seasons). A season starts with the week after the last one ended; a change applies to the season under way |
| `rewards` | true, false | live | false | false | false | false | false | Reward the best of each finished season's board below. Rewards make money: they are paid through the quests' caps (quests.maxDollarsPerDay/Week, maxKeysPerDay/Week), counting against them, and wait for a player who is away |
| `rewardBoard` | top_winners, biggest_win, most_played, net_profit | live | most_played | most_played | most_played | most_played | most_played | The board rewarded: top_winners, biggest_win, most_played or net_profit (every game) |
| `rewardDollars` | dollar amounts by place, comma-separated, at most 10 (100,50,25) | live | 100,50,25 | 100,50,25 | 100,50,25 | 100,50,25 | 100,50,25 | Dollars for the first, second, ... place, comma-separated (at most 10 places) |
| `rewardKeys` | Crate Keys by place, 0 to 64, comma-separated, at most 10 (2,1,1) | live | 2,1,1 | 2,1,1 | 2,1,1 | 2,1,1 | 2,1,1 | Crate Keys for the first, second, ... place, comma-separated (0 to 64 each) |

### `club`: The Players' Club: loyalty tiers (Member, Silver, Gold, Platinum, Diamond) from what a player wagered and how long they played at real-money tables (as the boards and quests count: never a tournament's chips, a casino kept off the boards, nor a casino owner's own bets at their casino). Tiers are kept for good; they unlock a cosmetic each and the high-limit tables. They never change odds or payouts and give no money

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `wagered` | four dollar amounts, Silver to Diamond, comma-separated (1000,10000,50000,250000) | live | 1000,10000,50000,250000 | 1000,10000,50000,250000 | 1000,10000,50000,250000 | 1000,10000,50000,250000 | 1000,10000,50000,250000 | Dollars wagered for Silver, Gold, Platinum and Diamond, comma-separated (a tier needs this and the hours below) |
| `hours` | four numbers of hours, Silver to Diamond, comma-separated (1,5,20,50) | live | 1,5,20,50 | 1,5,20,50 | 1,5,20,50 | 1,5,20,50 | 1,5,20,50 | Hours played for Silver, Gold, Platinum and Diamond, comma-separated: the time between a player's rounds, when they are at most 5 minutes apart |
| `cosmetics` | four cosmetic ids or -, Silver to Diamond, comma-separated | live | letsgogambling:title/club_silver,letsgogambling:title/club_gold,letsgogambling:title/club_platinum,letsgogambling:title/club_diamond | letsgogambling:title/club_silver,letsgogambling:title/club_gold,letsgogambling:title/club_platinum,letsgogambling:title/club_diamond | letsgogambling:title/club_silver,letsgogambling:title/club_gold,letsgogambling:title/club_platinum,letsgogambling:title/club_diamond | letsgogambling:title/club_silver,letsgogambling:title/club_gold,letsgogambling:title/club_platinum,letsgogambling:title/club_diamond | letsgogambling:title/club_silver,letsgogambling:title/club_gold,letsgogambling:title/club_platinum,letsgogambling:title/club_diamond | The cosmetic each of Silver, Gold, Platinum and Diamond unlocks, comma-separated (- for none) |
| `highLimitTier` | MEMBER, SILVER, GOLD, PLATINUM, DIAMOND | live | GOLD | GOLD | GOLD | GOLD | GOLD | The tier a player needs to sit at a high-limit table (/letsgogambling table highlimit) |
| `highLimitFactor` | 1 ~ 100 | live | 5 | 5 | 5 | 5 | 5 | A high-limit table's bet maximums are its game's (limits.*) times this; its minimums stay |

### `scripts`: Server scripts: what the KubeJS binding LetsGoGambling may do (docs/kubejs). Scripts read balances, start tournaments and read the boards freely; every credit, debit and key goes through the books with its reason

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `maxDollarsPerDay` | 0 ~ 1000000 | live | 0 | 0 | 0 | 0 | 0 | The most dollars scripts may create for a player in a day (UTC), e.g. as quest rewards. 0 (the default): scripts can never create money |
| `maxKeysPerDay` | 0 ~ 64 | live | 0 | 0 | 0 | 0 | 0 | The most Crate Keys scripts may give a player in a day (UTC). 0 (the default): none. A script that charges dollars for keys sells them, which crates.keyPurchase keeps off by default: enable both only if you mean it |
| `allowDebit` | true, false | live | true | true | true | true | true | Scripts may take dollars from a player's balance (a charge: the money goes to the house; never during their break or self-exclusion) |

### `rollback`: Admin rollback: /letsgogambling rollback reverses a player's transactions with compensating ones

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `permissionLevel` | 2 ~ 4 | live | 3 | 3 | 3 | 3 | 3 | Operator level that may use /letsgogambling rollback (a permission mod may also grant letsgogambling.rollback) |

### `crates`: loot crates (contents and odds: data/<ns>/letsgogambling/crates/*.json)

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `duplicateProtection` | true, false | live | true | true | true | true | true | Within the rarity tier drawn, skip prizes the player already unboxed from that crate while any other remains (tier odds unchanged) |
| `breakPermission` | EVERYONE, OPS | live | EVERYONE | EVERYONE | EVERYONE | EVERYONE | EVERYONE | Who may break a placed loot crate: EVERYONE (default) or OPS (permission level 2). Claim and protection mods apply either way (breaking fires the normal block-break event). |
| `keyPurchase` (preset) | true, false | live | false | false | false | false | false | Allow buying Crate Keys with dollars (prize counter / cashier entries holding keys). Off by default: keys are earned by playing, so crates stay non pay-to-win. |
| `gameplayItemWeight` (preset) | 0.0 ~ 10.0 | live | 1.0 | 1.0 | **0.5** | 1.0 | 1.0 | Weight multiplier for gameplay prizes (diamonds, netherite, totems, elytra...) in crate tables; 0 removes them entirely |
| `maxCashierValuePerKey` (preset) | a dollar amount, 0 or more (25, 2.5, 1k) | live | 40 | 40 | **20** | 40 | 40 | Cap on the expected cashier value (dollars) of the gameplay prizes one key yields; tables above it have their gameplay weights scaled down on load |

### `crates.keys`: Crate Keys are earned by playing (data/<ns>/letsgogambling/key_sources/*.json: per-source chances)

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `chanceMultiplier` (preset) | 0.0 ~ 20.0 | live | 1.0 | **1.5** | **0.5** | 1.0 | 1.0 | Multiplies every world source's chance (mining, combat, fishing, chests, structures, advancements, playtime). 0 = no keys from the world |
| `pityActions` (preset) | 0 ~ 100000 | live | 600 | **400** | **1200** | 600 | 600 | Guaranteed key after this many qualifying (non-casino) actions without one; 0 = off |
| `perHour` (preset) | 0 ~ 1000 | live | 4 | **6** | **2** | 4 | 4 | Most keys one player can earn per hour (all sources) |
| `perDay` (preset) | 0 ~ 10000 | live | 20 | **30** | **8** | 20 | 20 | Most keys one player can earn per day (all sources) |
| `diminishing` (preset) | 0.0 ~ 10.0 | live | 0.35 | 0.35 | **0.7** | 0.35 | 0.35 | Diminishing returns: each key in the last hour divides further chances by (1 + this x keys) |
| `perChunkPerDay` (preset) | 0 ~ 1000 | live | 2 | 2 | **1** | 2 | 2 | Most keys per chunk per day from mining and combat (stops farming one spot) |
| `afkSeconds` | 5 ~ 3600 | live | 90 | 90 | 90 | 90 | 90 | Fishing and playtime only count if the player moved or turned within this many seconds |
| `casinoChance` (preset) | 0.0 ~ 0.05 | live | 0.001 | **0.002** | **0.0005** | 0.001 | 0.001 | Flat chance of a key per qualifying casino round (never scaled by stake or winnings); 0 = off |
| `casinoMinStake` (preset) | a dollar amount, 0 or more (25, 2.5, 1k) | live | 25 | **5** | 25 | **250** | 25 | A casino round qualifies only with at least this much staked by the player in it |
| `casinoMinSecondsBetweenRounds` (preset) | 0 ~ 3600 | live | 20 | 20 | **60** | 20 | 20 | Seconds between two qualifying casino rounds of one player (stops spin spam) |
| `casinoPerHour` (preset) | 0 ~ 100 | live | 1 | **2** | 1 | 1 | 1 | Most casino-sourced keys per player per hour |
| `casinoPerDay` (preset) | 0 ~ 1000 | live | 2 | **4** | **1** | 2 | 2 | Most casino-sourced keys per player per day |

### `limits`: Limits are "min,max" in dollars, e.g. "1,5000". The minimum is also the smallest chip accepted at a chips table.

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `roulette` (preset) | "min,max" or "min,max,side": dollar amounts above 0, min at most max | next round | 1,2500,10000 | **1,500,2000** | 1,2500,10000 | **5,25000,100000** | 1,2500,10000 | Roulette: min, max per inside bet, max per outside bet |
| `blackjack` (preset) | "min,max" or "min,max,side": dollar amounts above 0, min at most max | next round | 5,10000,1000 | **1,1000,250** | 5,10000,1000 | **25,100000,10000** | 5,10000,1000 | Blackjack: min, max main bet, max side bet |
| `baccarat` (preset) | "min,max" or "min,max,side": dollar amounts above 0, min at most max | next round | 5,25000,2500 | **5,2500,500** | 5,25000,2500 | **25,250000,25000** | 5,25000,2500 | Baccarat: min, max Player/Banker, max Tie/Pairs |
| `cascade` (preset) | "min,max" or "min,max,side": dollar amounts above 0, min at most max | next round | 1,2500,2500 | **1,500,500** | 1,2500,2500 | **5,25000,25000** | 1,2500,2500 | Creeper Cascade: min, max per block, max per side bet |
| `slots` (preset) | "min,max" or "min,max,side": dollar amounts above 0, min at most max | next round | 1,500 | **1,100** | 1,500 | **5,5000** | 1,500 | Slots: min, max total bet per spin |
| `chicken` (preset) | "min,max" or "min,max,side": dollar amounts above 0, min at most max | next round | 1,1000 | **1,250** | 1,1000 | **5,10000** | 1,1000 | Chicken Cross: min, max bet per run |
| `crash` (preset) | "min,max" or "min,max,side": dollar amounts above 0, min at most max | next round | 1,1000 | **1,250** | 1,1000 | **5,10000** | 1,1000 | Crash: min, max bet per player per round |

### `roulette`: Roulette: la partage, the spin and the betting time

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `laPartage` | true, false | next round | false | false | false | false | false | European only: even-money bets lose half on zero. |
| `jackpotMaxWin` | 1000 ~ 1000000000 | next round | 250000 | 250000 | 250000 | 250000 | 250000 | Jackpot Roulette: the most one player's jackpot numbers can win in a round, in dollars (a straight up still pays at least 29 to 1) |
| `continuous` | true, false | next round | false | false | false | false | false | Spin even when no bets are placed (players are seated). |
| `bettingSeconds` | 5 ~ 120 | next round | 25 | 25 | 25 | 25 | 25 | Seconds the betting window stays open before each spin |

### `blackjack`: Blackjack: the shoe, the dealer's and the players' rules, the side bet and the timers

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `decks` | 1 ~ 8 | next round | 6 | 6 | 6 | 6 | 6 | Decks in the shoe |
| `dealerHitsSoft17` | true, false | next round | false | false | false | false | false | Dealer hits soft 17 (H17). false = dealer stands on all 17s. |
| `blackjackPays` | 3:2, 6:5 | next round | 3:2 | 3:2 | 3:2 | 3:2 | 3:2 | Blackjack payout: "3:2" or "6:5" |
| `doubleAfterSplit` | true, false | next round | true | true | true | true | true | Doubling down is allowed on a hand made by a split (DAS) |
| `doubleOn` | ANY_TWO, NINE_TO_ELEVEN, TEN_OR_ELEVEN | next round | ANY_TWO | ANY_TWO | ANY_TWO | ANY_TWO | ANY_TWO | ANY_TWO, NINE_TO_ELEVEN or TEN_OR_ELEVEN |
| `maxHands` | 2 ~ 4 | next round | 4 | 4 | 4 | 4 | 4 | Maximum hands per seat after re-splitting |
| `resplitAces` | true, false | next round | false | false | false | false | false | A pair of aces made by a split may be split again |
| `hitSplitAces` | true, false | next round | false | false | false | false | false | Split aces may take more than their one card |
| `surrender` | true, false | next round | true | true | true | true | true | Late surrender: give up half the bet once the dealer has checked for blackjack |
| `insurance` | true, false | next round | true | true | true | true | true | Insurance is offered when the dealer shows an ace |
| `perfectPairs` | true, false | next round | true | true | true | true | true | Perfect Pairs side bet |
| `penetration` | 0.5 ~ 0.9 | next round | 0.75 | 0.75 | 0.75 | 0.75 | 0.75 | Share of the shoe dealt before it is shuffled |
| `bettingSeconds` | 5 ~ 120 | next round | 20 | 20 | 20 | 20 | 20 | Seconds the betting window stays open before each deal |
| `actionSeconds` | 5 ~ 120 | next round | 20 | 20 | 20 | 20 | 20 | Seconds a player has to act on a hand before it stands |

### `baccarat`: Baccarat: the shoe, the commission, the side bets, the squeeze and the betting time

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `decks` | 1 ~ 8 | next round | 8 | 8 | 8 | 8 | 8 | Decks in the shoe |
| `commissionPercent` | 0 ~ 10 | next round | 5 | 5 | 5 | 5 | 5 | Banker commission percent |
| `noCommission` | true, false | next round | false | false | false | false | false | No-commission variant: banker wins pay 1:1 except a win on 6 pays 1:2 |
| `tiePays` | 8 ~ 9 | next round | 8 | 8 | 8 | 8 | 8 | Tie pays 8 or 9 to 1 |
| `pairBets` | true, false | next round | true | true | true | true | true | Player Pair / Banker Pair side bets (11:1) |
| `squeeze` (preset) | true, false | next round | true | true | true | true | **false** | Cinematic card squeeze reveal |
| `penetration` | 0.5 ~ 0.9 | next round | 0.85 | 0.85 | 0.85 | 0.85 | 0.85 | Share of the shoe dealt before it is shuffled |
| `bettingSeconds` | 5 ~ 120 | next round | 20 | 20 | 20 | 20 | 20 | Seconds the betting window stays open before each coup |

### `cascade`: Creeper Cascade: the betting time

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `bettingSeconds` | 5 ~ 120 | next round | 25 | 25 | 25 | 25 | 25 | Seconds the betting window stays open before each drop |

### `chickenCross`: Chicken Cross: the house edge

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `houseEdgePercent` | 0.0 ~ 10.0 | next round | 3.0 | 3.0 | 3.0 | 3.0 | 3.0 | House edge (percent) built into every multiplier ladder: cashing out on any lane returns 100 minus this on average. Below minimumHouseEdgePercent the default 3 is used. |

### `crash`: Crash: the house edge, the betting time and the highest multiplier

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `houseEdgePercent` | 0.0 ~ 10.0 | next round | 2.0 | 2.0 | 2.0 | 2.0 | 2.0 | House edge (percent): the share of rounds whose rocket explodes on the pad at 1.00x. Every cash-out target returns 100 minus this on average. Below minimumHouseEdgePercent the default 2 is used. |
| `bettingSeconds` | 5 ~ 60 | next round | 10 | 10 | 10 | 10 | 10 | Betting countdown before each launch |
| `maxMultiplier` | 2 ~ 10000 | next round | 1000 | 1000 | 1000 | 1000 | 1000 | A round that reaches this multiplier ends there and pays it to every bet still riding |

### `slots`: Slots: the reel strips and the progressive jackpot

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `stripSet` | any text | next round | rtp_95 | rtp_95 | rtp_95 | rtp_95 | rtp_95 | Reel strip set id from data/<ns>/letsgogambling/slots/ (e.g. rtp_95, rtp_94, rtp_96) |
| `jackpotEnabled` | true, false | next round | false | false | false | false | false | Progressive jackpot funded by a share of every slot bet |
| `jackpotContributionPercent` | 0.1 ~ 5.0 | next round | 1.0 | 1.0 | 1.0 | 1.0 | 1.0 | Share (percent) of every slot bet that feeds the jackpot while it is on; the strip set played must leave room for it above minimumHouseEdgePercent |
| `jackpotSeed` | 0 ~ 10000000 | next round | 2500 | 2500 | 2500 | 2500 | 2500 | Jackpot restarts at this many dollars after a win. The house pays them: 2500 give a $1 bet back 1.3% more over time, and minimumHouseEdgePercent counts that at the smallest bet of limits.slots |

### `saves`: The casino's saves: each is written whole or not at all, and the file it replaces is first copied to world/letsgogambling/backups/. A save that cannot be read is replaced by its newest readable backup; with none, the casino halts (no money moves) rather than start empty

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `backups` | 0 ~ 500 | live | 12 | 12 | 12 | 12 | 12 | Backups kept of each save, the newest (0: none, not recommended) |
| `backupMinutes` | 0 ~ 1440 | live | 10 | 10 | 10 | 10 | 10 | Minutes at least between two backups of one save (0: one at every save; the world saves every 5 minutes) |

### `performance`: Performance on every client

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `forcePerformanceMode` (preset) | true, false | next join | false | false | false | false | **true** | Every player's client runs in its performance mode (client config performance.mode: simpler distant tables, details only within 24 blocks, reduced effects), whatever the player chose. For crowded servers; clients take it up when they join |

### `preset`: Presets: /letsgogambling preset <name> [dry-run|apply [force]] sets many options at once (CONFIG_REFERENCE.md)

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `active` | a preset name (a-z, 0-9, _) | live | standard | standard | standard | standard | standard | The preset last applied: standard, casual, high_roller, hardcore, large_server or a data pack's. A record only: /letsgogambling preset compares the settings with it, and a later preset keeps the options that differ from it (hand-tuned). Editing it here applies nothing |

## Common (`letsgogambling-common.toml`)

### `crates`: loot crates: their recipe (the server file has their keys and prizes)

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `craftable` | true, false | /reload | true | true | true | true | true | loot crates can be crafted (the recipe itself is data: data/letsgogambling/recipe/crate_strongbox.json) |

### `cashier`: the Cashier Cage, which exchanges valuables for balance

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `enabled` | true, false | /reload | true | true | true | true | true | the Cashier Cage is in the game; false: no recipe, no advancement, gone from the recipe viewers and the creative tab, and one already placed stays shut. Balances, chips, prizes and every other way to get dollars stay as they are |

### `database`: Balances in a shared SQL database (OFF by default): SQLite on one machine, MySQL or MariaDB for several servers behind a proxy sharing balances. Escrow, casino ledgers, plaques and history stay in each world. While the database cannot be reached no money moves (never a fallback to the world's file). Needs its JDBC driver jar in config/letsgogambling/drivers/. Setup, backups and failures: docs/DATABASE.md. Not with currency.provider = LIGHTMANS (money frozen) or NUMISMATIC (a purse is this server's: the database is refused)

| Option | Allowed | Takes effect | `standard` | `casual` | `hardcore` | `high_roller` | `large_server` | What it does |
|---|---|---|---|---|---|---|---|---|
| `enabled` | true, false | restart | false | false | false | false | false | Keep the players' balances in the database below (then move them in with /letsgogambling database migrate) |
| `url` | a JDBC URL: jdbc:sqlite:<file>, jdbc:mariadb://<host>:<port>/<database> or jdbc:mysql://... | restart | jdbc:sqlite:letsgogambling-accounts.db | jdbc:sqlite:letsgogambling-accounts.db | jdbc:sqlite:letsgogambling-accounts.db | jdbc:sqlite:letsgogambling-accounts.db | jdbc:sqlite:letsgogambling-accounts.db | JDBC URL: jdbc:sqlite:letsgogambling-accounts.db (a file beside the server), jdbc:mariadb://host:3306/casino (MariaDB, or MySQL through the MariaDB driver), jdbc:mysql://host:3306/casino (MySQL Connector/J) |
| `user` | any text | restart | (empty) | (empty) | (empty) | (empty) | (empty) | Database user (empty for SQLite) |
| `password` | any text | restart | (empty) | (empty) | (empty) | (empty) | (empty) | Database password (empty for SQLite). Never logged and never sent to a client |
| `serverId` | 1 to 32 letters, digits, '_', '-' or '.' | restart | main | main | main | main | main | This server's name in the database, unique on the network: 1 to 32 letters, digits, '_', '-' or '.'. Its leases and every row it writes carry it |

## Client (`letsgogambling-client.toml`)

### `camera`: The camera at a table: cinematics, your avatar, shake and motion

| Option | Allowed | Default | What it does |
|---|---|---|---|
| `skipCinematics` | true, false | false | Skip cinematic camera moves (wheel close-ups, card squeezes) |
| `ownAvatar` | AUTO, ALWAYS, NEVER | AUTO | Your own seated character in the play view: AUTO (shown, faded where it would cover the table, hidden where it would fill the view; at the slot machine and Chicken Cross, played from your own eyes, your body without your head), ALWAYS (shown, only half-faded), NEVER (hidden) |
| `cameraShake` | true, false | true | Shake and FOV punch on big moments (off with reducedMotion too) |
| `reducedMotion` | true, false | false | Calmer camera and effects: no orbit, shorter transitions, no light or particles that spread, circle or run |
| `transitionSpeed` | 0.25 ~ 4.0 | 1.0 | Camera transition speed multiplier |
| `hideHeldItem` | true, false | true | Seated at a casino seat, you and every other seated player are drawn holding nothing, in first and third person (only the drawing: the item stays in its slot and comes back when you stand) |
| `derbyDistance` | 100 ~ 200 | 100 | How far back the Strider Derby's betting view stands, percent: 100 is close over the betting layout (every box in view on a 16:9 screen; a narrower screen moves it back as far as it needs), 170 about as far as it was before |

### `dice`: Throwing the dice at the craps table: hold the left button to shake them, flick the mouse and let go to throw; the faster the mouse moves as you let go, the harder the throw, the way you flick. Let go with the mouse still and the dice stay in your hands

| Option | Allowed | Default | What it does |
|---|---|---|---|
| `minTossSpeed` | 0 ~ 100 | 0 | The softest throw, what the gentlest flick that throws gives: percent of the way from the table's softest throw to its hardest (0: the softest) |
| `maxTossSpeed` | 10 ~ 100 | 100 | The hardest throw you can make, percent of the way from the table's softest to its hardest |
| `mouseSpeedScale` | 10 ~ 500 | 100 | How much the mouse's speed counts, percent: at 100, moving three screen heights a second as you let go throws the hardest and under 0.4 throws nothing; 200 needs half those speeds |

### `vfx`: Visual effects (crate reveals, big wins, cosmetics)

| Option | Allowed | Default | What it does |
|---|---|---|---|
| `backend` | AUTO, PHOTON, VANILLA | AUTO | AUTO: Photon when installed and working, otherwise vanilla particles; PHOTON; VANILLA |
| `reducedEffects` | true, false | false | Fewer particles, no flashes or flares |
| `maxParticles` | 50 ~ 20000 | 1500 | Most particles the mod's effects keep alive at once |
| `particularSplashes` | true, false | true | Chicken Cross splashes made of Particular Reforged's own water particles when that mod is installed (off, or without it: the mod's pixel-art splash) |
| `jackpotFlash` | FLASH, GLOW, OFF | FLASH | The lights round the screen's edges when a jackpot is won near you: FLASH (two gold pulses a second, never more than three flashes a second), GLOW (no flashing: two slow swells; also used instead of FLASH with reducedEffects or Minecraft's Hide Lightning Flashes on) or OFF (the siren only) |
| `winCardOverlay` | true, false | true | Show your Win Chip when you land a big win (tossed onto the Balance panel; with reducedMotion it only fades). Off: the album keeps it all the same |
| `winCardHoldSeconds` | 1 ~ 15 | 3 | About how many seconds a Win Chip is on the screen; a jackpot's plaque stays 1.5 s more (a click or any key puts it away sooner) |
| `hologramSize` | 50 ~ 200 | 100 | The tags floating over the tables (BUST, WIN, PUSH, hand totals, payouts, who is playing), percent of their size; they face you and keep about one size on screen up to a few blocks away |
| `modelOutline` | true, false | true | The outline round the station you look at follows the model's own edges (off: the edges of its hitbox's boxes, which step along a slanted or round face in pixel stairs) |

### `debug`: Looking at the stations' shapes

| Option | Allowed | Default | What it does |
|---|---|---|---|
| `stationShapes` | OFF, SELECTION, COLLISION | OFF | Draws the shapes of the stations near you: SELECTION (what the crosshair picks, magenta, and each seat's pick, cyan), COLLISION (what you bump into where you stand, orange), OFF |

### `audio`: Sound. Each sound plays in Minecraft's category for it, so its sliders apply: games and the jackpot siren Blocks, the Casino Radio Jukebox/Note Blocks; the casino screens' and HUD's sounds Master and the interface option below (Minecraft has no slider for them)

| Option | Allowed | Default | What it does |
|---|---|---|---|
| `interface` | 0 ~ 100 | 100 | The casino screens' and play HUD's sounds (clicks, hovers, confirmations, toasts), percent |
| `games` | 0 ~ 100 | 100 | The tables' and machines' sounds (chips, cards, dice, wheels, reels, crates...), percent of Blocks |
| `jackpot` | 0 ~ 100 | 0 | The jackpot siren's sound, percent; 0 (the default) keeps it silent: the lights round the screen still show (vfx.jackpotFlash) |
| `radio` | 0 ~ 100 | 100 | The Casino Radio's music and its switch, percent of Jukebox/Note Blocks |
| `playRadioLinks` | true, false | true | Casino Radios near you play the links other players give them (your game opens the link, so its site sees your IP address, as with any web page); off: radios are silent for you |

### `accessibility`: Accessibility: every option here and the related ones above are on one screen, with a preview: Accessibility screen in this config screen, the table menu (Esc) or the Accessibility key

| Option | Allowed | Default | What it does |
|---|---|---|---|
| `colourVision` | OFF, PROTANOPIA, DEUTERANOPIA, TRITANOPIA | OFF | Colour-blind mode: OFF, PROTANOPIA, DEUTERANOPIA or TRITANOPIA. Colour sets that vision cannot tell apart (the rarity tiers for red-green blindness, Plinko's balls, the slot paylines) are drawn in colour-blind-safe ones, and shapes, pips, letters and seat numbers mark what colours mean |
| `textScale` | 100 ~ 200 | 100 | The casino's screens and table HUD drawn larger, text and all, percent (as far as the screen has room: the HUD already fills a small screen) |
| `highContrast` | true, false | false | The casino's screens and HUD in High Contrast (also on with Minecraft's own High Contrast option) |
| `largeTargets` | true, false | false | Larger click targets: a click up to 4 pixels outside a button (or any click area) still takes it |
| `photosensitive` | true, false | false | Photosensitivity-safe: nothing in the casino flashes or strobes (blinking lights glow steadily, white flashes and fast flickers are left out, the jackpot lights glow); also on with reducedEffects or Minecraft's Hide Lightning Flashes |
| `narrateEvents` | true, false | true | With Minecraft's narrator on: say the casino's events (phases, results, your turn, notices, Win Chips) |

### `players`: Other players at a table

| Option | Allowed | Default | What it does |
|---|---|---|---|
| `showOtherCursors` | true, false | true | Show where the other players' cursors are while bets are open: a square in their seat colour exactly where they point |
| `shareMyCursor` | true, false | true | Let the other players see exactly where your cursor is (off: nothing about it is sent) |

### `bet`: The Bet control of Slots, Chicken Cross and Crash

| Option | Allowed | Default | What it does |
|---|---|---|---|
| `steps` | a list of texts | 0.25, 1, 5, 25, 100, 1k | Step sizes the - and + buttons cycle through (dollars: "0.25", "5", "1k"); a game rounds a step to its own unit |
| `last` | a list of texts | (empty) | The last bet per game (game=cents), remembered by the Bet control |

### `hud`: The play HUD's panels

| Option | Allowed | Default | What it does |
|---|---|---|---|
| `hidden` | a list of texts | (empty) | Panels hidden per game with a panel's eye or the panels key (I), as game:panel (roulette:history). Games: roulette, blackjack, baccarat, cascade, slots, chicken_cross, crash; panels: roads, shoe, live_bets, players, history, stats. A panel without a game is hidden in every game |
| `fairOpen` | true, false | false | Show the provably fair details open (off: a small icon; click it to open them) |
| `tips` | true, false | true | A short card on how a game plays the first time you sit at it (the i button beside the fair badge shows it again; which games you have seen is kept in letsgogambling-play.json) |
| `sessionSummary` | true, false | true | When you stand up after rounds for dollars: a toast and a chat line with that sitting's rounds, stakes, net and best win |

### `performance`: Performance

| Option | Allowed | Default | What it does |
|---|---|---|---|
| `mode` | true, false | false | Performance mode: tables draw their simpler stools and roulette rotors from 8 blocks (normally 16), draw their details (chips, dealers, cards, screens, balls) only within 24 blocks and nothing past 40 (normally 64), and the effects are reduced (at most 400 particles) |

## Game API games (`letsgogambling-games-server.toml`: server, sent to each client when it joins)

### `plinko`

| Option | Allowed | Default | Takes effect | What it does |
|---|---|---|---|---|
| `rtp` | 90.0 ~ 99.0 | 97.0 | next round | Return to player of every rows / risk / drop position setting, percent: the multiplier tables are derived for it from the measured bin distributions; 97 by default |
| `minBet` | 0.25 ~ 10000.0 | 1.0 | next round | The smallest bet a risk takes, dollars (whole quarters; a casino owner's table limits narrow both) |
| `maxBet` | 0.25 ~ 1000000.0 | 1000.0 | next round | The largest bet a risk takes, dollars (at least minBet) |
| `maxBalls` | 1 ~ 100 | 50 | next round | The most balls in the air at once on one board (each press of Drop is a ball and a bet of its own; a round takes up to 256, then the next ball waits for the board to clear) |

### `mines`

| Option | Allowed | Default | Takes effect | What it does |
|---|---|---|---|---|
| `size` | 3 ~ 8 | 5 | next round | The board's size, tiles a side (5: a 5 x 5 board of 25 tiles; up to 8 x 8), from the next round |
| `houseEdge` | 0.0 ~ 20.0 | 3.0 | next round | House edge, percent: a board cashed out after k gems pays (100 - edge)% of its fair multiplier C(tiles, k) / C(tiles - TNT, k), whatever the TNT count and k; 3 by default |
| `maxMultiplier` | 2 ~ 10000 | 1000 | next round | The most a board pays, times its bet: a board that reaches it cashes out by itself (a casino's exposure limit reserves this much of its bankroll a bet) |
| `minBet` | 0.25 ~ 10000.0 | 1.0 | next round | The smallest bet on a board, dollars (whole quarters; a casino owner's table limits narrow both) |
| `maxBet` | 0.25 ~ 1000000.0 | 1000.0 | next round | The largest bet on a board, dollars (at least minBet) |
| `seconds` | 10 ~ 300 | 45 | next round | Seconds a board in play waits for the table's next tile before every board still in play cashes out by itself (one with no gem found yet gets its bet back) |

### `craps`

| Option | Allowed | Default | Takes effect | What it does |
|---|---|---|---|---|
| `minBet` | 0.25 ~ 10000.0 | 1.0 | next round | The smallest bet on a spot, dollars (whole quarters; a casino owner's table limits narrow both). Odds bets take it too; their most is set by their line bet (maxOdds) |
| `maxBet` | 0.25 ~ 100000.0 | 1000.0 | next round | The largest bet on a spot, dollars (at least minBet) |
| `maxOdds` | 1 ~ 100 | 3 | next round | Odds: a line or come bet's odds may be up to this many times the bet (laid odds: up to what wins this many times it); they pay their true odds, no house edge |
| `throwSeconds` | 5 ~ 120 | 20 | next round | Seconds the shooter has to throw before the house throws for them (the middle of the allowed throws) |
| `betSeconds` | 2 ~ 120 | 10 | next round | Seconds between rolls for bets (shortened once most seated players press Ready) |

### `fortune`

| Option | Allowed | Default | Takes effect | What it does |
|---|---|---|---|---|
| `layout` | a list of texts | 1:21, 2:14, 6:6, 20:2, 40:1 | next round | The prize wheel's segments, "pays:segments" each: a group of equal segments paying that many to 1 (1 to 999; 2 to 8 groups, 12 to 64 segments in all). A multiplier's chance is its segments over the total, so a bet on it returns segments x (pays + 1) / total of its stake: the default (44 segments) returns 95.45 % on 1, 2, 6 and 20 and 93.18 % on 40; none may return more than 100 %. The top payout is the jackpot (the siren). A list that makes no wheel falls back to the default. From the next round |
| `minBet` | 0.25 ~ 10000.0 | 1.0 | next round | The smallest bet on a number, dollars (whole quarters; a casino owner's table limits narrow both) |
| `maxBet` | 0.25 ~ 100000.0 | 1000.0 | next round | The largest bet on a number, dollars (at least minBet) |

### `keno`

| Option | Allowed | Default | Takes effect | What it does |
|---|---|---|---|---|
| `minBet` | 0.25 ~ 10000.0 | 1.0 | next round | The smallest stake a ticket bets on each of its draws, dollars (whole quarters) |
| `maxBet` | 0.25 ~ 100000.0 | 100.0 | next round | The largest stake a ticket bets on each of its draws, dollars (at least minBet). A ticket may pay 10,000 times its stake (8, 9 or 10 spots all caught); the Keno terminals play for the server's house |

### `racing`

| Option | Allowed | Default | Takes effect | What it does |
|---|---|---|---|---|
| `houseEdge` | 0.0 ~ 25.0 | 5.0 | next round | House edge, percent: every win, place and exacta bet pays (100 - edge)% of its fair odds, 1 / its measured chance (the race's own Monte Carlo), rounded down to the hundredth; 5 by default. From the next race |
| `minBet` | 0.25 ~ 10000.0 | 1.0 | next round | The smallest bet on a box, dollars (whole quarters; a casino owner's table limits narrow both) |
| `maxBet` | 0.25 ~ 100000.0 | 1000.0 | next round | The largest bet on a box, dollars (at least minBet) |

### `poker`

| Option | Allowed | Default | Takes effect | What it does |
|---|---|---|---|---|
| `smallBlind` | 0.25 ~ 10000.0 | 0.5 | next round | Texas Hold'em's small blind, dollars (whole quarters), from the next hand |
| `bigBlind` | 0.25 ~ 20000.0 | 1.0 | next round | The big blind, dollars (whole quarters, at least the small blind): also the smallest bet |
| `minBuyIn` | 0.25 ~ 1000000.0 | 20.0 | next round | The least a player brings to the table, dollars (at least the big blind) |
| `maxBuyIn` | 0.25 ~ 1000000.0 | 100.0 | next round | The most a player may have at the table after a buy-in or top-up, dollars (at least minBuyIn); bots buy in for this much |
| `rakePercent` | 0.0 ~ 10.0 | 5.0 | next round | Rake, percent of each pot that sees a flop (no flop, no drop), rounded down to $0.25; to the house, or to the casino ledger of a linked table (between players poker risks nothing of the house's: its bots are the house's money) |
| `rakeCap` | 0.0 ~ 10000.0 | 3.0 | next round | The most rake one pot pays, dollars |
| `actionSeconds` | 5 ~ 120 | 20 | next round | Seconds a player has to act; then they check if they can, else fold, and sit out until they sit in again |
| `reconnectSeconds` | 10 ~ 600 | 90 | next round | Seconds a player who disconnects keeps their seat and stack (their hand plays on: checked or folded when their time runs out); sitting down again in time resends their cards. Then the stack goes back to their balance |
| `bots` | true, false | true | next round | Bots on request: a seated player's Play with bots fills empty seats so a player alone can play; they leave as players arrive and when the last player goes, use only what any player sees and their own cards, and buy in from the house (a linked casino: within its exposure limit) |
| `botsAtPlayerCasinos` | true, false | false | next round | Bots also at tables linked to a player's casino, playing with the casino's bankroll (within its exposure limit): off, only the admin house's tables have bots |
| `botsMinSeated` | 2 ~ 6 | 4 | next round | Bots, once asked for, join until this many seats are filled (players and bots) while a player is at the table |
| `botStyle` | -1 ~ 3 | -1 | next round | The bots' play: -1 mixed (each bot its own), 0 loose-passive, 1 loose-aggressive, 2 tight-passive, 3 tight-aggressive (the strongest) |

### `armWrestle`

| Option | Allowed | Default | Takes effect | What it does |
|---|---|---|---|---|
| `smallestStake` | 0.25 ~ 1000000.0 | 1.0 | next round | The smallest stake a challenge may name, dollars (whole quarters); both fighters put it up |
| `largestStake` | 0.25 ~ 1000000.0 | 1000.0 | next round | The largest stake, dollars (at least smallestStake) |
| `rakePercent` | 0.0 ~ 10.0 | 5.0 | next round | Rake, percent of the pot (both stakes) kept from the winner's payout, for the house or a linked table's casino ledger. A draw pays no rake. The house stakes nothing at arm wrestling: the rake is its only take |
| `matchSeconds` | 15 ~ 120 | 45 | next round | Seconds a match lasts before the side the tug of war leans to wins (an even tug: 15 seconds of sudden death, then a draw) |
| `offerSeconds` | 10 ~ 120 | 30 | next round | Seconds a challenge stands for the opponent to accept; then the challenger's stake goes back |
| `latencyMs` | 0 ~ 500 | 200 | next round | The most a click may be taken before it reached the server, milliseconds (the player's own round trip if less): a laggy fighter's clicks count when they made them, within this; 0 takes every click when it arrives |
| `spectatorBets` | true, false | true | next round | Players standing by the table may back a fighter in a parimutuel pool: from the challenge until the match begins; the winners share the pool less its rake; a match called off, drawn, or forfeited before it begins gives every bet back. The fighters never bet on their own match |
| `spectatorRakePercent` | 0.0 ~ 10.0 | 5.0 | next round | The pool's rake, percent of the pool, for the house or a linked table's casino ledger |
| `spectatorSmallestBet` | 0.25 ~ 1000000.0 | 1.0 | next round | The least a spectator's bet comes to, dollars (whole quarters) |
| `spectatorLargestBet` | 0.25 ~ 1000000.0 | 500.0 | next round | The most one spectator stakes on one match, dollars (the per-player cap) |
| `spectatorPoolLimit` | 0.25 ~ 1.0E7 | 10000.0 | next round | The most the whole pool of one match takes, dollars (the per-match cap) |
| `spectatorMinPool` | 0.0 ~ 1000000.0 | 10.0 | next round | The least a pool must hold, both sides backed, to be played: less, and every bet goes back when the match begins, dollars |
| `spectatorSeconds` | 3 ~ 60 | 10 | next round | Seconds from an accepted challenge to the match while spectators may bet (the last chance to back a fighter); 3 without spectator bets |
