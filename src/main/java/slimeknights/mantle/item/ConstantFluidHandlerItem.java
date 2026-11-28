package slimeknights.mantle.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ItemAccessResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import javax.annotation.Nullable;

/** Represents a fluid handler for an item with a constant fluid. The fluid can only be drained in full, and nothing can be filled. */
public class ConstantFluidHandlerItem extends ItemAccessResourceHandler<FluidResource> {
  /** Contained fluid */
  private final FluidStack fluid;
  /** Resource form of the contained fluid */
  private final FluidResource resource;
  /** Item that contains the fluid, if the access changes to another item the fluid is gone */
  private final Item validItem;
  /** Empty version of the container, or empty if draining consumes the item */
  private final ItemResource emptyResource;

  public ConstantFluidHandlerItem(FluidStack fluid, ItemAccess access, ItemResource emptyResource) {
    super(access, 1);
    this.fluid = fluid;
    this.resource = FluidResource.of(fluid);
    this.validItem = access.getResource().getItem();
    this.emptyResource = emptyResource;
  }

  /** Creates a handler using the crafting remainder of the item as the empty container */
  public ConstantFluidHandlerItem(FluidStack fluid, ItemAccess access) {
    this(fluid, access, getRemainder(access.getResource()));
  }

  /** Gets the crafting remainder for the given resource */
  private static ItemResource getRemainder(ItemResource resource) {
    if (resource.isEmpty()) {
      return ItemResource.EMPTY;
    }
    ItemStackTemplate remainder = resource.toStack().getCraftingRemainder();
    return ItemResource.of(remainder);
  }

  @Override
  protected FluidResource getResourceFrom(ItemResource accessResource, int index) {
    return accessResource.is(validItem) ? resource : FluidResource.EMPTY;
  }

  @Override
  protected int getAmountFrom(ItemResource accessResource, int index) {
    return accessResource.is(validItem) ? fluid.getAmount() : 0;
  }

  @Nullable
  @Override
  protected ItemResource update(ItemResource accessResource, int index, FluidResource newResource, int newAmount) {
    // fully drained becomes the empty container, or consumes the item if there is no empty container
    if (newAmount == 0) {
      return emptyResource.isEmpty() ? null : emptyResource;
    }
    // full is unchanged, partial is not allowed
    if (newAmount == fluid.getAmount() && newResource.equals(resource)) {
      return accessResource;
    }
    return ItemResource.EMPTY;
  }

  @Override
  public boolean isValid(int index, FluidResource resource) {
    return resource.getFluid() == fluid.getFluid();
  }

  @Override
  protected int getCapacity(int index, FluidResource resource) {
    return fluid.getAmount();
  }

  @Override
  public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
    return 0;
  }

  @Override
  public int insert(FluidResource resource, int amount, TransactionContext transaction) {
    return 0;
  }
}
