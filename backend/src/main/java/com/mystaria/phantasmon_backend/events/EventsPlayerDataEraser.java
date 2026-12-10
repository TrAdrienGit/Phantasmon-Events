package com.mystaria.phantasmon_backend.events;

import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import com.mystaria.phantasmon_backend.addon.PlayerDataEraser;
import com.mystaria.phantasmon_backend.common.ApiException;
import com.mystaria.phantasmon_backend.events.trahison.game.GameAnonymizer;
import com.mystaria.phantasmon_backend.events.trahison.game.GameService;

/**
 * Events' part of an account's deletion (D-45). Tournaments: a registration goes; once started, the player is dropped
 * and stays in the rounds and standings under the anonymous player. Betrayal game: their map notes go, the games that
 * ended are anonymised; a game under way refuses the deletion (its state is live, with eight other players in it).
 */
@Component
public class EventsPlayerDataEraser implements PlayerDataEraser {

	private final JdbcTemplate jdbc;
	private final GameService games;

	public EventsPlayerDataEraser(JdbcTemplate jdbc, GameService games) {
		this.jdbc = jdbc;
		this.games = games;
	}

	@Override
	public void checkErasable(UUID player) {
		if (games.inUnfinishedGame(player)) {
			throw new ApiException(HttpStatus.CONFLICT, "ERROR_ACCOUNT_IN_GAME", Map.of());
		}
	}

	@Override
	public void erase(UUID player, UUID anonymous, String anonymousName) {
		jdbc.update("""
				DELETE FROM tournament_players p USING tournaments t
				WHERE t.uuid = p.tournament_uuid AND p.player_uuid = ? AND t.status IN ('REGISTRATION', 'CHECK_IN')
				""", player);
		jdbc.update("UPDATE tournament_players SET player_uuid = ?, username = ?, dropped = dropped OR EXISTS ("
				+ "SELECT 1 FROM tournaments t WHERE t.uuid = tournament_uuid AND t.status = 'RUNNING') WHERE player_uuid = ?",
				anonymous, anonymousName, player);
		for (String column : new String[] { "player1_uuid", "player2_uuid", "winner_uuid" }) {
			jdbc.update("UPDATE tournament_matches SET " + column + " = ? WHERE " + column + " = ?", anonymous, player);
		}
		jdbc.update("UPDATE tournament_matches SET edited_by = NULL WHERE edited_by = ?", player);
		jdbc.update("UPDATE event_npcs SET created_by = ? WHERE created_by = ?", anonymous, player);
		for (String table : new String[] { "trahison_layouts", "trahison_rooms", "event_hub_ambiances" }) {
			jdbc.update("UPDATE " + table + " SET updated_by = NULL WHERE updated_by = ?", player);
		}
		jdbc.update("DELETE FROM trahison_map_notes WHERE account = ?", player);
		jdbc.query("SELECT id, state::text FROM trahison_games WHERE state::text LIKE ?",
				(rs, i) -> Map.entry(rs.getObject(1, UUID.class), rs.getString(2)), "%" + player + "%")
				.forEach(row -> jdbc.update("UPDATE trahison_games SET state = ?::jsonb WHERE id = ?",
						GameAnonymizer.anonymize(row.getValue(), player, anonymous, anonymousName), row.getKey()));
		games.anonymizeEnded(player, anonymous, anonymousName);
	}
}
