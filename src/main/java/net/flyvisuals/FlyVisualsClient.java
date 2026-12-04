package net.flyvisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class FlyVisualsClient implements ClientModInitializer {
    private static LivingEntity target;
    private static long targetTime;

    public static void play(int i) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(Config.SOUNDS[i], 1.0f, 1.0f));
    }

    @Override
    public void onInitializeClient() {
        KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.flyvisuals.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Fly Visuals"));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && entity instanceof LivingEntity le) {
                target = le;
                targetTime = world.getTime();
                if (Config.hitSounds) play(Config.hitSound);
            }
            return ActionResult.PASS;
        });

        Season.init();

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menuKey.wasPressed()) mc.setScreen(new MenuScreen());
            if (mc.world == null || target == null) return;
            if (target.isDead() || target.isRemoved() || target.getHealth() <= 0) {
                if (Config.killSounds) play(Config.killSound);
                if (Config.killEffect) {
                    for (int i = 0; i < 30; i++) {
                        mc.world.addParticle(Config.EFFECTS[Config.effect],
                            target.getX() + (Math.random() - 0.5), target.getY() + Math.random() * 2, target.getZ() + (Math.random() - 0.5),
                            0, 0.1, 0);
                    }
                }
                target = null;
            } else if (mc.world.getTime() - targetTime > 100) {
                target = null;
            }
        });
    }
}
