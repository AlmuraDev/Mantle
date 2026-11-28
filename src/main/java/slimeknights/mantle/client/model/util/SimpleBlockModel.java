package slimeknights.mantle.client.model.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.UnbakedCuboidGeometry;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.neoforged.neoforge.client.model.AbstractUnbakedModel;
import net.neoforged.neoforge.client.model.ExtendedUnbakedGeometry;
import net.neoforged.neoforge.client.model.NeoForgeModelProperties;
import net.neoforged.neoforge.client.model.StandardModelParameters;
import net.neoforged.neoforge.client.model.UnbakedElementsHelper;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Unbaked model supporting the standard model properties and elements, which can be extended to customize how elements are baked.
 * If the model has no elements, it will use the elements of the closest parent defining elements.
 */
@SuppressWarnings("WeakerAccess")
public class SimpleBlockModel extends AbstractUnbakedModel {
  /** Model loader for vanilla block model, mainly intended for use in fallback registration */
  public static final UnbakedModelLoader<SimpleBlockModel> LOADER = SimpleBlockModel::deserialize;

  /** Model parts for baked model, if empty uses parent parts */
  private final List<CuboidModelElement> parts;
  /** Geometry instance for this model */
  private final UnbakedGeometry geometry = (ExtendedUnbakedGeometry) this::bakeGeometry;

  /**
   * Creates a new simple block model
   * @param parameters  Standard model parameters such as parent and textures
   * @param parts       List of parts in the model
   */
  public SimpleBlockModel(StandardModelParameters parameters, List<CuboidModelElement> parts) {
    super(parameters);
    this.parts = parts;
  }

  public SimpleBlockModel(SimpleBlockModel base) {
    this(base.parameters, base.parts);
  }


  /* Properties */

  /** Gets the standard model parameters for this model */
  public StandardModelParameters getParameters() {
    return parameters;
  }

  /** Gets the parent location of this model */
  @Nullable
  public Identifier getParentLocation() {
    return parameters.parent();
  }

  /** Gets the textures defined directly in this model */
  public TextureSlots.Data getTextures() {
    return parameters.textures();
  }

  /** Gets the elements defined directly in this model, may be empty if elements come from the parent */
  public List<CuboidModelElement> getParts() {
    return parts;
  }

  @Override
  public UnbakedGeometry geometry() {
    return geometry;
  }

  /**
   * Gets the elements in this simple block model, fetching them from the parent if this model has no elements.
   * @param baker  Model baker for fetching the parent
   * @return  Elements in the model, or null if the parent geometry is not made of elements.
   */
  @Nullable
  public List<CuboidModelElement> getElements(ModelBaker baker) {
    Identifier parent = parameters.parent();
    if (!parts.isEmpty() || parent == null) {
      return parts;
    }
    return findElements(baker.getModel(parent));
  }

  /**
   * Finds the elements in the given model
   * @param model  Model to search
   * @return  Elements in the model, or null if the model geometry is not made of elements.
   */
  @Nullable
  public static List<CuboidModelElement> findElements(@Nullable ResolvedModel model) {
    while (model != null) {
      UnbakedModel wrapped = model.wrapped();
      if (wrapped instanceof SimpleBlockModel simple) {
        if (!simple.parts.isEmpty()) {
          return simple.parts;
        }
      } else {
        UnbakedGeometry geometry = wrapped.geometry();
        if (geometry instanceof UnbakedCuboidGeometry cuboid) {
          return cuboid.elements();
        }
        // unknown geometry type, cannot fetch elements
        if (geometry != null) {
          return null;
        }
      }
      model = model.parent();
    }
    return List.of();
  }


  /* Baking */

  /** Applies the root transform from the additional properties to the model state */
  public static ModelState applyRootTransform(ModelState state, ContextMap additionalProperties) {
    Transformation transform = additionalProperties.getOrDefault(NeoForgeModelProperties.TRANSFORM, Transformation.IDENTITY);
    return applyTransform(state, transform);
  }

  /** Applies the given root transform to the model state */
  public static ModelState applyTransform(ModelState state, Transformation transformation) {
    if (transformation.isIdentity()) {
      return state;
    }
    return UnbakedElementsHelper.composeRootTransformIntoModelState(state, transformation);
  }

