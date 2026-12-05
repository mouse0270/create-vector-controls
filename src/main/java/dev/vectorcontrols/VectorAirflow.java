package dev.vectorcontrols;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.equipment.armor.DivingBootsItem;
import com.simibubi.create.content.kinetics.fan.AirCurrent;
import dev.eriksonn.aeronautics.content.blocks.propeller.behaviour.PropellerActorBehaviour;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;

/** The airflow query follows the tilted cylinder, including the broad-phase bounds. */
final class VectorAirflow extends PropellerActorBehaviour {
    private final VectorPropellerEntity owner;
    VectorAirflow(VectorPropellerEntity owner) { super(owner,owner); this.owner=owner; }
    @Override public boolean addToGoggleTooltip(java.util.List<net.minecraft.network.chat.Component> tooltip,boolean sneaking){
        if(!owner.isUnderwater())return super.addToGoggleTooltip(tooltip,sneaking);
        if(!owner.isActive())return false;
        dev.eriksonn.aeronautics.data.AeroLang.emptyLine(tooltip);
        dev.eriksonn.aeronautics.data.AeroLang.blockName(owner.getBlockState()).text(":").forGoggles(tooltip);
        var thrust=dev.eriksonn.aeronautics.data.AeroLang.pixelNewton(Math.abs(owner.getScaledThrust())).style(net.minecraft.ChatFormatting.AQUA).component();
        dev.eriksonn.aeronautics.data.AeroLang.translate("propeller.thrust",thrust).style(net.minecraft.ChatFormatting.GRAY).forGoggles(tooltip,1);
        var flow=dev.eriksonn.aeronautics.data.AeroLang.translate("unit.meters_per_second",String.format(java.util.Locale.ROOT,"%.2f",Math.abs(owner.getAirflow()))).style(net.minecraft.ChatFormatting.AQUA).component();
        tooltip.add(net.minecraft.network.chat.Component.literal("     ").append(net.minecraft.network.chat.Component.translatable("tooltip.vectorcontrols.water_flow",flow).withStyle(net.minecraft.ChatFormatting.GRAY)));
        return true;
    }
    @Override public void pushEntities() {
        double speed=getAirflowTickSpeed();
        if(Math.abs(speed)<1e-8) return;
        Vector3d origin=new Vector3d(getPos().getX()+.5,getPos().getY()+.5,getPos().getZ()+.5).fma(owner.getOffset(),owner.forward());
        Vector3d axis=owner.direction().mul(Math.signum(speed));
        var ship=Sable.HELPER.getContaining(owner);
        if(ship!=null) {ship.logicalPose().transformPosition(origin);ship.logicalPose().transformNormal(axis);}
        double length=Math.abs(getParticleRange()), radius=owner.getRadius();
        Vector3d end=new Vector3d(origin).fma(length,axis);
        AABB box=new AABB(vec(origin),vec(end)).inflate(radius);
        double pressure=Math.min(1,DimensionPhysicsData.getAirPressure(getWorld(),origin));
        for(Entity entity:getWorld().getEntities(null,box)) {
            if(entity instanceof AbstractContraptionEntity || AirCurrent.isPlayerCreativeFlying(entity) || DivingBootsItem.isWornBy(entity)) continue;
            Vec3 c=entity.getBoundingBox().getCenter();
            Vector3d relative=new Vector3d(c.x,c.y,c.z).sub(origin);
            double along=relative.dot(axis);
            if(along<=0 || along>length || relative.fma(-along,axis).lengthSquared()>=radius*radius) continue;
            Vec3 start=new Vec3(c.x-axis.x*along,c.y-axis.y*along,c.z-axis.z*along);
            if(getWorld().clip(new ClipContext(start,c,ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,entity)).getType()!=HitResult.Type.MISS) continue;
            double acceleration=2.2*Math.abs(speed)*(entity.isShiftKeyDown()?.125:1)*Math.exp(-along*.2)*pressure;
            Vec3 old=entity.getDeltaMovement();
            entity.setDeltaMovement(old.add(Math.clamp(axis.x*acceleration-old.x,-5,5)*.125,
                Math.clamp(axis.y*acceleration-old.y,-5,5)*.125,Math.clamp(axis.z*acceleration-old.z,-5,5)*.125));
            entity.fallDistance=0;
        }
    }
    private static Vec3 vec(Vector3d v) {return new Vec3(v.x,v.y,v.z);}
}
