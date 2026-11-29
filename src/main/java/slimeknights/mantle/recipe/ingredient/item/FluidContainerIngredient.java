package slimeknights.mantle.recipe.ingredient.item;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import slimeknights.mantle.Mantle;
import slimeknights.mantle.data.codec.MantleCodecs;
import slimeknights.mantle.recipe.MantleRecipes;
import slimeknights.mantle.registration.object.FluidObject;
import slimeknights.mantle.util.FluidContainerHelper;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Ingredient that matches a container with exactly the given fluid.
 * Meant for matching items that behave like buckets, which are either filled or drained with no partial states.
 * @param fluid      Fluid to match. Amount must be an exact match.
 * @param amount     Amount to match, must be exact.
 * @param displayItems  If not empty, will display the given list of stacks as possible inputs.
 * @param container  If present, will fill the container with the display fluids for possible inputs.
 * Display items and the container are templates, as stacks cannot be created before components are bound (such as in datagen).
 */
@SuppressWarnings("unused")  // API
public record FluidContainerIngredient(FluidIngredient fluid, int amount, List<ItemStackTemplate> displayItems, Optional<ItemStackTemplate> container) implements ICustomIngredient {
  public static final MapCodec<FluidContainerIngredient> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
    FluidIngredient.CODEC.fieldOf("fluid").forGetter(FluidContainerIngredient::fluid),
    ExtraCodecs.POSITIVE_INT.fieldOf("amount").forGetter(FluidContainerIngredient::amount),
    MantleCodecs.compactList(ItemStackTemplate.CODEC).fieldOf("display").forGetter(FluidContainerIngredient::displayItems),
    ItemStackTemplate.CODEC.optionalFieldOf("container").forGetter(FluidContainerIngredient::container)
  ).apply(instance, FluidContainerIngredient::new));
  public static final StreamCodec<RegistryFriendlyByteBuf, FluidContainerIngredient> STREAM_CODEC = StreamCodec.composite(
    FluidIngredient.STREAM_CODEC, FluidContainerIngredient::fluid,
    ByteBufCodecs.VAR_INT, FluidContainerIngredient::amount,
    ItemStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list()), FluidContainerIngredient::displayItems,
    ByteBufCodecs.optional(ItemStackTemplate.STREAM_CODEC), FluidContainerIngredient::container,
    FluidContainerIngredient::new);

  public static final Identifier ID = Mantle.getResource("fluid_container");

  /** Creates an instance from a fluid ingredient with the given stacks for display */
  public static Ingredient withDisplay(FluidIngredient fluid, int amount, ItemStack... display) {
    return new FluidContainerIngredient(fluid, amount, Arrays.stream(display).map(ItemStackTemplate::fromNonEmptyStack).toList(), Optional.empty()).toVanilla();
  }

  /** Creates an instance from a fluid ingredient with the given templates for display */
  public static Ingredient withDisplay(FluidIngredient fluid, int amount, ItemStackTemplate... display) {
    return new FluidContainerIngredient(fluid, amount, List.of(display), Optional.empty()).toVanilla();
  }

  /** Creates an instance from a fluid ingredient with the given items for display */
  public static Ingredient withDisplay(FluidIngredient fluid, int amount, ItemLike... display) {
    return new FluidContainerIngredient(fluid, amount, Arrays.stream(display).map(item -> new ItemStackTemplate(item.asItem())).toList(), Optional.empty()).toVanilla();
  }

  /** Creates an instance that fills the given fluid container for display stacks */
  public static Ingredient forContainer(FluidIngredient fluid, int amount, ItemStack container) {
    return forContainer(fluid, amount, ItemStackTemplate.fromNonEmptyStack(container));
  }

  /** Creates an instance that fills the given fluid container for display stacks */
  public static Ingredient forContainer(FluidIngredient fluid, int amount, ItemStackTemplate container) {
    return new FluidContainerIngredient(fluid, amount, List.of(), Optional.of(container)).toVanilla();
  }

  /** Creates an instance that fills the given fluid container for display stacks */
  public static Ingredient forContainer(FluidIngredient fluid, int amount, ItemLike container) {
    return forContainer(fluid, amount, new ItemStackTemplate(container.asItem()));
  }

  /** Creates an instance for 1 bucket of the given fluid, using the bucket form as the display stack. */
  public static Ingredient fromFluid(FluidObject<?> fluid) {
    return withDisplay(fluid.ingredient(), FluidType.BUCKET_VOLUME, fluid);
  }

  @Override
  public IngredientType<FluidContainerIngredient> getType() {
    return MantleRecipes.FLUID_CONTAINER_INGREDIENT.get();
  }

  @Override
  public boolean isSimple() {
    return false;
  }

  @Override
  public boolean test(ItemStack stack) {
    if (stack.isEmpty()) {
      return false;
    }
    // check that we have a craft remainder item. if we don't, we don't know how to properly drain this item
    ItemStackTemplate remainder = stack.getItem().getCraftingRemainder(stack);
    if (remainder == null) {
      return false;
    }
    // need a copy of the stack with count 1 as stacked fluid containers might otherwise give wrong values
    FluidContainerHelper.Container container = new FluidContainerHelper.Container(stack.copyWithCount(1));
    // must have a fluid capability with exactly 1 tank
    ResourceHandler<FluidResource> handler = container.getFluidHandler();
    if (handler == null || handler.size() != 1) {
      return false;
    }
    // second, must contain exactly the requested fluid
    FluidStack fluid = FluidUtil.getStack(handler, 0);
    if (fluid.isEmpty() || !this.fluid.test(fluid) || this.amount != fluid.getAmount()) {
      return false;
    }
    // alright, we know it has the fluid, the question is just whether draining the fluid will give the craft remainder
    // since we already copied we can just go ahead and drain it
    FluidStack drained = container.drain(fluid);
    return FluidStack.matches(drained, fluid) && ItemStack.matches(remainder.create(), container.getStack());
  }

  /** Gets all display stacks for this ingredient */
  private Stream<ItemStack> displayStacks() {
    Stream<ItemStack> display = this.displayItems.stream().map(ItemStackTemplate::create);
    if (this.container.isEmpty()) {
      return display;
    }
    // combine display items (might be empty) with filled container item
    ItemStack container = this.container.get().create();
    return Stream.concat(
      display,
      fluid.fluids().stream().map(fluid -> FluidContainerHelper.fill(container, new FluidStack(fluid, amount))).filter(stack -> !stack.isEmpty())
    );
  }

  @Override
  public Stream<Holder<Item>> items() {
    return displayStacks().map(ItemStack::typeHolder).distinct();
  }

  @Override
  public SlotDisplay display() {
    return new SlotDisplay.Composite(displayStacks().<SlotDisplay>map(stack -> new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(stack))).toList());
  }
}
