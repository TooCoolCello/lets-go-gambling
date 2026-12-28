package com.example.coinflip;

import com.letsgogambling.api.Fair;
import com.letsgogambling.api.LetsGoGamblingApi;
import com.letsgogambling.api.Round;
import com.letsgogambling.api.client.GameClient;
import com.letsgogambling.api.client.Trail;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * The coin flip's client side (render thread): the coin in the tray, tossed and turning over while the round is in the air,
 * a gleam running over it as it turns to the lamp; it lands on its edge, rings, wobbles down flat, and its call lights up;
 * heads or tails picked in a bar over the Bet control, and "Flip" on the tile that starts the round; a "Last flips" panel in
 * the play HUD; the provably fair check of the last flip. Everything else (the felt, the stacks, the Bet control and its
 * tiles, the players, the fair badge) is the framework's.
 */
@Mod(value = CoinFlipMod.MODID, dist = Dist.CLIENT)
public final class CoinFlipClient implements GameClient {
    /** The coin, a standalone model (block units, centred on its block's (8, 0.25, 8)). */
    static final ResourceLocation COIN = ResourceLocation.fromNamespaceAndPath(CoinFlipMod.MODID, "block/coin");
    /** The coin's centre lying on the tray's plate (model units: the felt bed's top is 14, the plate's 14.25). */
    static final float REST_Y = 14.5f;
    static final Component HEADS = Component.translatable("coinflip.heads"), TAILS = Component.translatable("coinflip.tails"),
            TITLE = Component.translatable("hud.coinflip.flips");
    /** The landing's sparks (assets/coinflip/vfx/coin_land.json); its ring, the gleam and the lit call are drawn here. */
    static final ResourceLocation LAND_FX = ResourceLocation.fromNamespaceAndPath(CoinFlipMod.MODID, "coin_land");
    /** The toss: its wind-up (ticks), how high it goes (model units), its whole turns, the tilt it leaves and lands at (degrees). */
    private static final float WIND = 4, HIGH = 8, TILT = 18;
    private static final int TURNS = 4;
    /** The wobble's length, and when the call lights, ticks after the landing. */
    private static final float SETTLE = 24, CALL = 4;
    /** The lamp over the table, from the coin (a unit direction in model space). */
    private static final Vector3f LAMP = new Vector3f(-0.3f, 0.9f, 0.32f).normalize();
    private static final int HOT = 0xFFF6D6, GOLD = 0xFFD970, AMBER = 0xD98A2B, BROWN = 0x6E4018;

    /** Scratch (render thread): the coin's turn now and a moment ago, its pose undone, directions. */
    private final Quaternionf turn = new Quaternionf(), was = new Quaternionf();
    private final Matrix4f undo = new Matrix4f();
    private final Vector3f eye = new Vector3f(), lamp = new Vector3f();
    /** Per table: the landing that has had its effect (its phase's start). */
    private final Map<BlockPos, Long> landed = new HashMap<>();

    public CoinFlipClient() {
        GameClient.register(CoinFlipMod.TYPE.id(), this, COIN); // in the constructor: the model is added before models load
    }

