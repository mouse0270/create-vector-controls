package dev.vectorcontrols.tests;
import dev.vectorcontrols.*;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.*;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import com.simibubi.create.content.redstone.link.controller.*;
import java.util.List;
@EventBusSubscriber(modid="vectorcontrols_tests",value=Dist.CLIENT)
public final class MultiplayerClientSmoke {
    private static int last=-1,age,boot;private static boolean failed,done;private static String lastError="";
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(!Boolean.getBoolean("vectorcontrols.multiplayerClient")||failed)return;
        var mc=Minecraft.getInstance();String who=System.getProperty("vectorcontrols.multiplayerWho");boolean a=who.equals("A");
        try{
            if(!MultiplayerSmoke.read("failed-server").isEmpty())throw new AssertionError(MultiplayerSmoke.read("failed-server"));
            if(++boot>30000)throw new AssertionError("Client overall timeout");
            if(!MultiplayerSmoke.read("complete").isEmpty()){System.out.println("MULTIPLAYER_CLIENT_PASSED "+who);mc.stop();return;}
            if(!MultiplayerSmoke.read("restart-required").isEmpty()){System.out.println("MULTIPLAYER_CLIENT_SESSION_PASSED "+who);mc.stop();return;}
            if(mc.level==null||mc.player==null)return;
            MultiplayerSmoke.check(mc.getSingleplayerServer()==null,"Expected external dedicated server");
            String json=MultiplayerSmoke.read("stage.json");if(json.isBlank())return;
            var s=MultiplayerSmoke.JSON.fromJson(json,MultiplayerSmoke.Stage.class);if(s==null)return;
            if(last!=s.id()){last=s.id();age=0;done=false;lastError="";}age++;
            var h=MultiplayerSmoke.host(mc.level,s.pos());if(h==null){if(age>600)throw new AssertionError("Host not received");return;}
            if(s.action().equals("reconnect")&&a&&!Boolean.getBoolean("vectorcontrols.multiplayerRejoined")){MultiplayerSmoke.write("reconnect-A","true");mc.stop();return;}
            if(age==15){
                mc.player.getInventory().selected=0;
                switch(s.action()){
                    case "first","last" -> {if(a)mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,MultiplayerSmoke.slot(h,0,s.action().equals("first")));}
                    case "pair" -> mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,MultiplayerSmoke.slot(h,a?0:3,a));
                    case "invert" -> {if(a)PacketDistributor.sendToServer(new com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket(s.pos(),0,1,null,null,h.getBlockDirection(),false,MultiplayerSmoke.modeId(h)));}
                    case "andesite","brass" -> {if(a){var pos=s.pos();var hit=new BlockHitResult(Vec3.atLowerCornerOf(pos).add(.08,.82,.001),Direction.NORTH,pos,false);mc.gameMode.useItemOn(mc.player,InteractionHand.MAIN_HAND,hit);}}
                    case "release" -> PacketDistributor.sendToServer(new LinkedControllerInputPacket(List.of(a?0:1),false));
                }
            }
            if(s.action().equals("pair")&&age==22){
                MultiplayerSmoke.check(LinkedControllerClientHandler.MODE==LinkedControllerClientHandler.Mode.BIND,"Native bind mode absent");
                PacketDistributor.sendToServer(new ControllerPairing.Bind(a?0:1));
            }
            if(s.powered()&&age%10==0)PacketDistributor.sendToServer(new LinkedControllerInputPacket(List.of(a?0:1),true));
            if(age>=65&&!done){
                try{
                    MultiplayerSmoke.verify(mc.level,s);
                    if(s.action().equals("pair")){
                        var slots=LinkedControllerItem.getFrequencyItems(mc.player.getMainHandItem());
                        MultiplayerSmoke.check(slots.getStackInSlot(a?0:2).is(a?Items.DIAMOND:Items.GOLD_INGOT),"Controller first item / player isolation");
                        MultiplayerSmoke.check(slots.getStackInSlot(a?1:3).is(a?Items.EMERALD:Items.IRON_INGOT),"Controller second item / player isolation");
                        MultiplayerSmoke.check(slots.getStackInSlot(a?2:0).isEmpty(),"Other player's binding leaked");
                        LinkedControllerClientHandler.MODE=LinkedControllerClientHandler.Mode.IDLE;
                    }
                    if(s.action().equals("invert")||s.action().equals("andesite"))net.minecraft.client.Screenshot.grab(mc.gameDirectory,"multiplayer-"+s.id()+"-"+s.action()+".png",mc.getMainRenderTarget(),m->{});
                    MultiplayerSmoke.write("ack-"+who,""+s.id());System.out.println("MP_CLIENT_PASS "+who+" "+s.id()+" "+s.action());done=true;
                }catch(AssertionError error){lastError=error.toString();if(age>260)throw error;}
            }
            if(!done&&age>1800)throw new AssertionError("Stage timeout "+s+" "+lastError);
        }catch(Throwable error){error.printStackTrace();MultiplayerSmoke.write("failed-"+who,error.toString());System.out.println("MULTIPLAYER_CLIENT_FAILED "+who);failed=true;mc.stop();}
    }
}


