package slimeknights.mantle.recipe.ingredient.item;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
import net.neoforged.neoforge.common.crafting.IngredientType;
import slimeknights.mantle.data.codec.MantleCodecs;
import slimeknights.mantle.network.codec.MantleStreamCodecs;
import slimeknights.mantle.recipe.MantleRecipes;
import slimeknights.mantle.recipe.ingredient.IngredientHelper;

import java.util.List;
import java.util.stream.Stream;

/**
 * Ingredient that shows all potion variants on the displayed item list.
 * <p>
 * Matches any potion, even those with custom potion contents. If you need to just match real potions use {@link PotionIngredient} with {@link net.neoforged.neoforge.registries.holdersets.AnyHolderSet}.
 * @see PotionIngredient
 */
public record PotionDisplayIngredient(HolderSet<Item> itemSet) implements ICustomIngredient {
  public static final MapCodec<PotionDisplayIngredient> CODEC = MantleCodecs.ITEM_SET.fieldOf("items").xmap(PotionDisplayIngredient::new, PotionDisplayIngredient::itemSet);
  public static final StreamCodec<RegistryFriendlyByteBuf,PotionDisplayIngredient> STREAM_CODEC = MantleStreamCodecs.ITEM_SET.map(PotionDisplayIngredient::new, PotionDisplayIngredient::itemSet);

  /** Creates an ingredient matching a list of items */
  public static Ingredient of(HolderSet<Item> items) {
    return new PotionDisplayIngredient(items).toVanilla();
  }

  /** Creates an ingredient matching a list of items */
  public static Ingredient of(List<ItemLike> items) {
    return of(IngredientHelper.itemSet(items));
  }

  /** Creates an ingredient matching a list of items */
  public static Ingredient of(ItemLike... items) {
    return of(List.of(items));
  }

  @Override
  public IngredientType<PotionDisplayIngredient> getType() {
    return MantleRecipes.POTION_DISPLAY_INGREDIENT.get();
  }

  @Override
  public boolean test(ItemStack stack) {
    return itemSet.contains(stack.typeHolder());
  }

  @Override
  public boolean isSimple() {
    // even though this is logically simple, Neo syncs simple ingredients as a list of items which makes it less efficient on matches
    return false;
  }

  /** Gets all display stacks for this ingredient */
  private Stream<ItemStack> displayStacks() {
    return BuiltInRegistries.POTION.listElements()
      .flatMap(potion -> {
      PotionContents contents = new PotionContents(potion);
      return itemSet.stream().map(item -> {
        ItemStack stack = new ItemStack(item);
        stack.set(DataComponents.POTION_CONTENTS, contents);
        return stack;
      });
    });
  }

  @Override
  public Stream<Holder<Item>> items() {
    return itemSet.stream();
  }

  @Override
  public SlotDisplay display() {
    return new SlotDisplay.Composite(displayStacks().<SlotDisplay>map(stack -> new SlotDisplay.ItemStackSlotDisplay(ItemStackTemplate.fromNonEmptyStack(stack))).toList());
  }
}
