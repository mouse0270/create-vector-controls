package dev.vectorcontrols.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import dev.vectorcontrols.VectorPropellerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3d;

final class SlotTransform extends ValueBoxTransform {
    private final int channel;
    private final boolean first;
    SlotTransform(int channel,boolean first){this.channel=channel;this.first=first;}
    @Override public Vec3 getLocalOffset(LevelAccessor level,BlockPos pos,BlockState state){
        Direction facing=state.getValue(VectorPropellerBlock.FACING);
        Vector3d p=(level.getBlockEntity(pos) instanceof dev.vectorcontrols.SteeringHost host ? VectorPropellerBlock.slotPosition(host,channel,first) : VectorPropellerBlock.slotPosition(facing,channel,first)).fma(.001,VectorPropellerBlock.channelNormal(facing,channel));
        return new Vec3(p.x,p.y,p.z);
    }
    @Override public void rotate(LevelAccessor level,BlockPos pos,BlockState state,PoseStack pose){
        Vector3d n=VectorPropellerBlock.channelNormal(state.getValue(VectorPropellerBlock.FACING),channel);
        pose.mulPose(new Quaternionf().rotationTo(0,0,-1,(float)n.x,(float)n.y,(float)n.z));
    }
    @Override public float getScale(){return .5f;}
}




