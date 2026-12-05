package dev.vectorcontrols;

import dev.ryanhcode.sable.Sable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.FluidTags;
import org.joml.Vector3d;

/** Water sampling runs on the game thread; physics reads the resulting immutable scalar. */
public final class WaterPropulsion {
    private WaterPropulsion(){}
    public static double flowScaling(double flow,double axialVelocity){return Math.abs(flow)<.001?1:Math.clamp((flow+axialVelocity)/flow,0,1); }
    public static boolean inWater(VectorPropellerEntity owner,Vector3d local){
        var level=owner.getLevel();
        var ship=Sable.HELPER.getContaining(owner);
        var localPos=BlockPos.containing(local.x,local.y,local.z);
        // Solid blocks on the vessel cannot masquerade as open water.
        if(ship!=null && !localPos.equals(owner.getBlockPos()) && (owner.assembly==null||!owner.assembly.members().contains(localPos)) && !level.getBlockState(localPos).getCollisionShape(level,localPos).isEmpty())return false;
        var point=new Vector3d(local);
        // On a ship always sample the actual world, never carried waterlogged block state.
        if(ship!=null)ship.logicalPose().transformPosition(point);
        var pos=BlockPos.containing(point.x,point.y,point.z);
        var fluid=level.getFluidState(pos);
        return fluid.is(FluidTags.WATER) && point.y<pos.getY()+fluid.getHeight(level,pos);
    }
    public static double immersion(VectorPropellerEntity owner){
        var pos=owner.getBlockPos();var d=owner.direction();
        var center=owner.rotorCenter().fma(owner.getOffset(),owner.forward());
        var right=Steering.right(d);var up=new Vector3d(right).cross(d).normalize();
        int wet=0;
        // Nine disk samples make thrust fade near the surface instead of switching at the housing.
        if(inWater(owner,center))wet++;
        for(int i=0;i<8;i++){
            double angle=i*Math.PI/4;
            if(inWater(owner,new Vector3d(center).fma(owner.getRadius()*.8*Math.cos(angle),right).fma(owner.getRadius()*.8*Math.sin(angle),up)))wet++;
        }
        return wet/9.0;
    }
    public static void bubbles(VectorPropellerEntity owner){
        var level=owner.getLevel();if(!level.isClientSide || owner.immersion()==0 || level.random.nextInt(3)!=0)return;
        var d=owner.direction();var r=Steering.right(d);var u=new Vector3d(r).cross(d).normalize();var pos=owner.getBlockPos();
        var p=owner.rotorCenter().fma(owner.getOffset(),owner.forward()).fma((level.random.nextDouble()-.5)*.7,r).fma((level.random.nextDouble()-.5)*.7,u);
        if(!inWater(owner,p))return;
        d.mul(Math.clamp(owner.getAirflow()/20,-5,5));
        var ship=Sable.HELPER.getContaining(owner);if(ship!=null){ship.logicalPose().transformPosition(p);ship.logicalPose().transformNormal(d);}
        level.addParticle(ParticleTypes.BUBBLE,p.x,p.y,p.z,d.x,d.y,d.z);
    }
}

