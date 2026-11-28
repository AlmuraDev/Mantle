package slimeknights.mantle.item;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;
import slimeknights.mantle.util.RetexturedHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Block item for {@link slimeknights.mantle.block.RetexturedBlock}, showing the texture block in the tooltip.
 * Blocks no longer add tooltips themselves, so this replaces the tooltip previously added by the block.
 */
public class RetexturedBlockItem extends BlockItem {
  public RetexturedBlockItem(Block block, Properties properties) {
    super(block, properties);
  }

  @Override
  public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
    super.appendHoverText(stack, context, display, tooltip, flag);
    List<Component> lines = new ArrayList<>();
    RetexturedHelper.addTooltip(stack, lines, flag);
    lines.forEach(tooltip);
  }
}
