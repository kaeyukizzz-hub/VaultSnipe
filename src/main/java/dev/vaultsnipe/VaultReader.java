package dev.vaultsnipe;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.Locale;

/** Membaca kondisi vault di sisi client: tipe, state, dan item yang sedang tampil. */
final class VaultReader {
    private VaultReader() {}

    record Snapshot(boolean ominous, String state, DisplayItems.Shown shown) {}

    static Snapshot read(ClientLevel level, BlockPos pos, BlockState blockState) {
        boolean ominous = false;
        String state = "";
        // Dicari lewat nama property supaya tidak bergantung pada nama class/field internal Mojang
        for (Property<?> property : blockState.getProperties()) {
            String name = property.getName();
            if (name.equals("ominous")) {
                ominous = String.valueOf(blockState.getValue(property)).equalsIgnoreCase("true");
            } else if (name.equals("vault_state")) {
                state = String.valueOf(blockState.getValue(property)).toLowerCase(Locale.ROOT);
            }
        }

        DisplayItems.Shown shown = null;
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity != null) {
            try {
                shown = DisplayItems.parse(blockEntity.getUpdateTag(level.registryAccess()).toString());
            } catch (Exception ignored) {
            }
        }
        return new Snapshot(ominous, state, shown);
    }
}
