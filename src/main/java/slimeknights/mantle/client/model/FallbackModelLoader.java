package slimeknights.mantle.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import slimeknights.mantle.Mantle;

/**
 * Loads the first model from a list of models that has a loaded mod ID, ideal for optional CTM model support
 */
@RequiredArgsConstructor
public enum FallbackModelLoader implements UnbakedModelLoader<UnbakedModel> {
  INSTANCE;

  /** Model loader ID */
  public static final Identifier ID = Mantle.getResource("fallback");

  /** Gets the mod ID required by the given model entry, or null if no mod is required */
  private static String getRequiredMod(JsonObject entry) {
    if (entry.has("fallback_mod_id")) {
      return GsonHelper.getAsString(entry, "fallback_mod_id");
    }
    if (entry.has("loader")) {
      JsonElement loader = entry.get("loader");
      String name;
      if (loader.isJsonObject()) {
        name = GsonHelper.getAsString(loader.getAsJsonObject(), "id");
      } else {
        name = GsonHelper.convertToString(loader, "loader");
      }
      Identifier id = Identifier.tryParse(name);
      if (id == null) {
        throw new JsonSyntaxException("Invalid loader ID " + name);
      }
      return id.getNamespace();
    }
    return null;
  }

  @Override
  public UnbakedModel read(JsonObject data, JsonDeserializationContext context) {
    JsonArray models = GsonHelper.getAsJsonArray(data, "models");
    if (models.size() < 2) {
      throw new JsonSyntaxException("Fallback model must contain at least 2 models");
    }

    // try loading each model
    for (int i = 0; i < models.size(); i++) {
      String debugName = "models[" + i + "]";
      JsonObject entry = GsonHelper.convertToJsonObject(models.get(i), debugName);

      // if the mod is loaded, try loading the given model
      String modId = getRequiredMod(entry);
      if (modId == null || ModList.get().isLoaded(modId)) {
        try {
          // the nested model is returned directly, so it is not possible to extend the fallback model
          // but that is not normally possible with loaders
          return context.deserialize(entry, UnbakedModel.class);
        } catch (JsonSyntaxException e) {
          // wrap exceptions to make it more clear what failed
          throw new JsonSyntaxException("Failed to parse fallback model " + debugName, e);
        }
      }
    }

    // no model was successful, sadness
    throw new JsonSyntaxException("Failed to load fallback model, all " + models.size() + " variants had a failed condition");
  }
}
