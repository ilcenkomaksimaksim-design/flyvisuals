package net.flyvisuals;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleTypes;
import java.util.Random;

public class Season {
    static final Random R = new Random();
    static final Block[] LEAVES = {Blocks.ORANGE_CONCRETE_POWDER, Blocks.RED_CONCRETE_POWDER, Blocks.YELLOW_CONCRETE_POWDER, Blocks.BROWN_CONCRETE_POWDER};
    static final DustParticleEffect POLLEN = new DustParticleEffect(0xFFEE88, 0.7f);

    public static void init() {
        ClientTickEvents.END_CLIENT_TICK.register(Season::tick);
        HudRenderCallback.EVENT.register(Season::overlay);
    }

    static void tick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null || mc.isPaused() || !Config.weather || Config.season == 0) return;
        int count = 10 + Config.intensity * 16;
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        double gust = Math.sin(mc.world.getTime() * 0.015) * 0.04 + 0.02;
        for (int i = 0; i < count; i++) {
            double x = px + (R.nextDouble() - 0.5) * 36, z = pz + (R.nextDouble() - 0.5) * 36;
            double y = py + 3 + R.nextDouble() * 12;
            double wx = gust + (R.nextDouble() - 0.5) * 0.02, wz = gust * 0.5 + (R.nextDouble() - 0.5) * 0.02;
            switch (Config.season) {
                case 1 -> {
                    mc.world.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, wx, -0.07, wz);
                    if (R.nextInt(5) == 0) mc.world.addParticle(ParticleTypes.WHITE_ASH, x, y, z, wx * 2, -0.03, wz * 2);
                }
                case 2 -> {
                    if (R.nextInt(2) == 0) mc.world.addParticle(ParticleTypes.CHERRY_LEAVES, x, y, z, wx, -0.03, wz);
                    if (R.nextInt(20) == 0) mc.world.addParticle(ParticleTypes.HAPPY_VILLAGER, x, py + R.nextDouble() * 3, z, 0, 0, 0);
                }
                case 3 -> {
                    if (R.nextInt(5) == 0) mc.world.addParticle(ParticleTypes.END_ROD, x, py + 1 + R.nextDouble() * 6, z, wx * .3, 0.005, wz * .3);
                    if (R.nextInt(3) == 0) mc.world.addParticle(POLLEN, x, py + 0.5 + R.nextDouble() * 5, z, wx * .2, 0.003, wz * .2);
                }
                case 4 -> {
                    mc.world.addParticle(new BlockStateParticleEffect(ParticleTypes.FALLING_DUST,
                        LEAVES[R.nextInt(LEAVES.length)].getDefaultState()), x, y, z, wx * 1.5, -0.04, wz * 1.5);
                }
                case 5 -> {
                    mc.world.addParticle(ParticleTypes.FALLING_WATER, x, y + 4, z, wx, -0.6, wz);
                    mc.world.addParticle(ParticleTypes.FALLING_WATER, x + 0.4, y + 3, z, wx, -0.6, wz);
                }
            }
        }
    }

    static void overlay(DrawContext c, RenderTickCounter t) {
        if (!Config.weather || Config.season == 0) return;
        int w = c.getScaledWindowWidth(), h = c.getScaledWindowHeight();
        int a = 0x10 + Config.intensity * 0x0C;
        if (Config.tint) {
            switch (Config.season) {
                case 1 -> c.fill(0, 0, w, h, (a << 24) | 0xB8D8FF);
                case 2 -> c.fill(0, 0, w, h, (a << 24) | 0xB8FFC0);
                case 3 -> {
                    c.fill(0, 0, w, h, ((a - 6) << 24) | 0xFFC040);
                    c.fillGradient(0, 0, w, h / 2, ((a + 0x20) << 24) | 0xFFF2B0, 0x00FFF2B0);
                }
                case 4 -> {
                    c.fill(0, 0, w, h, (a << 24) | 0xFF8A20);
                    c.fillGradient(0, 0, w, h / 3, ((a + 0x18) << 24) | 0xFFC060, 0x00FFC060);
                }
                case 5 -> c.fill(0, 0, w, h, ((a + 0x10) << 24) | 0x607090);
            }
        }
        if (Config.fog) {
            int fa = 0x18 + Config.intensity * 0x10;
            int fc = switch (Config.season) { case 1 -> 0xE8F0FA; case 2 -> 0xDDF0E6; case 3 -> 0xFFF4D0; case 4 -> 0xF0C890; default -> 0x8898A8; };
            c.fillGradient(0, h / 2, w, h, fc, (fa << 24) | fc);
            c.fillGradient(0, 0, w / 6, h, (fa << 24) | fc, fc);
            c.fillGradient(w - w / 6, 0, w, h, fc, (fa << 24) | fc);
        }
    }
}
