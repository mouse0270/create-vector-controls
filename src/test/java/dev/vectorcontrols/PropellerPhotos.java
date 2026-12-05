package dev.vectorcontrols.tests;

import dev.vectorcontrols.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Optional, self-closing photography harness; never enabled in normal gameplay. */
@EventBusSubscriber(modid="vectorcontrols_tests",value=Dist.CLIENT)
public final class PropellerPhotos {
    private static int ticks;
    private static final String[] NAMES={"front","back","left","right","top","bottom","perspective","four-together","four-front","four-back","four-side"};
    private static final double[][] EYES={{.5,150.5,-2.9},{.5,150.5,3.9},{-2.9,150.5,.5},{3.9,150.5,.5},{.5,153.9,.5},{.5,147.1,.5},{2.8,152.4,-2.7},{24,153.4,-5},{21,151,-5.5},{21,151,6.5},{25,151,.5}};
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("vectorcontrols.photos"))return;
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null||mc.getSingleplayerServer()==null)return;ticks++;
        if(ticks==10){
            mc.options.cloudStatus().set(net.minecraft.client.CloudStatus.OFF);mc.options.hideGui=true;mc.options.fov().set(40);mc.options.bobView().set(false);
            mc.getSingleplayerServer().execute(()->{
                var level=mc.getSingleplayerServer().overworld();var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                player.setGameMode(GameType.SPECTATOR);level.setDayTime(6000);level.setWeatherParameters(6000,0,false,false);
                for(BlockPos pos:BlockPos.betweenClosed(-5,145,-5,26,156,6))level.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
                var state=VectorPropellers.UNDERWATER_BLOCK.get().defaultBlockState().setValue(VectorPropellerBlock.FACING,Direction.NORTH);
                if(Boolean.getBoolean("vectorcontrols.photoAndesite"))state=state.setValue(dev.vectorcontrols.UnderwaterPropellerBlock.ANDESITE_FINISH,true);
                level.setBlockAndUpdate(new BlockPos(0,150,0),state);
                for(int x=20;x<22;x++)for(int y=150;y<152;y++)level.setBlockAndUpdate(new BlockPos(x,y,0),state);
            });
        }
        if(ticks==25 && Boolean.getBoolean("vectorcontrols.photoTilt"))mc.getSingleplayerServer().execute(()->{
            var level=mc.getSingleplayerServer().overworld();var pos=Boolean.getBoolean("vectorcontrols.photoTiltSingle")?new BlockPos(0,150,0):new BlockPos(20,150,0);var be=MarineAssembly.member(level,pos);
            be.steeringReceivers()[2].frequency(true,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND));
            be.steeringReceivers()[2].frequency(false,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD));
            com.simibubi.create.Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,new MarineGroupSmoke.Transmitter(pos));
        });
        if(ticks==30 && Boolean.getBoolean("vectorcontrols.photoAndesite")) {
            var pos=new BlockPos(0,150,0);var state=mc.level.getBlockState(pos);
            var be=(VectorPropellerEntity)mc.level.getBlockEntity(pos);
            System.out.println("FINISH_CLIENT_STATE: world="+state+" entity="+be.getBlockState());
            var model=mc.getBlockRenderer().getBlockModel(state);
            var sprites=new java.util.HashSet<String>();
            for(Direction side:Direction.values())for(var quad:model.getQuads(state,side,net.minecraft.util.RandomSource.create(0)))sprites.add(quad.getSprite().contents().name().toString());
            for(var quad:model.getQuads(state,null,net.minecraft.util.RandomSource.create(0)))sprites.add(quad.getSprite().contents().name().toString());
            System.out.println("FINISH_CLIENT_SPRITES: "+sprites);
            if(!state.getValue(UnderwaterPropellerBlock.ANDESITE_FINISH)||sprites.contains("create:block/brass_block"))throw new AssertionError("Andesite housing model mismatch");
            var item=new net.minecraft.world.item.ItemStack(VectorPropellers.UNDERWATER_ITEM.get());
            var brassModel=mc.getItemRenderer().getModel(item,mc.level,mc.player,0);
            item.set(net.minecraft.core.component.DataComponents.BLOCK_STATE,net.minecraft.world.item.component.BlockItemStateProperties.EMPTY.with(UnderwaterPropellerBlock.ANDESITE_FINISH,true));
            var greyModel=mc.getItemRenderer().getModel(item,mc.level,mc.player,0);
            if(brassModel==greyModel||!greyModel.getParticleIcon().contents().name().toString().equals("create:block/andesite_block"))throw new AssertionError("Andesite item override missing");
            System.out.println("FINISH_CLIENT_MODELS_PASSED");
        }
        if(Boolean.getBoolean("vectorcontrols.photoAndesite")&&(ticks==100||ticks==140)) {
            boolean andesite=ticks==140;
            mc.getSingleplayerServer().execute(()->{
                var level=mc.getSingleplayerServer().overworld();var player=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();
                boolean mayBuild=player.getAbilities().mayBuild;player.getAbilities().mayBuild=true;
                for(var pos:java.util.List.of(new BlockPos(0,150,0),new BlockPos(21,151,0))){
                    var item=andesite?com.simibubi.create.AllItems.ANDESITE_ALLOY.asStack():com.simibubi.create.AllItems.BRASS_INGOT.asStack();
                    player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,item);
                    level.getBlockState(pos).useItemOn(item,level,player,net.minecraft.world.InteractionHand.MAIN_HAND,
                        new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(pos),Direction.SOUTH,pos,false));
                }
                player.getAbilities().mayBuild=mayBuild;
            });
        }
        if(Boolean.getBoolean("vectorcontrols.photoAndesite")&&(ticks==120||ticks==160)) {
            boolean expected=ticks==160;
            for(var pos:java.util.List.of(new BlockPos(0,150,0),new BlockPos(20,150,0),new BlockPos(21,150,0),new BlockPos(20,151,0),new BlockPos(21,151,0)))
                if(mc.level.getBlockState(pos).getValue(UnderwaterPropellerBlock.ANDESITE_FINISH)!=expected)throw new AssertionError("Live finish not synchronized "+pos);
            System.out.println("FINISH_LIVE_SYNC_PASSED andesite="+expected);
        }
        int frame=(ticks-40)/45;
        if(ticks>=40&&frame<NAMES.length){
            if((ticks-40)%45==0){
                double[] eye=EYES[frame];double tx=frame<7?.5:21,ty=frame<7?150.5:151,tz=.5;
                double dx=tx-eye[0],dy=ty-eye[1],dz=tz-eye[2];
                float yaw=(float)Math.toDegrees(Math.atan2(-dx,dz));float pitch=(float)Math.toDegrees(Math.atan2(-dy,Math.sqrt(dx*dx+dz*dz)));
                mc.getSingleplayerServer().execute(()->{var p=mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst();p.connection.teleport(eye[0],eye[1]-p.getEyeHeight(),eye[2],yaw,pitch);});
            }
            if((ticks-40)%45==30){Screenshot.grab(mc.gameDirectory,System.getProperty("vectorcontrols.photoPrefix","concept-b-")+NAMES[frame]+".png",mc.getMainRenderTarget(),m->{});System.out.println("PHOTO_CAPTURED: "+NAMES[frame]);}
        }
        if(ticks==560){System.out.println("PROPELLER_PHOTOS_COMPLETE");mc.stop();}
    }
}




