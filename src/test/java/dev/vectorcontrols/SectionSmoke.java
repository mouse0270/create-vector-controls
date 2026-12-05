package dev.vectorcontrols.tests;

import dev.vectorcontrols.VectorPropellers;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.util.*;

@EventBusSubscriber(modid="vectorcontrols_tests",value=Dist.CLIENT)
public final class SectionSmoke {
    private static int ticks,frameBefore; private static boolean hover=true;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("vectorcontrols.sectionSmoke"))return;
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null||mc.getSingleplayerServer()==null)return;ticks++;
        if(ticks==10)mc.getSingleplayerServer().execute(()->mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst().setGameMode(net.minecraft.world.level.GameType.CREATIVE));
        if(ticks==30){
            var id=ResourceLocation.fromNamespaceAndPath("vectorcontrols","vector_propellers");
            var section=dev.simulated_team.simulated.index.SimResourceManagers.SIMULATED_SECTION.get(id);
            if(section==null||!section.title().text().getString().equals("Vector Propellers"))throw new AssertionError("Section resource/title missing");
            var sprite=mc.getGuiSprites().getSprite(section.sprite());if(!sprite.contents().name().equals(section.sprite()))throw new AssertionError("Missing banner sprite");
            if(BuiltInRegistries.CREATIVE_MODE_TAB.containsKey(ResourceLocation.fromNamespaceAndPath("vectorcontrols","main")))throw new AssertionError("Standalone tab still exists");
            var expected=List.of(VectorPropellers.ITEM.get(),VectorPropellers.WOODEN_ITEM.get(),VectorPropellers.SMART_ITEM.get(),VectorPropellers.UNDERWATER_ITEM.get(),VectorPropellers.BEARING_ITEM.get(),VectorPropellers.GYRO_BEARING_ITEM.get());
            var display=new ArrayList<ItemStack>();var search=new ArrayList<ItemStack>();dev.simulated_team.simulated.registrate.simulated_tab.SimulatedCreativeTab.processItems(display::add,search::add);
            for(var item:expected){
                if(!id.equals(dev.simulated_team.simulated.registrate.SimulatedRegistrate.sectionOf(item)))throw new AssertionError("Wrong item section");
                if(display.stream().filter(s->s.is(item)).count()!=1||search.stream().filter(s->s.is(item)).count()!=1)throw new AssertionError("Item absent or duplicated");
            }
            var tab=dev.simulated_team.simulated.service.SimTabService.INSTANCE.getCreativeTab();
            try{
                var field=net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class.getDeclaredField("selectedTab");field.setAccessible(true);field.set(null,tab);
                mc.options.hideGui=false;mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player,mc.level.enabledFeatures(),true){
                    @Override public void render(net.minecraft.client.gui.GuiGraphics g,int x,int y,float partial){
                        var access=(dev.simulated_team.simulated.mixin.accessor.CreativeModeInventoryScreenAccessor)this;
                        super.render(g,hover?access.getLeftPos()+150:0,hover?access.getTopPos()+44:0,partial);
                    }
                });
            }catch(ReflectiveOperationException e){throw new RuntimeException(e);}
            System.out.println("SECTION_TESTS_PASSED: section/title/banner, all six items once in display/search, standalone tab removed");
        }
        if(ticks==40&&mc.screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen screen){
            var id=ResourceLocation.fromNamespaceAndPath("vectorcontrols","vector_propellers");var row=dev.simulated_team.simulated.registrate.simulated_tab.SimulatedCreativeTab.SECTION_Y_VALUES.getInt(id);
            var menu=screen.getMenu();int maxRows=Math.max(1,(menu.items.size()+8)/9-5);menu.scrollTo(Math.max(0,row-1)/(float)maxRows);
        }
        if(ticks==55){if(!ticker().simulated$isPlaying())throw new AssertionError("Hover did not start animation");frameBefore=frame();}
        if(ticks==60){if(frame()==frameBefore)throw new AssertionError("Hovered banner frame did not advance");hover=false;}
        if(ticks==65){if(ticker().simulated$isPlaying())throw new AssertionError("Banner did not pause off hover");frameBefore=frame();}
        if(ticks==70){if(frame()!=frameBefore)throw new AssertionError("Unhovered banner advanced");System.out.println("BANNER_ANIMATION_TESTS_PASSED: hover advances frames, leaving pauses");}
        if(ticks==55)net.minecraft.client.Screenshot.grab(mc.gameDirectory,"animated-vector-section.png",mc.getMainRenderTarget(),m->{});
        if(ticks==75)mc.stop();
    }
    private static dev.simulated_team.simulated.mixin_interface.TickerExtension ticker(){
        var sprite=Minecraft.getInstance().getGuiSprites().getSprite(ResourceLocation.fromNamespaceAndPath("vectorcontrols","banner"));
        return (dev.simulated_team.simulated.mixin_interface.TickerExtension)((dev.simulated_team.simulated.mixin_interface.SpriteContentsExtension)sprite.contents()).simulated$getTicker();
    }
    private static int frame(){try{var f=ticker().getClass().getDeclaredField("frame");f.setAccessible(true);return f.getInt(ticker());}catch(ReflectiveOperationException e){throw new RuntimeException(e);}}}

