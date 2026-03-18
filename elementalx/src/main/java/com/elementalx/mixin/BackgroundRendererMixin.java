package com.elementalx.mixin;

import com.elementalx.client.DisasterClientHandler;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.FogShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.mojang.blaze3d.systems.RenderSystem;

@Mixin(BackgroundRenderer.class)
public class BackgroundRendererMixin {

    @Inject(method = "applyFog", at = @At("RETURN"))
    private static void onApplyFog(Camera camera, BackgroundRenderer.FogType fogType,
                                    float viewDistance, boolean thickenFog,
                                    float tickDelta, CallbackInfo ci) {
        float density = DisasterClientHandler.fogDensity;
        if (density > 0f) {
            float near = viewDistance * (1f - density * 10f);
            float far  = viewDistance * (1f - density * 5f);
            RenderSystem.setShaderFogStart(Math.max(1f, near));
            RenderSystem.setShaderFogEnd(Math.max(5f, far));
            RenderSystem.setShaderFogShape(FogShape.SPHERE);

            float[] c = DisasterClientHandler.fogColor;
            RenderSystem.setShaderFogColor(c[0], c[1], c[2], c[3]);
        }
    }
}
