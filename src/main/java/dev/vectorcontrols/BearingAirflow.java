package dev.vectorcontrols;
import dev.eriksonn.aeronautics.content.blocks.propeller.bearing.gyroscopic_propeller_bearing.GyroActorBehaviour;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.equipment.armor.DivingBootsItem;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
/** Keeps Aeronautics' per-sail airflow layers, with bounds following the steered axis. */
final class BearingAirflow extends GyroActorBehaviour<VectorBearingEntity> {
    private final VectorBearingEntity owner;
    BearingAirflow(VectorBearingEntity owner){super(owner);this.owner=owner;}
    @Override public void pushEntities(){
        if(propellerLayers.isEmpty()||Math.abs(getAirflowTickSpeed())<1e-8)return;
        Vector3d origin=new Vector3d(getPos().getX()+.5,getPos().getY()+.5,getPos().getZ()+.5),axis=new Vector3d(owner.thrustDirection);
        var ship=Sable.HELPER.getContaining(owner);if(ship!=null){ship.logicalPose().transformPosition(origin);ship.logicalPose().transformNormal(axis);}
        axis.normalize();double flow=Math.signum(owner.getThrust()),range=getParticleRange(),radius=0,min=Double.POSITIVE_INFINITY,max=Double.NEGATIVE_INFINITY;
        for(var layer:propellerLayers){radius=Math.max(radius,layer.outerRadius());min=Math.min(min,layer.offset()+Math.min(range,0));max=Math.max(max,layer.offset()+Math.max(range,0));}
        AABB bounds=new AABB(vec(new Vector3d(origin).fma(min,axis)),vec(new Vector3d(origin).fma(max,axis))).inflate(radius);
        double pressure=Math.min(1,DimensionPhysicsData.getAirPressure(getWorld(),origin));
        for(var entity:getWorld().getEntities(null,bounds)){
            if(entity instanceof AbstractContraptionEntity||AirCurrent.isPlayerCreativeFlying(entity)||DivingBootsItem.isWornBy(entity))continue;
            Vec3 center=entity.getBoundingBox().getCenter();Vector3d relative=new Vector3d(center.x,center.y,center.z).sub(origin);
            double distance=relative.dot(axis),radial=relative.fma(-distance,axis).lengthSquared(),scale=0,nearest=0;
            for(var layer:propellerLayers){
                double along=(distance-layer.offset())*flow;if(along<=0||radial>=layer.outerRadiusSquared())continue;
                double inner=layer.innerRadius()>0&&radial<layer.innerRadiusSquared()?(layer.innerRadiusSquared()-radial)/(layer.innerRadius()*layer.outerRadius()):0;
                double candidate=Math.exp(-along*.2-inner*inner*12);if(candidate>scale){scale=candidate;nearest=along;}
            }
            if(scale<=0)continue;
            Vec3 start=center.subtract(axis.x*flow*nearest,axis.y*flow*nearest,axis.z*flow*nearest);
            if(getWorld().clip(new ClipContext(start,center,ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,entity)).getType()!=HitResult.Type.MISS)continue;
            double acceleration=2.2*getAirflowTickSpeed()*(entity.isShiftKeyDown()?.125:1)*scale*pressure;Vec3 old=entity.getDeltaMovement();
            entity.setDeltaMovement(old.add(Math.clamp(axis.x*acceleration-old.x,-5,5)*.125,Math.clamp(axis.y*acceleration-old.y,-5,5)*.125,Math.clamp(axis.z*acceleration-old.z,-5,5)*.125));entity.fallDistance=0;
        }
    }
    private static Vec3 vec(Vector3d v){return new Vec3(v.x,v.y,v.z);}
}
