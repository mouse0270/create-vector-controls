package dev.vectorcontrols.client;

import com.simibubi.create.content.redstone.link.controller.LinkedControllerClientHandler;
import com.simibubi.create.foundation.utility.ControlsUtil;
import dev.vectorcontrols.ControllerPairing;
import dev.vectorcontrols.VectorPropellers;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid=VectorPropellers.ID,value=Dist.CLIENT)
public final class ControllerPairingClient {
    private static boolean pending;
    public static void begin(BlockPos pos) {
        LinkedControllerClientHandler.toggleBindMode(pos);
        pending=LinkedControllerClientHandler.MODE==LinkedControllerClientHandler.Mode.BIND;
    }
    @SubscribeEvent(priority=EventPriority.HIGHEST) public static void tick(ClientTickEvent.Pre event) {
        if(!pending)return;
        var mc=Minecraft.getInstance();
        if(mc.player==null||mc.screen!=null||LinkedControllerClientHandler.MODE!=LinkedControllerClientHandler.Mode.BIND){pending=false;return;}
        if(com.mojang.blaze3d.platform.InputConstants.isKeyDown(mc.getWindow().getWindow(),256)){pending=false;return;}
        var controls=ControlsUtil.getControls();
        for(int button=0;button<controls.size();button++) {
            if(!ControlsUtil.isActuallyPressed(controls.get(button))||LinkedControllerClientHandler.currentlyPressed.contains(button))continue;
            PacketDistributor.sendToServer(new ControllerPairing.Bind(button));
            mc.player.displayClientMessage(Component.translatable("create.linked_controller.key_bound",controls.get(button).getTranslatedKeyMessage().getString()),true);
            pending=false;
            // Create's normal BIND tick consumes the key and returns to IDLE.
            return;
        }
    }
}
