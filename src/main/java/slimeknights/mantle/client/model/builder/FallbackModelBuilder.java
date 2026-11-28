package slimeknights.mantle.client.model.builder;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.data.models.model.ModelTemplate;
import net.minecraft.client.data.models.model.TextureMapping;
import net.neoforged.neoforge.client.model.generators.template.CustomLoaderBuilder;
import slimeknights.mantle.client.model.FallbackModelLoader;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** Builder for {@link slimeknights.mantle.client.model.FallbackModelLoader} */
@SuppressWarnings("unused")  // API
public class FallbackModelBuilder extends CustomLoaderBuilder {
  private final List<DomainModel> models = new ArrayList<>();
  public FallbackModelBuilder() {
    super(FallbackModelLoader.ID, false);
  }

  /** Adds a fallback model with a domain restriction */
  public FallbackModelBuilder fallback(ModelTemplate template, TextureMapping textures, @Nullable String modId) {
    this.models.add(new DomainModel(consumer -> serializeNestedTemplate(template, textures, consumer), modId));
    return this;
  }

  /** Adds a fallback model using the loader ID as the domain restriction */
  public FallbackModelBuilder fallback(ModelTemplate template, TextureMapping textures) {
    return fallback(template, textures, null);
  }

  /** Adds a fallback model from raw JSON with a domain restriction */
  public FallbackModelBuilder fallback(JsonObject model, @Nullable String modId) {
    JsonObject copy = model.deepCopy();
    this.models.add(new DomainModel(consumer -> consumer.accept(copy.deepCopy()), modId));
    return this;
  }

  @Override
  protected CustomLoaderBuilder copyInternal() {
    FallbackModelBuilder builder = new FallbackModelBuilder();
    builder.models.addAll(this.models);
    return builder;
  }

  @Override
  public JsonObject toJson(JsonObject json) {
    json = super.toJson(json);
    if (this.models.size() < 2) {
      throw new IllegalStateException("Must have at least two models to use the fallback loader");
    }
    JsonArray fallbacks = new JsonArray();
    for (DomainModel builder : models) {
      fallbacks.add(builder.toJson());
    }
    json.add("models", fallbacks);
    return json;
  }

  /** Model serializer with an optional domain restriction */
  private record DomainModel(Consumer<Consumer<JsonElement>> serializer, @Nullable String domain) {
    /** Converts this to JSON */
    public JsonObject toJson() {
      JsonObject[] result = new JsonObject[1];
      serializer.accept(element -> result[0] = element.getAsJsonObject());
      JsonObject json = result[0];
      if (json == null) {
        throw new IllegalStateException("Fallback model did not serialize");
      }
      if (domain != null) {
        json.addProperty("fallback_mod_id", domain);
      }
      return json;
    }
  }
}
