package dev.doseclick;

import com.mojang.blaze3d.platform.InputConstants;
import java.nio.FloatBuffer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.sdl.SDLMouse;
import org.lwjgl.sdl.SDLScancode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DoseClickClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("doseclick");
    public static KeyMapping holdKey;
    private static KeyMapping settingsKey;

    @Override
    public void onInitializeClient() {
        ClickConfig.load();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("doseclick", "main"));
        holdKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.doseclick.hold",
                InputConstants.Type.KEYBOARD, SDLScancode.SDL_SCANCODE_LALT, category));
        settingsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.doseclick.settings",
                InputConstants.Type.KEYBOARD, SDLScancode.SDL_SCANCODE_RIGHTBRACKET, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            ClickSession.tick(client);
            while (settingsKey.consumeClick()) {
                client.gui.setScreen(new ClickSettingsScreen());
            }
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) ->
                dispatcher.register(ClientCommands.literal("doseclick").executes(c -> {
                    Minecraft client = Minecraft.getInstance();
                    client.schedule(() -> client.gui.setScreen(new ClickSettingsScreen()));
                    return 1;
                })));
    }

    public static boolean mouseDown(int button) {
        int state = SDLMouse.SDL_GetMouseState((FloatBuffer) null, (FloatBuffer) null);
        return (state & (1 << (button - 1))) != 0;
    }

    public static boolean holdKeyDown() {
        InputConstants.Key key = KeyMappingHelper.getBoundKeyOf(holdKey);
        if (key.equals(InputConstants.UNKNOWN)) {
            return false;
        }
        if (key.getType() == InputConstants.Type.MOUSE) {
            return mouseDown(key.getValue());
        }
        return InputConstants.isKeyDown(key.getValue());
    }
}
