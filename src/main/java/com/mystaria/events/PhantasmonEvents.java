package com.mystaria.events;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ClientModInitializer;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;

import com.mystaria.events.hub.MirrorCapture;
import com.mystaria.events.hub.MirrorCopy;
import com.mystaria.events.hub.MirrorGhosts;

/** Phantasmon Events: add-on of Phantasmon for community events (mirror hubs first). Client only. */
public final class PhantasmonEvents implements ClientModInitializer {

	public static final String MOD_ID = "phantasmon_events";
	private static final Logger LOG = LoggerFactory.getLogger(PhantasmonEvents.class);

	@Override
	public void onInitializeClient() {
		EventsCommands.register();
		com.mystaria.phantasmon.client.api.PhantasmonApi.registerUpdateCheck(MOD_ID, "TrAdrienGit/Phantasmon-Events");
			com.mystaria.events.trahison.Trahison.register();
		com.mystaria.events.tournament.TournamentsPage.register();
		com.mystaria.events.tournament.TournamentAnnouncer.register();
		com.mystaria.events.tournament.TournamentOpponent.register();
		net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback.EVENT.register((graphics, tickCounter) ->
				com.mystaria.events.tournament.TournamentOpponent.render(graphics));
		net.minecraft.client.KeyMapping tournaments = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.registerKeyBinding(
				new net.minecraft.client.KeyMapping("key.phantasmon_events.tournaments", com.mojang.blaze3d.platform.InputConstants.UNKNOWN.getValue(),
						"key.categories.phantasmon_events"));
		// The NPCs' own AI levels (TODO-35, D-41): Phantasmon only knows Cobblemon's.
		com.mystaria.phantasmon.client.api.PhantasmonApi.registerBattleAi("expert", com.mystaria.events.ai.ExpertBattleAI::new);
		// One Reborn AI and its settings (2026-11-20): reborn-<skill>-<hidden|open>-<first|auto>-<noterrain|terrain>;
		// the old "reborn" and "reborn_tweak" still read, should an NPC keep one.
		for (com.mystaria.events.ai.RebornBattleAI.Options options : com.mystaria.events.ai.RebornBattleAI.Options.all()) {
			com.mystaria.phantasmon.client.api.PhantasmonApi.registerBattleAi(options.id(), debug -> new com.mystaria.events.ai.RebornBattleAI(debug, options));
		}
		for (String old : java.util.List.of("reborn", "reborn_tweak")) {
			com.mystaria.events.ai.RebornBattleAI.Options options = com.mystaria.events.ai.RebornBattleAI.Options.parse(old);
			com.mystaria.phantasmon.client.api.PhantasmonApi.registerBattleAi(old, debug -> new com.mystaria.events.ai.RebornBattleAI(debug, options));
		}
		// Reserved battle content (TODO-37): Phantasmon gives it as a reward; Showtime plays it.
		// The League's intros: the first gym leader's, one per gym type, the Elite Four's and the Champion's.
		com.mystaria.events.intro.LeagueIntro.all().forEach(com.mystaria.showtime.api.ShowtimeHooks::registerIntro);
		MirrorCopy.register();
		com.mystaria.events.hub.EventHubsTab.register();
		com.mystaria.events.hub.HubAmbiances.register();
		com.mystaria.events.npc.EventNpcs.register();
		com.mystaria.events.reborn.LeagueReborn.register();
		MirrorGhosts.register();
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (tournaments.consumeClick()) {
				if (client.screen == null && com.mystaria.phantasmon.client.api.PhantasmonApi.requireBackend()) {
					com.mystaria.phantasmon.client.api.PhantasmonApi.openMenu(com.mystaria.events.tournament.TournamentsPage.ID);
				}
			}
			MirrorCapture.tick();
			MirrorGhosts.tick();
			com.mystaria.events.tournament.TournamentOpponent.tick();
			MirrorCopy.tick();
			com.mystaria.events.npc.EventNpcs.tick();
			com.mystaria.events.hub.HubAmbiances.tick();
		});
		ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
			MirrorCapture.onChunkLoad(chunk.getPos());
			MirrorGhosts.onChunkLoad(level, chunk.getPos());
		});
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			MirrorCapture.reset();
			MirrorGhosts.reset();
			com.mystaria.events.tournament.TournamentOpponent.reset();
			MirrorCopy.reset();
			com.mystaria.events.npc.EventNpcs.clear();
		}));
		// Logged out, or cut off for long, without leaving the world (2026-12-10): nothing of Events stays in it.
		com.mystaria.phantasmon.client.api.PhantasmonApi.onBackendLeft(() -> {
			MirrorCapture.reset();
			MirrorGhosts.clear();
			MirrorCopy.reset();
			com.mystaria.events.tournament.TournamentOpponent.reset();
			com.mystaria.events.npc.EventNpcs.endSession();
			com.mystaria.events.hub.HubAmbiances.endSession();
			com.mystaria.events.trahison.net.Link.endSession();
			if (!com.mystaria.phantasmon.client.api.PhantasmonApi.isAuthenticated()) {
				com.mystaria.events.trahison.edit.TrahisonEditor.endSession();
				com.mystaria.events.trahison.edit.RoomEditor.endSession();
			}
		});
		LOG.info("Phantasmon Events loaded");
	}
}
