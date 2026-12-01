package flyvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleTypes;

import java.util.ArrayList;
import java.util.List;

public class Modules {
    public static final List<Module> ALL = new ArrayList<>();

    /** Круг частиц вокруг игрока в момент прыжка. */
    static class JumpCircles extends Module {
        boolean wasOnGround = true;
        JumpCircles() { super("Jump Circles", "Круги при прыжке", "vis"); }
        @Override public void onTick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null) return;
            if (wasOnGround && !p.isOnGround() && p.getVelocity().y > 0) {
                for (int i = 0; i < 24; i++) {
                    double a = i * Math.PI * 2 / 24;
                    p.getWorld().addParticle(ParticleTypes.END_ROD,
                        p.getX() + Math.cos(a) * 0.8, p.getY() + 0.05, p.getZ() + Math.sin(a) * 0.8, 0, 0, 0);
                }
            }
            wasOnGround = p.isOnGround();
        }
    }

    /** Облачка под ногами при прыжке. */
    static class JumpParticles extends Module {
        boolean wasOnGround = true;
        JumpParticles() { super("Jump Particles", "Частицы прыжка", "vis"); }
        @Override public void onTick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null) return;
            if (wasOnGround && !p.isOnGround() && p.getVelocity().y > 0) {
                for (int i = 0; i < 12; i++) {
                    p.getWorld().addParticle(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.1, p.getZ(),
                        (Math.random() - 0.5) * 0.2, 0.02, (Math.random() - 0.5) * 0.2);
                }
            }
            wasOnGround = p.isOnGround();
        }
    }

    public static void init() {
        ALL.add(new Module("Fly Glow", "Свечение при полёте", "vis"));
        ALL.add(new Module("Fast Bright", "Быстрая яркость", "vis"));
        ALL.add(new Module("Sand Effects", "Эффекты песка", "vis"));
        ALL.add(new Module("HitBubbles", "Пузыри при ударе", "pvp"));
        ALL.add(new Module("Hit Sound", "Звук удара", "pvp"));
        ALL.add(new Module("Fast Drops", "Быстрые выпадения", "vis"));
        ALL.add(new Module("Item Circle", "Круг предметов", "vis"));
        ALL.add(new Module("Heart Physics", "Физика сердец", "vis"));
        ALL.add(new Module("Item Scroller", "Прокрутка предметов", "pvp"));
        ALL.add(new JumpCircles());
        ALL.add(new JumpParticles());
        ALL.add(new Module("Ghost Frame", "Призрачная рамка", "vis"));
    }

    public static void tick(MinecraftClient mc) {
        for (Module m : ALL) if (m.enabled) m.onTick(mc);
    }
}
