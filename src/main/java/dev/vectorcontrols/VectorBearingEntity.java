package dev.vectorcontrols;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import dev.eriksonn.aeronautics.content.blocks.propeller.bearing.gyroscopic_propeller_bearing.GyroscopicPropellerBearingBlockEntity;
import dev.eriksonn.aeronautics.index.AeroBlocks;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Quaterniond;
import org.joml.Quaternionf;
import java.util.List;

/** Native Aeronautics assembly, sail accounting, slowdown and gyro mechanics with additive wireless steering. */
public final class VectorBearingEntity extends GyroscopicPropellerBearingBlockEntity implements SteeringHost {
    private static final List<BehaviourType<SteeringReceiver>> TYPES=List.of(new BehaviourType<>(),new BehaviourType<>(),new BehaviourType<>(),new BehaviourType<>());
    public SteeringReceiver[] receivers;
    public BearingSteeringMode steeringMode;
    private volatile Vector3d steering=new Vector3d(0,0,1), target=new Vector3d(0,0,1);
    private Vector3d gyroBase=new Vector3d();
    private Vector3d lastSent=new Vector3d(0,0,1), clientTarget=new Vector3d(0,0,1);
    private boolean received;
    private double gyroPhysicsElapsed;
    public VectorBearingEntity(BlockPos pos,BlockState state){super(((VectorBearingBlock)state.getBlock()).gyroscopic?VectorPropellers.GYRO_BEARING_ENTITY.get():VectorPropellers.BEARING_ENTITY.get(),pos,state);gyroBase.set(normal());}
    public boolean isGyroscopic(){return ((VectorBearingBlock)getBlockState().getBlock()).gyroscopic;}
    public SmartBlockEntity steeringEntity(){return this;}
    public SteeringReceiver[] steeringReceivers(){return receivers;}
    @Override protected Block getStressConfigKey(){return isGyroscopic()?AeroBlocks.GYROSCOPIC_PROPELLER_BEARING.get():AeroBlocks.PROPELLER_BEARING.get();}
    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours){
        super.addBehaviours(behaviours);
        steeringMode=new BearingSteeringMode(this);behaviours.add(steeringMode);
        receivers=new SteeringReceiver[4];
        for(int i=0;i<4;i++){receivers[i]=new SteeringReceiver(this,TYPES.get(i),VectorPropellerEntity.CHANNELS[i]);behaviours.add(receivers[i]);}
    }
    @Override public dev.eriksonn.aeronautics.content.blocks.propeller.behaviour.PropellerActorBehaviour createProp(){return new BearingAirflow(this);}
    @Override public ValueBoxTransform getMovementModeSlot(){return new BearingSteeringMode.ThrustSlot();}
    public Vector3d normal(){var f=getBlockDirection();return new Vector3d(f.getStepX(),f.getStepY(),f.getStepZ());}
    private Vector3d compose(Vector3d base){
        Vector3d n=normal(), axis=new Vector3d(base);if(axis.lengthSquared()<.01)axis.set(n);axis.normalize();
        return Steering.local(steering,n).rotate(new Quaterniond().rotationTo(n,axis)).normalize();
    }
    @Override public void tick(){
        gyroPhysicsElapsed=0;
        if(level.isClientSide)steering=Steering.advance(steering,clientTarget,VectorPropellers.SLEW.get(),.05);
        else {
            target=running&&!disassemblySlowdown?Steering.controls(receivers[0].power(),receivers[1].power(),receivers[2].power(),receivers[3].power(),steeringMode.getValue()==1,VectorPropellers.MAX_ANGLE.get()):new Vector3d(0,0,1);
            if(Sable.HELPER.getContaining(this)==null)steering=Steering.advance(steering,target,VectorPropellers.SLEW.get(),.05);
        }
        if(gyroBase.lengthSquared()>.01)tiltVector.set(gyroBase);
        super.tick();
        if(isActive())super.activeTick();
        if(!level.isClientSide&&steering.distanceSquared(lastSent)>1e-10){lastSent.set(steering);setChanged();sendData();}
    }
    @Override public void activeTick(){/* Native main tick runs before the updated bearing tilt; push airflow afterwards. */}
    @Override public void setTilt(Vector3d tilt,Vector3d target,double maxStep){
        if(tilt==tiltVector&&gyroBase!=null&&gyroBase.lengthSquared()>.01)tilt.set(gyroBase);
        if(isGyroscopic())super.setTilt(tilt,target,maxStep);else tilt.set(normal());
    }
    @Override public void applyTilt(){
        if(steering==null||gyroBase==null){super.applyTilt();return;}
        gyroBase.set(tiltVector).normalize();
        tiltVector.set(compose(gyroBase));
        super.applyTilt();
    }
    @Override public void sable$physicsTick(ServerSubLevel ship,RigidBodyHandle handle,double step){
        gyroPhysicsElapsed+=step;
        steering=Steering.advance(steering,target,VectorPropellers.SLEW.get(),step);
        Vector3d base=new Vector3d(gyroBase), desired=normal();
        if(isGyroscopic()) {
            Vector3d gravity=DimensionPhysicsData.getGravity(level,Sable.HELPER.projectOutOfSubLevel(level,new Vector3d(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5)));
            if(gravity.lengthSquared()>1e-10)desired=ship.logicalPose().orientation().transformInverse(gravity.normalize().negate());
            // Native gyro predicts from the game-tick pose using cumulative physics time.
            setTilt(base,desired,gyroPhysicsElapsed);
        }
        Vector3d direction=compose(base);
        // Preserve the native gyro interpolation magnitude as well as its direction.
        if(isGyroscopic())direction.mul(base.length());
        thrustDirection.set(direction);
        if(isActive())applyForces(ship,new Vec3(direction.x,direction.y,direction.z),step);
    }
    @Override public void contraptionInitialize(){
        super.contraptionInitialize();blockNormal.set(normal());
        if(gyroBase!=null&&gyroBase.lengthSquared()<.01)gyroBase.set(blockNormal);
    }
    public void toggleAssembly(){if(isRunning())startDisassemblySlowdown();else setAssembleNextTick(true);}
    @Override public void disassemble(){
        // Return the whole blade assembly to its grid-aligned frame before native restoration.
        steering=new Vector3d(0,0,1);target=new Vector3d(steering);clientTarget.set(steering);
        blockNormal.set(normal());gyroBase.set(blockNormal);tiltVector.set(blockNormal);
        applyTilt();previousTiltQuat.set(tiltQuat);
        if(getMovedContraption()!=null)getMovedContraption().previousTiltQuat=new Quaternionf(tiltQuat);
        super.disassemble();
    }
    public Quaternionf renderTilt(float partial){return new Quaternionf(previousTiltQuat).slerp(tiltQuat,partial);}
    @Override public void write(CompoundTag tag,HolderLookup.Provider registries,boolean packet){
        super.write(tag,registries,packet);tag.putDouble("BearingSteerX",steering.x);tag.putDouble("BearingSteerY",steering.y);tag.putDouble("BearingSteerZ",steering.z);
    }
    @Override protected void read(CompoundTag tag,HolderLookup.Provider registries,boolean packet){
        super.read(tag,registries,packet);
        Vector3d value=new Vector3d(tag.getDouble("BearingSteerX"),tag.getDouble("BearingSteerY"),tag.getDouble("BearingSteerZ"));
        if(!value.isFinite()||value.lengthSquared()<.01||value.z<=0)value.set(0,0,1);value.normalize();clientTarget.set(value);
        if(!packet||!received)steering=new Vector3d(value);received=true;
    }
}




