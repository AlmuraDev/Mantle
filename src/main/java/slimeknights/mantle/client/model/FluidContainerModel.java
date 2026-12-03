/*
 * Minecraft Forge
 * Copyright (c) 2016-2021.
 *
 * This library is free software; you can redistribute it and/or
 * modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation version 2.1
 * of the License.
 *
 * This library is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this library; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston, MA  02110-1301  USA
 */

package slimeknights.mantle.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import com.mojang.math.Transformation;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenCustomHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.item.CuboidItemModelWrapper;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ModelRenderProperties;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.MaterialBaker;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.client.NeoForgeRenderTypes;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.client.model.ComposedModelState;
import net.neoforged.neoforge.client.model.ExtendedUnbakedGeometry;
import net.neoforged.neoforge.client.model.ExtraFaceData;
import net.neoforged.neoforge.client.model.NeoForgeModelProperties;
import net.neoforged.neoforge.client.model.StandardModelParameters;
import net.neoforged.neoforge.client.model.UnbakedElementsHelper;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidStackLinkedSet;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.client.model.util.MantleItemLayerModel;
import slimeknights.mantle.client.model.util.ModelHelper;
import slimeknights.mantle.client.model.util.SimpleBlockModel;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.util.ItemLayerPixels;
import slimeknights.mantle.util.JsonHelper;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Rework of {@link net.neoforged.neoforge.client.model.item.DynamicFluidContainerModel} with two additional features: baked tints and fluid stack sensitive models.
 * Does not handle covers as I have never seen a need for them, and it means less code duplication.
 * <p>
 * The model JSON (loader {@code mantle:fluid_container}) bakes just the base texture. To display the fluid, the client item must use the item model type
 * {@code mantle:fluid_container} ({@link ItemUnbaked}) pointing at a model using this loader.
 */
public record FluidContainerModel(StandardModelParameters parameters, FluidStack fluid, boolean flipGas, @Nullable Identifier textureOverrides) implements UnbakedModel {
  public static final Identifier ID = Mantle.getResource("fluid_container");
  public static final UnbakedModelLoader<FluidContainerModel> LOADER = FluidContainerModel::deserialize;

