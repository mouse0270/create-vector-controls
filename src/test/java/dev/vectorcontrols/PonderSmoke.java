package dev.vectorcontrols.tests;

import java.util.List;
import dev.vectorcontrols.*;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid="vectorcontrols_tests",value=Dist.CLIENT)
public final class PonderSmoke {
    private static int ticks;
    private static final String[] IDS={"andesite_propeller","wooden_propeller","smart_propeller","underwater_propeller","propeller_bearing","gyroscopic_propeller_bearing"};
    private static ResourceLocation id(String path){return ResourceLocation.fromNamespaceAndPath(VectorPropellers.ID,path);}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(Boolean.getBoolean("vectorcontrols.migrationOnly")){var client=Minecraft.getInstance();if(client.level!=null&&++ticks==80)client.stop();return;}
        if(!Boolean.getBoolean("vectorcontrols.ponderSmoke"))return;
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;
        ticks++;
        try{
            if(ticks==30){
                int count=0;
                for(String item:IDS){
                    var scenes=PonderIndex.getSceneAccess().compile(id(item));
                    if(scenes.size()!=(item.equals("underwater_propeller")?5:item.equals("gyroscopic_propeller_bearing")?4:3))throw new AssertionError("Registration "+item);
                    for(var scene:scenes){
                        if(scene.getTitle().contains(".ponder."))throw new AssertionError("Untranslated title");
                        for(int replay=0;replay<2;replay++){
                            scene.begin();int n=0;while(!scene.isFinished()&&n++<2500){scene.tick();verifyState(scene);}
                            if(!scene.isFinished())throw new AssertionError("Scene did not finish: "+scene.getId());
                            if(scene.getWorld().getBlockState(BlockPos.ZERO).isAir())throw new AssertionError("Missing schematic");
                        }
                        count++;
                    }
                }
                System.out.println("PONDER_TESTS_PASSED: "+count+" registered scenes, complete playback and replay");
                open(mc,0,350);
            }
            if(ticks==55)shot(mc,"ponder-pairing.png");
            if(ticks==65)open(mc,2,310);
            if(ticks==90)shot(mc,"ponder-inversion.png");
            if(ticks==100)open(mc,3,580);
            if(ticks==125)shot(mc,"ponder-underwater.png");
            for(int i=0;i<IDS.length;i++){
                if(ticks==140+i*35)openVariant(mc,IDS[i]);
                if(ticks==165+i*35)shot(mc,"ponder-"+IDS[i]+".png");
            }
            if(ticks==355){var ui=new Preview(PonderIndex.getSceneAccess().compile(id("andesite_propeller")).get(1));mc.setScreen(ui);ui.seekToTime(1100);}
            if(ticks==380)shot(mc,"ponder-diagonal-inverted.png");
            for(int stage=0;stage<dev.vectorcontrols.ponder.GyroScenes.STAGES.length;stage++){
                if(ticks==400+stage*35){var ui=new Preview(PonderIndex.getSceneAccess().compile(id("gyroscopic_propeller_bearing")).get(3));mc.setScreen(ui);ui.seekToTime(dev.vectorcontrols.ponder.GyroScenes.snapshotTick(stage));}
                if(ticks==425+stage*35)shot(mc,"gyro-"+(stage+1)+"-"+dev.vectorcontrols.ponder.GyroScenes.STAGES[stage]+".png");
            }
            for(int stage=0;stage<4;stage++){
                if(ticks==700+stage*35)open(mc,4,new int[]{180,290,620,730}[stage]);
                if(ticks==725+stage*35)shot(mc,"ponder-finish-"+new String[]{"single-andesite","single-brass","2x2-andesite","2x2-brass"}[stage]+".png");
            }
            if(ticks==850){System.out.println("PONDER_RENDER_PASSED");mc.stop();}
        }catch(Throwable error){System.out.println("PONDER_TESTS_FAILED");error.printStackTrace();mc.stop();}
    }
    private static void verifyState(PonderScene scene){
        String path=scene.getId().getPath();int t=scene.getCurrentTime();
        if(path.equals("underwater_finishes")&&(t==180||t==290||t==620||t==730)){
            boolean andesite=t==180||t==620,grouped=t>=620;
            var head=dev.vectorcontrols.ponder.VectorScenes.HEAD;
            var group=new MarineAssembly.Group(head.west(),net.minecraft.core.Direction.NORTH);
            for(var pos:grouped?group.members():java.util.List.of(head)){
                var be=(VectorPropellerEntity)scene.getWorld().getBlockEntity(pos);
                if(be==null)throw new AssertionError("Missing finish entity at "+pos+" tick="+t+" state="+scene.getWorld().getBlockState(pos));
                if(be.getBlockState().getValue(UnderwaterPropellerBlock.ANDESITE_FINISH)!=andesite||scene.getWorld().getBlockState(pos).getValue(UnderwaterPropellerBlock.ANDESITE_FINISH)!=andesite)throw new AssertionError("Ponder finish mismatch at "+t);
                if(be.getSpeed()!=32)throw new AssertionError("Finish scene changed RPM at "+t);
                if(grouped&&!group.equals(be.assembly))throw new AssertionError("Finish scene lost assembly");
                if(!be.receivers[0].item(true).is(net.minecraft.world.item.Items.GOLD_INGOT))throw new AssertionError("Finish scene changed frequencies");
            }
        }
        if(path.equals("gyro_stabilization")){
            for(int stage=0;stage<dev.vectorcontrols.ponder.GyroScenes.STAGES.length;stage++)if(t==dev.vectorcontrols.ponder.GyroScenes.snapshotTick(stage)){
                var be=(VectorBearingEntity)scene.getWorld().getBlockEntity(dev.vectorcontrols.ponder.GyroScenes.BEARING);
                double roll=dev.vectorcontrols.ponder.GyroScenes.ROLL[stage];
                double expected=stage==2?30:stage==3?-30:stage==6?10:0;
                if(stage==5){var target=new org.joml.Vector3d(0,1,0).rotateZ(Math.toRadians(-roll));dev.simulated_team.simulated.util.SimMathUtils.clampIntoCone(target,new org.joml.Vector3d(0,1,0),Math.toRadians(12));target.normalize().rotateZ(Math.toRadians(roll));expected=Math.toDegrees(Math.atan2(-target.x,target.y));}
                var world=new org.joml.Vector3d(be.thrustDirection).rotateZ(Math.toRadians(roll));
                double actual=Math.toDegrees(Math.atan2(-world.x,world.y));
                if(Math.abs(actual-expected)>.01)throw new AssertionError("Gyro scene stage "+stage+" tilt="+actual+" expected="+expected);
            }
            return;
        }
        if(t==60&&!path.equals("underwater_assembly")){
            var state=scene.getWorld().getBlockState(dev.vectorcontrols.ponder.VectorScenes.HEAD);
            if(!net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(scene.getLocation()))throw new AssertionError("Wrong hovered block: "+scene.getLocation()+" got "+state);
            if(!scene.getWorld().getBlockState(BlockPos.ZERO).is(net.minecraft.world.level.block.Blocks.WHITE_CONCRETE)||!scene.getWorld().getBlockState(new BlockPos(1,0,0)).is(net.minecraft.world.level.block.Blocks.SNOW_BLOCK))throw new AssertionError("Wrong base pattern");
        }
        if(path.equals("controller_pairing")&&t==310){
            var be=(SteeringHost)scene.getWorld().getBlockEntity(dev.vectorcontrols.ponder.VectorScenes.HEAD);
            if(!be.steeringReceivers()[3].item(true).is(net.minecraft.world.item.Items.DIAMOND)||!be.steeringReceivers()[3].item(false).is(net.minecraft.world.item.Items.DIAMOND))throw new AssertionError("Pairing demonstration frequencies missing");
        }
        if(path.equals("invert_steering")&&t==300){
            var host=(SteeringHost)scene.getWorld().getBlockEntity(dev.vectorcontrols.ponder.VectorScenes.HEAD);
            var normal=new org.joml.Vector3d(host.getBlockDirection().getStepX(),host.getBlockDirection().getStepY(),host.getBlockDirection().getStepZ());
            var expected=Steering.local(Steering.controls(0,0,0,15,true,30),normal);
            var actual=host instanceof VectorPropellerEntity be?be.direction():new org.joml.Vector3d(normal).rotate(new org.joml.Quaterniond(((VectorBearingEntity)host).renderTilt(1)));
            int mode=host instanceof VectorPropellerEntity be?be.steeringMode.getValue():((VectorBearingEntity)host).steeringMode.getValue();
            if(actual.distance(expected)>.001||mode!=1)throw new AssertionError("Inverted demonstration "+scene.getLocation()+": "+actual+" expected="+expected);
        }
        if(path.equals("analog_steering")&&(t==180||t==290||t==400)){
            int power=t==180?5:t==290?10:15;
            var lever=(com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity)scene.getWorld().getBlockEntity(dev.vectorcontrols.ponder.VectorScenes.leverPos(3));
            if(lever.getState()!=power)throw new AssertionError("Wrong analog step "+t+": "+lever.getState());
            var link=(com.simibubi.create.content.redstone.link.RedstoneLinkBlockEntity)scene.getWorld().getBlockEntity(dev.vectorcontrols.ponder.VectorScenes.linkPos(3));
            if(link.getSignal()!=power)throw new AssertionError("Link power does not match lever");
            var host=(SteeringHost)scene.getWorld().getBlockEntity(dev.vectorcontrols.ponder.VectorScenes.HEAD);
            var n=new org.joml.Vector3d(host.getBlockDirection().getStepX(),host.getBlockDirection().getStepY(),host.getBlockDirection().getStepZ());
            var actual=host instanceof VectorPropellerEntity be?be.direction():new org.joml.Vector3d(n).rotate(new org.joml.Quaterniond(((VectorBearingEntity)host).renderTilt(1)));
            var expected=Steering.local(Steering.controls(0,0,0,power,false,30),n);
            if(actual.distance(expected)>.001)throw new AssertionError("Analog angle mismatch "+scene.getLocation());
        }
        if((path.equals("analog_steering")&&(t==950||t==1100))||(path.equals("invert_steering")&&(t==700||t==830))){
            boolean inverted=t==1100||t==830;
            var host=(SteeringHost)scene.getWorld().getBlockEntity(dev.vectorcontrols.ponder.VectorScenes.HEAD);
            for(int c=0;c<4;c++){
                var lever=(com.simibubi.create.content.redstone.analogLever.AnalogLeverBlockEntity)scene.getWorld().getBlockEntity(dev.vectorcontrols.ponder.VectorScenes.leverPos(c));
                if(lever.getState()!=(c==0||c==3?15:0))throw new AssertionError("Diagonal input must remain Up + Left");
            }
            var n=new org.joml.Vector3d(host.getBlockDirection().getStepX(),host.getBlockDirection().getStepY(),host.getBlockDirection().getStepZ());
            var expected=Steering.local(Steering.controls(15,0,0,15,inverted,30),n);
            var actual=host instanceof VectorPropellerEntity be?be.direction():new org.joml.Vector3d(n).rotate(new org.joml.Quaterniond(((VectorBearingEntity)host).renderTilt(1)));
            if(actual.distance(expected)>.001)throw new AssertionError("Diagonal inversion mismatch "+scene.getLocation()+" at "+t);
            if(scene.getBasePlateSize()!=9||!dev.vectorcontrols.ponder.VectorScenes.HEAD.equals(new BlockPos(4,2,4)))throw new AssertionError("Propeller not centered");
            if(!scene.getWorld().getBlockState(new BlockPos(4,0,8)).is(net.minecraft.world.level.block.Blocks.WHITE_CONCRETE))throw new AssertionError("Platform edge changed");
            int driveY=host instanceof VectorPropellerEntity be&&be.isSmart()?1:2;
            if(driveY==2){
                if(!scene.getWorld().getBlockState(new BlockPos(4,2,9)).is(com.simibubi.create.AllBlocks.COGWHEEL.get())||!scene.getWorld().getBlockState(new BlockPos(5,1,9)).is(com.simibubi.create.AllBlocks.LARGE_COGWHEEL.get())||!scene.getWorld().getBlockState(new BlockPos(4,0,9)).is(com.simibubi.create.AllBlocks.COGWHEEL.get()))throw new AssertionError("Raised drive needs small-large-small cogs");
            }else if(!scene.getWorld().getBlockState(new BlockPos(4,1,9)).is(com.simibubi.create.AllBlocks.LARGE_COGWHEEL.get())||!scene.getWorld().getBlockState(new BlockPos(5,0,9)).is(com.simibubi.create.AllBlocks.COGWHEEL.get()))throw new AssertionError("Smart drive needs its lower cog pair");
        }
        if(path.equals("underwater_assembly")&&t==850){
            var head=dev.vectorcontrols.ponder.VectorScenes.HEAD;
            for(var pos:new MarineAssembly.Group(head.west(),net.minecraft.core.Direction.NORTH).members()){
                if(pos.equals(head.above()))continue;
                var be=(VectorPropellerEntity)scene.getWorld().getBlockEntity(pos);
                if(be.assembly!=null||be.getSpeed()!=(pos.equals(head)?32:0))throw new AssertionError("Split propeller power mismatch at "+pos);
            }
        }
        if(path.equals("underwater_assembly")&&t==670){
            if(scene.getBasePlateSize()!=9)throw new AssertionError("Underwater platform must match control scenes");
            for(var pos:new MarineAssembly.Group(dev.vectorcontrols.ponder.VectorScenes.HEAD.west(),net.minecraft.core.Direction.NORTH).members()){
                if(scene.getWorld().getBlockState(pos.south()).is(com.simibubi.create.AllBlocks.SHAFT.get())!=pos.equals(dev.vectorcontrols.ponder.VectorScenes.HEAD))throw new AssertionError("Only the driven input should have a shaft");
            }
            for(int c=0;c<4;c++){
                if(!scene.getWorld().getBlockState(dev.vectorcontrols.ponder.VectorScenes.leverPos(c)).is(com.simibubi.create.AllBlocks.ANALOG_LEVER.get()))throw new AssertionError("Missing underwater controls");
            }
            if(!scene.getWorld().getBlockState(new BlockPos(4,0,9)).is(com.simibubi.create.AllBlocks.COGWHEEL.get()))throw new AssertionError("Missing edge drive");
        }
        if(path.equals("underwater_assembly")&&(t==220||t==670)){
            var anchor=dev.vectorcontrols.ponder.VectorScenes.HEAD.west();var group=new MarineAssembly.Group(anchor,net.minecraft.core.Direction.NORTH);
            for(var pos:group.members()){
                var be=(VectorPropellerEntity)scene.getWorld().getBlockEntity(pos);
                if(!group.equals(be.assembly)||!be.getBlockState().getValue(UnderwaterPropellerBlock.GROUPED))throw new AssertionError("Missing merged rotor at "+pos+" group="+be.assembly+" state="+be.getBlockState()+" world="+scene.getWorld().getBlockState(pos));
            }
        }
    }
    private static void openVariant(Minecraft mc,String item){
        var ui=new Preview(PonderIndex.getSceneAccess().compile(id(item)).get(1));mc.setScreen(ui);ui.seekToTime(950);
    }
    private static void open(Minecraft mc,int index,int time){
        var scene=PonderIndex.getSceneAccess().compile(id("underwater_propeller")).get(index);
        var ui=new Preview(scene);mc.setScreen(ui);ui.seekToTime(time);
    }
    private static void shot(Minecraft mc,String file){net.minecraft.client.Screenshot.grab(mc.gameDirectory,file,mc.getMainRenderTarget(),m->{});}
    private static final class Preview extends PonderUI {Preview(PonderScene scene){super(List.of(scene));}}
}
















