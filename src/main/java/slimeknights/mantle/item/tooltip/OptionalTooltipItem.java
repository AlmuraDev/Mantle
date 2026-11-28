package slimeknights.mantle.item.tooltip;

import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import slimeknights.mantle.util.TranslationHelper;

import java.util.function.Consumer;

/**
 * Item with automatic optional tooltip support.
 * @see #addOptionalTooltip(ItemStack, Consumer)
 * @see FixedTooltipItem
 * @see StackTooltipItem
 * @see OptionalTooltipBlockItem
 */
public class OptionalTooltipItem extends Item {
  public OptionalTooltipItem(Properties properties) {
    super(properties);
  }

  /**
   * Adds the localized tooltip for the stack if present, using the item translation key with the suffix ".tooltip" and splitting on newlines.
   * @param stack    Stack
   * @param tooltip  Tooltip consumer
   */
  public static void addOptionalTooltip(ItemStack stack, Consumer<Component> tooltip) {
    addOptionalTooltip(stack.getItem().getDescriptionId() + ".tooltip", tooltip);
  }

  /**
   * Adds the localized tooltip if present, splitting on newlines.
   * @param key      Translation key
   * @param tooltip  Tooltip consumer
   */
  public static void addOptionalTooltip(String key, Consumer<Component> tooltip) {
    if (TranslationHelper.canTranslate(key)) {
      for (String line : Language.getInstance().getOrDefault(key).split("\n")) {
        tooltip.accept(Component.literal(line).withStyle(ChatFormatting.GRAY));
      }
    }
  }

  @Override
  public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flagIn) {
    OptionalTooltipItem.addOptionalTooltip(stack, tooltip);
    super.appendHoverText(stack, context, display, tooltip, flagIn);
  }
}
