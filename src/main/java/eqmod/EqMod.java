package eqmod;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.*;

public class EqMod implements ModInitializer {
    // kto -> czyje EQ ogląda
    private final Map<UUID, UUID> watching = new HashMap<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playC2S().register(Toggle.ID, Toggle.CODEC);
        PayloadTypeRegistry.playS2C().register(View.ID, View.CODEC);

        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register((message, sender, params) -> {
            Text hover = list(sender);
            Text tag = Text.literal("[EQ]").styled(s -> s.withColor(Formatting.GOLD)
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover)));
            sender.getServer().getPlayerManager().broadcast(tag, false);
            return true;
        });

        ServerPlayNetworking.registerGlobalReceiver(Toggle.ID, (payload, context) -> {
            ServerPlayerEntity viewer = context.player();
            if (watching.remove(viewer.getUuid()) != null) {
                close(viewer);
                return;
            }
            // ostatnio uderzony gracz, a jak nie ma, to ten, który uderzył ciebie
            LivingEntity target = viewer.getAttacking() instanceof ServerPlayerEntity p ? p : viewer.getAttacker();
            if (target instanceof ServerPlayerEntity p && p != viewer) {
                watching.put(viewer.getUuid(), p.getUuid());
                send(viewer, p);
            } else {
                viewer.sendMessage(Text.literal("Najpierw uderz gracza"), true);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(this::tick);
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> watching.remove(handler.player.getUuid()));
    }

    private void tick(MinecraftServer server) {
        if (server.getTicks() % 5 != 0) return;
        var it = watching.entrySet().iterator();
        while (it.hasNext()) {
            var entry = it.next();
            ServerPlayerEntity viewer = server.getPlayerManager().getPlayer(entry.getKey());
            ServerPlayerEntity target = server.getPlayerManager().getPlayer(entry.getValue());
            if (viewer == null) continue;
            if (target == null || !target.isAlive()) {
                close(viewer);
                it.remove();
            } else {
                send(viewer, target);
            }
        }
    }

    private void send(ServerPlayerEntity viewer, ServerPlayerEntity target) {
        List<ItemStack> items = new ArrayList<>();
        var inv = target.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            if (!inv.getStack(i).isEmpty()) items.add(inv.getStack(i).copy());
        }
        ServerPlayNetworking.send(viewer, new View(target.getGameProfile().getName(), items));
    }

    private void close(ServerPlayerEntity viewer) {
        ServerPlayNetworking.send(viewer, new View("", List.of()));
    }

    // okienko po najechaniu nie da się przewijać, więc musi być niskie
    private Text list(ServerPlayerEntity player) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        var inv = player.getInventory();
        for (int i = 0; i < inv.size(); i++) {
            ItemStack stack = inv.getStack(i);
            if (!stack.isEmpty()) counts.merge(stack.getName().getString(), stack.getCount(), Integer::sum);
        }
        MutableText out = Text.literal("EQ gracza " + player.getGameProfile().getName()).formatted(Formatting.YELLOW);
        if (counts.isEmpty()) return out.append("\npusto");

        int lines = 0, length = 0, shown = 0;
        for (var item : counts.entrySet()) {
            String part = item.getKey() + " x" + item.getValue();
            boolean sameLine = length > 0 && length + part.length() <= 30;
            if (!sameLine && lines == 16) break;
            out.append(sameLine ? ", " : "\n");
            out.append(Text.literal(part).formatted(Formatting.WHITE));
            length = sameLine ? length + part.length() + 2 : part.length();
            if (!sameLine) lines++;
            shown++;
        }
        if (shown < counts.size()) {
            out.append(Text.literal("\n+" + (counts.size() - shown) + " więcej (uderz i wciśnij O)").formatted(Formatting.GRAY));
        }
        return out;
    }
}
