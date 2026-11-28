package slimeknights.mantle.item.tooltip;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.function.Consumer;

/**
 * Item with automatic optional tooltip support.
 * @see OptionalTooltipItem#addOptionalTooltip(ItemStack, Consumer)
 * @see FixedTooltipItem
 * @see OptionalTooltipBlockItem
 * @deprecated use {@link slimeknights.mantle.registration.deferred.ItemDeferredRegister#registerOptionalTooltip(String, Properties)} or {@link OptionalTooltipItem}
 */
@Deprecated(forRemoval = true)
public class TooltipItem extends Item {
  public TooltipItem(Properties properties) {
    super(properties);
  }

  @Override
  public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
    OptionalTooltipItem.addOptionalTooltip(stack, tooltip);
    super.appendHoverText(stack, context, display, tooltip, flagIn);
  }
}
