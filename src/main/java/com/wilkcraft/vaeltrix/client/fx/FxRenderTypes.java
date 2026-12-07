package com.wilkcraft.vaeltrix.client.fx;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.Util;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

public final class FxRenderTypes extends RenderType {
  private FxRenderTypes(String n, VertexFormat f, VertexFormat.Mode m, int buf,
      boolean crumbling, boolean sort, Runnable setup, Runnable clear) {
    super(n, f, m, buf, crumbling, sort, setup, clear);
  }

  private static final Function<ResourceLocation, RenderType> ADD = Util
      .memoize(tex -> create("vaeltrix_add", DefaultVertexFormat.NEW_ENTITY, VertexFormat.Mode.QUADS, 1536, false, true,
          CompositeState.builder()
              .setShaderState(RENDERTYPE_ENTITY_TRANSLUCENT_EMISSIVE_SHADER)
              .setTextureState(new TextureStateShard(tex, false, false))
              .setTransparencyState(LIGHTNING_TRANSPARENCY)
              .setCullState(NO_CULL)
              .setWriteMaskState(COLOR_WRITE)
              .setOverlayState(OVERLAY)
              .createCompositeState(false)));

  public static RenderType additive(ResourceLocation tex) {
    return ADD.apply(tex);
  }
}