package slimeknights.mantle.fluid;

import com.google.common.collect.Maps;
import it.unimi.dsi.fastutil.shorts.Short2BooleanMap;
import it.unimi.dsi.fastutil.shorts.Short2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.shorts.Short2ObjectMap;
import it.unimi.dsi.fastutil.shorts.Short2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.LiquidBlockContainer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;

import java.util.Map;

/** Fluid where up is down and down is up */
public abstract class InvertedFluid extends BaseFlowingFluid {
  protected InvertedFluid(Properties properties) {
    super(properties);
  }

  @Override
  public Vec3 getFlow(BlockGetter level, BlockPos pos, FluidState fluid) {
    double xHeight = 0.0D;
    double zHeight = 0.0D;
    BlockPos.MutableBlockPos mutable = new BlockPos.MutableBlockPos();

    for (Direction direction : Direction.Plane.HORIZONTAL) {
      mutable.setWithOffset(pos, direction);
      FluidState sideFluid = level.getFluidState(mutable);
      if (this.affectsFlow(sideFluid)) {
        float sideHeight = sideFluid.getOwnHeight();
        float deltaHeight = 0.0F;
        if (sideHeight == 0.0F) {
          if (!level.getBlockState(mutable).is(BlockTags.BLOCKS_FLUID_FLOW)) {
            BlockPos above = mutable.above();
            FluidState aboveFluid = level.getFluidState(above);
            if (this.affectsFlow(aboveFluid)) {
              sideHeight = aboveFluid.getOwnHeight();
              if (sideHeight > 0.0F) {
                deltaHeight = fluid.getOwnHeight() - sideHeight + 0.8888889F;
              }
            }
          }
        } else if (sideHeight > 0.0F) {
          deltaHeight = fluid.getOwnHeight() - sideHeight;
        }

        if (deltaHeight != 0.0F) {
          xHeight += direction.getStepX() * deltaHeight;
          zHeight += direction.getStepZ() * deltaHeight;
        }
      }
    }

    Vec3 vector = new Vec3(xHeight, 0.0D, zHeight);
    if (fluid.getValue(FALLING)) {
      for (Direction direction : Direction.Plane.HORIZONTAL) {
        mutable.setWithOffset(pos, direction);
        if (this.isSolidFace(level, mutable, direction) || this.isSolidFace(level, mutable.below(), direction)) {
          vector = vector.normalize().add(0.0D, 6.0D, 0.0D);
          break;
        }
      }
    }

    return vector.normalize();
  }

  @Override
  protected boolean isSolidFace(BlockGetter level, BlockPos neighbor, Direction side) {
    BlockState block = level.getBlockState(neighbor);
    FluidState fluid = level.getFluidState(neighbor);
    return !fluid.getType().isSame(this) && (side == Direction.DOWN || !(block.getBlock() instanceof IceBlock) && block.isFaceSturdy(level, neighbor, side));
  }


  /* Copies of private vanilla helpers */

  /** Checks if the given block can hold any fluid */
  private static boolean canHoldAnyFluid(BlockState state) {
    return state.getBlock() instanceof LiquidBlockContainer || state.is(BlockTags.WASHED_AWAY_BY_FLUIDS);
  }

  /** Checks if the given block can hold the given fluid */
  private static boolean canHoldSpecificFluid(BlockGetter level, BlockPos pos, BlockState state, Fluid newFluid) {
    return !(state.getBlock() instanceof LiquidBlockContainer container) || container.canPlaceLiquid(null, level, pos, state, newFluid);
  }

  /** Checks if the fluid may pass from the source to the target, ignoring the fluid type */
  private boolean canMaybePassThrough(BlockGetter level, BlockPos sourcePos, BlockState sourceState, Direction direction, BlockPos testPos, BlockState testState, FluidState testFluidState) {
    return !this.isSourceBlockOfThisType(testFluidState) && canHoldAnyFluid(testState) && canPassThroughWall(direction, level, sourcePos, sourceState, testPos, testState);
  }

