package slimeknights.mantle.block;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.Transformable;

import java.util.function.Supplier;

/**
 * Log block that can be stripped.
 * Axe stripping is data driven through the {@code neoforge:transformables} data map, use {@link #addStripping(DataMapProvider.Builder, String)} in a data map provider to generate the entries.
 */
public class StrippableLogBlock extends RotatedPillarBlock {
  private final Supplier<? extends Block> stripped;
  public StrippableLogBlock(Supplier<? extends Block> stripped, Properties properties) {
    super(properties);
    this.stripped = stripped;
  }

  /** Gets the stripped form of this log */
  public Block getStripped() {
    return stripped.get();
  }

  /**
   * Adds axe stripping data map entries for all strippable logs registered under the given namespace
   * @param builder    Builder for {@link net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps#TRANSFORMABLES}
   * @param namespace  Namespace of blocks to add
   */
  public static void addStripping(DataMapProvider.Builder<Transformable, Block> builder, String namespace) {
    for (Block block : BuiltInRegistries.BLOCK) {
      if (block instanceof StrippableLogBlock log && namespace.equals(BuiltInRegistries.BLOCK.getKey(block).getNamespace())) {
        builder.add(block.builtInRegistryHolder(), Transformable.stripping(block, log.getStripped()), false);
      }
    }
  }
}
