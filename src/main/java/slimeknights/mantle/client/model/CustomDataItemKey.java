package slimeknights.mantle.client.model;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import slimeknights.mantle.data.loadable.primitive.StringLoadable;
import slimeknights.mantle.data.loadable.record.RecordLoadable;

/**
 * Item key reading a string from the stack's custom data component, the replacement for the 1.20 {@code nbt_key} field.
 * Used in {@link ItemKeyModel} JSON as {@code "item_key": {"type": "mantle:custom_data", "key": "..."}}.
 * @param key  Key in the custom data compound holding the string
 */
public record CustomDataItemKey(String key) implements ItemKey {
  public static final RecordLoadable<CustomDataItemKey> LOADER = RecordLoadable.create(
    StringLoadable.DEFAULT.requiredField("key", CustomDataItemKey::key),
    CustomDataItemKey::new);

  @Override
  public String getKey(ItemStack stack) {
    CustomData data = stack.get(DataComponents.CUSTOM_DATA);
    if (data != null && data.contains(key)) {
      return data.copyTag().getStringOr(key, "");
    }
    return "";
  }

  @Override
  public RecordLoadable<CustomDataItemKey> getLoader() {
    return LOADER;
  }
}
