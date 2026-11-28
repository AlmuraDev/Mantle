package slimeknights.mantle.recipe;

import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import slimeknights.mantle.util.RegistryHelper;

/**
 * Extension of {@link Recipe} to set some methods that always set.
 * @param <I>  Input type
 */
public interface ICommonRecipe<I extends RecipeInput> extends Recipe<I> {
  /**
   * Gets the result of this recipe, mainly for display. Vanilla no longer has this method, but it is still useful for most recipes.
   * @param registries  Registry access
   * @return  Result item, should not be modified.
   */
  ItemStack getResultItem(HolderLookup.Provider registries);

  /**
   * {@inheritDoc}
   * Default implementation copies {@link #getResultItem(HolderLookup.Provider)} using builtin registries,
   * override if the result requires datapack registries or depends on the input.
   */
  @Override
  default ItemStack assemble(I input) {
    return getResultItem(RegistryHelper.BUILTIN_REGISTRY_ACCESS).copy();
  }

  /**
   * Returns true to hide this recipe from the recipe book. Needed until Forge has proper recipe book support.
   * @return  True
   */
  @Override
  default boolean isSpecial() {
    return true;
  }

  @Override
  default boolean showNotification() {
    return true;
  }

  @Override
  default String group() {
    return "";
  }

  /** Recipes are not shown in the recipe book by default, so they cannot be placed. */
  @Override
  default PlacementInfo placementInfo() {
    return PlacementInfo.NOT_PLACEABLE;
  }

  /** Recipes are not shown in the recipe book by default, so the category is mostly irrelevant. */
  @Override
  default RecipeBookCategory recipeBookCategory() {
    return RecipeBookCategories.CRAFTING_MISC;
  }
}
