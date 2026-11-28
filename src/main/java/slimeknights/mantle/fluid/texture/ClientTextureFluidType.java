package slimeknights.mantle.fluid.texture;

import lombok.RequiredArgsConstructor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.environment.FogEnvironment;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import org.joml.Vector3f;
import org.joml.Vector4f;
import slimeknights.mantle.client.render.FluidRenderer;

import javax.annotation.Nullable;

/**
 * Implementation of {@link IClientFluidTypeExtensions} using {@link FluidTexture}. Register in {@link net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent}.
 * Fluid textures and tints are now part of the fluid model, which {@link FluidTextureManager} registers for all fluids using this extension.
 */
@RequiredArgsConstructor
public class ClientTextureFluidType implements IClientFluidTypeExtensions, FluidTintSource {
  protected final FluidType type;
  private Vector3f fogColor;

  /** Gets the tint color for this fluid */
  public int getTintColor() {
    return FluidTextureManager.getColor(type);
  }

  /** Gets the tint color for the given fluid stack */
  public int getTintColor(FluidStack stack) {
    return getTintColor();
  }

  /** Gets the still texture for this fluid */
  public Identifier getStillTexture() {
    return FluidTextureManager.getStillTexture(type);
  }

  /** Gets the flowing texture for this fluid */
  public Identifier getFlowingTexture() {
    return FluidTextureManager.getFlowingTexture(type);
  }

  /** Gets the flowing texture used for the fluid model in the world */
  public Identifier getModelFlowingTexture() {
    return getFlowingTexture();
  }

  /** Gets the overlay texture for this fluid */
  @Nullable
  public Identifier getOverlayTexture() {
    return FluidTextureManager.getOverlayTexture(type);
  }

  /** Creates the fluid model for fluids using this extension */
  public FluidModel.Unbaked createModel() {
    Identifier overlay = getOverlayTexture();
    return new FluidModel.Unbaked(new Material(getStillTexture()), new Material(getModelFlowingTexture()), overlay == null ? null : new Material(overlay), this);
  }


  /* Tint source */

  @Override
  public int color(FluidState state) {
    return getTintColor();
  }

  @Override
  public int colorAsStack(FluidStack stack) {
    return getTintColor(stack);
  }


  /* Camera */

  @Nullable
  @Override
  public Identifier getRenderOverlayTexture(Minecraft mc) {
    return FluidTextureManager.getCameraTexture(type);
  }

  @Override
  public void extractOverlay(Minecraft minecraft, LocalPlayer player, PlayerRenderState playerRenderState, BlockPos eyePos, float brightness) {
    FluidTexture data = FluidTextureManager.getData(type);
    Identifier camera = data.camera();
    if (camera != null) {
      FluidRenderer.extractCameraOverlay(player, playerRenderState, camera, brightness, data.cameraOpacity(), data.color());
    }
  }

  @Override
  public void modifyFogColor(Camera camera, float partialTick, ClientLevel level, int renderDistance, float darkenWorldAmount, Vector4f fluidFogColor) {
    // nothing to do if fog color is white
    int fluidColor = FluidTextureManager.getData(type).fogColor();
    if (fluidColor != -1) {
      // cache the vector for fog color to reduce computation time
      if (fogColor == null) {
        fogColor = new Vector3f(ARGB.red(fluidColor) / 255f, ARGB.green(fluidColor) / 255f, ARGB.blue(fluidColor) / 255f);
      }
      fluidFogColor.x *= fogColor.x;
      fluidFogColor.y *= fogColor.y;
      fluidFogColor.z *= fogColor.z;
    }
  }

  @Override
  public void modifyFogRender(Camera camera, @Nullable FogEnvironment environment, float renderDistance, float partialTick, FogData fogData) {
    FluidTexture data = FluidTextureManager.getData(type);
    // fog shape is no longer supported by vanilla, but still used to mark that the fog distance is overridden
    if (data.fogShape() != null) {
      float start = data.fogStart();
      if (start < fogData.environmentalStart) {
        fogData.environmentalStart = start;
      }
      float end = data.fogEnd();
      if (end < fogData.environmentalEnd) {
        fogData.environmentalEnd = end;
      }
    }
  }
}
