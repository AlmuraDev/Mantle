package slimeknights.mantle.client.model.util;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.Transparency;
import com.mojang.math.Transformation;
import lombok.Getter;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.FaceBakery;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.QuadCollection;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.BlockMath;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.model.ExtraFaceData;
import net.neoforged.neoforge.client.model.StandardModelParameters;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.quad.BakedColors;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.data.loadable.Loadable;
import slimeknights.mantle.data.loadable.common.ColorLoadable;
import slimeknights.mantle.data.loadable.primitive.BooleanLoadable;
import slimeknights.mantle.data.loadable.primitive.IntLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.util.LogicHelper;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map.Entry;

/**
 * Block model for setting color, luminosity, and per element uv lock. Similar to {@link MantleItemLayerModel} but for blocks
 */
@SuppressWarnings("unused")  // API
public class ColoredBlockModel extends SimpleBlockModel {
  /** Model loader ID */
  public static final Identifier ID = Mantle.getResource("colored_block");
  /** Model loader to allow doing basic coloring outside of other models */
  public static final UnbakedModelLoader<ColoredBlockModel> LOADER = ColoredBlockModel::deserialize;

  /** Colors to use for each piece */
  @Getter
  private final List<ColorData> colorData;

  /**
   * Creates a new colored block model
   * @param parameters  Standard model parameters such as parent and textures
   * @param parts       List of parts in the model
   * @param colorData   Additional information about colors in the model
   */
  public ColoredBlockModel(StandardModelParameters parameters, List<CuboidModelElement> parts, List<ColorData> colorData) {
    super(parameters, parts);
    this.colorData = colorData;
  }

  public ColoredBlockModel(SimpleBlockModel base, List<ColorData> colorData) {
    super(base);
    this.colorData = colorData;
  }

  /**
   * Bakes a single part of the model into the builder
   * @param builder     Quad builder
   * @param baker       Model baker
   * @param part        Part to bake
   * @param textures    Texture slots
   * @param state       Model state, uv lock override should already be applied
   * @param colors      Color data for the part
   * @param name        Name for error logging
   */
  public static void bakePart(QuadCollection.Builder builder, ModelBaker baker, CuboidModelElement part, TextureSlots textures, ModelState state, ColorData colors, ModelDebugName name) {
    for (Entry<Direction, CuboidFace> entry : part.faces().entrySet()) {
      CuboidFace face = entry.getValue();
      Direction direction = entry.getKey();
      // skip zero width faces, same as vanilla
      if (!shouldDrawFace(part, direction)) {
        continue;
      }
      Material.Baked material = baker.materials().resolveSlot(textures, face.texture(), name);
      BakedQuad quad = bakeFace(baker, part, face, material, direction, state, colors.color, colors.luminosity);
      // apply cull face
      Direction cull = face.cullForDirection();
      if (cull == null) {
        builder.addUnculledFace(quad);
      } else {
        builder.addCulledFace(Direction.rotate(state.transformation().getMatrix(), cull), quad);
      }
    }
  }

  /** Checks if the given face should be drawn, based on vanilla logic for flat elements */
  private static boolean shouldDrawFace(CuboidModelElement element, Direction facing) {
    boolean drawX = true, drawY = true, drawZ = true;
    if (element.from().x() == element.to().x()) {
      drawY = false;
      drawZ = false;
    }
    if (element.from().y() == element.to().y()) {
      drawX = false;
      drawZ = false;
    }
    if (element.from().z() == element.to().z()) {
      drawX = false;
      drawY = false;
    }
    return switch (facing.getAxis()) {
      case X -> drawX;
      case Y -> drawY;
      case Z -> drawZ;
    };
  }

  /**
   * Bakes a list of block part elements into a model
   * @param elements   Model elements
   * @param colorData  Color data for each element
   * @param textures   Texture slots
   * @param baker      Model baker
   * @param state      Model state, root transform should already be applied
   * @param name       Name for error logging
   * @return  Baked quads
   */
  public static QuadCollection bakeModel(List<CuboidModelElement> elements, List<ColorData> colorData, TextureSlots textures, ModelBaker baker, ModelState state, ModelDebugName name) {
    QuadCollection.Builder builder = new QuadCollection.Builder();
    int size = elements.size();
    for (int i = 0; i < size; i++) {
      ColorData colors = LogicHelper.getOrDefault(colorData, i, ColorData.DEFAULT);
      bakePart(builder, baker, elements.get(i), textures, withUvLock(state, colors.uvlock), colors, name);
    }
    return builder.build();
  }

  @Override
  public QuadCollection bakeWithElements(List<CuboidModelElement> elements, TextureSlots textures, ModelBaker baker, ModelState state, ModelDebugName name) {
    if (colorData.isEmpty()) {
      return super.bakeWithElements(elements, textures, baker, state, name);
    }
    return bakeModel(elements, colorData, textures, baker, state, name);
  }

  /**
   * Data class for setting properties when baking colored elements
   */
  public record ColorData(int color, int luminosity, @Nullable Boolean uvlock) {
    public static final ColorData DEFAULT = new ColorData(-1, -1, null);
    public static final RecordLoadable<ColorData> LOADABLE = RecordLoadable.create(
      ColorLoadable.ALPHA.defaultField("color", false, ColorData::color),
      IntLoadable.range(-1, 15).defaultField("luminosity", -1, ColorData::luminosity),
      BooleanLoadable.INSTANCE.nullableField("uvlock", ColorData::uvlock),
      ColorData::new);
    public static final Loadable<List<ColorData>> LIST_LOADABLE = LOADABLE.list(0);

    /** Gets the UV lock for the given part */
    public boolean isUvLock(boolean defaultLock) {
      if (uvlock == null) {
        return defaultLock;
      }
      return uvlock;
    }
  }


