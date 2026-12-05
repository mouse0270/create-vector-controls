package dev.vectorcontrols.ponder;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import dev.vectorcontrols.*;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Original scenes informed by Propulsion's control demonstrations. */
public final class VectorScenes {
    public static final BlockPos HEAD=new BlockPos(4,2,4);
    private static final Direction FACE=Direction.NORTH;
    private static CreateSceneBuilder setup(SceneBuilder builder,SceneBuildingUtil util,String id,String title){
        var scene=new CreateSceneBuilder(builder);
        scene.title(id,title);scene.configureBasePlate(0,0,9);scene.scaleSceneView(.85f);scene.showBasePlate();
        scene.addInstruction(ponder->ponder.getTransform().yRotation.startWithValue(235));
        scene.addInstruction(new net.createmod.ponder.foundation.instruction.TickingInstruction(false,1800){
            @Override public void tick(net.createmod.ponder.foundation.PonderScene ponder){
                super.tick(ponder);
                // Ponder does not tick block entities; animate only the preview rotor, not live physics.
                for(var pos:BlockPos.betweenClosed(0,1,0,9,4,9))if(ponder.getWorld().getBlockEntity(pos) instanceof VectorPropellerEntity be){
                    be.rotationSpeed=be.getSpeed()*.3f;
                    be.setPreviousAngle(be.getAngle());be.setAngle(be.getAngle()+be.rotationSpeed);
                }else if(ponder.getWorld().getBlockEntity(pos) instanceof com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity lever){lever.tick();
                }
            }
        });
        scene.idle(10);return scene;
    }
    private static Direction facing(net.minecraft.world.level.block.Block block){return block instanceof VectorSmartPropellerBlock?Direction.UP:FACE;}
    private static void single(CreateSceneBuilder scene,SceneBuildingUtil util,net.minecraft.world.level.block.Block block){
        var face=facing(block);var shaft=HEAD.relative(face.getOpposite());
        scene.world().setBlock(HEAD,block.defaultBlockState().setValue(VectorPropellerBlock.FACING,face),false);
        scene.world().setBlock(shaft,AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,face.getAxis()),false);
        scene.world().showSection(util.select().fromTo(HEAD,shaft),Direction.DOWN);
        drive(scene,util,face==FACE?2:1);
        controls(scene,util);scene.idle(20);
    }
    private static void drive(CreateSceneBuilder scene,SceneBuildingUtil util,int driveY){
        if(driveY==1)scene.world().setBlock(HEAD.below(),AllBlocks.GEARBOX.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.X),false);
        for(int z=5;z<=8;z++)scene.world().setBlock(new BlockPos(4,driveY,z),AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.Z),false);
        boolean raised=driveY==2;
        var large=raised?new BlockPos(5,1,9):new BlockPos(4,1,9);
        var small=raised?new BlockPos(4,0,9):new BlockPos(5,0,9);
        var output=new BlockPos(4,driveY,9);
        scene.world().setBlock(large,AllBlocks.LARGE_COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.Z),false);
        scene.world().setBlock(small,AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.Z),false);
        if(raised)scene.world().setBlock(output,AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.Z),false);
        scene.world().showSection(util.select().fromTo(4,driveY,5,4,driveY,8),Direction.DOWN);
        // Place the thin cog faces against the outside edge, not over a baseplate cell.
        var cogs=scene.world().showIndependentSectionImmediately(util.select().position(large).add(util.select().position(small)).add(util.select().position(output)));
        scene.world().moveSection(cogs,new Vec3(0,0,-.375),0);
        scene.world().setKineticSpeed(util.select().fromTo(4,driveY,4,4,driveY,9),32);
        scene.world().setKineticSpeed(util.select().position(HEAD),32);
        scene.world().setKineticSpeed(util.select().position(large),raised?-16:32);
        scene.world().setKineticSpeed(util.select().position(small),raised?32:-64);
    }
    public static BlockPos linkPos(int channel){return new BlockPos(new int[]{2,3,5,6}[channel],1,2);}
    public static BlockPos leverPos(int channel){return linkPos(channel).north();}
    private static net.minecraft.world.item.Item channelItem(int channel){return new net.minecraft.world.item.Item[]{Items.GOLD_INGOT,Items.IRON_INGOT,Items.EMERALD,Items.DIAMOND}[channel];}
    private static void controls(CreateSceneBuilder s,SceneBuildingUtil u){
        for(int channel=0;channel<4;channel++){
            final int c=channel;
            s.world().setBlock(linkPos(c),AllBlocks.REDSTONE_LINK.getDefaultState().setValue(BlockStateProperties.FACING,Direction.UP),false);
            s.world().setBlock(leverPos(c),AllBlocks.ANALOG_LEVER.getDefaultState().setValue(BlockStateProperties.ATTACH_FACE,net.minecraft.world.level.block.state.properties.AttachFace.FLOOR).setValue(BlockStateProperties.HORIZONTAL_FACING,Direction.SOUTH),false);
            s.world().showSection(u.select().fromTo(linkPos(c),leverPos(c)),Direction.DOWN);
            s.world().modifyBlockEntity(linkPos(c),com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity.class,be->{
                var tag=be.saveWithFullMetadata(be.getLevel().registryAccess());tag.putBoolean("Transmitter",true);
                tag.put("FrequencyFirst",new ItemStack(channelItem(c)).saveOptional(be.getLevel().registryAccess()));
                tag.put("FrequencyLast",new ItemStack(channelItem(c)).saveOptional(be.getLevel().registryAccess()));
                be.loadWithComponents(tag,be.getLevel().registryAccess());
            });
        }
    }
    private static void configureChannels(CreateSceneBuilder s){host(s,host->{for(int c=0;c<4;c++)for(boolean first:new boolean[]{true,false})host.steeringReceivers()[c].frequency(first,new ItemStack(channelItem(c)));});}
    private static void pose(SteeringHost host,org.joml.Vector3d d){
        var be=host.steeringEntity();var prefix=be instanceof VectorBearingEntity?"BearingSteer":"Steer";
        var tag=be.saveWithFullMetadata(be.getLevel().registryAccess());
        var current=new org.joml.Vector3d(tag.getDouble(prefix+"X"),tag.getDouble(prefix+"Y"),tag.getDouble(prefix+"Z"));
        var next=Steering.advance(current,d,120,.05);
        tag.putDouble(prefix+"X",next.x);tag.putDouble(prefix+"Y",next.y);tag.putDouble(prefix+"Z",next.z);
        be.loadWithComponents(tag,be.getLevel().registryAccess());
        if(be instanceof VectorBearingEntity bearing)bearing.forceTilt(bearing.getBlockState());
    }
    private static void ramp(CreateSceneBuilder s,int left,int right,int down,int up,boolean inverted){
        int[] target={left,right,down,up};
        for(int frame=0;frame<30;frame++){
            s.addInstruction(ponder->{
                int[] powers=new int[4];
                for(int c=0;c<4;c++){
                    var lever=(com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity)ponder.getWorld().getBlockEntity(leverPos(c));
                    int old=lever.getState();powers[c]=old+Integer.signum(target[c]-old);
                    var tag=lever.saveWithFullMetadata(ponder.getWorld().registryAccess());tag.putInt("State",powers[c]);lever.loadWithComponents(tag,ponder.getWorld().registryAccess());
                    var link=(com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity)ponder.getWorld().getBlockEntity(linkPos(c));
                    var linkTag=link.saveWithFullMetadata(ponder.getWorld().registryAccess());linkTag.putInt("Transmit",powers[c]);link.loadWithComponents(linkTag,ponder.getWorld().registryAccess());
                    var state=link.getBlockState().setValue(BlockStateProperties.POWERED,powers[c]>0);
                    ponder.getWorld().setBlock(linkPos(c),state,2);link.setBlockState(state);
                }
                pose((SteeringHost)ponder.getWorld().getBlockEntity(HEAD),Steering.controls(powers[0],powers[1],powers[2],powers[3],inverted,30));
            });s.idle(1);
        }
    }
    public static void analog(SceneBuilder builder,SceneBuildingUtil util,net.minecraft.world.level.block.Block block){
        var s=setup(builder,util,"analog_steering","Steering with analog levers");single(s,util,block);configureChannels(s);
        text(s,"analog.layout",Vec3.atCenterOf(linkPos(3)),90);
        s.overlay().showControls(Vec3.atCenterOf(leverPos(3)),Pointing.DOWN,50).rightClick();
        ramp(s,0,0,0,5,false);text(s,"analog.low",Vec3.atCenterOf(leverPos(3)),65);
        ramp(s,0,0,0,10,false);text(s,"analog.medium",Vec3.atCenterOf(HEAD),65);
        ramp(s,0,0,0,15,false);text(s,"analog.full",Vec3.atCenterOf(HEAD),75);
        ramp(s,0,0,15,0,false);text(s,"analog.opposite",Vec3.atCenterOf(leverPos(2)),75);
        ramp(s,15,0,0,0,false);text(s,"analog.horizontal",Vec3.atCenterOf(leverPos(0)),65);
        ramp(s,0,15,0,0,false);s.idle(40);
        ramp(s,15,15,0,0,false);text(s,"analog.cancel",Vec3.atCenterOf(HEAD),75);
        ramp(s,15,0,0,15,false);text(s,"analog.diagonal",Vec3.atCenterOf(HEAD),95);
        host(s,be->mode(be,1));ramp(s,15,0,0,15,true);text(s,"analog.diagonal_inverted",Vec3.atCenterOf(HEAD),95);
        host(s,be->mode(be,0));ramp(s,0,0,0,0,false);text(s,"analog.release",Vec3.atCenterOf(HEAD),75);s.markAsFinished();
    }
    private static Vec3 slot(Direction face,int channel,boolean first){var p=VectorPropellerBlock.slotPosition(face,channel,first);return new Vec3(HEAD.getX()+p.x,HEAD.getY()+p.y,HEAD.getZ()+p.z);}
    private static void text(CreateSceneBuilder s,String key,Vec3 target,int duration){
        s.overlay().showText(duration).sharedText(key).independent(-70).attachKeyFrame();
        s.overlay().chaseBoundingBoxOutline(PonderPalette.BLUE,"caption_target",new AABB(target,target).inflate(.12),duration);s.idle(duration+10);
    }
    private static void highlight(CreateSceneBuilder s,Vec3 target,int ticks){
        s.overlay().chaseBoundingBoxOutline(PonderPalette.BLUE,"frequency",new AABB(target,target).inflate(.14),ticks);
    }
    private static void host(CreateSceneBuilder scene,java.util.function.Consumer<SteeringHost> change){
        scene.addInstruction(ponder->{if(ponder.getWorld().getBlockEntity(HEAD) instanceof SteeringHost host)change.accept(host);});
    }
    private static void mode(SteeringHost host,int value){
        if(host instanceof VectorBearingEntity be)be.steeringMode.setValue(value);
        else if(host instanceof VectorPropellerEntity be)be.steeringMode.setValue(value);
    }
    private static void tilt(CreateSceneBuilder s,SceneBuildingUtil u,int left,int right,int down,int up,boolean inverted){
        var d=Steering.controls(left,right,down,up,inverted,30);
        for(int i=0;i<12;i++){
            host(s,host->{
                var be=host.steeringEntity();var prefix=be instanceof VectorBearingEntity?"BearingSteer":"Steer";
                var tag=be.saveWithFullMetadata(be.getLevel().registryAccess());
                var current=new org.joml.Vector3d(tag.getDouble(prefix+"X"),tag.getDouble(prefix+"Y"),tag.getDouble(prefix+"Z"));
                var next=Steering.advance(current,d,120,.05);
                tag.putDouble(prefix+"X",next.x);tag.putDouble(prefix+"Y",next.y);tag.putDouble(prefix+"Z",next.z);
                be.loadWithComponents(tag,be.getLevel().registryAccess());
                if(be instanceof VectorBearingEntity bearing)bearing.forceTilt(bearing.getBlockState());
            });s.idle(1);
        }
    }
    public static void pairing(SceneBuilder builder,SceneBuildingUtil util,net.minecraft.world.level.block.Block block){
        var s=setup(builder,util,"controller_pairing","Pairing a Link Controller");single(s,util,block);
        text(s,"pair.intro",Vec3.atCenterOf(HEAD),80);
        var blue=slot(facing(block),3,true);var red=slot(facing(block),3,false);
        highlight(s,blue,65);s.overlay().showControls(blue,Pointing.DOWN,50).rightClick().withItem(new ItemStack(Items.DIAMOND));
        text(s,"pair.blue",blue,65);
        host(s,be->be.steeringReceivers()[3].frequency(true,new ItemStack(Items.DIAMOND)));
        highlight(s,red,65);s.overlay().showControls(red,Pointing.DOWN,50).rightClick().withItem(new ItemStack(Items.DIAMOND));
        text(s,"pair.red",red,65);
        host(s,be->be.steeringReceivers()[3].frequency(false,new ItemStack(Items.DIAMOND)));
        highlight(s,blue,90);s.overlay().showControls(blue,Pointing.DOWN,70).rightClick().withItem(AllItems.LINKED_CONTROLLER.asStack());
        text(s,"pair.click",blue,90);
        text(s,"pair.key",blue,95);s.effects().indicateSuccess(HEAD);
        tilt(s,util,0,0,0,15,false);text(s,"pair.use",Vec3.atCenterOf(HEAD),90);
        tilt(s,util,0,0,0,0,false);text(s,"pair.repeat",Vec3.atCenterOf(HEAD),90);
        s.markAsFinished();
    }
    public static void inversion(SceneBuilder builder,SceneBuildingUtil util,net.minecraft.world.level.block.Block block){
        var s=setup(builder,util,"invert_steering","Inverting the steering controls");single(s,util,block);configureChannels(s);
        ramp(s,0,0,0,15,false);text(s,"invert.normal",Vec3.atCenterOf(HEAD),80);
        var hub=Vec3.atCenterOf(HEAD).add(Vec3.atLowerCornerOf(facing(block).getNormal()).scale(.7));
        s.overlay().showControls(hub,Pointing.RIGHT,90).rightClick();
        text(s,"invert.hold",hub,90);
        host(s,be->mode(be,1));
        ramp(s,0,0,0,15,true);text(s,"invert.select",hub,90);
        host(s,be->mode(be,0));
        ramp(s,15,0,0,0,false);text(s,"invert.left_normal",hub,70);
        host(s,be->mode(be,1));
        ramp(s,15,0,0,0,true);text(s,"invert.left_inverted",hub,80);
        host(s,be->mode(be,0));ramp(s,15,0,0,15,false);text(s,"analog.diagonal",hub,95);
        host(s,be->mode(be,1));ramp(s,15,0,0,15,true);text(s,"analog.diagonal_inverted",hub,95);
        ramp(s,0,0,0,0,true);text(s,"invert.scope",hub,95);s.markAsFinished();
    }
    public static void underwater(SceneBuilder builder,SceneBuildingUtil util){
        var s=setup(builder,util,"underwater_assembly","Building a 2x2 underwater propeller");
        var anchor=HEAD.west();var group=new MarineAssembly.Group(anchor,FACE);
        var center=new Vec3(4,3,4);
        var state=VectorPropellers.UNDERWATER_BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,FACE);
        for(var p:group.members()){
            s.world().setBlock(p,state,false);s.world().showSection(util.select().position(p),Direction.DOWN);s.idle(20);
        }
        text(s,"water.square",center,90);
        for(var p:group.members()){
            s.world().setBlock(p,state.setValue(UnderwaterPropellerBlock.GROUPED,true),false);
            s.world().modifyBlockEntity(p,VectorPropellerEntity.class,be->{be.setBlockState(state.setValue(UnderwaterPropellerBlock.GROUPED,true));be.assembly=group;});
        }
        s.effects().indicateSuccess(anchor);text(s,"water.merge",center.add(0,0,-.3),85);
        s.rotateCameraY(180);s.idle(40);
        var input=HEAD.south();
        s.world().setBlock(input,AllBlocks.SHAFT.getDefaultState().setValue(BlockStateProperties.AXIS,Direction.Axis.Z),false);
        s.world().showSection(util.select().position(input),Direction.NORTH);
        text(s,"water.shafts",center.add(0,0,1.5),90);
        drive(s,util,2);
        s.world().setKineticSpeed(util.select().fromTo(anchor,anchor.above().east().south()),32);
        for(var p:group.members())s.world().modifyBlockEntity(p,VectorPropellerEntity.class,be->be.assembly=group);
        text(s,"water.drive",center.add(0,0,1.5),85);
        s.rotateCameraY(-180);s.idle(40);
        controls(s,util);
        for(var p:group.members())s.world().modifyBlockEntity(p,VectorPropellerEntity.class,be->{
            for(int c=0;c<4;c++)for(boolean first:new boolean[]{true,false})be.steeringReceivers()[c].frequency(first,new ItemStack(channelItem(c)));
            be.assembly=group;
        });
        text(s,"water.controls",Vec3.atCenterOf(linkPos(3)),95);
        var water=util.select().fromTo(2,1,3,5,4,3);
        s.world().setBlocks(water,Blocks.WATER.defaultBlockState(),false);
        s.world().showSection(water,Direction.UP);
        text(s,"water.wet",center.add(0,0,-1),100);
        s.world().hideSection(water,Direction.DOWN);s.idle(20);
        s.world().hideSection(util.select().position(anchor.above().east()),Direction.UP);s.idle(20);
        s.world().setBlock(anchor.above().east(),Blocks.AIR.defaultBlockState(),false);
        for(var p:group.members())if(!p.equals(anchor.above().east())){
            s.world().setBlock(p,state,false);s.world().modifyBlockEntity(p,VectorPropellerEntity.class,be->{be.setBlockState(state);be.assembly=null;});
        }
        s.world().setKineticSpeed(util.select().fromTo(anchor,anchor.above().east()),0);
        s.world().setKineticSpeed(util.select().position(HEAD),32);
        text(s,"water.split",center,85);s.markAsFinished();
    }
    /** Reuses the control workbench and its drive; finish changes never alter RPM or channels. */
    public static void finishes(SceneBuilder builder,SceneBuildingUtil util){
        var s=setup(builder,util,"underwater_finishes","Changing underwater propeller finishes");
        single(s,util,VectorPropellers.UNDERWATER_BLOCK.get());configureChannels(s);
        // Front-left housing corner, clear of both the hub and frequency plates.
        var housing=Vec3.atLowerCornerOf(HEAD).add(.08,.82,.18);
        text(s,"finish.intro",housing,70);
        s.overlay().showControls(housing,Pointing.DOWN,55).rightClick().withItem(AllItems.ANDESITE_ALLOY.asStack());s.idle(20);
        finish(s,java.util.List.of(HEAD),true);s.effects().indicateSuccess(HEAD);
        text(s,"finish.andesite",housing,80);
        s.overlay().showControls(housing,Pointing.DOWN,55).rightClick().withItem(AllItems.BRASS_INGOT.asStack());s.idle(20);
        finish(s,java.util.List.of(HEAD),false);s.effects().indicateSuccess(HEAD);
        text(s,"finish.brass",housing,80);
        var plate=slot(FACE,3,true);highlight(s,plate,80);
        text(s,"finish.plates",plate,80);

        var group=new MarineAssembly.Group(HEAD.west(),FACE);
        var state=VectorPropellers.UNDERWATER_BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,FACE);
        for(var pos:group.members())if(!pos.equals(HEAD)){
            s.world().setBlock(pos,state,false);s.world().showSection(util.select().position(pos),Direction.DOWN);s.idle(10);
        }
        for(var pos:group.members()){
            s.world().setBlock(pos,state.setValue(UnderwaterPropellerBlock.GROUPED,true),false);
            s.world().modifyBlockEntity(pos,VectorPropellerEntity.class,be->{
                be.setBlockState(state.setValue(UnderwaterPropellerBlock.GROUPED,true));be.assembly=group;
                for(int c=0;c<4;c++)for(boolean first:new boolean[]{true,false})be.steeringReceivers()[c].frequency(first,new ItemStack(channelItem(c)));
            });
        }
        s.world().setKineticSpeed(util.select().fromTo(group.anchor(),HEAD.above()),32);s.idle(20);
        var corner=Vec3.atLowerCornerOf(group.anchor().above()).add(.08,.82,.18);
        text(s,"finish.group",corner,70);
        s.overlay().showControls(corner,Pointing.DOWN,55).rightClick().withItem(AllItems.ANDESITE_ALLOY.asStack());s.idle(20);
        finish(s,group.members(),true);s.effects().indicateSuccess(group.anchor().above());
        text(s,"finish.group_andesite",corner,80);
        s.overlay().showControls(corner,Pointing.DOWN,55).rightClick().withItem(AllItems.BRASS_INGOT.asStack());s.idle(20);
        finish(s,group.members(),false);s.effects().indicateSuccess(group.anchor().above());
        text(s,"finish.group_brass",corner,80);s.markAsFinished();
    }
    private static void finish(CreateSceneBuilder scene,java.util.List<BlockPos> positions,boolean andesite){
        for(var pos:positions){
            scene.world().modifyBlock(pos,state->state.setValue(UnderwaterPropellerBlock.ANDESITE_FINISH,andesite),false);
            scene.world().modifyBlockEntity(pos,VectorPropellerEntity.class,be->{
                be.setBlockState(be.getBlockState().setValue(UnderwaterPropellerBlock.ANDESITE_FINISH,andesite));
                // Ponder recreates block entities on state changes; restore the preview-only group.
                be.assembly=positions.size()==4?new MarineAssembly.Group(HEAD.west(),FACE):null;
            });
        }
    }
}

