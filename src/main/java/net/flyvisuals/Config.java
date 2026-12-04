package net.flyvisuals;

import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

public class Config {
    public static boolean hitSounds = true, killSounds = true, killEffect = true;
    public static boolean weather = true, tint = true, fog = true;
    public static int season = 1, intensity = 1;
    public static final String[] SEASONS = {"Вимкнено", "Зима", "Весна", "Літо", "Осінь", "Дощ"};
    public static final String[] LEVELS = {"Слабка", "Середня", "Сильна"};
    public static int hitSound = 0, killSound = 1, effect = 0;

    public static final String[] SOUND_NAMES = {"Orb", "Level Up", "Pling Hit", "Crit", "Anvil"};
    public static final SoundEvent[] SOUNDS = {
        SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundEvents.ENTITY_PLAYER_LEVELUP,
        SoundEvents.ENTITY_ARROW_HIT_PLAYER, SoundEvents.ENTITY_PLAYER_ATTACK_CRIT, SoundEvents.BLOCK_ANVIL_LAND
    };
    public static final String[] EFFECT_NAMES = {"Totem", "Вогонь", "Серця", "Хмара"};
    public static final ParticleEffect[] EFFECTS = {
        ParticleTypes.TOTEM_OF_UNDYING, ParticleTypes.FLAME, ParticleTypes.HEART, ParticleTypes.CLOUD
    };
}