    @Override
    public void render(View view, Draw draw) {
        if (draw.distanceSq() > 32 * 32) {
            return;
        }
        int coin = view.data().getInt("coin");
        int[] flips = view.data().getIntArray("flips");
        boolean flying = coin >= 0 && view.phase().equals("flip"), called = !flying && flips.length > 0 && !view.bettingOpen();
        boolean plain = view.reducedEffects(), still = view.reducedMotion();
        float s = (float) Math.max(0, view.time() - view.phaseStart()), y = REST_Y, gleam = 0, u = -1, air = 1;
        turn.identity();
        if (flying) {
            air = Math.max(1, view.phaseEnd() - view.phaseStart()) - WIND;
            u = Math.min(1, (s - WIND) / air);
            if (u < 0) { // the thumb under it: one edge lifts
                float w = s / WIND, tip = TILT * w * w * (3 - 2 * w);
                y += 2 * sin(tip);
                turn.rotateX(-tip * RAD);
            } else {
                y += toss(u, coin, turn);
                gleam = 1;
            }
        } else {
            if (called && !still && s < SETTLE) { // a hop, a smaller one, then rolling round on its edge, faster and flatter
                float left = 1 - s / SETTLE, tip = TILT * left * (0.4f + 0.6f * left), round = s * (0.35f + 0.045f * s);
                y += 2 * sin(tip) + (s < 5 ? hop(s / 5) : s < 8 ? 0.25f * hop((s - 5) / 3) : 0);
                turn.rotateY(round).rotateX(-tip * RAD).rotateY(-round);
                gleam = Math.min(1, left * 2);
            }
            if (flips.length > 0 && flips[0] == CoinFlip.TAILS) {
                turn.rotateX(180 * RAD);
            }
        }
        if (called && !plain) {
            if (!still) {
                ring(draw, s, 1.25f, 0);
                ring(draw, s - 5, 0.75f, 1); // the hop's own, smaller
            }
            call(draw, flips[0], s - CALL, still);
            long at = view.phaseStart();
            if (landed.getOrDefault(view.pos(), Long.MIN_VALUE) != at) { // once a landing, and only as it happens
                landed.put(view.pos(), at);
                if (s < 6) {
                    draw.effect(LAND_FX, 0, 14.25, 0, 0xFF000000 | GOLD, 1);
                }
            }
        }
        PoseStack ps = draw.pose();
        ps.pushPose();
        ps.translate(0, y, 0);
        if (gleam > 0 && !plain) {
            for (int k = 1; k <= 3 && u - k * 1.15f / air > 0; k++) { // where it was: a strobed trail, gold, amber, brown
                ps.pushPose();
                ps.translate(0, REST_Y + toss(u - k * 1.15f / air, coin, was) - y, 0);
                ps.mulPose(was);
                hoop(draw, k == 1 ? 0xA0000000 | GOLD : k == 2 ? 0x70000000 | AMBER : 0x48000000 | BROWN);
                ps.popPose();
            }
        }
        ps.mulPose(turn);
        if (gleam > 0 && !plain) {
            gleam(draw, gleam, Float.NaN);
        } else if (called && !plain && s >= SETTLE && s < SETTLE + 14 && !still) { // flat at last: the light runs over it once and glints off its edge
            gleam(draw, 1, -14 + 3.5f * (s - SETTLE));
            glint(draw, (s - SETTLE - 6) / 8);
        }
        ps.translate(-8, -0.25f, -8); // the model's centre to the pose's origin
        draw.model(COIN);
        ps.popPose();
        if (called) { // the result in front of the tray, read from the seats; it lands with the call
            float p = still ? 1 : Math.min(1, Math.max(0, s - CALL + 2) / 6) - 1, size = still ? 1 : 1 + 2.7f * p * p * p + 1.7f * p * p; // a tenth past it, and back
            if (size > 0.05f) {
                draw.text(flips[0] == CoinFlip.HEADS ? HEADS : TAILS, 0, 14.05f, 3.5f, 0.15f * size, 0xFFF4E8C8);
            }
        }
    }

    /**
     * The coin {@code u} (0..1) through the air: up and down in a parabola, turning over four and a half or four times, so it
     * lands on the drawn side, on its edge as it left. Its turn goes into {@code to}; returns its height over the tray.
     */
    private static float toss(float u, int coin, Quaternionf to) {
        to.rotationZ(14 * sin(180 * u) * RAD).rotateX((-TILT + u * (TURNS * 360 + (coin == CoinFlip.TAILS ? 180 : 0))) * RAD);
        return 2 * sin(TILT) + 4 * HIGH * u * (1 - u);
    }

    private static final float RAD = (float) (Math.PI / 180);

    /** The sine of {@code degrees}. */
    private static float sin(float degrees) {
        return (float) Math.sin(degrees * RAD);
    }

    /** A hop's height over its time (0..1), a model unit at most. */
    private static float hop(float u) {
        return 4 * u * (1 - u) * 0.9f;
    }

