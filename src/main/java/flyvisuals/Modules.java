package flyvisuals;

import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.registry.tag.BlockTags;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.Box;
import net.minecraft.world.World;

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


    /** Ночное зрение только на клиенте = полная яркость. */
    static class FastBright extends Module {
        FastBright() { super("Fast Bright", "Быстрая яркость", "vis"); implemented = true; }
        @Override public void onTick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null) return;
            StatusEffectInstance cur = p.getStatusEffect(StatusEffects.NIGHT_VISION);
            if (cur == null || cur.getDuration() < 300) {
                p.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, 600, 0, false, false, false));
            }
        }
        @Override public void onDisable(MinecraftClient mc) {
            if (mc.player != null) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
        }
    }

    /** Брызги частиц блока под ногами при беге (по умолчанию только по песку). */
    static class SandEffects extends Module {
        final Setting.Slider density = slider("density", "Плотность", 1, 12, 1, 3);
        final Setting.Bool onlySand = bool("only", "Только на песке", true);
        SandEffects() { super("Sand Effects", "Эффекты песка", "vis"); implemented = true; }
        @Override public void onTick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null || !p.isOnGround() || p.getVelocity().horizontalLengthSquared() < 0.003) return;
            BlockState st = p.getWorld().getBlockState(p.getBlockPos().down());
            if (st.isAir()) return;
            if (onlySand.value && !st.isIn(BlockTags.SAND)) return;
            for (int i = 0; i < (int) density.value; i++) {
                p.getWorld().addParticle(new BlockStateParticleEffect(ParticleTypes.BLOCK, st),
                    p.getX() + (Math.random() - 0.5) * 0.6, p.getY() + 0.1, p.getZ() + (Math.random() - 0.5) * 0.6,
                    (Math.random() - 0.5) * 0.1, 0.08 + Math.random() * 0.05, (Math.random() - 0.5) * 0.1);
            }
        }
    }

    /** Пузыри и брызги в точке удара. */
    static class HitBubbles extends Module {
        static final String[] NAMES = {"Лопающиеся пузыри", "Брызги", "Пузыри (видны в воде)"};
        static final ParticleEffect[] TYPES = {ParticleTypes.BUBBLE_POP, ParticleTypes.SPLASH, ParticleTypes.BUBBLE};
        final Setting.Slider count = slider("count", "Количество", 3, 40, 1, 14);
        final Setting.Slider spread = slider("spread", "Разлёт", 0.05f, 0.8f, 0.05f, 0.25f);
        final Setting.Choice type = choice("type", "Тип", NAMES, 0);
        HitBubbles() { super("HitBubbles", "Пузыри при ударе", "pvp"); implemented = true; }
        @Override public void onAttack(Entity t) {
            World w = t.getWorld();
            for (int i = 0; i < (int) count.value; i++) {
                w.addParticle(TYPES[type.index],
                    t.getX() + (Math.random() - 0.5) * t.getWidth(), t.getY() + Math.random() * t.getHeight(),
                    t.getZ() + (Math.random() - 0.5) * t.getWidth(),
                    (Math.random() - 0.5) * spread.value, Math.random() * spread.value, (Math.random() - 0.5) * spread.value);
            }
        }
    }

    /** Звук при ударе по сущности. */
    static class HitSound extends Module {
        static final String[] NAMES = {"Опыт", "Попадание стрелы", "Новый уровень", "Крит"};
        static final SoundEvent[] SOUNDS = {
            SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundEvents.ENTITY_ARROW_HIT_PLAYER,
            SoundEvents.ENTITY_PLAYER_LEVELUP, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT
        };
        final Setting.Choice sound = choice("sound", "Звук", NAMES, 0);
        final Setting.Slider volume = slider("volume", "Громкость", 0.1f, 2f, 0.1f, 1f);
        final Setting.Slider pitch = slider("pitch", "Тон", 0.5f, 2f, 0.1f, 1f);
        HitSound() { super("Hit Sound", "Звук удара", "pvp"); implemented = true; }
        @Override public void onAttack(Entity t) {
            MinecraftClient.getInstance().getSoundManager().play(
                PositionedSoundInstance.master(SOUNDS[sound.index], pitch.value, volume.value));
        }
    }

    /** Подсветка выпавших предметов рядом, чтобы быстро их найти. */
    static class FastDrops extends Module {
        final Setting.Slider range = slider("range", "Радиус", 4, 32, 1, 12);
        final List<ItemEntity> marked = new ArrayList<>();
        FastDrops() { super("Fast Drops", "Подсветка выпавших предметов", "vis"); implemented = true; }
        @Override public void onTick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null || mc.world == null) return;
            Box box = p.getBoundingBox().expand(range.value);
            final List<ItemEntity> items = mc.world.getEntitiesByClass(ItemEntity.class, box, e -> true);
            marked.removeIf(e -> {
                if (e.isRemoved() || !items.contains(e)) { e.setGlowing(false); return true; }
                return false;
            });
            for (ItemEntity e : items) {
                if (!marked.contains(e)) { e.setGlowing(true); marked.add(e); }
            }
        }
        @Override public void onDisable(MinecraftClient mc) {
            for (ItemEntity e : marked) e.setGlowing(false);
            marked.clear();
        }
    }

    /** Вращающийся круг частиц вокруг каждого выпавшего предмета. */
    static class ItemCircle extends Module {
        final Setting.Slider radius = slider("radius", "Радиус круга", 0.2f, 1.2f, 0.05f, 0.45f);
        final Setting.Slider points = slider("points", "Точек в круге", 4, 20, 1, 10);
        final Setting.Slider range = slider("range", "Дальность", 4, 32, 1, 14);
        final Setting.Choice type = choice("type", "Тип частиц", PARTICLE_NAMES, 0);
        int ticks;
        ItemCircle() { super("Item Circle", "Круг вокруг предметов", "vis"); implemented = true; }
        @Override public void onTick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null || mc.world == null) return;
            if (++ticks % 3 != 0) return;
            Box box = p.getBoundingBox().expand(range.value);
            List<ItemEntity> items = mc.world.getEntitiesByClass(ItemEntity.class, box, e -> true);
            int n = (int) points.value;
            double off = ticks * 0.12;
            for (int k = 0; k < Math.min(24, items.size()); k++) {
                ItemEntity e = items.get(k);
                for (int i = 0; i < n; i++) {
                    double a = off + i * Math.PI * 2 / n;
                    mc.world.addParticle(PARTICLES[type.index],
                        e.getX() + Math.cos(a) * radius.value, e.getY() + 0.15, e.getZ() + Math.sin(a) * radius.value, 0, 0, 0);
                }
            }
        }
    }

    /** Сердечки разлетаются при потере здоровья (и по желанию при лечении). */
    static class HeartPhysics extends Module {
        final Setting.Slider perHeart = slider("per", "Сердечек за 1 сердце", 1, 10, 1, 3);
        final Setting.Slider power = slider("power", "Сила разлёта", 0.05f, 0.6f, 0.05f, 0.25f);
        final Setting.Bool onHeal = bool("heal", "Эффект при лечении", false);
        float last = -1f;
        HeartPhysics() { super("Heart Physics", "Физика сердец", "vis"); implemented = true; }
        @Override public void onTick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null) return;
            float hp = p.getHealth();
            if (last < 0f) last = hp;
            if (hp < last) burst(p, ParticleTypes.HEART, (int) Math.ceil((last - hp) / 2f * perHeart.value));
            else if (hp > last && onHeal.value) burst(p, ParticleTypes.HAPPY_VILLAGER, (int) Math.ceil((hp - last) / 2f * perHeart.value));
            last = hp;
        }
        void burst(ClientPlayerEntity p, ParticleEffect type, int n) {
            for (int i = 0; i < Math.min(n, 60); i++) {
                p.getWorld().addParticle(type,
                    p.getX() + (Math.random() - 0.5) * 0.8, p.getY() + 1.0 + Math.random() * 0.8, p.getZ() + (Math.random() - 0.5) * 0.8,
                    (Math.random() - 0.5) * power.value * 2, 0.1 + Math.random() * 0.15, (Math.random() - 0.5) * power.value * 2);
            }
        }
        @Override public void onDisable(MinecraftClient mc) { last = -1f; }
    }

    /** Автоматически листает слоты хотбара. */
    static class ItemScroller extends Module {
        final Setting.Slider interval = slider("interval", "Интервал (тики)", 2, 100, 1, 20);
        final Setting.Bool skipEmpty = bool("skip", "Пропускать пустые слоты", true);
        int t;
        ItemScroller() { super("Item Scroller", "Авто-прокрутка хотбара", "pvp"); implemented = true; }
        @Override public void onTick(MinecraftClient mc) {
            ClientPlayerEntity p = mc.player;
            if (p == null || mc.currentScreen != null) return;
            if (++t < (int) interval.value) return;
            t = 0;
            PlayerInventory inv = p.getInventory();
            int cur = inv.selectedSlot;
            for (int i = 1; i <= 9; i++) {
                int s = (cur + i) % 9;
                if (!skipEmpty.value || !inv.getStack(s).isEmpty()) { inv.selectedSlot = s; break; }
            }
        }
    }

    /** Светящаяся рамка по краям экрана. */
    static class GhostFrame extends Module {
        static final int[] COLORS = {0x2F7DF6, 0x8A5CF6, 0xE5484D, 0x3DDC84, 0xFFFFFF};
        final Setting.Slider thick = slider("thick", "Толщина", 4, 80, 1, 24);
        final Setting.Slider alpha = slider("alpha", "Яркость", 0.1f, 1f, 0.05f, 0.5f);
        final Setting.Choice color = choice("color", "Цвет", new String[]{"Синий", "Фиолетовый", "Красный", "Зелёный", "Белый"}, 0);
        final Setting.Bool pulse = bool("pulse", "Пульсация", true);
        GhostFrame() { super("Ghost Frame", "Призрачная рамка экрана", "vis"); implemented = true; }
        @Override public void onHud(DrawContext ctx) {
            int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
            float a = alpha.value;
            if (pulse.value) a *= 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 400.0);
            int t = (int) thick.value;
            int c = COLORS[color.index];
            int strong = (((int) (a * 255)) << 24) | c;
            ctx.fillGradient(0, 0, w, t, strong, c);
            ctx.fillGradient(0, h - t, w, h, c, strong);
            for (int i = 0; i < t; i++) {
                int col = (((int) (a * 255 * (1f - (float) i / t))) << 24) | c;
                ctx.fill(i, t, i + 1, h - t, col);
                ctx.fill(w - i - 1, t, w - i, h - t, col);
            }
        }
    }

    public static void init() {
        ALL.add(new FlyGlow());
        ALL.add(new FastBright());
        ALL.add(new SandEffects());
        ALL.add(new HitBubbles());
        ALL.add(new HitSound());
        ALL.add(new FastDrops());
        ALL.add(new ItemCircle());
        ALL.add(new HeartPhysics());
        ALL.add(new ItemScroller());
        ALL.add(new JumpCircles());
        ALL.add(new JumpParticles());
        ALL.add(new GhostFrame());
    }

    public static Module find(String name) {
        for (Module m : ALL) if (m.name.equalsIgnoreCase(name.trim())) return m;
        return null;
    }

    public static void tick(MinecraftClient mc) {
        for (Module m : ALL) {
            try {
                if (m.enabled) { m.wasOn = true; m.onTick(mc); }
                else if (m.wasOn) { m.wasOn = false; m.onDisable(mc); }
            } catch (Exception e) {
                m.enabled = false;
                System.err.println("[FlyVisuals] " + m.name + " выключен из-за ошибки: " + e);
            }
        }
    }

    public static void attack(Entity target) {
        for (Module m : ALL) {
            if (!m.enabled) continue;
            try { m.onAttack(target); } catch (Exception ignored) {}
        }
    }

    public static void hud(DrawContext ctx) {
        for (Module m : ALL) {
            if (!m.enabled) continue;
            try { m.onHud(ctx); } catch (Exception ignored) {}
        }
    }
}
