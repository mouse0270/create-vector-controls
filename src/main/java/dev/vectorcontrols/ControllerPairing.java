package dev.vectorcontrols;

import com.simibubi.create.AllItems;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.redstone.link.controller.LinkedControllerItem;
import com.simibubi.create.foundation.item.ItemHelper;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import java.util.WeakHashMap;

@EventBusSubscriber(modid=VectorPropellers.ID)
public final class ControllerPairing {
    private record Selection(BlockPos pos,int channel,InteractionHand hand,net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension,long expires) {}
    private static final WeakHashMap<ServerPlayer,Selection> pending=new WeakHashMap<>();
    @SubscribeEvent public static void click(PlayerInteractEvent.RightClickBlock event) {
        var player=event.getEntity();var level=event.getLevel();
        if(player.isShiftKeyDown()||!player.mayBuild()||player.isSpectator()||!AllItems.LINKED_CONTROLLER.isIn(event.getItemStack()))return;
        if(!(level.getBlockEntity(event.getPos()) instanceof dev.vectorcontrols.SteeringHost be))return;
        var hit=event.getHitVec();
        var slot=VectorPropellerBlock.slotAt(be,hit.getDirection(),hit.getLocation().subtract(Vec3.atLowerCornerOf(event.getPos())));
        if(slot==null)return;
        if(level.isClientSide)CatnipServices.PLATFORM.executeOnClientOnly(()->()->dev.vectorcontrols.client.ControllerPairingClient.begin(event.getPos()));
        else if(player instanceof ServerPlayer serverPlayer)pending.put(serverPlayer,new Selection(event.getPos().immutable(),slot.channel(),event.getHand(),level.dimension(),level.getGameTime()+1200));
        player.getCooldowns().addCooldown(event.getItemStack().getItem(),2);
        event.setCancellationResult(InteractionResult.SUCCESS);event.setCanceled(true);
    }
    public static void bind(ServerPlayer player,int button) {
        Selection selected=pending.remove(player);
        if(selected==null||!player.level().dimension().equals(selected.dimension())||button<0||button>=6||player.isSpectator()||!player.mayBuild()||player.level().getGameTime()>selected.expires())return;
        var stack=player.getItemInHand(selected.hand());
        if(!AllItems.LINKED_CONTROLLER.isIn(stack)||!player.level().isLoaded(selected.pos()))return;
        if(!(player.level().getBlockEntity(selected.pos()) instanceof dev.vectorcontrols.SteeringHost be))return;
        var target=dev.ryanhcode.sable.Sable.HELPER.projectOutOfSubLevel(player.level(),new org.joml.Vector3d(selected.pos().getX()+.5,selected.pos().getY()+.5,selected.pos().getZ()+.5));
        if(player.position().distanceToSqr(target.x,target.y,target.z)>64)return;
        var items=LinkedControllerItem.getFrequencyItems(stack);
        items.setStackInSlot(button*2,be.steeringReceivers()[selected.channel()].item(true).copy());
        items.setStackInSlot(button*2+1,be.steeringReceivers()[selected.channel()].item(false).copy());
        stack.set(AllDataComponents.LINKED_CONTROLLER_ITEMS,ItemHelper.containerContentsFromHandler(items));
        player.getInventory().setChanged();
    }
    public record Bind(int button) implements CustomPacketPayload {
        public static final Type<Bind> TYPE=new Type<>(ResourceLocation.fromNamespaceAndPath(VectorPropellers.ID,"controller_bind"));
        public static final StreamCodec<FriendlyByteBuf,Bind> CODEC=StreamCodec.of((buf,p)->buf.writeVarInt(p.button()),buf->new Bind(buf.readVarInt()));
        @Override public Type<Bind> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Bind.TYPE,Bind.CODEC,(packet,context)->context.enqueueWork(()->{
            if(context.player() instanceof ServerPlayer player)bind(player,packet.button());
        }));
    }
}



