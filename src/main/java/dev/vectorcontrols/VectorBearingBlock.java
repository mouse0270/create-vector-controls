package dev.vectorcontrols;
import com.simibubi.create.AllItems;
import dev.eriksonn.aeronautics.content.blocks.propeller.bearing.gyroscopic_propeller_bearing.GyroscopicPropellerBearingBlock;
import dev.eriksonn.aeronautics.content.blocks.propeller.bearing.gyroscopic_propeller_bearing.GyroscopicPropellerBearingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
public final class VectorBearingBlock extends GyroscopicPropellerBearingBlock {
    public final boolean gyroscopic;
    public VectorBearingBlock(Properties properties,boolean gyroscopic){super(properties);this.gyroscopic=gyroscopic;}
    @Override public BlockEntityType<? extends GyroscopicPropellerBearingBlockEntity> getBlockEntityType(){return gyroscopic?VectorPropellers.GYRO_BEARING_ENTITY.get():VectorPropellers.BEARING_ENTITY.get();}
    private boolean configure(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit,ItemStack stack){
        if(!player.mayBuild()||player.isShiftKeyDown()||!(level.getBlockEntity(pos) instanceof VectorBearingEntity be))return false;
        var slot=VectorPropellerBlock.slotAt(be.getBlockDirection(),hit.getDirection(),hit.getLocation().subtract(Vec3.atLowerCornerOf(pos)));
        if(slot==null)return false;
        if(!level.isClientSide)be.receivers[slot.channel()].frequency(slot.first(),stack);
        return true;
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(AllItems.WRENCH.isIn(stack)||AllItems.LINKED_CONTROLLER.isIn(stack))return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if(configure(state,level,pos,player,hit,stack))return ItemInteractionResult.sidedSuccess(level.isClientSide);
        return super.useItemOn(stack,state,level,pos,player,hand,hit);
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(configure(state,level,pos,player,hit,ItemStack.EMPTY))return InteractionResult.sidedSuccess(level.isClientSide);
        if(!player.mayBuild()||player.isShiftKeyDown())return InteractionResult.PASS;
        if(!level.isClientSide&&level.getBlockEntity(pos) instanceof VectorBearingEntity be)be.toggleAssembly();
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
