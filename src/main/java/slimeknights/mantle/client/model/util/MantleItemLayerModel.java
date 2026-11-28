package slimeknights.mantle.client.model.util;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.Transparency;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Transformation;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.Identifier;
import net.minecraft.util.context.ContextMap;
import net.neoforged.neoforge.client.model.AbstractUnbakedModel;
import net.neoforged.neoforge.client.model.ExtendedUnbakedGeometry;
import net.neoforged.neoforge.client.model.StandardModelParameters;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.pipeline.QuadBakingVertexConsumer;
import net.neoforged.neoforge.client.model.pipeline.TransformingVertexPipeline;
import org.joml.Vector3f;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.data.loadable.Loadable;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.data.loadable.common.ColorLoadable;
import slimeknights.mantle.data.loadable.primitive.BooleanLoadable;
import slimeknights.mantle.data.loadable.primitive.IntLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.util.ItemLayerPixels;
import slimeknights.mantle.util.LogicHelper;
import slimeknights.mantle.util.ReversedListBuilder;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.EnumMap;
import java.util.List;
import java.util.PrimitiveIterator;

/**
 * Item layer model which allows propagating a hardcoded color in, reducing rendering time by bypassing item tints for a static color.
 * Also supports luminosity, and when used as a model loader supports telling a layer to not use a tint index
 */
public class MantleItemLayerModel extends AbstractUnbakedModel {
  /** Model loader ID */
  public static final Identifier ID = Mantle.getResource("item_layer");
  /** Model loader instance */
  public static final UnbakedModelLoader<MantleItemLayerModel> LOADER = MantleItemLayerModel::deserialize;

  private static final Direction[] HORIZONTALS = {Direction.UP, Direction.DOWN};
  private static final Direction[] VERTICALS = {Direction.WEST, Direction.EAST};

  /** Layers in the model */
  private final List<LayerData> layers;
  /** Geometry for this model */
  private final UnbakedGeometry geometry = (ExtendedUnbakedGeometry) this::bake;

  public MantleItemLayerModel(StandardModelParameters parameters, List<LayerData> layers) {
    super(parameters);
    this.layers = layers;
  }

  /** Gets the layer at the given index */
  private LayerData getLayer(int index) {
    return LogicHelper.getOrDefault(layers, index, LayerData.DEFAULT);
  }

  @Override
  public UnbakedGeometry geometry() {
    return geometry;
  }

  @Nullable
  @Override
  public GuiLight guiLight() {
    GuiLight light = super.guiLight();
    // item layers default to front lighting like vanilla generated models
    return light == null ? GuiLight.FRONT : light;
  }

  /**
   * Applies the transformation to the model state for an item layer model.
   */
  public static ModelState applyTransform(ModelState modelState, Transformation transformation) {
    return SimpleBlockModel.applyTransform(modelState, transformation);
  }

  /** Gets all layer textures in the given texture slots */
  public static List<Material.Baked> getLayerTextures(TextureSlots textures, ModelBaker baker, ModelDebugName name) {
    List<Material.Baked> builder = new ArrayList<>();
    for (int i = 0; ; i++) {
      Material material = textures.getMaterial("layer" + i);
      if (material == null) {
        break;
      }
      builder.add(baker.materials().get(material, name));
    }
    return builder;
  }

  /** Bakes the quads for this model */
  private QuadCollection bake(TextureSlots textureSlots, ModelBaker baker, ModelState modelState, ModelDebugName name, ContextMap additionalProperties) {
    List<Material.Baked> textures = getLayerTextures(textureSlots, baker, name);
    if (textures.isEmpty()) {
      Mantle.logger.error("No layer textures in item layer model {}", name.debugName());
      return QuadCollection.EMPTY;
    }

    // setup quad building
    ReversedListBuilder<List<BakedQuad>> quadBuilder = new ReversedListBuilder<>();
    // skip the pixel tracking if using a single texture only
    ItemLayerPixels pixels = textures.size() == 1 ? null : new ItemLayerPixels();
    modelState = SimpleBlockModel.applyRootTransform(modelState, additionalProperties);

    Transformation transform = modelState.transformation();
    for (int i = textures.size() - 1; i >= 0; i--) {
      Material.Baked material = textures.get(i);
      LayerData data = getLayer(i);
      quadBuilder.add(getQuadsForSprite(data.color(), data.noTint() ? -1 : i, material, data.getTransparency(material), transform, data.luminosity(), pixels));
    }

    // build final model
    QuadCollection.Builder builder = new QuadCollection.Builder();
    quadBuilder.build(quads -> quads.forEach(builder::addUnculledFace));
    return builder.build();
  }

