package flyvisuals.mixin;

import flyvisuals.FlyTitleScreen;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    /** Подменяет ванильное главное меню на наше. */
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen flyvisuals$replaceTitle(Screen screen) {
        if (screen != null && screen.getClass() == TitleScreen.class) return new FlyTitleScreen();
        return screen;
    }
}
