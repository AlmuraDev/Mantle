package slimeknights.mantle.client.model.connected;

import com.google.common.collect.Lists;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonSyntaxException;
import com.mojang.math.Quadrant;
import com.mojang.math.Transformation;
import com.mojang.serialization.MapCodec;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.SimpleModelWrapper;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.cuboid.CuboidFace;
import net.minecraft.client.resources.model.cuboid.CuboidModelElement;
import net.minecraft.client.resources.model.cuboid.ItemTransforms;
import net.minecraft.client.resources.model.geometry.UnbakedGeometry;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.Plane;
import net.minecraft.resources.Identifier;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.client.model.DynamicBlockStateModel;
import net.neoforged.neoforge.client.model.UnbakedModelLoader;
import net.neoforged.neoforge.client.model.block.CustomUnbakedBlockStateModel;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.block.IMultipartConnectedBlock;
import slimeknights.mantle.client.model.util.ColoredBlockModel;
import slimeknights.mantle.client.model.util.ModelHelper;
import slimeknights.mantle.client.model.util.ModelTextureIteratable;
import slimeknights.mantle.client.model.util.SimpleBlockModel;

import javax.annotation.Nullable;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiPredicate;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Model that handles generating variants for connected textures.
 * <p>
 * The model JSON (loader {@code mantle:connected}) bakes to the unconnected model. To connect dynamically, the block state must use
 * the block state model type {@code mantle:connected} ({@link BlockStateUnbaked}), pointing at a model using this loader (directly or through a parent).
 */
@RequiredArgsConstructor(access = AccessLevel.PROTECTED)
public class ConnectedModel implements UnbakedModel {
  /** Model loader ID, also used for the block state model type */
  public static final Identifier ID = Mantle.getResource("connected");
  /** Loader instance */
  public static final UnbakedModelLoader<ConnectedModel> LOADER = ConnectedModel::deserialize;

  /** Parent model */
  @Getter
  private final SimpleBlockModel model;
  /** Map of texture name to index of suffixes (indexed as 0bENWS) */
  private final Map<String,String[]> connectedTextures;
  /** Function to run to check if this block connects to another */
  private final BiPredicate<BlockState,BlockState> connectionPredicate;
  /** List of sides to check when getting block directions */
  private final Set<Direction> sides;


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
   * Creates the map of suffixed texture names to materials for the given texture slots
   * @param textures  Texture slots from the model
   * @return  Map of extra textures for connections
   */
  private Map<String,Material> getExtraTextures(TextureSlots textures) {
    Map<String, Material> extraTextures = new HashMap<>();
    for (Entry<String,String[]> entry : connectedTextures.entrySet()) {
      // fetch data from the base texture
      String name = entry.getKey();
      // skip if missing
      Material base = textures.getMaterial(name);
      if (base == null) {
        continue;
      }

      // use base texture, but suffix the name
      String[] suffixes = entry.getValue();
      for (String suffix : suffixes) {
        if (suffix.isEmpty()) {
          continue;
        }
        // skip running if we have seen it before
        String suffixedName = name + "_" + suffix;
        if (!extraTextures.containsKey(suffixedName)) {
          // allow overriding a specific texture
          Material mat = textures.getMaterial(suffixedName);
          if (mat == null) {
            mat = base.withSuffix("/" + suffix);
          }
          extraTextures.put(suffixedName, mat);
        }
      }
    }
    return extraTextures;
  }


  /* Block state model */

  /**
   * Block state model type that connects the given model variant based on neighboring blocks.
   * Used in block state JSON as {@code {"type": "mantle:connected", "model": "...", "x": 0, "y": 0}}.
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
      ConnectedModel connected = ModelHelper.findWrapped(model, ConnectedModel.class);
      if (connected == null) {
        Mantle.logger.warn("Model {} is used as a connected model, but has no '{}' loader in its parents", model.debugName(), ID);
        return new SingleVariant(part);
      }
      List<CuboidModelElement> elements = connected.model.getElements(baker);
      if (elements == null) {
        Mantle.logger.warn("Connected model {} does not use cuboid elements, unable to connect", model.debugName());
        return new SingleVariant(part);
      }
      return new Baked(connected, baker, model, state, elements, part);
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

  @SuppressWarnings("WeakerAccess")
  protected static class Baked implements DynamicBlockStateModel {
    private final ConnectedModel parent;
    private final ModelBaker baker;
    private final ResolvedModel model;
    /** Model state for the variant */
    private final ModelState state;
    /** Model state with the root transform applied, for baking */
    private final ModelState bakingState;
    private final List<CuboidModelElement> elements;
    /** Texture slots with all connected textures added */
    private final TextureSlots textures;
    /** Texture slots used to locate connected textures */
    private final TextureSlots probe;
    private final BlockStateModelPart[] cache = new BlockStateModelPart[64];
    private final Map<String,String> nameMappingCache = new ConcurrentHashMap<>();