  /* Deserializing */

  /** Deserializes the model from JSON */
  public static ColoredBlockModel deserialize(JsonObject json, JsonDeserializationContext context) {
    SimpleBlockModel model = SimpleBlockModel.deserialize(json, context);
    List<ColorData> colorData = ColorData.LIST_LOADABLE.getOrDefault(json, "colors", List.of());
    return new ColoredBlockModel(model, colorData);
  }


  /* UV lock */

  /**
   * Gets a model state with the given UV lock setting
   * @param state   Original state
   * @param uvlock  UV lock override, if null uses the original state
   * @return  Model state with the given UV lock
   */
  public static ModelState withUvLock(ModelState state, @Nullable Boolean uvlock) {
    if (uvlock == null) {
      return state;
    }
    if (uvlock) {
      // vanilla rotations have a cached UV locked variant
      if (state instanceof BlockModelRotation rotation) {
        return rotation.withUvLock();
      }
      if (state instanceof BlockModelRotation.WithUvLock) {
        return state;
      }
    } else {
      if (state instanceof BlockModelRotation) {
        return state;
      }
      if (state instanceof BlockModelRotation.WithUvLock locked) {
        return locked.parent();
      }
    }
    return new UvLockState(state, uvlock);
  }

  /** Model state wrapper overriding UV lock */
  private record UvLockState(ModelState parent, boolean uvlock) implements ModelState {
    @Override
    public Transformation transformation() {
      return parent.transformation();
    }

    @Override
    public Matrix4fc faceTransformation(Direction face) {
      if (!uvlock) {
        return NO_TRANSFORM;
      }
      return BlockMath.getFaceTransformation(parent.transformation(), face).getMatrix();
    }

    @Override
    public Matrix4fc inverseFaceTransformation(Direction face) {
      if (!uvlock) {
        return NO_TRANSFORM;
      }
      return BlockMath.getFaceTransformation(parent.transformation(), face).getMatrix().invertAffine(new Matrix4f());
    }

    @Override
    public boolean mayApplyArbitraryRotation() {
      return parent.mayApplyArbitraryRotation();
    }
  }


  /* Face bakery */

  /**
   * Converts an ARGB color to an ABGR color, as the commonly used color format is not the format colors end up packed into.
   * This function doubles as its own inverse, not that its needed.
   * @param color  ARGB color
   * @return  ABGR color
   */
  public static int swapColorRedBlue(int color) {
    return (color & 0xFF00FF00) // alpha and green same spot
           | ((color >> 16) & 0x000000FF) // red moves to blue
           | ((color << 16) & 0x00FF0000); // blue moves to red
  }

  /**
   * Creates a copy of the given quad with the given static color.
   * @param quad   Quad to copy
   * @param color  Color in ARGB format, -1 returns the original quad
   * @return  Quad with the new color
   */
  public static BakedQuad applyColor(BakedQuad quad, int color) {
    if (color == -1) {
      return quad;
    }
    return new BakedQuad(
      quad.position0(), quad.position1(), quad.position2(), quad.position3(),
      quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(),
      quad.direction(), quad.materialInfo(), quad.bakedNormals(), BakedColors.of(color));
  }

  /** Computes the transparency of the material in the given UV range, same as the vanilla face bakery */
  private static Transparency computeTransparency(Material.Baked material, CuboidFace.UVs uvs) {
    if (material.forceTranslucent()) {
      return Transparency.TRANSLUCENT;
    }
    return material.sprite().contents().computeTransparency(
      Math.min(uvs.minU(), uvs.maxU()) / 16.0F,
      Math.min(uvs.minV(), uvs.maxV()) / 16.0F,
      Math.max(uvs.minU(), uvs.maxU()) / 16.0F,
      Math.max(uvs.minV(), uvs.maxV()) / 16.0F
    );
  }

  /**
   * Extension of {@link FaceBakery#bakeQuad(ModelBaker, org.joml.Vector3fc, org.joml.Vector3fc, CuboidFace, Material.Baked, Direction, ModelState, net.minecraft.client.resources.model.cuboid.CuboidRotation, Direction, int)}
   * with color and emissivity overrides.
   * @param baker       Model baker
   * @param part        Part containing the face
   * @param face        Face data
   * @param material    Material for the face
   * @param facing      Direction of the face
   * @param state       Model state for the face, UV lock is determined from this state
   * @param color       Color for the face in ARGB format, -1 will use the color from the Neo face data
   * @param emissivity  Emissivity for fullbright, -1 will leave Neo in charge, 0-15 will override the Neo value
   * @return  Baked quad
   */
  public static BakedQuad bakeFace(ModelBaker baker, CuboidModelElement part, CuboidFace face, Material.Baked material, Direction facing, ModelState state, int color, int emissivity) {
    CuboidFace.UVs uvs = face.uvs();
    if (uvs == null) {
      uvs = FaceBakery.defaultFaceUV(part.from(), part.to(), facing);
    }
    // determine color and light
    ExtraFaceData faceData = face.faceData();
    int lightEmission = emissivity != -1 ? emissivity : Math.max(part.lightEmission(), faceData.lightEmission());
    if (color != -1) {
      faceData = new ExtraFaceData(color, faceData.lightEmission(), faceData.ambientOcclusion());
    }
    ModelBaker.Interner interner = baker.interner();
    BakedQuad.MaterialInfo materialInfo = interner.materialInfo(BakedQuad.MaterialInfo.of(
      material, computeTransparency(material, uvs), face.tintIndex(), part.shadeDirectionOverride(), lightEmission, faceData.ambientOcclusion()));
    return FaceBakery.bakeQuad(interner, part.from(), part.to(), uvs, face.rotation(), materialInfo, facing, state, part.rotation(), faceData);
  }
}
