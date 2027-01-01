# Database-backed accounts (optional)

**Off by default**: with `database.enabled = false` nothing here runs, nothing is loaded and the
world's files are exactly what they were.

With it on, the players' **balances** live in a SQL database instead of the world's books file:

- **SQLite** for one machine (a single server, or several servers on the same machine sharing one file);
- **MySQL** or **MariaDB** for a network (several servers behind a proxy such as Velocity or BungeeCord sharing balances).

Everything else stays in each server's world, as before: bets in play (escrow), player-run casinos (ledgers, bankrolls,
jackpots), chip plaques, gifts waiting for an answer, transaction history, limits, tournaments, quests and statistics. A
player's balance follows them across the network; a casino or a round in flight belongs to the server it is on.

## Setup

### 1. The driver

The mod bundles no database driver (the SQLite driver is 12 MB; MySQL's own driver is GPL). Put
the driver jar for your database in `config/letsgogambling/drivers/` of every server that uses it (the folder is read once at
start; a library mod that registers the same driver works too):

| Database | Driver jar (tested version) | Licence | Size |
|---|---|---|---|
| SQLite | `org.xerial:sqlite-jdbc:3.53.4.0` — https://repo1.maven.org/maven2/org/xerial/sqlite-jdbc/3.53.4.0/sqlite-jdbc-3.53.4.0.jar (SHA-1 `47e21dd53efe1524fe0df6965cb65003ffe17172`) | Apache 2.0 | 12.0 MB (native code for every platform) |
| MariaDB or MySQL | `org.mariadb.jdbc:mariadb-java-client:3.5.10` — https://repo1.maven.org/maven2/org/mariadb/jdbc/mariadb-java-client/3.5.10/mariadb-java-client-3.5.10.jar (SHA-1 `c6a687f7ccb65394103cd516e0583e61e6d92c24`) | LGPL 2.1 | 0.8 MB |
| MySQL (alternative) | MySQL Connector/J (`com.mysql:mysql-connector-j`), if you prefer Oracle's driver | GPL 2.0 with the FOSS exception | 2.5 MB |

The MariaDB driver talks to MySQL servers too: use a `jdbc:mariadb://` URL for either (it takes `jdbc:mysql://` only with
`permitMysqlScheme`). With MySQL Connector/J use `jdbc:mysql://`. A MySQL 8 user with the default `caching_sha2_password`
over a connection without TLS needs `?allowPublicKeyRetrieval=true` on the MariaDB driver's URL (or TLS, `sslMode=verify-full`);
both are options of driver 3.5.10, not tried here against a MySQL server.

### 2. The config (`config/letsgogambling-common.toml`, section `[database]`)

| Option | Default | What |
|---|---|---|
| `enabled` | `false` | Use the database for balances (restart to change). |
| `url` | `jdbc:sqlite:letsgogambling-accounts.db` | JDBC URL. A relative SQLite path is beside the server (its working directory). |
| `user`, `password` | empty | Database credentials (empty for SQLite). |
| `serverId` | `main` | This server's name in the database: unique on the network, 1–32 of `A-Z a-z 0-9 _ - .`. |

The section is in the **common** file on purpose: the server file (`letsgogambling-server.toml`) is sent to every client that
joins, the common file never is. The password is never logged; every URL in the log has its user, password and parameters
removed. Keep `config/` readable only by the server's account.

`database.enabled` with `currency.provider = LIGHTMANS` is refused: each is the whole balance store, so the server logs an
error and **freezes casino money** (nothing moves) until one of them is turned off. `/letsgogambling preset` lists it as a problem.

**Numismatic Overhaul and the database are mutually exclusive**. A Numismatic Overhaul purse is kept on the
player entity of the server the player is on, so balances shared between servers through a database cannot also be purses.
With `currency.provider = NUMISMATIC`, or AUTO in a world that has chosen the purses, `database.enabled` is **refused at
start**: the log has an error saying so and naming this file, the database is not opened, and the purses stay the balance
store (`/letsgogambling balance` says `provider numismatic`). `/letsgogambling preset` lists it as a problem. For balances shared
across servers use `currency.provider = BUILTIN` with the database (AUTO with the database on picks the database too, unless
the world has already chosen the purses).

No safe way to have both was found. Mirroring each purse into the database makes two records of one balance that other mods
change behind the casino's back (Numismatic Overhaul's own villager trades and shops spend from the purse directly), so
they drift apart; making the database the balance and the purse a display breaks "the purse is the wallet"; carrying the purse
from server to server is the job of a player-data sync mod (the purse is player data: a NeoForge attachment in the port, a
Cardinal Components component in the Fabric original), which needs no casino database at all.

### 3. One server, SQLite

```toml
[database]
	enabled = true
	url = "jdbc:sqlite:letsgogambling-accounts.db"
	serverId = "main"
```

Start the server: the log shows `[database] server 'main' ready at jdbc:sqlite:letsgogambling-accounts.db: ...`. Then move the
balances in (below).

### 4. A network, MySQL or MariaDB

