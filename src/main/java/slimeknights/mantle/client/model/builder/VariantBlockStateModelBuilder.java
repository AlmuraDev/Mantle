package slimeknights.mantle.client.model.builder;

import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.block.dispatch.VariantMutator;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import net.neoforged.neoforge.client.model.generators.blockstate.CustomBlockStateModelBuilder;
import net.neoforged.neoforge.client.model.generators.blockstate.UnbakedMutator;
import slimeknights.mantle.client.model.RetexturedModel;
import slimeknights.mantle.client.model.connected.ConnectedModel;

import java.util.function.Function;

/**
 * Block state datagen builder for Mantle block state model types wrapping a single {@link Variant},
 * such as {@link RetexturedModel.BlockStateUnbaked} and {@link ConnectedModel.BlockStateUnbaked}.
 * Variant mutators such as rotations are applied to the wrapped variant.
 */
@SuppressWarnings("unused")  // API
public class VariantBlockStateModelBuilder extends CustomBlockStateModelBuilder {
  private final Function<Variant,CustomUnbakedBlockStateModel> factory;
  private final Variant variant;

  public VariantBlockStateModelBuilder(Function<Variant,CustomUnbakedBlockStateModel> factory, Variant variant) {
    this.factory = factory;
    this.variant = variant;
  }

  /** Creates a builder for a retextured block state model */
  public static VariantBlockStateModelBuilder retextured(Variant variant) {
    return new VariantBlockStateModelBuilder(RetexturedModel.BlockStateUnbaked::new, variant);
  }

  /** Creates a builder for a connected block state model */
  public static VariantBlockStateModelBuilder connected(Variant variant) {
    return new VariantBlockStateModelBuilder(ConnectedModel.BlockStateUnbaked::new, variant);
  }

  @Override
  public VariantBlockStateModelBuilder with(VariantMutator variantMutator) {
    return new VariantBlockStateModelBuilder(factory, variantMutator.apply(variant));
  }

  @Override
  public CustomBlockStateModelBuilder with(UnbakedMutator variantMutator) {
    return new Simple(variantMutator.apply(toUnbaked()));
  }

  @Override
  public CustomUnbakedBlockStateModel toUnbaked() {
    return factory.apply(variant);
  }
}