  /** Gets the transparency for the given material */
  public static Transparency getTransparency(Material.Baked material) {
    return material.forceTranslucent() ? Transparency.TRANSLUCENT : material.sprite().transparency();
  }

  /**
   * Gets all quads for an item layer for the given sprite
   * @param color       Color for the sprite in AARRGGBB format.
   * @param tint        Tint index for item tint sources. Generally unused
   * @param sprite      Sprite to convert into quads
   * @param transform   Model state transformation to apply, rotating around the center of the model
   * @param luminosity  Extra light to add to the quad from 0-15, makes it appear to glow a bit
   * @return  List of baked quads
   */
  public static List<BakedQuad> getQuadsForSprite(int color, int tint, TextureAtlasSprite sprite, Transformation transform, int luminosity) {
    return getQuadsForSprite(color, tint, sprite, transform, luminosity, null);
  }

  /**
   * Gets all quads including side quads for an item layer for the given sprite.
   * @param color       Color for the sprite in AARRGGBB format.
   * @param tint        Tint index for item tint sources. Generally unused
   * @param sprite      Sprite to convert into quads
   * @param transform   Model state transformation to apply, rotating around the center of the model
   * @param emissivity  Extra light to add to the quad from 0-15, makes it appear to glow a bit
   * @param pixels      Object to keep track of used pixels across multiple layers to help prevent z-fighting. To effective use, sprites must be built in reverse order. Use null to skip this logic
   * @return  List of baked quads
   */
  public static List<BakedQuad> getQuadsForSprite(int color, int tint, TextureAtlasSprite sprite, Transformation transform, int emissivity, @Nullable ItemLayerPixels pixels) {
    Material.Baked material = new Material.Baked(sprite, false);
    return getQuadsForSprite(color, tint, material, getTransparency(material), transform, emissivity, pixels);
  }

  /** Gets the transform to use in the vertex consumer, matching the vanilla face bakery which rotates around the block center */
  @Nullable
  private static Transformation getVertexTransform(Transformation transform) {
    if (transform.isIdentity()) {
      return null;
    }
    return transform.applyOrigin(new Vector3f(0.5f, 0.5f, 0.5f));
  }

  /** Sets up the builder for the next quad */
  private static void setup(QuadBakingVertexConsumer builder, Material.Baked material, Transparency transparency, int tint) {
    builder.setSprite(material, transparency);
    builder.setTintIndex(tint);
    builder.setAmbientOcclusion(true);
  }

