package slimeknights.mantle.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mojang.math.Transformation;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.AbstractUnbakedModel;
import net.neoforged.neoforge.client.model.ExtendedUnbakedGeometry;
import net.neoforged.neoforge.client.model.StandardModelParameters;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import org.joml.Matrix4fc;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.model.util.MantleItemLayerModel;
import slimeknights.mantle.client.model.util.ModelHelper;
import slimeknights.mantle.client.model.util.ModelTextureIteratable;
import slimeknights.mantle.client.model.util.SimpleBlockModel;
import slimeknights.mantle.util.JsonHelper;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

/**
 * Model which uses a key in item components to select which texture variant to load.
 * <p>
 * The model JSON (loader {@code mantle:item_key}) bakes to the default texture. To switch textures, the client item must use the item model type
 * {@code mantle:item_key} ({@link ItemUnbaked}) pointing at a model using this loader.
 */
public class ItemKeyModel extends AbstractUnbakedModel {
  /** Model loader ID, also used as the item model type */
  public static final Identifier ID = Mantle.getResource("item_key");
  /** Model loader instance */
  public static final UnbakedModelLoader<ItemKeyModel> LOADER = ItemKeyModel::deserialize;

  /** Key getter */
  private final ItemKey key;
  /** Key denoting which extra textures to fetch from the map */
  @Nullable
  private final Identifier extraTexturesKey;
  /** Geometry, bakes the default texture */
  private final UnbakedGeometry geometry = (ExtendedUnbakedGeometry) this::bakeDefault;

  public ItemKeyModel(StandardModelParameters parameters, ItemKey key, @Nullable Identifier extraTexturesKey) {
    super(parameters);
    this.key = key;
    this.extraTexturesKey = extraTexturesKey;
  }

  /** Deserializes this model from JSON */
  public static ItemKeyModel deserialize(JsonObject json, JsonDeserializationContext context) {
    ItemKey key = ItemKey.LOADER.getIfPresent(json, "item_key");
    Identifier extraTexturesKey = null;
    if (json.has("extra_textures_key")) {
      extraTexturesKey = JsonHelper.getResourceLocation(json, "extra_textures_key");
    }
    return new ItemKeyModel(StandardModelParameters.parse(json, context), key, extraTexturesKey);
  }

  @Override
  public UnbakedGeometry geometry() {
    return geometry;
  }

  @Nullable
  @Override
  public GuiLight guiLight() {
    GuiLight light = super.guiLight();
    return light == null ? GuiLight.FRONT : light;
  }

  /** Bakes quads for the given texture */
  private static QuadCollection bakeTexture(ModelBaker baker, Material texture, Transformation rotation, ModelDebugName name) {
    QuadCollection.Builder builder = new QuadCollection.Builder();
    Material.Baked material = baker.materials().get(texture, name);
    MantleItemLayerModel.getQuadsForSprite(-1, -1, material, MantleItemLayerModel.getTransparency(material), rotation, 0, null).forEach(builder::addUnculledFace);
    return builder.build();
  }

  /** Bakes the default texture */
  private QuadCollection bakeDefault(TextureSlots textures, ModelBaker baker, ModelState state, ModelDebugName name, ContextMap additionalProperties) {
    Material texture = textures.getMaterial("default");
    if (texture == null) {
      baker.materials().reportMissingReference("default", name);
      return QuadCollection.EMPTY;
    }
    return bakeTexture(baker, texture, SimpleBlockModel.applyRootTransform(state, additionalProperties).transformation(), name);
  }

