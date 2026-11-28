package slimeknights.mantle.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import org.joml.Matrix4fc;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.model.util.ColoredBlockModel;
import slimeknights.mantle.client.model.util.ModelHelper;
import slimeknights.mantle.client.model.util.ModelTextureIteratable;
import slimeknights.mantle.client.model.util.SimpleBlockModel;
import slimeknights.mantle.util.RetexturedHelper;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Model that dynamically retextures a list of textures based on data from {@link RetexturedHelper}.
 * <p>
 * The model JSON (loader {@code mantle:retextured}) bakes to the un-retextured model. To retexture dynamically, the block state must use
 * the block state model type {@code mantle:retextured} ({@link BlockStateUnbaked}) and the client item must use the item model type
 * {@code mantle:retextured} ({@link ItemUnbaked}), both pointing at a model using this loader (directly or through a parent).
 */
@SuppressWarnings("WeakerAccess")
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public class RetexturedModel implements UnbakedModel {
  /** Model loader ID, also used for the block state model and item model types */
  public static final Identifier ID = Mantle.getResource("retextured");
  /** Loader instance */
  public static final UnbakedModelLoader<RetexturedModel> LOADER = RetexturedModel::deserialize;

  /** Model handling the actual geometry */
  @Getter
  private final SimpleBlockModel model;
  /** Names of textures that are retextured */
  @Getter
  private final Set<String> retextured;


  /* Unbaked model, delegates to the nested model */

  @Nullable
  @Override
  public Boolean ambientOcclusion() {
    return model.ambientOcclusion();
  }

  @Nullable
  @Override
  public GuiLight guiLight() {
    return model.guiLight();
  }

  @Nullable
  @Override
  public ItemTransforms transforms() {
    return model.transforms();
  }

  @Override
  public TextureSlots.Data textureSlots() {
    return model.textureSlots();
  }

  @Nullable
  @Override
  public UnbakedGeometry geometry() {
    return model.geometry();
  }

  @Nullable
  @Override
  public Identifier parent() {
    return model.parent();
  }

  @Override
  public void fillAdditionalProperties(ContextMap.Builder propertiesBuilder) {
    model.fillAdditionalProperties(propertiesBuilder);
  }

  @Override
  public void resolveDependencies(Resolver resolver) {
    model.resolveDependencies(resolver);
  }

  /**
   * Gets a list of all names to retexture based on the block model texture references
   * @param model        Model to check
   * @param originalSet  Original list of names to retexture
   * @return  Set of textures including textures referencing the original set
   */
  public static Set<String> getAllRetextured(ResolvedModel model, Set<String> originalSet) {
    return Set.copyOf(ModelTextureIteratable.findReferences(model, originalSet));
  }

  /** Deserializes a retextured model from JSON */
  public static RetexturedModel deserialize(JsonObject json, JsonDeserializationContext context) {
    // get base model
    ColoredBlockModel model = ColoredBlockModel.deserialize(json, context);
    // get list of textures to retexture
    Set<String> retextured = getRetexturedNames(json);
    // return retextured model
    return new RetexturedModel(model, retextured);
  }

  /**
   * Gets the list of retextured textures from the model
   * @param json  Model json
   * @return  Set of textures
   */
  public static Set<String> getRetexturedNames(JsonObject json) {
    if (json.has("retextured")) {
      // if an array, set from each texture in array
      JsonElement retextured = json.get("retextured");
      if (retextured.isJsonArray()) {
        JsonArray array = retextured.getAsJsonArray();
        if (array.isEmpty()) {
          throw new JsonSyntaxException("Must have at least one texture in retextured");
        }
        List<String> builder = new ArrayList<>(array.size());
        for (int i = 0; i < array.size(); i++) {
          builder.add(GsonHelper.convertToString(array.get(i), "retextured[" + i + "]"));
        }
        return Set.copyOf(builder);
      }
      // if string, single texture
      if (retextured.isJsonPrimitive()) {
        return Set.of(retextured.getAsString());
      }
    }
    // if neither or missing, error
    throw new JsonSyntaxException("Missing retextured, expected to find a String or a JsonArray");
  }


  /* Retexturing */

  /** Logic to bake a retextured variant of a resolved model */
  public static class Retexturer {
    private final ModelBaker baker;
    private final ResolvedModel model;
    private final ModelState state;
    /** Names of textures to override */
    private final Set<String> retextured;
    /** If true, the particle texture is retextured */
    @Getter
    private final boolean particleRetextured;

    public Retexturer(ModelBaker baker, ResolvedModel model, ModelState state, Set<String> retextured) {
      this.baker = baker;
      this.model = model;
      this.state = state;
      this.retextured = retextured;
      this.particleRetextured = getAllRetextured(model, retextured).contains("particle");
    }

    /**
     * Creates a retexturer for the given model
     * @param baker  Model baker, kept for baking retextured variants later
     * @param model  Model to retexture, must contain a {@link RetexturedModel} in its chain
     * @param state  Model state for baking
     * @return  Retexturer, or null if the model is not retextured
     */
    @Nullable
    public static Retexturer create(ModelBaker baker, ResolvedModel model, ModelState state) {
      RetexturedModel retextured = ModelHelper.findWrapped(model, RetexturedModel.class);
      if (retextured == null) {
        Mantle.logger.warn("Model {} is used as a retextured model, but has no '{}' loader in its parents", model.debugName(), ID);
        return null;
      }
      return new Retexturer(baker, model, state, retextured.getRetextured());
    }

    /** Gets the texture slots with the given texture applied */
    public TextureSlots getTextures(Identifier texture) {
      Material material = new Material(texture);
      Map<String,Material> overrides = new HashMap<>();
      for (String name : retextured) {
        overrides.put(name, material);
      }
      return ModelTextureIteratable.resolveWithOverrides(model, overrides, model);
    }

    /** Bakes the quads using the given textures */
    public QuadCollection bake(TextureSlots textures) {
      return model.getTopGeometry().bake(textures, baker, state, model, model.getTopAdditionalProperties());
    }

    /** Gets the particle material from the given textures */
    public Material.Baked getParticle(TextureSlots textures) {
      return baker.materials().resolveSlot(textures, "particle", model);
    }

    /** Bakes a block model part using the given texture */
    public BlockStateModelPart bakePart(Identifier texture) {
      TextureSlots textures = getTextures(texture);
      return new SimpleModelWrapper(bake(textures), model.getTopAmbientOcclusion(), getParticle(textures));
    }
  }


  /* Block state model */

  /**
   * Block state model type that retextures the given model variant based on the block entity model data.
   * Used in block state JSON as {@code {"type": "mantle:retextured", "model": "...", "x": 0, "y": 0}}.
   */
  public record BlockStateUnbaked(Variant variant) implements CustomUnbakedBlockStateModel {
    public static final MapCodec<BlockStateUnbaked> MAP_CODEC = Variant.MAP_CODEC.xmap(BlockStateUnbaked::new, BlockStateUnbaked::variant);

    public BlockStateUnbaked(Identifier model) {
      this(new Variant(model));
    }

    @Override
    public BlockStateModel bake(ModelBaker baker) {
      ResolvedModel model = baker.getModel(variant.modelLocation());
      ModelState state = variant.modelState().asModelState();
      BlockStateModelPart part = SimpleModelWrapper.bake(baker, model, state);
      Retexturer retexturer = Retexturer.create(baker, model, state);
      if (retexturer == null) {
        return new SingleVariant(part);
      }
      return new BakedBlock(part, retexturer);
    }

    @Override
    public void resolveDependencies(Resolver resolver) {
      variant.resolveDependencies(resolver);
    }

    @Override
    public MapCodec<? extends CustomUnbakedBlockStateModel> codec() {
      return MAP_CODEC;
    }
  }

  /** Baked block state model, used to swap out quads based on the texture */
  public static class BakedBlock implements DynamicBlockStateModel {
    /** Cache of texture name to baked model */
    private final Map<Identifier,BlockStateModelPart> cache = new ConcurrentHashMap<>();
    /** Model to use when no texture is set */
    private final BlockStateModelPart original;
    /** Logic to retexture */
    private final Retexturer retexturer;

    public BakedBlock(BlockStateModelPart original, Retexturer retexturer) {
      this.original = original;
      this.retexturer = retexturer;
    }

    /**
     * Gets a cached retextured model, computing it if missing from the cache
     * @param block  Block determining the texture
     * @return  Retextured model
     */
    private BlockStateModelPart getCachedModel(Block block) {
      return cache.computeIfAbsent(ModelHelper.getParticleTexture(block), retexturer::bakePart);
    }

    /** Gets the texture block at the given position */
    @Nullable
    private static Block getBlock(BlockAndTintGetter level, BlockPos pos) {
      return level.getModelData(pos).get(RetexturedHelper.BLOCK_PROPERTY);
    }

    /** Gets the model part for the given position */
    private BlockStateModelPart getPart(BlockAndTintGetter level, BlockPos pos) {
      Block block = getBlock(level, pos);
      if (block == null || block == Blocks.AIR) {
        return original;
      }
      return getCachedModel(block);
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
      parts.add(getPart(level, pos));
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
      return new GeometryKey(this, getPart(level, pos));
    }

    /** Key for geometry caching */
    private record GeometryKey(BakedBlock model, BlockStateModelPart part) {}

    @SuppressWarnings("deprecation")
    @Override
    public Material.Baked particleMaterial() {
      return original.particleMaterial();
    }

    @Override
    public Material.Baked particleMaterial(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      // if particle is retextured, fetch particle from the cached model
      if (retexturer.isParticleRetextured()) {
        return getPart(level, pos).particleMaterial();
      }
      return original.particleMaterial();
    }

    @SuppressWarnings("deprecation")
    @Override
    public int materialFlags() {
      return original.materialFlags();
    }

    @Override
    public int materialFlags(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      return getPart(level, pos).materialFlags();
    }
  }


  /* Item model */

  /**
   * Item model type that retextures the given model based on the texture stored on the stack.
   * Used in client item JSON as {@code {"type": "mantle:retextured", "model": "..."}}.
   */
  public record ItemUnbaked(Identifier model, List<ItemTintSource> tints) implements ItemModel.Unbaked {
    public static final MapCodec<ItemUnbaked> MAP_CODEC = RecordCodecBuilder.mapCodec(inst -> inst.group(
      Identifier.CODEC.fieldOf("model").forGetter(ItemUnbaked::model),
      ItemTintSources.CODEC.listOf().optionalFieldOf("tints", List.of()).forGetter(ItemUnbaked::tints)
    ).apply(inst, ItemUnbaked::new));

    public ItemUnbaked(Identifier model) {
      this(model, List.of());
    }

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
      TextureSlots textures = resolved.getTopTextureSlots();
      QuadCollection quads = resolved.bakeTopGeometry(textures, baker, BlockModelRotation.IDENTITY);
      ModelRenderProperties properties = ModelRenderProperties.fromResolvedModel(baker, resolved, textures);
      ItemModel original = new CuboidItemModelWrapper(tints, quads, properties, transformation);
      Retexturer retexturer = Retexturer.create(baker, resolved, BlockModelRotation.IDENTITY);
      if (retexturer == null) {
        return original;
      }
      return new BakedItem(original, retexturer, tints, properties, transformation);
    }
  }

  /** Baked item model swapping the texture based on the stack */
  @RequiredArgsConstructor
  public static class BakedItem implements ItemModel {
    /** Cache of texture name to baked model */
    private final Map<Identifier,ItemModel> cache = new ConcurrentHashMap<>();
    private final ItemModel original;
    private final Retexturer retexturer;
    private final List<ItemTintSource> tints;
    private final ModelRenderProperties properties;
    private final Matrix4fc transformation;

    /** Bakes the item model for the given texture */
    private ItemModel bakeItem(Identifier texture) {
      TextureSlots textures = retexturer.getTextures(texture);
      ModelRenderProperties properties = this.properties;
      if (retexturer.isParticleRetextured()) {
        properties = new ModelRenderProperties(properties.usesBlockLight(), retexturer.getParticle(textures), properties.transforms());
      }
      return new CuboidItemModelWrapper(tints, retexturer.bake(textures), properties, transformation);
    }

    /** Gets the model for the given block */
    public ItemModel getModel(Block block) {
      return cache.computeIfAbsent(ModelHelper.getParticleTexture(block), this::bakeItem);
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext displayContext, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
      if (!stack.isEmpty()) {
        // get the block first, ensuring its valid
        Block block = RetexturedHelper.getTexture(stack);
        if (block != Blocks.AIR) {
          getModel(block).update(output, stack, resolver, displayContext, level, owner, seed);
          return;
        }
      }
      original.update(output, stack, resolver, displayContext, level, owner, seed);
    }
  }
}