  /**
   * Gets all quads including side quads for an item layer for the given sprite.
   * @param color         Color for the sprite in AARRGGBB format.
   * @param tint          Tint index for item tint sources. Generally unused
   * @param material      Material to convert into quads
   * @param transparency  Transparency of the quads, determines the render type
   * @param transform     Model state transformation to apply, rotating around the center of the model
   * @param emissivity    Extra light to add to the quad from 0-15, makes it appear to glow a bit
   * @param pixels        Object to keep track of used pixels across multiple layers to help prevent z-fighting. To effective use, sprites must be built in reverse order. Use null to skip this logic
   * @return  List of baked quads
   * @see #getQuadForGui(int, int, TextureAtlasSprite, Transformation, int)
   */
  public static List<BakedQuad> getQuadsForSprite(int color, int tint, Material.Baked material, Transparency transparency, Transformation transform, int emissivity, @Nullable ItemLayerPixels pixels) {
    List<BakedQuad> builder = new ArrayList<>();

    TextureAtlasSprite sprite = material.sprite();
    SpriteContents contents = sprite.contents();
    int uMax = contents.width();
    int vMax = contents.height();
    FaceData faceData = new FaceData(uMax, vMax);
    boolean translucent = false;

    PrimitiveIterator.OfInt iterator = contents.getUniqueFrames().iterator();
    boolean hasFrames = iterator.hasNext();
    while (iterator.hasNext()) {
      int f = iterator.nextInt();
      boolean ptu;
      boolean[] ptv = new boolean[uMax];
      Arrays.fill(ptv, true);
      for(int v = 0; v < vMax; v++) {
        ptu = true;
        for(int u = 0; u < uMax; u++) {
          int alpha = sprite.getPixelARGB(f, u, vMax - v - 1) >> 24 & 0xFF;
          boolean t = alpha / 255f <= 0.1f;

          if (!t && alpha < 255) {
            translucent = true;
          }

          if(ptu && !t) { // left - transparent, right - opaque
            faceData.set(Direction.WEST, u, v);
          }
          if(!ptu && t) { // left - opaque, right - transparent
            faceData.set(Direction.EAST, u-1, v);
          }
          if(ptv[u] && !t) { // up - transparent, down - opaque
            faceData.set(Direction.UP, u, v);
          }
          if(!ptv[u] && t) { // up - opaque, down - transparent
            faceData.set(Direction.DOWN, u, v-1);
          }

          ptu = t;
          ptv[u] = t;
        }
        if(!ptu) { // last - opaque
          faceData.set(Direction.EAST, uMax-1, v);
        }
      }
      // last line
      for(int u = 0; u < uMax; u++) {
        if(!ptv[u]) {
          faceData.set(Direction.DOWN, u, vMax-1);
        }
      }
    }

    // setup quad builder
    QuadBakingVertexConsumer quadBuilder = new QuadBakingVertexConsumer();
    // only need to set up transforms once, isn't that nice?
    VertexConsumer vertexConsumer = quadBuilder;
    Transformation vertexTransform = getVertexTransform(transform);
    if (vertexTransform != null) {
      vertexConsumer = new TransformingVertexPipeline(quadBuilder, vertexTransform);
    }

    // horizontal quads
    for (Direction facing : HORIZONTALS) {
      for (int v = 0; v < vMax; v++) {
        int uStart = 0, uEnd = uMax;
        boolean building = false;
        for (int u = 0; u < uMax; u++) {
          boolean canDraw = pixels == null || !pixels.get(u, v, uMax, vMax);
          boolean face = canDraw && faceData.get(facing, u, v);
          // set the end for translucent to draw right after this pixel
          if (face) {
            uEnd = u + 1;
            // if not currently building and we have data, start new quad
            if (!building) {
              building = true;
              uStart = u;
            }
          }
          // make quad [uStart, u]
          else if (building) {
            // finish current quad if translucent (minimize overdraw) or we are forbidden from touching this pixel (previous layer drew here)
            if (!canDraw || translucent) {
              int off = facing == Direction.DOWN ? 1 : 0;
              setup(quadBuilder, material, transparency, tint);
              builder.add(buildSideQuad(quadBuilder, vertexConsumer, facing, color, sprite, uStart, v + off, uEnd - uStart, emissivity));
              building = false;
            }
          }
        }
        if (building) { // build remaining quad
          // make quad [uStart, uEnd]
          int off = facing == Direction.DOWN ? 1 : 0;
          setup(quadBuilder, material, transparency, tint);
          builder.add(buildSideQuad(quadBuilder, vertexConsumer, facing, color, sprite, uStart, v+off, uEnd-uStart, emissivity));
        }
      }
    }

    // vertical quads
    for (Direction facing : VERTICALS) {
      for (int u = 0; u < uMax; u++) {
        int vStart = 0, vEnd = vMax;
        boolean building = false;
        for (int v = 0; v < vMax; v++) {
          boolean canDraw = pixels == null || !pixels.get(u, v, uMax, vMax);
          boolean face = canDraw && faceData.get(facing, u, v);
          // set the end for translucent to draw right after this pixel
          if (face) {
            vEnd = v + 1;
            // if not currently building and we have data, start new quad
            if (!building) {
              building = true;
              vStart = v;
            }
          }
          // make quad [vStart, v]
          else if (building) {
            // finish current quad if translucent (minimize overdraw) or we are forbidden from touching this pixel (future layer drew here)
            if (!canDraw || translucent) {
              int off = facing == Direction.EAST ? 1 : 0;
              setup(quadBuilder, material, transparency, tint);
              builder.add(buildSideQuad(quadBuilder, vertexConsumer, facing, color, sprite, u + off, vStart, vEnd - vStart, emissivity));
              building = false;
            }
          }
        }
        if (building) { // build remaining quad
          // make quad [vStart, vEnd]
          int off = facing == Direction.EAST ? 1 : 0;
          setup(quadBuilder, material, transparency, tint);
          builder.add(buildSideQuad(quadBuilder, vertexConsumer, facing, color, sprite, u+off, vStart, vEnd-vStart, emissivity));
        }
      }
    }

    // back
    setup(quadBuilder, material, transparency, tint);
    builder.add(buildQuad(quadBuilder, vertexConsumer, Direction.NORTH, color, emissivity,
      0, 0, 7.5f / 16f, sprite.getU0(), sprite.getV1(),
      0, 1, 7.5f / 16f, sprite.getU0(), sprite.getV0(),
      1, 1, 7.5f / 16f, sprite.getU1(), sprite.getV0(),
      1, 0, 7.5f / 16f, sprite.getU1(), sprite.getV1()));
    // front
    setup(quadBuilder, material, transparency, tint);
    builder.add(buildQuad(quadBuilder, vertexConsumer, Direction.SOUTH, color, emissivity,
      0, 0, 8.5f / 16f, sprite.getU0(), sprite.getV1(),
      1, 0, 8.5f / 16f, sprite.getU1(), sprite.getV1(),
      1, 1, 8.5f / 16f, sprite.getU1(), sprite.getV0(),
      0, 1, 8.5f / 16f, sprite.getU0(), sprite.getV0()));

    // fill in the pixel map with new pixels from the sprite
    if (pixels != null) {
      // animated textures are tricky, as we have three choices:
      //  1. if a pixel is only potentially there, don't draw lower layers - leads to gaps
      //  2. if a pixel is only potentially there, always draw lower layers - leads to z-fighting
      //  3. only use the first frame
      // of these, 2 would give the most accurate result. However, its also the hardest to calculate
      // of the remaining methods, 3 is both more accurate and easier to calculate than 1, so I opted for that approach
      if (hasFrames) {
        for(int v = 0; v < vMax; v++) {
          for(int u = 0; u < uMax; u++) {
            int alpha = sprite.getPixelARGB(0, u, vMax - v - 1) >> 24 & 0xFF;
            if (alpha / 255f > 0.1f) {
              pixels.set(u, v, uMax, vMax);
            }
          }
        }
      }
    }

    return List.copyOf(builder);
  }

