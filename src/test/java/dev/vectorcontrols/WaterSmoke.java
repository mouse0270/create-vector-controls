package dev.vectorcontrols.tests;

import dev.vectorcontrols.*;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.joml.Vector3d;

public final class WaterSmoke {
    private static int checks, shutdown=-1;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    public static void tick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){if(shutdown>0&&--shutdown==0)event.getServer().halt(false);}
    public static void run(ServerStartedEvent event){
        if(!Boolean.getBoolean("vectorcontrols.waterSmoke"))return;
        var level=event.getServer().overworld();var pos=new BlockPos(0,110,0);
        try {
            check(!net.neoforged.fml.ModList.get().isLoaded("create_submarine"),"Tests run without Deep Seas");
            check(event.getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(VectorPropellers.ID,"underwater_propeller")).isPresent(),"Standalone recipe loads");
            for(Direction face:Direction.values()){
                for(BlockPos p:BlockPos.betweenClosed(-3,107,-3,3,113,3))level.setBlock(p,Blocks.AIR.defaultBlockState(),2);
                var state=VectorPropellers.UNDERWATER_BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,face);
                level.setBlockAndUpdate(pos,state);var be=(VectorPropellerEntity)level.getBlockEntity(pos);be.initialize();
                check(be.isUnderwater(),"Registered marine entity "+face);
                for(var receiver:be.receivers)check(receiver.item(true).isEmpty()&&receiver.item(false).isEmpty(),"Empty frequencies");
                var motorPos=pos.relative(face.getOpposite());level.setBlockAndUpdate(motorPos,AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(VectorPropellerBlock.FACING,face));
                var motor=(CreativeMotorBlockEntity)level.getBlockEntity(motorPos);motor.initialize();motor.generatedSpeed.setValue(64);
                for(int i=0;i<120;i++)be.tick();check(be.getThrust()==0&&be.immersion()==0,"No thrust in air");check(Math.abs(be.rotationSpeed)>0,"Dry rotor still spins");check(be.calculateStressApplied()>0,"Shaft stress cost");
                for(BlockPos p:BlockPos.betweenClosed(-2,108,-2,2,112,2))if(level.isEmptyBlock(p))level.setBlock(p,Blocks.WATER.defaultBlockState(),2);
                level.setBlock(pos,state.setValue(BlockStateProperties.WATERLOGGED,true),2);be.tick();
                check(be.immersion()==1,"Fully wet disk "+face+" "+be.immersion());
                double thrust=be.getThrust();check(Math.abs(thrust)>0,"Water thrust");check(Math.abs(be.getScaledThrust()+thrust*be.getCurrentAirPressure())<1e-6,"Native pressure and force direction");check(Math.abs(Math.abs(be.getAirflow())-19.2)<.001,"Flow at 64 RPM");
                check(Math.abs(Math.abs(thrust)-192)<.01,"Thrust at 64 RPM");
                check(WaterPropulsion.flowScaling(9,-4.5)==.5&&WaterPropulsion.flowScaling(-9,4.5)==.5,"Signed speed falloff");
                check(WaterPropulsion.flowScaling(9,-12)==0&&WaterPropulsion.flowScaling(9,12)==1,"Flow limit and reverse clamp");
                for(int channel=0;channel<4;channel++){
                    be.receivers[channel].frequency(true,new ItemStack(Items.DIAMOND));be.receivers[channel].frequency(false,new ItemStack(Items.EMERALD));
                    var tx=new Transmitter(pos.offset(2,0,0));Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,tx);
                    for(int i=0;i<30;i++)be.tick();check(Math.abs(Math.toDegrees(be.direction().angle(be.forward()))-30)<1e-4,"Wet wireless tilt "+channel);
                    var normal=be.direction();be.steeringMode.setValue(1);for(int i=0;i<30;i++)be.tick();
                    check(be.direction().distance(new Vector3d(be.forward()).mul(2*normal.dot(be.forward())).sub(normal))<1e-6,"Inversion "+channel);
                    var saved=be.saveWithFullMetadata(level.registryAccess());be.steeringMode.setValue(0);be.loadWithComponents(saved,level.registryAccess());check(be.steeringMode.getValue()==1&&be.receivers[channel].item(true).is(Items.DIAMOND),"Saved controls");
                    Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level,tx);be.receivers[channel].frequency(true,ItemStack.EMPTY);be.receivers[channel].frequency(false,ItemStack.EMPTY);be.steeringMode.setValue(0);
                }
                for(int i=0;i<30;i++)be.tick();
                thrust=be.getThrust();check(Math.abs(thrust)>0,"Still powered before reversal");float speed=be.rotationSpeed;level.setBlock(pos,be.getBlockState().cycle(VectorPropellerBlock.REVERSED),2);check(Math.abs(be.getThrust()+thrust)<1e-3,"Reversed pitch reverses thrust: before="+thrust+" after="+be.getThrust()+" speed="+be.rotationSpeed+" wet="+be.immersion());
                be.rotationSpeed=-speed;check(Math.abs(be.getThrust()-thrust)<1e-3,"Reversed shaft reverses thrust again");
                level.removeBlock(motorPos,false);level.removeBlock(pos,false);
            }
            // A half-filled disk produces partial power; lava never counts as water.
            for(BlockPos p:BlockPos.betweenClosed(-3,107,-3,3,113,3))level.setBlock(p,Blocks.AIR.defaultBlockState(),2);
            var state=VectorPropellers.UNDERWATER_BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,Direction.NORTH);
            level.setBlockAndUpdate(pos,state);var be=(VectorPropellerEntity)level.getBlockEntity(pos);be.initialize();
            level.setBlock(pos, state.setValue(BlockStateProperties.WATERLOGGED,true),2);
            check(WaterPropulsion.immersion(be)>0&&WaterPropulsion.immersion(be)<1,"Partial disk immersion");
            level.setBlock(pos,state,2);for(BlockPos p:BlockPos.betweenClosed(-2,108,-2,2,112,2))if(level.isEmptyBlock(p))level.setBlock(p,Blocks.LAVA.defaultBlockState(),2);
            check(WaterPropulsion.immersion(be)==0,"Lava rejected");
            for(BlockPos p:BlockPos.betweenClosed(-3,107,-3,3,113,3))if(!p.equals(pos))level.setBlock(p,Blocks.AIR.defaultBlockState(),2);
            be.receivers[0].frequency(true,new ItemStack(Items.DIAMOND));be.receivers[0].frequency(false,new ItemStack(Items.EMERALD));be.steeringMode.setValue(1);
            var assembly=dev.simulated_team.simulated.util.SimAssemblyHelper.assembleFromSingleBlock(level,pos,pos,true,true);
            check(assembly!=null,"Marine block assembles");var ship=(dev.ryanhcode.sable.sublevel.ServerSubLevel)assembly.subLevel();var shipPos=pos.offset(assembly.offset());
            var moving=(VectorPropellerEntity)level.getBlockEntity(shipPos);moving.initialize();
            for(BlockPos p:BlockPos.betweenClosed(-3,107,-3,3,113,3))level.setBlock(p,Blocks.WATER.defaultBlockState(),2);
            var tx=new Transmitter(pos.offset(2,0,0));Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,tx);moving.tick();moving.rotationSpeed=20;
            check(moving.immersion()==1,"Ship samples physical ocean rather than storage coordinates");
            for(int i=0;i<30;i++)moving.sable$physicsTick(ship,null,1.0/60);
            check(Math.abs(Math.toDegrees(moving.direction().angle(moving.forward()))-30)<1e-4,"Ship steering");
            var forces=ship.getOrCreateQueuedForceGroup(dev.ryanhcode.sable.api.physics.force.ForceGroups.PROPULSION.get());forces.reset();moving.sable$physicsTick(ship,null,1.0/60);
            var expected=moving.direction().mul(moving.getScaledThrust()/60);check(expected.length()>0&&forces.getForceTotal().getLocalForce().distance(expected)<1e-6,"Water force follows tilted shaft");
            var arm=new Vector3d(shipPos.getX()+.5,shipPos.getY()+.5,shipPos.getZ()+.5).sub(ship.getMassTracker().getCenterOfMass());check(forces.getForceTotal().getLocalTorque().distance(arm.cross(expected))<1e-6,"Correct force application point");
            ship.logicalPose().orientation().rotateX(.7);check(WaterPropulsion.immersion(moving)==1,"Rotated vessel water sampling");ship.logicalPose().orientation().identity();
            for(BlockPos p:BlockPos.betweenClosed(-3,107,-3,3,113,3))level.setBlock(p,Blocks.AIR.defaultBlockState(),2);
            level.setBlock(shipPos,moving.getBlockState().setValue(BlockStateProperties.WATERLOGGED,true),2);moving.tick();moving.rotationSpeed=20;forces.reset();moving.sable$physicsTick(ship,null,1.0/60);
            check(moving.immersion()==0&&forces.getForceTotal().getLocalForce().lengthSquared()==0,"Lifted ship loses thrust even when housing retains waterlogged state");
            Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level,tx);
            dev.simulated_team.simulated.util.SimAssemblyHelper.disassembleSubLevel(level,ship,shipPos,pos,Rotation.NONE,false);
            var restored=(VectorPropellerEntity)level.getBlockEntity(pos);restored.initialize();check(restored.steeringMode.getValue()==1&&restored.receivers[0].item(false).is(Items.EMERALD),"Disassembly keeps controls");
            System.out.println("WATER_TESTS_PASSED: "+checks);
        } catch(Throwable error){System.out.println("WATER_TESTS_FAILED");error.printStackTrace();} finally{shutdown=40;}
    }
    private record Transmitter(BlockPos pos) implements com.simibubi.create.content.redstone.link.IRedstoneLinkable {
        public boolean isListening(){return false;}public int getTransmittedStrength(){return 15;}public void setReceivedStrength(int p){}public boolean isAlive(){return true;}public BlockPos getLocation(){return pos;}
        public net.createmod.catnip.data.Couple<com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency> getNetworkKey(){return net.createmod.catnip.data.Couple.create(com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency.of(new ItemStack(Items.DIAMOND)),com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency.of(new ItemStack(Items.EMERALD)));}
    }
}


