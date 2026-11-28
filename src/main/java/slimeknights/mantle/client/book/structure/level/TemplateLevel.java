// Credit to Immersive Engineering and blusunrize for this class
// See: https://github.com/BluSunrize/ImmersiveEngineering/blob/1.18/src/main/java/blusunrize/immersiveengineering/common/util/fakeworld/TemplateWorld.java
package slimeknights.mantle.client.book.structure.level;

import lombok.Getter;
import lombok.experimental.Accessors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.particles.ExplosionParticleInfo;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.random.WeightedList;
import net.minecraft.world.TickRateManager;
import net.minecraft.world.attribute.EnvironmentAttributeSystem;
import net.minecraft.world.clock.ClockManager;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.item.crafting.RecipeAccess;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.ColorResolver;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.gameevent.GameEvent.Context;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.ticks.BlackholeTickAccess;
import net.minecraft.world.ticks.LevelTickAccess;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.model.data.ModelData;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * World implementation for the book structures.
 * Also acts as a {@link BlockAndTintGetter} so the blocks can be passed directly to the block model renderer.
 */
@SuppressWarnings("UnstableApiUsage")
public class TemplateLevel extends Level implements BlockAndTintGetter {
  private final Map<MapId, MapItemSavedData> maps = new HashMap<>();
  @Getter
  private final Scoreboard scoreboard = new Scoreboard();
  @Getter @Accessors(fluent = true)
  private final TickRateManager tickRateManager = new TickRateManager();
  @Getter
  private final TemplateChunkSource chunkSource;
  @Getter
  private final WorldBorder worldBorder = new WorldBorder();
  private final EnvironmentAttributeSystem environmentAttributes = EnvironmentAttributeSystem.builder().build();
  private final Holder<Biome> plains;

  public TemplateLevel(List<StructureBlockInfo> blocks, Predicate<BlockPos> shouldShow) {
    super(
      FakeLevelData.INSTANCE, Level.OVERWORLD, getClientLevel().registryAccess(),
      getClientLevel().registryAccess().lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(BuiltinDimensionTypes.OVERWORLD),
      true, false, 0, 0
    );
    this.plains = getPlains(this.registryAccess());
    this.chunkSource = new TemplateChunkSource(blocks, this, shouldShow);
  }

  /** Gets the client level, which must exist to show a structure */
  private static ClientLevel getClientLevel() {
    return Objects.requireNonNull(Minecraft.getInstance().level);
  }

  /** Gets the plains biome, used for all template positions */
  static Holder<Biome> getPlains(RegistryAccess registryAccess) {
    return registryAccess.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS);
  }

  @Override
  public FeatureFlagSet enabledFeatures() {
    return FeatureFlagSet.of();
  }

  @Override
  public RecipeAccess recipeAccess() {
    return getClientLevel().recipeAccess();
  }

  @Override
  public ClockManager clockManager() {
    return getClientLevel().clockManager();
  }

  @Override
  public EnvironmentAttributeSystem environmentAttributes() {
    return this.environmentAttributes;
  }

  @Override
  public int getSeaLevel() {
    return 63;
  }


  /* Blocks */

  @Override
  public String gatherChunkSourceStats() {
    return chunkSource.gatherStats();
  }

  @Override
  public Holder<Biome> getUncachedNoiseBiome(int x, int y, int z) {
    return this.plains;
  }

  @Override
  public void sendBlockUpdated(BlockPos pos, BlockState oldState, BlockState newState, int flags) {}

  @Override
  public void destroyBlockProgress(int breakerId, BlockPos pos, int progress) {}

  @Override
  public CardinalLighting cardinalLighting() {
    return CardinalLighting.DEFAULT;
  }

  @Override
  public int getBlockTint(BlockPos pos, ColorResolver resolver) {
    return resolver.getColor(this.plains.value(), pos.getX(), pos.getZ());
  }

  @Override
  public ModelData getModelData(BlockPos pos) {
    BlockEntity blockEntity = this.getBlockEntity(pos);
    return blockEntity != null ? blockEntity.getModelData() : ModelData.EMPTY;
  }


  /* Spawn */

  @Override
  public void setRespawnData(LevelData.RespawnData respawnData) {
    FakeLevelData.INSTANCE.setSpawn(respawnData);
  }

  @Override
  public LevelData.RespawnData getRespawnData() {
    return FakeLevelData.INSTANCE.getRespawnData();
  }


  /* Ticks */

  @Nonnull
  @Override
  public LevelTickAccess<Block> getBlockTicks() {
    return BlackholeTickAccess.emptyLevelList();
  }

  @Nonnull
  @Override
  public LevelTickAccess<Fluid> getFluidTicks() {
    return BlackholeTickAccess.emptyLevelList();
  }


  /* Entities */

  @Nullable
  @Override
  public Entity getEntity(int id) {
    return null;
  }

  @Override
  public List<? extends Player> players() {
    return List.of();
  }

  @Override
  public List<PartEntity<?>> dragonParts() {
    return List.of();
  }

  @Override
  protected LevelEntityGetter<Entity> getEntities() {
    return FakeEntityGetter.INSTANCE;
  }


  /* Maps. TODO: do we need this? */

  @Nullable
  @Override
  public MapItemSavedData getMapData(MapId mapId) {
    return this.maps.get(mapId);
  }


  /* Sounds */

  @Override
  public void playSeededSound(@Nullable Entity except, double x, double y, double z, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {}

  @Override
  public void playSeededSound(@Nullable Entity except, Entity sourceEntity, Holder<SoundEvent> sound, SoundSource source, float volume, float pitch, long seed) {}


  /* Events */

  @Override
  public void explode(@Nullable Entity source, @Nullable DamageSource damageSource, @Nullable ExplosionDamageCalculator damageCalculator, double x, double y, double z, float r, boolean fire, Level.ExplosionInteraction interactionType,
                      ParticleOptions smallExplosionParticles, ParticleOptions largeExplosionParticles, WeightedList<ExplosionParticleInfo> blockParticles, Holder<SoundEvent> explosionSound) {}

  @Override
  public void levelEvent(@Nullable Entity source, int type, BlockPos pos, int data) {}

  @Override
  public void gameEvent(Holder<GameEvent> event, Vec3 position, Context context) {}
}
