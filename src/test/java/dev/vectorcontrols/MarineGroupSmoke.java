package dev.vectorcontrols.tests;

import dev.vectorcontrols.*;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import java.util.*;
import org.joml.Vector3d;

public final class MarineGroupSmoke {
    private static int checks,shutdown=-1;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    public static void tick(net.neoforged.neoforge.event.tick.ServerTickEvent.Post event){if(shutdown>0&&--shutdown==0)event.getServer().halt(false);}
    private static VectorPropellerEntity place(ServerLevel level,BlockPos pos,Direction facing){level.setBlockAndUpdate(pos,VectorPropellers.UNDERWATER_BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,facing));var be=(VectorPropellerEntity)level.getBlockEntity(pos);be.initialize();return be;}
    private static void ticks(ServerLevel level,List<VectorPropellerEntity> list,int count){for(int i=0;i<count;i++){((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(level.getGameTime()+1);for(var be:list)if(!be.isRemoved())be.tick();}}
    private static void clear(ServerLevel level){for(var pos:BlockPos.betweenClosed(-4,106,-4,8,116,8))level.setBlockAndUpdate(pos,Blocks.AIR.defaultBlockState());}
    private static void motor(ServerLevel level,BlockPos pos,Direction facing,int rpm){level.setBlockAndUpdate(pos,AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(VectorPropellerBlock.FACING,facing));var motor=(CreativeMotorBlockEntity)level.getBlockEntity(pos);motor.initialize();motor.generatedSpeed.setValue(rpm);}
    public static void run(ServerStartedEvent event){
        if(!Boolean.getBoolean("vectorcontrols.groupSmoke"))return;
        var level=event.getServer().overworld();var anchor=new BlockPos(0,110,0);
        try {
            for(Direction facing:Direction.values()){
                clear(level);var members=new ArrayList<VectorPropellerEntity>();
                for(var pos:MarineAssembly.square(anchor,facing))members.add(place(level,pos,facing));
                // Retain an already-configured non-anchor when completing a square.
                members.get(3).receivers[0].frequency(true,new ItemStack(Items.DIAMOND));members.get(3).receivers[0].frequency(false,new ItemStack(Items.EMERALD));members.get(3).steeringMode.setValue(1);
                ticks(level,members,20);var lead=members.getFirst();
                for(var be:members){check(be.assembly!=null&&be.assembly.anchor().equals(anchor),"Same group "+facing);check(be.getBlockState().getValue(UnderwaterPropellerBlock.GROUPED),"Grouped state");check(be.receivers[0].item(true).is(Items.DIAMOND)&&be.steeringMode.getValue()==1,"Formation preserves configured corner");}
                check(members.stream().filter(VectorPropellerEntity::isAssemblyLeader).count()==1,"One shared head");
                for(var corner:members){
                    var center=lead.rotorCenter();var toward=new Vector3d(corner.getBlockPos().getX()+.5,corner.getBlockPos().getY()+.5,corner.getBlockPos().getZ()+.5).sub(center).mul(.15);center.add(toward);
                    var normal=new Vector3d(facing.getStepX(),facing.getStepY(),facing.getStepZ());
                    var from=new Vector3d(center).fma(3,normal);var to=new Vector3d(center).fma(-2,normal);
                    var ray=level.clip(new net.minecraft.world.level.ClipContext(new net.minecraft.world.phys.Vec3(from.x,from.y,from.z),new net.minecraft.world.phys.Vec3(to.x,to.y,to.z),net.minecraft.world.level.ClipContext.Block.OUTLINE,net.minecraft.world.level.ClipContext.Fluid.NONE,net.minecraft.world.phys.shapes.CollisionContext.empty()));
                    check(ray.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK&&ray.getDirection()==facing,"Actual shared-hub ray reaches front "+facing);
                    var hitBe=MarineAssembly.member(level,ray.getBlockPos());check(hitBe==corner,"Hub quadrant reaches its supporting corner");
                    var transform=(SteeringModeSlot)hitBe.steeringMode.getSlotPositioning();transform.fromSide(ray.getDirection());
                    check(hitBe.steeringMode.testHit(ray.getLocation()),"Actual hub ray opens inversion from all corners "+facing);
                    transform.fromSide(facing.getOpposite());check(!hitBe.steeringMode.testHit(ray.getLocation()),"Rear cannot open shared hub controls");
                    transform.fromSide(facing);var outside=VectorPropellerBlock.channelNormal(facing,0).mul(.7);
                    check(!hitBe.steeringMode.testHit(ray.getLocation().add(outside.x,outside.y,outside.z)),"Front away from hub is not interactive");
                }
                for(int channel=0;channel<4;channel++)for(boolean first:new boolean[]{true,false}){
                    var normal=VectorPropellerBlock.channelNormal(facing,channel);var face=Direction.getNearest((float)normal.x,(float)normal.y,(float)normal.z);
                    var point=VectorPropellerBlock.slotPosition(lead,channel,first).add(anchor.getX(),anchor.getY(),anchor.getZ());
                    var inside=new Vector3d(point).fma(-.01,normal);var hitPos=BlockPos.containing(inside.x,inside.y,inside.z);var hitBe=MarineAssembly.member(level,hitPos);
                    check(hitBe!=null,"Centered slot lies on a member");
                    var slot=VectorPropellerBlock.slotAt(hitBe,face,new net.minecraft.world.phys.Vec3(point.x-hitPos.getX(),point.y-hitPos.getY(),point.z-hitPos.getZ()));
                    check(slot!=null&&slot.channel()==channel&&slot.first()==first,"Centered slot hit matches rendered position "+facing);
                    for(var member:members){var old=VectorPropellerBlock.slotPosition(facing,channel,first);check(VectorPropellerBlock.slotAt(member,face,new net.minecraft.world.phys.Vec3(old.x,old.y,old.z))==null,"Old duplicated slots are inactive");}
                }
                for(int input=0;input<4;input++){
                    var motorPos=members.get(input).getBlockPos().relative(facing.getOpposite());motor(level,motorPos,facing,64);ticks(level,members,100);
                    for(var be:members)check(Math.abs(Math.abs(be.getSpeed())-64)<.01 && be.getSpeed()==lead.getSpeed(),"Any port drives all shafts: "+facing+" port="+input+" actual="+be.getSpeed());
                    double previousSpeed=lead.getSpeed(),previousThrust=lead.getScaledThrust();
                    MarineAssembly.finishChanged(members.get(input),input%2==0);
                    for(var be:members)check(be.getSpeed()==previousSpeed,"Finish preserves driven shaft speed");
                    check(lead.getScaledThrust()==previousThrust,"Finish preserves live thrust");
                    double stress=members.stream().mapToDouble(VectorPropellerEntity::calculateStressApplied).sum();check(stress>0&&Math.abs(stress-4*lead.calculateStressApplied())<1e-6,"All four members contribute stress");
                    level.setBlockAndUpdate(motorPos,Blocks.AIR.defaultBlockState());ticks(level,members,160);
                    for(var be:members)check(be.getSpeed()==0,"Removing drive clears group source");
                }
                var motorPos=members.get(2).getBlockPos().relative(facing.getOpposite());motor(level,motorPos,facing,32);ticks(level,members,100);
                for(var pos:BlockPos.betweenClosed(-3,107,-3,4,114,4))if(level.isEmptyBlock(pos))level.setBlock(pos,Blocks.WATER.defaultBlockState(),2);
                for(var be:members)level.setBlock(be.getBlockPos(),be.getBlockState().setValue(BlockStateProperties.WATERLOGGED,true),2);
                ticks(level,members,20);check(lead.immersion()==1&&Math.abs(lead.getThrust())>0,"Submerged group thrust "+facing+" wet="+lead.immersion());
                check(Math.abs(Math.abs(lead.getThrust())-1536)<.01,"2x2 thrust at 32 RPM is 16 times single");
                check(Math.abs(Math.abs(lead.getAirflow())-9.6)<.001,"Group flow retains single rotor speed");
                var tx=new Transmitter(anchor.offset(3,0,0));Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,tx);ticks(level,members,30);
                check(Math.abs(Math.toDegrees(lead.direction().angle(lead.forward()))-30)<1e-4,"Shared wireless steering");
                var inverted=lead.direction();members.get(2).steeringMode.setValue(0);ticks(level,members,30);
                for(var be:members)check(be.steeringMode.getValue()==0,"Invert from any member");
                check(lead.direction().distance(new Vector3d(lead.forward()).mul(2*inverted.dot(lead.forward())).sub(inverted))<1e-6,"Both-axis control reversal");
                members.get(1).steeringReceivers()[1].frequency(true,new ItemStack(Items.GOLD_INGOT));
                for(var be:members)check(be.receivers[1].item(true).is(Items.GOLD_INGOT),"Frequency changes shared and saved on all members");
                Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level,tx);
                var saved=lead.saveWithFullMetadata(level.registryAccess());check(!saved.contains("MarineGroup"),"Membership not saved in absolute world coordinates");lead.loadWithComponents(saved,level.registryAccess());ticks(level,members,20);check(lead.assembly!=null,"Group re-forms after reload");
                var removed=members.remove(3);level.setBlockAndUpdate(removed.getBlockPos(),Blocks.AIR.defaultBlockState());ticks(level,members,30);
                for(var be:members){check(be.assembly==null&&!be.getBlockState().getValue(UnderwaterPropellerBlock.GROUPED),"Break dissolves group");check(be.receivers[1].item(true).is(Items.GOLD_INGOT),"Split preserves shared frequencies");}
                check(Math.abs(members.get(2).getSpeed())==32&&members.get(0).getSpeed()==0&&members.get(1).getSpeed()==0,"Split removes virtual shaft links");
                members.add(place(level,removed.getBlockPos(),facing));ticks(level,members,30);check(members.stream().allMatch(be->be.assembly!=null&&Math.abs(be.getSpeed())==32),"Replacing corner restores drive");
                // A reversed corner or a different facing cannot form the shared assembly.
                var changed=members.get(3);level.setBlockAndUpdate(changed.getBlockPos(),changed.getBlockState().cycle(VectorPropellerBlock.REVERSED));ticks(level,members,20);check(members.stream().allMatch(be->be.assembly==null),"Mixed pitch rejected");
            }
            clear(level);var array=new ArrayList<VectorPropellerEntity>();for(int x=0;x<4;x++)for(int y=0;y<4;y++)array.add(place(level,anchor.offset(x,y,0),Direction.NORTH));ticks(level,array,20);
            check(array.stream().filter(VectorPropellerEntity::isAssemblyLeader).count()==4,"4x4 array partitions into four non-overlapping squares");
            for(var be:array)check(be.assembly!=null&&be.assembly.members().contains(be.getBlockPos()),"Unambiguous array membership");
            clear(level);array.clear();for(int x=0;x<3;x++)for(int y=0;y<2;y++)array.add(place(level,anchor.offset(x,y,0),Direction.NORTH));ticks(level,array,20);check(array.stream().filter(be->be.assembly!=null).count()==4,"3x2 forms one group and two singles");
            // Ship storage positions must not affect grouping, wetness, steering or force application.
            clear(level);place(level,anchor,Direction.NORTH);
            var assembly=dev.simulated_team.simulated.util.SimAssemblyHelper.assembleFromSingleBlock(level,anchor,anchor,true,true);check(assembly!=null,"Marine craft assembles");
            var ship=(dev.ryanhcode.sable.sublevel.ServerSubLevel)assembly.subLevel();var shipAnchor=anchor.offset(assembly.offset());var moving=new ArrayList<VectorPropellerEntity>();
            for(var pos:MarineAssembly.square(shipAnchor,Direction.NORTH)){var be=MarineAssembly.member(level,pos);if(be==null)be=place(level,pos,Direction.NORTH);else be.initialize();moving.add(be);}
            var port=moving.get(3).getBlockPos().south();motor(level,port,Direction.NORTH,32);ticks(level,moving,80);var lead=moving.getFirst();check(moving.stream().allMatch(be->be.assembly!=null&&Math.abs(be.getSpeed())==32),"Ship gearbox shares fourth input");
            for(var pos:BlockPos.betweenClosed(-4,106,-4,5,115,5))level.setBlock(pos,Blocks.WATER.defaultBlockState(),2);
            lead.receivers[0].frequency(true,new ItemStack(Items.DIAMOND));lead.receivers[0].frequency(false,new ItemStack(Items.EMERALD));var tx=new Transmitter(anchor.offset(3,0,0));Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,tx);ticks(level,moving,10);
            for(int i=0;i<40;i++)for(var be:moving)be.sable$physicsTick(ship,null,1.0/60);ticks(level,moving,1);
            check(lead.immersion()==1,"Shared disk samples physical water on ship");
            check(Math.abs(Math.toDegrees(lead.direction().angle(lead.forward()))-30)<1e-4,"Steered ship assembly");
            var forces=ship.getOrCreateQueuedForceGroup(dev.ryanhcode.sable.api.physics.force.ForceGroups.PROPULSION.get());forces.reset();for(var be:moving)be.sable$physicsTick(ship,null,1.0/60);
            var expected=lead.direction().mul(lead.getScaledThrust()/60);check(expected.lengthSquared()>0&&forces.getForceTotal().getLocalForce().distance(expected)<1e-5,"Only one combined force for four actors");
            var arm=lead.rotorCenter().sub(ship.getMassTracker().getCenterOfMass());check(forces.getForceTotal().getLocalTorque().distance(arm.cross(expected))<1e-5,"Combined force acts at the 2x2 center");
            for(var pos:BlockPos.betweenClosed(-4,106,-4,5,115,5))level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);ticks(level,moving,2);forces.reset();for(var be:moving)be.sable$physicsTick(ship,null,1.0/60);check(forces.getForceTotal().getLocalForce().lengthSquared()==0,"No grouped thrust out of water");
            Create.REDSTONE_LINK_NETWORK_HANDLER.removeFromNetwork(level,tx);
            dev.simulated_team.simulated.util.SimAssemblyHelper.disassembleSubLevel(level,ship,shipAnchor,anchor,net.minecraft.world.level.block.Rotation.NONE,false);
            var restored=new ArrayList<VectorPropellerEntity>();for(var pos:MarineAssembly.square(anchor,Direction.NORTH)){var be=MarineAssembly.member(level,pos);check(be!=null,"Group blocks restored from ship");be.initialize();restored.add(be);}ticks(level,restored,20);check(restored.stream().allMatch(be->be.assembly!=null&&be.receivers[0].item(true).is(Items.DIAMOND)),"Ship disassembly re-forms group with shared settings");
            System.out.println("MARINE_GROUP_TESTS_PASSED: "+checks);
        }catch(Throwable error){System.out.println("MARINE_GROUP_TESTS_FAILED");error.printStackTrace();}finally{shutdown=60;}
    }
    public record Transmitter(BlockPos pos) implements com.simibubi.create.content.redstone.link.IRedstoneLinkable {
        public boolean isListening(){return false;}public int getTransmittedStrength(){return 15;}public void setReceivedStrength(int p){}public boolean isAlive(){return true;}public BlockPos getLocation(){return pos;}
        public net.createmod.catnip.data.Couple<com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency> getNetworkKey(){return net.createmod.catnip.data.Couple.create(com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency.of(new ItemStack(Items.DIAMOND)),com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency.of(new ItemStack(Items.EMERALD)));}
    }
}






