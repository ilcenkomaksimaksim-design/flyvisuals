package flyvisuals;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;

import java.util.ArrayList;
import java.util.List;

public class Modules {
    public static final List<Module> ALL = new ArrayList<>();

    static final String[] PARTICLE_NAMES = {
        "Звёздный свет", "Облако", "Огонь", "Синий огонь", "Сердца",
        "Искры счастья", "Чары", "Крит", "Электро", "Снежинки"
    };
    static final ParticleEffect[] PARTICLES = {
        ParticleTypes.END_ROD, ParticleTypes.CLOUD, ParticleTypes.FLAME, ParticleTypes.SOUL_FIRE_FLAME,
        ParticleTypes.HEART, ParticleTypes.HAPPY_VILLAGER, ParticleTypes.ENCHANT, ParticleTypes.CRIT,
        ParticleTypes.ELECTRIC_SPARK, ParticleTypes.SNOWFLAKE
    };

    /** Круг частиц вокруг игрока в момент прыжка. */
    static class JumpCircles extends Module {
        boolean wasOnGround = true;
        final Setting.Slider count = slider("count", "Количество частиц", 8, 64, 1, 24);
        final Setting.Slider radius = slider("radius", "Радиус круга", 0.3f, 2.5f, 0.1f, 0.8f);
        final Setting.Slider height = slider("height", "Высота над землёй", 0f, 1.5f, 0.05f, 0.05f);
        final Setting.Choice type = choice("type", "Тип частиц", PARTICLE_NAMES, 0);

        JumpCircles() { super("Jump Circles", "Круги при прыжке", "vis"); implemented = true; }

        @Override public void onTick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null) return;
            if (wasOnGround && !p.isOnGround() && p.getVelocity().y > 0) {
                int n = (int) count.value;
                for (int i = 0; i < n; i++) {
                    double a = i * Math.PI * 2 / n;
                    p.getWorld().addParticle(PARTICLES[type.index],
                        p.getX() + Math.cos(a) * radius.value, p.getY() + height.value,
                        p.getZ() + Math.sin(a) * radius.value, 0, 0, 0);
                }
            }
            wasOnGround = p.isOnGround();
        }
    }

    /** Облачка под ногами при прыжке. */
    static class JumpParticles extends Module {
        boolean wasOnGround = true;
        final Setting.Slider count = slider("count", "Количество частиц", 2, 40, 1, 12);
        final Setting.Slider spread = slider("spread", "Разброс", 0.05f, 0.6f, 0.05f, 0.2f);
        final Setting.Choice type = choice("type", "Тип частиц", PARTICLE_NAMES, 1);

        JumpParticles() { super("Jump Particles", "Частицы прыжка", "vis"); implemented = true; }

        @Override public void onTick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null) return;
            if (wasOnGround && !p.isOnGround() && p.getVelocity().y > 0) {
                for (int i = 0; i < (int) count.value; i++) {
                    p.getWorld().addParticle(PARTICLES[type.index], p.getX(), p.getY() + 0.1, p.getZ(),
                        (Math.random() - 0.5) * spread.value, 0.02, (Math.random() - 0.5) * spread.value);
                }
            }
            wasOnGround = p.isOnGround();
        }
    }

    /** Свечение вокруг игрока во время полёта (креатив / спектатор). */
    static class FlyGlow extends Module {
        final Setting.Slider density = slider("density", "Плотность", 1, 10, 1, 2);
        final Setting.Slider size = slider("size", "Размер облака", 0.2f, 1.5f, 0.1f, 0.5f);
        final Setting.Choice type = choice("type", "Тип частиц", PARTICLE_NAMES, 6);

        FlyGlow() { super("Fly Glow", "Свечение при полёте", "vis"); implemented = true; }

        @Override public void onTick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null || !p.getAbilities().flying) return;
            for (int i = 0; i < (int) density.value; i++) {
                p.getWorld().addParticle(PARTICLES[type.index],
                    p.getX() + (Math.random() - 0.5) * 2 * size.value,
                    p.getY() + Math.random() * 1.8,
                    p.getZ() + (Math.random() - 0.5) * 2 * size.value, 0, 0, 0);
            }
        }
    }

    public static void init() {
        ALL.add(new FlyGlow());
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

    public static Module find(String name) {
        for (Module m : ALL) if (m.name.equalsIgnoreCase(name.trim())) return m;
        return null;
    }

    public static void tick(MinecraftClient mc) {
        for (Module m : ALL) if (m.enabled) m.onTick(mc);
    }
}