    /**
     * The lamp's gleam on the coin's face, in the coin's own frame: a slanted band of texels where a face domed ever so
     * slightly would throw the lamp at the eye, so it sweeps over as the coin turns, on whichever side is seen; or {@code at}
     * texels from the middle (NaN: by the lamp).
     */
    private void gleam(Draw draw, float strength, float at) {
        Matrix4f m = draw.pose().last().pose();
        undo.set(m).invert().transformPosition(eye.set(0, 0, 0)).normalize();
        turn.transformInverse(lamp.set(LAMP));
        float side = Math.signum(eye.y);
        lamp.add(eye).normalize(); // half way between the lamp and the eye
        if (Float.isNaN(at)) {
            at = lamp.y * side < 0.2f ? 99 : (lamp.z + 0.4f * lamp.x) / (lamp.y * side) * 14;
        }
        if (Math.abs(at) > 14) {
            return;
        }
        VertexConsumer vc = draw.buffers().getBuffer(Trail.TYPE);
        for (int i = -8; i < 8; i++) { // a column of the coin's texels, three of them lit
            int mid = Math.round(at - 0.4f * i), end = half(i);
            for (int k = -2; k <= 2; k++) {
                int j = mid + k;
                if (j >= -end && j < end) {
                    int a = (int) ((k == 0 ? 230 : k == 1 || k == -1 ? 150 : 60) * strength);
                    flat(vc, m, i * 0.25f, j * 0.25f, i * 0.25f + 0.25f, j * 0.25f + 0.25f, side * 0.27f, a << 24 | (k == 0 ? HOT : GOLD));
                }
            }
        }
    }

    /** The last glint, {@code u} (0..1) through it: a cross of the coin's texels opening on its rim and closing. */
    private void glint(Draw draw, float u) {
        if (u < 0 || u >= 1) {
            return;
        }
        VertexConsumer vc = draw.buffers().getBuffer(Trail.TYPE);
        Matrix4f m = draw.pose().last().pose();
        float side = Math.signum(undo.set(m).invert().transformPosition(eye.set(0, 0, 0)).y), x = 0.75f, z = -1.25f * side, t = 0.25f; // the far rim, a little right
        float arm = u < 0.2f ? 0 : u < 0.4f ? 2 * t : u < 0.6f ? 3 * t : u < 0.8f ? 2 * t : t;
        flat(vc, m, x, z, x + t, z + t, side * 0.28f, 0xFF000000 | HOT);
        for (int k = 0; k < 2; k++) { // its arms, the outer half of each fainter
            float a = k == 0 ? arm : arm / 2;
            int argb = k == 0 ? 0x70000000 | GOLD : 0xC0000000 | HOT;
            flat(vc, m, x - a, z, x + t + a, z + t, side * 0.28f, argb);
            flat(vc, m, x, z - a, x + t, z + t + a, side * 0.28f, argb);
        }
    }

    /** The landing ringing out of the tray, {@code s} ticks on: its own square of light, a texel thick, running {@code far} over the felt and cooling. */
    private static void ring(Draw draw, float s, float far, int cool) {
        if (s < 0 || s >= 6) {
            return;
        }
        VertexConsumer vc = draw.buffers().getBuffer(Trail.BLEND);
        Matrix4f m = draw.pose().last().pose();
        float left = 1 - s / 6, h = 3.25f + Math.round(far * (1 - left * left) * 8) / 8f, t = 0.25f, y = 14.045f;
        int step = (int) (s / 1.5f) + cool, argb = step == 0 ? 0xE0000000 | HOT : step == 1 ? 0xC0000000 | GOLD : (step == 2 ? 0x90000000 : 0x48000000) | AMBER;
        flat(vc, m, -h + t, -h, h - t, -h + t, y, argb); // its corners left out
        flat(vc, m, -h + t, h - t, h - t, h, y, argb);
        flat(vc, m, -h, -h + t, -h + t, h - t, y, argb);
        flat(vc, m, h - t, -h + t, h, h - t, y, argb);
    }

