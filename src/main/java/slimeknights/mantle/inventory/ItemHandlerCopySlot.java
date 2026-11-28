package slimeknights.mantle.inventory;

import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.transfer.IndexModifier;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.StacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ResourceHandlerSlot;

/**
 * Fixes issues with the resource handler slot in NeoForge.
 * NeoForge's resource handler slot already works on copies of the stack, so this is the same as {@link SmartItemHandlerSlot}.
 */
public class ItemHandlerCopySlot extends ResourceHandlerSlot {
  public ItemHandlerCopySlot(ResourceHandler<ItemResource> itemHandler, IndexModifier<ItemResource> modifier, int index, int xPosition, int yPosition) {
    super(itemHandler, modifier, index, xPosition, yPosition);
  }

  /** Creates a slot for a stack based handler, which can directly set its contents */
  public <H extends StacksResourceHandler<?, ItemResource>> ItemHandlerCopySlot(H itemHandler, int index, int xPosition, int yPosition) {
    this(itemHandler, itemHandler::set, index, xPosition, yPosition);
  }

  /** Fixes calls to {@link #allowModification(Player)} failing when the slot is empty. Used by JEI to determine whether a slot is valid for recipe transfer. */
  @Override
  public boolean mayPickup(Player playerIn) {
    return getItem().isEmpty() || super.mayPickup(playerIn);
  }
}
