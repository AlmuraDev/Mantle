// Credit to Immersive Engineering and blusunrize for this class
// See: https://github.com/BluSunrize/ImmersiveEngineering/blob/1.18/src/main/java/blusunrize/immersiveengineering/common/util/fakeworld/FakeSpawnInfo.java
package slimeknights.mantle.client.book.structure.level;

import net.minecraft.world.Difficulty;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.storage.WritableLevelData;

/** Fake level data for {@link TemplateLevel} */
class FakeLevelData implements WritableLevelData {
  public static final FakeLevelData INSTANCE = new FakeLevelData();

  private FakeLevelData() {}

  private LevelData.RespawnData respawnData = LevelData.RespawnData.DEFAULT;

  @Override
  public LevelData.RespawnData getRespawnData() {
    return this.respawnData;
  }

  @Override
  public void setSpawn(LevelData.RespawnData respawnData) {
    this.respawnData = respawnData;
  }

  @Override
  public long getGameTime() {
    return 0;
  }

  @Override
  public boolean isHardcore() {
    return false;
  }

  @Override
  public Difficulty getDifficulty() {
    return Difficulty.PEACEFUL;
  }

  @Override
  public boolean isDifficultyLocked() {
    return false;
  }
}
