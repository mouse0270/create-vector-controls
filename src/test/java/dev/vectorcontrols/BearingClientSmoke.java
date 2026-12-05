package dev.vectorcontrols.tests;
import dev.vectorcontrols.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
@EventBusSubscriber(modid="vectorcontrols_tests",value=Dist.CLIENT)
public final class BearingClientSmoke {
    private static int ticks;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("vectorcontrols.bearingClientSmoke"))return;
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null||mc.getSingleplayerServer()==null)return;ticks++;
        if(ticks==10)mc.getSingleplayerServer().execute(()->{
            var level=mc.getSingleplayerServer().overworld();var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            for(BlockPos p:BlockPos.betweenClosed(-4,97,-4,12,105,8))level.removeBlock(p,false);
            for(int index=0;index<2;index++){
                var pos=new BlockPos(index*6,100,0);var block=index==0?VectorPropellers.BEARING_BLOCK.get():VectorPropellers.GYRO_BEARING_BLOCK.get();
                level.setBlockAndUpdate(pos,block.defaultBlockState().setValue(VectorBearingBlock.FACING,Direction.UP));
                var be=(VectorBearingEntity)level.getBlockEntity(pos);be.initialize();
                player.teleportTo(pos.getX()+.5,100,pos.getZ()-1);var controller=com.simibubi.create.AllItems.LINKED_CONTROLLER.asStack();player.setItemInHand(InteractionHand.MAIN_HAND,controller);
                for(int channel=0;channel<4;channel++){
                    be.receivers[channel].frequency(true,new ItemStack(Items.DIAMOND));be.receivers[channel].frequency(false,new ItemStack(Items.EMERALD));
                    for(boolean first:new boolean[]{true,false}){
                        var p=VectorPropellerBlock.slotPosition(Direction.UP,channel,first);var n=VectorPropellerBlock.channelNormal(Direction.UP,channel);
                        var hit=new BlockHitResult(Vec3.atLowerCornerOf(pos).add(p.x,p.y,p.z),Direction.getNearest((float)n.x,(float)n.y,(float)n.z),pos,false);
                        var click=new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,pos,hit);ControllerPairing.click(click);
                        if(!click.isCanceled())throw new AssertionError("Bearing slot pairing not intercepted");ControllerPairing.bind(player,channel);
                        var items=com.simibubi.create.content.redstone.link.controller.LinkedControllerItem.getFrequencyItems(controller);
                        if(!items.getStackInSlot(channel*2).is(Items.DIAMOND)||!items.getStackInSlot(channel*2+1).is(Items.EMERALD))throw new AssertionError("Bearing pairing failed");
                    }
                    if(channel!=0){be.receivers[channel].frequency(true,ItemStack.EMPTY);be.receivers[channel].frequency(false,ItemStack.EMPTY);}
                }
                var thrust=be.getThrustDirectionOption();var mode=be.steeringMode;mode.setValue(1);thrust.setValue(1);
                for(int x=-1;x<=1;x++)level.setBlockAndUpdate(pos.above().offset(x,0,0),com.simibubi.create.AllBlocks.SAIL_FRAME.getDefaultState().setValue(VectorBearingBlock.FACING,Direction.UP));
                level.setBlockAndUpdate(pos.below(),com.simibubi.create.AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(VectorBearingBlock.FACING,Direction.UP));
                var motor=(com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity)level.getBlockEntity(pos.below());motor.initialize();motor.generatedSpeed.setValue(16);be.assemble();
                if(!be.isRunning())throw new AssertionError("Bearing client setup failed to assemble");
                com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,new Transmitter(pos.offset(1,0,0)));
            }
            player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);player.getAbilities().flying=true;player.onUpdateAbilities();player.connection.teleport(3,103,-6,0,20);level.setDayTime(6000);
            System.out.println("BEARING_PAIRING_TESTS_PASSED: both bearings, four channels, both slots");
        });
        if(ticks==160){
            for(int i=0;i<2;i++){
                var be=(VectorBearingEntity)mc.level.getBlockEntity(new BlockPos(i*6,100,0));
                if(be.steeringMode.value!=1||be.getThrustDirectionOption().value!=1)throw new AssertionError("Bearing settings did not sync");
                if(Math.abs(Math.toDegrees(be.thrustDirection.angle(be.normal()))-30)>1)throw new AssertionError("Client bearing tilt not synced");
                if(be.getMovedContraption()==null)throw new AssertionError("Client blade assembly missing");
                var a=be.getMovedContraption().tiltQuat;var b=be.renderTilt(1);if(Math.abs(a.x*b.x+a.y*b.y+a.z*b.z+a.w*b.w)<.9999)throw new AssertionError("Client blade tilt differs from bearing tilt");
            }
            Screenshot.grab(mc.gameDirectory,"bearings-overview.png",mc.getMainRenderTarget(),m->{});
        }
        if(ticks==175)mc.getSingleplayerServer().execute(()->mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().connection.teleport(7.7,101.8,-2.3,36,18));
        if(ticks==205)Screenshot.grab(mc.gameDirectory,"gyro-bearing-closeup.png",mc.getMainRenderTarget(),m->{});
        if(ticks==210)net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket(new BlockPos(6,100,0),0,0,null,null,Direction.UP,false,1));
        if(ticks==230){var be=(VectorBearingEntity)mc.level.getBlockEntity(new BlockPos(6,100,0));if(be.steeringMode.value!=0||be.getThrustDirectionOption().value!=1)throw new AssertionError("Steering setting packet changed wrong option");System.out.println("BEARING_SETTINGS_PACKET_PASSED");}
        if(ticks==250){System.out.println("BEARING_CLIENT_TESTS_PASSED");mc.stop();}
    }
    private record Transmitter(BlockPos pos) implements com.simibubi.create.content.redstone.link.IRedstoneLinkable {
        public boolean isListening(){return false;}public int getTransmittedStrength(){return 15;}public void setReceivedStrength(int p){}public boolean isAlive(){return true;}public BlockPos getLocation(){return pos;}
        public net.createmod.catnip.data.Couple<com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency> getNetworkKey(){return net.createmod.catnip.data.Couple.create(com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency.of(new ItemStack(Items.DIAMOND)),com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency.of(new ItemStack(Items.EMERALD)));}
    }
}


