package dev.vectorcontrols;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import dev.eriksonn.aeronautics.content.blocks.propeller.behaviour.PropellerActorBehaviour;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.andesite.AndesitePropellerBlockEntity;
import dev.eriksonn.aeronautics.index.AeroBlocks;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3d;
import org.joml.Quaternionf;
import java.util.List;

public final class VectorPropellerEntity extends AndesitePropellerBlockEntity implements SteeringHost {
    private static final List<BehaviourType<SteeringReceiver>> TYPES = List.of(new BehaviourType<>(), new BehaviourType<>(), new BehaviourType<>(), new BehaviourType<>());
    // Stable NBT keys: never translate or rename these saved channel identifiers.
    public static final String[] CHANNELS = {"Left", "Right", "Down", "Up"};
    public static Component channelName(int channel){return Component.translatable("vectorcontrols.channel."+CHANNELS[channel].toLowerCase(java.util.Locale.ROOT));}
    public SteeringReceiver[] receivers;
    public com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour<SteeringModeSlot.Mode> steeringMode;
    private volatile Vector3d steering = new Vector3d(0, 0, 1);
    private Vector3d previous = new Vector3d(0, 0, 1);
    private Vector3d clientTarget = new Vector3d(0, 0, 1);
    private volatile Vector3d target = new Vector3d(0, 0, 1);
    private volatile double slew = 120;
    private Vector3d lastSent = new Vector3d(0, 0, 1);
    private boolean received;
    public VectorPropellerEntity(BlockPos pos, BlockState state) { super(state.getBlock() instanceof VectorSmartPropellerBlock?VectorPropellers.SMART_ENTITY.get():VectorPropellers.ENTITY.get(), pos, state); }
    public volatile MarineAssembly.Group assembly;
    long lastAssemblyScan=Long.MIN_VALUE;
    public boolean isAssemblyLeader(){return assembly==null||assembly.anchor().equals(worldPosition);}
    public Vector3d rotorCenter(){return assembly==null?new Vector3d(worldPosition.getX()+.5,worldPosition.getY()+.5,worldPosition.getZ()+.5):assembly.center();}
    public SteeringReceiver[] steeringReceivers(){return MarineAssembly.leader(this).receivers;}
    @Override public float propagateRotationTo(com.simibubi.create.content.kinetics.base.KineticBlockEntity other,BlockState from,BlockState to,BlockPos diff,boolean axes,boolean cogs){
        return other instanceof VectorPropellerEntity b&&MarineAssembly.connected(this,b)?1:super.propagateRotationTo(other,from,to,diff,axes,cogs);
    }
    public com.simibubi.create.foundation.blockEntity.SmartBlockEntity steeringEntity(){return this;}
    public boolean isUnderwater(){return getBlockState().getBlock() instanceof UnderwaterPropellerBlock;}
    private volatile double immersion;
    public double immersion(){return immersion;}
    public boolean isSmart(){return getBlockState().getBlock() instanceof VectorSmartPropellerBlock;}
    public boolean isWooden(){return getBlockState().is(VectorPropellers.WOODEN_BLOCK.get());}
    @Override protected Block getStressConfigKey() { return isSmart()?AeroBlocks.SMART_PROPELLER.get():isWooden()?AeroBlocks.WOODEN_PROPELLER.get():AeroBlocks.ANDESITE_PROPELLER.get(); }
    @Override public double getConfigThrust(){return isUnderwater()?VectorPropellers.WATER_THRUST.get()*super.getConfigThrust():isSmart()?dev.eriksonn.aeronautics.config.AeroConfig.server().physics.smartPropellerThrust.get():isWooden()?dev.eriksonn.aeronautics.config.AeroConfig.server().physics.woodenPropellerThrust.get():super.getConfigThrust();}
    @Override public double getConfigAirflow(){return isUnderwater()?VectorPropellers.WATER_THRUST.get()*super.getConfigAirflow():isSmart()?dev.eriksonn.aeronautics.config.AeroConfig.server().physics.smartPropellerAirflow.get():isWooden()?dev.eriksonn.aeronautics.config.AeroConfig.server().physics.woodenPropellerAirflow.get():super.getConfigAirflow();}
    @Override public float getRadius(){return isUnderwater()?(assembly==null?.625f:1.25f):isWooden()?1.5f:super.getRadius();}
    @Override public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        steeringMode = new com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollOptionBehaviour<>(SteeringModeSlot.Mode.class,
            Component.translatable("vectorcontrols.steering.title"),this,new SteeringModeSlot());
        if(isUnderwater())steeringMode.withCallback(value->MarineAssembly.modeChanged(this,value));
        behaviours.add(steeringMode);
        receivers = new SteeringReceiver[4];
        for (int i = 0; i < 4; i++) { receivers[i] = new SteeringReceiver(this, TYPES.get(i), CHANNELS[i]); behaviours.add(receivers[i]); }
    }
    @Override public float getOffset(){return isUnderwater()?.375f:isSmart()?.625f:super.getOffset();}
    @Override protected float getDirectionIndependentSpeed(){return super.getDirectionIndependentSpeed()*(isSmart()?getBlockDirection().getAxisDirection().getStep():1);}
    public Vector3d mountingForward(){Direction f=getBlockDirection();return new Vector3d(f.getStepX(),f.getStepY(),f.getStepZ());}
    public Vector3d forward() {
        if(!isSmart())return mountingForward();
        var axis=getBlockState().getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS);
        double hinge=0;
        var ship=level==null?null:Sable.HELPER.getContaining(this);
        if(ship!=null){
            var orientation=new org.joml.Quaterniond(ship.logicalPose().orientation());
            if(axis==Direction.Axis.Z)orientation.rotateY(Math.PI/2);
            var matrix=new org.joml.Matrix3f().set(orientation);
            hinge=-Math.toDegrees(Math.atan2(matrix.m01,matrix.m11));
            if(axis==Direction.Axis.X)hinge=-hinge;
            hinge=Math.clamp(hinge,-45,45);
        }
        if(getBlockDirection()==Direction.DOWN)hinge=180-hinge;
        Direction pivot=Direction.get(Direction.AxisDirection.POSITIVE,axis).getClockWise();
        return new Vector3d(0,1,0).rotateAxis(-Math.toRadians(hinge),pivot.getStepX(),pivot.getStepY(),pivot.getStepZ());
    }
    private Vector3d steered(Vector3d input) {
        Vector3d mounting=mountingForward();
        Vector3d result=Steering.local(input,mounting);
        // Preserve the controller axes while the Smart hinge levels the whole steering frame.
        if(isSmart())result.rotate(new org.joml.Quaterniond().rotationTo(mounting,forward()));
        return result;
    }
    public Vector3d direction() { return steered(steering); }
    public Vector3d renderDirection(float partial){return steered(new Vector3d(previous).lerp(steering,partial).normalize());}
    public Quaternionf tilt(float partial) {
        Vector3d interpolated = new Vector3d(previous).lerp(steering, partial).normalize();
        Vector3d f = mountingForward(), d = steered(interpolated);
        return new Quaternionf().rotationTo((float)f.x,(float)f.y,(float)f.z,(float)d.x,(float)d.y,(float)d.z);
    }
    @Override public void tick() {
        if(isUnderwater()&&!level.isClientSide)MarineAssembly.refresh(this);
        previous = new Vector3d(steering);
        if (level.isClientSide) {
            steering = Steering.advance(steering, clientTarget, VectorPropellers.SLEW.get(), .05);
        } else {
            var controls=steeringReceivers();int west=controls[0].power(), east=controls[1].power(), down=controls[2].power(), up=controls[3].power();
            target = Steering.controls(west,east,down,up,steeringMode.get()==SteeringModeSlot.Mode.INVERTED,VectorPropellers.MAX_ANGLE.get());
            slew = VectorPropellers.SLEW.get();
            if (Sable.HELPER.getContaining(this) == null) steering = Steering.advance(steering, target, slew, .05);
            if (level.getGameTime() % 2 == 0 && steering.distanceSquared(lastSent) > 1e-10) {
                lastSent = new Vector3d(steering); setChanged(); sendData();
            }
        }
        if(isUnderwater())immersion=WaterPropulsion.immersion(this);
        prop.setThrustDirection(direction());
        super.tick();
    }
    @Override public void sable$physicsTick(ServerSubLevel subLevel, RigidBodyHandle handle, double timeStep) {
        if(!isAssemblyLeader())return;
        steering = Steering.advance(steering, target, slew, timeStep);
        Vector3d d = direction();
        if(isActive()){
            if(assembly!=null)subLevel.getOrCreateQueuedForceGroup(dev.ryanhcode.sable.api.physics.force.ForceGroups.PROPULSION.get()).applyAndRecordPointForce(rotorCenter(),d.mul(getScaledThrust()*timeStep));
            else applyForces(subLevel,new Vec3(d.x,d.y,d.z),timeStep);
        }
    }
    @Override public double getThrust(){if(assembly!=null&&!isAssemblyLeader()){var lead=MarineAssembly.leader(this);return lead==this?0:lead.getThrust();}return isUnderwater()?super.getThrust()*immersion*(assembly==null?1:16):super.getThrust();}
    @Override public double getAirflow(){
        if(!isUnderwater())return super.getAirflow();
        var leader=MarineAssembly.leader(this);
        return leader!=this?leader.getAirflow():super.getAirflow()*immersion;
    }
    @Override public double getAirflowScaling(){
        if(!isUnderwater())return super.getAirflowScaling();
        var leader=MarineAssembly.leader(this);
        if(leader!=this)return leader.getAirflowScaling();
        double flow=getAirflow();var ship=Sable.HELPER.getContaining(this);
        if(ship==null||Math.abs(flow)<.001)return 1;
        var velocity=Sable.HELPER.getVelocity(level,ship,rotorCenter(),new Vector3d());
        var axis=direction();ship.logicalPose().transformNormal(axis);
        return WaterPropulsion.flowScaling(flow,velocity.dot(axis));
    }
    @Override public double getScaledThrust(){return isUnderwater()?-getThrust()*getAirflowScaling()*(VectorPropellers.WATER_PRESSURE.get()?getCurrentAirPressure():1):super.getScaledThrust();}
    @Override protected void addStressImpactStats(List<Component> tooltip,float impact){
        // Aggregate the display only: the network already charges all four members.
        super.addStressImpactStats(tooltip,isUnderwater()&&assembly!=null?impact*4:impact);
    }
    @Override public void onActiveTick(){if(isUnderwater()){if(isAssemblyLeader())WaterPropulsion.bubbles(this);}else super.onActiveTick();}
    @Override public PropellerActorBehaviour createBehavior() {
        PropellerActorBehaviour behaviour = new VectorAirflow(this);
        behaviour.addSimpleLayer(getOffset(),getRadius());
        behaviour.setParticleAmountUpdater(() -> .12 * Math.abs(rotationSpeed));
        behaviour.setParticleCountProperties(5,2);
        behaviour.setParticlePositionUpdater((v, random) -> {
            Vector3d d=direction(), r=Steering.right(d), u=new Vector3d(r).cross(d).normalize();
            double radius=Math.sqrt(random.nextDouble())*getRadius(), angle=random.nextDouble()*Math.PI*2;
            v.set(forward()).mul(getOffset()).fma(radius*Math.cos(angle),r).fma(radius*Math.sin(angle),u);
        });
        return behaviour;
    }
    @Override protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean packet) {
        super.write(tag,registries,packet);
        if(packet&&assembly!=null){var offset=assembly.anchor().subtract(worldPosition);tag.putInt("GroupX",offset.getX());tag.putInt("GroupY",offset.getY());tag.putInt("GroupZ",offset.getZ());tag.putBoolean("MarineGroup",true);}
        Vector3d d=steering; tag.putDouble("SteerX",d.x);tag.putDouble("SteerY",d.y);tag.putDouble("SteerZ",d.z);
    }
    @Override protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean packet) {
        super.read(tag,registries,packet);
        if(isUnderwater())assembly=packet&&tag.getBoolean("MarineGroup")?new MarineAssembly.Group(worldPosition.offset(tag.getInt("GroupX"),tag.getInt("GroupY"),tag.getInt("GroupZ")),getBlockDirection()):null;
        Vector3d d = new Vector3d(tag.getDouble("SteerX"),tag.getDouble("SteerY"),tag.getDouble("SteerZ"));
        if (!d.isFinite() || d.lengthSquared()<.01 || d.z<=0) d.set(0,0,1);
        d.normalize();
        clientTarget = new Vector3d(d);
        if (!packet || !received) { previous = new Vector3d(d); steering = new Vector3d(d); }
        received=true;
        // Received signal strengths are deliberately not persisted; live receivers re-evaluate on the next tick.
    }
    @Override public boolean addToGoggleTooltip(List<Component> tooltip, boolean sneaking) {
        super.addToGoggleTooltip(tooltip,sneaking);
        if(isUnderwater())tooltip.add(Component.translatable("tooltip.vectorcontrols.immersion",(int)Math.round(immersion*100)));
        if(!sneaking){
            tooltip.add(Component.translatable("tooltip.vectorcontrols.frequency_hint").withStyle(net.minecraft.ChatFormatting.DARK_GRAY));
        }else{
            if(assembly!=null)tooltip.add(Component.translatable("tooltip.vectorcontrols.assembly_short").withStyle(net.minecraft.ChatFormatting.GRAY));
            boolean any=false;
            for(int i=0;i<4;i++){
                var receiver=steeringReceivers()[i];
                if(receiver.item(true).isEmpty()&&receiver.item(false).isEmpty())continue;
                any=true;
                tooltip.add(Component.translatable("tooltip.vectorcontrols.channel_prefix",channelName(i)).withStyle(net.minecraft.ChatFormatting.GRAY)
                    .append(receiver.item(true).isEmpty()?Component.translatable("tooltip.vectorcontrols.empty_frequency"):receiver.item(true).getHoverName())
                    .append(" + ").append(receiver.item(false).isEmpty()?Component.translatable("tooltip.vectorcontrols.empty_frequency"):receiver.item(false).getHoverName()));
            }
            if(!any)tooltip.add(Component.translatable("tooltip.vectorcontrols.no_frequencies").withStyle(net.minecraft.ChatFormatting.GRAY));
        }        return true;
    }
    public AABB getRenderBoundingBox() { return new AABB(worldPosition).inflate(getRadius()+.5); }
}











