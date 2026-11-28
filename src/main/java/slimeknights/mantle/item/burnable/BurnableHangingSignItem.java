package slimeknights.mantle.item.burnable;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.HangingSignItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;

/**
 * Hanging sign item with a burn time. Used in {@link slimeknights.mantle.registration.object.WoodBlockObject} registration.
 * @see BurnableBlockItem
 * @see BurnableSignItem
 */
public class BurnableHangingSignItem extends HangingSignItem {
  public BurnableHangingSignItem(Properties properties, Block hangingBlock, Block wallBlock, ResourceKey<ContextIntProvider> burnTime) {
    super(hangingBlock, wallBlock, properties.cookingFuel(burnTime));
  }

  public BurnableHangingSignItem(Properties properties, Block hangingBlock, Block wallBlock, int burnTime) {
    this(properties, hangingBlock, wallBlock, BurnableBlockItem.cookingTime(burnTime));
  }
}
