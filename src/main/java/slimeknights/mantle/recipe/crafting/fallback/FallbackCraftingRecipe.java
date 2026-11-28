package slimeknights.mantle.recipe.crafting.fallback;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** Common logic between {@link ShapedFallbackRecipe} and {@link ShapelessFallbackRecipe} */
public interface FallbackCraftingRecipe {
  /** Fetches and caches the alternatives. Can use {@link #computeAlternatives(Level, List)}. */
  List<CraftingRecipe> getAlternatives(Level level);

  /** Checks if any alternative matches. */
  default boolean matchesAlternatives(CraftingInput input, Level level) {
    // fail if any alternative matches
    return getAlternatives(level).stream().noneMatch(recipe -> recipe.matches(input, level));
  }

  /** Computes the alternatives for the given list of IDs. */
  static List<CraftingRecipe> computeAlternatives(Level level, List<Identifier> ids) {
    // recipes are only available on the server
    if (!(level.recipeAccess() instanceof RecipeManager manager)) {
      return List.of();
    }
    List<CraftingRecipe> alternatives = new ArrayList<>();
    for (Identifier id : ids) {
      manager.byKey(ResourceKey.create(Registries.RECIPE, id)).ifPresent(holder -> {
        if (holder.value().getType() == RecipeType.CRAFTING && holder.value() instanceof CraftingRecipe crafting) {
          alternatives.add(crafting);
        }
      });
    }
    return List.copyOf(alternatives);
  }
}
