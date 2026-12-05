package dev.vectorcontrols.client;

import com.simibubi.create.CreateClient;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBox;
import dev.vectorcontrols.VectorPropellerBlock;
import dev.vectorcontrols.VectorPropellerEntity;
import dev.vectorcontrols.VectorPropellers;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.util.List;

@EventBusSubscriber(modid=VectorPropellers.ID,value=Dist.CLIENT)
public final class SlotHover {
    private record OutlineKey(BlockPos pos,int channel,boolean first) {}
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType()!=HitResult.Type.BLOCK)return;
        if(!(mc.level.getBlockEntity(hit.getBlockPos()) instanceof dev.vectorcontrols.SteeringHost be))return;
        var slot=VectorPropellerBlock.slotAt(be,hit.getDirection(),hit.getLocation().subtract(Vec3.atLowerCornerOf(hit.getBlockPos())));
        if(slot==null)return;
        var label=Component.translatable("tooltip.vectorcontrols.slot",VectorPropellerEntity.channelName(slot.channel()),
            Component.translatable(slot.first()?"create.logistics.firstFrequency":"create.logistics.secondFrequency"));
        var item=be.steeringReceivers()[slot.channel()].item(slot.first());
        ValueBox box=new ValueBox(label,new AABB(-.25,-.25,-.05,.25,.25,.05),hit.getBlockPos()).transform(new SlotTransform(slot.channel(),slot.first()));
        if(!item.isEmpty())box.wideOutline();
        Outliner.getInstance().showOutline(new OutlineKey(hit.getBlockPos(),slot.channel(),slot.first()),box).highlightFace(hit.getDirection());
        CreateClient.VALUE_SETTINGS_HANDLER.showHoverTip(List.of(label,
            Component.translatable(item.isEmpty()?"create.logistics.filter.click_to_set":"create.logistics.filter.click_to_replace"),
            Component.translatable("tooltip.vectorcontrols.clear_slot")));
    }
}


