package slimeknights.mantle.recipe.ingredient.fluid;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import lombok.EqualsAndHashCode;
import lombok.RequiredArgsConstructor;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.common.Tags;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.fluids.crafting.FluidIngredient;
import net.neoforged.neoforge.fluids.crafting.FluidIngredientType;
import net.neoforged.neoforge.fluids.crafting.display.FluidStackSlotDisplay;
import slimeknights.mantle.data.codec.MantleCodecs;
import slimeknights.mantle.network.codec.MantleStreamCodecs;
import slimeknights.mantle.recipe.MantleRecipes;
import slimeknights.mantle.recipe.ingredient.IngredientHelper;
import slimeknights.mantle.recipe.ingredient.item.PotionIngredient;

import java.util.List;
import java.util.stream.Stream;

/**
 * Simple fluid ingredient checking for a fluid with a specific potion
 * @see slimeknights.mantle.recipe.ingredient.item.PotionIngredient
 */
@EqualsAndHashCode(callSuper = false)
@RequiredArgsConstructor
public class PotionFluidIngredient extends FluidIngredient {
  public static final MapCodec<PotionFluidIngredient> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
    MantleCodecs.POTION_SET.fieldOf("potion").forGetter(i -> i.potion),
    MantleCodecs.FLUID_SET.fieldOf("fluids").forGetter(i -> i.fluids)
  ).apply(instance, PotionFluidIngredient::new));
  public static final StreamCodec<RegistryFriendlyByteBuf, PotionFluidIngredient> STREAM_CODEC = StreamCodec.composite(
    MantleStreamCodecs.POTION_SET, i -> i.potion,
    MantleStreamCodecs.FLUID_SET, i -> i.fluids,
    PotionFluidIngredient::new);

  private final HolderSet<Potion> potion;
  private final HolderSet<Fluid> fluids;

  /** Creates a potion ingredient matching a list of fluids */
  public static FluidIngredient of(HolderSet<Potion> potion, HolderSet<Fluid> fluids) {
    return new PotionFluidIngredient(potion, fluids);
  }

  /** Creates a potion ingredient matching a list of fluids */
  public static FluidIngredient of(Holder<Potion> potion, HolderSet<Fluid> fluids) {
    return of(HolderSet.direct(potion), fluids);
  }

  /** Creates a potion ingredient matching a list of fluids */
  public static FluidIngredient of(Holder<Potion> potion, List<Fluid> fluids) {
    return of(potion, IngredientHelper.fluidSet(fluids));
  }

  /** Creates a potion ingredient matching a list of fluids */
  public static FluidIngredient of(Holder<Potion> potion, Fluid... fluids) {
    return of(potion, List.of(fluids));
  }

  /** Creates a potion ingredient matching a tag of fluids */
  public static FluidIngredient of(HolderSet<Potion> potion, TagKey<Fluid> fluids) {
    return of(potion, IngredientHelper.fluidSet(fluids));
  }

  /** Creates a potion ingredient matching a tag */
  public static FluidIngredient of(Holder<Potion> potion, TagKey<Fluid> tag) {
    return of(potion, IngredientHelper.fluidSet(tag));
  }

  /** Creates a potion ingredient using the standard potion tag. Cannot be named {@code of} as it would clash with {@link FluidIngredient#of(HolderSet)}. */
  public static FluidIngredient ofPotions(HolderSet<Potion> potion) {
    return of(potion, Tags.Fluids.POTION);
  }

  /** Creates a potion ingredient using the standard potion tag */
  public static FluidIngredient of(Holder<Potion> potion) {
    return of(potion, Tags.Fluids.POTION);
  }

  @Override
  public FluidIngredientType<PotionFluidIngredient> getType() {
    return MantleRecipes.POTION_FLUID_INGREDIENT.get();
  }

  @Override
  public boolean test(FluidStack stack) {
    // must match a fluid, and potion must match
    return fluids.contains(stack.typeHolder()) && PotionIngredient.matches(stack, potion);
  }

  @Override
  public boolean isSimple() {
    return false;
  }

  @Override
  protected Stream<Holder<Fluid>> generateFluids() {
    return fluids.stream();
  }

  @Override
  public SlotDisplay display() {
    return new SlotDisplay.Composite(this.potion.stream().flatMap(potion -> {
      PotionContents contents = new PotionContents(potion);
      return fluids.stream().<SlotDisplay>map(fluid -> {
        FluidStack stack = new FluidStack(fluid, FluidType.BUCKET_VOLUME);
        stack.set(DataComponents.POTION_CONTENTS, contents);
        return new FluidStackSlotDisplay(FluidStackTemplate.fromNonEmptyStack(stack));
      });
    }).toList());
  }
}