Create the database and a user (once, on the database server):

```sql
CREATE DATABASE casino CHARACTER SET utf8mb4;
CREATE USER 'casino'@'%' IDENTIFIED BY 'a long random password';
GRANT SELECT, INSERT, UPDATE, DELETE, CREATE ON casino.* TO 'casino'@'%';
```

On every server (each with its own `serverId`; the proxy needs nothing from this mod):

```toml
[database]
	enabled = true
	url = "jdbc:mariadb://db.example.net:3306/casino"
	user = "casino"
	password = "a long random password"
	serverId = "survival"   # "creative", "lobby", ... one per server
```

The tables are created at the first start: `letsgogambling_accounts`, `letsgogambling_tx`, `letsgogambling_pending`,
`letsgogambling_servers`, `letsgogambling_runs` (all prefixed, so the database can be shared with other plugins; the last is
created by the first start of a version that has it, with the same `CREATE` privilege).

### 5. Moving the balances in and out

Balances already in a world's books are not read while the database is the store: an operator moves them.

- `/letsgogambling database migrate to_database` (permission level 3): a **dry run** showing how many players hold how much in this
  world's books and what the database holds. Then `/letsgogambling database migrate to_database confirm` (the same operator,
  within 10 minutes of the dry run) moves every balance of the world's books into the database, exactly, to the cent.
- `/letsgogambling database migrate to_file` (permission level 4), then `... to_file confirm`: every database account no other
  server holds moves into this world's books. Afterwards set `enabled = false` and restart.

