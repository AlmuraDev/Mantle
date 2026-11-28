package slimeknights.mantle.client.book.structure;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Transformation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockQuadOutput;
import net.minecraft.client.renderer.block.BlockStateModelSet;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.book.structure.level.TemplateLevel;

import javax.annotation.Nullable;

/**
 * Renders book structures in a GUI. GUIs no longer support 3D rendering directly, so the structure is drawn to a texture through a picture in picture renderer.
 * Registered in {@link slimeknights.mantle.client.ClientEvents}.
 */
public class StructureGuiRenderer extends PictureInPictureRenderer<StructureGuiRenderer.State> {
  private long lastPrintedErrorTimeMs = -1;

  @Override
  public Class<State> getRenderStateClass() {
    return State.class;
  }

  @Override
  protected String getTextureLabel() {
    return "mantle_book_structure";
  }

  @Override
  protected float getTranslateY(int height, int guiScale) {
    // center the structure in the area
    return height / 2.0F;
  }

  @Override
  protected void renderToTexture(State state, PoseStack poseStack, SubmitNodeCollector collector) {
    StructureInfo info = state.info();
    int structureLength = info.structureLength;
    int structureWidth = info.structureWidth;
    int structureHeight = info.structureHeight;

    // the picture in picture pose has Y and Z flipped compared to the old GUI pose, undo that so the old transforms apply as is
    poseStack.scale(1, -1, -1);
    poseStack.mulPose(state.transform());
    poseStack.translate(structureLength / -2f, structureHeight / -2f, structureWidth / -2f);

    TemplateLevel level = state.level();
    collector.submitCustomGeometry(poseStack, RenderTypes.translucentMovingBlock(), (pose, buffer) -> {
      try {
        renderBlocks(level, structureLength, structureHeight, structureWidth, pose, buffer);
      } catch (Exception e) {
        long now = System.currentTimeMillis();
        if (now > this.lastPrintedErrorTimeMs + 1000) {
          Mantle.logger.error("Failed to render structure", e);
          this.lastPrintedErrorTimeMs = now;
        }
      }
    });
  }

  /** Tesselates all blocks in the structure into the buffer */
  private static void renderBlocks(TemplateLevel level, int structureLength, int structureHeight, int structureWidth, PoseStack.Pose pose, VertexConsumer buffer) {
    Minecraft minecraft = Minecraft.getInstance();
    ModelBlockRenderer blockRenderer = new ModelBlockRenderer(minecraft.options.ambientOcclusion().get(), false, minecraft.getBlockColors());
    BlockStateModelSet models = minecraft.getModelManager().getBlockStateModelSet();
    PoseStack blockPose = new PoseStack();
    blockPose.last().set(pose);
    // quads are always drawn translucent and fullbright, same as the old structure renderer
    BlockQuadOutput output = (x, y, z, quad, instance) -> {
      blockPose.pushPose();
      blockPose.translate(x, y, z);
      instance.setLightCoords(LightCoordsUtil.FULL_BRIGHT);
      buffer.putBakedQuad(blockPose.last(), quad, instance);
      blockPose.popPose();
    };

    for (int h = 0; h < structureHeight; h++) {
      for (int l = 0; l < structureLength; l++) {
        for (int w = 0; w < structureWidth; w++) {
          BlockPos pos = new BlockPos(l, h, w);
          BlockState state = level.getBlockState(pos);
          if (!state.isAir()) {
            blockRenderer.tesselateBlock(output, l, h, w, level, pos, state, models.get(state), state.getSeed(pos));
          }
        }
      }
    }
  }

  /**
   * Render state for a book structure.
   * @param level        Level containing the structure blocks
   * @param info         Structure size and animation info
   * @param transform    Rotation of the structure
   * @param x0           Left of the area in local coordinates
   * @param y0           Top of the area in local coordinates
   * @param x1           Right of the area in local coordinates
   * @param y1           Bottom of the area in local coordinates
   * @param scale        Size of a block in GUI pixels
   * @param pose         GUI pose when the structure was submitted
   * @param scissorArea  Scissor area
   * @param bounds       Screen bounds of the area
   */
  public record State(TemplateLevel level, StructureInfo info, Transformation transform, int x0, int y0, int x1, int y1, float scale, Matrix3x2fc pose,
                      @Nullable ScreenRectangle scissorArea, @Nullable ScreenRectangle bounds) implements PictureInPictureRenderState {
    public State(TemplateLevel level, StructureInfo info, Transformation transform, int x0, int y0, int x1, int y1, float scale, Matrix3x2f pose, @Nullable ScreenRectangle scissorArea) {
      this(level, info, transform, x0, y0, x1, y1, scale, pose, scissorArea, PictureInPictureRenderState.getBounds(x0, y0, x1, y1, pose, scissorArea));
    }
  }
}
