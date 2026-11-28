package slimeknights.mantle.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;

import java.util.function.Supplier;

/** Log block that can be stripped */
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

  // TODO 26.3: axe stripping is now data driven through the neoforge:transformables data map, which no longer calls getToolModifiedState for axes.
  // Logs using this block need a Transformable.stripping(log, stripped) data map entry, generated through a data map provider.
}