  /** Checks if the position above the given position is a hole the fluid will rise into */
  private boolean isWaterHole(BlockGetter level, BlockPos pos, BlockState block, BlockPos spreadPos, BlockState spreadBlock) {
    // recreation swapping downs for ups
    return canPassThroughWall(Direction.UP, level, pos, block, spreadPos, spreadBlock)
      && (spreadBlock.getFluidState().getType().isSame(this) || canHoldFluid(level, spreadPos, spreadBlock, this.getFlowing()));
  }

  /** Spreads the fluid to the sides */
  private void spreadToSides(ServerLevel level, BlockPos pos, FluidState fluid, BlockState block) {
    int neighbor = fluid.getAmount() - this.getDropOff(level);
    if (fluid.getValue(FALLING)) {
      neighbor = 7;
    }
    if (neighbor > 0) {
      for (Map.Entry<Direction, FluidState> entry : this.getSpread(level, pos, block).entrySet()) {
        Direction spread = entry.getKey();
        BlockPos neighborPos = pos.relative(spread);
        this.spreadTo(level, neighborPos, level.getBlockState(neighborPos), spread, entry.getValue());
      }
    }
  }


  /* Spreading */

  @Override
  protected void spread(ServerLevel level, BlockPos pos, BlockState block, FluidState fluid) {
    // recreation that swaps downs for ups
    if (!fluid.isEmpty()) {
      BlockPos above = pos.above();
      BlockState aboveBlock = level.getBlockState(above);
      FluidState aboveFluid = aboveBlock.getFluidState();
      if (this.canMaybePassThrough(level, pos, block, Direction.UP, above, aboveBlock, aboveFluid)) {
        FluidState newAboveFluid = this.getNewLiquid(level, above, aboveBlock);
        Fluid newAboveType = newAboveFluid.getType();
        if (aboveFluid.canBeReplacedWith(level, above, newAboveType, Direction.UP) && canHoldSpecificFluid(level, above, aboveBlock, newAboveType)) {
          this.spreadTo(level, above, aboveBlock, Direction.UP, newAboveFluid);
          if (this.sourceNeighborCount(level, pos) >= 3) {
            this.spreadToSides(level, pos, fluid, block);
          }
          return;
        }
      }
      if (fluid.isSource() || !this.isWaterHole(level, pos, block, above, aboveBlock)) {
        this.spreadToSides(level, pos, fluid, block);
      }
    }
  }

  @Override
  protected FluidState getNewLiquid(ServerLevel level, BlockPos pos, BlockState block) {
    int maxSide = 0;
    int sourceSides = 0;

    for (Direction direction : Direction.Plane.HORIZONTAL) {
      BlockPos side = pos.relative(direction);
      BlockState sideBlock = level.getBlockState(side);
      FluidState sideFluid = sideBlock.getFluidState();
      if (sideFluid.getType().isSame(this) && canPassThroughWall(direction, level, pos, block, side, sideBlock)) {
        if (sideFluid.isSource() && EventHooks.canCreateFluidSource(level, side, sideBlock)) {
          sourceSides++;
        }
        maxSide = Math.max(maxSide, sideFluid.getAmount());
      }
    }

    if (sourceSides >= 2) {
      BlockState aboveBlock = level.getBlockState(pos.above());
      FluidState aboveFluid = aboveBlock.getFluidState();
      if (aboveBlock.isSolid() || this.isSourceBlockOfThisType(aboveFluid)) {
        return this.getSource(false);
      }
    }

    BlockPos below = pos.below();
    BlockState belowBlock = level.getBlockState(below);
    FluidState belowFluid = belowBlock.getFluidState();
    if (!belowFluid.isEmpty() && belowFluid.getType().isSame(this) && canPassThroughWall(Direction.DOWN, level, pos, block, below, belowBlock)) {
      return this.getFlowing(8, true);
    }
    int newHeight = maxSide - this.getDropOff(level);
    return newHeight <= 0 ? Fluids.EMPTY.defaultFluidState() : this.getFlowing(newHeight, false);
  }

  /** Caches used while finding the spread directions, replacement for the private vanilla spread context */
  private class InvertedSpreadContext {
    private final BlockGetter level;
    private final BlockPos origin;
    private final Short2ObjectMap<BlockState> stateCache = new Short2ObjectOpenHashMap<>();
    private final Short2BooleanMap holeCache = new Short2BooleanOpenHashMap();

