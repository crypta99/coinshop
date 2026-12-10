package com.example;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateManager;
import net.minecraft.world.PersistentStateType;
import net.minecraft.world.World;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CoinManager extends PersistentState {
    private final Map<UUID, Integer> balances = new HashMap<>();

    public int getBalance(UUID playerUuid) {
        return balances.getOrDefault(playerUuid, 0);
    }

    public void addCoins(ServerPlayerEntity player, int amount) {
        int current = getBalance(player.getUuid());
        balances.put(player.getUuid(), current + amount);
        this.markDirty();
        CoinShopMod.syncBalance(player, current + amount);
    }

    public boolean spendCoins(ServerPlayerEntity player, int amount) {
        int current = getBalance(player.getUuid());
        if (current >= amount) {
            balances.put(player.getUuid(), current - amount);
            this.markDirty();
            CoinShopMod.syncBalance(player, current - amount);
            return true;
        }
        return false;
    }

    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registryLookup) {
        NbtCompound balancesNbt = new NbtCompound();
        balances.forEach((uuid, balance) -> balancesNbt.putInt(uuid.toString(), balance));
        nbt.put("balances", balancesNbt);
        return nbt;
    }

    public static CoinManager createFromNbt(NbtCompound tag, RegistryWrapper.WrapperLookup registryLookup) {
        CoinManager state = new CoinManager();
        tag.getCompound("balances").ifPresent(balancesNbt -> {
            for (String key : balancesNbt.getKeys()) {
                balancesNbt.getInt(key).ifPresent(val -> state.balances.put(UUID.fromString(key), val));
            }
        });
        return state;
    }

    private static final PersistentStateType<CoinManager> TYPE = new PersistentStateType<>(
            "coinshop_data",
            CoinManager::new,
            CoinManager::createFromNbt,
            null
    );

    public static CoinManager getServerState(MinecraftServer server) {
        PersistentStateManager persistentStateManager = server.getWorld(World.OVERWORLD).getPersistentStateManager();
        return persistentStateManager.getOrCreate(TYPE);
    }
}
