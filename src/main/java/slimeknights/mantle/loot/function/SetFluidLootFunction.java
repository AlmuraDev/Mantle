package slimeknights.mantle.loot.function;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import slimeknights.mantle.util.FluidContainerHelper;

import java.util.Optional;

/**
 * Loot function to set the fluid on a dropped item
 */
public class SetFluidLootFunction extends LootItemConditionalFunction {
  public static final MapCodec<SetFluidLootFunction> CODEC = RecordCodecBuilder.mapCodec(inst -> commonFields(inst).and(
    FluidStackTemplate.CODEC.fieldOf("fluid").forGetter(f -> f.fluid)
  ).apply(inst, SetFluidLootFunction::new));

  /** Fluid to add to the item. Stored as a template as fluid stacks cannot be created before components are bound. */
  private final FluidStackTemplate fluid;

  protected SetFluidLootFunction(Optional<Holder<LootItemCondition>> condition, FluidStackTemplate fluid) {
    super(condition);
    this.fluid = fluid;
  }

  protected SetFluidLootFunction(Optional<Holder<LootItemCondition>> condition, FluidStack fluid) {
    this(condition, FluidStackTemplate.fromNonEmptyStack(fluid));
  }

  @Override
  protected ItemStack run(ItemStack stack, LootContext context) {
    FluidContainerHelper.Container container = new FluidContainerHelper.Container(stack);
    if (container.getFluidHandler() != null) {
      container.fill(fluid.create());
      return container.getStack();
    }
    return stack;
  }

  @Override
  public MapCodec<SetFluidLootFunction> codec() {
    return CODEC;
  }

  /**
   * Creates a new builder with the given fluid
   * @param fluid  Fluid to set
   * @return  Builder instance
   */
  public static Builder<?> builder(FluidStackTemplate fluid) {
    return simpleBuilder(condition -> new SetFluidLootFunction(condition, fluid));
  }

  /**
   * Creates a new builder with the given fluid
   * @param fluid  Fluid to set
   * @return  Builder instance
   */
  public static Builder<?> builder(FluidStack fluid) {
    return builder(FluidStackTemplate.fromNonEmptyStack(fluid));
  }

  /**
   * Creates a new builder with the given fluid. Safe to use before components are bound, such as in datagen.
   * @param fluid   Fluid to set
   * @param amount  Fluid amount
   * @return  Builder instance
   */
  public static Builder<?> builder(Fluid fluid, int amount) {
    return builder(new FluidStackTemplate(fluid, amount));
  }
}
