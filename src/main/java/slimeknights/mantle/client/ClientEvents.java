package slimeknights.mantle.client;

import net.minecraft.ChatFormatting;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.client.ClientHooks;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterBlockStateModels;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.block.GaugeBlock;
import slimeknights.mantle.client.book.BookLoader;
import slimeknights.mantle.client.book.repository.FileRepository;
import slimeknights.mantle.client.book.structure.StructureGuiRenderer;
import slimeknights.mantle.client.model.FallbackModelLoader;
import slimeknights.mantle.client.model.FluidContainerModel;
import slimeknights.mantle.client.model.CustomDataItemKey;
import slimeknights.mantle.client.model.ItemKey;
import slimeknights.mantle.client.model.ItemKeyModel;
import slimeknights.mantle.client.model.RetexturedModel;
import slimeknights.mantle.client.model.TextureColorHelper;
import slimeknights.mantle.client.model.TextureMapManager;
import slimeknights.mantle.client.model.connected.ConnectedModel;
import slimeknights.mantle.client.model.util.ColoredBlockModel;
import slimeknights.mantle.client.model.util.MantleItemLayerModel;
import slimeknights.mantle.client.model.util.ModelHelper;
import slimeknights.mantle.client.render.FluidModel;
import slimeknights.mantle.client.render.RenderItem;
import slimeknights.mantle.command.client.MantleClientCommand;
import slimeknights.mantle.datagen.MantleTags;
import slimeknights.mantle.datagen.client.MantleFluidBlockstateModelProvider;
import slimeknights.mantle.datagen.client.MantleFluidBucketModelProvider;
import slimeknights.mantle.datagen.client.MantleFluidTextureProvider;
import slimeknights.mantle.datagen.client.MantleFluidTooltipProvider;
import slimeknights.mantle.datagen.client.MantleSpriteSourceProvider;
import slimeknights.mantle.fluid.MantleFluids;
import slimeknights.mantle.fluid.texture.ClientPotionFluidType;
import slimeknights.mantle.fluid.texture.ClientTextureFluidType;
import slimeknights.mantle.fluid.texture.FluidTextureCameraProvider;
import slimeknights.mantle.fluid.texture.FluidTextureManager;
import slimeknights.mantle.fluid.tooltip.FluidTooltipHandler;
import slimeknights.mantle.registration.object.FluidObject;
import slimeknights.mantle.util.OffhandCooldownTracker;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = Mantle.modId, value = Dist.CLIENT)
public class ClientEvents {
  /* Attack indicator sprites, copied from {@link Hud} as they are private there */
  private static final Identifier CROSSHAIR_ATTACK_INDICATOR_BACKGROUND_SPRITE = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_background");
  private static final Identifier CROSSHAIR_ATTACK_INDICATOR_PROGRESS_SPRITE = Identifier.withDefaultNamespace("hud/crosshair_attack_indicator_progress");
  private static final Identifier HOTBAR_ATTACK_INDICATOR_BACKGROUND_SPRITE = Identifier.withDefaultNamespace("hud/hotbar_attack_indicator_background");
  private static final Identifier HOTBAR_ATTACK_INDICATOR_PROGRESS_SPRITE = Identifier.withDefaultNamespace("hud/hotbar_attack_indicator_progress");

  @SubscribeEvent
  static void registerListeners(AddClientReloadListenersEvent event) {
    event.addListener(Mantle.getResource("model_helper"), ModelHelper.LISTENER);
    event.addListener(Mantle.getResource("books"), new BookLoader());
    ResourceColorManager.init(event);
    FluidTooltipHandler.init(event);
    FluidTextureManager.init(event);
    event.addListener(Mantle.getResource("block_fluids"), FluidModel.REGISTRY);
    event.addListener(Mantle.getResource("item_lists"), RenderItem.REGISTRY);
    event.addListener(Mantle.getResource("texture_colors"), TextureColorHelper.RELOAD_LISTENER);
    event.addListener(Mantle.getResource("texture_maps"), TextureMapManager.INSTANCE);
  }

