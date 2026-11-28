package slimeknights.mantle.fluid.transfer;

import lombok.RequiredArgsConstructor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.jetbrains.annotations.Nullable;
import slimeknights.mantle.data.loadable.Loadables;
import slimeknights.mantle.data.loadable.field.LoadableField;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.recipe.helper.ItemOutput;

import java.util.List;
import java.util.function.Consumer;

/** Fluid transfer info that fills a fluid into an item */
@RequiredArgsConstructor
public class FillFluidContainerTransfer implements IFluidContainerTransfer, IDisplayFluidTransfer {
  protected static final LoadableField<Ingredient,FillFluidContainerTransfer> INPUT_FIELD = Loadables.ITEM_INGREDIENT_NONEMPTY.requiredField("input", t -> t.input);
  protected static final LoadableField<ItemOutput,FillFluidContainerTransfer> RESULT_FIELD = ItemOutput.REQUIRED_ITEM_LOADABLE.requiredField("result", t -> t.result);
  protected static final LoadableField<SizedFluidIngredient,FillFluidContainerTransfer> FLUID_FIELD = Loadables.SIZED_FLUID_INGREDIENT.requiredField("fluid", t -> t.fluid);
  public static final RecordLoadable<FillFluidContainerTransfer> LOADER = RecordLoadable.create(INPUT_FIELD, RESULT_FIELD, FLUID_FIELD, FillFluidContainerTransfer::new);

  protected final Ingredient input;
  protected final ItemOutput result;
  protected final SizedFluidIngredient fluid;

  @Override
  public RecordLoadable<? extends FillFluidContainerTransfer> getLoader() {
    return LOADER;
  }

  @Override
  public void addRepresentativeItems(Consumer<Item> consumer) {
    input.items().forEach(item -> consumer.accept(item.value()));
  }

  @Override
  public boolean matches(ItemStack stack, FluidStack fluid) {
    return input.test(stack) && this.fluid.test(fluid);
  }

  /** Gets the output filled with the given fluid */
  protected ItemStack getFilled(FluidStack drained) {
    return this.result.get().copy();
  }

  @Nullable
  @Override
  public TransferResult transfer(ItemStack stack, FluidStack fluid, ResourceHandler<FluidResource> handler, TransferDirection direction, @Nullable TransactionContext transaction) {
    if (!direction.canFill()) {
      return null;
    }
    if (fluid.isEmpty()) {
      return null;
    }
    int amount = this.fluid.amount();
    FluidStack toDrain = fluid.copyWithAmount(amount);
    // must drain the entire amount, or nothing
    try (Transaction tx = Transaction.open(transaction)) {
      int actual = handler.extract(FluidResource.of(toDrain), amount, tx);
      if (actual == amount) {
        tx.commit();
        return new TransferResult(getFilled(toDrain), toDrain, true);
      }
    }
    return null;
  }


  /* JEI */

  @Override
  public List<ItemStack> inputItems() {
    return input.items().map(ItemStack::new).toList();
  }

  @Override
  public List<ItemStack> resultItems() {
    return List.of(result.get());
  }

  @Override
  public List<FluidStack> inputFluids() {
    return fluid.ingredient().fluids().stream().map(holder -> new FluidStack(holder, fluid.amount())).toList();
  }

  @Override
  public List<FluidStack> resultFluids() {
    return List.of();
  }
}
