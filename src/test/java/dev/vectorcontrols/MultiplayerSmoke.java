package dev.vectorcontrols.tests;

import dev.vectorcontrols.*;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.core.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.item.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.*;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import java.nio.file.*;
import java.util.*;

/** File messages coordinate test stages only. Gameplay changes travel over normal game packets. */
@EventBusSubscriber(modid="vectorcontrols_tests")
public final class MultiplayerSmoke {
    public record Stage(int id,int variant,String action,int x,int y,int z,boolean first,boolean last,boolean inverted,boolean powered,boolean grouped,boolean andesite) {
        public BlockPos pos(){return new BlockPos(x,y,z);}
    }
    public static final com.google.gson.Gson JSON=new com.google.gson.Gson();
    public static Path dir(){return Path.of(System.getProperty("vectorcontrols.multiplayerDir"));}
    public static void write(String name,String value){try{Files.writeString(dir().resolve(name),value);}catch(Exception e){throw new RuntimeException(e);}}
    public static String read(String name){try{return Files.readString(dir().resolve(name));}catch(Exception e){return "";}}
    public static final String[] IDS={"andesite_propeller","wooden_propeller","smart_propeller","underwater_propeller","propeller_bearing","gyroscopic_propeller_bearing","underwater_propeller"};
    private static final List<Stage> stages=new ArrayList<>();
    private static int index=-1,age,boot,checks;
    private static boolean finished;
    private static dev.ryanhcode.sable.sublevel.ServerSubLevel ship; private static BlockPos shipAnchor;
    public static SteeringHost host(Level l,BlockPos p){return (SteeringHost)l.getBlockEntity(p);}
    public static int mode(SteeringHost h){return h instanceof VectorPropellerEntity b?b.steeringMode.getValue():((VectorBearingEntity)h).steeringMode.getValue();}
    public static int modeId(SteeringHost h){return h instanceof VectorPropellerEntity b?b.steeringMode.netId():((VectorBearingEntity)h).steeringMode.netId();}
    public static BlockHitResult slot(SteeringHost h,int channel,boolean first){
        var p=h.steeringEntity().getBlockPos();var v=VectorPropellerBlock.slotPosition(h,channel,first);var n=VectorPropellerBlock.channelNormal(h.getBlockDirection(),channel);
        var face=Direction.getNearest((float)n.x,(float)n.y,(float)n.z);var world=new Vec3(p.getX()+v.x,p.getY()+v.y,p.getZ()+v.z);
        return new BlockHitResult(world,face,BlockPos.containing(world.x-n.x*.01,world.y-n.y*.01,world.z-n.z*.01),false);
    }
    public static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    public static void verify(Level l,Stage s){
        if(s.action.equals("reload"))for(int v=0;v<7;v++)verify(l,new Stage(-1,v,"saved",v*8,100,0,true,true,true,false,v==6,v==3||v==6));
        var h=host(l,s.pos());check(h!=null,"Missing host "+s.pos());
        var r=h.steeringReceivers();check(s.first?r[0].item(true).is(Items.DIAMOND):r[0].item(true).isEmpty(),"First frequency");
        check(s.last?r[0].item(false).is(Items.EMERALD):r[0].item(false).isEmpty(),"Second frequency");
        check(mode(h)==(s.inverted?1:0),"Inversion");
        check(Math.abs(((KineticBlockEntity)h).getSpeed())==32,"RPM");
        var tag=h.steeringEntity().saveWithFullMetadata(l.registryAccess());String key=h instanceof VectorBearingEntity?"BearingSteer":"Steer";
        var actual=new org.joml.Vector3d(tag.getDouble(key+"X"),tag.getDouble(key+"Y"),tag.getDouble(key+"Z"));
        var expected=Steering.controls(s.powered?15:0,0,0,s.powered?15:0,s.inverted,30);
        check(actual.distance(expected)<.02,"Steering: "+actual+" expected "+expected);
        if(h instanceof VectorBearingEntity b)check(b.isRunning()&&b.getMovedContraption()!=null,"Bearing contraption running="+b.isRunning()+" entity="+b.getMovedContraption());
        if(s.variant==3||s.variant==6){
            var positions=s.grouped?MarineAssembly.square(s.pos(),Direction.NORTH):List.of(s.pos());
            for(var p:positions){var b=(VectorPropellerEntity)l.getBlockEntity(p);check(b!=null,"Missing group member");
                check((b.assembly!=null)==s.grouped,"Group membership "+p);check(b.getBlockState().getValue(UnderwaterPropellerBlock.ANDESITE_FINISH)==s.andesite,"Finish "+p);
                check(mode(b)==(s.inverted?1:0),"Shared inversion");
            }
        }
    }
    private static void plan(){
        for(int v=0;v<7;v++){
            int x=v*8;boolean g=v==6;
            add(v,"setup",x,false,false,false,false,g,false);
            add(v,"first",x,true,false,false,false,g,false);add(v,"last",x,true,true,false,false,g,false);
            add(v,"pair",x,true,true,false,false,g,false);add(v,"press",x,true,true,false,true,g,false);
            add(v,"invert",x,true,true,true,true,g,false);add(v,"release",x,true,true,true,false,g,false);
            if(v==3||v==6){add(v,"andesite",x,true,true,true,false,g,true);add(v,"brass",x,true,true,true,false,g,false);add(v,"andesite",x,true,true,true,false,g,true);}
        }
        add(6,"split",48,true,true,true,false,false,true);add(6,"merge",48,true,true,true,false,true,true);
        add(6,"reconnect",48,true,true,true,false,true,true);
        add(6,"reload",48,true,true,true,false,true,true);
        add(0,"ship",64,true,true,false,false,false,false);add(0,"pair",64,true,true,false,false,false,false);add(0,"press",64,true,true,false,true,false,false);add(0,"invert",64,true,true,true,true,false,false);add(0,"release",64,true,true,true,false,false,false);add(0,"ship_disassemble",64,true,true,true,false,false,false);
    }
    private static void add(int v,String a,int x,boolean f,boolean l,boolean i,boolean p,boolean g,boolean gray){stages.add(new Stage(stages.size(),v,a,x,100,0,f,l,i,p,g,gray));}
    public static void motor(net.minecraft.server.level.ServerLevel l,BlockPos p,Direction face){l.setBlockAndUpdate(p,AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(VectorPropellerBlock.FACING,face));var b=(CreativeMotorBlockEntity)l.getBlockEntity(p);b.initialize();b.generatedSpeed.setValue(32);}
    private static void prepare(MinecraftServer server,Stage s) throws Exception {
        var l=server.overworld();var p=s.pos();
        if(s.action.equals("setup")){
            var block=net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(VectorPropellers.ID,IDS[s.variant]));
            var face=s.variant==2?Direction.UP:Direction.NORTH;
            for(var q:s.grouped?MarineAssembly.square(p,face):List.of(p)){
                l.setBlockAndUpdate(q,block.defaultBlockState().setValue(VectorPropellerBlock.FACING,face));var h=host(l,q);h.steeringEntity().initialize();
                h.steeringReceivers()[3].frequency(true,new ItemStack(Items.GOLD_INGOT));h.steeringReceivers()[3].frequency(false,new ItemStack(Items.IRON_INGOT));
            }
            motor(l,p.relative(face.getOpposite()),face);
            if(s.variant==4||s.variant==5){for(int x=-1;x<=1;x++)l.setBlockAndUpdate(p.north().offset(x,0,0),AllBlocks.SAIL_FRAME.getDefaultState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING,face));}
        }
        if(s.action.equals("ship")){
            for(var ground:BlockPos.betweenClosed(p.offset(-16,-2,-16),p.offset(16,-2,16)))l.setBlockAndUpdate(ground,Blocks.BEDROCK.defaultBlockState());
            l.setBlockAndUpdate(p,VectorPropellers.BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,Direction.NORTH));
            var result=dev.simulated_team.simulated.util.SimAssemblyHelper.assembleFromSingleBlock(l,p,p,true,true);
            check(result!=null,"Ship assembly");ship=(dev.ryanhcode.sable.sublevel.ServerSubLevel)result.subLevel();shipAnchor=p.offset(result.offset());
            var h=host(l,shipAnchor);h.steeringEntity().initialize();
            h.steeringReceivers()[0].frequency(true,new ItemStack(Items.DIAMOND));h.steeringReceivers()[0].frequency(false,new ItemStack(Items.EMERALD));
            h.steeringReceivers()[3].frequency(true,new ItemStack(Items.GOLD_INGOT));h.steeringReceivers()[3].frequency(false,new ItemStack(Items.IRON_INGOT));
            motor(l,shipAnchor.south(),Direction.NORTH);
        }
        if(s.action.equals("ship_disassemble")){
            dev.simulated_team.simulated.util.SimAssemblyHelper.disassembleSubLevel(l,ship,shipAnchor,p,net.minecraft.world.level.block.Rotation.NONE,false);ship=null;
        }
        if(ship!=null){p=shipAnchor;stages.set(index,new Stage(s.id,s.variant,s.action,p.getX(),p.getY(),p.getZ(),s.first,s.last,s.inverted,s.powered,s.grouped,s.andesite));}
        if(s.action.equals("split"))l.setBlockAndUpdate(p.east().above(),Blocks.AIR.defaultBlockState());
        if(s.action.equals("merge"))l.setBlockAndUpdate(p.east().above(),VectorPropellers.UNDERWATER_BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,Direction.NORTH));
        for(var player:server.getPlayerList().getPlayers()){
            player.setGameMode(GameType.CREATIVE);player.getAbilities().flying=true;player.onUpdateAbilities();
            boolean a=player.getGameProfile().getName().equals("VectorA");
            var camera=dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(l,new org.joml.Vector3d(p.getX(),p.getY(),p.getZ()));
            player.connection.teleport(camera.x+(a?-1.3:1.3),camera.y+1,camera.z-2.5,0,20);
            if(s.action.equals("first")&&a)give(player,new ItemStack(Items.DIAMOND));
            if(s.action.equals("last")&&a)give(player,new ItemStack(Items.EMERALD));
            if(s.action.equals("pair"))give(player,AllItems.LINKED_CONTROLLER.asStack());
            if(s.action.equals("andesite")&&a)give(player,AllItems.ANDESITE_ALLOY.asStack());
            if(s.action.equals("brass")&&a)give(player,AllItems.BRASS_INGOT.asStack());
        }
        if(s.action.equals("reload"))server.saveEverything(false,true,true);
    }
    private static void give(ServerPlayer p,ItemStack stack){p.getInventory().selected=0;p.getInventory().setItem(0,stack);p.inventoryMenu.broadcastChanges();}
    @SubscribeEvent public static void tick(ServerTickEvent.Post e){
        if(!Boolean.getBoolean("vectorcontrols.multiplayerServer")||finished)return;
        var server=e.getServer();
        try{
            if(++boot>24000)throw new AssertionError("Global multiplayer timeout");
            for(String who:List.of("A","B"))if(!read("failed-"+who).isEmpty())throw new AssertionError(read("failed-"+who));
            if(stages.isEmpty())plan();
            if(index<0){if(server.getPlayerList().getPlayerCount()!=2)return;index=Boolean.getBoolean("vectorcontrols.multiplayerReload")?stages.indexOf(stages.stream().filter(s->s.action.equals("reload")).findFirst().orElseThrow()):Integer.getInteger("vectorcontrols.multiplayerStart",0);prepare(server,stages.get(index));write("stage.json",JSON.toJson(stages.get(index)));System.out.println("MP_STAGE "+stages.get(index));age=0;}
            var s=stages.get(index);age++;
            if(age==40&&s.action.equals("setup")&&(s.variant==4||s.variant==5)){var b=(VectorBearingEntity)host(server.overworld(),s.pos());b.assemble();check(b.isRunning(),"Server bearing assembly failed");System.out.println("MP_BEARING_ASSEMBLED "+s.variant);}
            if(ship!=null&&age%10==0){
                var world=dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(server.overworld(),new org.joml.Vector3d(shipAnchor.getX()+.5,shipAnchor.getY()+.5,shipAnchor.getZ()+.5));
                for(var player:server.getPlayerList().getPlayers()){boolean a=player.getGameProfile().getName().equals("VectorA");player.connection.teleport(world.x+(a?-1.5:1.5),world.y+1,world.z-3,a?-26.565f:26.565f,32);}
            }
            if(age>2400)throw new AssertionError("Stage timed out: "+s);
            if(!read("ack-A").equals(""+s.id)||!read("ack-B").equals(""+s.id))return;
            verify(server.overworld(),s);checks++;System.out.println("MP_SERVER_PASS "+s.id+" "+IDS[s.variant]+" "+s.action);
            if(s.action.equals("reconnect")){
                // The next launch is a real disk reload on a new dedicated-server process.
                server.saveEverything(false,true,true);write("restart-required","true");finished=true;server.halt(false);return;
            }
            if(++index==stages.size()){System.out.println("MULTIPLAYER_SERVER_PASSED: "+checks+" stages this session");write("complete","true");finished=true;server.halt(false);return;}
            prepare(server,stages.get(index));write("stage.json",JSON.toJson(stages.get(index)));System.out.println("MP_STAGE "+stages.get(index));age=0;
        }catch(Throwable error){error.printStackTrace();write("failed-server",error.toString());System.out.println("MULTIPLAYER_SERVER_FAILED");finished=true;server.halt(false);}
    }
}






