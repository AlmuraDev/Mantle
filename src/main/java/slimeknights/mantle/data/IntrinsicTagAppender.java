package slimeknights.mantle.data;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import net.minecraft.data.tags.TagAppender;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagBuilder;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;

import java.util.Collection;
import java.util.function.Function;

/**
 * Tag appender that supports adding registry objects directly, using a key extractor to locate their keys.
 * Replacement for the vanilla intrinsic tag appender which no longer exists.
 * @param <T>  Registry type
 */
@SuppressWarnings("unused")  // API
public class IntrinsicTagAppender<T> implements TagAppender<T> {
  protected final TagBuilder builder;
  protected final Function<T,ResourceKey<T>> keyExtractor;

  public IntrinsicTagAppender(TagBuilder builder, Function<T,ResourceKey<T>> keyExtractor) {
    this.builder = builder;
    this.keyExtractor = keyExtractor;
  }

  /* Objects */

  /** Adds the given object to the tag */
  @CanIgnoreReturnValue
  public IntrinsicTagAppender<T> add(T value) {
    return add(keyExtractor.apply(value));
  }

  /** Adds the given objects to the tag */
  @SafeVarargs
  @CanIgnoreReturnValue
  public final IntrinsicTagAppender<T> add(T... values) {
    for (T value : values) {
      add(value);
    }
    return this;
  }

  /** Adds the given objects to the tag */
  @CanIgnoreReturnValue
  public IntrinsicTagAppender<T> addValues(Collection<? extends T> values) {
    for (T value : values) {
      add(value);
    }
    return this;
  }

  /** Adds the given object as an optional entry */
  @CanIgnoreReturnValue
  public IntrinsicTagAppender<T> addOptional(T value) {
    return addOptional(keyExtractor.apply(value));
  }

  /** Adds the given object to the remove list */
  @CanIgnoreReturnValue
  public IntrinsicTagAppender<T> remove(T value) {
    return remove(keyExtractor.apply(value));
  }

  /** Adds the given objects to the remove list */
  @SafeVarargs
  @CanIgnoreReturnValue
  public final IntrinsicTagAppender<T> remove(T first, T... values) {
    remove(first);
    for (T value : values) {
      remove(value);
    }
    return this;
  }


  /* IDs */

  /** Adds the given ID as an optional entry */
  @CanIgnoreReturnValue
  public IntrinsicTagAppender<T> addOptional(Identifier id) {
    builder.addOptionalElement(id);
    return this;
  }

  /** Adds the given tag ID as an optional tag */
  @CanIgnoreReturnValue
  public IntrinsicTagAppender<T> addOptionalTag(Identifier id) {
    builder.addOptionalTag(id);
    return this;
  }


  /* Base methods */

  @Override
  public IntrinsicTagAppender<T> add(ResourceKey<T> element) {
    builder.addElement(element.identifier());
    return this;
  }

  @Override
  public IntrinsicTagAppender<T> addOptional(ResourceKey<T> element) {
    builder.addOptionalElement(element.identifier());
    return this;
  }

  @Override
  public IntrinsicTagAppender<T> addTag(TagKey<T> tag) {
    builder.addTag(tag.location());
    return this;
  }

  @Override
  public IntrinsicTagAppender<T> addOptionalTag(TagKey<T> tag) {
    builder.addOptionalTag(tag.location());
    return this;
  }

  @Override
  public IntrinsicTagAppender<T> add(TagEntry entry) {
    builder.add(entry);
    return this;
  }

  @Override
  public IntrinsicTagAppender<T> replace(boolean value) {
    builder.setReplace(value);
    return this;
  }

  @Override
  public IntrinsicTagAppender<T> remove(TagKey<T> tag) {
    builder.remove(TagEntry.tag(tag.location()));
    return this;
  }

  @Override
  public IntrinsicTagAppender<T> remove(ResourceKey<T> element) {
    builder.removeElement(element.identifier());
    return this;
  }

  @SafeVarargs
  @Override
  public final IntrinsicTagAppender<T> addTags(TagKey<T>... values) {
    for (TagKey<T> value : values) {
      addTag(value);
    }
    return this;
  }

  @SafeVarargs
  @Override
  public final IntrinsicTagAppender<T> addOptionalTags(TagKey<T>... values) {
    for (TagKey<T> value : values) {
      addOptionalTag(value);
    }
    return this;
  }

  @Override
  public IntrinsicTagAppender<T> replace() {
    return replace(true);
  }
}