  /** Clone of same named field from {@link net.neoforged.neoforge.client.model.item.DynamicFluidContainerModel} */
  public static final Transformation FLUID_TRANSFORM = new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1, 1, 1.002f), new Quaternionf());

  /** Deserializes this model from JSON */
  public static FluidContainerModel deserialize(JsonObject json, JsonDeserializationContext context) {
    FluidStack fluidStack = FluidStack.EMPTY;
    Identifier textureOverrides = null;
    // parse the fluid with an optional tag
    if (json.has("fluid")) {
      JsonElement fluidElement = json.get("fluid");
      Fluid fluid;
      DataComponentPatch components = DataComponentPatch.EMPTY;
      if (fluidElement.isJsonObject()) {
        JsonObject fluidObject = fluidElement.getAsJsonObject();
        boolean fluidValid = true;
        if (GsonHelper.getAsBoolean(fluidObject, "optional")) {
          try {
            fluid = Loadables.FLUID.getIfPresent(fluidObject, "name");
          } catch (JsonSyntaxException e) {
            Mantle.logger.debug("Caught error parsing optional fluid in mantle:fluid_container model, replacing with lava: {}", e.getMessage());
            fluid = Fluids.LAVA;
            fluidValid = false;
          }
        } else {
          fluid = Loadables.FLUID.getIfPresent(fluidObject, "name");
        }
        // skip parsing components if we did not find a valid fluid
        if (fluidValid) {
          components = Loadables.DATA_COMPONENTS.getOrDefault(fluidObject, "components", DataComponentPatch.EMPTY);
        }
      } else {
        fluid = Loadables.FLUID.convert(fluidElement, "fluid");
      }
      // models load before components are bound, so use a direct holder: fluids have no default components, only the patch matters
      fluidStack = fluid == Fluids.EMPTY ? FluidStack.EMPTY : new FluidStack(Holder.direct(fluid), FluidType.BUCKET_VOLUME, components);
    } else {
      textureOverrides = JsonHelper.getResourceLocation(json, "texture_overrides", null);
    }
    boolean flipGas = GsonHelper.getAsBoolean(json, "flip_gas", true);
    return new FluidContainerModel(StandardModelParameters.parse(json, context), fluidStack, flipGas, textureOverrides);
  }


  /* Unbaked model */

  @Nullable
  @Override
  public Boolean ambientOcclusion() {
    return parameters.ambientOcclusion();
  }

  @Nullable
  @Override
  public GuiLight guiLight() {
    // We need to disable block lighting for this to render properly
    GuiLight light = parameters.guiLight();
    return light == null ? GuiLight.FRONT : light;
  }

  @Nullable
  @Override
  public ItemTransforms transforms() {
    return parameters.itemTransforms();
  }

  @Override
  public TextureSlots.Data textureSlots() {
    return parameters.textures();
  }

  @Nullable
  @Override
  public Identifier parent() {
    return parameters.parent();
  }

  @Override
  public void fillAdditionalProperties(ContextMap.Builder propertiesBuilder) {
    NeoForgeModelProperties.fillRootTransformProperty(propertiesBuilder, parameters.rootTransform());
    NeoForgeModelProperties.fillPartVisibilityProperty(propertiesBuilder, parameters.partVisibility());
  }

  @Override
  public UnbakedGeometry geometry() {
    // static geometry just contains the base, as fluid models are not available while baking
    return (ExtendedUnbakedGeometry) (textures, baker, state, name, properties) -> {
      Material base = textures.getMaterial("base");
      if (base == null) {
        return QuadCollection.EMPTY;
      }
      Material.Baked material = baker.materials().get(base, name);
      QuadCollection.Builder builder = new QuadCollection.Builder();
      MantleItemLayerModel.getQuadsForSprite(-1, -1, material, MantleItemLayerModel.getTransparency(material), SimpleBlockModel.applyRootTransform(state, properties).transformation(), 0, null).forEach(builder::addUnculledFace);
      return builder.build();
    };
  }


  /* Baking */

  /** Render types for a fluid layer */
  private record ItemRenderTypes(RenderType item, RenderType itemGlint, RenderType itemGlintSpecial) {}
  private static final ItemRenderTypes RENDER_TYPES_CUTOUT_BLOCK = new ItemRenderTypes(Sheets.cutoutBlockItemSheet(), Sheets.cutoutBlockItemGlintSheet(), Sheets.cutoutBlockItemGlintSpecialSheet());
  private static final ItemRenderTypes RENDER_TYPES_CUTOUT_ITEM = new ItemRenderTypes(Sheets.cutoutItemSheet(), Sheets.cutoutItemGlintSheet(), Sheets.cutoutItemGlintSpecialSheet());
  private static final ItemRenderTypes RENDER_TYPES_CUTOUT_UNLIT_BLOCK = new ItemRenderTypes(
    NeoForgeRenderTypes.getItemCutoutUnlit(TextureAtlas.LOCATION_BLOCKS),
    NeoForgeRenderTypes.getItemGlintCutoutUnlit(TextureAtlas.LOCATION_BLOCKS),
    NeoForgeRenderTypes.getItemGlintSpecialCutoutUnlit(TextureAtlas.LOCATION_BLOCKS));
  private static final ItemRenderTypes RENDER_TYPES_CUTOUT_UNLIT_ITEM = new ItemRenderTypes(
    NeoForgeRenderTypes.getItemCutoutUnlit(TextureAtlas.LOCATION_ITEMS),
    NeoForgeRenderTypes.getItemGlintCutoutUnlit(TextureAtlas.LOCATION_ITEMS),
    NeoForgeRenderTypes.getItemGlintSpecialCutoutUnlit(TextureAtlas.LOCATION_ITEMS));

  /**
   * Gets the render types for the fluid layer. Same as the Neo fluid container, fluids are forced into cutout to avoid blending issues
   * between block atlas sprites and item atlas sprites.
   */
  private static ItemRenderTypes getFluidRenderTypes(Material.Baked material, boolean emissive) {
    if (material.sprite().atlasLocation().equals(TextureAtlas.LOCATION_BLOCKS)) {
      return emissive ? RENDER_TYPES_CUTOUT_UNLIT_BLOCK : RENDER_TYPES_CUTOUT_BLOCK;
    }
    return emissive ? RENDER_TYPES_CUTOUT_UNLIT_ITEM : RENDER_TYPES_CUTOUT_ITEM;
  }

  /** Gets the given material, or null if the texture is not present in the model */
  @Nullable
  private static Material.Baked getMaterial(TextureSlots textures, MaterialBaker materials, String key, ModelDebugName name) {
    Material material = textures.getMaterial(key);
    if (material != null) {
      return materials.get(material, name);
    }
    return null;
  }

  /** Gets the tint color for the given fluid */
  private static int getTintColor(FluidModel model, FluidStack fluid) {
    FluidTintSource tint = model.fluidTintSource();
    return tint == null ? -1 : tint.colorAsStack(fluid);
  }

  /**
   * Bakes the model with the given fluid
   * @param baker           Model baker
   * @param textures        Texture slots from the model
   * @param name            Model name for errors
   * @param rootState       Model state with the root transform applied
   * @param transforms      Item transforms for the model
   * @param transformation  Item model transformation
   * @param fluid           Fluid to display
   * @param flipGas         If true, gases flip the model
   * @param overrideSprite  Sprite to use in place of the fluid mask
   * @return  Baked item model
   */
  private static ItemModel bakeInternal(ModelBaker baker, TextureSlots textures, ModelDebugName name, ModelState rootState, ItemTransforms transforms, Matrix4fc transformation, FluidStack fluid, boolean flipGas, @Nullable Material.Baked overrideSprite) {
    MaterialBaker materials = baker.materials();
    // get basic sprites
    Material.Baked baseSprite = getMaterial(textures, materials, "base", name);
    FluidModel fluidModel = null;
    Material.Baked fluidSprite = null;
    if (!fluid.isEmpty()) {
      fluidModel = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluid.getFluid().defaultFluidState());
      if (overrideSprite == null) {
        fluidSprite = fluidModel.stillMaterial();
      }
    }

    // determine particle
    Material.Baked particleSprite = getMaterial(textures, materials, "particle", name);
    if (particleSprite == null) particleSprite = fluidSprite;
    if (particleSprite == null) particleSprite = baseSprite;
    if (particleSprite == null) {
      Mantle.logger.error("No valid particle sprite for fluid container model, you should supply either 'base' or 'particle'");
      particleSprite = materials.reportMissingReference("particle", name);
    }

    // if its a gas and we flipping, flip it
    ModelState modelState = rootState;
    if (flipGas && !fluid.isEmpty() && fluid.getFluid().getFluidType().isLighterThanAir()) {
      modelState = new ComposedModelState(modelState, new Transformation(null, new Quaternionf(0, 0, 1, 0), null, null));
    }

    // add in fluid
    ItemLayerPixels pixels = null;
    List<BakedQuad> fluidQuads = List.of();
    if (fluidModel != null && (overrideSprite != null || fluidSprite != null)) {
      // get light and color
      int light = fluid.getFluid().getFluidType().getLightLevel(fluid);
      // if given, use override
      if (overrideSprite != null) {
        // want to prevent z-fighting so using the mantle quad builder
        pixels = new ItemLayerPixels();
        fluidQuads = MantleItemLayerModel.getQuadsForSprite(-1, -1, overrideSprite, MantleItemLayerModel.getTransparency(overrideSprite), modelState.transformation(), light, pixels);
      } else {
        Material.Baked mask = getMaterial(textures, materials, "fluid", name);
        if (mask != null) {
          boolean emissive = light > 0;
          ItemRenderTypes renderTypes = getFluidRenderTypes(fluidSprite, emissive);
          ModelBaker.Interner interner = baker.interner();
          BakedQuad.MaterialInfo fluidInfo = interner.materialInfo(new BakedQuad.MaterialInfo(
            fluidSprite.sprite(), ChunkSectionLayer.SOLID, renderTypes.item, renderTypes.itemGlint, renderTypes.itemGlintSpecial, -1, null, light, !emissive));
          ExtraFaceData faceData = new ExtraFaceData(getTintColor(fluidModel, fluid), light, !emissive);
          fluidQuads = UnbakedElementsHelper.bakeItemMaskQuads(baker, mask, fluidInfo, new ComposedModelState(modelState, FLUID_TRANSFORM), faceData).getAll();
        }
      }
    }

    // add in the base - done second as we need the pixel information from the override sprite
    QuadCollection.Builder builder = new QuadCollection.Builder();
    if (baseSprite != null) {
      MantleItemLayerModel.getQuadsForSprite(-1, -1, baseSprite, MantleItemLayerModel.getTransparency(baseSprite), modelState.transformation(), 0, pixels).forEach(builder::addUnculledFace);
    }

    // want fluid quads added after base quads, but need to process base quads late for handling pixels
    fluidQuads.forEach(builder::addUnculledFace);
    return new CuboidItemModelWrapper(List.of(), builder.build(), new ModelRenderProperties(false, particleSprite, transforms), transformation);
  }


  /* Item model */

  /**
   * Item model type that displays the fluid in the stack.
   * Used in client item JSON as {@code {"type": "mantle:fluid_container", "model": "..."}}.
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
      FluidContainerModel container = ModelHelper.findWrapped(resolved, FluidContainerModel.class);
      if (container == null) {
        Mantle.logger.warn("Model {} is used as a fluid container model, but has no '{}' loader in its parents", resolved.debugName(), ID);
        return context.missingItemModel(transformation);
      }
      TextureSlots textures = resolved.getTopTextureSlots();
      ModelState rootState = SimpleBlockModel.applyRootTransform(BlockModelRotation.IDENTITY, resolved.getTopAdditionalProperties());
      ItemTransforms transforms = resolved.getTopTransforms();

      // only do contained fluid if we did not set the fluid in the model properties
      Map<Fluid,Material.Baked> fluidOverrides = Map.of();
      if (container.fluid.isEmpty() && container.textureOverrides != null) {
        Map<String,Identifier> overrideTextures = TextureMapManager.INSTANCE.getTextureMap(Minecraft.getInstance().getResourceManager(), container.textureOverrides);
        Map<Fluid,Material.Baked> builder = new HashMap<>();
        for (Map.Entry<String,Identifier> entry : overrideTextures.entrySet()) {
          String key = entry.getKey();
          Identifier texture = entry.getValue();
          try {
            Fluid fluid = Loadables.FLUID.parseString(key, container.textureOverrides.toString());
            // only fetching the sprite over a full build as the fluid might have stack sensitive properties - e.g. potion tint
            builder.put(fluid, baker.materials().get(new Material(texture), resolved));
          } catch (JsonParseException e) {
            Mantle.logger.error("Failed to parse fluid container texture override {} as {} is not a fluid", overrideTextures, key, e);
          }
        }
        fluidOverrides = Map.copyOf(builder);
      }
      return new Baked(baker, textures, resolved, rootState, transforms, transformation, container.fluid, container.flipGas, fluidOverrides);
    }
  }

  /** Handles swapping the model based on the contained fluid */
  public static final class Baked implements ItemModel {
    // contains all the baked models since they'll never change
    private final Map<FluidStack,ItemModel> cache = new Object2ObjectOpenCustomHashMap<>(FluidStackLinkedSet.TYPE_AND_COMPONENTS);

    private final ModelBaker baker;
    private final TextureSlots textures;
    private final ModelDebugName name;
    private final ModelState rootState;
    private final ItemTransforms transforms;
    private final Matrix4fc transformation;
    /** Fluid set in the model, if empty uses the stack fluid */
    private final FluidStack fluid;
    /** If true, dynamically baked models will be flipped vertically if a gas */
    private final boolean flipGas;
    /** Map of overrides for specific fluids */
    private final Map<Fluid,Material.Baked> fluidOverrides;
    /** Model to display with no fluid */
    private final ItemModel empty;

    private Baked(ModelBaker baker, TextureSlots textures, ModelDebugName name, ModelState rootState, ItemTransforms transforms, Matrix4fc transformation, FluidStack fluid, boolean flipGas, Map<Fluid,Material.Baked> fluidOverrides) {
      this.baker = baker;
      this.textures = textures;
      this.name = name;
      this.rootState = rootState;
      this.transforms = transforms;
      this.transformation = transformation;
      this.fluid = fluid;
      this.flipGas = flipGas;
      this.fluidOverrides = fluidOverrides;
      this.empty = bakeInternal(baker, textures, name, rootState, transforms, transformation, FluidStack.EMPTY, flipGas, null);
    }

    /** Gets the model for the given fluid */
    private ItemModel getModel(FluidStack fluid) {
      synchronized (cache) {
        ItemModel model = cache.get(fluid);
        if (model == null) {
          model = bakeInternal(baker, textures, name, rootState, transforms, transformation, fluid, flipGas, fluidOverrides.get(fluid.getFluid()));
          cache.put(fluid.copy(), model);
        }
        return model;
      }
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack stack, ItemModelResolver resolver, ItemDisplayContext displayContext, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
      FluidStack fluid = this.fluid;
      if (fluid.isEmpty()) {
        fluid = FluidUtil.getFirstStackContained(stack);
      }
      ItemModel model = fluid.isEmpty() ? empty : getModel(fluid);
      model.update(output, stack, resolver, displayContext, level, owner, seed);
    }
  }
}
