package slimeknights.mantle.fluid.texture;

import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.data.listener.IEarlySafeManagerReloadListener;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** Manager for handling fluid textures */
@EventBusSubscriber(modid = Mantle.modId, value = Dist.CLIENT)
public class FluidTextureManager implements IEarlySafeManagerReloadListener {
  /** Folder containing the logic */
  public static final String FOLDER = "mantle/fluid_texture";
  /** Lister for finding JSON files */
  private static final FileToIdConverter LISTER = FileToIdConverter.json(FOLDER);
  /** Key for the reload listener */
  public static final Identifier LISTENER_KEY = Mantle.getResource("fluid_texture");

  /* Instance data */
  private static final FluidTextureManager INSTANCE = new FluidTextureManager();
  /** Map of fluid type to texture */
  private Map<FluidType,FluidTexture> textures = Collections.emptyMap();
  /** Fallback texture instance */
  private static final FluidTexture FALLBACK = new FluidTexture(Identifier.withDefaultNamespace("block/water_still"), Identifier.withDefaultNamespace("block/water_flow"), null, null, 0, -1, -1, false, null, 0, 0);

  private FluidTextureManager() {}


  /**
   * Initializes this manager, registering it with the resource manager
   */
  public static void init(AddClientReloadListenersEvent event) {
    event.addListener(LISTENER_KEY, INSTANCE);
  }

  /** Loads all fluid textures from the given resource manager */
  private static Map<FluidType,FluidTexture> loadTextures(ResourceManager resourceManager) {
    // fetch JSONs
    Map<Identifier,JsonElement> jsons = SimpleJsonResourceReloadListener.scanDirectory(resourceManager, LISTER, JsonOps.INSTANCE, ExtraCodecs.JSON, new HashMap<>());

    // start building fluid type map
    Map<FluidType, FluidTexture> map = new HashMap<>();
    for (Map.Entry<Identifier,JsonElement> entry : jsons.entrySet()) {
      Identifier id = entry.getKey();
      // first step is to find the matching fluid type, if there is none ignore the file
      FluidType fluidType = NeoForgeRegistries.FLUID_TYPES.getValue(id);
      if (fluidType == null) {
        Mantle.logger.debug("Ignoring fluid texture {} as no fluid type exists with that name", id);
      } else {
        try {
          // parse it if valid
          map.put(fluidType, FluidTexture.deserialize(GsonHelper.convertToJsonObject(entry.getValue(), "fluid_texture")));
        } catch (RuntimeException e) {
          Mantle.logger.error("Failed to deserialize fluid texture {}", id, e);
        }
      }
    }
    return map;
  }

  @Override
  public void onReloadSafe(ResourceManager resourceManager) {
    long time = System.nanoTime();
    Map<FluidType,FluidTexture> map = loadTextures(resourceManager);
    this.textures = map;
    Mantle.logger.info("Loaded {} fluid textures in {} ms", map.size(), (System.nanoTime() - time) / 1000000f);
  }

  /** Registers fluid models for all fluids using {@link ClientTextureFluidType} */
  @SubscribeEvent
  static void registerFluidModels(RegisterFluidModelsEvent event) {
    // fluid models are created during model loading, which may run before the reload listener, so load the textures now
    INSTANCE.textures = loadTextures(Minecraft.getInstance().getResourceManager());
    for (Fluid fluid : BuiltInRegistries.FLUID) {
      if (IClientFluidTypeExtensions.of(fluid) instanceof ClientTextureFluidType client) {
        try {
          event.register(client.createModel(), fluid);
        } catch (IllegalStateException e) {
          // another mod already registered a model for this fluid
          Mantle.logger.debug("Skipping fluid model for {} as one is already registered", BuiltInRegistries.FLUID.getKey(fluid));
        }
      }
    }
  }

  /** Gets the texture for the given fluid */
  public static FluidTexture getData(FluidType fluid) {
    return INSTANCE.textures.getOrDefault(fluid, FALLBACK);
  }

  /** Gets the still texture for the given fluid */
  public static Identifier getStillTexture(FluidType fluid) {
    return getData(fluid).still();
  }

  /** Gets the flowing texture for the given fluid */
  public static Identifier getFlowingTexture(FluidType fluid) {
    return getData(fluid).flowing();
  }

  /** Gets the overlay texture for the given fluid */
  @Nullable
  public static Identifier getOverlayTexture(FluidType fluid) {
    return getData(fluid).overlay();
  }

  /** Gets the camera texture for the given fluid */
  @Nullable
  public static Identifier getCameraTexture(FluidType fluid) {
    return getData(fluid).camera();
  }

  /** Gets the still texture for the given fluid */
  public static int getColor(FluidType fluid) {
    return getData(fluid).color();
  }
}
