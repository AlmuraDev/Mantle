package slimeknights.mantle.client.model.builder;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.neoforged.neoforge.client.model.generators.template.CustomLoaderBuilder;
import slimeknights.mantle.client.model.RetexturedModel;

/**
 * Builder for using {@link slimeknights.mantle.client.model.RetexturedModel} in Neo block model datagen.
 * Note the block state must use the {@code mantle:retextured} block state model type and the client item the {@code mantle:retextured}
 * item model type to retexture, see {@link VariantBlockStateModelBuilder#retextured(net.minecraft.client.renderer.block.dispatch.Variant)} and {@link RetexturedModel.ItemUnbaked}.
 */
@SuppressWarnings("unused") // API
public class RetexturedModelBuilder extends ColoredModelBuilder {
  private final JsonArray retextured = new JsonArray();
  public RetexturedModelBuilder() {
    super(RetexturedModel.ID, true);
  }

  /** Marks the given texture as retextured. Uses the texture name, not path. */
  public RetexturedModelBuilder retexture(String name) {
    this.retextured.add(name);
    return this;
  }

  @Override
  protected CustomLoaderBuilder copyInternal() {
    RetexturedModelBuilder builder = copyColors(new RetexturedModelBuilder());
    builder.retextured.addAll(this.retextured.deepCopy());
    return builder;
  }

  @Override
  public JsonObject toJson(JsonObject json) {
    if (retextured.isEmpty()) {
      throw new IllegalStateException("Must have at least 1 texture to be retextured.");
    }
    json = super.toJson(json);
    json.add("retextured", retextured.deepCopy());
    return json;
  }
}
