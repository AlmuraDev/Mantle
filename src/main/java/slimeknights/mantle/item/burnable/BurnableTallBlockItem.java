package slimeknights.mantle.item.burnable;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;

/**
 * Tall block item with a burn time, used for doors. Used in {@link slimeknights.mantle.registration.object.WoodBlockObject} registration.
 * @see BurnableBlockItem
 */
public class BurnableTallBlockItem extends DoubleHighBlockItem {
  public BurnableTallBlockItem(Block block, Properties builder, ResourceKey<ContextIntProvider> burnTime) {
    super(block, builder.cookingFuel(burnTime));
  }

  public BurnableTallBlockItem(Block block, Properties builder, int burnTime) {
    this(block, builder, BurnableBlockItem.cookingTime(burnTime));
  }
}
