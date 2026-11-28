package slimeknights.mantle.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Client side recipe lookup for books and recipe viewers. Recipes are no longer synced to the client by default,
 * so this uses recipes the server sent through {@link net.neoforged.neoforge.event.OnDatapackSyncEvent#sendRecipes(net.minecraft.world.item.crafting.RecipeType[])},
 * falling back to the integrated server in singleplayer.
 */
public class ClientRecipes {
  private static RecipeMap recipes = RecipeMap.EMPTY;
  private static boolean initialized = false;

  private ClientRecipes() {}

  /** Registers listeners to track recipes sent by the server */
  public static void init() {
    if (!initialized) {
      initialized = true;
      NeoForge.EVENT_BUS.addListener(RecipesReceivedEvent.class, event -> recipes = event.getRecipeMap());
      NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> recipes = RecipeMap.EMPTY);
    }
  }

  /** Gets all recipes known to the client */
  public static RecipeMap getRecipeMap() {
    IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
    if (recipes.values().isEmpty() && server != null) {
      return server.getRecipeManager().recipeMap();
    }
    return recipes;
  }

  /** Finds a recipe by ID, or null if the client does not know it */
  @Nullable
  public static RecipeHolder<?> byKey(Identifier id) {
    ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, id);
    RecipeHolder<?> holder = recipes.byKey(key);
    if (holder == null) {
      IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
      if (server != null) {
        holder = server.getRecipeManager().byKey(key).orElse(null);
      }
    }
    return holder;
  }

  /** Resolves all stacks shown by a slot display */
  public static List<ItemStack> resolve(Level level, SlotDisplay display) {
    return display.resolveForStacks(SlotDisplayContext.fromLevel(level));
  }
}
