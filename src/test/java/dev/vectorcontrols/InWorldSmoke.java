package dev.vectorcontrols.tests;

import dev.vectorcontrols.VectorPropellerEntity;
import dev.vectorcontrols.VectorPropellers;

import com.simibubi.create.Create;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlock;

import dev.eriksonn.aeronautics.index.AeroBlocks;
import net.createmod.catnip.data.Couple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import dev.simulated_team.simulated.util.SimAssemblyHelper;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@Mod("vectorcontrols_tests")
public final class InWorldSmoke {
    private int checks;
    private int shutdownTicks=-1;
    private void check(boolean success,String name) {checks++;if(!success)throw new AssertionError(name);}
    public InWorldSmoke() {
        NeoForge.EVENT_BUS.addListener(this::run);
        NeoForge.EVENT_BUS.addListener(BearingSmoke::run);
        NeoForge.EVENT_BUS.addListener(MarineGroupSmoke::run);NeoForge.EVENT_BUS.addListener(MarineGroupSmoke::tick);NeoForge.EVENT_BUS.addListener(WaterSmoke::run);NeoForge.EVENT_BUS.addListener(WaterSmoke::tick);
        NeoForge.EVENT_BUS.addListener(BearingSmoke::tick);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event)-> {if(shutdownTicks>0 && --shutdownTicks==0)event.getServer().halt(false);});
    }
    private void run(ServerStartedEvent event) {
        if(!Boolean.getBoolean("vectorcontrols.smoke")) return;
        var server=event.getServer();var level=server.overworld();
        try {
            for(BlockPos p:BlockPos.betweenClosed(-2,97,-3,52,103,7)) {
                if(!level.getBlockState(p).isAir())level.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());
            }
            check(server.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(VectorPropellers.ID,"andesite_propeller")).isPresent(),"Crafting recipe loads");
            int index=0;
            java.util.List<net.minecraft.world.level.block.state.BlockState> cases=new java.util.ArrayList<>();
            for(var block:java.util.List.of(VectorPropellers.BLOCK.get(),VectorPropellers.WOODEN_BLOCK.get()))for(Direction facing:Direction.values())cases.add(block.defaultBlockState().setValue(BasePropellerBlock.FACING,facing));
            for(Direction facing:new Direction[]{Direction.UP,Direction.DOWN})for(Direction.Axis axis:new Direction.Axis[]{Direction.Axis.X,Direction.Axis.Z})cases.add(VectorPropellers.SMART_BLOCK.get().defaultBlockState().setValue(BasePropellerBlock.FACING,facing).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS,axis));
            for(var state:cases) {
                Direction facing=state.getValue(BasePropellerBlock.FACING);
                BlockPos pos=new BlockPos(index++*8,100,0);
                
                level.setBlockAndUpdate(pos,state);
                VectorPropellerEntity be=(VectorPropellerEntity)level.getBlockEntity(pos);be.initialize();
                check(be!=null,"Block entity created "+facing);
                check(((dev.vectorcontrols.VectorPropellerBlock)state.getBlock()).hasShaftTowards(level,pos,state,facing.getOpposite()),"Shaft connection "+facing);
                var ordinaryState=be.isSmart()?dev.vectorcontrols.VectorSmartPropellerBlock.nativeState(state):(be.isWooden()?AeroBlocks.WOODEN_PROPELLER.get():AeroBlocks.ANDESITE_PROPELLER.get()).defaultBlockState().setValue(BasePropellerBlock.FACING,facing);
                level.setBlockAndUpdate(pos.offset(0,0,3),ordinaryState);
                var ordinary=(dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlockEntity)level.getBlockEntity(pos.offset(0,0,3));ordinary.initialize();
                check(be.calculateStressApplied()==ordinary.calculateStressApplied() && be.calculateStressApplied()>0,"Native stress cost");
                BlockPos motorPos=pos.relative(facing.getOpposite()),otherMotorPos=pos.offset(0,0,3).relative(facing.getOpposite());
                var motorState=AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BasePropellerBlock.FACING,facing);
                level.setBlockAndUpdate(motorPos,motorState);level.setBlockAndUpdate(otherMotorPos,motorState);
                var motor=(CreativeMotorBlockEntity)level.getBlockEntity(motorPos);
                var otherMotor=(CreativeMotorBlockEntity)level.getBlockEntity(otherMotorPos);
                motor.initialize();otherMotor.initialize();motor.generatedSpeed.setValue(64);otherMotor.generatedSpeed.setValue(64);
                for(int i=0;i<180;i++){be.tick();ordinary.tick();}
                check(Math.abs(be.getThrust()-ordinary.getThrust())<1e-6,"Native RPM thrust");
                check(be.direction().distance(be.forward())<1e-8,"Neutral thrust direction");
                check(be.getRadius()==ordinary.getRadius()&&be.getOffset()==ordinary.getOffset(),"Native airflow dimensions");
                check(Math.abs(be.getAirflow()-ordinary.getAirflow())<1e-6,"Native RPM airflow");
                if(ordinary instanceof dev.eriksonn.aeronautics.content.blocks.propeller.small.smart_propeller.SmartPropellerBlockEntity smart)check(be.forward().distance(smart.thrustDir)<1e-6,"Smart floor/ceiling neutral direction");
                be.receivers[0].frequency(true,new ItemStack(Items.DIAMOND));
                be.receivers[0].frequency(false,new ItemStack(Items.EMERALD));
                Transmitter transmitter=new Transmitter(pos.offset(1,0,0),15);
                Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,transmitter);
                check(be.receivers[0].power()==15,"Receives live wireless signal");
                for(int i=0;i<20;i++)be.tick();
                check(Math.abs(Math.toDegrees(be.direction().angle(be.forward()))-30)<1e-5,"Full-strength tilt "+facing+": "+be.direction()+" input="+be.receivers[0].power());
                check(Math.abs(be.getThrust()-ordinary.getThrust())<1,"Steering preserves thrust magnitude");
                var normalDirection=be.direction();be.steeringMode.setValue(1);for(int i=0;i<30;i++)be.tick();
                var reflected=new org.joml.Vector3d(be.forward()).mul(2*normalDirection.dot(be.forward())).sub(normalDirection);
                check(be.direction().distance(reflected)<1e-7,"Live inverted steering");
                var invertedSave=be.saveWithFullMetadata(level.registryAccess());be.steeringMode.setValue(0);be.loadWithComponents(invertedSave,level.registryAccess());
                check(be.steeringMode.getValue()==1,"Inversion survives reload");be.steeringMode.setValue(0);
                be.receivers[1].frequency(true,new ItemStack(Items.DIAMOND));be.receivers[1].frequency(false,new ItemStack(Items.EMERALD));
                for(int i=0;i<20;i++)be.tick();
                check(be.direction().distance(be.forward())<1e-8,"Opposing live signals cancel");
                var saved=be.saveWithFullMetadata(level.registryAccess());
                check(saved.getCompound("Left").contains("first")&&saved.getCompound("Right").contains("second"),"Separate frequency NBT");
                be.receivers[0].frequency(true,ItemStack.EMPTY);be.receivers[0].frequency(false,ItemStack.EMPTY);
                check(be.receivers[0].power()==0,"Cleared channel inactive");
                be.loadWithComponents(saved,level.registryAccess());
                check(be.receivers[0].item(true).is(Items.DIAMOND)&&be.receivers[1].item(false).is(Items.EMERALD),"Frequency reload");
                Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level,transmitter);
                for(int i=0;i<20;i++)be.tick();
                check(be.direction().distance(be.forward())<1e-8,"Lost transmitter centers head");
                motor.generatedSpeed.setValue(-64);otherMotor.generatedSpeed.setValue(-64);
                for(int i=0;i<180;i++){motor.tick();otherMotor.tick();be.tick();ordinary.tick();}
                check(Math.abs(be.getThrust()-ordinary.getThrust())<1e-6,"Reverse RPM preserved: "+be.getThrust()+" vs "+ordinary.getThrust());
                motor.generatedSpeed.setValue(0);for(int i=0;i<180;i++){motor.tick();be.tick();}
                check(!be.isActive(),"Stops after normal spin-down");
                var drops=Block.getDrops(state,level,pos,be);
                check(drops.stream().anyMatch(s->s.is(state.getBlock().asItem())),"Drops new variant");
                level.removeBlock(pos,false);level.removeBlock(pos.offset(0,0,3),false);
                level.removeBlock(motorPos,false);level.removeBlock(otherMotorPos,false);
                check(!be.receivers[0].isAlive(),"Receiver removed on break");
            }
            for(var assemblyState:cases.stream().filter(s->s.getValue(BasePropellerBlock.FACING)==Direction.UP||s.getValue(BasePropellerBlock.FACING)==Direction.DOWN).toList()) {
            BlockPos original=new BlockPos(0,100,0);
            var state=assemblyState;
            level.setBlockAndUpdate(original,state);
            var initial=(VectorPropellerEntity)level.getBlockEntity(original);initial.initialize();
            initial.receivers[0].frequency(true,new ItemStack(Items.DIAMOND));initial.receivers[0].frequency(false,new ItemStack(Items.EMERALD));
            var assembly=SimAssemblyHelper.assembleFromSingleBlock(level,original,original,true,true);
            check(assembly!=null,"Assembles into Sable craft");
            ServerSubLevel ship=(ServerSubLevel)assembly.subLevel();
            BlockPos assembledPos=original.offset(assembly.offset());
            var assembled=(VectorPropellerEntity)level.getBlockEntity(assembledPos);assembled.initialize();
            check(assembled.receivers[0].item(true).is(Items.DIAMOND),"Assembly preserves frequency");
            if(assembled.isSmart()) {
                var nativeSmart=new dev.eriksonn.aeronautics.content.blocks.propeller.small.smart_propeller.SmartPropellerBlockEntity(dev.eriksonn.aeronautics.index.AeroBlockEntityTypes.SMART_PROPELLER.get(),assembledPos,dev.vectorcontrols.VectorSmartPropellerBlock.nativeState(state));
                nativeSmart.setLevel(level);
                var originalOrientation=new org.joml.Quaterniond(ship.logicalPose().orientation());
                var axis=state.getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_AXIS);
                var pivot=Direction.get(Direction.AxisDirection.POSITIVE,axis).getClockWise();
                for(double angle:new double[]{-60,-20,0,20,60}) {
                    ship.logicalPose().orientation().identity().rotateX(Math.toRadians(angle)).rotateZ(Math.toRadians(angle/2));
                    double nativeAngle=nativeSmart.getHingeAngle(axis,0);
                    var expectedForward=new org.joml.Vector3d(0,1,0).rotateAxis(-Math.toRadians(nativeAngle),pivot.getStepX(),pivot.getStepY(),pivot.getStepZ());
                    check(assembled.forward().distance(expectedForward)<1e-6,"Native Smart self-leveling on rotated ship "+axis+" "+angle);
                }
                ship.logicalPose().orientation().set(originalOrientation);
            }
            Transmitter groundTransmitter=new Transmitter(original.offset(2,0,0),15);
            Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,groundTransmitter);
            check(assembled.receivers[0].power()==15,"Assembled receiver uses physical coordinates");
            assembled.tick();
            assembled.rotationSpeed=20;
            var forces=ship.getOrCreateQueuedForceGroup(ForceGroups.PROPULSION.get());forces.reset();
            for(int i=0;i<30;i++)assembled.sable$physicsTick(ship,null,1.0/60);
            check(Math.abs(Math.toDegrees(assembled.direction().angle(assembled.forward()))-30)<1e-5,"Physics tick steers assembled craft");
            forces.reset();assembled.sable$physicsTick(ship,null,1.0/60);
            var expected=assembled.direction().mul(assembled.getScaledThrust()/60);
            check(forces.getForceTotal().getLocalForce().distance(expected)<1e-6 && expected.lengthSquared()>1e-8,"Steered physics force has native magnitude and correct direction");
            var arm=new org.joml.Vector3d(assembledPos.getX()+.5,assembledPos.getY()+.5,assembledPos.getZ()+.5).sub(ship.getMassTracker().getCenterOfMass());
            check(forces.getForceTotal().getLocalTorque().distance(arm.cross(expected))<1e-6,"Force produces torque at propeller position");
            Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level,groundTransmitter);
            SimAssemblyHelper.disassembleSubLevel(level,ship,assembledPos,original,Rotation.NONE,false);
            check(level.getBlockEntity(original) instanceof VectorPropellerEntity,"Disassembles to original position");
            var restored=(VectorPropellerEntity)level.getBlockEntity(original);restored.initialize();
            check(restored.receivers[0].item(false).is(Items.EMERALD),"Disassembly preserves frequency");
            level.removeBlock(original,false);
            }
            System.out.println("VECTOR_WORLD_TESTS_PASSED: "+checks+" checks across all six mountings.");
        } catch(Throwable error) {
            System.out.println("VECTOR_WORLD_TESTS_FAILED");error.printStackTrace();
        } finally {shutdownTicks=60;}
    }
    private static final class Transmitter implements IRedstoneLinkable {
        private final BlockPos pos;private final int power;
        Transmitter(BlockPos pos,int power){this.pos=pos;this.power=power;}
        public boolean isListening(){return false;}
        public int getTransmittedStrength(){return power;}
        public void setReceivedStrength(int power){}
        public boolean isAlive(){return true;}
        public BlockPos getLocation(){return pos;}
        public Couple<Frequency> getNetworkKey(){return Couple.create(Frequency.of(new ItemStack(Items.DIAMOND)),Frequency.of(new ItemStack(Items.EMERALD)));}
    }
}







