package net.fabricmc.example;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class CoinShopClient implements ClientModInitializer {
    public static int clientBalance = 0;
    private static KeyBinding openShopKey;

    @Override
    public void onInitializeClient() {
        openShopKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.coinshop.open",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_Y,
                "category.coinshop"
        ));

        ClientPlayNetworking.registerGlobalReceiver(CoinShopMod.SyncBalancePayload.ID, (payload, context) -> {
            context.client().execute(() -> clientBalance = payload.balance());
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openShopKey.wasPressed()) {
                if (client.player != null) {
                    client.setScreen(new ShopScreen());
                }
            }
        });
    }
}
