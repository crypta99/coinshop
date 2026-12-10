package net.fabricmc.example;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerEntityCombatEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Set;

public class CoinShopMod implements ModInitializer {
    public static final String MOD_ID = "modid";

    private static final Set<EntityType<?>> BOSSES = Set.of(
            EntityType.ENDER_DRAGON,
            EntityType.WITHER,
            EntityType.WARDEN,
            EntityType.ELDER_GUARDIAN
    );

    public record SyncBalancePayload(int balance) implements CustomPayload {
        public static final Id<SyncBalancePayload> ID = new Id<>(Identifier.of(MOD_ID, "sync_balance"));
        public static final PacketCodec<RegistryByteBuf, SyncBalancePayload> CODEC =
                PacketCodec.tuple(PacketCodecs.VAR_INT, SyncBalancePayload::balance, SyncBalancePayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    public record BuyItemPayload(int itemId) implements CustomPayload {
        public static final Id<BuyItemPayload> ID = new Id<>(Identifier.of(MOD_ID, "buy_item"));
        public static final PacketCodec<RegistryByteBuf, BuyItemPayload> CODEC =
                PacketCodec.tuple(PacketCodecs.VAR_INT, BuyItemPayload::itemId, BuyItemPayload::new);
        @Override public Id<? extends CustomPayload> getId() { return ID; }
    }

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(SyncBalancePayload.ID, SyncBalancePayload.CODEC);
        PayloadTypeRegistry.playC2S().register(BuyItemPayload.ID, BuyItemPayload.CODEC);

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            int bal = CoinManager.getServerState(server).getBalance(handler.player.getUuid());
            syncBalance(handler.player, bal);
        });

        PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, blockEntity) -> {
            if (!world.isClient && player instanceof ServerPlayerEntity serverPlayer) {
                CoinManager.getServerState(serverPlayer.getServer()).addCoins(serverPlayer, 5);
                serverPlayer.sendMessage(Text.literal("§6+5 монет §7(Блок)"), true);
            }
        });

        ServerEntityCombatEvents.AFTER_KILLED_OTHER_ENTITY.register((world, entity, killedEntity) -> {
            if (entity instanceof ServerPlayerEntity serverPlayer && killedEntity instanceof LivingEntity) {
                int reward = BOSSES.contains(killedEntity.getType()) ? 500 : 40;
                CoinManager.getServerState(serverPlayer.getServer()).addCoins(serverPlayer, reward);
                serverPlayer.sendMessage(Text.literal("§6+" + reward + " монет §7(Убийство)"), true);
            }
        });

        ServerPlayNetworking.registerGlobalReceiver(BuyItemPayload.ID, (payload, context) -> {
            ServerPlayerEntity player = context.player();
            context.server().execute(() -> {
                CoinManager manager = CoinManager.getServerState(context.server());
                switch (payload.itemId()) {
                    case 1 -> tryBuy(player, manager, 50, new ItemStack(Items.COOKED_BEEF, 16), "Стейки x16");
                    case 2 -> tryBuy(player, manager, 150, new ItemStack(Items.DIAMOND, 1), "Алмаз");
                    case 3 -> tryBuy(player, manager, 300, new ItemStack(Items.GOLDEN_APPLE, 1), "Золотое яблоко");
                    case 4 -> tryBuy(player, manager, 1000, new ItemStack(Items.NETHERITE_INGOT, 1), "Незеритовый слиток");
                }
            });
        });
    }

    private void tryBuy(ServerPlayerEntity player, CoinManager manager, int cost, ItemStack stack, String name) {
        if (manager.spendCoins(player, cost)) {
            player.getInventory().offerOrDrop(stack);
            player.sendMessage(Text.literal("§aВы купили: " + name), false);
        } else {
            player.sendMessage(Text.literal("§cНедостаточно монет!"), false);
        }
    }

    public static void syncBalance(ServerPlayerEntity player, int balance) {
        ServerPlayNetworking.send(player, new SyncBalancePayload(balance));
    }
}
