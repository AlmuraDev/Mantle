package slimeknights.mantle.client.model.util;

import net.minecraft.client.resources.model.ModelDebugName;
import net.minecraft.client.resources.model.ResolvedModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.client.resources.model.sprite.TextureSlots;
import net.minecraft.resources.Identifier;
import slimeknights.mantle.Mantle;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Collection;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.NoSuchElementException;
import java.util.Set;

/**
 * Iterator over the texture slot data of a {@link ResolvedModel} and its parents, starting from the given model.
 * Also contains helpers for working with texture references, as {@link TextureSlots} does not expose references directly.
 */
public class ModelTextureIteratable implements Iterable<TextureSlots.Data> {
  /** Path prefix used for texture reference probes */
  private static final String PROBE_PATH = "mantle_reference_probe/";
  /** Debug name for probe resolving */
  private static final ModelDebugName PROBE_NAME = () -> "mantle reference probe";

  /** Initial model for iteration */
  @Nullable
  private final ResolvedModel startModel;

  /**
   * Creates an iterable over the given model
   * @param model  Model
   */
  public ModelTextureIteratable(@Nullable ResolvedModel model) {
    this.startModel = model;
  }

  /** Creates an iterable over the given model */
  public static ModelTextureIteratable of(@Nullable ResolvedModel model) {
    return new ModelTextureIteratable(model);
  }

  @Override
  public Iterator<TextureSlots.Data> iterator() {
    return new DataIterator(startModel);
  }

  /** Iterator implementation */
  private static class DataIterator implements Iterator<TextureSlots.Data> {
    /** current model in the iterator */
    @Nullable
    private ResolvedModel model;

    private DataIterator(@Nullable ResolvedModel model) {
      this.model = model;
    }

    @Override
    public boolean hasNext() {
      return model != null;
    }

    @Override
    public TextureSlots.Data next() {
      if (model == null) {
        throw new NoSuchElementException();
      }
      TextureSlots.Data data = model.wrapped().textureSlots();
      model = model.parent();
      return data;
    }
  }


  /* Helpers */

  /** Gets the names of all texture slots defined anywhere in the model chain, child first */
  public static Set<String> getSlotNames(@Nullable ResolvedModel model) {
    Set<String> names = new LinkedHashSet<>();
    for (TextureSlots.Data data : of(model)) {
      names.addAll(data.values().keySet());
    }
    return names;
  }

  /**
   * Resolves the texture slots for the given model, with the given values taking precedence over everything in the model chain.
   * References to any overridden slot will resolve to the override.
   * @param model      Model to resolve
   * @param overrides  Texture overrides, each key is the slot name
   * @param debugName  Name for error logging
   * @return  Resolved slots
   */
  public static TextureSlots resolveWithOverrides(@Nullable ResolvedModel model, Map<String,Material> overrides, ModelDebugName debugName) {
    TextureSlots.Resolver resolver = new TextureSlots.Resolver();
    if (!overrides.isEmpty()) {
      TextureSlots.Data.Builder builder = new TextureSlots.Data.Builder();
      for (Entry<String,Material> entry : overrides.entrySet()) {
        builder.addTexture(entry.getKey(), entry.getValue());
      }
      resolver.addLast(builder.build());
    }
    for (TextureSlots.Data data : of(model)) {
      resolver.addLast(data);
    }
    return resolver.resolve(debugName);
  }

  /** Creates a material used to detect references to the given slot */
  private static Material probe(String slot) {
    // slot names may use characters identifiers do not allow (e.g. legBottom), so the name is hex encoded
    return new Material(Mantle.getResource(PROBE_PATH + HexFormat.of().formatHex(slot.getBytes(StandardCharsets.UTF_8))));
  }

  /** Reverses the encoding from {@link #probe(String)}, returning an empty string if the path is not a valid probe */
  private static String decodeProbe(String encoded) {
    try {
      return new String(HexFormat.of().parseHex(encoded), StandardCharsets.UTF_8);
    } catch (IllegalArgumentException e) {
      return "";
    }
  }

  /**
   * Creates a texture slots instance where each of the targets resolves to a probe material, for use in {@link #getProbeTarget(TextureSlots, String)}
   * @param model    Model to probe
   * @param targets  Target slot names
   * @return  Probe texture slots
   */
  public static TextureSlots createProbe(@Nullable ResolvedModel model, Collection<String> targets) {
    Map<String,Material> probes = new HashMap<>();
    for (String target : targets) {
      probes.put(target, probe(target));
    }
    return resolveWithOverrides(model, probes, PROBE_NAME);
  }

  /**
   * Gets the target slot the given slot or reference resolves through, using a texture slots instance created by {@link #createProbe(ResolvedModel, Collection)}.
   * If the slot references multiple targets through a chain, the first target in the chain is returned.
   * @param probe      Probe slots
   * @param reference  Slot name, optionally prefixed with {@code #}
   * @return  Target name, or an empty string if it does not reference any target
   */
  public static String getProbeTarget(TextureSlots probe, String reference) {
    if (reference.isEmpty()) {
      return "";
    }
    Material material = probe.getMaterial(reference);
    if (material != null) {
      Identifier sprite = material.sprite();
      if (sprite.getNamespace().equals(Mantle.modId) && sprite.getPath().startsWith(PROBE_PATH)) {
        return decodeProbe(sprite.getPath().substring(PROBE_PATH.length()));
      }
    }
    return "";
  }

  /**
   * Finds all slots in the model chain that resolve through any of the given targets, including the targets themselves.
   * @param model    Model to check
   * @param targets  Slot names to search for
   * @return  Set of all slot names that resolve to any target
   */
  public static Set<String> findReferences(@Nullable ResolvedModel model, Collection<String> targets) {
    TextureSlots probe = createProbe(model, targets);
    Set<String> result = new LinkedHashSet<>(targets);
    for (String slot : getSlotNames(model)) {
      if (!getProbeTarget(probe, slot).isEmpty()) {
        result.add(slot);
      }
    }
    return result;
  }
}
