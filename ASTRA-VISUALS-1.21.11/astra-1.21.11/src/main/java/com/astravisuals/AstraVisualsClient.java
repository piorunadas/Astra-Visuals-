
package com.astravisuals;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class AstraVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "astra_visuals";
    public static final int PURPLE = 0xFF9B6BFF;
    public static final int DARK = 0xE8171422;

    private static boolean hudEnabled = true;
    private static KeyBinding openMenuKey;

    @Override
    public void onInitializeClient() {
        KeyBinding.Category category = new KeyBinding.Category(
                Identifier.of(MOD_ID, "main")
        );

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.astra_visuals.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.wasPressed()) {
                client.setScreen(new AstraClickGuiScreen());
            }
        });

        HudRenderCallback.EVENT.register((drawContext, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();

            if (!hudEnabled || client.player == null || client.options.hudHidden) {
                return;
            }

            int x = 8;
            int y = 8;
            int width = 126;
            int height = 48;

            drawContext.fill(x, y, x + width, y + height, DARK);
            drawContext.fill(x, y, x + 3, y + height, PURPLE);

            drawContext.drawText(client.textRenderer,
                    Text.literal("ASTRA VISUALS"),
                    x + 9, y + 6, PURPLE, false);

            drawContext.drawText(client.textRenderer,
                    Text.literal("FPS: " + client.getCurrentFps()),
                    x + 9, y + 19, 0xFFFFFFFF, false);

            String pingText = "PING: --";

            if (client.getNetworkHandler() != null) {
                var entry = client.getNetworkHandler()
                        .getPlayerListEntry(client.player.getUuid());

                if (entry != null) {
                    pingText = "PING: " + entry.getLatency() + " ms";
                }
            }

            drawContext.drawText(client.textRenderer,
                    Text.literal(pingText),
                    x + 9, y + 32, 0xFFD8C9FF, false);
        });
    }

    public static boolean isHudEnabled() {
        return hudEnabled;
    }

    public static void setHudEnabled(boolean enabled) {
        hudEnabled = enabled;
    }
}
