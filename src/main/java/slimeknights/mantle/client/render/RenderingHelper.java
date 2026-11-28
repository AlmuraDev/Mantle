package slimeknights.mantle.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Vector3f;

import javax.annotation.Nullable;

/** Utilizes for rendering, used by Mantle mods. */
public class RenderingHelper {
  private RenderingHelper() {}

  /* Rotation */

  /**
   * Applies horizontal rotation to the given block entity renderer
   * @param matrices  Matrix stack
   * @param state     Block state, checked for {@link BlockStateProperties#HORIZONTAL_FACING}
   * @return  True if rotation was applied. Caller is expected to call {@link PoseStack#popPose()} if true
   */
  public static boolean applyRotation(PoseStack matrices, BlockState state) {
    if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
      return applyRotation(matrices, state.getValue(BlockStateProperties.HORIZONTAL_FACING));
    }
    return false;
  }

  /**
   * Applies horizontal rotation to the given block entity renderer
   * @param matrices  Matrix stack
   * @param facing    Direction of rotation
   * @return  True if rotation was applied. Caller is expected to call {@link PoseStack#popPose()} if true
   */
  public static boolean applyRotation(PoseStack matrices, Direction facing) {
    // south has a facing of 0, no rotation needed
    if (facing.getAxis().isHorizontal() && facing != Direction.SOUTH) {
      matrices.pushPose();
      matrices.translate(0.5, 0, 0.5);
      matrices.rotateDegrees(Axis.YP, -90f * (facing.get2DDataValue()));
      matrices.translate(-0.5, 0, -0.5);
      return true;
    }
    return false;
  }


  /* Items */

  /**
   * Updates the render state for a single item in a block entity renderer. Call during render state extraction.
   * @param resolver    Item model resolver, typically from the block entity renderer context
   * @param output      Render state to update
   * @param item        Item to render
   * @param renderItem  Render item for render information
   * @param level       Level containing the block entity
   * @param seed        Seed for the item model
   */
  public static void extractItem(ItemModelResolver resolver, ItemStackRenderState output, ItemStack item, RenderItem renderItem, @Nullable Level level, int seed) {
    if (renderItem.isHidden() || item.isEmpty()) {
      output.clear();
    } else {
      resolver.updateForTopItem(output, item, renderItem.getTransform(), level, null, seed);
    }
  }

  /**
   * Updates the render state for a single item in a block entity renderer using the global item model resolver. Call during render state extraction.
   * @see #extractItem(ItemModelResolver, ItemStackRenderState, ItemStack, RenderItem, Level, int)
   */
  public static void extractItem(ItemStackRenderState output, ItemStack item, RenderItem renderItem, @Nullable Level level, int seed) {
    extractItem(Minecraft.getInstance().getItemModelResolver(), output, item, renderItem, level, seed);
  }

  /**
   * Submits a single item in a block entity renderer
   * @param matrices    Matrix stack instance
   * @param collector   Node collector
   * @param item        Item render state, from {@link #extractItem(ItemModelResolver, ItemStackRenderState, ItemStack, RenderItem, Level, int)}
   * @param renderItem  Render item for render information
   * @param light       Model light
   */
  public static void renderItem(PoseStack matrices, SubmitNodeCollector collector, ItemStackRenderState item, RenderItem renderItem, int light) {
    // if the item says skip, skip
    if (renderItem.isHidden()) return;
    // if no stack, skip
    if (item.isEmpty()) return;

    // start rendering
    matrices.pushPose();
    Vector3f center = renderItem.getCenterScaled();
    matrices.translate(center.x(), center.y(), center.z());

    // scale
    float scale = renderItem.getSizeScaled();
    matrices.scale(scale, scale, scale);

    // rotate X, then Y
    float x = renderItem.getX();
    if (x != 0) {
      matrices.rotateDegrees(Axis.XP, x);
    }
    float y = renderItem.getY();
    if (y != 0) {
      matrices.rotateDegrees(Axis.YP, y);
    }

    // render the actual item
    item.submit(matrices, collector, light, OverlayTexture.NO_OVERLAY, 0);
    matrices.popPose();
  }

  /** @deprecated use {@link FluidRenderer#renderFaucetFluids(LevelAccessor, BlockPos, Direction, PoseStack, VertexConsumer, TextureAtlasSprite, TextureAtlasSprite, int, int)} */
  @Deprecated(forRemoval = true)
  public static void renderFaucetFluids(LevelAccessor world, BlockPos pos, Direction direction, PoseStack matrices, VertexConsumer buffer, TextureAtlasSprite still, TextureAtlasSprite flowing, int color, int light) {
    FluidRenderer.renderFaucetFluids(world, pos, direction, matrices, buffer, still, flowing, color, light);
  }
}
