package de.pbil.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PbilClient implements ClientModInitializer {
    public static final String ID = "pbil_client";
    public static final Logger LOGGER = LoggerFactory.getLogger("Pbil Client");

    private static KeyMapping openKey;
    private static KeyMapping clearKey;

    @Override
    public void onInitializeClient() {
        Modules.init();
        ExtraModules.hookChat();

        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
        openKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.pbil_client.gui", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, category));

        clearKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.pbil_client.clear", InputConstants.Type.KEYSYM, InputConstants.KEY_O, category));

        ClientTickEvents.START_CLIENT_TICK.register(client -> Modules.preTick());

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(new ClickGui());
                }
            }
            while (clearKey.consumeClick()) {
                PlayerEsp.clearMarks();
            }
            Modules.tick();
        });

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath(ID, "overlay"),
            (graphics, tickCounter) -> Modules.render(graphics, tickCounter.getGameTimeDeltaPartialTick(false)));
    }
}
