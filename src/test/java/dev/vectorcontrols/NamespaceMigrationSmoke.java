package dev.vectorcontrols.tests;

import dev.vectorcontrols.*;
import com.google.gson.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@EventBusSubscriber(modid="vectorcontrols_tests")
public final class NamespaceMigrationSmoke {
    @SubscribeEvent public static void run(ServerStartedEvent event){
        if(!Boolean.getBoolean("vectorcontrols.migrationSmoke"))return;
        try {
            var level=event.getServer().overworld();int checks=0;
            for(String name:new String[]{"andesite_propeller","wooden_propeller","smart_propeller","underwater_propeller","propeller_bearing","gyroscopic_propeller_bearing"}){
                var oldId=ResourceLocation.fromNamespaceAndPath("vectorpropellers","vector_"+name);var id=ResourceLocation.fromNamespaceAndPath("vectorcontrols",name);
                if(BuiltInRegistries.BLOCK.get(oldId)!=BuiltInRegistries.BLOCK.get(id)||BuiltInRegistries.ITEM.get(oldId)!=BuiltInRegistries.ITEM.get(id))throw new AssertionError("Alias mismatch "+name);
                var itemTag=new CompoundTag();itemTag.putString("id",oldId.toString());itemTag.putInt("count",3);
                var stack=ItemStack.parseOptional(level.registryAccess(),itemTag);
                if(stack.getCount()!=3||!stack.is(BuiltInRegistries.ITEM.get(id)))throw new AssertionError("Legacy item failed "+name);
                if(!stack.save(level.registryAccess()).getAsString().contains("vectorcontrols"))throw new AssertionError("Item did not save new ID");
                var stateTag=new CompoundTag();stateTag.putString("Name",oldId.toString());
                var state=net.minecraft.nbt.NbtUtils.readBlockState(level.holderLookup(net.minecraft.core.registries.Registries.BLOCK),stateTag);
                if(!state.is(BuiltInRegistries.BLOCK.get(id)))throw new AssertionError("Legacy block palette failed "+name);
                checks+=4;
            }
            var baseline=JsonParser.parseString(java.nio.file.Files.readString(java.nio.file.Path.of("migration-baseline.json"))).getAsJsonArray();
            for(var entry:baseline){
                var old=entry.getAsJsonObject();var pos=new BlockPos(old.get("x").getAsInt(),old.get("y").getAsInt(),old.get("z").getAsInt());
                var be=level.getBlockEntity(pos);
                if(!(be instanceof SteeringHost))throw new AssertionError("Missing migrated entity at "+pos);
                var expected=old.get("id").getAsString().replace("vectorpropellers:vector_","vectorcontrols:");
                if(!BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(be.getType()).toString().equals(expected))throw new AssertionError("Wrong migrated BE at "+pos);
                var saved=be.saveWithFullMetadata(level.registryAccess());
                if(!saved.getString("id").equals(expected))throw new AssertionError("Saved BE ID mismatch");
                for(String channel:new String[]{"Left","Right","Down","Up"})if(old.has(channel)){
                    for(String slot:new String[]{"first","second"}){
                        var item=old.getAsJsonObject(channel).getAsJsonObject(slot);
                        if(item!=null&&item.has("id")&&!saved.getCompound(channel).getCompound(slot).getString("id").equals(item.get("id").getAsString()))throw new AssertionError("Frequency lost "+pos+" "+channel);
                    }
                }
                if(old.has("SteeringMode")&&saved.getCompound("SteeringMode").getInt("ScrollValue")!=old.getAsJsonObject("SteeringMode").get("ScrollValue").getAsInt())throw new AssertionError("Inversion lost");
                checks+=4;
            }
            System.out.println("NAMESPACE_MIGRATION_PASSED: "+baseline.size()+" saved entities, "+checks+" checks");
        }catch(Throwable e){System.out.println("NAMESPACE_MIGRATION_FAILED");e.printStackTrace();}
    }
}

