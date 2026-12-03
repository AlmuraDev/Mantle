package slimeknights.mantle.block.fluid;

import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;

import java.util.function.BiFunction;
import java.util.function.Supplier;

/** Liquid block applying a mob effect to entities inside */
public class MobEffectLiquidBlock extends LiquidBlock {
  private final Supplier<MobEffectInstance> effect;
  public MobEffectLiquidBlock(FlowingFluid fluid, Properties properties, Supplier<MobEffectInstance> effect) {
    super(fluid, properties);
    this.effect = effect;
  }

  @Override
  protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effectApplier, boolean isPrecise) {
    if (entity.getFluidTypeHeight(fluid.getFluidType()) > 0 && entity instanceof LivingEntity living) {
      applyEffect(living, effect.get());
    }
  }

  /** Applies the effect to an entity inside the fluid. Override to change how the effect is applied, such as to control which items cure it. */
  protected void applyEffect(LivingEntity living, MobEffectInstance effect) {
    living.addEffect(effect);
  }

  /**
   * Creates a new block constructor for use in {@link slimeknights.mantle.registration.deferred.FluidDeferredRegister.Builder#block(BlockBehaviour.Properties, BiFunction)}
   * @param effect  Effect to apply to entities in the fluid
   * @return  Block constructor
   */
  public static BiFunction<FlowingFluid, BlockBehaviour.Properties, LiquidBlock> createEffect(Supplier<MobEffectInstance> effect) {
    return (fluid, props) -> new MobEffectLiquidBlock(fluid, props, effect);
  }
}
