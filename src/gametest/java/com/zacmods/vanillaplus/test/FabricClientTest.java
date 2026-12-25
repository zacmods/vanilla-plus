package com.zacmods.vanillaplus.test;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;

/** Runs the client test on Fabric when asked to (see loader-tests/client-test.sh). */
public class FabricClientTest implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		if (Boolean.getBoolean("zacs_vanillaplus.clienttest")) {
			ClientTickEvents.END_CLIENT_TICK.register(ClientSmokeTest::tick);
		}
	}
}
