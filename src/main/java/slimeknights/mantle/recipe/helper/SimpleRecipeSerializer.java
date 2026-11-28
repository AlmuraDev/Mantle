package slimeknights.mantle.recipe.helper;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import slimeknights.mantle.network.codec.SupplierStreamCodec;

import java.util.function.Supplier;

/** Helpers to create a recipe serializer from a map codec and a codec. {@link RecipeSerializer} is a record, so this is just a factory now. */
public final class SimpleRecipeSerializer {
  private SimpleRecipeSerializer() {}

  /** Creates a recipe serializer from the given codecs */
  public static <T extends Recipe<?>> RecipeSerializer<T> of(MapCodec<T> codec, StreamCodec<RegistryFriendlyByteBuf,T> streamCodec) {
    return new RecipeSerializer<>(codec, streamCodec);
  }

  /** Creates a recipe serializer for a constructor which is called every time data reloads */
  public static <T extends Recipe<?>> RecipeSerializer<T> noArguments(Supplier<T> constructor) {
    return new RecipeSerializer<>(MapCodec.unit(constructor), new SupplierStreamCodec<>(constructor));
  }

  /** Creates a recipe serializer for a singleton instance which is used every time. */
  public static <T extends Recipe<?>> RecipeSerializer<T> singleton(T value) {
    return new RecipeSerializer<>(MapCodec.unit(value), StreamCodec.unit(value));
  }
}
