package slimeknights.mantle.registration.deferred;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.functions.LootItemFunction;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import slimeknights.mantle.registration.holder.DeferredLootFunction;

/** {@link DeferredRegister} for loot function codecs, providing a non-supplier register method. Loot function types are now just their codec. */
public class LootFunctionDeferredRegister extends DeferredRegister<MapCodec<? extends LootItemFunction>> {
  public LootFunctionDeferredRegister(String namespace) {
    super(Registries.LOOT_FUNCTION_TYPE, namespace);
  }

  @SuppressWarnings("unchecked")
  @Override
  protected <I extends MapCodec<? extends LootItemFunction>> DeferredHolder<MapCodec<? extends LootItemFunction>, I> createHolder(ResourceKey<? extends Registry<MapCodec<? extends LootItemFunction>>> registryKey, Identifier key) {
    // the holder is generic in its value type, so the cast is fine
    return (DeferredHolder<MapCodec<? extends LootItemFunction>, I>) (DeferredHolder<?,?>) DeferredLootFunction.createType(ResourceKey.create(registryKey, key));
  }

  /** Registers a loot function from the given codec */
  @SuppressWarnings("unchecked")
  public <T extends LootItemFunction> DeferredLootFunction<T> register(String name, MapCodec<T> codec) {
    return (DeferredLootFunction<T>) (DeferredHolder<?,?>) register(name, () -> codec);
  }
}