    /** The coin's rim alone, as it stood a moment ago: a ring of its own texels, one thick. */
    private static void hoop(Draw draw, int argb) {
        VertexConsumer vc = draw.buffers().getBuffer(Trail.BLEND);
        Matrix4f m = draw.pose().last().pose();
        for (int j = -7; j < 7; j++) {
            int out = half(j), in = Math.min(out - 1, half(j < 0 ? j - 1 : j + 1)); // up to where the next row out ends
            float z = j * 0.25f;
            flat(vc, m, -out * 0.25f, z, -in * 0.25f, z + 0.25f, 0, argb);
            flat(vc, m, in * 0.25f, z, out * 0.25f, z + 0.25f, 0, argb);
        }
    }

    /** Half the texels in row {@code j} (-8..7) of the coin's round face. */
    private static int half(int j) {
        return (int) Math.sqrt(Math.max(0, 57 - (j + 0.5f) * (j + 0.5f)));
    }

    /**
     * The call lit on the felt, {@code s} ticks in: light runs out from the tray over the side that came up, its
     * printed frame bright behind it, then rests low (under the stacks, the word and odds read clean) until bets open.
     */
    private static void call(Draw draw, int coin, float s, boolean still) {
        if (s < 0) {
            return;
        }
        VertexConsumer vc = draw.buffers().getBuffer(Trail.BLEND);
        Matrix4f m = draw.pose().last().pose();
        float dir = coin == CoinFlip.HEADS ? -1 : 1, wide = 8.4f / 34;
        for (int i = 0; i < 34; i++) { // quarter-unit columns, from the tray's side out
            float lit = still ? s : s - 9 * (1 - (float) Math.cbrt(1 - i / 34f)); // quick off the tray, easing to the far edge
            if (lit < 0) {
                break;
            }
            float x = 4.2f + i * wide, edge = Math.min(i + 0.5f, 33.5f - i) * wide, in = edge >= 0.9f ? 0 : 0.9f - (float) Math.sqrt(0.81f - (0.9f - edge) * (0.9f - edge));
            in = Math.round(in * 4) / 4f;
            float x0 = Math.min(dir * x, dir * (x + wide)), z0 = -2.9f + in, z1 = 3.9f - in;
            flat(vc, m, x0, z0, x0 + wide, z1, 14.06f, (lit < 1.2f ? 0x60 : lit < 3 ? 0x50 : lit < 7 ? 0x34 : 0x1C) << 24 | GOLD);
            boolean hot = lit < 3;
            for (int n = 0; n < 3; n++) { // the frame glowing inwards in steps, the line itself last
                float thick = n == 0 ? 1.1f : n == 1 ? 0.55f : 0.2f, y = 14.065f + 0.005f * n;
                int argb = n == 0 ? 0x24000000 | GOLD : n == 1 ? 0x38000000 | GOLD : hot ? 0xD8000000 | HOT : 0x9C000000 | GOLD;
                if (edge < thick) {
                    flat(vc, m, x0, z0, x0 + wide, z1, y, argb);
                } else {
                    flat(vc, m, x0, z0, x0 + wide, z0 + thick, y, argb);
                    flat(vc, m, x0, z1 - thick, x0 + wide, z1, y, argb);
                }
            }
        }
    }

    /** A flat rectangle at height {@code y} of the pose. */
    private static void flat(VertexConsumer vc, Matrix4f m, float x0, float z0, float x1, float z1, float y, int argb) {
        vc.addVertex(m, x0, y, z0).setColor(argb);
        vc.addVertex(m, x1, y, z0).setColor(argb);
        vc.addVertex(m, x1, y, z1).setColor(argb);
        vc.addVertex(m, x0, y, z1).setColor(argb);
    }

    /** What starts the round here, on the framework's Ready tile: a 16 x 16 GUI sprite (yours or the mod's) and a verb, made once. */
    private static final Go FLIP = new Go(ResourceLocation.fromNamespaceAndPath("letsgogambling", "icon/rebet"), Component.translatable("button.coinflip.flip"));
    /** The two sides in the control bar, by {@link CoinFlip#HEADS} and {@link CoinFlip#TAILS}: bet keys, names, the coin's faces. */
    private static final String[] SIDE = {"heads", "tails"};
    private static final Component[] NAME = {Component.translatable("bet.coinflip.coin_flip.heads"), Component.translatable("bet.coinflip.coin_flip.tails")};
    private static final ResourceLocation[] FACE = {face("coin_heads"), face("coin_tails")};
    private static final Component PICK = Component.translatable("hud.coinflip.pick"), PAYS = Component.translatable("hud.coinflip.pays", CoinFlip.PAYS / 100.0);
    private static final float SIDE_W = 104;

