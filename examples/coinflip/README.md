# Coin Flip

A complete table game made with the Let's Go Gambling! Game API: heads or tails, 1.98x, for two players. Copy it to start
your own addon. The API is documented in [API.md](../../API.md).

## Build and run it

1. Put the Let's Go Gambling! jar in a `libs` folder here.
2. `./gradlew build` makes `build/libs/coinflip-1.0.0.jar`. `./gradlew runClient` starts the game with both mods.
3. In a world with cheats on: `/give @s coinflip:coin_flip_table`. There is no recipe, because it is a sample.

## Where things are

| | |
|---|---|
| `CoinFlipMod.java` | registers the game |
| `CoinFlip.java` | the rules, on the server |
| `CoinFlipClient.java` | the coin, the panel on the screen and the fairness check |
| `src/main/resources` | the table's layout, hitboxes, models, textures, names and handbook page |
| `art` | the Blockbench and Aseprite files |