    private InvertedSpreadContext(BlockGetter level, BlockPos origin) {
      this.level = level;
      this.origin = origin;
    }

    private short getCacheKey(BlockPos pos) {
      int relativeX = pos.getX() - this.origin.getX();
      int relativeZ = pos.getZ() - this.origin.getZ();
      return (short)((relativeX + 128 & 0xFF) << 8 | relativeZ + 128 & 0xFF);
    }

    public BlockState getBlockState(BlockPos pos) {
      return this.stateCache.computeIfAbsent(getCacheKey(pos), k -> this.level.getBlockState(pos));
    }

    public boolean isHole(BlockPos pos) {
      return this.holeCache.computeIfAbsent(getCacheKey(pos), key -> {
        BlockState state = this.getBlockState(pos);
        BlockPos above = pos.above();
        return InvertedFluid.this.isWaterHole(this.level, pos, state, above, this.level.getBlockState(above));
      });
    }
  }

  /** Gets the distance to the nearest hole the fluid can rise into */
  private int getSlopeDistance(LevelReader level, BlockPos pos, int pass, Direction from, BlockState state, InvertedSpreadContext context) {
    int lowest = 1000;
    for (Direction direction : Direction.Plane.HORIZONTAL) {
      if (direction != from) {
        BlockPos testPos = pos.relative(direction);
        BlockState testState = context.getBlockState(testPos);
        FluidState testFluidState = testState.getFluidState();
        if (this.canPassThrough(level, this.getFlowing(), pos, state, direction, testPos, testState, testFluidState)) {
          if (context.isHole(testPos)) {
            return pass;
          }
          if (pass < this.getSlopeFindDistance(level)) {
            int distance = this.getSlopeDistance(level, testPos, pass + 1, direction.getOpposite(), testState, context);
            if (distance < lowest) {
              lowest = distance;
            }
          }
        }
      }
    }
    return lowest;
  }

  @Override
  protected Map<Direction, FluidState> getSpread(ServerLevel level, BlockPos pos, BlockState block) {
    int lowest = 1000;
    Map<Direction, FluidState> result = Maps.newEnumMap(Direction.class);
    InvertedSpreadContext context = null;

    for (Direction direction : Direction.Plane.HORIZONTAL) {
      BlockPos testPos = pos.relative(direction);
      BlockState testState = level.getBlockState(testPos);
      FluidState testFluidState = testState.getFluidState();
      if (this.canMaybePassThrough(level, pos, block, direction, testPos, testState, testFluidState)) {
        FluidState newFluid = this.getNewLiquid(level, testPos, testState);
        if (canHoldSpecificFluid(level, testPos, testState, newFluid.getType())) {
          if (context == null) {
            context = new InvertedSpreadContext(level, pos);
          }
          int distance = context.isHole(testPos) ? 0 : this.getSlopeDistance(level, testPos, 1, direction.getOpposite(), testState, context);
          if (distance < lowest) {
            result.clear();
          }
          if (distance <= lowest) {
            if (testFluidState.canBeReplacedWith(level, testPos, newFluid.getType(), direction)) {
              result.put(direction, newFluid);
            }
            lowest = distance;
          }
        }
      }
    }

    return result;
  }

  public static class Flowing extends InvertedFluid {
    public Flowing(Properties properties) {
      super(properties);
      this.registerDefaultState(this.getStateDefinition().any().setValue(LEVEL, 7));
    }

    @Override
    protected void createFluidStateDefinition(StateDefinition.Builder<Fluid, FluidState> builder) {
      super.createFluidStateDefinition(builder);
      builder.add(LEVEL);
    }

    @Override
    public int getAmount(FluidState state) {
      return state.getValue(LEVEL);
    }

    @Override
    public boolean isSource(FluidState state) {
      return false;
    }
  }

  public static class Source extends InvertedFluid {
    public Source(Properties properties) {
      super(properties);
    }

    @Override
    public int getAmount(FluidState state) {
      return 8;
    }

    @Override
    public boolean isSource(FluidState state) {
      return true;
    }
  }
}
