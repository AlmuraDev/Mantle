package slimeknights.mantle.inventory;

import lombok.RequiredArgsConstructor;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.IndexModifier;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStackResourceHandler;
import slimeknights.mantle.block.entity.MantleBlockEntity;

/**
 * Item handler containing exactly one item.
 * Transactions are handled by {@link ItemStackResourceHandler}, this just stores the stack and marks the parent changed.
 */
@SuppressWarnings("unused")  // API
@RequiredArgsConstructor
public abstract class SingleItemHandler<T extends MantleBlockEntity> extends ItemStackResourceHandler implements IndexModifier<ItemResource> {
  protected final T parent;
  private final int maxStackSize;

  /** Current item in this slot */
  private ItemStack stack = ItemStack.EMPTY;

  /** Gets the stack in this handler. Do not modify it, use {@link #setStack(ItemStack)}. */
  @Override
  public ItemStack getStack() {
    return stack;
  }

  /**
   * Sets the stack in this duct
   * @param newStack  New stack
   */
  @Override
  public void setStack(ItemStack newStack) {
    this.stack = newStack;
    parent.setChangedFast();
  }

  /** Sets the contents of this handler, for use with {@link net.neoforged.neoforge.transfer.item.ResourceHandlerSlot} */
  @Override
  public void set(int index, ItemResource resource, int amount) {
    if (index == 0) {
      setStack(resource.toStack(amount));
    }
  }

  /**
   * Checks if the given stack is valid for this slot
   * @param stack  Stack
   * @return  True if valid
   */
  protected abstract boolean isItemValid(ItemStack stack);


  /* Properties */

  @Override
  protected boolean isValid(ItemResource resource) {
    return isItemValid(resource.toStack());
  }

  @Override
  protected int getCapacity(ItemResource resource) {
    return maxStackSize;
  }

  @Override
  public ItemResource getResource(int index) {
    return ItemResource.of(stack);
  }

  @Override
  public long getAmountAsLong(int index) {
    return stack.getCount();
  }


  /* NBT */

  /**
   * Writes this module to NBT
   * @return  Module in NBT
   */
  public Tag writeToNBT(HolderLookup.Provider provider) {
    if (!stack.isEmpty()) {
      return ItemStack.CODEC.encodeStart(provider.createSerializationContext(NbtOps.INSTANCE), stack).getOrThrow();
    }
    return new CompoundTag();
  }

  /**
   * Reads this module from NBT
   * @param nbt  NBT
   */
  public void readFromNBT(HolderLookup.Provider provider, CompoundTag nbt) {
    if (nbt.isEmpty()) {
      stack = ItemStack.EMPTY;
    } else {
      stack = ItemStack.CODEC.parse(provider.createSerializationContext(NbtOps.INSTANCE), nbt).result().orElse(ItemStack.EMPTY);
    }
  }
}