  @SubscribeEvent
  static void clientSetup(FMLClientSetupEvent event) {
    // sign wood types no longer need registering with Sheets, the sign models pick up the textures
    BookLoader.registerBook(Mantle.getResource("test"), new FileRepository(Mantle.getResource("books/test")));
    ClientRecipes.init();
    MantleClientCommand.init();
    NeoForge.EVENT_BUS.register(new ExtraHeartRenderHandler());
    // honey no longer needs a render layer set, fluid models choose the layer based on the texture transparency
  }

  /** Registers all client side data providers */
  @SubscribeEvent
  static void gatherData(final GatherDataEvent.Client event) {
    PackOutput packOutput = event.getGenerator().getPackOutput();
    event.addProvider(new MantleFluidTooltipProvider(packOutput));
    MantleFluidTextureProvider textures = event.addProvider(new MantleFluidTextureProvider(packOutput));
    event.addProvider(new FluidTextureCameraProvider(packOutput, event.getResourceManager(PackType.CLIENT_RESOURCES), textures));
    event.createProvider(MantleSpriteSourceProvider::new);
    event.addProvider(new MantleFluidBlockstateModelProvider(packOutput));
    event.addProvider(new MantleFluidBucketModelProvider(packOutput));
  }

  @SubscribeEvent
  static void registerModelLoaders(ModelEvent.RegisterLoaders event) {
    // standard models - useful in resource packs for any model
    event.register(ConnectedModel.ID, ConnectedModel.LOADER);
    event.register(MantleItemLayerModel.ID, MantleItemLayerModel.LOADER);
    event.register(ColoredBlockModel.ID, ColoredBlockModel.LOADER);
    event.register(FallbackModelLoader.ID, FallbackModelLoader.INSTANCE);

    // NBT dynamic models - require specific data defined in the block/item to use
    event.register(ItemKeyModel.ID, ItemKeyModel.LOADER);
    ItemKey.LOADER.register(Mantle.getResource("custom_data"), CustomDataItemKey.LOADER);
    event.register(RetexturedModel.ID, RetexturedModel.LOADER);
    event.register(FluidContainerModel.ID, FluidContainerModel.LOADER);
  }

  /** Registers the dynamic block state model types, used by block state JSON in place of a plain model reference */
  @SubscribeEvent
  static void registerBlockStateModels(RegisterBlockStateModels event) {
    event.registerModel(RetexturedModel.ID, RetexturedModel.BlockStateUnbaked.MAP_CODEC);
    event.registerModel(ConnectedModel.ID, ConnectedModel.BlockStateUnbaked.MAP_CODEC);
  }

  /** Registers the dynamic client item model types, used by client item JSON */
  @SubscribeEvent
  static void registerItemModels(RegisterItemModelsEvent event) {
    event.register(RetexturedModel.ID, RetexturedModel.ItemUnbaked.MAP_CODEC);
    event.register(FluidContainerModel.ID, FluidContainerModel.ItemUnbaked.MAP_CODEC);
    event.register(ItemKeyModel.ID, ItemKeyModel.ItemUnbaked.MAP_CODEC);
  }

  @SubscribeEvent
  static void registerPictureInPicture(RegisterPictureInPictureRenderersEvent event) {
    event.register(StructureGuiRenderer.State.class, StructureGuiRenderer::new);
  }

  /** Registers the texture extension for the given fluid */
  private static void textureExtension(RegisterClientExtensionsEvent event, FluidObject<?> fluid) {
    if (fluid.isBound()) {
      FluidType type = fluid.getType();
      event.registerFluidType(new ClientTextureFluidType(type), type);
    }
  }

