package com.mystaria.phantasmon_backend.events.trahison.game;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Takes a deleted account out of a betrayal game that has ended (D-45): the seat and what happened stay. */
public final class GameAnonymizer {

	private GameAnonymizer() {
	}

	/** A stored game ({@link GameJson}); the UUID is replaced wherever it is written. */
	public static String anonymize(String json, UUID player, UUID anonymous, String anonymousName) {
		Game game = GameJson.read(json);
		anonymize(game, player, anonymous, anonymousName);
		return GameJson.write(game).replace(player.toString(), anonymous.toString());
	}

	static void anonymize(Game game, UUID player, UUID anonymous, String anonymousName) {
		List<String> names = new ArrayList<>(); // as this game knew them: the account may have changed name since
		for (PlayerState seat : game.players) {
			if (player.equals(seat.uuid)) {
				names.add(seat.name);
				seat.uuid = anonymous;
				seat.name = anonymousName;
			}
		}
		rename(game.spectators, names, player, anonymous, anonymousName);
		rename(game.gameMasterNames, names, player, anonymous, anonymousName);
		move(game.gameMasters, player, anonymous);
		move(game.announcing, player, anonymous);
		game.temptations = new Temptations.State(); // the last vote's offer: its text names players
		for (LogEntry entry : game.log) {
			entry.data.replaceAll((key, value) -> clean(value, names, player, anonymous, anonymousName));
		}
	}

	private static void rename(Map<UUID, String> accounts, List<String> names, UUID player, UUID anonymous, String anonymousName) {
		String name = accounts.remove(player);
		if (name != null) {
			names.add(name);
			accounts.put(anonymous, anonymousName);
		}
	}

	private static void move(Set<UUID> accounts, UUID player, UUID anonymous) {
		if (accounts.remove(player)) {
			accounts.add(anonymous);
		}
	}

	private static Object clean(Object value, List<String> names, UUID player, UUID anonymous, String anonymousName) {
		if (value instanceof String text) {
			String out = text.replace(player.toString(), anonymous.toString());
			for (String name : names) {
				if (name != null && !name.isEmpty()) {
					out = out.replaceAll("(?<!\\w)" + Pattern.quote(name) + "(?!\\w)", Matcher.quoteReplacement(anonymousName));
				}
			}
			return out;
		}
		if (player.equals(value)) {
			return anonymous;
		}
		if (value instanceof List<?> list) {
			List<Object> out = new ArrayList<>();
			list.forEach(each -> out.add(clean(each, names, player, anonymous, anonymousName)));
			return out;
		}
		if (value instanceof Map<?, ?> map) {
			Map<Object, Object> out = new LinkedHashMap<>();
			map.forEach((key, each) -> out.put(key, clean(each, names, player, anonymous, anonymousName)));
			return out;
		}
		return value;
	}
}
