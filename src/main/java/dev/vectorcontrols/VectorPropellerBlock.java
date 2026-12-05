package dev.vectorcontrols;

import com.simibubi.create.AllItems;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlock;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import java.util.List;

public class VectorPropellerBlock extends BasePropellerBlock {
    public VectorPropellerBlock(Properties properties) { super(properties); }
    @Override public BlockEntityType<? extends BasePropellerBlockEntity> getBlockEntityType() { return VectorPropellers.ENTITY.get(); }
    public static Vector3d channelNormal(Direction facing, int channel) {
        Vector3d f=new Vector3d(facing.getStepX(),facing.getStepY(),facing.getStepZ());
        Vector3d right=Steering.right(f), up=new Vector3d(right).cross(f).normalize();
        return switch(channel) {case 0 -> right.negate(); case 1 -> right; case 2 -> up.negate(); default -> up;};
    }
    public static Vector3d slotPosition(Direction facing, int channel, boolean first) {
        Vector3d f=new Vector3d(facing.getStepX(),facing.getStepY(),facing.getStepZ()), n=channelNormal(facing,channel);
        Vector3d tangent=new Vector3d(n).cross(f).normalize();
        return new Vector3d(.5,.5,.5).fma(-.28,f).fma(.505,n).fma(first?-.15625:.15625,tangent);
    }
    /** Local coordinates relative to the member receiving the render or interaction. */
    public static Vector3d slotPosition(SteeringHost host,int channel,boolean first){
        var p=slotPosition(host.getBlockDirection(),channel,first);
        if(host instanceof VectorPropellerEntity be && be.assembly!=null){
            var pos=be.getBlockPos();var center=be.rotorCenter().sub(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);
            p.add(center).fma(.5,channelNormal(host.getBlockDirection(),channel));
        }
        return p;
    }
    public static Slot slotAt(SteeringHost host,Direction face,Vec3 localHit){
        if(host instanceof VectorPropellerEntity be && be.assembly!=null){
            var pos=be.getBlockPos();var center=be.rotorCenter().sub(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5);
            localHit=localHit.subtract(center.x,center.y,center.z).subtract(Vec3.atLowerCornerOf(face.getNormal()).scale(.5));
        }
        return slotAt(host.getBlockDirection(),face,localHit);
    }
    public record Slot(int channel, boolean first) {}
    /** Shared by client hover and server interaction, so a highlight always selects the same slot. */
    public static Slot slotAt(Direction facing, Direction face, Vec3 localHit) {
        if(face.getAxis()==facing.getAxis())return null;
        Vector3d f=new Vector3d(facing.getStepX(),facing.getStepY(),facing.getStepZ());
        Vector3d normal=new Vector3d(face.getStepX(),face.getStepY(),face.getStepZ());
        for(int channel=0;channel<4;channel++) {
            if(channelNormal(facing,channel).dot(normal)<.99)continue;
            Vector3d tangent=new Vector3d(normal).cross(f);
            for(boolean first:new boolean[]{true,false}) {
                Vector3d delta=new Vector3d(localHit.x,localHit.y,localHit.z).sub(slotPosition(facing,channel,first));
                if(Math.abs(delta.dot(tangent))<=.14 && Math.abs(delta.dot(f))<=.14 && Math.abs(delta.dot(normal))<=.10)
                    return new Slot(channel,first);
            }
        }
        return null;
    }
    private boolean configure(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit, ItemStack stack) {
        if (!player.mayBuild() || !(level.getBlockEntity(pos) instanceof VectorPropellerEntity be)) return false;
        Slot slot=slotAt(be,hit.getDirection(),hit.getLocation().subtract(Vec3.atLowerCornerOf(pos)));
        if(slot==null)return false;
        int channel=slot.channel();boolean first=slot.first();
        if(!level.isClientSide) {
            be.steeringReceivers()[channel].frequency(first,stack);
            player.displayClientMessage(Component.translatable("tooltip.vectorcontrols.frequency_changed",VectorPropellerEntity.channelName(channel),first?1:2,
                    stack.isEmpty()?Component.translatable("tooltip.vectorcontrols.frequency_cleared"):stack.getHoverName()),true);
        }
        return true;
    }
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if(AllItems.WRENCH.isIn(stack) || AllItems.LINKED_CONTROLLER.isIn(stack)) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return configure(state,level,pos,player,hit,stack)?ItemInteractionResult.sidedSuccess(level.isClientSide):ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return configure(state,level,pos,player,hit,ItemStack.EMPTY)?InteractionResult.sidedSuccess(level.isClientSide):InteractionResult.PASS;
    }

}





