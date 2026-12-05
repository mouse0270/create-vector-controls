package dev.vectorcontrols.tests;

import dev.vectorcontrols.*;
import com.simibubi.create.AllItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@EventBusSubscriber(modid="vectorcontrols_tests")
public final class MarineFinishSmoke {
    private static int checks;
    private static void check(boolean yes,String message){checks++;if(!yes)throw new AssertionError(message);}
    @SubscribeEvent public static void run(ServerStartedEvent event){
        if(!Boolean.getBoolean("vectorcontrols.finishSmoke"))return;
        var server=event.getServer();var level=server.overworld();
        var player=net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        try {
            int index=0;
            for(Direction facing:Direction.values()){
                var anchor=new BlockPos(index++*12,100,0);
                var state=VectorPropellers.UNDERWATER_BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,facing);
                level.setBlockAndUpdate(anchor,state);
                var be=MarineAssembly.member(level,anchor);be.initialize();
                check(!be.getBlockState().getValue(UnderwaterPropellerBlock.ANDESITE_FINISH),"Brass default");
                double stress=be.calculateStressApplied(),thrust=be.getConfigThrust(),flow=be.getConfigAirflow();
                be.receivers[0].frequency(true,new ItemStack(Items.DIAMOND));be.steeringMode.setValue(1);
                var alloy=AllItems.ANDESITE_ALLOY.asStack();player.setItemInHand(InteractionHand.MAIN_HAND,alloy);
                var hit=new BlockHitResult(Vec3.atCenterOf(anchor),facing.getOpposite(),anchor,false);
                be.getBlockState().useItemOn(alloy,level,player,InteractionHand.MAIN_HAND,hit);
                check(be==MarineAssembly.member(level,anchor),"Finish keeps block entity");
                check(be.getBlockState().getValue(UnderwaterPropellerBlock.ANDESITE_FINISH),"Alloy applies finish");
                check(alloy.getCount()==1,"Cosmetic application does not consume item");
                check(stress==be.calculateStressApplied()&&thrust==be.getConfigThrust()&&flow==be.getConfigAirflow(),"Mechanics unchanged");
                check(be.receivers[0].item(true).is(Items.DIAMOND)&&be.steeringMode.getValue()==1,"Settings retained");
                var drops=Block.getDrops(be.getBlockState(),level,anchor,be);
                check(drops.size()==1&&Boolean.TRUE.equals(drops.getFirst().getOrDefault(DataComponents.BLOCK_STATE,BlockItemStateProperties.EMPTY).get(UnderwaterPropellerBlock.ANDESITE_FINISH)),"Survival drop retains finish");
                var saved=net.minecraft.nbt.NbtUtils.writeBlockState(be.getBlockState());
                var loaded=net.minecraft.nbt.NbtUtils.readBlockState(level.holderLookup(net.minecraft.core.registries.Registries.BLOCK),saved);
                check(loaded.getValue(UnderwaterPropellerBlock.ANDESITE_FINISH),"Palette save/load retains finish");
                check(state.getBlock().getCloneItemStack(level,anchor,be.getBlockState()).get(DataComponents.BLOCK_STATE).get(UnderwaterPropellerBlock.ANDESITE_FINISH),"Pick block retains finish");
                check(drops.getFirst().get(DataComponents.BLOCK_STATE).apply(state).getValue(UnderwaterPropellerBlock.ANDESITE_FINISH),"Placement component restores finish");
                var square=MarineAssembly.square(anchor,facing);
                for(var pos:square)if(!pos.equals(anchor)){level.setBlockAndUpdate(pos,state);MarineAssembly.member(level,pos).initialize();}
                MarineAssembly.refresh(be);
                for(var pos:square){var member=MarineAssembly.member(level,pos);check(member.assembly!=null,"Mixed finishes form group");check(member.getBlockState().getValue(UnderwaterPropellerBlock.ANDESITE_FINISH),"Group uses anchor finish");}
                var group=be.assembly;
                for(var pos:square){
                    var member=MarineAssembly.member(level,pos);
                    var brass=AllItems.BRASS_INGOT.asStack();player.setItemInHand(InteractionHand.MAIN_HAND,brass);
                    member.getBlockState().useItemOn(brass,level,player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atCenterOf(pos),facing.getOpposite(),pos,false));
                    for(var p:square){var other=MarineAssembly.member(level,p);check(!other.getBlockState().getValue(UnderwaterPropellerBlock.ANDESITE_FINISH),"Any corner changes whole assembly");check(group.equals(other.assembly),"Finish keeps group");check(other.steeringMode.getValue()==1&&other.receivers[0].item(true).is(Items.DIAMOND),"Group settings preserved");}
                    MarineAssembly.finishChanged(member,true);
                }
                var slot=VectorPropellerBlock.slotPosition(be,1,true).add(anchor.getX(),anchor.getY(),anchor.getZ());
                var normal=VectorPropellerBlock.channelNormal(facing,1);var face=Direction.getNearest((float)normal.x,(float)normal.y,(float)normal.z);
                var local=new org.joml.Vector3d(slot).fma(-.01,normal);var slotPos=BlockPos.containing(local.x,local.y,local.z);var target=MarineAssembly.member(level,slotPos);
                var brass=AllItems.BRASS_INGOT.asStack();player.setItemInHand(InteractionHand.MAIN_HAND,brass);
                target.getBlockState().useItemOn(brass,level,player,InteractionHand.MAIN_HAND,new BlockHitResult(new Vec3(slot.x,slot.y,slot.z),face,slotPos,false));
                check(be.receivers[1].item(true).is(AllItems.BRASS_INGOT.get()),"Brass still assigns a frequency");
                check(be.getBlockState().getValue(UnderwaterPropellerBlock.ANDESITE_FINISH),"Frequency click does not recolor");
                level.setBlockAndUpdate(square.getLast(),Blocks.AIR.defaultBlockState());
                for(int t=0;t<12;t++){((net.minecraft.world.level.storage.ServerLevelData)level.getLevelData()).setGameTime(level.getGameTime()+1);be.tick();}
                for(var pos:square.subList(0,3)){var other=MarineAssembly.member(level,pos);check(other.assembly==null,"Broken group splits");check(other.getBlockState().getValue(UnderwaterPropellerBlock.ANDESITE_FINISH),"Split keeps finish");}
            }
            org.slf4j.LoggerFactory.getLogger(MarineFinishSmoke.class).info("VECTOR_FINISH_TESTS_PASSED checks={}",checks);
        }catch(Throwable t){org.slf4j.LoggerFactory.getLogger(MarineFinishSmoke.class).error("VECTOR_FINISH_TESTS_FAILED",t);}
        finally{server.halt(false);}
    }
}
