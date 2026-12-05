package dev.vectorcontrols.tests;

import dev.vectorcontrols.VectorPropellers;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import java.util.*;

@EventBusSubscriber(modid="vectorcontrols_tests",value=Dist.CLIENT)
public final class TooltipSmoke {
    private static int ticks;
    private static List<Component> gogglesNormal,gogglesExpanded;
    @SubscribeEvent public static void tick(ClientTickEvent.Post event){
        if(!Boolean.getBoolean("vectorcontrols.tooltipSmoke"))return;
        var mc=Minecraft.getInstance();if(mc.level==null||mc.player==null)return;ticks++;
        if(ticks==30){
            var items=List.of(VectorPropellers.ITEM.get(),VectorPropellers.WOODEN_ITEM.get(),VectorPropellers.SMART_ITEM.get(),VectorPropellers.UNDERWATER_ITEM.get(),VectorPropellers.BEARING_ITEM.get(),VectorPropellers.GYRO_BEARING_ITEM.get());
            var nativeBlocks=List.of(dev.eriksonn.aeronautics.index.AeroBlocks.ANDESITE_PROPELLER.get(),dev.eriksonn.aeronautics.index.AeroBlocks.WOODEN_PROPELLER.get(),dev.eriksonn.aeronautics.index.AeroBlocks.SMART_PROPELLER.get(),dev.eriksonn.aeronautics.index.AeroBlocks.ANDESITE_PROPELLER.get(),dev.eriksonn.aeronautics.index.AeroBlocks.PROPELLER_BEARING.get(),dev.eriksonn.aeronautics.index.AeroBlocks.GYROSCOPIC_PROPELLER_BEARING.get());
            for(boolean goggles:new boolean[]{false,true}){
                mc.player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD,goggles?com.simibubi.create.AllItems.GOGGLES.asStack():ItemStack.EMPTY);
                for(int i=0;i<items.size();i++){
                    var item=items.get(i);var description=ItemDescription.create(item,FontHelper.Palette.STANDARD_CREATE);
                    if(description==null||description.lines().size()!=1||description.linesOnShift().size()<=2)throw new AssertionError("Missing compact native Shift summary: "+item);
                    var lines=new ItemStack(item).getTooltipLines(Item.TooltipContext.of(mc.level),mc.player,TooltipFlag.NORMAL);
                    var strings=lines.stream().map(Component::getString).toList();
                    if(strings.stream().filter(s->s.contains("Shift")).count()!=1)throw new AssertionError("Expected one Shift hint: "+strings);
                    for(var summary:description.linesOnShift().subList(2,description.linesOnShift().size()))if(!summary.getString().isBlank()&&strings.contains(summary.getString()))throw new AssertionError("Summary visible without Shift");
                    var stats=KineticStats.getKineticStats(nativeBlocks.get(i),mc.player);
                    if(stats.isEmpty()||stats.stream().anyMatch(c->!strings.contains(c.getString())))throw new AssertionError("Stress differs from native source: "+strings);
                    if(strings.stream().anyMatch(s->s.contains("Right-click")||s.contains("Water-only thrust")))throw new AssertionError("Legacy long tooltip remains");
                }
            }
            for(var block:List.of(VectorPropellers.BLOCK.get(),VectorPropellers.WOODEN_BLOCK.get(),VectorPropellers.SMART_BLOCK.get(),VectorPropellers.UNDERWATER_BLOCK.get())){
                var be=new dev.vectorcontrols.VectorPropellerEntity(new net.minecraft.core.BlockPos(0,150,0),block.defaultBlockState());be.setLevel(mc.level);be.initialize();be.setSpeed(32);
                be.receivers[0].frequency(true,new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT));be.receivers[0].frequency(false,new ItemStack(net.minecraft.world.item.Items.GOLD_INGOT));
                var normal=new ArrayList<Component>();var expanded=new ArrayList<Component>();be.addToGoggleTooltip(normal,false);be.addToGoggleTooltip(expanded,true);
                var a=normal.stream().map(Component::getString).toList();var b=expanded.stream().map(Component::getString).toList();
                if(a.stream().anyMatch(t->t.contains("Left:")||t.contains("Gold Ingot")||t.contains("shaft-powered")))throw new AssertionError("Verbose goggles text visible normally");
                if(a.stream().noneMatch(t->t.contains("Crouch for frequencies"))||b.stream().noneMatch(t->t.contains("Left: Gold Ingot + Gold Ingot")))throw new AssertionError("Goggles crouch expansion missing");
                if(b.stream().anyMatch(t->t.contains("Right:")||t.contains("Down:")||t.contains("Up:")||t.contains("shaft-powered")))throw new AssertionError("Empty/redundant goggles rows remain");
                for(var line:normal)if(!line.getString().contains("Crouch for frequencies")&&expanded.stream().noneMatch(c->c.equals(line)))throw new AssertionError("Live goggles stats changed between modes");
                be.receivers[0].frequency(true,ItemStack.EMPTY);be.receivers[0].frequency(false,ItemStack.EMPTY);var empty=new ArrayList<Component>();be.addToGoggleTooltip(empty,true);
                if(empty.stream().noneMatch(c->c.getString().contains("No frequencies set")))throw new AssertionError("Empty frequencies not compact");
                if(be.isUnderwater()){
                    be.assembly=new dev.vectorcontrols.MarineAssembly.Group(be.getBlockPos(),be.getBlockDirection());be.rotationSpeed=10;
                    var group=new ArrayList<Component>();be.addToGoggleTooltip(group,false);
                    if(group.stream().noneMatch(c->c.getString().contains("512")))throw new AssertionError("Missing combined 512 SU stress: "+group);
                    if(group.stream().noneMatch(c->c.getString().contains("Water flow:"))||group.stream().anyMatch(c->c.getString().contains("Airflow:")))throw new AssertionError("Water flow label missing");
                }
                if(block==VectorPropellers.WOODEN_BLOCK.get()){gogglesNormal=normal;gogglesExpanded=expanded;}
            }
            System.out.println("GOGGLES_TESTS_PASSED: four standalone variants, normal/sneaking, empty channels and preserved stats");
            System.out.println("TOOLTIP_TESTS_PASSED: six variants, compact/Shift descriptions and native stress with/without goggles");
            mc.setScreen(new Preview());
        }
        if(ticks==50)net.minecraft.client.Screenshot.grab(mc.gameDirectory,"compact-goggles-tooltips.png",mc.getMainRenderTarget(),m->{});
        if(ticks==70)mc.stop();
    }
    private static final class Preview extends net.minecraft.client.gui.screens.Screen {
        Preview(){super(Component.literal("Tooltip review"));}
        @Override public void render(net.minecraft.client.gui.GuiGraphics g,int x,int y,float partial){
            g.fill(0,0,width,height,0xff242930);
            var mc=Minecraft.getInstance();var item=VectorPropellers.UNDERWATER_ITEM.get();
            var normal=new ItemStack(item).getTooltipLines(Item.TooltipContext.of(mc.level),mc.player,TooltipFlag.NORMAL);
            var expanded=new ArrayList<Component>(normal);expanded.remove(1);expanded.addAll(1,ItemDescription.create(item,FontHelper.Palette.STANDARD_CREATE).linesOnShift());
            g.drawString(font,"Goggles: normal",18,12,0xffffff);g.renderComponentTooltip(font,gogglesNormal,18,35);
            g.drawString(font,"Goggles: sneaking",18,190,0xffffff);g.renderComponentTooltip(font,gogglesExpanded,18,215);
        }
    }
}


