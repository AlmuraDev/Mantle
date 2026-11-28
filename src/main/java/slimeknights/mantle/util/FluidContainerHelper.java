package slimeknights.mantle.util;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import javax.annotation.Nullable;

/** Helpers for working with fluid handlers on item stacks, where the item may change as fluid is transferred. */
public final class FluidContainerHelper {
  private FluidContainerHelper() {}

  /**
   * Wraps a stack in a single slot item handler so the fluid handler capability can replace the item on transfer.
   * Use {@link #getStack()} to fetch the final container after transferring.
   */
  public static class Container {
    private final ItemStacksResourceHandler items;
    /** Fluid handler for the container, null if the stack has no fluid capability */
    @Nullable
    private final ResourceHandler<FluidResource> fluids;

    public Container(ItemStack stack) {
      this.items = new ItemStacksResourceHandler(1);
      if (stack.isEmpty()) {
        this.fluids = null;
      } else {
        this.items.set(0, ItemResource.of(stack), stack.getCount());
        this.fluids = ItemAccess.forHandlerIndex(items, 0).getCapability(Capabilities.Fluid.ITEM);
      }
    }

    /** Gets the fluid handler, or null if the item has none */
    @Nullable
    public ResourceHandler<FluidResource> getFluidHandler() {
      return fluids;
    }

    /** Gets the current container stack */
    public ItemStack getStack() {
      return ItemUtil.getStack(items, 0);
    }

    /**
     * Fills the container with the given fluid
     * @param fluid  Fluid to fill
     * @return  Amount filled
     */
    public int fill(FluidStack fluid) {
      if (fluids == null || fluid.isEmpty()) {
        return 0;
      }
      try (Transaction transaction = Transaction.openRoot()) {
        int filled = fluids.insert(FluidResource.of(fluid), fluid.getAmount(), transaction);
        transaction.commit();
        return filled;
      }
    }

    /**
     * Drains the given fluid from the container
     * @param fluid  Fluid to drain
     * @return  Drained fluid
     */
    public FluidStack drain(FluidStack fluid) {
      if (fluids == null || fluid.isEmpty()) {
        return FluidStack.EMPTY;
      }
      try (Transaction transaction = Transaction.openRoot()) {
        FluidResource resource = FluidResource.of(fluid);
        int drained = fluids.extract(resource, fluid.getAmount(), transaction);
        transaction.commit();
        return drained > 0 ? resource.toStack(drained) : FluidStack.EMPTY;
      }
    }
  }

  /** Gets the first fluid contained in the given stack, or empty if none */
  public static FluidStack getFluid(ItemStack stack) {
    return FluidUtil.getFirstStackContained(stack);
  }

  /**
   * Fills a copy of the given container with the given fluid
   * @param container  Container to fill, will not be modified
   * @param fluid      Fluid to fill
   * @return  Filled container, or empty if the fluid could not be completely filled
   */
  public static ItemStack fill(ItemStack container, FluidStack fluid) {
    Container wrapper = new Container(container);
    if (wrapper.fill(fluid) == fluid.getAmount()) {
      return wrapper.getStack();
    }
    return ItemStack.EMPTY;
  }
}
