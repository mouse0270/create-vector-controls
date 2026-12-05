package dev.vectorcontrols;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

/** Original marine variant; the shared block supplies frequency and controller interactions. */
public final class UnderwaterPropellerBlock extends VectorPropellerBlock implements SimpleWaterloggedBlock {
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty GROUPED=net.minecraft.world.level.block.state.properties.BooleanProperty.create("grouped");
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty ANDESITE_FINISH=net.minecraft.world.level.block.state.properties.BooleanProperty.create("andesite_finish");
    public UnderwaterPropellerBlock(Properties properties){super(properties);registerDefaultState(defaultBlockState().setValue(BlockStateProperties.WATERLOGGED,false).setValue(GROUPED,false).setValue(ANDESITE_FINISH,false));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){super.createBlockStateDefinition(builder);builder.add(BlockStateProperties.WATERLOGGED,GROUPED,ANDESITE_FINISH);}
    @Override protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack,BlockState state,net.minecraft.world.level.Level level,BlockPos pos,net.minecraft.world.entity.player.Player player,net.minecraft.world.InteractionHand hand,net.minecraft.world.phys.BlockHitResult hit){
        boolean andesite=com.simibubi.create.AllItems.ANDESITE_ALLOY.isIn(stack);
        if(!player.mayBuild()||(!andesite&&!com.simibubi.create.AllItems.BRASS_INGOT.isIn(stack)))return super.useItemOn(stack,state,level,pos,player,hand,hit);
        var be=MarineAssembly.member(level,pos);
        // Both materials remain valid frequency items; plates always take priority.
        if(be==null||slotAt(be,hit.getDirection(),hit.getLocation().subtract(net.minecraft.world.phys.Vec3.atLowerCornerOf(pos)))!=null)
            return super.useItemOn(stack,state,level,pos,player,hand,hit);
        if(!level.isClientSide){
            MarineAssembly.finishChanged(be,andesite);
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("tooltip.vectorcontrols.finish_changed",
                    net.minecraft.network.chat.Component.translatable("finish.vectorcontrols."+(andesite?"andesite":"brass"))),true);
        }
        return net.minecraft.world.ItemInteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return super.getStateForPlacement(context).setValue(BlockStateProperties.WATERLOGGED,context.getLevel().getFluidState(context.getClickedPos()).getType()==Fluids.WATER);}
    @Override public FluidState getFluidState(BlockState state){return state.getValue(BlockStateProperties.WATERLOGGED)?Fluids.WATER.getSource(false):super.getFluidState(state);}
    @Override public net.minecraft.world.item.ItemStack getCloneItemStack(net.minecraft.world.level.LevelReader level,BlockPos pos,BlockState state){
        var stack=super.getCloneItemStack(level,pos,state);
        if(state.getValue(ANDESITE_FINISH))stack.set(net.minecraft.core.component.DataComponents.BLOCK_STATE,
                net.minecraft.world.item.component.BlockItemStateProperties.EMPTY.with(ANDESITE_FINISH,true));
        return stack;
    }
    @Override public BlockState updateShape(BlockState state,Direction side,BlockState neighbor,LevelAccessor level,BlockPos pos,BlockPos neighborPos){
        if(state.getValue(BlockStateProperties.WATERLOGGED))level.scheduleTick(pos,Fluids.WATER,Fluids.WATER.getTickDelay(level));
        return super.updateShape(state,side,neighbor,level,pos,neighborPos);
    }
    @Override public net.minecraft.world.InteractionResult onWrenched(BlockState state,net.minecraft.world.item.context.UseOnContext context){
        var level=context.getLevel();var be=MarineAssembly.member(level,context.getClickedPos());var group=be==null?null:be.assembly;
        var result=super.onWrenched(state,context);var after=level.getBlockState(context.getClickedPos());
        if(!level.isClientSide&&group!=null&&after.getBlock()==this&&after.getValue(REVERSED)!=state.getValue(REVERSED)){
            for(var pos:group.members()){var member=MarineAssembly.member(level,pos);if(member!=null)level.setBlock(pos,member.getBlockState().setValue(REVERSED,after.getValue(REVERSED)),3);}
        }
        return result;
    }
}


