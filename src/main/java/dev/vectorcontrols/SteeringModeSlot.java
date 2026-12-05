package dev.vectorcontrols;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.INamedIconOptions;
import com.simibubi.create.foundation.gui.AllIcons;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Native Create value-setting UI on the center of the propeller's front face. */
public final class SteeringModeSlot extends ValueBoxTransform.Sided {
    @Override protected Vec3 getSouthLocation(){return new Vec3(.5,.5,.75);}
    @Override protected boolean isSideActive(BlockState state,Direction side){return side==state.getValue(VectorPropellerBlock.FACING);}
    @Override public Vec3 getLocalOffset(net.minecraft.world.level.LevelAccessor level,net.minecraft.core.BlockPos pos,BlockState state){
        if(level.getBlockEntity(pos) instanceof VectorPropellerEntity marine && marine.assembly!=null){var c=marine.rotorCenter().sub(pos.getX(),pos.getY(),pos.getZ()).fma(.375,marine.forward());return new Vec3(c.x,c.y,c.z);} if(!(state.getBlock() instanceof VectorSmartPropellerBlock))return super.getLocalOffset(level,pos,state);
        return new Vec3(.5,.5,.5).add(Vec3.atLowerCornerOf(state.getValue(VectorPropellerBlock.FACING).getNormal()).scale(.625));
    }
    @Override public boolean testHit(net.minecraft.world.level.LevelAccessor level,net.minecraft.core.BlockPos pos,BlockState state,Vec3 hit){
        if(level.getBlockEntity(pos) instanceof VectorPropellerEntity marine && marine.assembly!=null){if(!isSideActive(state,getSide()))return false;
            // The shared hub is rendered between four blocks. Minecraft's ray hits the
            // housing behind it, so test the front-plane footprint rather than depth.
            var delta=hit.subtract(getLocalOffset(level,pos,state));
            var normal=Vec3.atLowerCornerOf(state.getValue(VectorPropellerBlock.FACING).getNormal());
            return delta.subtract(normal.scale(delta.dot(normal))).lengthSqr()<.35*.35;} if(!(state.getBlock() instanceof VectorSmartPropellerBlock))return super.testHit(level,pos,state,hit);
        if(!isSideActive(state,getSide()))return false;
        return Math.abs(hit.x-.5)<.25 && Math.abs(hit.z-.5)<.25;
    }
    public enum Mode implements INamedIconOptions {
        NORMAL(AllIcons.I_REFRESH,"normal"), INVERTED(AllIcons.I_ROTATE_CCW,"inverted");
        private final AllIcons icon;
        private final String key;
        Mode(AllIcons icon,String key){this.icon=icon;this.key="vectorcontrols.steering."+key;}
        @Override public AllIcons getIcon(){return icon;}
        @Override public String getTranslationKey(){return key;}
    }
}