    public Baked(ConnectedModel parent, ModelBaker baker, ResolvedModel model, ModelState state, List<CuboidModelElement> elements, BlockStateModelPart baked) {
      this.parent = parent;
      this.baker = baker;
      this.model = model;
      this.state = state;
      this.bakingState = SimpleBlockModel.applyRootTransform(state, model.getTopAdditionalProperties());
      this.elements = elements;
      this.textures = ModelTextureIteratable.resolveWithOverrides(model, parent.getExtraTextures(model.getTopTextureSlots()), model);
      this.probe = ModelTextureIteratable.createProbe(model, parent.connectedTextures.keySet());
      // all directions false gives cache key of 0, that is ourself
      this.cache[0] = baked;
    }

    /**
     * Gets the direction rotated
     * @param direction  Original direction to rotate
     * @param rotation   Rotation origin, aka the face of the block we are looking at. As a result, UP is identity
     * @return  Rotated direction
     */
    private static Direction rotateDirection(Direction direction, Direction rotation) {
      if (rotation == Direction.UP) {
        return direction;
      }
      if (rotation == Direction.DOWN) {
        // Z is backwards on the bottom
        if (direction.getAxis() == Axis.Z) {
          return direction.getOpposite();
        }
        // X is normal
        return direction;
      }
      // sides all just have the next side for left and right, and consistent up and down
      return switch (direction) {
        case NORTH -> Direction.UP;
        case SOUTH -> Direction.DOWN;
        case EAST -> rotation.getCounterClockWise();
        case WEST -> rotation.getClockWise();
        default -> throw new IllegalArgumentException("Direction must be horizontal axis");
      };
    }

    /**
     * Gets a transform function based on the block part UV and block face
     * @param face      Block face in question
     * @param uv        Block UV data, null if using the default UVs
     * @param rotation  UV rotation
     * @return  Direction transform function
     */
    private static Function<Direction,Direction> getTransform(Direction face, @Nullable CuboidFace.UVs uv, Quadrant rotation) {
      // TODO: how do I apply UV lock?
      // final transform switches from face (NSWE) to world direction, the rest are composed in to apply first
      Function<Direction,Direction> transform = (d) -> rotateDirection(d, face);

      // flipping
      if (uv != null) {
        boolean flipV = uv.minV() > uv.maxV();
        if (uv.minU() > uv.maxU()) {
          // flip both
          if (flipV) {
            transform = transform.compose(Direction::getOpposite);
          } else {
            // flip U
            transform = transform.compose((d) -> {
              if (d.getAxis() == Axis.X) {
                return d.getOpposite();
              }
              return d;
            });
          }
        } else if (flipV) {
          transform = transform.compose((d) -> {
            if (d.getAxis() == Axis.Z) {
              return d.getOpposite();
            }
            return d;
          });
        }
      }

      // rotation
      return switch (rotation) {
        case R90 -> transform.compose(Direction::getClockWise);
        case R180 -> transform.compose(Direction::getOpposite);
        case R270 -> transform.compose(Direction::getCounterClockWise);
        default -> transform;
      };
    }

    /**
     * Gets the name of this texture that supports connected textures, or an empty string if never connected
     * @param key  Name of the part texture
     * @return  Name of the connected texture
     */
    private String getConnectedName(String key) {
      if (!key.isEmpty() && key.charAt(0) == '#') {
        key = key.substring(1);
      }
      // if the name is connected, we are done
      if (parent.connectedTextures.containsKey(key)) {
        return key;
      }
      return nameMappingCache.computeIfAbsent(key, k -> ModelTextureIteratable.getProbeTarget(probe, k));
    }

    /**
     * Gets the texture suffix
     * @param texture      Texture name, must be a connected texture
     * @param connections  Connections byte
     * @param transform    Rotations to apply to faces
     * @return  Key used to cache it
     */
    private String getTextureSuffix(String texture, byte connections, Function<Direction,Direction> transform) {
      int key = 0;
      for (Direction dir : Plane.HORIZONTAL) {
        int flag = 1 << transform.apply(dir).get3DDataValue();
        if ((connections & flag) == flag) {
          key |= 1 << dir.get2DDataValue();
        }
      }
      // if empty, do not prefix
      String[] suffixes = parent.connectedTextures.get(texture);
      assert suffixes != null;
      String suffix = suffixes[key];
      if (suffix.isEmpty()) {
        return suffix;
      }
      return "_" + suffix;
    }

