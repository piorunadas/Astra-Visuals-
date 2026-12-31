package com.astravisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.Deque;

public final class AstraVisualsClient implements ClientModInitializer {

    public static final String MOD_ID = "astra_visuals";
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static final Path CONFIG_PATH =
            MinecraftClient.getInstance().runDirectory.toPath()
                    .resolve("config").resolve("astra-visuals.json");

    public static final String[] MODULES = {
            "CPS", "FPS", "Ping", "Armor HUD", "Effect Timer",
            "Facing", "XYZ", "Nether Coords", "Biome"
    };

    public static final String[] KILL_EFFECTS = {
            "Dino Chomp", "Wing Launch", "Purple Burst", "Portal Rift",
            "Lightning", "Pixel Dissolve", "Cloud Pop", "Totem Spark"
    };

    public static final String[] TARGET_STYLES = {
            "Outline", "Glow", "Ring", "Corner Box", "Pulse"
    };

    public static AstraConfig config = new AstraConfig();

    private static KeyBinding openMenuKey;

    private static final Deque<Long> leftClicks = new ArrayDeque<>();
    private static final Deque<Long> rightClicks = new ArrayDeque<>();

    private static boolean wasLeft;
    private static boolean wasRight;

    private static LivingEntity previousTarget;
    private static float previousTargetHealth = -1;

    private static long animationStart;
    private static String lastMessage = "";
    private static long messageUntil;