  /**
   * Gets the quad to display in GUIs for the given sprite. Unlike {@link #getQuadsForSprite(int, int, TextureAtlasSprite, Transformation, int, ItemLayerPixels)}, this method will not build side quads as GUIs don't see those.
   * This method is notably more efficient when you are only building a GUI model, if you want a full model its probably more efficient to call the other method then filter out {@link Direction#SOUTH} quads.
   * @param color       Color for the sprite in AARRGGBB format.
   * @param tint        Tint index for item tint sources. Generally unused
   * @param sprite      Sprite to convert into quads
   * @param transform   Model state transformation to apply, rotating around the center of the model
   * @param emissivity  Extra light to add to the quad from 0-15, makes it appear to glow a bit
   * @return  List of baked quads
   * @see #getQuadsForSprite(int, int, TextureAtlasSprite, Transformation, int, ItemLayerPixels)
   */
  @SuppressWarnings("unused")  // API
  public static BakedQuad getQuadForGui(int color, int tint, TextureAtlasSprite sprite, Transformation transform, int emissivity) {
    // setup quad builder
    QuadBakingVertexConsumer quadBuilder = new QuadBakingVertexConsumer();
    Material.Baked material = new Material.Baked(sprite, false);
    setup(quadBuilder, material, getTransparency(material), tint);
    // only need to set up transforms once, isn't that nice?
    VertexConsumer quadConsumer = quadBuilder;
    Transformation vertexTransform = getVertexTransform(transform);
    if (vertexTransform != null) {
      quadConsumer = new TransformingVertexPipeline(quadBuilder, vertexTransform);
    }
    // only need south
    return buildQuad(quadBuilder, quadConsumer, Direction.SOUTH, color, emissivity,
      0, 0, 8.5f / 16f, sprite.getU0(), sprite.getV1(),
      1, 0, 8.5f / 16f, sprite.getU1(), sprite.getV1(),
      1, 1, 8.5f / 16f, sprite.getU1(), sprite.getV0(),
      0, 1, 8.5f / 16f, sprite.getU0(), sprite.getV0());
  }

