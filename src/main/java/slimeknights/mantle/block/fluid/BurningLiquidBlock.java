package slimeknights.mantle.block.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

import java.util.function.BiFunction;

/** Liquid block setting the entity on fire */
public class BurningLiquidBlock extends LiquidBlock {
  /** Burn time in seconds. Lava uses 15 */
  private final int burnTime;
  /** Damage from being in the fluid, lava uses 4 */
  private final float damage;
  public BurningLiquidBlock(FlowingFluid fluid, Properties properties, int burnTime, float damage) {
    super(fluid, properties);
    this.burnTime = burnTime;
    this.damage = damage;
  }

  @Override
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    if (!entity.fireImmune() && entity.getFluidTypeHeight(fluid.getFluidType()) > 0) {
      entity.igniteForSeconds(burnTime);
      if (level instanceof ServerLevel serverLevel && entity.hurtServer(serverLevel, entity.damageSources().lava(), damage)) {
        entity.playSound(SoundEvents.GENERIC_BURN, 0.4F, 2.0F + level.getRandom().nextFloat() * 0.4F);
      }
    }
  }

  /**
   * Creates a new block constructor for use in {@link slimeknights.mantle.registration.deferred.FluidDeferredRegister.Builder#block(BlockBehaviour.Properties, BiFunction)}
   * @param burnTime  Burn time in seconds
   * @param damage    Damage from being in the fluid
   * @return  Block constructor
   */
  public static BiFunction<FlowingFluid, BlockBehaviour.Properties, LiquidBlock> createBurning(int burnTime, float damage) {
    return (fluid, props) -> new BurningLiquidBlock(fluid, props, burnTime, damage);
  }
}
