package slimeknights.mantle.recipe.crafting.fallback;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CraftingRecipe.CraftingBookInfo;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;
import slimeknights.mantle.data.codec.MantleCodecs;
import slimeknights.mantle.network.codec.MantleStreamCodecs;
import slimeknights.mantle.recipe.MantleRecipes;

import java.util.List;

/** Standard shapeless crafting recipe that fails if any of the fallback recipes matches. Used to allow adding specific recipes that are ignored by the general recipe. */
public class ShapelessFallbackRecipe extends ShapelessRecipe implements FallbackCraftingRecipe {
  /** Codec for JSON */
  public static final MapCodec<ShapelessFallbackRecipe> CODEC = RecordCodecBuilder.mapCodec(builder -> builder.group(
    Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
    CraftingBookInfo.MAP_CODEC.forGetter(r -> r.bookInfo),
    ItemStackTemplate.CODEC.fieldOf("result").forGetter(r -> r.result),
    MantleCodecs.SHAPELESS_INGREDIENTS.fieldOf("ingredients").forGetter(r -> r.ingredients),
    Identifier.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("alternatives").forGetter(r -> r.alternatives)
  ).apply(builder, ShapelessFallbackRecipe::new));
  /** Codec for network */
  public static final StreamCodec<RegistryFriendlyByteBuf,ShapelessFallbackRecipe> STREAM_CODEC = StreamCodec.composite(
    Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo,
    CraftingBookInfo.STREAM_CODEC, r -> r.bookInfo,
    ItemStackTemplate.STREAM_CODEC, r -> r.result,
    MantleStreamCodecs.INGREDIENT_LIST, r -> r.ingredients,
    MantleStreamCodecs.RESOURCE_LOCATION_LIST, r -> r.alternatives,
    ShapelessFallbackRecipe::new);

  /** Recipes to skip if they match */
  private final List<Identifier> alternatives;
  private List<CraftingRecipe> alternativeCache;

  public ShapelessFallbackRecipe(Recipe.CommonInfo commonInfo, CraftingBookInfo bookInfo, ItemStackTemplate result, List<Ingredient> ingredients, List<Identifier> alternatives) {
    super(commonInfo, bookInfo, result, List.copyOf(ingredients));
    this.alternatives = alternatives;
  }

  public ShapelessFallbackRecipe(String group, CraftingBookCategory category, ItemStack result, List<Ingredient> ingredients, List<Identifier> alternatives) {
    this(group, category, ItemStackTemplate.fromNonEmptyStack(result), ingredients, alternatives);
  }

  public ShapelessFallbackRecipe(String group, CraftingBookCategory category, ItemStackTemplate result, List<Ingredient> ingredients, List<Identifier> alternatives) {
    this(new Recipe.CommonInfo(true), new CraftingBookInfo(category, group), result, ingredients, alternatives);
  }

  @Override
  public List<CraftingRecipe> getAlternatives(Level level) {
    if (alternativeCache == null) {
      // recipes are not available on the client, so do not cache an empty list there
      if (level.isClientSide()) {
        return List.of();
      }
      alternativeCache = FallbackCraftingRecipe.computeAlternatives(level, alternatives);
    }
    return alternativeCache;
  }

  @Override
  public boolean matches(CraftingInput inv, Level world) {
    return super.matches(inv, world) && matchesAlternatives(inv, world);
  }

  @SuppressWarnings({"unchecked", "rawtypes"})  // serializer is a record so we cannot make it covariant, but the codec handles our subclass
  @Override
  public RecipeSerializer<ShapelessRecipe> getSerializer() {
    return (RecipeSerializer) MantleRecipes.CRAFTING_SHAPELESS_FALLBACK.get();
  }
}
