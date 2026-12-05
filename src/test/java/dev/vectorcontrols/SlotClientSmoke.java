package dev.vectorcontrols.tests;

import dev.vectorcontrols.VectorPropellers;
import dev.vectorcontrols.VectorPropellerEntity;
import dev.vectorcontrols.VectorPropellerBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.GameType;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid="vectorcontrols_tests",value=Dist.CLIENT)
public final class SlotClientSmoke {
    private static int ticks;
    private static final BlockPos POS=new BlockPos(0,100,0);
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if(!Boolean.getBoolean("vectorcontrols.slotSmoke"))return;
        var mc=Minecraft.getInstance();
        if(mc.level==null||mc.player==null||mc.getSingleplayerServer()==null)return;
        ticks++;
        if(ticks==10)mc.getSingleplayerServer().execute(()->{
            var server=mc.getSingleplayerServer();var level=server.overworld();
            level.setDayTime(6000);
            level.removeBlock(POS,false);
            level.setBlockAndUpdate(POS,VectorPropellers.BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,Direction.NORTH));
            var p=server.getPlayerList().getPlayers().getFirst();p.setGameMode(GameType.CREATIVE);
            p.getAbilities().flying=true;p.onUpdateAbilities();
            p.connection.teleport(-1.4,100.65625-p.getEyeHeight(),1.45,-115.6f,0);
        });
        if(ticks==100||ticks==160||ticks==220) {
            var be=(VectorPropellerEntity)mc.level.getBlockEntity(POS);
            if(!(mc.hitResult instanceof BlockHitResult hit)||!hit.getBlockPos().equals(POS))throw new AssertionError("Camera does not target the test propeller");
            var selected=VectorPropellerBlock.slotAt(be.getBlockDirection(),hit.getDirection(),hit.getLocation().subtract(Vec3.atLowerCornerOf(POS)));
            if(selected==null||selected.channel()!=0||!selected.first())throw new AssertionError("Hover doesn't select the first blue slot");
            if(ticks==160&&!be.receivers[0].item(true).is(Items.DIAMOND))throw new AssertionError("Assigned item not synchronized");
            if(ticks!=160&&!be.receivers[0].item(true).isEmpty())throw new AssertionError("Empty slot contains a frequency item");
            String name=ticks==100?"slots-empty-hover.png":ticks==160?"slots-assigned-hover.png":"slots-cleared-hover.png";
            Screenshot.grab(mc.gameDirectory,name,mc.getMainRenderTarget(),message->System.out.println("SLOT_SCREENSHOT: "+message.getString()));
        }
        if(ticks==110||ticks==170) {
            boolean assign=ticks==110;
            mc.getSingleplayerServer().execute(()->{
                var server=mc.getSingleplayerServer();var level=server.overworld();var player=server.getPlayerList().getPlayers().getFirst();
                var p=VectorPropellerBlock.slotPosition(Direction.NORTH,0,true);
                var hit=new BlockHitResult(new Vec3(POS.getX(),POS.getY()+p.y,POS.getZ()+p.z),Direction.WEST,POS,false);
                var item=assign?new ItemStack(Items.DIAMOND):ItemStack.EMPTY;
                player.setItemInHand(InteractionHand.MAIN_HAND,item);
                if(assign)level.getBlockState(POS).useItemOn(item,level,player,InteractionHand.MAIN_HAND,hit);
                else level.getBlockState(POS).useWithoutItem(level,player,hit);
                var be=(VectorPropellerEntity)level.getBlockEntity(POS);
                if(assign?!be.receivers[0].item(true).is(Items.DIAMOND):!be.receivers[0].item(true).isEmpty())throw new AssertionError("Slot interaction failed");
                if(assign&&item.getCount()!=1)throw new AssertionError("Frequency assignment consumed the item");
            });
        }
        if(ticks==225)mc.getSingleplayerServer().execute(()->{
            var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            var level=player.level();var be=(VectorPropellerEntity)level.getBlockEntity(POS);
            var controller=com.simibubi.create.AllItems.LINKED_CONTROLLER.asStack();
            player.setItemInHand(InteractionHand.MAIN_HAND,controller);
            for(int channel=0;channel<4;channel++) {
                be.receivers[channel].frequency(true,new ItemStack(Items.DIAMOND,channel+1));
                be.receivers[channel].frequency(false,new ItemStack(Items.EMERALD));
                for(boolean first:new boolean[]{true,false}) {
                    var point=VectorPropellerBlock.slotPosition(Direction.NORTH,channel,first);
                    var normal=VectorPropellerBlock.channelNormal(Direction.NORTH,channel);
                    var face=Direction.getNearest((float)normal.x,(float)normal.y,(float)normal.z);
                    var hit=new BlockHitResult(new Vec3(point.x,100+point.y,point.z),face,POS,false);
                    var click=new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,POS,hit);
                    dev.vectorcontrols.ControllerPairing.click(click);
                    if(!click.isCanceled())throw new AssertionError("Controller slot click not intercepted");
                    dev.vectorcontrols.ControllerPairing.bind(player,channel);
                    var items=com.simibubi.create.content.redstone.link.controller.LinkedControllerItem.getFrequencyItems(controller);
                    if(!items.getStackInSlot(channel*2).is(Items.DIAMOND)||!items.getStackInSlot(channel*2+1).is(Items.EMERALD))throw new AssertionError("Wrong paired frequencies");
                    if(!be.receivers[channel].item(first).is(first?Items.DIAMOND:Items.EMERALD))throw new AssertionError("Pairing changed propeller frequencies");
                }
            }
            // Leave a real server selection pending for the client-to-server packet check.
            var p=VectorPropellerBlock.slotPosition(Direction.NORTH,0,true);
            var hit=new BlockHitResult(new Vec3(p.x,100+p.y,p.z),Direction.WEST,POS,false);
            dev.vectorcontrols.ControllerPairing.click(new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,POS,hit));
        });
        if(ticks==230){
            dev.vectorcontrols.client.ControllerPairingClient.begin(POS);
            if(com.simibubi.create.content.redstone.link.controller.LinkedControllerClientHandler.MODE!=com.simibubi.create.content.redstone.link.controller.LinkedControllerClientHandler.Mode.BIND)throw new AssertionError("Native binding mode not entered");
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new dev.vectorcontrols.ControllerPairing.Bind(5));
        }
        if(ticks==238){
            var items=com.simibubi.create.content.redstone.link.controller.LinkedControllerItem.getFrequencyItems(mc.player.getMainHandItem());
            if(!items.getStackInSlot(10).is(Items.DIAMOND)||!items.getStackInSlot(11).is(Items.EMERALD))throw new AssertionError("Controller packet result not synchronized");
            System.out.println("CONTROLLER_PAIRING_TESTS_PASSED: all four channels, both slots, native bind mode, packet and inventory synchronization");
        }
        if(ticks==245)mc.getSingleplayerServer().execute(()->{
            var level=mc.getSingleplayerServer().overworld();var be=(VectorPropellerEntity)level.getBlockEntity(POS);
            if(be.steeringMode.get()!=dev.vectorcontrols.SteeringModeSlot.Mode.NORMAL)throw new AssertionError("Default mode changed");
            be.steeringMode.setValue(1);
            var saved=be.saveWithFullMetadata(level.registryAccess());
            be.steeringMode.setValue(0);be.loadWithComponents(saved,level.registryAccess());
            if(be.steeringMode.get()!=dev.vectorcontrols.SteeringModeSlot.Mode.INVERTED)throw new AssertionError("Mode did not persist");
            be.sendData();
            var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            player.connection.teleport(.5,100.5-player.getEyeHeight(),-1.5,0,0);
        });
        if(ticks==300){
            var be=(VectorPropellerEntity)mc.level.getBlockEntity(POS);
            if(be.steeringMode.get()!=dev.vectorcontrols.SteeringModeSlot.Mode.INVERTED)throw new AssertionError("Mode not synchronized");
            if(!(mc.hitResult instanceof BlockHitResult hit)||hit.getDirection()!=Direction.NORTH||!hit.getBlockPos().equals(POS))throw new AssertionError("Front hub not targeted");
            var transform=new dev.vectorcontrols.SteeringModeSlot();
            if(!transform.fromSide(Direction.NORTH).testHit(mc.level,POS,be.getBlockState(),hit.getLocation().subtract(Vec3.atLowerCornerOf(POS))))throw new AssertionError("Hub setting not hittable: "+hit.getLocation()+" offset "+transform.getLocalOffset(mc.level,POS,be.getBlockState()));
            if(transform.fromSide(Direction.SOUTH).testHit(mc.level,POS,be.getBlockState(),new Vec3(.5,.5,1)))throw new AssertionError("Setting must not appear on shaft end");
            Screenshot.grab(mc.gameDirectory,"steering-mode-hover.png",mc.getMainRenderTarget(),message->{});
            mc.setScreen(new com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsScreen(POS,be.steeringMode.createBoard(mc.player,hit),be.steeringMode.getValueSettings(),be.steeringMode::newSettingHovered,be.steeringMode.netId()));
            System.out.println("STEERING_MODE_TESTS_PASSED: default, save/reload, sync, front hit, rear exclusion and native selector");
        }
        if(ticks==310)Screenshot.grab(mc.gameDirectory,"steering-mode-selector.png",mc.getMainRenderTarget(),message->{});
        if(ticks==320){System.out.println("SLOT_CLIENT_TESTS_PASSED: empty, hovered, assigned, cleared, and synchronized");mc.stop();}
    }
}




