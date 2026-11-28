package slimeknights.mantle.fluid.texture;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.fluids.FluidType;

/** Client logic for {@link slimeknights.mantle.fluid.InvertedFluid}. Register in {@link net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent}. */
@SuppressWarnings("unused")  // API
public class ClientInvertedFluidType extends ClientTextureFluidType {
  public ClientInvertedFluidType(FluidType type) {
    super(type);
  }

  /** In world, the flowing texture is flipped as the fluid flows upwards */
  @Override
  public Identifier getModelFlowingTexture() {
    return getFlowingTexture().withSuffix("_inverted");
  }
}
