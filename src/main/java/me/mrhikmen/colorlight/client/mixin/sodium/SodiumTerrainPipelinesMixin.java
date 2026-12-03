package me.mrhikmen.colorlight.client.mixin.sodium;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.UniformType;

import me.mrhikmen.colorlight.client.core.render.gpu.ColorLightGpu;
import me.mrhikmen.colorlight.client.core.render.gpu.SodiumHookMarkers;

import net.caffeinemc.mods.sodium.client.render.chunk.shader.SodiumTerrainPipelines;
import net.minecraft.resources.Identifier;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SodiumTerrainPipelines.class)
public abstract class SodiumTerrainPipelinesMixin implements SodiumHookMarkers.Shader {

    /** Sodium declares LIGHT_GROUP on SodiumTerrainPipelines, not ShaderChunkRenderer. */
    @Mutable
    @Shadow
    @Final
    public static BindGroupLayout LIGHT_GROUP;

    @Inject(method = "<clinit>", at = @At("TAIL"), require = 0)
    private static void colorlight$extendLightGroup(CallbackInfo ci) {
        if (!ColorLightGpu.gpuMode())
            return;

        LIGHT_GROUP = BindGroupLayout.builder()
                .withUniform("u_LightTex", UniformType.COMBINED_IMAGE_SAMPLER)
                .withUniform("u_CLHeader", UniformType.TEXEL_BUFFER, GpuFormat.R32_SINT)
                .withUniform("u_CLData", UniformType.TEXEL_BUFFER, GpuFormat.R32_SINT)
                .withUniform("u_CLPool", UniformType.TEXEL_BUFFER, GpuFormat.R32_SINT)
                .build();
        ColorLightGpu.layoutPatched = true;
    }

    @ModifyArg(
            method = {"createShader"},
            at = @At(value = "INVOKE", target = "withVertexShader"),
            index = 0,
            require = 0
    )
    private static Identifier colorlight$vertexShader(Identifier original) {
        if (ColorLightGpu.gpuMode() && ColorLightGpu.SODIUM_TERRAIN_SHADER.equals(original)) {
            ColorLightGpu.vertexRedirected = true;
            return ColorLightGpu.COLORLIGHT_TERRAIN_SHADER;
        }
        return original;
    }

    @ModifyArg(
            method = {"createShader"},
            at = @At(value = "INVOKE", target = "withFragmentShader"),
            index = 0,
            require = 0
    )
    private static Identifier colorlight$fragmentShader(Identifier original) {
        if (ColorLightGpu.gpuMode() && ColorLightGpu.SODIUM_TERRAIN_SHADER.equals(original)) {
            ColorLightGpu.fragmentRedirected = true;
            return ColorLightGpu.COLORLIGHT_TERRAIN_SHADER;
        }
        return original;
    }
}
