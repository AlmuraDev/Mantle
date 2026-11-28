package slimeknights.mantle.recipe.input;

import lombok.AllArgsConstructor;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

/**
 * Implementation of {@link SingleItemInput} to wrap an item {@link ResourceHandler}
 */
@AllArgsConstructor
public class ItemHandlerSlotWrapper implements SingleItemInput {
  private final ResourceHandler<ItemResource> parent;
  private final int index;

  /** {@inheritDoc} Note the returned stack is a copy of the handler contents. */
  @Override
  public ItemStack getItem() {
    return ItemUtil.getStack(parent, index);
  }
}
