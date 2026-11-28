package slimeknights.mantle.loot.modifier;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import com.google.errorprone.annotations.CheckReturnValue;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import net.minecraft.core.Holder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.FunctionUserBuilder;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctions;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.LootModifier;
import slimeknights.mantle.recipe.helper.ItemOutput;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.List;
import java.util.ListIterator;
import java.util.Optional;

/** Loot modifier to replace an item with another */
public class ReplaceItemLootModifier extends LootModifier {
  public static final MapCodec<ReplaceItemLootModifier> CODEC = RecordCodecBuilder.mapCodec(inst -> codecStart(inst)
    .and(Ingredient.CODEC.fieldOf("original").forGetter(m -> m.original))
    .and(ItemOutput.REQUIRED_STACK_CODEC.fieldOf("replacement").forGetter(m -> m.replacement))
    .and(LootItemFunctions.CODEC.listOf().optionalFieldOf("functions", List.of()).forGetter(m -> m.functions))
  .apply(inst, ReplaceItemLootModifier::new));

  /** Ingredient to test for the original item */
  private final Ingredient original;
  /** Item for the replacement */
  private final ItemOutput replacement;
  /** Functions to apply to the replacement */
  private final List<Holder<LootItemFunction>> functions;
  /** Functions merged into a single function for ease of use */
  private final Optional<Holder<LootItemFunction>> combinedFunctions;

  protected ReplaceItemLootModifier(Optional<Holder<LootItemCondition>> condition, int priority, Ingredient original, ItemOutput replacement, List<Holder<LootItemFunction>> functions) {
    super(condition, priority);
    this.original = original;
    this.replacement = replacement;
    this.functions = functions;
    this.combinedFunctions = FunctionUserBuilder.buildFunction(functions);
  }

  /** Creates a builder to create a loot modifier */
  public static Builder builder(Ingredient original, ItemOutput replacement) {
    return new Builder(original, replacement);
  }

  @Nonnull
  @Override
  protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
    ListIterator<ItemStack> iterator = generatedLoot.listIterator();
    while (iterator.hasNext()) {
      ItemStack stack = iterator.next();
      if (original.test(stack)) {
        ItemStack replacement = this.replacement.get();
        ItemStack result = replacement.copyWithCount(replacement.getCount() * stack.getCount());
        if (combinedFunctions.isPresent()) {
          result = combinedFunctions.get().value().apply(result, context);
        }
        iterator.set(result);
      }
    }
    return generatedLoot;
  }

  @Override
  public MapCodec<ReplaceItemLootModifier> codec() {
    return CODEC;
  }

  /** Logic to build this modifier for datagen */
  @CanIgnoreReturnValue
  @SuppressWarnings("unused") // API
  @RequiredArgsConstructor(access = AccessLevel.PRIVATE)
  public static class Builder extends AbstractLootModifierBuilder<Builder> {
    private final Ingredient input;
    private final ItemOutput replacement;
    private final List<Holder<LootItemFunction>> functions = new ArrayList<>();

    /**
     * Adds a loot function to the builder
     */
    public Builder addFunction(LootItemFunction function) {
      functions.add(Holder.direct(function));
      return this;
    }

    /** Builds the final modifier */
    @CheckReturnValue
    public ReplaceItemLootModifier build() {
      return new ReplaceItemLootModifier(getCondition(), getPriority(), input, replacement, List.copyOf(functions));
    }
  }
}
