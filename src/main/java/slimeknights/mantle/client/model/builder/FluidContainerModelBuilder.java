package slimeknights.mantle.client.model.builder;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.model.generators.template.CustomLoaderBuilder;
import slimeknights.mantle.client.model.FluidContainerModel;
import slimeknights.mantle.data.loadable.Loadables;

import javax.annotation.Nullable;

/**
 * Builder for {@link slimeknights.mantle.client.model.FluidContainerModel}.
 * Note the client item must use the {@code mantle:fluid_container} item model type to display fluids, see {@link FluidContainerModel.ItemUnbaked}.
 */
@SuppressWarnings("unused")  // API
public class FluidContainerModelBuilder extends CustomLoaderBuilder {
  private Fluid fluid = Fluids.EMPTY;
  private DataComponentPatch components = DataComponentPatch.EMPTY;
  private boolean flipGas = true;
  private boolean optional = false;
  @Nullable
  private Identifier textureOverride = null;

  public FluidContainerModelBuilder() {
    super(FluidContainerModel.ID, false);
  }

  /** Sets the fluid */
  public FluidContainerModelBuilder fluid(Fluid fluid) {
    this.fluid = fluid;
    return this;
  }

  /** Sets the fluid components */
  public FluidContainerModelBuilder components(DataComponentPatch components) {
    this.components = components;
    return this;
  }

  /** Sets whether the model flips gas fluids upsidedown */
  public FluidContainerModelBuilder flipGas(boolean flipGas) {
    this.flipGas = flipGas;
    return this;
  }

  /** Marks this fluid as optional, preventing errors if the fluid is not registered. */
  public FluidContainerModelBuilder fluidOptional() {
    this.optional = true;
    return this;
  }

  /**
   * Sets the path to the texture overrides model, for adding additional fluid texture overrides. Only used if {@link #fluid(Fluid)} is empty.
   * See {@link slimeknights.mantle.client.model.TextureMapManager} for more information.
   */
  public FluidContainerModelBuilder textureOverride(Identifier textureOverride) {
    this.textureOverride = textureOverride;
    return this;
  }

  @Override
  protected CustomLoaderBuilder copyInternal() {
    FluidContainerModelBuilder builder = new FluidContainerModelBuilder();
    builder.fluid = this.fluid;
    builder.components = this.components;
    builder.flipGas = this.flipGas;
    builder.optional = this.optional;
    builder.textureOverride = this.textureOverride;
    return builder;
  }

  @Override
  public JsonObject toJson(JsonObject json) {
    json = super.toJson(json);
    if (fluid != Fluids.EMPTY) {
      JsonElement fluidElement = Loadables.FLUID.serialize(this.fluid);
      if (components.isEmpty() && !optional) {
        json.add("fluid", fluidElement);
      } else {
        JsonObject fluid = new JsonObject();
        fluid.add("name", fluidElement);
        fluid.add("components", Loadables.DATA_COMPONENTS.serialize(components));
        if (optional) {
          fluid.addProperty("optional", true);
        }
        json.add("fluid", fluid);
      }
    } else if (textureOverride != null) {
      json.addProperty("texture_overrides", textureOverride.toString());
    }
    json.addProperty("flip_gas", flipGas);
    return json;
  }
}
