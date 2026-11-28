package slimeknights.mantle.registration.deferred;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** {@link DeferredRegister} for loot condition codecs, providing a non-supplier register method. Loot condition types are now just their codec. */
public class LootConditionDeferredRegister extends DeferredRegister<MapCodec<? extends LootItemCondition>> {
  public LootConditionDeferredRegister(String namespace) {
    super(Registries.LOOT_CONDITION_TYPE, namespace);
  }

  /** Registers a loot condition from the given codec */
  public <C extends LootItemCondition> DeferredHolder<MapCodec<? extends LootItemCondition>, MapCodec<C>> register(String name, MapCodec<C> codec) {
    return register(name, () -> codec);
  }
}
