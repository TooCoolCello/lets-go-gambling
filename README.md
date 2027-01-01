# Let's Go Gambling!

Bug reports, ideas and the addon API for **Let's Go Gambling!**, a casino mod for Minecraft 1.21.1 on NeoForge.

> The mod is not out yet. The download link will be here when it is.
>
> It uses in-game currency only. There is no real money in it, and no way to buy in or cash out.

## Found a bug, or have an idea?

[Open an issue](https://github.com/TooCoolCello/lets-go-gambling/issues/new/choose). Search the open ones first, in case
somebody was faster. For a bug, upload `logs/latest.log` or the crash report to [mclo.gs](https://mclo.gs/) and paste the
link.

## Make your own game for it

Your mod can add its own tables. The casino handles the seats, bets, limits, payouts and fairness checks, and you write the
rules and draw the game. A simple game needs no code at all, only a JSON file in a data pack.

- [API.md](API.md): how all of it works
- [examples/coinflip](examples/coinflip): a small, complete game to copy

## Running a server

The Casino Handbook in the game covers the everyday things. The longer guides are here:

- [docs/CONFIG_REFERENCE.md](docs/CONFIG_REFERENCE.md): every option, what it accepts and its value in each preset
- [docs/DATABASE.md](docs/DATABASE.md): balances in SQLite, MySQL or MariaDB, shared between servers
- [docs/kubejs](docs/kubejs/README.md): KubeJS scripts, FTB Quests, and big wins on Discord

## The Casino Radio's list

The mod's Casino Radio plays the sound of YouTube videos. YouTube changes now and then which of its apps may ask for that, so
[radio/youtube.json](radio/youtube.json) lists the ones that work, checked every day against
[yt-dlp](https://github.com/yt-dlp/yt-dlp). Every game reads this list, so a change here reaches the radio with no update to the mod.

## Licence

What is in this repository is [MIT](LICENSE), and so is the mod's API (`com.letsgogambling.api`). Make what you like with
them. The mod itself is not open source: all rights reserved, with permissions. You can use it on any server, in any modpack
and in videos without asking.
