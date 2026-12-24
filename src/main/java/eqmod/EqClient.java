package eqmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class EqClient implements ClientModInitializer {
    private View view;

    @Override
    public void onInitializeClient() {
        KeyBinding key = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "Podgląd EQ przeciwnika", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_O, "Podgląd EQ"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.wasPressed()) {
                if (ClientPlayNetworking.canSend(Toggle.ID)) ClientPlayNetworking.send(Toggle.INSTANCE);
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(View.ID, (payload, context) ->
            view = payload.name().isEmpty() ? null : payload);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> view = null);

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            if (view == null) return;
            var font = MinecraftClient.getInstance().textRenderer;
            int columns = 6, slot = 18;
            int x = ctx.getScaledWindowWidth() - columns * slot - 6;
            int rows = (view.items().size() + columns - 1) / columns;
            // na środku wysokości, żeby nie zasłaniać ikon efektów w rogu
            int y = Math.max(16, (ctx.getScaledWindowHeight() - rows * slot) / 2);
            ctx.fill(x - 4, y - 14, x + columns * slot + 2, y + rows * slot + 2, 0x90000000);
            ctx.drawTextWithShadow(font, view.name(), x, y - 11, 0xFFFFFF);
            for (int i = 0; i < view.items().size(); i++) {
                ItemStack stack = view.items().get(i);
                int ix = x + (i % columns) * slot, iy = y + (i / columns) * slot;
                ctx.drawItem(stack, ix, iy);
                ctx.drawStackOverlay(font, stack, ix, iy);
            }
        });
    }
}
