package slimeknights.mantle.recipe.cooking;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.display.FurnaceRecipeDisplay;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import slimeknights.mantle.data.loadable.field.LoadableField;
import slimeknights.mantle.data.loadable.primitive.EnumLoadable;
import slimeknights.mantle.data.loadable.primitive.FloatLoadable;
import slimeknights.mantle.recipe.helper.ItemOutput;

import java.util.List;

/** Simplifies the serializers for result recipes */
public interface CookingResultRecipe {
  LoadableField<CookingBookCategory, AbstractCookingRecipe> CATEGORY_FIELD = new EnumLoadable<>(CookingBookCategory.class).defaultField("category", CookingBookCategory.MISC, true, AbstractCookingRecipe::category);
  LoadableField<Float, AbstractCookingRecipe> EXPERIENCE_FIELD = FloatLoadable.FROM_ZERO.defaultField("experience",0f, AbstractCookingRecipe::experience);
  LoadableField<ItemOutput,CookingResultRecipe> RESULT_FIELD = ItemOutput.REQUIRED_STACK_LOADABLE.requiredField("result", CookingResultRecipe::getResult);
  /** Common info for result recipes, notifications are always shown */
  Recipe.CommonInfo COMMON_INFO = new Recipe.CommonInfo(true);
  /** Placeholder passed to the vanilla constructor, as the real result is resolved from the {@link ItemOutput} on demand. */
  ItemStackTemplate PLACEHOLDER_RESULT = new ItemStackTemplate(Items.BARRIER);

  /** Gets the recipe result */
  ItemOutput getResult();

  /** Creates the recipe display for the given recipe */
  static List<RecipeDisplay> display(AbstractCookingRecipe recipe, ItemOutput result, Item furnaceIcon) {
    ItemStack stack = result.get();
    SlotDisplay resultDisplay = stack.isEmpty() ? SlotDisplay.Empty.INSTANCE : new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(stack));
    return List.of(new FurnaceRecipeDisplay(
      recipe.input().display(),
      SlotDisplay.AnyFuel.INSTANCE,
      resultDisplay,
      new SlotDisplay.ItemSlotDisplay(furnaceIcon),
      recipe.cookingTime(),
      recipe.experience()
    ));
  }
}
