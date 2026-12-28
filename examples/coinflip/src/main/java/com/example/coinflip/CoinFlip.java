package com.example.coinflip;

import com.letsgogambling.api.Game;
import com.letsgogambling.api.Round;
import java.util.Arrays;
import net.minecraft.nbt.CompoundTag;

/**
 * The rules (server thread, one per table): when betting closes the coin is drawn from the round's committed stream, spends
 * {@link #FLIP_TICKS} in the air (the phase "flip", which clients animate), and lands; the winning side returns 1.98x, the
 * other nothing. Money moves only through {@link Round#settle}, which refuses anything past the bet type's 1.98x.
 */
public final class CoinFlip implements Game {
    public static final int HEADS = 0, TAILS = 1;
    /** Hundredths returned per unit staked on the winning side, stake included. */
    public static final long PAYS = 198;
    /** How long the coin is in the air (ticks). */
    public static final int FLIP_TICKS = 40;
    /** How many flips the table remembers (the HUD's history). */
    static final int HISTORY = 12;

    /** The coin of the round in play once drawn, -1 otherwise. */
    private int coin = -1;
    /** The last flips, newest first. */
    private int[] flips = new int[0];
    /** The commitment of the round the last flip was drawn in (a client checks that flip against that round's seed only). */
    private String flipCommit = "";

    /** Betting closed with bets on the table: draw the coin, toss it. */
    @Override
    public void play(Round round) {
        coin = round.rng().nextInt(2); // the committed stream: Fair.replay(seed, clientSeed).nextInt(2) gives it again
        round.sound("chip_place", 0.8f, 1.7f);
        round.phase("flip", FLIP_TICKS, false);
        round.changed();
    }

    /** The coin landed: settle every bet, then finish (the seed is revealed). */
    @Override
    public void phaseEnded(Round round, String phase) {
        if (coin >= 0) { // else nothing was drawn (a damaged save): finish() refunds every bet
            round.sound("dice_felt", 0.7f, 1.4f);
            round.sound(settle(round) ? "chips_payout" : "chips_sweep", 0.8f, 1f);
        }
        round.finish();
    }

    /** The table unloads or stops mid-flip: the coin is drawn, so the bets are decided; before the draw the framework refunds them. */
    @Override
    public void fastForward(Round round) {
        if (coin >= 0) {
            settle(round);
        }
    }

    /** Pays the side that came up and takes the other; returns whether anyone won. */
    private boolean settle(Round round) {
        String won = coin == HEADS ? "heads" : "tails";
        boolean paid = false;
        for (Round.BetView b : round.bets()) {
            if (b.open()) {
                paid |= round.settle(b.id(), b.key().equals(won) ? b.amount() * PAYS / 100 : 0) > 0;
            }
        }
        flips = push(flips, coin);
        flipCommit = round.commitment(); // revealed by finish(), right after
        coin = -1;
        round.changed();
        return paid;
    }

    static int[] push(int[] history, int flip) {
        int[] out = new int[Math.min(HISTORY, history.length + 1)];
        out[0] = flip;
        System.arraycopy(history, 0, out, 1, out.length - 1);
        return out;
    }

    /** What every client sees: the coin in the air (-1 when none), the last flips and the last one's round. */
    @Override
    public void writeView(CompoundTag tag) {
        tag.putInt("coin", coin);
        tag.putIntArray("flips", flips);
        tag.putString("commit", flipCommit);
    }

    @Override
    public void save(CompoundTag tag) {
        writeView(tag);
    }

    @Override
    public void load(CompoundTag tag) {
        int c = tag.contains("coin") ? tag.getInt("coin") : -1;
        coin = c == HEADS || c == TAILS ? c : -1;
        flips = Arrays.stream(tag.getIntArray("flips")).filter(f -> f == HEADS || f == TAILS).limit(HISTORY).toArray();
        flipCommit = tag.getString("commit");
    }
}
