package io.github.nestaida4096.terrainoverlay.client;

import io.github.nestaida4096.terrainoverlay.OverlayService;
import io.github.nestaida4096.terrainoverlay.TerrainOverlay;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public final class TerrainOverlayClient implements ClientModInitializer {
    private static KeyBinding openConfigKey,toggleHudKey,openMapKey,openWaypointsKey,zoomInKey,zoomOutKey;
    @Override public void onInitializeClient() {
        TerrainOverlayRenderer.register(); TerrainOverlayHud.register(); WaypointBeaconRenderer.register();
        openConfigKey=bind("key.terrainoverlay.open_config",GLFW.GLFW_KEY_O);
        toggleHudKey=bind("key.terrainoverlay.toggle_hud",GLFW.GLFW_KEY_H);
        openMapKey=bind("key.terrainoverlay.open_map",GLFW.GLFW_KEY_M);
        openWaypointsKey=bind("key.terrainoverlay.open_waypoints",GLFW.GLFW_KEY_W);
        zoomInKey=bind("key.terrainoverlay.minimap_zoom_in",GLFW.GLFW_KEY_RIGHT_BRACKET);
        zoomOutKey=bind("key.terrainoverlay.minimap_zoom_out",GLFW.GLFW_KEY_LEFT_BRACKET);
        ClientTickEvents.END_CLIENT_TICK.register(client->{
            while(openConfigKey.wasPressed())client.setScreen(new OverlayConfigScreen(client.currentScreen));
            while(toggleHudKey.wasPressed()){TerrainOverlayHud.toggle();if(client.player!=null)
                client.player.sendMessage(Text.literal("TerrainOverlay minimap: "+(TerrainOverlayHud.isVisible()?"ON":"OFF")),true);}
            while(openMapKey.wasPressed())client.setScreen(new TerrainOverlayMapScreen(client.currentScreen));
            while(openWaypointsKey.wasPressed())client.setScreen(new WaypointManagerScreen(client.currentScreen));
            while(zoomInKey.wasPressed())TerrainOverlayHud.zoomIn();
            while(zoomOutKey.wasPressed())TerrainOverlayHud.zoomOut();
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher,registryAccess)->
            dispatcher.register(ClientCommandManager.literal("terrainoverlay")
                .then(ClientCommandManager.literal("config").executes(c->{var mc=c.getSource().getClient();mc.setScreen(new OverlayConfigScreen(mc.currentScreen));return 1;}))
                .then(ClientCommandManager.literal("map").executes(c->{var mc=c.getSource().getClient();mc.setScreen(new TerrainOverlayMapScreen(mc.currentScreen));return 1;}))
                .then(ClientCommandManager.literal("waypoints").executes(c->{var mc=c.getSource().getClient();mc.setScreen(new WaypointManagerScreen(mc.currentScreen));return 1;}))
                .then(ClientCommandManager.literal("reload").executes(c->{try{OverlayService.reload();c.getSource().sendFeedback(Text.literal("TerrainOverlay configuration reloaded."));}
                    catch(Exception e){TerrainOverlay.LOGGER.error("Overlay reload failed.",e);c.getSource().sendError(Text.literal("TerrainOverlay reload failed: "+e.getMessage()));}return 1;}))
                .then(ClientCommandManager.literal("hud").executes(c->{TerrainOverlayHud.toggle();c.getSource().sendFeedback(Text.literal("TerrainOverlay minimap: "+(TerrainOverlayHud.isVisible()?"ON":"OFF")));return 1;}))
                .then(ClientCommandManager.literal("zoom_in").executes(c->{TerrainOverlayHud.zoomIn();return 1;}))
                .then(ClientCommandManager.literal("zoom_out").executes(c->{TerrainOverlayHud.zoomOut();return 1;}))));
    }
    private static KeyBinding bind(String translationKey,int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(translationKey,InputUtil.Type.KEYSYM,key,"category.terrainoverlay"));
    }
}