package dev.vectorcontrols.tests;

import dev.vectorcontrols.*;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Runs alongside the disposable photography harness only when explicitly enabled. */
@EventBusSubscriber(modid="vectorcontrols_tests",value=Dist.CLIENT)
public final class MarineGroupClientSmoke {
    private static int ticks;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("vectorcontrols.groupClientSmoke"))return;
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null||mc.getSingleplayerServer()==null)return;
        ticks++;
        if(ticks==25)mc.getSingleplayerServer().execute(()->{
            var level=mc.getSingleplayerServer().overworld();var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);player.connection.teleport(21,151,-1,0,0);
            var controller=com.simibubi.create.AllItems.LINKED_CONTROLLER.asStack();player.setItemInHand(InteractionHand.MAIN_HAND,controller);
            for(var pos:MarineAssembly.square(new BlockPos(20,150,0),Direction.NORTH)){
                var be=MarineAssembly.member(level,pos);if(be==null||be.assembly==null)throw new AssertionError("Server group absent");
                var center=be.rotorCenter();center.add((pos.getX()+.5-center.x)*.15,(pos.getY()+.5-center.y)*.15,0);
                var ray=level.clip(new net.minecraft.world.level.ClipContext(new Vec3(center.x,center.y,center.z-3),new Vec3(center.x,center.y,center.z+2),net.minecraft.world.level.ClipContext.Block.OUTLINE,net.minecraft.world.level.ClipContext.Fluid.NONE,player));
                player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
                var invertClick=new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,ray.getBlockPos(),ray);
                com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsInputHandler.onBlockActivated(invertClick);
                if(!invertClick.isCanceled())throw new AssertionError("Actual shared hub click did not activate Create controls");
                player.setItemInHand(InteractionHand.MAIN_HAND,controller);
                for(int channel=0;channel<4;channel++){
                    var normal=VectorPropellerBlock.channelNormal(Direction.NORTH,channel);var face=Direction.getNearest((float)normal.x,(float)normal.y,(float)normal.z);
                    if(!MarineAssembly.outerFace(be,face))continue;
                    be.steeringReceivers()[channel].frequency(true,new ItemStack(Items.DIAMOND));be.steeringReceivers()[channel].frequency(false,new ItemStack(Items.EMERALD));
                    for(boolean first:new boolean[]{true,false}){
                        var point=VectorPropellerBlock.slotPosition(be,channel,first);
                        var world=new org.joml.Vector3d(point).add(pos.getX(),pos.getY(),pos.getZ());var inside=new org.joml.Vector3d(world).fma(-.01,normal);var hitPos=BlockPos.containing(inside.x,inside.y,inside.z);
                        var hit=new BlockHitResult(Vec3.atLowerCornerOf(pos).add(point.x,point.y,point.z),face,hitPos,false);
                        var gold=new ItemStack(Items.GOLD_INGOT);player.setItemInHand(InteractionHand.MAIN_HAND,gold);
                        level.getBlockState(hitPos).useItemOn(gold,level,player,InteractionHand.MAIN_HAND,hit);
                        if(!be.steeringReceivers()[channel].item(first).is(Items.GOLD_INGOT))throw new AssertionError("Centered item assignment failed");
                        var empty=ItemStack.EMPTY;player.setItemInHand(InteractionHand.MAIN_HAND,empty);
                        level.getBlockState(hitPos).useWithoutItem(level,player,hit);
                        if(!be.steeringReceivers()[channel].item(first).isEmpty())throw new AssertionError("Centered item clearing failed");
                        be.steeringReceivers()[channel].frequency(first,new ItemStack(first?Items.DIAMOND:Items.EMERALD));
                        player.setItemInHand(InteractionHand.MAIN_HAND,controller);
                        var click=new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(player,InteractionHand.MAIN_HAND,hitPos,hit);
                        ControllerPairing.click(click);if(!click.isCanceled())throw new AssertionError("Group pairing click failed");ControllerPairing.bind(player,channel);
                        var items=com.simibubi.create.content.redstone.link.controller.LinkedControllerItem.getFrequencyItems(controller);
                        if(!items.getStackInSlot(channel*2).is(Items.DIAMOND)||!items.getStackInSlot(channel*2+1).is(Items.EMERALD))throw new AssertionError("Group pairing data failed");
                    }
                    be.steeringReceivers()[channel].frequency(true,ItemStack.EMPTY);be.steeringReceivers()[channel].frequency(false,ItemStack.EMPTY);
                }
                be.steeringMode.setValue(1);
            }
            player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
            System.out.println("MARINE_GROUP_PAIRING_PASSED: all four members, all outer slots");
        });
        if(ticks==35){
            for(var pos:MarineAssembly.square(new BlockPos(20,150,0),Direction.NORTH)){
                var be=MarineAssembly.member(mc.level,pos);if(be==null||be.assembly==null||be.steeringMode.getValue()!=1)throw new AssertionError("Group state or inversion not synchronized");
            }
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsPacket(new BlockPos(21,151,0),0,0,null,null,Direction.NORTH,false,0));
        }
        if(ticks==60){
            for(var pos:MarineAssembly.square(new BlockPos(20,150,0),Direction.NORTH))if(MarineAssembly.member(mc.level,pos).steeringMode.getValue()!=0)throw new AssertionError("Shared inversion packet failed");
            System.out.println("MARINE_GROUP_CLIENT_PASSED: membership, actual hub click, shared inversion and packet update"); mc.getSingleplayerServer().execute(()->mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().setGameMode(net.minecraft.world.level.GameType.SPECTATOR));
        }
    }
}