  /**
   * Builds a single quad on the side of the sprite
   * @param builder      Quad builder instance, just used to set direction so we can avoid redundancy
   * @param consumer     Quad consumer, where we place the actual quad
   * @param side       Side to build
   * @param color      Color for the sprite
   * @param sprite     Sprite to render
   * @param u          Sprite U
   * @param v          Sprite V
   * @param size       Size of the quad in the correct direction (depth is always 1 pixel)
   * @param luminosity Extra light to add to the quad between 0 and 15
   */
  private static BakedQuad buildSideQuad(QuadBakingVertexConsumer builder, VertexConsumer consumer, Direction side, int color, TextureAtlasSprite sprite, int u, int v, int size, int luminosity) {
    final float eps = 1e-2f;
    SpriteContents contents = sprite.contents();
    int width = contents.width();
    int height = contents.height();
    float x0 = (float) u / width;
    float y0 = (float) v / height;
    float x1 = x0, y1 = y0;
    float z0 = 7.5f / 16f, z1 = 8.5f / 16f;
    switch(side) {
      case WEST:
        z0 = 8.5f / 16f;
        z1 = 7.5f / 16f;
        // continue into EAST
      case EAST:
        y1 = (float) (v + size) / height;
        break;
      case DOWN:
        z0 = 8.5f / 16f;
        z1 = 7.5f / 16f;
        // continue into UP
      case UP:
        x1 = (float) (u + size) / width;
        break;
      default:
        throw new IllegalArgumentException("can't handle z-oriented side");
    }

    // for the side, Y axis's use of getOpposite is related to the swapping of V direction
    float dx = side.getStepX() * eps / width;
    float dy = side.getStepY() * eps / height;
    float u0 = (x0 - dx);
    float u1 = (x1 - dx);
    float v0 = (1f - y0 - dy);
    float v1 = (1f - y1 - dy);
    return buildQuad(builder, consumer, (side.getAxis() == Axis.Y ? side.getOpposite() : side),
      color, luminosity,
      x0, y0, z0, sprite.getU(u0), sprite.getV(v0),
      x1, y1, z0, sprite.getU(u1), sprite.getV(v1),
      x1, y1, z1, sprite.getU(u1), sprite.getV(v1),
      x0, y0, z1, sprite.getU(u0), sprite.getV(v0));
  }

  /**
   * Builds a single quad in the model, based on the vanilla item model generator but with color added.
   * The sprite and tint index must be set on the builder before calling, as the builder resets them after each quad.
   * @param builder      Quad builder instance, just used to set direction so we can avoid redundancy
   * @param consumer     Quad consumer, where we place the actual quad
   * @param side         Quad side
   * @param color        Color for the sprite in AARRGGBB format
   * @param luminosity Extra light to add to the quad between 0 and 15
   */
  public static BakedQuad buildQuad(QuadBakingVertexConsumer builder, VertexConsumer consumer, Direction side, int color, int luminosity,
                                     float x0, float y0, float z0, float u0, float v0,
                                     float x1, float y1, float z1, float u1, float v1,
                                     float x2, float y2, float z2, float u2, float v2,
                                     float x3, float y3, float z3, float u3, float v3) {
    builder.setDirection(side);
    builder.setLightEmission(luminosity);
    putVertex(consumer, side, x0, y0, z0, u0, v0, color);
    putVertex(consumer, side, x1, y1, z1, u1, v1, color);
    putVertex(consumer, side, x2, y2, z2, u2, v2, color);
    putVertex(consumer, side, x3, y3, z3, u3, v3, color);
    return builder.bakeQuad();
  }

