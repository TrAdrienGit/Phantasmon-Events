package com.mystaria.phantasmon_backend.events;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import com.mystaria.phantasmon_backend.TestcontainersConfiguration;
import com.mystaria.phantasmon_backend.common.ApiException;
import com.mystaria.phantasmon_backend.events.trahison.game.Game;
import com.mystaria.phantasmon_backend.events.trahison.game.GameJson;
import com.mystaria.phantasmon_backend.events.trahison.game.GameService;
import com.mystaria.phantasmon_backend.events.trahison.game.LogEntry;
import com.mystaria.phantasmon_backend.events.trahison.game.Phase;
import com.mystaria.phantasmon_backend.events.trahison.game.PlayerState;
import com.mystaria.phantasmon_backend.events.trahison.game.Settings;
import com.mystaria.phantasmon_backend.player.AccountDeletionService;
import com.mystaria.phantasmon_backend.player.Player;
import com.mystaria.phantasmon_backend.player.PlayerService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** An account's deletion in Events' tables (D-45). */
@Import(TestcontainersConfiguration.class)
// Same properties as the other integration tests: one shared Spring context.
@SpringBootTest(properties = { "phantasmon.logging.enabled=false", "phantasmon.admin.file=build/test-admins.txt" })
@AutoConfigureMockMvc
class EventsPlayerDataEraserIntegrationTest {

	@Autowired
	private AccountDeletionService deletion;

	@Autowired
	private PlayerService playerService;

	@Autowired
	private GameService games;

	@Autowired
	private JdbcTemplate jdbc;

	private final UUID leaver = UUID.randomUUID();
	private final UUID other = UUID.randomUUID();
	private final String leaverName = "Pl" + leaver.toString().substring(0, 8);

	@BeforeEach
	void setUp() {
		playerService.recordConnection(leaver, leaverName);
		playerService.recordConnection(other, "Pl" + other.toString().substring(0, 8));
	}

	private UUID tournament(String status) {
		UUID uuid = UUID.randomUUID();
		jdbc.update("INSERT INTO tournaments (uuid, name, kind, best_of, format_id, status, created_by) VALUES (?, ?, 'SWISS', 1, 'gen9ou', ?, ?)",
				uuid, "t_" + uuid.toString().substring(0, 8), status, leaver);
		for (UUID player : new UUID[] { leaver, other }) {
			jdbc.update("INSERT INTO tournament_players (tournament_uuid, player_uuid, username) VALUES (?, ?, ?)", uuid, player,
					playerService.findById(player).orElseThrow().getLastUsername());
		}
		return uuid;
	}

	private Map<String, Object> entry(UUID tournament) {
		return jdbc.queryForMap("SELECT player_uuid, username, dropped FROM tournament_players WHERE tournament_uuid = ? AND player_uuid <> ?",
				tournament, other);
	}

	@Test
	void tournamentsKeepTheirRoundsUnderAnAnonymousPlayer() {
		UUID open = tournament("REGISTRATION");
		UUID running = tournament("RUNNING");
		UUID finished = tournament("FINISHED");
		UUID match = UUID.randomUUID();
		jdbc.update("INSERT INTO tournament_matches (uuid, tournament_uuid, round, bracket, position, player1_uuid, player2_uuid, winner_uuid, status) VALUES (?, ?, 1, 'SWISS', 0, ?, ?, ?, 'DONE')",
				match, finished, other, leaver, leaver);

		deletion.delete(leaver);

		assertThat(jdbc.queryForObject("SELECT count(*) FROM tournament_players WHERE tournament_uuid = ?", Integer.class, open)).isEqualTo(1);
		assertThat(entry(running)).containsEntry("username", Player.DELETED_NAME).containsEntry("dropped", true);
		assertThat(entry(finished)).containsEntry("username", Player.DELETED_NAME).containsEntry("dropped", false);
		assertThat(jdbc.queryForMap("SELECT player2_uuid, winner_uuid FROM tournament_matches WHERE uuid = ?", match))
				.containsEntry("player2_uuid", entry(finished).get("player_uuid")).containsEntry("winner_uuid", entry(finished).get("player_uuid"));
	}

	@Test
	void endedBetrayalGamesForgetThemAndTheirNotesGo() {
		Game game = new Game();
		game.id = UUID.randomUUID();
		game.hub = "h_" + game.id;
		game.phase = Phase.ENDED;
		game.players.add(new PlayerState(leaver, leaverName));
		game.players.add(new PlayerState(other, leaverName + "x"));
		game.gameMasters.add(leaver);
		game.gameMasterNames.put(leaver, leaverName);
		game.log.add(new LogEntry(java.time.Instant.now(), "said", Map.of("text", "Hello " + leaverName + "!", "who", leaver.toString())));
		jdbc.update("INSERT INTO trahison_games (id, hub, state, ended_at) VALUES (?, ?, ?::jsonb, now())", game.id, game.hub, GameJson.write(game));
		jdbc.update("INSERT INTO trahison_map_notes (game_id, account, notes) VALUES (?, ?, 'mine')", game.id, leaver);

		deletion.delete(leaver);

		String state = jdbc.queryForObject("SELECT state::text FROM trahison_games WHERE id = ?", String.class, game.id);
		Game kept = GameJson.read(state);
		assertThat(state).doesNotContain(leaver.toString());
		assertThat(kept.players.get(0).name).isEqualTo(Player.DELETED_NAME);
		assertThat(kept.players.get(1).name).isEqualTo(leaverName + "x");
		assertThat(kept.log.get(0).data).containsEntry("text", "Hello " + Player.DELETED_NAME + "!");
		assertThat(jdbc.queryForObject("SELECT count(*) FROM trahison_map_notes WHERE account = ?", Integer.class, leaver)).isZero();
	}

	@Test
	void refusedDuringABetrayalGame() {
		String hub = "h_" + UUID.randomUUID();
		Settings settings = new Settings();
		settings.testRoom = "room0"; // D73: a game needs nine rooms in the bank, or a test room
		games.create(hub, settings, 1L);
		games.join(hub, leaver, leaverName);

		assertThatThrownBy(() -> deletion.delete(leaver)).isInstanceOf(ApiException.class)
				.satisfies(ex -> assertThat(((ApiException) ex).getErrorCode()).isEqualTo("ERROR_ACCOUNT_IN_GAME"));
		assertThat(playerService.findById(leaver)).isPresent();

		games.end(hub);
		deletion.delete(leaver);

		assertThat(games.find(hub).players.get(0).name).isEqualTo(Player.DELETED_NAME);
	}
}
