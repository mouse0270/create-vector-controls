package dev.vectorcontrols;

import dev.eriksonn.aeronautics.index.AeroBlocks;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.smart_propeller.SmartPropellerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

/** Keeps the Smart Propeller's floor/ceiling mounting and horizontal hinge axis. */
public final class VectorSmartPropellerBlock extends VectorPropellerBlock {
    public VectorSmartPropellerBlock(Properties properties){super(properties);registerDefaultState(defaultBlockState().setValue(FACING,Direction.UP).setValue(BlockStateProperties.HORIZONTAL_AXIS,Direction.Axis.Z));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){super.createBlockStateDefinition(builder);builder.add(BlockStateProperties.HORIZONTAL_AXIS);}
     @Override public net.minecraft.world.level.block.entity.BlockEntityType<? extends dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlockEntity> getBlockEntityType(){return VectorPropellers.SMART_ENTITY.get();}
    public static BlockState nativeState(BlockState state){return AeroBlocks.SMART_PROPELLER.getDefaultState().setValue(SmartPropellerBlock.CEILING,state.getValue(FACING)==Direction.DOWN).setValue(BlockStateProperties.HORIZONTAL_AXIS,state.getValue(BlockStateProperties.HORIZONTAL_AXIS)).setValue(REVERSED,state.getValue(REVERSED));}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){
        BlockState nativeState=AeroBlocks.SMART_PROPELLER.get().getStateForPlacement(context);
        return defaultBlockState().setValue(FACING,nativeState.getValue(SmartPropellerBlock.CEILING)?Direction.DOWN:Direction.UP).setValue(BlockStateProperties.HORIZONTAL_AXIS,nativeState.getValue(BlockStateProperties.HORIZONTAL_AXIS));
    }
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return nativeState(state).getShape(level,pos,context);}
    @Override public InteractionResult onWrenched(BlockState state,UseOnContext context){
        BlockState next=context.getClickedFace()==state.getValue(FACING)?state.cycle(REVERSED):state.cycle(BlockStateProperties.HORIZONTAL_AXIS);
        context.getLevel().setBlock(context.getClickedPos(),next,3);
        IWrenchable.playRotateSound(context.getLevel(),context.getClickedPos());return InteractionResult.SUCCESS;
    }
    @Override public BlockState rotate(BlockState state,Rotation rotation){
        Direction axis=Direction.get(Direction.AxisDirection.POSITIVE,state.getValue(BlockStateProperties.HORIZONTAL_AXIS));
        return state.setValue(BlockStateProperties.HORIZONTAL_AXIS,rotation.rotate(axis).getAxis());
    }
}