A move is atomic (every balance moved in one server tick and committed in one database transaction after the books' save),
journaled per player (`migrate_out:file>database` / `migrate_in:...`, in the audit log and each player's history), and
idempotent: run again, it finds nothing left to move. Once the move is committed the command reads both totals again and says
**"Totals checked"** (or names the mismatch and logs an error). With other servers committing at the same moment the
database's total moves under the check: migrate with the other servers stopped.

On a network, migrate each world once (`to_database` on each server that had balances). Rounds that were in flight when the
store changed settle into the database (the same dollars), so nothing is stranded.

`/letsgogambling database status` shows the store's state (`READY`, `STARTING`, `DOWN`, `FROZEN`), this server's id, the URL
(without credentials), the accounts leased here and the changes waiting for the books' next save, and the last problem.

## How it works

- **Leases.** A server may take money from a balance only while it holds that player's lease: the account row names the
  server (`holder`), taken at login by a compare-and-set on the row's `version`, given back at logout. A player who switches
  servers through the proxy finds their account on the new server within a moment ("Your casino account is open on server X.
  It moves here as soon as that server lets it go." while the old one finishes); anyone may *credit* any account at any time.
- **The tick never waits.** Every SQL statement runs on one background thread (`LetsGoGambling-Database`), in order. A bet or a
  payout changes the server's own view of a leased balance at once and adds an entry to the server's **outbox**.
- **Commit after the save.** The outbox is saved in the world's books file together with the escrow and every other half of
  each money movement. Only once that file is on disk (written atomically by NeoForge's IO thread) are its entries committed to
  the database, in one transaction, keyed by `(server_id, seq)`: a replay changes nothing. A crash therefore always loses the
  same changes in both places, or none (below).
- **Pending debits.** When a lease is given back before its debits are committed (the player left right after a bet), those
  debits are published as `letsgogambling_pending` rows. The next server subtracts them, so its view of the balance is never more
  than what the database will hold once everything is committed; they disappear when the first server commits.
- **Credits from another server** (a casino paying its absent owner, an accepted gift, a refund after leaving) reach the
  database at that server's next save (the world autosave, every 5 minutes, or `/save-all`) and the player's server shows them
  at its next refresh (every 30 seconds).

### Conservation across crashes

The database only ever holds changes whose other half (the escrow, the casino's bankroll, the gift, the plaque batch) is in a
saved books file. So:

1. **The books' save is on disk, the server dies before the database commit:** at the next start the saved outbox is
   committed (`N saved changes committed` in the log). Both halves are there.
2. **The database committed a save, the server dies before the next save:** at the next start the same entries are in the
   outbox again; their sequence numbers are at or below the server's committed mark, so nothing is applied twice. Changes after
   that save are gone from both places, like everything else in the world since its last save.
3. **A server dies after giving a lease back with debits pending:** its restart drops its pending rows (those debits were never
   saved, and neither was the bet they paid for), and the player's new server shows the money again at its next refresh.

The mod's own tests play each of these on a SQLite file and count every cent (database + books + outbox) after each step.

## Failure behaviour

- **The database cannot be reached** (at start or during play): no money moves. Bets, withdrawals, gifts and purchases are
  refused with *"The casino's account database cannot be reached: no money can move right now."*; payouts and refunds are kept
  in the books as **owed** and paid into the database when it is back (at once for players online, at the next login for the
  others). Nothing ever falls back to the world's file. The log shows `[database] unreachable (...)` once, the first refused
  operation, and `[database] reachable again` with the count of refusals. The background thread retries with a back-off (0.5 s
  to 10 s). An outage is noticed by the next statement or, when nothing happens, by the 30-second refresh.
- **The driver is missing or the URL is wrong:** the store is `FROZEN` with the reason in the log and in `/letsgogambling database
  status`; fix it and restart.
- **Two worlds with the same `serverId`** (a forgotten id): the second is `FROZEN` (`belongs to another world`). Give it its
  own id.
- **A copy of a world started under the same `serverId` as its original**. The copy carries the world's own id, so
  its record matches; what tells them apart is the run. Each start claims the id in `letsgogambling_runs` with a random token and
  renews it (`seen_ms`) with every statement and at least every 10 seconds; a clean stop gives it up. A start that finds
  another run's claim younger than a minute **waits** (`STARTING`; the log and `/letsgogambling database status` say `server
  '<id>' is still running elsewhere, or stopped without closing less than 60 seconds ago: this start waits for it`) and
  changes nothing meanwhile: no leases or pending debits are given away. Once the original commits again the copy is older
  than the database and `FROZEN` (`... a world restored from a backup ...`). If the original falls silent for a minute (its
  database connection down, the process frozen) a waiting copy takes the id over, and the original is `FROZEN` at its next
  statement (`another server started as '<id>' for this world after this one did`), before it writes anything. Give the
  copy its own id. The claim's age is read against this server's clock: keep the servers' clocks within a minute of each
  other (one behind waits longer, the safe way).
- **A server restarted less than a minute after a crash** waits like a copy until its last run's claim is a minute old
  (the log says so), then starts as usual. A clean stop leaves nothing to wait for.
- **A commit whose reply is lost** (the database committed it, the server never heard: a socket timeout on a slow commit,
  a dropped connection). The store is `DOWN` for that moment; the retry reads this server's committed mark back first, so the
  batch is not applied again, and the store is `READY` with the next statement.
- **A world started under a new `serverId` or against another database.** The world's save keeps its last changes until the
  next save, committed or not. A renamed id, or a copied world given its own id, in the same database: the store finds
  those changes committed under the id the world used and goes on from them (`[database] this world's saved changes up to N
  were committed as server '<id>'`). Another database (`url` changed), or changes the old id never committed (it stopped
  before its commit): `FROZEN` (`this world's books hold changes ... made for another database`, or `... as server '<id>' in
  this database, not all committed there`), since replayed there they would count twice or into nothing. To switch: set
  `serverId` and `url` back to the ones the world used, start, let no money move (before anyone joins), run `/save-all`, stop;
  the world's save then holds no changes, and the new database can be set. Moving the balances to another database is
  `to_file` on the old one, this switch, then `to_database` on the new one.
- **A world older than the database knows** (restored from a backup without its database): `FROZEN` (`changes ... that this
  world's books never made`). Restore the database backup taken with the world backup, or accept the database as it is (the
  world's saved but uncommitted changes are then dropped):
  `UPDATE letsgogambling_servers SET committed_seq = <the first number in the message minus 1> WHERE server_id = '<id>';`
  and restart.
- **A player's lease held by a server that is down:** the player cannot spend on other servers until it is back (its unsaved
  bets would otherwise be spent twice). If that server is gone for good, release everything it held:

  ```sql
  UPDATE letsgogambling_accounts SET holder = NULL, version = version + 1 WHERE holder = '<id>';
  DELETE FROM letsgogambling_pending WHERE server_id = '<id>';
  DELETE FROM letsgogambling_servers WHERE server_id = '<id>';
  ```

  Only for a server that will not come back with its world: its saved outbox would otherwise be committed again later.
- **Shutdown with the database down:** the stop waits up to 10 seconds for it, then the last save's changes stay in the
  world's books and are committed at the next start (`[database] closed: N changes wait in the world's save`). Its claim on
  the id is not given up then: the next start waits up to a minute (above).

## Backups

Back up the database and the worlds **at the same time** (stop the servers, or `/save-off`, `/save-all flush`, back up both,
`/save-on`). Restore them together. Restoring only one of them is detected (above) rather than silently mixing two points in
time.

- SQLite: copy `letsgogambling-accounts.db` while no server uses it (or `sqlite3 letsgogambling-accounts.db ".backup copy.db"`).
- MySQL/MariaDB: `mysqldump --single-transaction casino > casino.sql` (or `mariadb-dump`).

`letsgogambling_tx` keeps every committed change (server, sequence, the books' transaction id, player, amount, reason, time) and
grows by one row a change; delete old rows by `at_ms` when you no longer need them (the balances do not depend on them).

## Not covered

- A rollback (`/letsgogambling rollback`) that takes money back from a player who is on another server cannot take it (that
  balance is not readable here): it is reported as already spent.
- A credit from another server appears after that server's next save (up to the 5-minute autosave).
- Tested on SQLite files (two servers in one JVM on one file, crashes in both orders, migrations, an unreachable database, a
  commit whose reply is lost, a copied world under the same id) and on an embedded MariaDB 11.4 server; not on a MySQL server, and not with two machines' clocks.
