package nova;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class Nova implements ClientModInitializer {
    private final Scanner scanner = new Scanner();
    private boolean menuKeyDown;

    @Override
    public void onInitializeClient() {
        scanner.loadBlockList();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("nova", "hud"), (g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui) return;
            int y = 4;
            for (Module m : Module.values()) {
                if (!m.enabled) continue;
                int x = g.guiWidth() - mc.font.width(m.title) - 4;
                g.drawString(mc.font, m.title, x, y, 0xFF00AAE4, true);
                y += 10;
            }
        });
    }

    private void tick(Minecraft mc) {
        boolean down = InputConstants.isKeyDown(mc.getWindow(), GLFW.GLFW_KEY_RIGHT_SHIFT);
        if (down && !menuKeyDown && mc.screen == null) mc.setScreen(new ClickGui());
        menuKeyDown = down;

        if (mc.player == null || mc.level == null) return;
        if (Module.FLY.enabled) Fly.tick(mc);
        scanner.tick(mc);
        try (var ignored = mc.collectPerTickGizmos()) {
            Esp.draw(mc, scanner);
        }
    }
}