  /**
   * Adds a single vertex to the consumer
   * @param consumer   Vertex consumer
   * @param side       Side for the quad
   * @param x          Quad X position
   * @param y          Quad Y position
   * @param z          Quad Z position
   * @param u          Quad texture U
   * @param v          Quad texture V
   * @param color      Quad color in AARRGGBB format
   */
  private static void putVertex(VertexConsumer consumer, Direction side, float x, float y, float z, float u, float v, int color) {
    consumer.addVertex(x, y, z);
    consumer.setColor(color);
    consumer.setNormal(side.getStepX(), side.getStepY(), side.getStepZ());
    consumer.setUv(u, v);
  }

  /** Cloned from the old Forge item layer model's FaceData subclass */
  private static class FaceData {
    private final EnumMap<Direction,BitSet> data = new EnumMap<>(Direction.class);
    private final int vMax;

    FaceData(int uMax, int vMax) {
      this.vMax = vMax;

      data.put(Direction.WEST, new BitSet(uMax * vMax));
      data.put(Direction.EAST, new BitSet(uMax * vMax));
      data.put(Direction.UP,   new BitSet(uMax * vMax));
      data.put(Direction.DOWN, new BitSet(uMax * vMax));
    }

    public void set(Direction facing, int u, int v) {
      data.get(facing).set(getIndex(u, v));
    }

    public boolean get(Direction facing, int u, int v) {
      return data.get(facing).get(getIndex(u, v));
    }

    private int getIndex(int u, int v) {
      return v * vMax + u;
    }
  }

  /**
   * Class holding details about a single layer in the model
   * @param color       Color for the layer in ARGB
   * @param luminosity  Light emission from 0 to 15
   * @param noTint      If true, the layer does not get a tint index
   * @param renderType  Render type hint. In 26.x render types are chosen per quad based on transparency, so this only
   *                    controls whether the layer is forced translucent (any name containing {@code translucent}) or forced cutout (any other value).
   */
  public record LayerData(int color, int luminosity, boolean noTint, @Nullable Identifier renderType) {
    public static final LayerData DEFAULT = new LayerData(-1, 0, false, null);
    public static final RecordLoadable<LayerData> LOADABLE = RecordLoadable.create(
      ColorLoadable.ALPHA.defaultField("color", false, LayerData::color),
      // TODO: rename this field?
      IntLoadable.range(0, 15).defaultField("luminosity", 0, LayerData::luminosity),
      BooleanLoadable.INSTANCE.defaultField("no_tint", false, false, LayerData::noTint),
      Loadables.RESOURCE_LOCATION.nullableField("render_type", LayerData::renderType),
      LayerData::new);
    public static final Loadable<List<LayerData>> LIST_LOADABLE = LOADABLE.list(1);

    /** Gets the transparency for this layer, falling back to the material's own transparency if no render type is requested */
    public Transparency getTransparency(Material.Baked material) {
      if (renderType == null) {
        return MantleItemLayerModel.getTransparency(material);
      }
      if (renderType.getPath().contains("translucent")) {
        return Transparency.TRANSLUCENT;
      }
      return Transparency.TRANSPARENT;
    }
  }

  /** Deserializes this model from JSON */
  public static MantleItemLayerModel deserialize(JsonObject json, JsonDeserializationContext context) {
    return new MantleItemLayerModel(StandardModelParameters.parse(json, context), LayerData.LIST_LOADABLE.getOrDefault(json, "layers", List.of()));
  }
}
