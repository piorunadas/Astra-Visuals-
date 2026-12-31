package com.astravisuals;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.shape.VoxelShapes;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Base64;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.Map;

public final class AstraVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "astra_visuals";
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final Path CONFIG_PATH = MinecraftClient.getInstance().runDirectory.toPath()
            .resolve("config").resolve("astra-visuals.json");

    public static final String[] MODULES = {
            "CPS", "FPS", "Ping", "Armor HUD", "Effect Timer",
            "Facing", "XYZ", "Nether Coords", "Biome", "Speed",
            "Light Level", "Dimension", "World Day", "Item Counter", "Server"
    };

    public static final String[] KILL_EFFECTS = {
            "Dino Chomp", "Wing Launch", "Purple Burst", "Portal Rift",
            "Lightning", "Pixel Dissolve", "Cloud Pop", "Totem Spark"
    };

    public static final String[] TARGET_STYLES = {
            "Classic Box", "Double Frame", "Corner Frame", "Orbit Frame",
            "Pulse Frame", "Glow Frame", "Health Frame", "Minimal Frame"
    };

    public static final String[] FONT_IDS = {
            "lato", "comfortaa", "dejavu", "dejavu_mono", "andika",
            "clear_sans", "arimo", "cousine", "tinos", "gentium"
    };

    public static final String[] FONT_NAMES = {
            "Lato", "Comfortaa", "DejaVu Sans", "DejaVu Mono", "Andika",
            "Clear Sans", "Arimo", "Cousine", "Tinos", "Gentium"
    };

    // Use the built-in Minecraft font until custom font resources are added.
    public static Identifier selectedFont() {
        return Identifier.ofVanilla("default");
    }

    // Do not assign a missing custom font to text.
    public static Text styledText(String value) {
        return Text.literal(value);
    }

    public static final String[] GLINT_STYLES = {
            "Aqua Light", "Gold", "Purple", "Rainbow", "Blue", "Black", "Emerald", "Ruby"
    };

    public static final int[][] GLINT_PALETTES = {
            {0xFFB8FFFF, 0xFF55DFFF, 0xFFFFFFFF},
            {0xFFFFE6A3, 0xFFFFB52E, 0xFFFFFFFF},
            {0xFFE7C6FF, 0xFF9B55FF, 0xFFFFFFFF},
            {0xFFFF5555, 0xFFFFD84D, 0xFF54E879, 0xFF4BCBFF, 0xFFB45CFF},
            {0xFFB7D7FF, 0xFF397BFF, 0xFFFFFFFF},
            {0xFF777777, 0xFF222222, 0xFFAAAAAA},
            {0xFFB8FFD8, 0xFF28C878, 0xFFFFFFFF},
            {0xFFFFB4C2, 0xFFE83255, 0xFFFFFFFF}
    };

    public static final String[] HITBOX_COLOR_NAMES = {
            "Aqua", "Purple", "Gold", "Blue", "Pink", "Green", "Red", "White", "Rainbow"
    };

    public static final int[] HITBOX_COLORS = {
            0x55DFFF, 0x9B6BFF, 0xFFB52E, 0x397BFF, 0xFF70C8,
            0x42D98A, 0xFF5268, 0xF4F0FF, 0xFFFFFF
    };

    public static final String[] SKY_STYLES = {
            "AURORA", "NEBULA", "GALAXY", "SUNSET", "MIDNIGHT"
    };

    public static final String[] ORBIT_STAR_STYLES = {"ICE", "GOLD", "PURPLE", "RAINBOW"};

    public static final String[] HIT_PARTICLE_STYLES = {
            "Critical", "Enchanted", "Portal", "Electric"
    };

    public static AstraConfig config = new AstraConfig();

    private static KeyBinding openMenuKey;
    private static final Deque<Long> leftClicks = new ArrayDeque<>();
    private static final Deque<Long> rightClicks = new ArrayDeque<>();
    private static boolean wasLeft, wasRight;
    private static LivingEntity previousTarget;
    private static float previousTargetHealth = -1;
    private static long animationStart;
    private static String lastMessage = "";
    private static long messageUntil;

    @Override
    public void onInitializeClient() {
        loadConfig();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of(MOD_ID, "main"));

        openMenuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.astra_visuals.open_menu",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_J,
                category
        ));

        HudElementRegistry.addLast(Identifier.of(MOD_ID, "main_hud"),
                (drawContext, tickCounter) -> renderHud(drawContext));

        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            renderTargetWorld(context.matrices(), context.consumers());
            renderCustomSky(context);
        });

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

        boolean left = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(handle, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;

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

        if (previousTarget != null && previousTargetHealth > 0 && !previousTarget.isAlive()) {
            playKillEffect(client, previousTarget);
        }

        if (client.targetedEntity instanceof LivingEntity living && living != client.player) {
            float health = living.getHealth();

            if (previousTarget == living && previousTargetHealth > 0.0f
                    && health < previousTargetHealth - 0.01f) {
                playHitParticles(client, living);
            }

            previousTarget = living;
            previousTargetHealth = health;
        } else if (previousTarget != null && previousTarget.isAlive()) {
            previousTargetHealth = previousTarget.getHealth();
        }
    }

    private static void renderCustomSky(
            net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext context) {

        MinecraftClient client = MinecraftClient.getInstance();

        if (!config.skyEffectsEnabled || client.world == null || context.consumers() == null
                || !client.world.getDimension().hasSkyLight()) return;

        int style = MathHelper.clamp(config.skyStyleIndex, 0, SKY_STYLES.length - 1);

        Identifier texture = Identifier.of(MOD_ID,
                "textures/environment/sky/"
                        + SKY_STYLES[style].toLowerCase(java.util.Locale.ROOT)
                        + ".png");

        VertexConsumer vertices = context.consumers()
                .getBuffer(RenderLayers.entityCutoutNoCull(texture));

        MatrixStack matrices = context.matrices();
        var cameraPos = client.gameRenderer.getCamera().getCameraPos();

        matrices.push();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

        MatrixStack.Entry entry = matrices.peek();

        float radius = Math.max(72.0f,
                Math.min(440.0f, client.options.getClampedViewDistance() * 14.0f));

        int latitudeSegments = 24;
        int longitudeSegments = 48;

        for (int lat = 0; lat < latitudeSegments; lat++) {
            double theta0 = Math.PI * lat / latitudeSegments;
            double theta1 = Math.PI * (lat + 1) / latitudeSegments;

            for (int lon = 0; lon < longitudeSegments; lon++) {
                double phi0 = Math.PI * 2.0 * lon / longitudeSegments;
                double phi1 = Math.PI * 2.0 * (lon + 1) / longitudeSegments;

                skyVertex(vertices, entry, cameraPos.x, cameraPos.y, cameraPos.z,
                        radius, theta0, phi0,
                        (float) lon / longitudeSegments,
                        (float) lat / latitudeSegments);

                skyVertex(vertices, entry, cameraPos.x, cameraPos.y, cameraPos.z,
                        radius, theta0, phi1,
                        (float) (lon + 1) / longitudeSegments,
                        (float) lat / latitudeSegments);

                skyVertex(vertices, entry, cameraPos.x, cameraPos.y, cameraPos.z,
                        radius, theta1, phi1,
                        (float) (lon + 1) / longitudeSegments,
                        (float) (lat + 1) / latitudeSegments);

                skyVertex(vertices, entry, cameraPos.x, cameraPos.y, cameraPos.z,
                        radius, theta1, phi0,
                        (float) lon / longitudeSegments,
                        (float) (lat + 1) / latitudeSegments);
            }
        }

        matrices.pop();
    }

    private static void skyVertex(
            VertexConsumer out,
            MatrixStack.Entry matrix,
            double cx,
            double cy,
            double cz,
            float radius,
            double theta,
            double phi,
            float u,
            float v) {

        float nx = (float) (Math.sin(theta) * Math.cos(phi));
        float ny = (float) Math.cos(theta);
        float nz = (float) (Math.sin(theta) * Math.sin(phi));

        out.vertex(matrix,
                        (float) (cx + nx * radius),
                        (float) (cy + ny * radius),
                        (float) (cz + nz * radius))
                .color(255, 255, 255, 255)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(matrix, -nx, -ny, -nz);
    }

    private static void playHitParticles(MinecraftClient client, LivingEntity entity) {
        if (!config.hitParticles || config.disableAstraParticles || client.world == null) return;

        int style = MathHelper.clamp(
                config.hitParticleStyleIndex, 0, HIT_PARTICLE_STYLES.length - 1);

        var particle = switch (style) {
            case 1 -> ParticleTypes.END_ROD;
            case 2 -> ParticleTypes.PORTAL;
            case 3 -> ParticleTypes.ELECTRIC_SPARK;
            default -> ParticleTypes.CRIT;
        };

        double x = entity.getX();
        double y = entity.getBodyY(0.55);
        double z = entity.getZ();

        for (int i = 0; i < (config.reducedAnimations ? 6 : 12); i++) {
            double angle = Math.PI * 2.0 * i / 12.0;
            double speed = 0.08 + (i % 3) * 0.025;

            double vx = Math.cos(angle) * speed;
            double vz = Math.sin(angle) * speed;
            double vy = 0.04 + (i % 4) * 0.025;

            client.particleManager.addParticle(particle, x, y, z, vx, vy, vz);
        }
    }

    private static void playKillEffect(MinecraftClient client, LivingEntity entity) {
        if (!config.killEffects || config.disableAstraParticles || client.world == null) return;

        double x = entity.getX();
        double y = entity.getBodyY(0.5);
        double z = entity.getZ();

        String type = KILL_EFFECTS[
                MathHelper.clamp(config.killEffectIndex, 0, KILL_EFFECTS.length - 1)];

        for (int i = 0; i < (config.reducedAnimations ? 10 : 24); i++) {
            double a = Math.PI * 2 * i / 24.0;
            double vx = Math.cos(a) * 0.12;
            double vz = Math.sin(a) * 0.12;

            switch (type) {
                case "Dino Chomp" ->
                        client.particleManager.addParticle(ParticleTypes.CRIT, x, y, z, vx, 0.10, vz);
                case "Wing Launch" ->
                        client.particleManager.addParticle(ParticleTypes.END_ROD, x, y, z, vx, 0.18, vz);
                case "Portal Rift" ->
                        client.particleManager.addParticle(ParticleTypes.PORTAL, x, y, z, vx, 0.08, vz);
                case "Lightning" ->
                        client.particleManager.addParticle(ParticleTypes.ELECTRIC_SPARK, x, y, z, vx, 0.1, vz);
                case "Pixel Dissolve" ->
                        client.particleManager.addParticle(ParticleTypes.END_ROD, x, y, z, vx, 0.16, vz);
                case "Cloud Pop" ->
                        client.particleManager.addParticle(ParticleTypes.CLOUD, x, y, z, vx, 0.04, vz);
                case "Totem Spark" ->
                        client.particleManager.addParticle(ParticleTypes.TOTEM_OF_UNDYING, x, y, z, vx, 0.13, vz);
                default ->
                        client.particleManager.addParticle(ParticleTypes.REVERSE_PORTAL, x, y, z, vx, 0.08, vz);
            }
        }

        animationStart = Util.getMeasuringTimeMs();
        lastMessage = type.toUpperCase();
        messageUntil = animationStart + 900;
    }

    private static void renderTargetWorld(
            MatrixStack matrices,
            VertexConsumerProvider consumers) {

        MinecraftClient client = MinecraftClient.getInstance();

        if (!config.targetVisuals || client.player == null || client.world == null
                || !(client.targetedEntity instanceof LivingEntity target)
                || target == client.player || consumers == null) return;

        var cameraPos = client.gameRenderer.getCamera().getCameraPos();
        var box = target.getBoundingBox();

        int style = MathHelper.clamp(
                config.targetStyleIndex, 0, TARGET_STYLES.length - 1);

        float health = MathHelper.clamp(
                target.getHealth() / Math.max(1.0f, target.getMaxHealth()), 0.0f, 1.0f);

        int rgb = (config.hitboxColorIndex == HITBOX_COLORS.length - 1
                ? rainbowColor(Util.getMeasuringTimeMs())
                : HITBOX_COLORS[MathHelper.clamp(
                        config.hitboxColorIndex, 0, HITBOX_COLORS.length - 1)]) & 0xFFFFFF;

        if (style == 6) {
            rgb = health > 0.5f ? 0x62E89A
                    : health > 0.25f ? 0xFFC45C : 0xFF5C75;
        }

        int alpha = MathHelper.clamp(config.targetOpacity, 20, 100) * 255 / 100;
        int color = (alpha << 24) | rgb;

        VertexConsumer lines = consumers.getBuffer(RenderLayers.lines());

        matrices.push();
        matrices.translate(-cameraPos.x, -cameraPos.y, -cameraPos.z);

        if (!config.hideTargetOutline) {
            if (style == 1 || style == 5) {
                int layers = style == 5 ? 3 : 2;

                for (int i = layers - 1; i >= 0; i--) {
                    double expand = 0.025 + i * (style == 5 ? 0.045 : 0.035);
                    var outer = box.expand(expand, expand * 0.5, expand);

                    int layerAlpha = Math.max(35, alpha / (i + 1));
                    int layerColor = (layerAlpha << 24) | rgb;

                    VertexConsumer layer = consumers.getBuffer(RenderLayers.lines());

                    VertexRendering.drawOutline(
                            matrices, layer, VoxelShapes.cuboid(outer),
                            0, 0, 0, layerColor, 1.0f);
                }
            } else if (style == 2) {
                double cx = Math.min(0.22, (box.maxX - box.minX) * 0.32);
                double cy = Math.min(0.28, (box.maxY - box.minY) * 0.22);
                double cz = Math.min(0.22, (box.maxZ - box.minZ) * 0.32);

                double[][] corners = {
                        {box.minX, box.minY, box.minZ, box.minX + cx, box.minY + cy, box.minZ + cz},
                        {box.maxX - cx, box.minY, box.minZ, box.maxX, box.minY + cy, box.minZ + cz},
                        {box.minX, box.minY, box.maxZ - cz, box.minX + cx, box.minY + cy, box.maxZ},
                        {box.maxX - cx, box.minY, box.maxZ - cz, box.maxX, box.minY + cy, box.maxZ},
                        {box.minX, box.maxY - cy, box.minZ, box.minX + cx, box.maxY, box.minZ + cz},
                        {box.maxX - cx, box.maxY - cy, box.minZ, box.maxX, box.maxY, box.minZ + cz},
                        {box.minX, box.maxY - cy, box.maxZ - cz, box.minX + cx, box.maxY, box.maxZ},
                        {box.maxX - cx, box.maxY - cy, box.maxZ - cz, box.maxX, box.maxY, box.maxZ}
                };

                for (double[] c : corners) {
                    VertexRendering.drawOutline(
                            matrices,
                            lines,
                            VoxelShapes.cuboid(new net.minecraft.util.math.Box(
                                    c[0], c[1], c[2], c[3], c[4], c[5])),
                            0, 0, 0, color, 2.0f);
                }
            } else if (style == 3) {
                float rotation = (Util.getMeasuringTimeMs() % 3600L)
                        * (0.02f * Math.max(1, config.targetSpeed));

                matrices.translate(
                        target.getX(),
                        target.getY() + target.getHeight() * 0.5,
                        target.getZ());

                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(rotation));

                matrices.translate(
                        -target.getX(),
                        -target.getY() - target.getHeight() * 0.5,
                        -target.getZ());

                VertexRendering.drawOutline(
                        matrices, lines, VoxelShapes.cuboid(box),
                        0, 0, 0, color, 2.0f);
            } else if (style == 4) {
                double sizeScale = MathHelper.clamp(config.targetSize, 8, 80) / 24.0;

                double pulse = (0.025
                        + (Math.sin(Util.getMeasuringTimeMs()
                        / (double) (220 - config.targetSpeed * 12)) + 1.0) * 0.035)
                        * sizeScale;

                VertexRendering.drawOutline(
                        matrices, lines,
                        VoxelShapes.cuboid(box.expand(pulse, pulse, pulse)),
                        0, 0, 0, color, 2.0f);
            } else if (style == 7) {
                VertexRendering.drawOutline(
                        matrices, lines, VoxelShapes.cuboid(box),
                        0, 0, 0, color, 1.0f);
            } else {
                VertexRendering.drawOutline(
                        matrices, lines, VoxelShapes.cuboid(box),
                        0, 0, 0, color, 2.0f);
            }
        }

        if (config.orbitStarsEnabled) {
            renderTargetOrbitStars(matrices, consumers, target);
        }

        matrices.pop();
    }

    private static void renderTargetOrbitStars(
            MatrixStack matrices,
            VertexConsumerProvider consumers,
            LivingEntity target) {

        if (consumers == null || config.disableAstraParticles || config.reducedAnimations) return;

        VertexConsumer stars = consumers.getBuffer(RenderLayers.lines());

        long now = Util.getMeasuringTimeMs();
        double time = now / 1000.0;

        int[] colors = switch (MathHelper.clamp(
                config.orbitStarStyleIndex, 0, ORBIT_STAR_STYLES.length - 1)) {
            case 1 -> new int[]{0xFFFFD27A, 0xFFFFF0B0, 0xFFFFA83D};
            case 2 -> new int[]{0xFFD8B4FF, 0xFF9B55FF, 0xFFF4D8FF};
            case 3 -> new int[]{
                    rainbowColor(now),
                    rainbowColor(now + 900),
                    rainbowColor(now + 1800)
            };
            default -> new int[]{0xFFB8F4FF, 0xFFFFFFFF, 0xFF75DFFF};
        };

        double width = Math.max(0.65, Math.min(1.05, target.getWidth() * 0.72));
        double height = target.getHeight();

        int count = 8;

        for (int i = 0; i < count; i++) {
            double phase = time * (1.45 + (i % 3) * 0.12)
                    + (Math.PI * 2.0 * i / count);

            double plane = (i % 2 == 0) ? 1.0 : 0.58;

            double x = target.getX() + Math.cos(phase) * width * plane;
            double z = target.getZ() + Math.sin(phase) * width * plane;

            double y = target.getY()
                    + height * (0.18 + (i % 4) * 0.19)
                    + Math.sin(phase * 1.7) * 0.12;

            double size = 0.045 + (i % 3) * 0.012;

            int color = colors[i % colors.length];
            int alpha = 210 + (int) (Math.sin(time * 4.0 + i) * 35.0);

            color = (MathHelper.clamp(alpha, 130, 255) << 24)
                    | (color & 0xFFFFFF);

            drawSparkle(stars, matrices, x, y, z, size, color);
        }
    }

    private static void drawSparkle(
            VertexConsumer out,
            MatrixStack matrices,
            double x,
            double y,
            double z,
            double size,
            int color) {

        double thin = size * 0.20;

        VertexRendering.drawOutline(
                matrices,
                out,
                VoxelShapes.cuboid(new net.minecraft.util.math.Box(
                        x - size, y - thin, z - thin,
                        x + size, y + thin, z + thin)),
                0, 0, 0, color, 1.4f);

        VertexRendering.drawOutline(
                matrices,
                out,
                VoxelShapes.cuboid(new net.minecraft.util.math.Box(
                        x - thin, y - size, z - thin,
                        x + thin, y + size, z + thin)),
                0, 0, 0, color, 1.4f);

        VertexRendering.drawOutline(
                matrices,
                out,
                VoxelShapes.cuboid(new net.minecraft.util.math.Box(
                        x - thin, y - thin, z - size,
                        x + thin, y + thin, z + size)),
                0, 0, 0, color, 1.4f);
    }

    private static void renderHud(DrawContext ctx) {
        MinecraftClient client = MinecraftClient.getInstance();

        if (!config.hudEnabled || client.player == null
                || client.world == null || client.options.hudHidden) return;

        int accent = config.accentColor | 0xFF000000;

        int bg = (MathHelper.clamp(config.opacity, 20, 100) * 255 / 100) << 24
                | 0x00100D1A;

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

        if (now < messageUntil && config.killEffects
                && !config.hideKillOverlay && !config.reducedAnimations) {
            renderKillAnimation(ctx, client, now, accent);
        }
    }

    private static void renderKillAnimation(
            DrawContext ctx,
            MinecraftClient client,
            long now,
            int accent) {

        float progress = MathHelper.clamp(
                (now - animationStart) / 900.0f, 0.0f, 1.0f);

        int cx = client.getWindow().getScaledWidth() / 2;
        int cy = client.getWindow().getScaledHeight() / 2 - 54;

        int fade = MathHelper.clamp((int) ((1.0f - progress) * 255), 0, 255);
        int tint = (fade << 24) | (accent & 0xFFFFFF);

        if (lastMessage.equals("DINO CHOMP")) {
            int dx = (int) (Math.sin(progress * Math.PI) * 18);

            ctx.fill(cx - 34 + dx, cy - 18, cx + 25 + dx, cy + 18, 0xEE4BAE68);
            ctx.fill(cx + 10 + dx, cy - 28, cx + 42 + dx, cy + 9, 0xFF3B9658);
            ctx.fill(cx + 28 + dx, cy - 18, cx + 34 + dx, cy - 12, 0xFFFFFFFF);
            ctx.fill(cx + 31 + dx, cy - 17, cx + 33 + dx, cy - 13, 0xFF171323);

            int jawY = progress < 0.52f ? 12 : 4;

            ctx.fill(cx + 15 + dx, cy + jawY, cx + 46 + dx, cy + jawY + 8, 0xFF2C7848);
            ctx.fill(cx + 22 + dx, cy + jawY - 1, cx + 26 + dx, cy + jawY + 3, 0xFFFFFFFF);

            ctx.drawCenteredTextWithShadow(
                    client.textRenderer, "CHOMP!", cx + 5, cy + 37, tint);

        } else if (lastMessage.equals("WING LAUNCH")) {
            int lift = (int) (progress * 24);
            int wy = cy - lift;

            for (int i = 0; i < 5; i++) {
                int spread = 12 + i * 9;
                int yy = wy - 12 + i * 5;

                ctx.fill(cx - spread - 18, yy, cx - spread + 2, yy + 3, tint);
                ctx.fill(cx + spread - 2, yy, cx + spread + 18, yy + 3, tint);
            }

            ctx.fill(cx - 5, wy - 12, cx + 5, wy + 14, 0xFFE9E2F5);
            ctx.fill(cx - 4, wy - 21, cx + 4, wy - 13, 0xFFE9E2F5);

            ctx.drawCenteredTextWithShadow(
                    client.textRenderer, "WING LAUNCH", cx, wy + 25, tint);

        } else {
            String label = "✦ " + lastMessage + " ✦";

            ctx.drawCenteredTextWithShadow(
                    client.textRenderer, label, cx, cy, tint);
        }
    }

    private static void renderModule(
            DrawContext ctx,
            MinecraftClient client,
            String module,
            int x,
            int y,
            int accent,
            int bg) {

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
                    drawCustomGlint(ctx, stack, x + 5, yy + 2);

                    int max = stack.getMaxDamage();
                    int remaining = max <= 0
                            ? 100
                            : Math.max(0, (max - stack.getDamage()) * 100 / max);

                    ctx.drawText(
                            client.textRenderer,
                            styledText(stack.getName().getString()),
                            x + 25, yy + 3, 0xFFFFFFFF, false);

                    ctx.fill(x + 25, yy + 13, x + 103, yy + 16, 0xFF383044);

                    ctx.fill(
                            x + 25,
                            yy + 13,
                            x + 25 + (78 * remaining / 100),
                            yy + 16,
                            remaining > 30 ? accent : 0xFFFF6262);

                } else {
                    ctx.drawText(
                            client.textRenderer,
                            slotName(slot) + " empty",
                            x + 7, yy + 6, 0xFFAAA2B8, false);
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
                String name = effect.getEffectType().value().getName().getString();
                String time = String.format("%d:%02d", seconds / 60, seconds % 60);

                String icon = name.toLowerCase().contains("strength") ? "⚔"
                        : name.toLowerCase().contains("resistance") ? "⛨"
                        : name.toLowerCase().contains("speed") ? "»" : "✦";

                ctx.fill(x, yy, x + 150, yy + 18, bg);
                ctx.fill(x, yy, x + 2, yy + 18, accent);

                ctx.drawText(
                        client.textRenderer,
                        styledText(icon + " " + name + "  " + time),
                        x + 7, yy + 5, 0xFFFFFFFF, false);

                yy += 20;
            }

            if (row == 0) {
                drawLine(ctx, client, x, y, "No active effects", accent, bg);
            }

            return;
        }

        String value = switch (module) {
            case "CPS" -> "L " + leftClicks.size() + "  R " + rightClicks.size() + " CPS";
            case "FPS" -> "FPS: " + client.getCurrentFps();
            case "Ping" -> "PING: " + getPing(client) + " ms";
            case "Facing" -> "FACING: " + p.getHorizontalFacing().asString().toUpperCase();
            case "XYZ" -> String.format("XYZ: %.1f / %.1f / %.1f", p.getX(), p.getY(), p.getZ());

            case "Nether Coords" -> {
                double factor = client.world.getRegistryKey().getValue()
                        .getPath().equals("the_nether") ? 8.0 : 0.125;

                yield String.format(
                        "NETHER: %.1f / %.1f",
                        p.getX() * factor,
                        p.getZ() * factor);
            }

            case "Biome" -> "BIOME: " + client.world.getBiome(p.getBlockPos())
                    .getKey()
                    .map(key -> key.getValue().getPath())
                    .orElse("unknown");

            case "Speed" -> String.format(
                    "SPEED: %.2f m/s",
                    Math.sqrt(
                            p.getVelocity().x * p.getVelocity().x
                                    + p.getVelocity().z * p.getVelocity().z) * 20.0);

            case "Light Level" -> "LIGHT: " + client.world.getLightLevel(p.getBlockPos());

            case "Dimension" -> "DIM: "
                    + client.world.getRegistryKey().getValue().getPath().toUpperCase();

            case "World Day" -> "DAY: " + (client.world.getTimeOfDay() / 24000L + 1);

            case "Item Counter" -> "TOTEMS: " + countItem(p, Items.TOTEM_OF_UNDYING)
                    + "  PEARLS: " + countItem(p, Items.ENDER_PEARL);

            case "Server" -> "SERVER: "
                    + (client.getCurrentServerEntry() == null
                    ? "SINGLEPLAYER"
                    : client.getCurrentServerEntry().address);

            default -> module;
        };

        drawLine(ctx, client, x, y, value, accent, bg);
    }

    private static int countItem(PlayerEntity player, net.minecraft.item.Item item) {
        int count = 0;

        for (int i = 0; i < player.getInventory().size(); i++) {
            ItemStack stack = player.getInventory().getStack(i);

            if (stack.isOf(item)) {
                count += stack.getCount();
            }
        }

        return count;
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
        if (client.getNetworkHandler() == null || client.player == null) return 0;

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
            int bg) {

        int width = Math.max(92, client.textRenderer.getWidth(value) + 14);

        ctx.fill(x, y, x + width, y + 19, bg);
        ctx.fill(x, y, x + 2, y + 19, accent);

        ctx.drawText(
                client.textRenderer,
                styledText(value),
                x + 7, y + 5, 0xFFFFFFFF, false);
    }

    private static void renderTargetVisual(
            DrawContext ctx,
            MinecraftClient client,
            LivingEntity target,
            int accent) {

        int sw = client.getWindow().getScaledWidth();

        int x = Math.max(8, sw - 174);
        int y = 12;

        int w = 164;
        int h = 76;

        float ratio = MathHelper.clamp(
                target.getHealth() / Math.max(1.0f, target.getMaxHealth()),
                0.0f, 1.0f);

        int healthColor = ratio > 0.5f ? 0xFF66E69A
                : ratio > 0.25f ? 0xFFFFC45C : 0xFFFF657A;

        if (!config.lowDetailHud) {
            ctx.fill(x + 2, y + 3, x + w + 2, y + h + 3, 0x55000000);
        }

        ctx.fill(x, y, x + w, y + h, 0xE9100D1B);
        ctx.fill(x, y, x + w, y + 2, accent);
        ctx.fill(x, y + 2, x + 3, y + h, accent);

        ctx.fill(x + 9, y + 10, x + 39, y + 40, 0xFF282236);

        if (target instanceof AbstractClientPlayerEntity playerTarget) {
            PlayerSkinDrawer.draw(ctx, playerTarget.getSkin(), x + 9, y + 10, 30);
        } else {
            ctx.drawCenteredTextWithShadow(
                    client.textRenderer, "✦", x + 24, y + 20, accent);
        }

        String name = target.getName().getString();

        ctx.drawText(
                client.textRenderer,
                styledText(name),
                x + 46, y + 9, 0xFFFFFFFF, !config.lowDetailHud);

        String hp = String.format(
                java.util.Locale.ROOT,
                "%.1f / %.1f HP",
                target.getHealth(),
                target.getMaxHealth());

        ctx.drawText(
                client.textRenderer,
                styledText(hp),
                x + 46, y + 23, 0xFFE0D7EF, false);

        double distance = client.player == null
                ? 0
                : Math.sqrt(client.player.squaredDistanceTo(target));

        ctx.drawText(
                client.textRenderer,
                styledText(String.format(
                        java.util.Locale.ROOT, "%.1fm away", distance)),
                x + 46, y + 36, 0xFFB7ADC8, false);

        ctx.fill(x + 9, y + 47, x + w - 9, y + 52, 0xFF352D43);

        ctx.fill(
                x + 9,
                y + 47,
                x + 9 + (int) ((w - 18) * ratio),
                y + 52,
                healthColor);

        int gearX = x + 9;

        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD,
                EquipmentSlot.CHEST,
                EquipmentSlot.LEGS,
                EquipmentSlot.FEET
        }) {
            ItemStack stack = target.getEquippedStack(slot);

            ctx.fill(gearX, y + 59, gearX + 18, y + 73, 0xFF211B2C);

            if (!stack.isEmpty()) {
                ctx.drawItem(stack, gearX + 1, y + 58);
                drawCustomGlint(ctx, stack, gearX + 1, y + 58);

                float durability = stack.isDamageable()
                        ? 1.0f - stack.getDamage() / (float) stack.getMaxDamage()
                        : 1.0f;

                int bar = durability > 0.5f ? 0xFF72D99A
                        : durability > 0.2f ? 0xFFFFC45C : 0xFFFF6478;

                ctx.fill(gearX + 2, y + 72, gearX + 16, y + 74, 0xFF494052);

                ctx.fill(
                        gearX + 2,
                        y + 72,
                        gearX + 2 + (int) (14 * durability),
                        y + 74,
                        bar);

            } else {
                ctx.fill(gearX + 5, y + 64, gearX + 13, y + 65, 0xFF554B62);
            }

            gearX += 22;
        }
    }

    private static int rainbowColor(long timeMs) {
        float hue = (timeMs % 3600L) / 3600.0f;

        int h = (int) (hue * 6.0f);
        float f = hue * 6.0f - h;

        float q = 1.0f - f;
        float t = f;

        float r, g, b;

        switch (h % 6) {
            case 0 -> { r = 1; g = t; b = 0; }
            case 1 -> { r = q; g = 1; b = 0; }
            case 2 -> { r = 0; g = 1; b = t; }
            case 3 -> { r = 0; g = q; b = 1; }
            case 4 -> { r = t; g = 0; b = 1; }
            default -> { r = 1; g = 0; b = q; }
        }

        return ((int) (r * 255) << 16)
                | ((int) (g * 255) << 8)
                | (int) (b * 255);
    }

    private static void drawCustomGlint(
            DrawContext ctx,
            ItemStack stack,
            int x,
            int y) {

        if (!config.customGlintEnabled || !stack.hasGlint()) return;

        int style = MathHelper.clamp(
                config.glintStyleIndex, 0, GLINT_PALETTES.length - 1);

        int[] palette = GLINT_PALETTES[style];

        long time = Util.getMeasuringTimeMs();
        int shift = (int) ((time / 90L) % 18L);

        for (int i = 0; i < 4; i++) {
            int px = x + ((i * 5 + shift) % 16);
            int py = y + ((i * 3 + shift / 2) % 16);

            int color = palette[i % palette.length];

            ctx.fill(
                    px,
                    py,
                    Math.min(x + 16, px + 2),
                    Math.min(y + 16, py + 5),
                    (0x88 << 24) | (color & 0xFFFFFF));
        }

        if (style == 3) {
            for (int i = 0; i < 5; i++) {
                int color = palette[(i + shift / 3) % palette.length];

                ctx.fill(
                        x + i * 3,
                        y + 1,
                        Math.min(x + 16, x + i * 3 + 2),
                        y + 15,
                        (0x38 << 24) | (color & 0xFFFFFF));
            }
        }
    }

    public static void saveConfig() {
        try {
            Files.createDirectories(CONFIG_PATH.getParent());

            Files.writeString(
                    CONFIG_PATH,
                    GSON.toJson(config),
                    StandardCharsets.UTF_8);

        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void loadConfig() {
        try {
            if (Files.exists(CONFIG_PATH)) {
                AstraConfig loaded = GSON.fromJson(
                        Files.readString(CONFIG_PATH),
                        AstraConfig.class);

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
                .encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    public static boolean importProfile(String code) {
        try {
            String trimmed = code.trim();

            if (!trimmed.startsWith("ASTRA1:")) return false;

            byte[] decoded = Base64.getUrlDecoder()
                    .decode(trimmed.substring(7));

            AstraConfig imported = GSON.fromJson(
                    new String(decoded, StandardCharsets.UTF_8),
                    AstraConfig.class);

            if (imported == null) return false;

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
                    true);
        }
    }
}