    /** This player's stake on each side, and the line under its name (made again only when the stake changes: the bar is drawn every frame). */
    private final long[] stake = new long[2];
    private final Component[] under = {PAYS, PAYS};

    private static ResourceLocation face(String name) {
        return ResourceLocation.fromNamespaceAndPath(CoinFlipMod.MODID, "textures/block/" + name + ".png");
    }

    @Override
    public Go go() {
        return FLIP;
    }

    /** Nothing to press from the toss until bets open again: the bottom bar's group is away, the coin in clear view. */
    @Override
    public boolean idle(View view) {
        return !view.bettingOpen();
    }

    /** The side is picked in the control bar, not in the framework's bet picker (whose A and D keys still step it). */
    @Override
    public boolean picker(View view) {
        return false;
    }

    @Override
    public float controlsWidth(View view) {
        return view.bettingOpen() ? 2 * SIDE_W + 4 : 0;
    }

    /** Heads on the left and tails on the right, as on the felt: the coin's face, what the side pays or your stake on it, the picked one framed in gold. */
    @Override
    public void controls(View view, Hud hud, float x, float y, float w, float h) {
        hud.caption(PICK, x, y, w);
        String picked = hud.picked();
        List<Round.BetView> bets = view.bets();
        for (int i = 0; i < 2; i++) {
            String side = SIDE[i];
            long down = 0;
            for (Round.BetView b : bets) {
                down += b.seat() == view.mySeat() && b.key().equals(side) ? b.amount() : 0;
            }
            if (down != stake[i]) {
                stake[i] = down;
                under[i] = down == 0 ? PAYS : Component.literal(LetsGoGamblingApi.dollars(down));
            }
            float bx = x + i * (SIDE_W + 4);
            hud.option(bx, y + 12, SIDE_W, h - 12, 0, 0, NAME[i], under[i], side.equals(picked), true, () -> hud.pick(side));
            hud.graphics().flush(); // a blit draws at once: the box under it first
            hud.graphics().blit(FACE[i], Math.round(bx) + 4, Math.round(y) + 15, 0, 0, 16, 16, 16, 16);
        }
    }

    /** The last flips, newest first, and how often each side came up. */
    @Override
    public void hud(View view, Hud hud) {
        int[] flips = view.data().getIntArray("flips");
        if (flips.length == 0) {
            return;
        }
        float[] at = hud.panel(TITLE, 150, 44); // the whole panel: two lines under its title
        if (at == null) {
            return;
        }
        StringBuilder line = new StringBuilder();
        int heads = 0;
        for (int f : flips) {
            line.append(line.isEmpty() ? "" : " ").append(f == CoinFlip.HEADS ? "H" : "T");
            heads += f == CoinFlip.HEADS ? 1 : 0;
        }
        hud.text(Component.literal(line.toString()), at[0], at[1], at[2], Role.INK);
        hud.text(Component.translatable("hud.coinflip.count", heads, flips.length - heads), at[0], at[1] + 11, at[2], Role.MUTED);
    }

    /** The handbook's house edge (the table's facts): 1.98x on a fair coin keeps 1 % (API 1.2). */
    @Override
    public String houseEdge() {
        return "1%";
    }

    /**
     * The last flip replayed from its revealed seed: the badge turns green when it gives the coin that landed. Only when the
     * seed revealed last is that flip's round's (a round called off before its draw reveals a seed that drew nothing).
     */
    @Override
    public Boolean verify(View view) {
        int[] flips = view.data().getIntArray("flips");
        if (view.lastSeed().isEmpty() || flips.length == 0 || !view.lastCommitment().equals(view.data().getString("commit"))) {
            return null;
        }
        return Fair.verify(view.lastSeed(), view.lastCommitment())
                && Fair.replay(view.lastSeed(), view.lastClientSeed()).nextInt(2) == flips[0];
    }
}
