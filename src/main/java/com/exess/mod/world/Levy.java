package com.exess.mod.world;

import com.exess.mod.ExessMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/** A dimensao Levy Evil e as viagens de/para ela. */
public class Levy {
    public static final ResourceKey<Level> LEVY =
            ResourceKey.create(Registries.DIMENSION, new ResourceLocation(ExessMod.MODID, "levy_evil"));

    /** Se o jogador esta no Overworld vai para a Levy Evil; se esta na Levy Evil volta. */
    public static void travel(ServerPlayer p) {
        MinecraftServer server = p.server;
        boolean toLevy = p.level().dimension() != LEVY;
        ServerLevel dest = server.getLevel(toLevy ? LEVY : Level.OVERWORLD);
        if (dest == null) {
            p.displayClientMessage(Component.literal("A dimensao Levy Evil nao carregou."), false);
            return;
        }
        ExessData data = ExessData.get(server.overworld());
        String id = p.getUUID().toString();
        BlockPos target;
        if (toLevy) {
            data.setTimer("ret_x_" + id, Double.doubleToRawLongBits(p.getX()));
            data.setTimer("ret_y_" + id, Double.doubleToRawLongBits(p.getY()));
            data.setTimer("ret_z_" + id, Double.doubleToRawLongBits(p.getZ()));
            target = safeSpot(dest, (int) p.getX(), (int) p.getZ());
        } else if (data.timer("ret_x_" + id, 0L) != 0L) {
            double x = Double.longBitsToDouble(data.timer("ret_x_" + id, 0L));
            double z = Double.longBitsToDouble(data.timer("ret_z_" + id, 0L));
            target = safeSpot(dest, (int) x, (int) z);
        } else {
            BlockPos sp = dest.getSharedSpawnPos();
            target = safeSpot(dest, sp.getX(), sp.getZ());
        }
        p.fallDistance = 0.0F;
        p.teleportTo(dest, target.getX() + 0.5D, target.getY(), target.getZ() + 0.5D, p.getYRot(), p.getXRot());
    }

    /** Procura em espiral um chao seco perto de (x, z). */
    public static BlockPos safeSpot(ServerLevel level, int x, int z) {
        BlockPos first = null;
        for (int r = 0; r <= 64; r += 4) {
            for (int a = 0; a < 8; a++) {
                int px = x + (int) Math.round(Math.cos(a * Math.PI / 4.0D) * r);
                int pz = z + (int) Math.round(Math.sin(a * Math.PI / 4.0D) * r);
                BlockPos top = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, new BlockPos(px, 0, pz));
                if (first == null) {
                    first = top;
                }
                if (level.getFluidState(top.below()).isEmpty()) {
                    return top;
                }
            }
        }
        return first;
    }
}