    @Override
    public void onInitializeClient() {
        loadConfig();

        KeyBinding.Category category =
                KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));

        openMenuKey = KeyBindingHelper.registerKeyBinding(
                new KeyBinding(
                        "key.astra_visuals.open_menu",
                        InputUtil.Type.KEYSYM,
                        GLFW.GLFW_KEY_J,
                        category
                )
        );

        HudElementRegistry.addLast(
                Identifier.of(MOD_ID, "main_hud"),
                (drawContext, tickCounter) -> renderHud(drawContext)
        );

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.wasPressed()) {
                client.setScreen(new AstraClickGuiScreen());
            }

            updateClicks(client);
            updateTarget(client);
        });
    }

    private static void updateClicks(MinecraftClient client) {
        if (client.getWindow() == null) return;

        long handle = client.getWindow().getHandle();

        boolean left = GLFW.glfwGetMouseButton(
                handle, GLFW.GLFW_MOUSE_BUTTON_LEFT
        ) == GLFW.GLFW_PRESS;

        boolean right = GLFW.glfwGetMouseButton(
                handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT
        ) == GLFW.GLFW_PRESS;

        long now = Util.getMeasuringTimeMs();

        if (left && !wasLeft) leftClicks.addLast(now);
        if (right && !wasRight) rightClicks.addLast(now);

        wasLeft = left;
        wasRight = right;

        trimClicks(leftClicks, now);
        trimClicks(rightClicks, now);
    }

    private static void trimClicks(Deque<Long> clicks, long now) {
        while (!clicks.isEmpty() && now - clicks.peekFirst() > 1000) {
            clicks.removeFirst();
        }
    }

    private static void updateTarget(MinecraftClient client) {
        if (client.player == null || client.world == null) {
            previousTarget = null;
            previousTargetHealth = -1;
            return;
        }

        if (previousTarget != null
                && previousTargetHealth > 0
                && !previousTarget.isAlive()) {
            playKillEffect(client, previousTarget);
            previousTarget = null;
            previousTargetHealth = -1;
        }

        if (client.targetedEntity instanceof LivingEntity living
                && living != client.player) {
            previousTarget = living;
            previousTargetHealth = living.getHealth();
        } else if (previousTarget != null && previousTarget.isAlive()) {
            previousTargetHealth = previousTarget.getHealth();
        }
    }

    private static void playKillEffect(
            MinecraftClient client,
            LivingEntity entity
    ) {
        if (!config.killEffects || client.world == null) return;

        double x = entity.getX();
        double y = entity.getBodyY(0.5);
        double z = entity.getZ();

        String type = KILL_EFFECTS[
                MathHelper.clamp(
                        config.killEffectIndex,
                        0,
                        KILL_EFFECTS.length - 1
                )
        ];

        var particle = switch (type) {
            case "Dino Chomp" -> ParticleTypes.CRIT;
            case "Wing Launch" -> ParticleTypes.END_ROD;
            case "Purple Burst" -> ParticleTypes.END_ROD;
            case "Portal Rift" -> ParticleTypes.PORTAL;
            case "Lightning" -> ParticleTypes.ELECTRIC_SPARK;
            case "Pixel Dissolve" -> ParticleTypes.END_ROD;
            case "Cloud Pop" -> ParticleTypes.CLOUD;
            case "Totem Spark" -> ParticleTypes.TOTEM_OF_UNDYING;
            default -> ParticleTypes.REVERSE_PORTAL;
        };

        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2 * i / 24.0;
            double vx = Math.cos(angle) * 0.12;
            double vz = Math.sin(angle) * 0.12;

            client.particleManager.addParticle(
                    particle,
                    x, y, z,
                    vx, 0.1, vz
            );
        }

        animationStart = Util.getMeasuringTimeMs();
        lastMessage = type.toUpperCase();
        messageUntil = animationStart + 900;
    }

    private static void renderHud(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!config.hudEnabled
                || client.player == null
                || client.world == null
                || client.options.hudHidden) {
            return;
        }

        int accent = config.accentColor | 0xFF000000;

        int bg = (MathHelper.clamp(config.opacity, 20, 100) * 255 / 100)
                << 24 | 0x00100D1A;

        for (String module : MODULES) {
            if (!config.enabled.getOrDefault(module, true)) continue;

            int x = config.x.getOrDefault(module, 10);
            int y = config.y.getOrDefault(module, 10);

            renderModule(ctx, client, module, x, y, accent, bg);
        }

        if (config.targetVisuals
                && client.targetedEntity instanceof LivingEntity target
                && target != client.player) {
            renderTargetVisual(ctx, client, target, accent);
        }

        long now = Util.getMeasuringTimeMs();

        if (now < messageUntil && config.killEffects) {
            renderKillAnimation(ctx, client, now, accent);
        }
    }

    private static void renderKillAnimation(
            DrawContext ctx,
            MinecraftClient client,
            long now,
            int accent
    ) {
        float progress = MathHelper.clamp(
                (now - animationStart) / 900.0f,
                0.0f,
                1.0f
        );

        int cx = client.getWindow().getScaledWidth() / 2;
        int cy = client.getWindow().getScaledHeight() / 2 - 54;

        int fade = MathHelper.clamp(
                (int) ((1.0f - progress) * 255),
                0,
                255
        );

        int tint = (fade << 24) | (accent & 0xFFFFFF);

        if (lastMessage.equals("DINO CHOMP")) {
            int dx = (int) (Math.sin(progress * Math.PI) * 18);

            ctx.fill(
                    cx - 34 + dx, cy - 18,
                    cx + 25 + dx, cy + 18,
                    0xEE4BAE68
            );

            ctx.fill(
                    cx + 10 + dx, cy - 28,
                    cx + 42 + dx, cy + 9,
                    0xFF3B9658
            );

            ctx.fill(
                    cx + 28 + dx, cy - 18,
                    cx + 34 + dx, cy - 12,
                    0xFFFFFFFF
            );

            ctx.fill(
                    cx + 31 + dx, cy - 17,
                    cx + 33 + dx, cy - 13,
                    0xFF171323
            );

            int jawY = progress < 0.52f ? 12 : 4;

            ctx.fill(
                    cx + 15 + dx, cy + jawY,
                    cx + 46 + dx, cy + jawY + 8,
                    0xFF2C7848
            );

            ctx.fill(
                    cx + 22 + dx, cy + jawY - 1,
                    cx + 26 + dx, cy + jawY + 3,
                    0xFFFFFFFF
            );

            ctx.drawCenteredTextWithShadow(
                    client.textRenderer, "CHOMP!",
                    cx + 5, cy + 37, tint
            );

        } else if (lastMessage.equals("WING LAUNCH")) {
            int lift = (int) (progress * 24);
            int wy = cy - lift;

            for (int i = 0; i < 5; i++) {
                int spread = 12 + i * 9;
                int yy = wy - 12 + i * 5;

                ctx.fill(
                        cx - spread - 18, yy,
                        cx - spread + 2, yy + 3,
                        tint
                );

                ctx.fill(
                        cx + spread - 2, yy,
                        cx + spread + 18, yy + 3,
                        tint
                );
            }

            ctx.fill(
                    cx - 5, wy - 12,
                    cx + 5, wy + 14,
                    0xFFE9E2F5
            );

            ctx.fill(
                    cx - 4, wy - 21,
                    cx + 4, wy - 13,
                    0xFFE9E2F5
            );

            ctx.drawCenteredTextWithShadow(
                    client.textRenderer,
                    "WING LAUNCH",
                    cx, wy + 25, tint
            );

        } else {
            String label = "✦ " + lastMessage + " ✦";

            ctx.drawCenteredTextWithShadow(
                    client.textRenderer, label,
                    cx, cy, tint
            );
        }
    }

    private static void renderModule(
            DrawContext ctx,
            MinecraftClient client,
            String module,
            int x,
            int y,
            int accent,
            int bg
    ) {
        PlayerEntity p = client.player;
        int row = 0;

        if (module.equals("Armor HUD")) {
            int yy = y;

            EquipmentSlot[] slots = {
                    EquipmentSlot.HEAD,
                    EquipmentSlot.CHEST,
                    EquipmentSlot.LEGS,
                    EquipmentSlot.FEET
            };

            for (EquipmentSlot slot : slots) {
                ItemStack stack = p.getEquippedStack(slot);

                ctx.fill(x, yy, x + 112, yy + 20, bg);
                ctx.fill(x, yy, x + 2, yy + 20, accent);

                if (!stack.isEmpty()) {
                    ctx.drawItem(stack, x + 5, yy + 2);

                    int max = stack.getMaxDamage();

                    int remaining = max <= 0
                            ? 100
                            : Math.max(
                                    0,
                                    (max - stack.getDamage()) * 100 / max
                            );

                    ctx.drawText(
                            client.textRenderer,
                            stack.getName().getString(),
                            x + 25, yy + 3,
                            0xFFFFFFFF, false
                    );

                    ctx.fill(
                            x + 25, yy + 13,
                            x + 103, yy + 16,
                            0xFF383044
                    );

                    ctx.fill(
                            x + 25, yy + 13,
                            x + 25 + (78 * remaining / 100), yy + 16,
                            remaining > 30 ? accent : 0xFFFF6262
                    );

                } else {
                    ctx.drawText(
                            client.textRenderer,
                            slotName(slot) + " empty",
                            x + 7, yy + 6,
                            0xFFAAA2B8, false
                    );
                }

                yy += 22;
            }

            return;
        }

        if (module.equals("Effect Timer")) {
            int yy = y;

            for (StatusEffectInstance effect : p.getStatusEffects()) {
                if (row++ >= 5) break;

                int seconds = Math.max(0, effect.getDuration() / 20);

                String name = effect.getEffectType()
                        .value().getName().getString();

                String time = String.format(
                        "%d:%02d",
                        seconds / 60,
                        seconds % 60
                );

                String icon = name.toLowerCase().contains("strength")
                        ? "⚔"
                        : name.toLowerCase().contains("resistance")
                        ? "⛨"
                        : name.toLowerCase().contains("speed")
                        ? "»"
                        : "✦";

                ctx.fill(x, yy, x + 150, yy + 18, bg);
                ctx.fill(x, yy, x + 2, yy + 18, accent);

                ctx.drawText(
                        client.textRenderer,
                        icon + " " + name + "  " + time,
                        x + 7, yy + 5,
                        0xFFFFFFFF, false
                );

                yy += 20;
            }

            if (row == 0) {
                drawLine(
                        ctx, client, x, y,
                        "No active effects", accent, bg
                );
            }

            return;
        }

        String value = switch (module) {
            case "CPS" ->
                    "L " + leftClicks.size()
                            + "  R " + rightClicks.size() + " CPS";

            case "FPS" ->
                    "FPS: " + client.getCurrentFps();

            case "Ping" ->
                    "PING: " + getPing(client) + " ms";

            case "Facing" ->
                    "FACING: "
                            + p.getHorizontalFacing()
                            .asString().toUpperCase();

            case "XYZ" ->
                    String.format(
                            "XYZ: %.1f / %.1f / %.1f",
                            p.getX(), p.getY(), p.getZ()
                    );

            case "Nether Coords" -> {
                double factor = client.world.getRegistryKey()
                        .getValue().getPath().equals("the_nether")
                        ? 8.0 : 0.125;

                yield String.format(
                        "NETHER: %.1f / %.1f",
                        p.getX() * factor,
                        p.getZ() * factor
                );
            }

            case "Biome" ->
                    "BIOME: " + client.world.getBiome(p.getBlockPos())
                            .getKey()
                            .map(key -> key.getValue().getPath())
                            .orElse("unknown");

            default -> module;
        };

        drawLine(ctx, client, x, y, value, accent, bg);
    }

    private static String slotName(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> "Helmet";
            case CHEST -> "Chest";
            case LEGS -> "Leggings";
            case FEET -> "Boots";
            default -> slot.getName();
        };
    }

    private static int getPing(MinecraftClient client) {
        if (client.getNetworkHandler() == null || client.player == null) {
            return 0;
        }

        var entry = client.getNetworkHandler()
                .getPlayerListEntry(client.player.getUuid());

        return entry == null ? 0 : entry.getLatency();
    }

    private static void drawLine(
            DrawContext ctx,
            MinecraftClient client,
            int x,
            int y,
            String value,
            int accent,
            int bg
    ) {
        int width = Math.max(
                92,
                client.textRenderer.getWidth(value) + 14
        );

        ctx.fill(x, y, x + width, y + 19, bg);
        ctx.fill(x, y, x + 2, y + 19, accent);

        ctx.drawText(
                client.textRenderer,
                value,
                x + 7, y + 5,
                0xFFFFFFFF, false
        );
    }

    private static void renderTargetVisual(
            DrawContext ctx,
            MinecraftClient client,
            LivingEntity target,
            int accent
    ) {
        int cx = client.getWindow().getScaledWidth() / 2;
        int cy = client.getWindow().getScaledHeight() / 2;

        long t = Util.getMeasuringTimeMs();

        int style = MathHelper.clamp(
                config.targetStyleIndex,
                0,
                TARGET_STYLES.length - 1
        );

        int size = MathHelper.clamp(config.targetSize, 8, 80);

        int alpha = MathHelper.clamp(
                config.targetOpacity, 20, 100
        ) * 255 / 100;

        int color = (alpha << 24) | (accent & 0xFFFFFF);

        int pulse = (int) (
                Math.sin(
                        t / (double) Math.max(80, config.targetSpeed * 30)
                ) * 4
        );

        int s = size + (style == 4 ? pulse : 0);

        if (style == 2 || style == 4) {
            int r = s;

            for (int i = 0; i < 4; i++) {
                double a = (t / 500.0) + Math.PI * i / 2;

                int px = cx + (int) (Math.cos(a) * r);
                int py = cy + (int) (Math.sin(a) * r);

                ctx.fill(
                        px - 2, py - 2,
                        px + 3, py + 3,
                        color
                );
            }

        } else if (style == 3) {
            int a = s;

            ctx.fill(cx-a,cy-a,cx-a+2,cy-a+12,color);
            ctx.fill(cx-a,cy-a,cx-a+12,cy-a+2,color);

            ctx.fill(cx+a-2,cy-a,cx+a,cy-a+12,color);
            ctx.fill(cx+a-12,cy-a,cx+a,cy-a+2,color);

            ctx.fill(cx-a,cy+a-12,cx-a+2,cy+a,color);
            ctx.fill(cx-a,cy+a-2,cx-a+12,cy+a,color);

            ctx.fill(cx+a-2,cy+a-12,cx+a,cy+a,color);
            ctx.fill(cx+a-12,cy+a-2,cx+a,cy+a,color);

        } else if (style == 1) {
            int soft = (Math.max(12, alpha / 4) << 24)
                    | (accent & 0xFFFFFF);

            ctx.fill(cx-s-4, cy-s-4, cx+s+4, cy-s+4, soft);
            ctx.fill(cx-s-4, cy+s-4, cx+s+4, cy+s+4, soft);
            ctx.fill(cx-s-4, cy-s-4, cx-s+4, cy+s+4, soft);
            ctx.fill(cx+s-4, cy-s-4, cx+s+4, cy+s+4, soft);

            ctx.fill(cx-s, cy-s, cx+s, cy-s+2, color);
            ctx.fill(cx-s, cy+s-2, cx+s, cy+s, color);
            ctx.fill(cx-s, cy-s, cx-s+2, cy+s, color);
            ctx.fill(cx+s-2, cy-s, cx+s, cy+s, color);

        } else {
            ctx.fill(cx-s, cy-s, cx+s, cy-s+1, color);
            ctx.fill(cx-s, cy+s-1, cx+s, cy+s, color);
            ctx.fill(cx-s, cy-s, cx-s+1, cy+s, color);
            ctx.fill(cx+s-1, cy-s, cx+s, cy+s, color);
        }

        String label = target.getName().getString()
                + "  " + Math.round(target.getHealth()) + " HP";

        ctx.drawCenteredTextWithShadow(
                client.textRenderer,
                label,
                cx, cy + s + 7,
                color
        );
    }

    public static void saveConfig() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());

            Files.writeString(
                    CONFIG_PATH,
                    GSON.toJson(config),
                    StandardCharsets.UTF_8
            );

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void loadConfig() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                AstraConfig loaded = GSON.fromJson(
                        Files.readString(CONFIG_PATH),
                        AstraConfig.class
                );

                if (loaded != null) {
                    config = loaded;
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
            config = new AstraConfig();
        }

        config.ensureDefaults();
    }

    public static String exportProfile() {
        JsonObject obj = GSON.toJsonTree(config).getAsJsonObject();

        String json = GSON.toJson(obj);

        return "ASTRA1:" + Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(
                        json.getBytes(StandardCharsets.UTF_8)
                );
    }

    public static boolean importProfile(String code) {
        try {
            String trimmed = code.trim();

            if (!trimmed.startsWith("ASTRA1:")) {
                return false;
            }

            byte[] decoded = Base64.getUrlDecoder()
                    .decode(trimmed.substring(7));

            AstraConfig imported = GSON.fromJson(
                    new String(decoded, StandardCharsets.UTF_8),
                    AstraConfig.class
            );

            if (imported == null) {
                return false;
            }

            imported.ensureDefaults();
            config = imported;
            saveConfig();

            return true;

        } catch (Exception ignored) {
            return false;
        }
    }

    public static void notify(String message) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (client.player != null) {
            client.player.sendMessage(
                    Text.literal("§d[ASTRA] §f" + message),
                    true
            );
        }
    }
}
