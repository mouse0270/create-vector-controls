package dev.vectorcontrols.tests;
import dev.vectorcontrols.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
@EventBusSubscriber(modid="vectorcontrols_tests",value=Dist.CLIENT)
public class WaterClientSmoke {
    private static int ticks;
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        if(!Boolean.getBoolean("vectorcontrols.waterClientSmoke"))return;
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null||mc.getSingleplayerServer()==null)return;
        ticks++;
        if(ticks==10)mc.getSingleplayerServer().execute(()->{
            var level=mc.getSingleplayerServer().overworld();var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            for(BlockPos pos:BlockPos.betweenClosed(-3,98,-3,18,104,5))level.removeBlock(pos,false);
            var states=java.util.List.of(VectorPropellers.UNDERWATER_BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,Direction.NORTH),VectorPropellers.UNDERWATER_BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,Direction.UP),VectorPropellers.UNDERWATER_BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,Direction.DOWN));for(int index=0;index<states.size();index++){
                var pos=new BlockPos(index*4,100,0);var state=states.get(index);level.setBlockAndUpdate(pos,state);
                var be=(VectorPropellerEntity)level.getBlockEntity(pos);be.initialize();
                player.teleportTo(pos.getX()+.5,100,pos.getZ()-1);
                var controller=com.simibubi.create.AllItems.LINKED_CONTROLLER.asStack();player.setItemInHand(InteractionHand.MAIN_HAND,controller);
                for(int channel=0;channel<4;channel++){
                    be.receivers[channel].frequency(true,new ItemStack(Items.DIAMOND));be.receivers[channel].frequency(false,new ItemStack(Items.EMERALD));
                    for(boolean first:new boolean[]{true,false}){
                        var point=VectorPropellerBlock.slotPosition(be.getBlockDirection(),channel,first);var normal=VectorPropellerBlock.channelNormal(be.getBlockDirection(),channel);
                        var face=Direction.getNearest((float)normal.x,(float)normal.y,(float)normal.z);
                        var hit=new BlockHitResult(Vec3.atLowerCornerOf(pos).add(point.x,point.y,point.z),face,pos,false);
                        var event=new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,pos,hit);
                        ControllerPairing.click(event);if(!event.isCanceled())throw new AssertionError("Variant pairing click failed");ControllerPairing.bind(player,channel);
                        var items=com.simibubi.create.content.redstone.link.controller.LinkedControllerItem.getFrequencyItems(controller);
                        if(!items.getStackInSlot(channel*2).is(Items.DIAMOND)||!items.getStackInSlot(channel*2+1).is(Items.EMERALD))throw new AssertionError("Variant frequency pairing failed");
                    }
                    be.receivers[channel].frequency(true,ItemStack.EMPTY);be.receivers[channel].frequency(false,ItemStack.EMPTY);
                }
                be.steeringMode.setValue(1);
                var f=be.getBlockDirection();var motorPos=pos.relative(f.getOpposite());
                level.setBlockAndUpdate(motorPos,com.simibubi.create.AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(VectorPropellerBlock.FACING,f));
                var motor=(com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity)level.getBlockEntity(motorPos);motor.initialize();motor.generatedSpeed.setValue(16);
            }
            level.setBlockAndUpdate(new BlockPos(12,100,0),dev.eriksonn.aeronautics.index.AeroBlocks.SMART_PROPELLER.getDefaultState());
            player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);player.getAbilities().flying=true;player.onUpdateAbilities();
            player.connection.teleport(6,103,-8,0,15);level.setDayTime(6000);
            System.out.println("WATER_PAIRING_TESTS_PASSED: Underwater north, up, down; four channels and both slots");
        });
        if(ticks==160){
            for(int i=0;i<3;i++)if(((VectorPropellerEntity)mc.level.getBlockEntity(new BlockPos(i*4,100,0))).steeringMode.getValue()!=1)throw new AssertionError("Variant mode not synced");
            Screenshot.grab(mc.gameDirectory,"water-overview.png",mc.getMainRenderTarget(),m->{});
        }
        if(ticks==175)mc.getSingleplayerServer().execute(()->mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().connection.teleport(5.8,102.2,-2.8,32,20));
        if(ticks==210)Screenshot.grab(mc.gameDirectory,"water-closeup.png",mc.getMainRenderTarget(),m->{});
        if(ticks==215)net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket(new BlockPos(4,100,0),0,0,null,null,Direction.UP,false,0));
        if(ticks==235){if(((VectorPropellerEntity)mc.level.getBlockEntity(new BlockPos(4,100,0))).steeringMode.getValue()!=0)throw new AssertionError("Marine inversion packet failed");}
        if(ticks==240)mc.getSingleplayerServer().execute(()->{
            var level=mc.getSingleplayerServer().overworld();var pos=new BlockPos(4,100,0);
            for(BlockPos p:BlockPos.betweenClosed(2,98,-2,6,103,2))if(level.isEmptyBlock(p))level.setBlock(p,net.minecraft.world.level.block.Blocks.WATER.defaultBlockState(),2);
            level.setBlock(pos,level.getBlockState(pos).setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.WATERLOGGED,true),2);
        });
        if(ticks==280){var be=(VectorPropellerEntity)mc.level.getBlockEntity(new BlockPos(4,100,0));if(be.immersion()!=1||be.getThrust()==0)throw new AssertionError("Client water state failed");Screenshot.grab(mc.gameDirectory,"water-submerged.png",mc.getMainRenderTarget(),m->{});}
        if(ticks==300){System.out.println("WATER_CLIENT_TESTS_PASSED");mc.stop();}
    }
}