  /** Gets all textures used by the given model */
  private Map<String,Material> getTextures(ResolvedModel model, TextureSlots slots) {
    Map<String,Material> textures = new HashMap<>();
    // must have a default
    Material defaultTexture = slots.getMaterial("default");
    if (defaultTexture != null) {
      textures.put("default", defaultTexture);
    }
    // fetch others from the model chain
    for (String name : ModelTextureIteratable.getSlotNames(model)) {
      if (!textures.containsKey(name)) {
        Material material = slots.getMaterial(name);
        if (material != null) {
          textures.put(name, material);
        }
      }
    }
    // fetch extra textures
    if (extraTexturesKey != null) {
      Map<String,Identifier> extraTextures = TextureMapManager.INSTANCE.getTextureMap(Minecraft.getInstance().getResourceManager(), extraTexturesKey);
      for (Entry<String,Identifier> extra : extraTextures.entrySet()) {
        String key = extra.getKey();
        if (!textures.containsKey(key)) {
          textures.put(key, new Material(extra.getValue()));
        }
      }
    }
    return textures;
  }


  /* Item model */

  /**
   * Item model type that selects the texture based on the {@link ItemKey}.
   * Used in client item JSON as {@code {"type": "mantle:item_key", "model": "..."}}.
   */
  public record ItemUnbaked(Identifier model) implements ItemModel.Unbaked {
    public static final MapCodec<ItemUnbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      Identifier.CODEC.fieldOf("model").forGetter(ItemUnbaked::model)
    ).apply(inst, ItemUnbaked::new));

    @Override
    public MapCodec<? extends ItemModel.Unbaked> type() {
      return MAP_CODEC;
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
      resolver.markDependency(model);
    }

    @Override
    public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
      ModelBaker baker = context.blockModelBaker();
      ResolvedModel resolved = baker.getModel(model);
      TextureSlots slots = resolved.getTopTextureSlots();
      ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(baker, resolved, slots);
      ItemKeyModel keyModel = ModelHelper.findWrapped(resolved, ItemKeyModel.class);
      if (keyModel == null) {
        Mantle.logger.warn("Model {} is used as an item key model, but has no '{}' loader in its parents", resolved.debugName(), ID);
        return new CuboidItemModelWrapper(List.of(), resolved.bakeTopGeometry(slots, baker, BlockModelRotation.IDENTITY), properties, transformation);
      }
      // setup transforms
      Transformation rotation = SimpleBlockModel.applyRootTransform(BlockModelRotation.IDENTITY, resolved.getTopAdditionalProperties()).transformation();
      // build variants map
      Map<String,Material> textures = keyModel.getTextures(resolved, slots);
      Map<String,ItemModel> variants = new HashMap<>(textures.size());
      ItemModel defaultModel = null;
      for (Entry<String,Material> entry : textures.entrySet()) {
        Material.Baked material = baker.materials().get(entry.getValue(), resolved);
        QuadCollection quads = bakeTexture(baker, entry.getValue(), rotation, resolved);
        ItemModel variant = new CuboidItemModelWrapper(List.of(), quads, new ModelRenderProperties(properties.usesBlockLight(), material, properties.transforms()), transformation);
        if (entry.getKey().equals("default")) {
          defaultModel = variant;
        } else {
          variants.put(entry.getKey(), variant);
        }
      }
      if (defaultModel == null) {
        defaultModel = context.missingItemModel(transformation);
      }
      return new Baked(keyModel.key, Map.copyOf(textures), Map.copyOf(variants), defaultModel);
    }
  }

  /** Baked item model for a tool slot item model */
  @RequiredArgsConstructor
  public static class Baked implements ItemModel {
    private final ItemKey key;
    private final Map<String,Material> textures;
    private final Map<String,ItemModel> variants;
    private final ItemModel defaultModel;

    @Override
    public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext displayContext, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
      ItemModel model = defaultModel;
      String key = this.key.getKey(stack);
      if (!key.isEmpty()) {
        model = variants.getOrDefault(key, defaultModel);
      }
      model.update(output, stack, resolver, displayContext, level, owner, seed);
    }

    /** Gets the given texture from the model */
    @SuppressWarnings("unused")  // API usage
    public Material getTexture(String name) {
      Material texture = textures.get(name);
      return texture != null ? texture : textures.get("default");
    }
  }
}
