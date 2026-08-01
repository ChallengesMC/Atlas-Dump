package net.challengesmc.atlasdump.exporter.mixin;

import net.challengesmc.atlasdump.exporter.AtlasDumpExporter;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Inject(method = "onGameLoadFinished", at = @At("TAIL"))
    private void atlasDump$finishAfterInitialResourceLoad(CallbackInfo callbackInfo) {
        AtlasDumpExporter.finish((Minecraft) (Object) this);
    }
}
