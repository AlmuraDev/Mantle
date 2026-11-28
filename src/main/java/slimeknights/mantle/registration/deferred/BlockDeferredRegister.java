package slimeknights.mantle.registration.deferred;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import slimeknights.mantle.block.StrippableLogBlock;
import slimeknights.mantle.item.burnable.BurnableBlockItem;
import slimeknights.mantle.item.burnable.BurnableHangingSignItem;
import slimeknights.mantle.item.burnable.BurnableSignItem;
import slimeknights.mantle.item.burnable.BurnableTallBlockItem;
import slimeknights.mantle.registration.RegistrationHelper;
import slimeknights.mantle.registration.object.BuildingBlockObject;
import slimeknights.mantle.registration.object.EnumObject;
import slimeknights.mantle.registration.object.FenceBuildingBlockObject;
import slimeknights.mantle.registration.object.MetalItemObject;
import slimeknights.mantle.registration.object.WallBuildingBlockObject;
import slimeknights.mantle.registration.object.WoodBlockObject;
import slimeknights.mantle.registration.object.WoodBlockObject.WoodVariant;

import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * {@link DeferredRegister} for {@link Block}. Has helpers to automatically register the {@link BlockItem}.
 * <p>
 * Block and item properties must have the registry ID set before the block or item is constructed.
 * Methods taking properties set the ID automatically. Methods taking a supplier or a function of the ID expect the caller to set it,
 * see {@link RegistrationHelper#blockProps(Identifier, BlockBehaviour.Properties)} and {@link RegistrationHelper#blockItemProps(Block, Item.Properties)}.
 */
@SuppressWarnings({"WeakerAccess", "unused"})
public class BlockDeferredRegister extends EnumDeferredRegister<Block> implements BlockItemBuilder<BlockDeferredRegister> {
  private static final BlockBehaviour.Properties POTTED_PROPS = BlockBehaviour.Properties.of().instabreak().noOcclusion().pushReaction(PushReaction.POPPED);

  protected final DeferredRegister<Item> itemRegister;
  @Setter @Getter @Accessors(fluent = true)
  protected Function<? super Block,? extends BlockItem> blockItem = BLOCK_ITEM;

  public BlockDeferredRegister(String modID, DeferredRegister<Item> itemRegister) {
    super(Registries.BLOCK, modID);
    this.itemRegister = itemRegister;
  }

  public BlockDeferredRegister(String modID) {
    this(modID, DeferredRegister.create(Registries.ITEM, modID));
  }

  @Override
  public void register(IEventBus bus) {
    super.register(bus);
    itemRegister.register(bus);
  }

  @Override
  protected <I extends Block> DeferredBlock<I> createHolder(ResourceKey<? extends Registry<Block>> registryKey, Identifier key) {
    return DeferredBlock.createBlock(ResourceKey.create(registryKey, key));
  }

  @Override
  public BlockDeferredRegister blockItem(Function<? super Block,? extends BlockItem> item) {
    this.blockItem = item;
    return this;
  }


  /* Blocks with no items */

  /**
   * Registers a block with the block registry, giving it no item form.
   * @param name   Block ID
   * @param block  Block constructor from the ID. Must set the ID in the block properties.
   * @param <B>    Block class
   * @return  Block registry object
   */
  public <B extends Block> DeferredHolder<Block,B> registerNoItem(String name, Function<Identifier, ? extends B> block) {
    return super.register(name, block);
  }

  /**
   * Registers a block with the block registry
   * @param name   Block ID
   * @param block  Block supplier. Must set the ID in the block properties.
   * @param <B>    Block class
   * @return  Block registry object
   */
  public <B extends Block> DeferredHolder<Block,B> registerNoItem(String name, Supplier<? extends B> block) {
    return registerNoItem(name, id -> block.get());
  }

  /**
   * Registers a block with the block registry, setting the ID on the properties
   * @param name         Block ID
   * @param constructor  Block constructor
   * @param props        Block properties, will have the ID set
   * @param <B>          Block class
   * @return  Block registry object
   */
  public <B extends Block> DeferredHolder<Block,B> registerNoItem(String name, Function<BlockBehaviour.Properties, ? extends B> constructor, BlockBehaviour.Properties props) {
    return registerNoItem(name, id -> constructor.apply(RegistrationHelper.blockProps(id, props)));
  }

  /**
   * Registers a block with the block registry
   * @param name   Block ID
   * @param props  Block properties
   * @return  Block registry object
   */
  public DeferredHolder<Block,Block> registerNoItem(String name, BlockBehaviour.Properties props) {
    return registerNoItem(name, Block::new, props);
  }


  /* Standard blocks with items */

  /**
   * Registers a block with the block registry, using the function for the BlockItem
   * @param name   Block ID
   * @param block  Block constructor from the ID. Must set the ID in the block properties.
   * @param item   Function to create a BlockItem, see {@link RegistrationHelper#blockItemProps(Block, Item.Properties)}
   * @param <B>    Block class
   * @return  Block item registry object pair
   */
  @SuppressWarnings("unchecked")
  public <B extends Block> DeferredBlock<B> register(String name, Function<Identifier, ? extends B> block, Function<? super B, ? extends BlockItem> item) {
    // need to leave super.register alone as the no-item one
    DeferredBlock<B> holder = (DeferredBlock<B>) registerNoItem(name, block);
    itemRegister.register(name, id -> item.apply(holder.get()));
    return holder;
  }

  /**
   * Registers a block with the block registry, using the default block item.
   * @param name   Block ID
   * @param block  Block constructor from the ID. Must set the ID in the block properties.
   * @param <B>    Block class
   * @return  Block item registry object pair
   */
  @Override
  public <B extends Block> DeferredBlock<B> register(String name, Function<Identifier, ? extends B> block) {
    return register(name, block, blockItem);
  }

  /**
   * Registers a block with the block registry, using the function for the BlockItem
   * @param name   Block ID
   * @param block  Block supplier. Must set the ID in the block properties.
   * @param item   Function to create a BlockItem from a Block
   * @param <B>    Block class
   * @return  Block item registry object pair
   */
  public <B extends Block> DeferredBlock<B> register(String name, Supplier<? extends B> block, Function<? super B, ? extends BlockItem> item) {
    return register(name, id -> block.get(), item);
  }

  /**
   * Registers a block with the block registry, using the default block item.
   * @param name   Block ID
   * @param block  Block supplier. Must set the ID in the block properties.
   * @param <B>    Block class
   * @return  Block item registry object pair
   */
  @Override
  public <B extends Block> DeferredBlock<B> register(String name, Supplier<? extends B> block) {
    return register(name, block, blockItem);
  }

  /**
   * Registers a block with the block registry, setting the ID on the properties and using the function for the BlockItem
   * @param name         Block ID
   * @param constructor  Block constructor
   * @param blockProps   Block properties, will have the ID set
   * @param item         Function to create a BlockItem from a Block
   * @param <B>          Block class
   * @return  Block item registry object pair
   */
  public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> constructor, BlockBehaviour.Properties blockProps, Function<? super B, ? extends BlockItem> item) {
    return register(name, id -> constructor.apply(RegistrationHelper.blockProps(id, blockProps)), item);
  }

  /**
   * Registers a block with the block registry, setting the ID on the properties and using the default block item
   * @param name         Block ID
   * @param constructor  Block constructor
   * @param blockProps   Block properties, will have the ID set
   * @param <B>          Block class
   * @return  Block item registry object pair
   */
  public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockBehaviour.Properties, ? extends B> constructor, BlockBehaviour.Properties blockProps) {
    return registerBlock(name, constructor, blockProps, blockItem);
  }

  /**
   * Registers a block with the block registry, using the function for the BlockItem
   * @param name        Block ID
   * @param blockProps  Block properties
   * @param item        Function to create a BlockItem from a Block
   * @return  Block item registry object pair
   */
  public DeferredBlock<Block> register(String name, BlockBehaviour.Properties blockProps, Function<? super Block, ? extends BlockItem> item) {
    return registerBlock(name, Block::new, blockProps, item);
  }

  /**
   * Registers a block with the block registry, using the default block properties.
   * @param name        Block ID
   * @param blockProps  Block properties
   * @return  Block item registry object pair
   */
  public DeferredBlock<Block> register(String name, BlockBehaviour.Properties blockProps) {
    return register(name, blockProps, blockItem);
  }


  /* Building blocks */

  /**
   * Registers a building block with slabs and stairs, using a custom main block and block item.
   * @param name        Block name
   * @param properties  Properties for all blocks
   */
  public BuildingBlockBuilder registerBuilding(String name, BlockBehaviour.Properties properties) {
    return new BuildingBlockBuilder(name, properties);
  }

  /**
   * Registers a new wood object
   * @param name             Name of the wood object
   * @param behaviorCreator  Logic to create the behavior
   * @param flammable        If true, this wood type is flammable
   * @return Wood object
   */
  public WoodBlockObject registerWood(String name, Function<WoodVariant,BlockBehaviour.Properties> behaviorCreator, boolean flammable) {
    BlockSetType setType = new BlockSetType(resourceName(name));
    WoodType woodType = new WoodType(resourceName(name), setType);
    BlockSetType.register(setType);
    RegistrationHelper.registerWoodType(woodType);
    // item properties are mutable and hold the ID, so each item gets its own
    Supplier<Item.Properties> itemProps = Item.Properties::new;

    // many of these are already burnable via tags, but simplier to set them all here
    Function<Integer, Function<? super Block, ? extends BlockItem>> burnableItem;
    Function<? super Block, ? extends BlockItem> burnableTallItem;
    BiFunction<? super Block, ? super Block, ? extends BlockItem> burnableSignItem;
    BiFunction<? super Block, ? super Block, ? extends BlockItem> burnableHangingSignItem;
    Supplier<Item.Properties> signProps = () -> new Item.Properties().stacksTo(16);
    if (flammable) {
      burnableItem     = burnTime -> block -> new BurnableBlockItem(block, RegistrationHelper.blockItemProps(block, itemProps.get()), burnTime);
      burnableTallItem = block -> new BurnableTallBlockItem(block, RegistrationHelper.blockItemProps(block, itemProps.get()), 200);
      burnableSignItem = (standing, wall) -> new BurnableSignItem(RegistrationHelper.blockItemProps(standing, signProps.get()), standing, wall, 200);
      burnableHangingSignItem = (standing, wall) -> new BurnableHangingSignItem(RegistrationHelper.blockItemProps(standing, signProps.get()), standing, wall, 200);
    } else {
      Function<? super Block, ? extends BlockItem> defaultItemBlock = block -> new BlockItem(block, RegistrationHelper.blockItemProps(block, itemProps.get()));
      burnableItem = burnTime -> defaultItemBlock;
      burnableTallItem = block -> new DoubleHighBlockItem(block, RegistrationHelper.blockItemProps(block, itemProps.get()));
      burnableSignItem = (standing, wall) -> new StandingAndWallBlockItem(standing, wall, Direction.DOWN, RegistrationHelper.blockItemProps(standing, signProps.get()).signText());
      burnableHangingSignItem = (standing, wall) -> new HangingSignItem(standing, wall, RegistrationHelper.blockItemProps(standing, signProps.get()).signText());
    }

    // planks
    Function<? super Block, ? extends BlockItem> burnable300 = burnableItem.apply(300);
    BlockBehaviour.Properties planksProps = behaviorCreator.apply(WoodBlockObject.WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).strength(2.0f, 3.0f);
    BuildingBlockObject planks = registerBuilding(name + "_planks", planksProps).blockItem(block -> burnableItem.apply(block instanceof SlabBlock ? 150 : 300).apply(block)).build();
    BlockBehaviour.Properties fenceProps = behaviorCreator.apply(WoodBlockObject.WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).strength(2.0f, 3.0f).forceSolidOn();
    DeferredBlock<FenceBlock> fence = registerBlock(name + "_fence", FenceBlock::new, fenceProps, burnable300);
    // logs and wood
    Function<Identifier, RotatedPillarBlock> stripped = id -> new RotatedPillarBlock(RegistrationHelper.blockProps(id, behaviorCreator.apply(WoodBlockObject.WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).strength(2.0f)));
    DeferredBlock<RotatedPillarBlock> strippedLog = register("stripped_" + name + "_log", stripped, burnable300);
    DeferredBlock<RotatedPillarBlock> strippedWood = register("stripped_" + name + "_wood", stripped, burnable300);
    DeferredBlock<RotatedPillarBlock> log = register(name + "_log", id -> new StrippableLogBlock(strippedLog, RegistrationHelper.blockProps(id, behaviorCreator.apply(WoodBlockObject.WoodVariant.LOG).instrument(NoteBlockInstrument.BASS).strength(2.0f))), burnable300);
    DeferredBlock<RotatedPillarBlock> wood = register(name + "_wood", id -> new StrippableLogBlock(strippedWood, RegistrationHelper.blockProps(id, behaviorCreator.apply(WoodBlockObject.WoodVariant.WOOD).instrument(NoteBlockInstrument.BASS).strength(2.0f))), burnable300);

    // doors
    DeferredBlock<DoorBlock> door = registerBlock(name + "_door", props -> new DoorBlock(setType, props), behaviorCreator.apply(WoodBlockObject.WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).strength(3.0F).noOcclusion().pushReaction(PushReaction.POPPED), burnableTallItem);
    DeferredBlock<TrapDoorBlock> trapdoor = registerBlock(name + "_trapdoor", props -> new TrapDoorBlock(setType, props), behaviorCreator.apply(WoodBlockObject.WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).strength(3.0F).noOcclusion().isValidSpawn(net.minecraft.world.level.block.Blocks::never), burnable300);
    DeferredBlock<FenceGateBlock> fenceGate = registerBlock(name + "_fence_gate", props -> new FenceGateBlock(woodType, props), fenceProps, burnable300);
    // redstone
    BlockBehaviour.Properties redstoneProps = behaviorCreator.apply(WoodBlockObject.WoodVariant.PLANKS).forceSolidOn().instrument(NoteBlockInstrument.BASS).noCollision().pushReaction(PushReaction.POPPED).strength(0.5F);
    DeferredBlock<PressurePlateBlock> pressurePlate = registerBlock(name + "_pressure_plate", props -> new PressurePlateBlock(setType, props), redstoneProps, burnable300);
    DeferredBlock<ButtonBlock> button = registerBlock(name + "_button", props -> new ButtonBlock(setType, 30, props), redstoneProps, burnableItem.apply(100));
    // signs
    DeferredHolder<Block,StandingSignBlock> standingSign = registerNoItem(name + "_sign", props -> new StandingSignBlock(woodType, props), behaviorCreator.apply(WoodBlockObject.WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).forceSolidOn().noCollision().strength(1.0F));
    // wall signs drop the standing sign and share its name
    DeferredHolder<Block,WallSignBlock> wallSign = registerNoItem(name + "_wall_sign", id -> new WallSignBlock(woodType, RegistrationHelper.blockProps(id, behaviorCreator.apply(WoodBlockObject.WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).forceSolidOn().noCollision().strength(1.0F)
      .overrideLootTable(standingSign.get().getLootTable()).overrideDescription(standingSign.get().getDescriptionId()))));
    DeferredHolder<Block,CeilingHangingSignBlock> hangingSign = registerNoItem(name + "_hanging_sign", props -> new CeilingHangingSignBlock(woodType, props), behaviorCreator.apply(WoodBlockObject.WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).forceSolidOn().noCollision().strength(1.0F));
    DeferredHolder<Block,WallHangingSignBlock> wallHangingSign = registerNoItem(name + "_wall_hanging_sign", id -> new WallHangingSignBlock(woodType, RegistrationHelper.blockProps(id, behaviorCreator.apply(WoodBlockObject.WoodVariant.PLANKS).instrument(NoteBlockInstrument.BASS).forceSolidOn().noCollision().strength(1.0F)
      .overrideLootTable(hangingSign.get().getLootTable()).overrideDescription(hangingSign.get().getDescriptionId()))));
    // tell mantle to inject these into the TE
    RegistrationHelper.registerSignBlock(standingSign);
    RegistrationHelper.registerSignBlock(wallSign);
    RegistrationHelper.registerHangingSignBlock(hangingSign);
    RegistrationHelper.registerHangingSignBlock(wallHangingSign);
    // sign is included automatically in asItem of the standing sign
    this.itemRegister.register(name + "_sign", () -> burnableSignItem.apply(standingSign.get(), wallSign.get()));
    this.itemRegister.register(name + "_hanging_sign", () -> burnableHangingSignItem.apply(hangingSign.get(), wallHangingSign.get()));
    // finally, return
    return new WoodBlockObject(resource(name), woodType,
                               planks, log, strippedLog, wood, strippedWood,
                               fence, fenceGate, door, trapdoor, pressurePlate, button,
                               standingSign, wallSign, hangingSign, wallHangingSign);
  }


  /* Metal */

  /** Starts a builder for registering a metal object */
  public MetalBuilder registerMetal(String name) {
    return new MetalBuilder(name);
  }


  /* Enum */

  /**
   * Registers an item with multiple variants, prefixing the name with the value name
   * @param values      Enum values to use for this block
   * @param nameGetter  Function to get the block name.
   * @param mapper      Function to get a block for the given enum value. Must set the block ID.
   * @param item        Function to get an item from the block
   * @return  EnumObject mapping between different block types
   */
  public <E extends Enum<E>> EnumObject<E,Block> registerEnum(E[] values, Function<? super E,String> nameGetter, Function<E,? extends Block> mapper, Function<? super Block, ? extends BlockItem> item) {
    return EnumObject.generate(values, value -> register(nameGetter.apply(value), () -> mapper.apply(value), item));
  }

  /**
   * Registers an item with multiple variants, prefixing the name with the value name
   * @param values      Enum values to use for this block
   * @param nameGetter  Function to get the block name.
   * @param mapper      Function to get a block for the given ID and enum value
   * @param item        Function to get an item from the block
   * @return  EnumObject mapping between different block types
   */
  public <E extends Enum<E>> EnumObject<E,Block> registerEnum(E[] values, Function<? super E,String> nameGetter, BiFunction<Identifier,E,? extends Block> mapper, Function<? super Block, ? extends BlockItem> item) {
    return EnumObject.generate(values, value -> register(nameGetter.apply(value), id -> mapper.apply(id, value), item));
  }

  /**
   * Registers an item with multiple variants, prefixing the name with the value name
   * @param values    Enum values to use for this block
   * @param name      Name of the block
   * @param mapper    Function to get a block for the given enum value. Must set the block ID.
   * @param item      Function to get an item from the block
   * @return  EnumObject mapping between different block types
   */
  public <E extends Enum<E>> EnumObject<E,Block> registerEnum(E[] values, String name, Function<E,? extends Block> mapper, Function<? super Block, ? extends BlockItem> item) {
    return registerEnum(values, suffix(name), mapper, item);
  }

  /**
   * Registers an item with multiple variants, prefixing the name with the value name
   * @param values    Enum values to use for this block
   * @param name      Name of the block
   * @param mapper    Function to get a block for the given ID and enum value
   * @param item      Function to get an item from the block
   * @return  EnumObject mapping between different block types
   */
  public <E extends Enum<E>> EnumObject<E,Block> registerEnum(E[] values, String name, BiFunction<Identifier,E,? extends Block> mapper, Function<? super Block, ? extends BlockItem> item) {
    return registerEnum(values, suffix(name), mapper, item);
  }

  /**
   * Registers a block with multiple variants, suffixing the name with the value name
   * @param name      Name of the block
   * @param values    Enum values to use for this block
   * @param mapper    Function to get a block for the given enum value. Must set the block ID.
   * @param item      Function to get an item from the block
   * @return  EnumObject mapping between different block types
   */
  public <E extends Enum<E>> EnumObject<E,Block> registerEnum(String name, E[] values, Function<E,? extends Block> mapper, Function<? super Block, ? extends BlockItem> item) {
    return registerEnum(values, prefix(name), mapper, item);
  }

  /**
   * Registers a block with multiple variants, suffixing the name with the value name
   * @param name      Name of the block
   * @param values    Enum values to use for this block
   * @param mapper    Function to get a block for the given ID and enum value
   * @param item      Function to get an item from the block
   * @return  EnumObject mapping between different block types
   */
  public <E extends Enum<E>> EnumObject<E,Block> registerEnum(String name, E[] values, BiFunction<Identifier,E,? extends Block> mapper, Function<? super Block, ? extends BlockItem> item) {
    return registerEnum(values, prefix(name), mapper, item);
  }

  /**
   * Registers a block with enum variants, but no item form
   * @param values      Enum value list.
   * @param nameGetter  Function to get the block name.
   * @param mapper      Function to map types to blocks. Must set the block ID.
   * @param <E>  Type of enum
   * @return  Enum object
   */
  public <E extends Enum<E>> EnumObject<E,Block> registerEnumNoItem(E[] values, Function<? super E,String> nameGetter, Function<E, ? extends Block> mapper) {
    return EnumObject.generate(values, value -> registerNoItem(nameGetter.apply(value), () -> mapper.apply(value)));
  }

  /**
   * Registers a block with enum variants, but no item form
   * @param values  Enum value list
   * @param name    Suffix after value name
   * @param mapper  Function to map types to blocks. Must set the block ID.
   * @param <E>  Type of enum
   * @return  Enum object
   */
  public <E extends Enum<E>> EnumObject<E, Block> registerEnumNoItem(E[] values, String name, Function<E, ? extends Block> mapper) {
    return registerEnumNoItem(values, suffix(name), mapper);
  }

  /**
   * Registers a block with enum variants, but no item form
   * @param values  Enum value list
   * @param name    Suffix after value name
   * @param mapper  Function to map types to blocks. Must set the block ID.
   * @param <E>  Type of enum
   * @return  Enum object
   */
  public <E extends Enum<E>> EnumObject<E, Block> registerEnumNoItem(String name, E[] values, Function<E, ? extends Block> mapper) {
    return registerEnumNoItem(values, prefix(name), mapper);
  }


  /* Flower pots */

  /**
   * Registers a potted form of the given block using the vanilla pot.
   * NeoForge automatically adds the potted block to the empty pot.
   * @param name  Name of the flower
   * @param block Block to put in the block
   * @return  Potted block instance
   */
  public DeferredHolder<Block,FlowerPotBlock> registerPotted(String name, Supplier<? extends Block> block) {
    return registerNoItem("potted_" + name, props -> new FlowerPotBlock(() -> (FlowerPotBlock) net.minecraft.world.level.block.Blocks.FLOWER_POT, block, props), POTTED_PROPS);
  }

  /** Registers a potted form of the given block using the vanilla pot */
  public DeferredHolder<Block,FlowerPotBlock> registerPotted(DeferredHolder<Block,? extends Block> block) {
    return registerPotted(block.getId().getPath(), block);
  }

  /** Registers a potted form of the given block using the vanilla pot with the given name getter. */
  public <E extends Enum<E> & StringRepresentable> EnumObject<E,Block> registerPottedEnum(E[] values, Function<? super E,String> nameGetter, EnumObject<E,Block> block) {
    return EnumObject.generate(values, value -> {
      Holder<Block> holder = block.getHolderOrNull(value);
      if (holder != null) {
        return registerPotted(nameGetter.apply(value), holder::value);
      }
      return null;
    });
  }

  /** Registers a potted form of the given block using the vanilla pot */
  public <E extends Enum<E> & StringRepresentable> EnumObject<E,Block> registerPottedEnum(E[] values, String name, EnumObject<E,Block> block) {
    return registerPottedEnum(values, suffix(name), block);
  }

  /** Registers a potted form of the given blocks using the vanilla pot, automatically choosing the values based on the passed object */
  public <T extends Enum<T> & StringRepresentable> EnumObject<T,Block> registerPottedEnum(String name, EnumObject<T,Block> block) {
    return registerPottedEnum(block.keys().iterator().next().getDeclaringClass().getEnumConstants(), name, block);
  }


  /* Builders */

  /**
   * Builder for creating a building block object.
   * Not used for wood, see {@link #registerWood(String, Function, boolean)}
   */
  @Accessors(fluent = true)
  @Setter
  public class BuildingBlockBuilder implements BlockItemBuilder<BuildingBlockBuilder> {
    private final String name;
    /** Default block properties, will have the ID set for each block */
    private final BlockBehaviour.Properties properties;
    private Function<BlockBehaviour.Properties,Block> block = Block::new;
    private Function<BlockBehaviour.Properties,SlabBlock> slab = SlabBlock::new;
    private BiFunction<BlockState,BlockBehaviour.Properties,StairBlock> stairs = StairBlock::new;
    private Function<? super Block, ? extends BlockItem> blockItem = BlockDeferredRegister.this.blockItem;

    protected BuildingBlockBuilder(String name, BlockBehaviour.Properties properties) {
      this.name = name;
      this.properties = properties;
    }

    @Override
    public BuildingBlockBuilder blockItem(Function<? super Block,? extends BlockItem> item) {
      this.blockItem = item;
      return this;
    }

    /** Registers the standard object */
    public BuildingBlockObject build() {
      DeferredBlock<Block> blockObj = registerBlock(name, block, properties, blockItem);
      return new BuildingBlockObject(blockObj,
        registerBlock(name + "_slab", slab, properties, blockItem),
        registerBlock(name + "_stairs", props -> stairs.apply(blockObj.get().defaultBlockState(), props), properties, blockItem)
      );
    }

    /** Registers an object with a wall */
    public WallBuildingBlockObject wall(Function<BlockBehaviour.Properties,WallBlock> wall) {
      return new WallBuildingBlockObject(build(), registerBlock(name + "_wall", wall, properties, blockItem));
    }

    /** Registers an object with a wall with the default constructor */
    public WallBuildingBlockObject wall() {
      return wall(WallBlock::new);
    }

    /** Registers an object with a fence */
    public FenceBuildingBlockObject fence(Function<BlockBehaviour.Properties,FenceBlock> fence) {
      return new FenceBuildingBlockObject(build(), registerBlock(name + "_fence", fence, properties, blockItem));
    }

    /** Registers an object with a fence with the default constructor */
    public FenceBuildingBlockObject fence() {
      return fence(FenceBlock::new);
    }
  }

  /** Builder for creating a metal item object. */
  @Accessors(fluent = true)
  @CanIgnoreReturnValue
  @Setter
  public class MetalBuilder implements BlockItemBuilder<MetalBuilder> {
    /** Prefix for registry names */
    private final String name;
    /** Name of the common tag for this object. */
    private String tag;
    /** Constructor for the block item */
    private Function<? super Block,? extends BlockItem> blockItem = BlockDeferredRegister.this.blockItem;
    /** Constructor for the ingot, from the item ID */
    private Function<Identifier,Item> ingot;
    /** Constructor for the nugget, from the item ID */
    private Function<Identifier,Item> nugget;

    protected MetalBuilder(String name) {
      this.name = name;
      this.tag = name;
      this.ingot = id -> new Item(RegistrationHelper.itemProps(id, new Item.Properties()));
      this.nugget = id -> new Item(RegistrationHelper.itemProps(id, new Item.Properties()));
    }

    @Override
    public MetalBuilder blockItem(Function<? super Block,? extends BlockItem> item) {
      this.blockItem = item;
      return this;
    }

    /** Sets the ingot supplier. The supplier must set the item ID in its properties. */
    public MetalBuilder ingot(Supplier<Item> ingot) {
      this.ingot = id -> ingot.get();
      return this;
    }

    /** Sets the ingot properties */
    public MetalBuilder ingot(Item.Properties properties) {
      this.ingot = id -> new Item(RegistrationHelper.itemProps(id, properties));
      return this;
    }

    /** Sets the nugget supplier. The supplier must set the item ID in its properties. */
    public MetalBuilder nugget(Supplier<Item> nugget) {
      this.nugget = id -> nugget.get();
      return this;
    }

    /** Sets the nugget properties */
    public MetalBuilder nugget(Item.Properties properties) {
      this.nugget = id -> new Item(RegistrationHelper.itemProps(id, properties));
      return this;
    }

    /** Sets the ingot and nugget. The supplier must set the item ID in its properties. */
    public MetalBuilder ingotNugget(Supplier<Item> supplier) {
      return ingot(supplier).nugget(supplier);
    }

    /** Sets the ingot and nugget */
    public MetalBuilder ingotNugget(Item.Properties properties) {
      return ingot(properties).nugget(properties);
    }

    /** Completes the builder with the block constructor. The supplier must set the block ID in its properties. */
    public MetalItemObject block(Supplier<Block> block) {
      return block(id -> block.get());
    }

    /** Completes the builder with the block constructor from the block ID */
    public MetalItemObject block(Function<Identifier,Block> block) {
      return new MetalItemObject(tag,
        register(name + "_block", block, blockItem),
        itemRegister.register(name + "_ingot", ingot),
        itemRegister.register(name + "_nugget", nugget)
      );
    }

    /** Completes the builder with the block properties */
    public MetalItemObject block(BlockBehaviour.Properties properties) {
      return block(id -> new Block(RegistrationHelper.blockProps(id, properties)));
    }
  }
}
