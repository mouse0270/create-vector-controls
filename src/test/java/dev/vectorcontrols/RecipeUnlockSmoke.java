package dev.vectorcontrols.tests;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

@EventBusSubscriber(modid="vectorcontrols_tests")
public final class RecipeUnlockSmoke {
    @SubscribeEvent public static void run(ServerStartedEvent event) {
        if (!Boolean.getBoolean("vectorcontrols.recipeSmoke")) return;
        var server = event.getServer();
        try {
            int checks = 0;
            for (String name : new String[]{"andesite_propeller", "wooden_propeller", "smart_propeller",
                    "propeller_bearing", "gyroscopic_propeller_bearing", "underwater_propeller"}) {
                var id = ResourceLocation.fromNamespaceAndPath("vectorcontrols", name);
                var recipe = server.getRecipeManager().byKey(id).orElseThrow();
                var advancement = server.getAdvancements().get(ResourceLocation.fromNamespaceAndPath(
                        "vectorcontrols", "recipes/redstone/" + name));
                if (advancement == null) throw new AssertionError("Missing advancement " + name);
                // Keep FakePlayer's no-op network connection, but use real advancement listeners.
                // NeoForge deliberately disables advancements for ordinary fake players.
                var player = new FakePlayer(server.overworld(), new GameProfile(UUID.randomUUID(), "RecipeCheck")) {
                    @Override public boolean isFakePlayer() { return false; }
                };
                if (player.getRecipeBook().contains(recipe)) throw new AssertionError("Initially unlocked " + name);
                var unrelated = new ItemStack(Items.DIRT);
                player.getInventory().setItem(0, unrelated);
                CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), unrelated);
                if (player.getRecipeBook().contains(recipe)) throw new AssertionError("Dirt unlocked " + name);
                String ingredient = name.equals("underwater_propeller") ? "create:precision_mechanism" : "aeronautics:" + name;
                var stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(ingredient)));
                if (stack.isEmpty()) throw new AssertionError("Unknown ingredient " + ingredient);
                player.getInventory().setItem(0, stack);
                CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), stack);
                if (!player.getAdvancements().getOrStartProgress(advancement).isDone())
                    throw new AssertionError("Advancement not completed " + name);
                if (!player.getRecipeBook().contains(recipe)) throw new AssertionError("Recipe not awarded " + name);
                player.getAdvancements().stopListening();
                checks += 6;
            }
            org.slf4j.LoggerFactory.getLogger(RecipeUnlockSmoke.class).info("VECTOR_RECIPE_UNLOCK_TESTS_PASSED checks={}", checks);
        } catch (Throwable failure) {
            failure.printStackTrace();
            org.slf4j.LoggerFactory.getLogger(RecipeUnlockSmoke.class).error("VECTOR_RECIPE_UNLOCK_TESTS_FAILED", failure);
        } finally {
            server.halt(false);
        }
    }
}
