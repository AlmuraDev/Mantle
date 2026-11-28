package slimeknights.mantle.item.burnable;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProviders;
import slimeknights.mantle.Mantle;

/**
 * Block item with a burn time. Used in {@link slimeknights.mantle.registration.object.WoodBlockObject} registration.
 * Burn times are now set through the {@link net.minecraft.core.component.DataComponents#COOKING_FUEL} component, which this sets on the properties.
 * @see BurnableSignItem
 * @see BurnableHangingSignItem
 * @see BurnableTallBlockItem
 */
public class BurnableBlockItem extends BlockItem {
  public BurnableBlockItem(Block block, Properties properties, ResourceKey<ContextIntProvider> burnTime) {
    super(block, properties.cookingFuel(burnTime));
  }

  public BurnableBlockItem(Block block, Properties properties, int burnTime) {
    this(block, properties, cookingTime(burnTime));
  }

  /**
   * Gets the vanilla cooking time provider for the given burn time.
   * Burn times are data driven through the {@link net.minecraft.core.registries.Registries#CONTEXT_INT_PROVIDER} registry, so only the vanilla values are available here.
   * @param burnTime  Burn time in ticks
   * @return  Provider key with that burn time, or the closest smaller one if no exact match exists
   */
  public static ResourceKey<ContextIntProvider> cookingTime(int burnTime) {
    return switch (burnTime) {
      case 50 -> ContextIntProviders.COOKING_TIME_BAMBOO;
      case 67 -> ContextIntProviders.COOKING_TIME_WOOL_CARPETS;
      case 100 -> ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL;
      case 150 -> ContextIntProviders.COOKING_TIME_WOOD_SLABS;
      case 200 -> ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE;
      case 300 -> ContextIntProviders.COOKING_TIME_WOOD_BLOCKS;
      case 800 -> ContextIntProviders.COOKING_TIME_HANGING_SIGNS;
      case 1200 -> ContextIntProviders.COOKING_TIME_BOATS;
      case 1600 -> ContextIntProviders.COOKING_TIME_COAL;
      case 2400 -> ContextIntProviders.COOKING_TIME_BLAZE_ROD;
      case 16000 -> ContextIntProviders.COOKING_TIME_COAL_BLOCK;
      case 20000 -> ContextIntProviders.COOKING_TIME_LAVA_BUCKET;
      default -> {
        Mantle.logger.warn("No vanilla cooking time provider for burn time {}, using the closest smaller value", burnTime);
        if (burnTime < 67)    yield ContextIntProviders.COOKING_TIME_BAMBOO;
        if (burnTime < 100)   yield ContextIntProviders.COOKING_TIME_WOOL_CARPETS;
        if (burnTime < 150)   yield ContextIntProviders.COOKING_TIME_WOOD_ITEMS_EXTRA_SMALL;
        if (burnTime < 200)   yield ContextIntProviders.COOKING_TIME_WOOD_SLABS;
        if (burnTime < 300)   yield ContextIntProviders.COOKING_TIME_WOOD_ITEMS_LARGE;
        if (burnTime < 800)   yield ContextIntProviders.COOKING_TIME_WOOD_BLOCKS;
        if (burnTime < 1200)  yield ContextIntProviders.COOKING_TIME_HANGING_SIGNS;
        if (burnTime < 1600)  yield ContextIntProviders.COOKING_TIME_BOATS;
        if (burnTime < 2400)  yield ContextIntProviders.COOKING_TIME_COAL;
        if (burnTime < 16000) yield ContextIntProviders.COOKING_TIME_BLAZE_ROD;
        if (burnTime < 20000) yield ContextIntProviders.COOKING_TIME_COAL_BLOCK;
        yield ContextIntProviders.COOKING_TIME_LAVA_BUCKET;
      }
    };
  }
}
