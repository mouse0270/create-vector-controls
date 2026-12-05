package dev.vectorcontrols.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.vectorcontrols.*;
import net.createmod.ponder.api.scene.*;
import net.createmod.ponder.foundation.instruction.TickingInstruction;
import net.minecraft.core.*;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.joml.Vector3d;

/** Uses Aeronautics' helicopter schematic at runtime; animation and captions are ours. */
public final class GyroScenes {
    public static final BlockPos BEARING=new BlockPos(4,4,4);
    public static final String[] STAGES={"intro","level","steer","invert","release","limit","lock","restore"};
    public static final double[] ROLL={0,10,10,10,10,25,10,10};
    public static final int[] LEFT={0,0,15,15,0,0,0,0};
    public static final boolean[] INVERT={false,false,false,true,false,false,false,false};
    public static int snapshotTick(int stage){return 120+140*stage;}
    public static void stabilize(SceneBuilder builder,SceneBuildingUtil util){
        var s=new CreateSceneBuilder(builder);
        s.title("gyro_stabilization","Gyroscopic leveling and wireless steering");
        s.configureBasePlate(0,0,9);s.scaleSceneView(.8f);s.setSceneOffsetY(-2);
        s.showBasePlate();
        s.world().setBlock(BEARING,VectorPropellers.GYRO_BEARING_BLOCK.get().defaultBlockState().setValue(BlockStateProperties.FACING,Direction.UP),false);
        var hull=util.select().fromTo(2,1,2,6,2,6).add(util.select().fromTo(3,3,3,4,3,5)).add(util.select().position(BEARING));
        var ship=s.world().showIndependentSection(hull,Direction.DOWN);
        var rotor=s.world().showIndependentSection(util.select().fromTo(1,5,1,7,5,7),Direction.DOWN);
        var pivot=new Vec3(4.5,4.75,4.5);
        s.world().configureCenterOfRotation(ship,pivot);s.world().configureCenterOfRotation(rotor,pivot);
        s.world().setKineticSpeed(hull,32);
        s.addInstruction(new TickingInstruction(false,1200){
            @Override public void tick(net.createmod.ponder.foundation.PonderScene p){
                super.tick(p);
                var be=(VectorBearingEntity)p.getWorld().getBlockEntity(BEARING);
                var body=p.resolve(ship);var blades=p.resolve(rotor);
                if(body==null||blades==null)return;
                double roll=body.getAnimatedRotation().z;
                var worldDirection=new Vector3d(be.thrustDirection).rotateZ(Math.toRadians(roll));
                double tilt=Math.toDegrees(Math.atan2(-worldDirection.x,worldDirection.y));
                blades.setAnimatedRotation(new Vec3(0,(totalTicks-remainingTicks)*3.2,tilt),false);
                be.setAngle((totalTicks-remainingTicks)*3.2f);
            }
        });
        s.idle(20);
        double previousRoll=0;Vector3d previousSteer=new Vector3d(0,0,1);
        for(int stage=0;stage<STAGES.length;stage++){
            final int index=stage;
            var desired=Steering.controls(LEFT[stage],0,0,0,INVERT[stage],30);
            for(int frame=1;frame<=40;frame++){
                double alpha=frame/40.0,roll=previousRoll+(ROLL[stage]-previousRoll)*alpha;
                var steering=new Vector3d(previousSteer).lerp(desired,alpha).normalize();
                s.addInstruction(p->{
                    p.resolve(ship).setAnimatedRotation(new Vec3(0,0,roll),false);
                    var be=(VectorBearingEntity)p.getWorld().getBlockEntity(BEARING);
                    var tag=be.saveWithFullMetadata(p.getWorld().registryAccess());
                    tag.putDouble("BearingSteerX",steering.x);tag.putDouble("BearingSteerY",steering.y);tag.putDouble("BearingSteerZ",steering.z);
                    tag.putBoolean("IsPowered",index==6);
                    be.loadWithComponents(tag,p.getWorld().registryAccess());
                    be.steeringMode.setValue(INVERT[index]?1:0);
                    be.setStrictTilt(new Vector3d(0,1,0).rotateZ(Math.toRadians(-roll)),1,1);
                });s.idle(1);
            }
            s.overlay().showText(95).sharedText("gyro."+STAGES[stage]).independent(-65).attachKeyFrame();
            if(stage==2||stage==3)s.overlay().showControls(pivot.add(1,1,0),net.createmod.catnip.math.Pointing.DOWN,90).withItem(com.simibubi.create.AllItems.LINKED_CONTROLLER.asStack()).rightClick();
            s.idle(100);previousRoll=ROLL[stage];previousSteer=desired;
        }
        s.markAsFinished();
    }
}