  /** Bakes the geometry for this model */
  protected QuadCollection bakeGeometry(TextureSlots textures, ModelBaker baker, ModelState state, ModelDebugName name, ContextMap additionalProperties) {
    List<CuboidModelElement> elements = getElements(baker);
    if (elements == null) {
      // parent is not made of elements, so just let it handle baking
      Identifier parent = parameters.parent();
      if (parent == null) {
        return QuadCollection.EMPTY;
      }
      return baker.getModel(parent).getTopGeometry().bake(textures, baker, state, name, additionalProperties);
    }
    return bakeWithElements(elements, textures, baker, applyRootTransform(state, additionalProperties), name);
  }

  /**
   * Bakes the given list of elements using this model's settings. Overridden by {@link ColoredBlockModel} to apply colors.
   * Used by dynamic models to swap the element list.
   * @param elements  Elements to bake
   * @param textures  Texture slots
   * @param baker     Model baker
   * @param state     Model state, root transform should already be applied
   * @param name      Name for error logging
   * @return  Baked quads
   */
  public QuadCollection bakeWithElements(List<CuboidModelElement> elements, TextureSlots textures, ModelBaker baker, ModelState state, ModelDebugName name) {
    return bakeModel(elements, textures, baker, state, name);
  }

  /**
   * Bakes a single part of the model into the builder
   * @param builder   Quad builder
   * @param baker     Model baker
   * @param part      Part to bake
   * @param textures  Texture slots
   * @param state     Model transforms
   * @param name      Name for error logging
   */
  public static void bakePart(QuadCollection.Builder builder, ModelBaker baker, CuboidModelElement part, TextureSlots textures, ModelState state, ModelDebugName name) {
    UnbakedElementsHelper.bakeElements(baker, builder, List.of(part), texture -> baker.materials().resolveSlot(textures, texture, name), state);
  }

  /**
   * Bakes a list of block part elements into a model
   * @param elements  Model elements
   * @param textures  Texture slots
   * @param baker     Model baker
   * @param state     Model state, root transform should already be applied
   * @param name      Name for error logging
   * @return  Baked quads
   */
  public static QuadCollection bakeModel(List<CuboidModelElement> elements, TextureSlots textures, ModelBaker baker, ModelState state, ModelDebugName name) {
    return UnbakedCuboidGeometry.bake(elements, textures, baker, state, name);
  }

  /** Copies the given face with a new texture */
  public static CuboidFace withTexture(CuboidFace face, String texture) {
    return new CuboidFace(face.cullForDirection(), face.tintIndex(), texture, face.uvs(), face.rotation(), face.faceData(), new org.apache.commons.lang3.mutable.MutableObject<>());
  }


  /* Deserializing */

  /**
   * Deserializes a SimpleBlockModel from JSON
   * @param json     Json element containing the model
   * @param context  Json Context
   * @return  Serialized JSON
   */
  public static SimpleBlockModel deserialize(JsonObject json, JsonDeserializationContext context) {
    StandardModelParameters parameters = StandardModelParameters.parse(json, context);
    // elements, empty list if missing
    List<CuboidModelElement> parts;
    if (json.has("elements")) {
      parts = getModelElements(context, json.get("elements"), "elements");
    } else {
      parts = List.of();
    }
    return new SimpleBlockModel(parameters, parts);
  }

  /**
   * Gets a list of models from a JSON array
   * @param context  Json Context
   * @param element  Json array
   * @return  Model list
   */
  public static List<CuboidModelElement> getModelElements(JsonDeserializationContext context, JsonElement element, String name) {
    // if just one element, array is optional
    if (element.isJsonObject()) {
      // cast ensures we call List.of(CuboidModelElement) instead of List.of(CuboidModelElement[]) as the type is vague
      return List.of((CuboidModelElement)context.deserialize(element.getAsJsonObject(), CuboidModelElement.class));
    }
    // if an array, get array of elements
    if (element.isJsonArray()) {
      JsonArray array = element.getAsJsonArray();
      List<CuboidModelElement> builder = new ArrayList<>(array.size());
      for (JsonElement json : array) {
        builder.add(context.deserialize(json, CuboidModelElement.class));
      }
      return List.copyOf(builder);
    }

    throw new JsonSyntaxException("Missing " + name + ", expected to find a JsonArray or JsonObject");
  }
}
