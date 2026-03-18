package com.elementalx.network;

import com.elementalx.ElementalX;
import com.elementalx.client.DisasterClientHandler;
import com.elementalx.disaster.DisasterManager;
import com.elementalx.disaster.DisasterType;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

public class ModPackets {

    // S2C — Server to Client
    public static final Identifier DISASTER_START  = id("disaster_start");
    public static final Identifier DISASTER_STOP   = id("disaster_stop");

    // C2S — Client to Server
    public static final Identifier C2S_TRIGGER     = id("c2s_trigger");
    public static final Identifier C2S_STOP        = id("c2s_stop");
    public static final Identifier C2S_SET_TIMER   = id("c2s_set_timer");

    private static Identifier id(String name) {
        return new Identifier(ElementalX.MOD_ID, name);
    }

    /** Register server-side packet receivers */
    public static void register() {
        // Client triggers a disaster via Tome/Staff
        ServerPlayNetworking.registerGlobalReceiver(C2S_TRIGGER, (server, player, handler, buf, responseSender) -> {
            String typeName  = buf.readString();
            BlockPos center  = buf.readBlockPos();
            int intensity    = buf.readInt();
            int radius       = buf.readInt();

            server.execute(() -> {
                DisasterType type = DisasterType.fromId(typeName);
                if (type != null && player.hasPermissionLevel(2)) {
                    DisasterManager.INSTANCE.startDisaster(server, type, center, intensity, radius);
                }
            });
        });

        // Client requests stop
        ServerPlayNetworking.registerGlobalReceiver(C2S_STOP, (server, player, handler, buf, responseSender) -> {
            server.execute(() -> {
                if (player.hasPermissionLevel(2)) {
                    DisasterManager.INSTANCE.stopAllDisasters(server);
                }
            });
        });

        // Client sets auto-timer
        ServerPlayNetworking.registerGlobalReceiver(C2S_SET_TIMER, (server, player, handler, buf, responseSender) -> {
            int minutes = buf.readInt();
            server.execute(() -> {
                if (player.hasPermissionLevel(2)) {
                    DisasterManager.INSTANCE.setTimer(minutes * 60 * 20L);
                }
            });
        });
    }

    /** Register client-side packet receivers */
    public static void registerClientReceivers() {
        ClientPlayNetworking.registerGlobalReceiver(DISASTER_START, (client, handler, buf, responseSender) -> {
            String typeName = buf.readString();
            BlockPos center = buf.readBlockPos();
            int intensity   = buf.readInt();

            client.execute(() -> {
                DisasterType type = DisasterType.fromId(typeName);
                if (type != null) {
                    DisasterClientHandler.onDisasterStart(type, center, intensity);
                }
            });
        });

        ClientPlayNetworking.registerGlobalReceiver(DISASTER_STOP, (client, handler, buf, responseSender) -> {
            client.execute(DisasterClientHandler::onDisasterStop);
        });
    }

    /** Send disaster start packet to all players */
    public static void sendDisasterStartToAll(MinecraftServer server, DisasterType type,
                                               BlockPos center, int intensity) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(type.getId());
        buf.writeBlockPos(center);
        buf.writeInt(intensity);

        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(player, DISASTER_START, buf);
        }
    }

    /** Send disaster stop packet to all players */
    public static void sendDisasterStopToAll(MinecraftServer server) {
        PacketByteBuf buf = PacketByteBufs.create();
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            ServerPlayNetworking.send(player, DISASTER_STOP, buf);
        }
    }

    /** Client-side: send trigger to server */
    public static void sendTrigger(DisasterType type, BlockPos center, int intensity, int radius) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeString(type.getId());
        buf.writeBlockPos(center);
        buf.writeInt(intensity);
        buf.writeInt(radius);
        ClientPlayNetworking.send(C2S_TRIGGER, buf);
    }

    /** Client-side: send stop to server */
    public static void sendStop() {
        ClientPlayNetworking.send(C2S_STOP, PacketByteBufs.create());
    }

    /** Client-side: set timer */
    public static void sendSetTimer(int minutes) {
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeInt(minutes);
        ClientPlayNetworking.send(C2S_SET_TIMER, buf);
    }
}
