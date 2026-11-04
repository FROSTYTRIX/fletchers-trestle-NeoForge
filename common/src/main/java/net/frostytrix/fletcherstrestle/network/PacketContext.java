package net.frostytrix.fletcherstrestle.network;

import net.minecraft.world.entity.player.Player;

/** What a packet handler gets: the player it's from (or, on the client, the local player) and the game thread. */
public interface PacketContext {
    Player player();

    void enqueueWork(Runnable work);
}
