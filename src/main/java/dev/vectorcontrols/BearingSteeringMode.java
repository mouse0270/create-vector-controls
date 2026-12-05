package dev.vectorcontrols;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
public final class BearingSteeringMode extends ScrollOptionBehaviour<SteeringModeSlot.Mode> {
    public static final BehaviourType<BearingSteeringMode> TYPE=new BehaviourType<>();
    public BearingSteeringMode(VectorBearingEntity be){super(SteeringModeSlot.Mode.class,Component.translatable("vectorcontrols.steering.title"),be,new FrontSlot());}
    @Override public BehaviourType<?> getType(){return TYPE;}
    @Override public int netId(){return 1;}
    @Override public String getClipboardKey(){return "VectorSteeringMode";}
    @Override public void write(CompoundTag tag,HolderLookup.Provider registries,boolean packet){CompoundTag own=new CompoundTag();super.write(own,registries,packet);tag.put("SteeringMode",own);}
    @Override public void read(CompoundTag tag,HolderLookup.Provider registries,boolean packet){super.read(tag.getCompound("SteeringMode"),registries,packet);value=Math.clamp(value,0,1);}
    @Override public boolean bypassesInput(ItemStack stack){return com.simibubi.create.AllItems.LINKED_CONTROLLER.isIn(stack)||com.simibubi.create.AllItems.WRENCH.isIn(stack);}
    @Override public void onShortInteract(Player player,InteractionHand hand,Direction side,BlockHitResult hit){if(!getWorld().isClientSide&&player.mayBuild()&&player.getItemInHand(hand).isEmpty())((VectorBearingEntity)blockEntity).toggleAssembly();}
    private static final class FrontSlot extends ValueBoxTransform.Sided {
        @Override protected Vec3 getSouthLocation(){return new Vec3(.5,.5,1);}
        @Override protected boolean isSideActive(BlockState state,Direction side){return side==state.getValue(VectorBearingBlock.FACING);}
    }
    /** The existing push/pull selector stays on the upper side rim, clear of frequency plates. */
    public static final class ThrustSlot extends ValueBoxTransform.Sided {
        @Override protected Vec3 getSouthLocation(){return new Vec3(.5,.5,1);}
        @Override protected boolean isSideActive(BlockState state,Direction side){return side.getAxis()!=state.getValue(VectorBearingBlock.FACING).getAxis();}
        @Override public Vec3 getLocalOffset(LevelAccessor level,BlockPos pos,BlockState state){return Vec3.atLowerCornerOf(getSide().getNormal()).scale(.5).add(.5,.5,.5).add(Vec3.atLowerCornerOf(state.getValue(VectorBearingBlock.FACING).getNormal()).scale(.3125));}
        @Override public float getScale(){return .35f;}
    }
}
