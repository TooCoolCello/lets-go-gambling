package com.example.coinflip;

import com.letsgogambling.api.BetType;
import com.letsgogambling.api.Camera;
import com.letsgogambling.api.GameType;
import com.letsgogambling.api.LetsGoGamblingApi;
import net.neoforged.fml.common.Mod;

/**
 * The sample Let's Go Gambling! Game API addon (API.md): a coin-flip table game in its own mod, built on
 * {@code com.letsgogambling.api} alone (the build compiles it against that package and nothing else of the mod's).
 * Registering the type is all the server side needs: the framework makes the {@code coinflip:coin_flip_table} block and
 * item, seats and stools, escrow, limits, rate limits, the provably fair commitment, history, statistics and events.
 */
@Mod(CoinFlipMod.MODID)
public final class CoinFlipMod {
    public static final String MODID = "coinflip";

    /** Heads or tails, 1.00 to 1,000.00 a side; either returns 1.98x (a 1 % house edge on a fair coin). */
    public static final GameType TYPE = GameType.builder(MODID, "coin_flip")
            .camera(Camera.SHARED)
            .bet(new BetType("heads", 100, 100_000, CoinFlip.PAYS))
            .bet(new BetType("tails", 100, 100_000, CoinFlip.PAYS))
            .bettingSeconds(15)
            .resultSeconds(4)
            .logic(CoinFlip::new)
            .build();

    public CoinFlipMod() {
        LetsGoGamblingApi.register(TYPE); // from the constructor: the tables' blocks are registered right after
    }
}
