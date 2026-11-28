package slimeknights.mantle.loot.modifier;

import lombok.RequiredArgsConstructor;
import net.minecraft.core.Holder;
import net.minecraft.world.level.storage.loot.predicates.ConditionUserBuilder;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.BiFunction;

/** Base builder for a global loot modifier during datagen, intended to be used with {@link GlobalLootModifierProvider} */
public abstract class AbstractLootModifierBuilder<B extends AbstractLootModifierBuilder<B>> {
  private final List<Holder<LootItemCondition>> conditions = new ArrayList<>();
  private int priority = IGlobalLootModifier.DEFAULT_PRIORITY;

  /** Adds a condition to the builder */
  @SuppressWarnings("unchecked")
  public B addCondition(Holder<LootItemCondition> condition) {
    conditions.add(condition);
    return (B) this;
  }

  /** Adds a condition to the builder */
  public B addCondition(LootItemCondition condition) {
    return addCondition(Holder.direct(condition));
  }

  /** Adds a condition to the builder */
  public B addCondition(LootItemCondition.Builder condition) {
    return addCondition(condition.build());
  }

  /** Sets the priority of this modifier */
  @SuppressWarnings("unchecked")
  public B priority(int priority) {
    this.priority = priority;
    return (B) this;
  }

  /** Gets the built condition, combining all added conditions */
  protected Optional<Holder<LootItemCondition>> getCondition() {
    return ConditionUserBuilder.buildCondition(List.copyOf(conditions));
  }

  /** Gets the modifier priority */
  protected int getPriority() {
    return priority;
  }

  /** Generic builder for a modifier that just takes conditions */
  @RequiredArgsConstructor
  public static class GenericLootModifierBuilder<M extends LootModifier> extends AbstractLootModifierBuilder<GenericLootModifierBuilder<M>> {
    private final BiFunction<Optional<Holder<LootItemCondition>>,Integer,M> constructor;

    /** Builds the final instance */
    public M build() {
      return constructor.apply(getCondition(), getPriority());
    }
  }
}
