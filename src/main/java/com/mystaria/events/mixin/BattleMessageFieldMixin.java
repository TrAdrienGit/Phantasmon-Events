package com.mystaria.events.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.cobblemon.mod.common.client.net.battle.BattleMessageHandler;
import com.cobblemon.mod.common.net.messages.client.battle.BattleMessagePacket;

import net.minecraft.client.Minecraft;

import com.mystaria.events.reborn.LeagueRebornHud;

/**
 * Battle messages, as every client receives them (host, guest, spectators): League Reborn's field display follows the
 * field changes and the turns in them.
 *
 * <p>Priority 500, like Showtime's hooks here: on a server running Cobblemon Delta, DeltaClient cancels this handler at
 * HEAD (default priority) to show its own battle screen, and injections at HEAD run by increasing priority. At the
 * default priority the field never changed for those players (2026-12-03, Cobblemon Academy).
 */
@Mixin(value = BattleMessageHandler.class, remap = false, priority = 500)
abstract class BattleMessageFieldMixin {

	@Inject(method = "handle", at = @At("HEAD"), remap = false)
	private void phantasmonEvents$field(BattleMessagePacket packet, Minecraft client, CallbackInfo ci) {
		LeagueRebornHud.onMessages(packet.getMessages());
	}
}
