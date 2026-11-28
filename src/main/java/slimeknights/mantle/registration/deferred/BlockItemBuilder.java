package slimeknights.mantle.registration.deferred;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import slimeknights.mantle.item.tooltip.FixedTooltipBlockItem;
import slimeknights.mantle.item.tooltip.OptionalTooltipBlockItem;
import slimeknights.mantle.registration.RegistrationHelper;

import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * Builder for setting block items. Used in {@link BlockDeferredRegister}
 * <p>
 * Item properties need the item ID set before the item is created, use {@link RegistrationHelper#blockItemProps(Block, Item.Properties)} in block item functions.
 */
@SuppressWarnings("unused")  // API
public interface BlockItemBuilder<B> {
  /**
   * Default item properties instance for the fallback
   * @deprecated item properties hold the item ID, so sharing an instance is unsafe. Use {@link RegistrationHelper#blockItemProps(Block)}.
   */
  @Deprecated
  Item.Properties DEFAULT_ITEM_PROPERTIES = new Item.Properties();
  /** Default block item using the default properties. */
  Function<Block,BlockItem> BLOCK_ITEM = block -> new BlockItem(block, RegistrationHelper.blockItemProps(block));
  /** Default block item using the default properties. */
  Function<Block,BlockItem> OPTIONAL_TOOLTIP_ITEM = block -> new OptionalTooltipBlockItem(block, RegistrationHelper.blockItemProps(block));
  /** Default block item using the default properties. */
  Function<Block,BlockItem> FIXED_TOOLTIP_ITEM = block -> FixedTooltipBlockItem.fromBlock(block, RegistrationHelper.blockItemProps(block));

  /**
   * Creates a block item function from the given constructor and properties. The properties will have the ID set for each item.
   * @param constructor  Block item constructor
   * @param props        Item properties, shared between all items created by the function
   * @return  Block item function
   */
  static Function<Block,BlockItem> blockItem(BiFunction<Block, Item.Properties, ? extends BlockItem> constructor, Item.Properties props) {
    return block -> constructor.apply(block, RegistrationHelper.blockItemProps(block, props));
  }

  /**
   * Creates a block item function from the given constructor using new properties for each item.
   * @param constructor  Block item constructor
   * @return  Block item function
   */
  static Function<Block,BlockItem> blockItem(BiFunction<Block, Item.Properties, ? extends BlockItem> constructor) {
    return block -> constructor.apply(block, RegistrationHelper.blockItemProps(block));
  }

  /** Sets the block item for this builder. On {@link BlockDeferredRegister} sets the default block item for all future calls. */
  B blockItem(Function<? super Block,? extends BlockItem> item);

  /** Sets the block item form to {@link BlockItem}. */
  default B defaultBlockItem() {
    return blockItem(BLOCK_ITEM);
  }

  /** Sets the block item form to {@link OptionalTooltipBlockItem}. */
  default B optionalBlockTooltip() {
    return blockItem(OPTIONAL_TOOLTIP_ITEM);
  }

  /** Sets the block item form to {@link FixedTooltipBlockItem}. */
  default B fixedBlockTooltip() {
    return blockItem(FIXED_TOOLTIP_ITEM);
  }
}
