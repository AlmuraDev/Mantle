package slimeknights.mantle.client.model.builder;

import com.google.gson.JsonObject;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.generators.template.CustomLoaderBuilder;
import slimeknights.mantle.client.model.ItemKey;
import slimeknights.mantle.client.model.ItemKeyModel;

import javax.annotation.Nullable;

/**
 * Builder for {@link ItemKeyModel}.
 * Note the client item must use the {@code mantle:item_key} item model type to switch textures, see {@link ItemKeyModel.ItemUnbaked}.
 */
@SuppressWarnings("unused")  // API
@Setter
@Accessors(fluent = true)
public class ItemKeyModelBuilder extends CustomLoaderBuilder {
  @Nullable
  private ItemKey key = null;
  @Nullable
  private Identifier extraTexturesKey = null;
  public ItemKeyModelBuilder() {
    super(ItemKeyModel.ID, false);
  }

  @Override
  protected CustomLoaderBuilder copyInternal() {
    ItemKeyModelBuilder builder = new ItemKeyModelBuilder();
    builder.key = this.key;
    builder.extraTexturesKey = this.extraTexturesKey;
    return builder;
  }

  @Override
  public JsonObject toJson(JsonObject json) {
    if (key == null) {
      throw new IllegalStateException("Must set key to use ItemKeyModel");
    }
    json = super.toJson(json);
    json.add("item_key", ItemKey.LOADER.serialize(key));
    if (extraTexturesKey != null) {
      json.addProperty("extra_textures_key", extraTexturesKey.toString());
    }
    return json;
  }
}
