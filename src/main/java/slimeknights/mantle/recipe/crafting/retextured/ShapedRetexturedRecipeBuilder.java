package slimeknights.mantle.recipe.crafting.retextured;

import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.ItemLike;
import slimeknights.mantle.recipe.crafting.ShapedExtensionBuilder;
import slimeknights.mantle.recipe.crafting.retextured.ShapedRetexturedRecipe.Pattern;

/** Builder for {@link ShapedRetexturedRecipe} */
@SuppressWarnings("unused")
public class ShapedRetexturedRecipeBuilder extends ShapedExtensionBuilder<ShapedRetexturedRecipeBuilder> {
  private char textureKey = '\0';
  private boolean matchAll = false;

  protected ShapedRetexturedRecipeBuilder(ItemStackTemplate result) {
    super(result);
  }

  /** Creates a builder for the given result template. Safe to use before item components are bound, such as in datagen. */
  public static ShapedRetexturedRecipeBuilder shaped(ItemStackTemplate result) {
    return new ShapedRetexturedRecipeBuilder(result);
  }

  /** Creates a builder for the given stack */
  public static ShapedRetexturedRecipeBuilder shaped(ItemStack result) {
    return shaped(ItemStackTemplate.fromNonEmptyStack(result));
  }

  /** Creates a builder for the given item and count */
  public static ShapedRetexturedRecipeBuilder shaped(ItemLike result, int count) {
    return shaped(new ItemStackTemplate(result.asItem(), count));
  }

  /** Creates a builder for the given item */
  public static ShapedRetexturedRecipeBuilder shaped(ItemLike result) {
    return shaped(result, 1);
  }

  /** Sets the texture source to a key from the texture map. */
  public ShapedRetexturedRecipeBuilder source(char textureKey) {
    this.textureKey = textureKey;
    return this;
  }

  /**
   * Sets the match first property on the recipe.
   * If set, the recipe uses the first ingredient match for the texture. If unset, all items that match the ingredient must be the same or no texture is applied
   * @return Builder instance
   */
  public ShapedRetexturedRecipeBuilder setMatchAll() {
    this.matchAll = true;
    return this;
  }

  @Override
  public void save(RecipeOutput output, Identifier id) {
    if (textureKey == '\0') {
      throw new IllegalStateException("No texture defined for texture recipe");
    }
    if (!this.key.containsKey(textureKey)) {
      throw new IllegalStateException("Texture references symbol '" + textureKey + "' but it's not defined in the key");
    }
    output.accept(recipeKey(id),
      new ShapedRetexturedRecipe(group, getBookCategory(), new Pattern(getPattern(), this.key.get(textureKey), textureKey), result, showNotification, matchAll),
      buildAdvancement(output, id, category.getFolderName())
    );
  }
}