    /**
     * Gets the model based on the connections in the given model data
     * @param connections  Array of face connections, true at indexes of connected sides
     * @return  Model with connections applied
     */
    private BlockStateModelPart applyConnections(byte connections) {
      // copy each element with updated faces
      List<CuboidModelElement> elements = Lists.newArrayList();
      for (CuboidModelElement part : this.elements) {
        Map<Direction,CuboidFace> partFaces = new EnumMap<>(Direction.class);
        for (Map.Entry<Direction,CuboidFace> entry : part.faces().entrySet()) {
          // first, determine which texture to use on this side
          Direction dir = entry.getKey();
          CuboidFace original = entry.getValue();
          // copy the face as creating the element will set the face's parent
          CuboidFace face = SimpleBlockModel.withTexture(original, original.texture());

          // follow the texture name back to the original name
          // if it never reaches a connected texture, skip
          String connectedTexture = getConnectedName(original.texture());
          if (!connectedTexture.isEmpty()) {
            // if empty string, we can keep the old face
            String suffix = getTextureSuffix(connectedTexture, connections, getTransform(dir, original.uvs(), original.rotation()));
            if (!suffix.isEmpty()) {
              // suffix the texture
              face = SimpleBlockModel.withTexture(original, "#" + connectedTexture + suffix);
            }
          }
          // add the updated face
          partFaces.put(dir, face);
        }
        // add the updated parts into a new model part
        elements.add(new CuboidModelElement(part.from(), part.to(), partFaces, part.rotation(), part.shadeDirectionOverride(), part.lightEmission(), part.faceData()));
      }

      // bake the model
      return new SimpleModelWrapper(
        parent.model.bakeWithElements(elements, textures, baker, bakingState, model),
        model.getTopAmbientOcclusion(),
        baker.materials().resolveSlot(textures, "particle", model));
    }

    /**
     * Gets an array of directions to whether a block exists on the side, indexed using direction indexes
     * @param predicate  Function that returns true if the block is connected on the given side
     * @return  Boolean array of data
     */
    private static byte getConnections(Predicate<Direction> predicate) {
      byte connections = 0;
      for (Direction dir : Direction.values()) {
        if (predicate.test(dir)) {
          connections |= (byte) (1 << dir.get3DDataValue());
        }
      }
      return connections;
    }

    /** Gets the connections for the given position */
    private byte getConnections(BlockAndTintGetter level, BlockPos pos, BlockState state) {
      Transformation rotation = this.state.transformation();
      // no level means we are rendering outside the world, so use the block state properties from multipart connected blocks
      if (level == BlockAndTintGetter.EMPTY) {
        return getConnections((dir) -> {
          if (!parent.sides.contains(dir)) {
            return false;
          }
          BooleanProperty prop = IMultipartConnectedBlock.CONNECTED_DIRECTIONS.get(rotation.rotateTransform(dir));
          return state.hasProperty(prop) && state.getValue(prop);
        });
      }
      return getConnections(dir -> parent.sides.contains(dir) && parent.connectionPredicate.test(state, level.getBlockState(pos.relative(rotation.rotateTransform(dir)))));
    }

    /**
     * Gets the model part for the given connections
     * @param connections  Byte with 6 bits for the 6 different sides
     * @return  Model part for the given connections
     */
    protected synchronized BlockStateModelPart getCachedPart(byte connections) {
      // bake a new model if the orientation is not yet baked
      if (cache[connections] == null) {
        cache[connections] = applyConnections(connections);
      }
      return cache[connections];
    }

    @Override
    public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, List<BlockStateModelPart> parts) {
      parts.add(getCachedPart(getConnections(level, pos, state)));
    }

    @Override
    public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
      return new GeometryKey(this, getConnections(level, pos, state));
    }

    /** Key for geometry caching */
    private record GeometryKey(Baked model, byte connections) {}

    @SuppressWarnings("deprecation")
    @Override
    public Material.Baked particleMaterial() {
      return cache[0].particleMaterial();
    }

    @SuppressWarnings("deprecation")
    @Override
    public int materialFlags() {
      return cache[0].materialFlags();
    }
  }

  /** Loader class containing singleton instance */
  public static ConnectedModel deserialize(JsonObject json, JsonDeserializationContext context) {
    ColoredBlockModel model = ColoredBlockModel.deserialize(json, context);

    // root object for all model data
    JsonObject data = GsonHelper.getAsJsonObject(json, "connection");

    // need at least one connected texture
    JsonObject connected = GsonHelper.getAsJsonObject(data, "textures");
    if (connected.isEmpty()) {
      throw new JsonSyntaxException("Must have at least one texture in connected");
    }

    // build texture list
    Map<String,String[]> connectedTextures = new HashMap<>(connected.size());
    for (Entry<String,JsonElement> entry : connected.entrySet()) {
      // don't validate texture as it may be contained in a child model that is not yet loaded
      // get type, put in map
      String name = entry.getKey();
      connectedTextures.put(name, ConnectedModelRegistry.deserializeType(entry.getValue(), "textures[" + name + "]"));
    }

    // get a list of sides to pay attention to
    Set<Direction> sides;
    if (data.has("sides")) {
      JsonArray array = GsonHelper.getAsJsonArray(data, "sides");
      sides = EnumSet.noneOf(Direction.class);
      for (int i = 0; i < array.size(); i++) {
        String side = GsonHelper.convertToString(array.get(i), "sides[" + i + "]");
        Direction dir = Direction.byName(side);
        if (dir == null) {
          throw new JsonParseException("Invalid side " + side);
        }
        sides.add(dir);
      }
    } else {
      sides = EnumSet.allOf(Direction.class);
    }

    // other data
    BiPredicate<BlockState,BlockState> predicate = ConnectedModelRegistry.deserializePredicate(data, "predicate");

    // final model instance
    return new ConnectedModel(model, Map.copyOf(connectedTextures), predicate, sides);
  }
}
