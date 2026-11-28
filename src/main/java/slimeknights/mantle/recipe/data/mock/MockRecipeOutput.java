package slimeknights.mantle.recipe.data.mock;

import com.google.gson.JsonObject;
import net.minecraft.advancements.Advancement.Builder;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeBuilder;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.jetbrains.annotations.Nullable;
import slimeknights.mantle.recipe.data.mock.RecipeModification.SetSerializer;

import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Helper for creating {@link RecipeOutput} from {@link MockRecipeConsumer}.
 * Note all recipes using this should have at least one {@link RecipeModification}.
 * Otherwise, there is no reason to use this over {@link net.minecraft.world.item.crafting.RecipeSerializer}.
 */
public record MockRecipeOutput(MockRecipeConsumer consumer) {
  /** Creates a wrapper from the given consumer. */
  public static MockRecipeOutput of(MockRecipeConsumer output) {
    return new MockRecipeOutput(output);
  }

  /**
   * Creates a recipe output with the given modifications.
   * Use {@link RecipeOutput#withConditions(ICondition...)} if you wish to additionally add recipe conditions.
   */
  public RecipeOutput output(RecipeModification... modifications) {
    return new MockOutput(consumer, List.of(modifications));
  }

  /**
   * Creates an output that just overrides the serializer.
   * @see SetSerializer
   */
  public RecipeOutput setSerializer(Identifier type) {
    return output(new SetSerializer(type));
  }

  /** Creates a mock recipe output under the given settings. */
  private record MockOutput(MockRecipeConsumer output, List<RecipeModification> modifications) implements RecipeOutput {
    @SuppressWarnings("removal")
    @Override
    public Builder advancement() {
      return Builder.recipeAdvancement().parent(RecipeBuilder.ROOT_RECIPE_ADVANCEMENT);
    }

    @Override
    public void accept(ResourceKey<Recipe<?>> id, Recipe<?> recipe, @Nullable AdvancementHolder advancement, ICondition... conditions) {
      output.accept(new MockRecipeWrapper(id.identifier(), recipe, modifications), conditions);
      if (advancement != null) {
        output.advancement(advancement, conditions);
      }
    }

    @SuppressWarnings("unchecked")
    @Override
    public <S> HolderGetter<S> lookup(ResourceKey<? extends Registry<? extends S>> key) {
      // recipes are handled by the consumer, so it can create holders that serialize as IDs
      if (Registries.RECIPE.equals(key)) {
        return (HolderGetter<S>) (Object) new RecipeGetter(output);
      }
      // builtin registries are available directly
      Registry<?> registry = BuiltInRegistries.REGISTRY.getValue(key.identifier());
      if (registry != null) {
        return (HolderGetter<S>) (Object) registry;
      }
      throw new IllegalArgumentException("Registry " + key.identifier() + " is not available in mock recipe outputs");
    }

    @Deprecated
    @Override
    public <S> Stream<Holder.Reference<S>> listContextElements(ResourceKey<? extends Registry<? extends S>> key) {
      return Stream.empty();
    }
  }

  /** Holder getter for recipes in a mock recipe output */
  private record RecipeGetter(MockRecipeConsumer output) implements HolderGetter<Recipe<?>> {
    @Override
    public Optional<Holder.Reference<Recipe<?>>> get(ResourceKey<Recipe<?>> id) {
      if (output.recipeHolder(id) instanceof Holder.Reference<Recipe<?>> reference) {
        return Optional.of(reference);
      }
      return Optional.empty();
    }

    @Override
    public Optional<HolderSet.Named<Recipe<?>>> get(TagKey<Recipe<?>> id) {
      return Optional.empty();
    }
  }

  /** Serializes a {@link Recipe} with the given list of JSON modifications. */
  public record MockRecipeWrapper(Identifier id, Recipe<?> recipe, List<RecipeModification> modifications) implements MockRecipe {
    @Override
    public JsonObject serializeRecipe(MockRecipe.Serializer serializer) {
      JsonObject json = serializer.serialize(Recipe.DIRECT_CODEC, recipe).getAsJsonObject();
      for (RecipeModification modification : modifications) {
        modification.apply(json, serializer);
      }
      return json;
    }
  }
}
