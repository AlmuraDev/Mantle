package slimeknights.mantle.fluid;

import lombok.Getter;
import net.minecraft.advancements.triggers.CriteriaTriggers;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.transfer.ItemAccessResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import slimeknights.mantle.util.TranslationHelper;

/** Implements filling a bucket with an NBT fluid */
@Getter
public class PotionBucketItem extends PotionItem {
  /** Effect duration multiplier for potion buckets */
  public static final float DURATION_SCALE = 2.5f;
  /** Time in seconds to drink a potion bucket, 3x the duration of potion bottles */
  private static final float DRINK_SECONDS = 4.8f;

  private final Fluid fluid;
  public PotionBucketItem(Fluid fluid, Properties builder) {
    super(builder
      .component(DataComponents.POTION_CONTENTS, PotionContents.EMPTY)
      .component(DataComponents.POTION_DURATION_SCALE, DURATION_SCALE)
      .component(DataComponents.CONSUMABLE, Consumables.defaultDrink().consumeSeconds(DRINK_SECONDS).build()));
    this.fluid = fluid;
  }

  /** Gets the translation key for the potion in the given contents, matching the format of {@link PotionContents#getName(String)} */
  public static String getPotionName(PotionContents contents, String prefix) {
    return prefix + contents.customName().or(() -> contents.potion().map(p -> p.value().name())).orElse("empty");
  }

  @Override
  public Component getName(ItemStack stack) {
    String baseKey = getDescriptionId();
    PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
    String bucketKey = getPotionName(contents, baseKey + ".effect.");
    if (TranslationHelper.canTranslate(bucketKey)) {
      return Component.translatable(bucketKey);
    }
    // default to filling with the contents
    return Component.translatable(baseKey + ".contents", contents.getName("item.minecraft.potion.effect."));
  }

  @Override
  public ItemStack getDefaultInstance() {
    ItemStack stack = new ItemStack(this);
    stack.set(DataComponents.POTION_CONTENTS, new PotionContents(Potions.AWKWARD));
    return stack;
  }

  @Override
  public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity living) {
    Player player = living instanceof Player p ? p : null;
    if (player instanceof ServerPlayer serverPlayer) {
      CriteriaTriggers.CONSUME_ITEM.trigger(serverPlayer, stack);
    }

    // effects are 2.5x duration
    if (level instanceof ServerLevel serverLevel) {
      PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
      float scale = stack.getOrDefault(DataComponents.POTION_DURATION_SCALE, DURATION_SCALE);
      contents.forEachEffect(instance -> {
        MobEffect effect = instance.getEffect().value();
        if (effect.isInstantaneous()) {
          effect.applyInstantaneousEffect(serverLevel, player, player, living, instance.getAmplifier(), scale);
        } else {
          living.addEffect(instance);
        }
      }, scale);
    }

    if (player != null) {
      player.awardStat(Stats.ITEM_USED.get(this));
      stack.consume(1, player);
    }

    if (player == null || !player.hasInfiniteMaterials()) {
      if (stack.isEmpty()) {
        return new ItemStack(Items.BUCKET);
      }
      if (player != null) {
        player.getInventory().add(new ItemStack(Items.BUCKET));
      }
    }
    living.gameEvent(GameEvent.DRINK);
    return stack;
  }


  /** Fluid handler capability for the potion bucket */
  public static class PotionBucketWrapper extends ItemAccessResourceHandler<FluidResource> {
    private final Fluid fluid;
    private final Item bucket;
    public PotionBucketWrapper(Fluid fluid, ItemAccess access) {
      super(access, 1);
      this.fluid = fluid;
      this.bucket = access.getResource().getItem();
    }

    @Override
    protected FluidResource getResourceFrom(ItemResource accessResource, int index) {
      if (accessResource.is(bucket)) {
        return FluidResource.of(fluid, accessResource.getComponentsPatch());
      }
      return FluidResource.EMPTY;
    }

    @Override
    protected int getAmountFrom(ItemResource accessResource, int index) {
      return accessResource.is(bucket) ? FluidType.BUCKET_VOLUME : 0;
    }

    @Override
    protected ItemResource update(ItemResource accessResource, int index, FluidResource newResource, int newAmount) {
      // emptying gives an empty bucket
      if (newAmount == 0) {
        return ItemResource.of(Items.BUCKET);
      }
      // a full bucket is unchanged, partial buckets are not possible
      if (newAmount == FluidType.BUCKET_VOLUME && newResource.equals(getResourceFrom(accessResource, index))) {
        return accessResource;
      }
      return ItemResource.EMPTY;
    }

    @Override
    protected int getCapacity(int index, FluidResource resource) {
      return FluidType.BUCKET_VOLUME;
    }
  }
}
