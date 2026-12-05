package dev.vectorcontrols.tests;
import dev.vectorcontrols.*;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import dev.eriksonn.aeronautics.content.blocks.propeller.bearing.propeller_bearing.PropellerBearingBlockEntity;
import dev.eriksonn.aeronautics.index.AeroBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;

import net.createmod.catnip.data.Couple;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.joml.Vector3d;
public final class BearingSmoke {
    private static int checks;
    private static int shutdownTicks=-1;
    public static void tick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){if(shutdownTicks>0&&--shutdownTicks==0)event.getServer().halt(false);}
    private static void check(boolean ok,String label){checks++;if(!ok)throw new AssertionError(label);}
    public static void run(ServerStartedEvent event){
        if(!Boolean.getBoolean("vectorcontrols.bearingSmoke"))return;
        var level=event.getServer().overworld();
        try {
            for(var block:java.util.List.of(VectorPropellers.BEARING_BLOCK.get(),VectorPropellers.GYRO_BEARING_BLOCK.get()))for(Direction facing:Direction.values()){
                BlockPos pos=new BlockPos(0,110,0),nativePos=new BlockPos(0,110,6);
                for(BlockPos p:BlockPos.betweenClosed(-3,107,-3,3,113,9))level.removeBlock(p,false);
                var state=block.defaultBlockState().setValue(VectorBearingBlock.FACING,facing);
                var nativeState=(block.gyroscopic?AeroBlocks.GYROSCOPIC_PROPELLER_BEARING:AeroBlocks.PROPELLER_BEARING).getDefaultState().setValue(VectorBearingBlock.FACING,facing);
                level.setBlockAndUpdate(pos,state);level.setBlockAndUpdate(nativePos,nativeState);
                var be=(VectorBearingEntity)level.getBlockEntity(pos);be.initialize();
                var original=(PropellerBearingBlockEntity)level.getBlockEntity(nativePos);original.initialize();
                for(var bearingPos:java.util.List.of(pos,nativePos)){
                    var side=facing.getAxis()==Direction.Axis.X?Direction.UP:Direction.EAST;
                    for(int offset=-1;offset<=1;offset++)level.setBlockAndUpdate(bearingPos.relative(facing).relative(side,offset),AllBlocks.SAIL_FRAME.getDefaultState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,facing));
                    var motorPos=bearingPos.relative(facing.getOpposite());level.setBlockAndUpdate(motorPos,AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(VectorBearingBlock.FACING,facing));
                    var motor=(CreativeMotorBlockEntity)level.getBlockEntity(motorPos);motor.initialize();motor.generatedSpeed.setValue(32);
                }
                be.assemble();original.assemble();
                check(be.isRunning()&&be.getMovedContraption()!=null,"Bearing assembles "+block.gyroscopic+" "+facing);
                check(original.isRunning(),"Reference assembles");
                for(int i=0;i<80;i++){be.tick();original.tick();}
                check(be.totalSailPower==original.totalSailPower&&be.totalSailPower>0,"Native sail power");
                check(Math.abs(be.getThrust()-original.getThrust())<1e-5,"Native thrust");
                check(Math.abs(be.getAirflow()-original.getAirflow())<1e-5,"Native airflow");
                check(be.calculateStressApplied()==original.calculateStressApplied(),"Native stress");
                be.receivers[0].frequency(true,new ItemStack(Items.DIAMOND));be.receivers[0].frequency(false,new ItemStack(Items.EMERALD));
                var tx=new Transmitter(pos.offset(2,0,0));Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,tx);
                for(int i=0;i<30;i++)be.tick();
                check(Math.abs(Math.toDegrees(be.thrustDirection.angle(be.normal()))-30)<1e-4,"Wireless bearing tilt "+be.thrustDirection);
                var f=be.normal();var rotated=be.getMovedContraption().applyRotation(new net.minecraft.world.phys.Vec3(f.x,f.y,f.z),1);
                check(new Vector3d(rotated.x,rotated.y,rotated.z).distance(be.thrustDirection)<1e-5,"Blade collision rotation matches thrust");
                var normal=new Vector3d(be.thrustDirection);be.steeringMode.setValue(1);for(int i=0;i<30;i++)be.tick();
                check(be.thrustDirection.distance(new Vector3d(f).mul(2*normal.dot(f)).sub(normal))<1e-5,"Inverted steering");
                double oldThrust=be.getThrust();be.getThrustDirectionOption().setValue(1);check(Math.abs(be.getThrust()+oldThrust)<1e-7,"Push/pull still reverses thrust independently");var saved=be.saveWithFullMetadata(level.registryAccess());
                be.steeringMode.setValue(0);be.getThrustDirectionOption().setValue(0);be.loadWithComponents(saved,level.registryAccess());
                check(be.steeringMode.value==1&&be.getThrustDirectionOption().value==1,"Independent settings persist");
                check(be.steeringMode.netId()!=be.getThrustDirectionOption().netId(),"Separate setting packets");
                if(facing==Direction.UP){be.startDisassemblySlowdown();for(int i=0;i<1000&&be.isRunning();i++)be.tick();check(!be.isRunning(),"Native slowdown finishes");}else be.disassemble();original.disassemble();
                check(level.getBlockState(pos.relative(facing)).is(AllBlocks.SAIL_FRAME.get()),"Tilted assembly restores grid position");
                check(!be.isRunning()&&be.getMovedContraption()==null,"Disassembly clears entity");
                Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level,tx);
            }
            for(var block:java.util.List.of(VectorPropellers.BEARING_BLOCK.get(),VectorPropellers.GYRO_BEARING_BLOCK.get())) {
                BlockPos origin=new BlockPos(0,120,0);
                for(BlockPos p:BlockPos.betweenClosed(-3,117,-3,5,124,3))level.removeBlock(p,false);
                level.setBlockAndUpdate(origin,block.defaultBlockState().setValue(VectorBearingBlock.FACING,Direction.UP));
                var assembly=dev.simulated_team.simulated.util.SimAssemblyHelper.assembleFromSingleBlock(level,origin,origin,true,true);
                check(assembly!=null,"Bearing assembles into ship");
                var ship=(dev.ryanhcode.sable.sublevel.ServerSubLevel)assembly.subLevel();var pos=origin.offset(assembly.offset());
                var be=(VectorBearingEntity)level.getBlockEntity(pos);be.initialize();
                level.setBlockAndUpdate(pos.below(),AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(VectorBearingBlock.FACING,Direction.UP));
                var motor=(CreativeMotorBlockEntity)level.getBlockEntity(pos.below());motor.initialize();motor.generatedSpeed.setValue(32);
                for(int x=-1;x<=1;x++)level.setBlockAndUpdate(pos.above().offset(x,0,0),AllBlocks.SAIL_FRAME.getDefaultState().setValue(VectorBearingBlock.FACING,Direction.UP));
                be.assemble();check(be.isRunning(),"Blade assembly on ship");
                for(int i=0;i<80;i++)be.tick();
                be.receivers[0].frequency(true,new ItemStack(Items.DIAMOND));be.receivers[0].frequency(false,new ItemStack(Items.EMERALD));
                var tx=new Transmitter(origin.offset(2,0,0));Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,tx);
                check(be.receivers[0].power()==15,"Bearing receiver uses physical ship position");
                be.tick();for(int i=0;i<40;i++)be.sable$physicsTick(ship,null,1.0/60);be.tick();
                var group=ship.getOrCreateQueuedForceGroup(dev.ryanhcode.sable.api.physics.force.ForceGroups.PROPULSION.get());group.reset();be.sable$physicsTick(ship,null,1.0/60);
                var expected=new Vector3d(be.thrustDirection).mul(be.getScaledThrust()/60);
                check(group.getForceTotal().getLocalForce().distance(expected)<1e-6&&expected.lengthSquared()>1e-8,"Steered bearing ship force actual="+group.getForceTotal().getLocalForce()+" expected="+expected+" active="+be.isActive()+" speed="+be.getSpeed());
                var arm=new Vector3d(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5).sub(ship.getMassTracker().getCenterOfMass());
                check(group.getForceTotal().getLocalTorque().distance(arm.cross(expected))<1e-6,"Steered bearing torque");
                Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level,tx);be.tick();for(int i=0;i<50;i++)be.sable$physicsTick(ship,null,1.0/60);
                ship.logicalPose().orientation().identity().rotateZ(Math.toRadians(30));
                for(int i=0;i<50;i++)be.tick();
                var nativeLevelTarget=be.normal();
                if(block.gyroscopic){
                    nativeLevelTarget=dev.ryanhcode.sable.physics.config.dimension_physics.DimensionPhysicsData.getGravity(level,dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(level,new Vector3d(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5))).normalize().negate();
                    ship.logicalPose().orientation().transformInverse(nativeLevelTarget);
                    dev.simulated_team.simulated.util.SimMathUtils.clampIntoCone(nativeLevelTarget,be.normal(),Math.toRadians(12));nativeLevelTarget.normalize();
                }
                check(be.thrustDirection.distance(nativeLevelTarget)<1e-6,"Native gyro cone-clamping and regular bearing alignment");
                level.setBlockAndUpdate(pos.east(),net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState());for(int i=0;i<50;i++)be.tick();
                check(be.thrustDirection.distance(be.normal())<1e-6,"Native redstone gyro lock");level.removeBlock(pos.east(),false);
                if(block.gyroscopic){
                    // Compare each physics substep with an actual native gyro on the same tilted craft.
                    var refPos=pos.offset(4,0,0);
                    for(int x=1;x<4;x++)level.setBlockAndUpdate(pos.offset(x,0,0),AllBlocks.ANDESITE_CASING.getDefaultState());
                    level.setBlockAndUpdate(refPos,AeroBlocks.GYROSCOPIC_PROPELLER_BEARING.getDefaultState().setValue(VectorBearingBlock.FACING,Direction.UP));
                    var ref=(dev.eriksonn.aeronautics.content.blocks.propeller.bearing.gyroscopic_propeller_bearing.GyroscopicPropellerBearingBlockEntity)level.getBlockEntity(refPos);ref.initialize();
                    level.setBlockAndUpdate(refPos.below(),AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(VectorBearingBlock.FACING,Direction.UP));
                    var refMotor=(CreativeMotorBlockEntity)level.getBlockEntity(refPos.below());refMotor.initialize();refMotor.generatedSpeed.setValue(32);
                    for(int x=-1;x<=1;x++)level.setBlockAndUpdate(refPos.above().offset(x,0,0),AllBlocks.SAIL_FRAME.getDefaultState().setValue(VectorBearingBlock.FACING,Direction.UP));
                    ref.assemble();check(ref.isRunning(),"Native comparison gyro assembled");
                    for(double dt:new double[]{1.0/60,1.0/120,.01}){
                        ship.logicalPose().orientation().identity();
                        for(int i=0;i<80;i++){be.tick();ref.tick();}
                        for(int tick=0;tick<8;tick++){
                            be.tick();ref.tick();
                            for(int sub=0;sub<(int)Math.round(.05/dt);sub++){
                                ship.logicalPose().orientation().identity().rotateZ(Math.toRadians(tick%2==0?10:-10));
                                be.sable$physicsTick(ship,null,dt);ref.sable$physicsTick(ship,null,dt);
                                check(be.thrustDirection.distance(ref.thrustDirection)<1e-6,"Native gyro substep parity dt="+dt+" tick="+tick+" sub="+sub+" ours="+be.thrustDirection+" native="+ref.thrustDirection);
                            }
                        }
                    }
                    ref.disassemble();
                    // Leave the connected test rig intact until the whole craft is disassembled.
                }
                ship.logicalPose().orientation().identity();be.steeringMode.setValue(1);be.disassemble();
                dev.simulated_team.simulated.util.SimAssemblyHelper.disassembleSubLevel(level,ship,pos,origin,net.minecraft.world.level.block.Rotation.NONE,false);
                var restored=(VectorBearingEntity)level.getBlockEntity(origin);
                check(restored!=null&&restored.steeringMode.value==1&&restored.receivers[0].item(true).is(Items.DIAMOND),"Ship disassembly preserves bearing settings and frequencies");
                for(BlockPos p:BlockPos.betweenClosed(-3,117,-3,5,124,3))level.removeBlock(p,false);
            }
            System.out.println("BEARING_WORLD_TESTS_PASSED: "+checks);
        }catch(Throwable error){System.out.println("BEARING_WORLD_TESTS_FAILED");error.printStackTrace();}
        finally{shutdownTicks=60;}
    }
    private record Transmitter(BlockPos pos) implements IRedstoneLinkable {
        public boolean isListening(){return false;}public int getTransmittedStrength(){return 15;}public void setReceivedStrength(int p){}public boolean isAlive(){return true;}public BlockPos getLocation(){return pos;}
        public Couple<Frequency> getNetworkKey(){return Couple.create(Frequency.of(new ItemStack(Items.DIAMOND)),Frequency.of(new ItemStack(Items.EMERALD)));}
    }
}







