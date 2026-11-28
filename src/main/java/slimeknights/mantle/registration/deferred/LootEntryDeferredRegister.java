package slimeknights.mantle.registration.deferred;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** {@link DeferredRegister} for loot pool entry codecs, providing a non-supplier register method. Loot entry types are now just their codec. */
public class LootEntryDeferredRegister extends DeferredRegister<MapCodec<? extends LootPoolEntryContainer>> {
  public LootEntryDeferredRegister(String namespace) {
    super(Registries.LOOT_POOL_ENTRY_TYPE, namespace);
  }

  /** Registers a loot entry from the given codec */
  public <E extends LootPoolEntryContainer> DeferredHolder<MapCodec<? extends LootPoolEntryContainer>, MapCodec<E>> register(String name, MapCodec<E> codec) {
    return register(name, () -> codec);
  }
}
