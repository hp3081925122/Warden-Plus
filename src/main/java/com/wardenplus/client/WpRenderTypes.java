package com.wardenplus.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.wardenplus.WardenPlus;
import java.util.function.Function;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

public final class WpRenderTypes {
    public static final Identifier GLOW = tex("glow");
    public static final Identifier BAND = tex("band");
    public static final Identifier FADE = tex("fade");
    public static final Identifier RUNE = tex("rune");
    public static final Identifier CRACK = tex("crack");
    public static final Identifier NOISE = tex("noise");
    public static final Identifier WHITE = tex("white");
    public static final Identifier VIGNETTE = tex("vignette");

    // 基于原版粒子着色器派生双面管线，确保在所有光影包下正确保留顶点染色
    private static final RenderPipeline ADDITIVE_PIPELINE = RenderPipelines.TRANSLUCENT_PARTICLE.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(WardenPlus.MOD_ID, "pipeline/vfx_particle_additive"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();

    private static final RenderPipeline TRANSLUCENT_PIPELINE = RenderPipelines.TRANSLUCENT_PARTICLE.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(WardenPlus.MOD_ID, "pipeline/vfx_particle_translucent"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withCull(false)
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();

    private static final RenderPipeline SOLID_PIPELINE = RenderPipelines.OPAQUE_PARTICLE.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(WardenPlus.MOD_ID, "pipeline/vfx_particle_solid"))
            .withCull(false)
            .build();

    private static final Function<Identifier, RenderType> ADDITIVE = Util.memoize(t -> RenderType.create(
            "wardenplus_additive",
            RenderSetup.builder(ADDITIVE_PIPELINE)
                    .withTexture("Sampler0", t)
                    .useLightmap()
                    .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .sortOnUpload()
                    .bufferSize(8192)
                    .createRenderSetup()));
    private static final Function<Identifier, RenderType> TRANSLUCENT = Util.memoize(t -> RenderType.create(
            "wardenplus_translucent",
            RenderSetup.builder(TRANSLUCENT_PIPELINE)
                    .withTexture("Sampler0", t)
                    .useLightmap()
                    .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .sortOnUpload()
                    .bufferSize(8192)
                    .createRenderSetup()));
    public static final RenderType SOLID = RenderType.create(
            "wardenplus_solid",
            RenderSetup.builder(SOLID_PIPELINE)
                    .withTexture("Sampler0", WHITE)
                    .useLightmap()
                    .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                    .bufferSize(8192)
                    .createRenderSetup());

    private WpRenderTypes() {
    }

    private static Identifier tex(String n) {
        return Identifier.fromNamespaceAndPath(WardenPlus.MOD_ID, "textures/vfx/" + n + ".png");
    }

    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(ADDITIVE_PIPELINE);
        event.registerPipeline(TRANSLUCENT_PIPELINE);
        event.registerPipeline(SOLID_PIPELINE);
    }

    public static RenderType additive(Identifier texture) {
        return ADDITIVE.apply(texture);
    }

    public static RenderType translucent(Identifier texture) {
        return TRANSLUCENT.apply(texture);
    }
}
