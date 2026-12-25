package net.fabricmc.fabric.api.entity;

import com.mojang.authlib.GameProfile;

import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.stats.Stat;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.GameType;

/**
 * Stands in for Fabric API's class of the same name, so the same test file compiles on NeoForge and Forge: a
 * player with nobody behind it. It takes no damage, and whatever is sent to it goes nowhere.
 */
public class FakePlayer extends ServerPlayer {
	public static FakePlayer get(ServerLevel level, GameProfile profile) {
		return new FakePlayer(level, profile);
	}

	private FakePlayer(ServerLevel level, GameProfile profile) {
		super(level.getServer(), level, profile, ClientInformation.createDefault());
		connection = new ServerGamePacketListenerImpl(level.getServer(), new NoConnection(), this,
				CommonListenerCookie.createInitial(profile)) {
			@Override
			public void send(Packet<?> packet) {
			}

			@Override
			public void tick() {
			}
		};
		gameMode.changeGameModeForPlayer(GameType.SURVIVAL); // the test world is a creative one
	}

	@Override
	public void tick() {
	}

	@Override
	public void awardStat(Stat<?> stat, int amount) {
	}

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		return true;
	}

	private static final class NoConnection extends Connection {
		NoConnection() {
			super(PacketFlow.SERVERBOUND);
		}

		@Override
		public void setListener(PacketListener listener) {
		}
	}
}