  @SubscribeEvent
  static void registerClientExtensions(RegisterClientExtensionsEvent event) {
    if (MantleFluids.potion.isBound()) {
      FluidType type = MantleFluids.potion.getType();
      event.registerFluidType(new ClientPotionFluidType(type), type);
    }
    textureExtension(event, MantleFluids.powderSnow);
    textureExtension(event, MantleFluids.honey);
    textureExtension(event, MantleFluids.beetrootSoup);
    textureExtension(event, MantleFluids.mushroomStew);
    textureExtension(event, MantleFluids.rabbitStew);
  }

  // TODO 26.3: the potion bucket color used to be an item color handler. Item colors are now tint sources in the client item definition,
  // so the potion bucket item definition (assets/mantle/items/potion_bucket.json) needs a "minecraft:potion" tint on the fluid layer.

  /** Renders the offhand attack indicator. Based on {@link Hud}'s crosshair and hotbar attack indicators */
  @SubscribeEvent
  static void renderOffhandAttackIndicator(RenderGuiLayerEvent.Post event) {
    // must have a player, not be in spectator, and have the indicator enabled
    Minecraft minecraft = Minecraft.getInstance();
    Options settings = minecraft.options;
    AttackIndicatorStatus indicator = settings.attackIndicator().get();
    if (minecraft.gui.hud.isHidden() || minecraft.player == null || minecraft.gameMode == null || minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR || indicator == AttackIndicatorStatus.OFF) {
      return;
    }

    // only care about hotbar and crosshair
    Identifier name = event.getName();
    // will be true for hotbar, false for crosshair
    boolean isHotbar = VanillaGuiLayers.HOTBAR.equals(name);
    if (!isHotbar && !VanillaGuiLayers.CROSSHAIR.equals(name)) {
      return;
    }

    // fetch the current cooldown
    OffhandCooldownTracker tracker = OffhandCooldownTracker.get(minecraft.player);
    float cooldown = tracker.getCooldown();
    if (cooldown >= 1.0f) {
      return;
    }

    // show attack indicator
    GuiGraphicsExtractor graphics = event.getGuiGraphics();
    switch (indicator) {
      case CROSSHAIR:
        if (!isHotbar && minecraft.options.getCameraType().isFirstPerson()) {
          if (!minecraft.gui.hud.getDebugOverlay().showDebugScreen() || minecraft.player.isReducedDebugInfo() || settings.reducedDebugInfo().get()) {
            // mostly cloned from vanilla attack indicator, the crosshair pipeline handles the inverted blending
            int scaledHeight = graphics.guiHeight();
            // integer division makes this a pain to line up, there might be a simplier version of this formula, but I cannot think of one
            int y = (scaledHeight / 2) - 14 + (2 * (scaledHeight % 2));
            int x = graphics.guiWidth() / 2 - 8;
            int width = (int)(cooldown * 17.0F);
            graphics.blitSprite(RenderPipelines.CROSSHAIR, CROSSHAIR_ATTACK_INDICATOR_BACKGROUND_SPRITE, x, y, 16, 4);
            graphics.blitSprite(RenderPipelines.CROSSHAIR, CROSSHAIR_ATTACK_INDICATOR_PROGRESS_SPRITE, 16, 4, 0, 0, x, y, width, 4);
          }
        }
        break;
      case HOTBAR:
        if (isHotbar && minecraft.getCameraEntity() == minecraft.player) {
          int centerWidth = graphics.guiWidth() / 2;
          int y = graphics.guiHeight() - 20;
          int x;
          // opposite of the vanilla hand location, extra bit to offset past the offhand slot
          if (minecraft.player.getMainArm() == HumanoidArm.RIGHT) {
            x = centerWidth - 91 - 22 - 32;
          } else {
            x = centerWidth + 91 + 6 + 32;
          }
          int height = (int)(cooldown * 19.0F);
          graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_ATTACK_INDICATOR_BACKGROUND_SPRITE, x, y, 18, 18);
          graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR_ATTACK_INDICATOR_PROGRESS_SPRITE, 18, 18, 0, 18 - height, x, y + 18 - height, 18, height);
        }
        break;
    }
  }



  /** Renders the tooltip when targeting the gauge block */
  @SubscribeEvent
  static void renderGaugeTooltip(RenderGuiLayerEvent.Post event) {
    // those RLs are passed into the event constructor, so instance comparison should be fine
    if (!VanillaGuiLayers.CROSSHAIR.equals(event.getName())) {
      return;
    }
    // must not be in a screen, though chat is fine
    Minecraft minecraft = Minecraft.getInstance();
    Screen screen = minecraft.gui.screen();
    if (minecraft.gui.hud.isHidden() || screen != null && screen.getClass() != ChatScreen.class) {
      return;
    }
    // must have a hit result
    if (minecraft.level == null || minecraft.hitResult == null || minecraft.hitResult.getType() != HitResult.Type.BLOCK) {
      return;
    }
    BlockHitResult blockHit = (BlockHitResult) minecraft.hitResult;
    BlockPos pos = blockHit.getBlockPos();

    // must be targeting a gauge
    BlockState targeted = minecraft.level.getBlockState(blockHit.getBlockPos());
    if (!targeted.is(MantleTags.Blocks.GAUGES)) {
      return;
    }
    BlockState fluidBlock = targeted;
    BlockPos fluidPos = pos;
    Direction side = blockHit.getDirection();
    if (targeted.is(MantleTags.Blocks.ATTACHED_GAUGES)) {
      if (targeted.hasProperty(BlockStateProperties.FACING)) {
        side = targeted.getValue(BlockStateProperties.FACING);
      }
      fluidPos = pos.relative(side.getOpposite());
      fluidBlock = minecraft.level.getBlockState(fluidPos);
    } else {
      side = blockHit.getDirection();
    }
    // targeted block must not be blacklisted
    if (fluidBlock.is(MantleTags.Blocks.GAUGE_BLACKLIST)) {
      return;
    }
    // block entity must have a fluid handler
    ResourceHandler<FluidResource> handler = minecraft.level.getCapability(Capabilities.Fluid.BLOCK, fluidPos, side);
    if (handler == null || handler.size() <= 0) {
      return;
    }
    // if the fluid is empty, just render the capacity
    FluidResource resource = handler.getResource(0);
    int capacity = handler.getCapacityAsInt(0, resource);
    List<Component> tooltip;
    if (resource.isEmpty()) {
      tooltip = List.of(GaugeBlock.formatCapacity(capacity));
    } else if (fluidBlock.is(MantleTags.Blocks.HIDES_GAUGE_AMOUNT)) {
      // in the tag, don't show capacity
      Identifier id = BuiltInRegistries.FLUID.getKey(resource.getFluid());
      tooltip = new ArrayList<>(3);
      tooltip.add(resource.getHoverName());
      FluidTooltipHandler.appendAdvanced(id, tooltip);
      tooltip.add(GaugeBlock.formatCapacity(capacity).withStyle(ChatFormatting.GRAY));
      tooltip.add(FluidTooltipHandler.formatModName(id));
    } else {
      // render full fluid tooltip
      FluidStack fluid = resource.toStack(handler.getAmountAsInt(0));
      tooltip = FluidTooltipHandler.getFluidTooltip(fluid);
    }

    // deferred tooltips are only drawn by screens, so draw it now on top of the rest of the HUD
    GuiGraphicsExtractor graphics = event.getGuiGraphics();
    int x = graphics.guiWidth() / 2;
    int y = graphics.guiHeight() / 2;
    List<ClientTooltipComponent> components = ClientHooks.gatherTooltipComponents(ItemStack.EMPTY, tooltip, x, graphics.guiWidth(), graphics.guiHeight(), minecraft.font);
    graphics.nextStratum();
    graphics.tooltip(minecraft.font, components, x, y, DefaultTooltipPositioner.INSTANCE, null, false);
  }
}
