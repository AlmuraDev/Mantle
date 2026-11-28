package slimeknights.mantle.data;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagBuilder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.BlockTagCopyingItemTagProvider;
import slimeknights.mantle.registration.object.BlockItemTagKey;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/** Extension of {@link BlockTagCopyingItemTagProvider} with support for copying using {@link BlockItemTagKey}, and for adding items directly. */
@SuppressWarnings("unused")  // API
public abstract class ItemTagProviderExtension extends BlockTagCopyingItemTagProvider {
  /** Key extractor for items */
  protected static final Function<Item,ResourceKey<Item>> KEY_EXTRACTOR = item -> BuiltInRegistries.ITEM.getResourceKey(item).orElseThrow();

  public ItemTagProviderExtension(PackOutput output, CompletableFuture<Provider> lookupProvider, CompletableFuture<TagLookup<Block>> blockTags, String modId) {
    super(output, lookupProvider, blockTags, modId);
  }

  /** Copies the block tag to the item tag in the given tag key pair. */
  protected void copy(BlockItemTagKey tags) {
    super.copy(tags.block(), tags.item());
  }

  /** Copies the block tags to the item tags in the given tag key pairs. */
  protected void copy(BlockItemTagKey... tags) {
    for (BlockItemTagKey tag : tags) {
      copy(tag);
    }
  }

  @Override
  protected BlockItemTagAppender tag(TagKey<Item> tag) {
    TagBuilder tagbuilder = this.getOrCreateRawBuilder(tag);
    return new BlockItemTagAppender(tagbuilder, KEY_EXTRACTOR);
  }

  /** Creates a tag for a block item */
  protected BlockItemTagAppender tag(BlockItemTagKey tag) {
    return tag(tag.item());
  }

  /** Extension of {@link IntrinsicTagAppender} adding a helper to add a {@link BlockItemTagKey}. For simplicity, it must be called first. */
  public static class BlockItemTagAppender extends IntrinsicTagAppender<Item> {
    protected BlockItemTagAppender(TagBuilder builder, Function<Item, ResourceKey<Item>> keyExtractor) {
      super(builder, keyExtractor);
    }

    /** Adds the block item tag to the builder */
    @CanIgnoreReturnValue
    public BlockItemTagAppender addTag(BlockItemTagKey tag) {
      addTag(tag.item());
      return this;
    }

    /** Adds the block item tag to the builder */
    @CanIgnoreReturnValue
    public BlockItemTagAppender addTags(BlockItemTagKey... tags) {
      for (BlockItemTagKey tag : tags) {
        addTag(tag);
      }
      return this;
    }
  }
}
