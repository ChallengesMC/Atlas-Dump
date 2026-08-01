package net.challengesmc.atlasdump.exporter.mixin;

import net.challengesmc.atlasdump.exporter.AtlasDumpExporter;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TextureAtlas.class)
abstract class TextureAtlasMixin {
    @Inject(method = "upload", at = @At("TAIL"))
    private void atlasDump$exportAfterUpload(SpriteLoader.Preparations preparations, CallbackInfo callbackInfo) {
        TextureAtlas atlas = (TextureAtlas) (Object) this;
        AtlasDumpExporter.export(atlas.location(), preparations.regions().keySet());
    }
}
