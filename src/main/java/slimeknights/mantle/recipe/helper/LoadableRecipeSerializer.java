package slimeknights.mantle.recipe.helper;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import slimeknights.mantle.data.codec.LoadableMapCodec;
import slimeknights.mantle.data.loadable.field.ContextKey;
import slimeknights.mantle.data.loadable.field.LoadableField;
import slimeknights.mantle.data.loadable.primitive.StringLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;
import slimeknights.mantle.network.codec.StreamableCodec;
import slimeknights.mantle.util.typed.TypedMapBuilder;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Builds recipe serializer instances using loadables. Use {@link ContextKey#ID} to get the recipe ID.
 * As {@link RecipeSerializer} is now a record, this class is the context provider for the serializer rather than the serializer itself.
 * @param <T>  Recipe type
 */
public class LoadableRecipeSerializer<T extends Recipe<?>> implements Consumer<TypedMapBuilder> {
  /** Context key to use if you want the recipe serializer passed into your recipe */
  public static final ContextKey<RecipeSerializer<?>> SERIALIZER = new ContextKey<>("serializer");
  /** Context key to use if you want the recipe type passed into your recipe, requires {@link #of(RecordLoadable, Supplier)} for your serializer. */
  public static final ContextKey<RecipeType<?>> TYPE = new ContextKey<>("type");
  /** Field for a group key in a recipe (common requirement) */
  public static final LoadableField<String,Recipe<?>> RECIPE_GROUP = StringLoadable.DEFAULT.defaultField("group", "", Recipe::group);

  /** Serializer instance using this context */
  private final RecipeSerializer<T> serializer;

  protected LoadableRecipeSerializer(RecordLoadable<T> loadable) {
    this.serializer = new RecipeSerializer<>(new LoadableMapCodec<>(loadable, this), new StreamableCodec<>(loadable, this));
  }

  /** Gets the serializer instance */
  public RecipeSerializer<T> serializer() {
    return serializer;
  }

  /** Applies the serializer to the context */
  @Override
  public void accept(TypedMapBuilder builder) {
    builder.put(SERIALIZER, serializer);
    // unfortuantely do not know what recipe we are parsing, but can at least notify which recipe serializer
    Identifier id = BuiltInRegistries.RECIPE_SERIALIZER.getKey(serializer);
    if (id != null) {
      builder.put(ContextKey.DEBUG, "Recipe of type " + id);
    } else {
      builder.put(ContextKey.DEBUG, "Recipe of unregistered serializer " + serializer);
    }
  }


  /* Static constructors */

  /** Creates a standard serializer from a loadable */
  public static <T extends Recipe<?>> RecipeSerializer<T> of(RecordLoadable<T> loadable) {
    return new LoadableRecipeSerializer<>(loadable).serializer();
  }

  /** Creates a type aware serializer from a loadable */
  public static <T extends R, R extends Recipe<?>> RecipeSerializer<T> of(RecordLoadable<T> loadable, Supplier<? extends RecipeType<R>> type) {
    return new TypeAware<>(loadable, type).serializer();
  }

  /** Recipe serializer that passes the recipe type to the recipe constructor */
  private static class TypeAware<T extends Recipe<?>> extends LoadableRecipeSerializer<T> {
    private final Supplier<? extends RecipeType<?>> type;
    protected TypeAware(RecordLoadable<T> loadable, Supplier<? extends RecipeType<?>> type) {
      super(loadable);
      this.type = type;
    }

    @Override
    public void accept(TypedMapBuilder builder) {
      super.accept(builder);
      builder.put(TYPE, type.get());
    }
  }
}
