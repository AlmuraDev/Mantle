package slimeknights.mantle.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/** Block entity renderer that renders 1 or more items using {@link RenderItem} */
@SuppressWarnings("unused")  // API
public class InventoryBlockEntityRenderer<T extends BlockEntity & Container> implements BlockEntityRenderer<T, InventoryBlockEntityRenderer.InventoryRenderState> {
  protected final ItemModelResolver itemModelResolver;

  public InventoryBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    this.itemModelResolver = context.itemModelResolver();
  }

  @Override
  public InventoryRenderState createRenderState() {
    return new InventoryRenderState();
  }

  @Override
  public void extractRenderState(T inventory, InventoryRenderState state, float partialTicks, Vec3 cameraPosition, @Nullable ModelFeatureRenderer.CrumblingOverlay breakProgress) {
    BlockEntityRenderer.super.extractRenderState(inventory, state, partialTicks, cameraPosition, breakProgress);
    extractItems(itemModelResolver, inventory, state);
  }

  /** Extracts the items from the given inventory into the render state */
  public static void extractItems(ItemModelResolver resolver, BlockEntity blockEntity, Container inventory, InventoryRenderState state) {
    BlockState blockState = blockEntity.getBlockState();
    state.state = blockState;
    state.renderItems = inventory.isEmpty() ? List.of() : RenderItem.REGISTRY.get(blockState, List.of());
    int size = Math.min(state.renderItems.size(), inventory.getContainerSize());
    // reuse render states where possible
    while (state.items.size() < size) {
      state.items.add(new ItemStackRenderState());
    }
    int seed = (int) blockEntity.getBlockPos().asLong();
    for (int i = 0; i < state.items.size(); i++) {
      ItemStackRenderState itemState = state.items.get(i);
      if (i < size) {
        RenderingHelper.extractItem(resolver, itemState, inventory.getItem(i), state.renderItems.get(i), blockEntity.getLevel(), seed + i);
      } else {
        itemState.clear();
      }
    }
  }

  /** Extracts the items from the given inventory into the render state */
  public static <T extends BlockEntity & Container> void extractItems(ItemModelResolver resolver, T inventory, InventoryRenderState state) {
    extractItems(resolver, inventory, inventory, state);
  }

  @Override
  public void submit(InventoryRenderState state, PoseStack matrices, SubmitNodeCollector collector, CameraRenderState camera) {
    submitItems(state, matrices, collector);
  }

  /** Submits the items in the render state */
  public static void submitItems(InventoryRenderState state, PoseStack matrices, SubmitNodeCollector collector) {
    List<RenderItem> renderItems = state.renderItems;
    if (!renderItems.isEmpty()) {
      // if the block is rotatable, rotate item display
      boolean isRotated = RenderingHelper.applyRotation(matrices, state.state);

      // render items
      int size = Math.min(renderItems.size(), state.items.size());
      for (int i = 0; i < size; i++) {
        RenderingHelper.renderItem(matrices, collector, state.items.get(i), renderItems.get(i), state.lightCoords);
      }

      // pop back rotation
      if (isRotated) {
        matrices.popPose();
      }
    }
  }

  @Override
  public boolean shouldRenderOffScreen() {
    return true;
  }

  /** Render state for an inventory block entity */
  public static class InventoryRenderState extends BlockEntityRenderState {
    /** Block state of the block entity */
    public BlockState state = Blocks.AIR.defaultBlockState();
    /** Item display locations */
    public List<RenderItem> renderItems = List.of();
    /** Items to render, matching indexes with {@link #renderItems} */
    public final List<ItemStackRenderState> items = new ArrayList<>();
  }
}
