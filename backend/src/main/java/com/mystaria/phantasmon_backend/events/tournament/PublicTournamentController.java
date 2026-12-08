package com.mystaria.phantasmon_backend.events.tournament;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/**
 * The tournaments read without an account (plan-tournois.md, phase T5), for a community site or a stream overlay:
 * {@code /public/tournaments} lists them, {@code /public/tournaments/<name>} gives one (players, rounds, standings or
 * bracket). The players' UUIDs are left out.
 */
@RestController
public class PublicTournamentController {

	private final TournamentService service;

	public PublicTournamentController(TournamentService service) {
		this.service = service;
	}

	@GetMapping("/public/tournaments")
	public List<TournamentService.View> list() {
		return service.list().stream().map(PublicTournamentController::anonymous).toList();
	}

	@GetMapping("/public/tournaments/{name}")
	public TournamentService.View get(@PathVariable String name) {
		return anonymous(service.get(name));
	}

	private static TournamentService.View anonymous(TournamentService.View view) {
		return new TournamentService.View(view.name(), view.kind(), view.bestOf(), view.formatId(), view.formatName(),
				view.status(), view.startsAt(), view.registrationOpensAt(), view.registrationClosesAt(), view.registrationOpen(),
				view.plannedRounds(), view.currentRound(), view.players().stream()
						.map(p -> new TournamentService.PlayerView(null, p.username(), p.checkedIn(), p.dropped())).toList(),
				view.matches(), view.standings(), view.checkInOpensAt(), view.checkInClosesAt(), view.createdAt(), view.displayName());
	}
}
