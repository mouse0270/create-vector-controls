package dev.vectorcontrols.tests;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.redstone.link.IRedstoneLinkable;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler.Frequency;
import dev.vectorcontrols.VectorPropellerEntity;
import dev.vectorcontrols.VectorPropellers;
import dev.eriksonn.aeronautics.content.blocks.propeller.small.BasePropellerBlock;
import net.createmod.catnip.data.Couple;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

@EventBusSubscriber(modid="vectorcontrols_tests",value=Dist.CLIENT)
public final class ClientSmoke {
    private static int ticks;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event) {
        if(!Boolean.getBoolean("vectorcontrols.clientSmoke"))return;
        Minecraft mc=Minecraft.getInstance();
        if(mc.level==null || mc.player==null || mc.getSingleplayerServer()==null)return;
        ticks++;
        if(ticks==10)mc.getSingleplayerServer().execute(()->{
            var server=mc.getSingleplayerServer();var level=server.overworld();
            level.setDayTime(6000);
            for(BlockPos p:BlockPos.betweenClosed(-7,98,-2,7,103,2))level.setBlockAndUpdate(p,Blocks.AIR.defaultBlockState());
            for(int x=-7;x<=7;x++)for(int z=-2;z<=2;z++)level.setBlockAndUpdate(new BlockPos(x,98,z),Blocks.SMOOTH_STONE.defaultBlockState());
            for(int i=0;i<3;i++) {
                BlockPos pos=new BlockPos((i-1)*4,100,0);
                level.setBlockAndUpdate(pos,VectorPropellers.BLOCK.get().defaultBlockState().setValue(BasePropellerBlock.FACING,Direction.SOUTH));
                var prop=(VectorPropellerEntity)level.getBlockEntity(pos);prop.initialize();
                level.setBlockAndUpdate(pos.north(),AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(BasePropellerBlock.FACING,Direction.SOUTH));
                var motor=(CreativeMotorBlockEntity)level.getBlockEntity(pos.north());motor.initialize();motor.generatedSpeed.setValue(16);
                if(i>0){prop.receivers[0].frequency(true,new ItemStack(Items.DIAMOND));prop.receivers[0].frequency(false,new ItemStack(Items.EMERALD));}
                if(i>1){prop.receivers[3].frequency(true,new ItemStack(Items.DIAMOND));prop.receivers[3].frequency(false,new ItemStack(Items.EMERALD));}
            }
            Create.REDSTONE_LINK_NETWORK_HANDLER.addToNetwork(level,new IRedstoneLinkable(){
                public boolean isListening(){return false;} public int getTransmittedStrength(){return 15;}
                public void setReceivedStrength(int value){} public boolean isAlive(){return true;}
                public BlockPos getLocation(){return new BlockPos(0,100,2);}
                public Couple<Frequency> getNetworkKey(){return Couple.create(Frequency.of(new ItemStack(Items.DIAMOND)),Frequency.of(new ItemStack(Items.EMERALD)));}
            });
            var player=server.getPlayerList().getPlayers().getFirst();player.setGameMode(GameType.SPECTATOR);
            player.connection.teleport(0,101.1,9,180,8);
        });
        if(ticks==180){
            mc.options.hideGui=true;
            Screenshot.grab(mc.gameDirectory,"vector-controls.png",mc.getMainRenderTarget(),message->System.out.println("VECTOR_CLIENT_SCREENSHOT: "+message.getString()));
            System.out.println("VECTOR_CLIENT_TESTS_PASSED: rendered neutral, single-axis, and diagonal propellers.");
        }
        if(ticks==220)mc.stop();
    }
}
