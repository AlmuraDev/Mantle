package slimeknights.mantle.data;

import com.google.errorprone.annotations.CanIgnoreReturnValue;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagBuilder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import slimeknights.mantle.registration.object.BlockItemTagKey;

import java.util.concurrent.CompletableFuture;
import java.util.function.Function;

/** Extension of {@link BlockTagsProvider} with support for creating tags with {@link BlockItemTagKey}, and for adding blocks directly. */
public abstract class BlockTagProviderExtension extends BlockTagsProvider {
  /** Key extractor for blocks */
  protected static final Function<Block,ResourceKey<Block>> KEY_EXTRACTOR = block -> BuiltInRegistries.BLOCK.getResourceKey(block).orElseThrow();

  public BlockTagProviderExtension(PackOutput output, CompletableFuture<Provider> lookupProvider, String modId) {
    super(output, lookupProvider, modId);
  }

  @Override
  protected BlockItemTagAppender tag(TagKey<Block> tag) {
    TagBuilder tagbuilder = this.getOrCreateRawBuilder(tag);
    return new BlockItemTagAppender(tagbuilder, KEY_EXTRACTOR);
  }

  /** Creates a tag for a block item */
  protected BlockItemTagAppender tag(BlockItemTagKey tag) {
    return tag(tag.block());
  }

  /** Extension of {@link IntrinsicTagAppender} adding a helper to add a {@link BlockItemTagKey}. For simplicity, it must be called first. */
  public static class BlockItemTagAppender extends IntrinsicTagAppender<Block> {
    protected BlockItemTagAppender(TagBuilder builder, Function<Block, ResourceKey<Block>> keyExtractor) {
      super(builder, keyExtractor);
    }

    /** Adds the block item tag to the builder */
    @CanIgnoreReturnValue
    public BlockItemTagAppender addTag(BlockItemTagKey tag) {
      addTag(tag.block());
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
