package slimeknights.mantle.item.burnable;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;

/**
 * Sign item with a burn time. Used in {@link slimeknights.mantle.registration.object.WoodBlockObject} registration.
 * Vanilla removed the sign item class, signs are now a standing and wall block item with the sign text components, which this sets on the properties.
 * @see BurnableBlockItem
 * @see BurnableHangingSignItem
 */
public class BurnableSignItem extends StandingAndWallBlockItem {
  public BurnableSignItem(Properties properties, Block floorBlock, Block wallBlock, ResourceKey<ContextIntProvider> burnTime) {
    super(floorBlock, wallBlock, Direction.DOWN, properties.signText().cookingFuel(burnTime));
  }

  public BurnableSignItem(Properties properties, Block floorBlock, Block wallBlock, int burnTime) {
    this(properties, floorBlock, wallBlock, BurnableBlockItem.cookingTime(burnTime));
  }
}
