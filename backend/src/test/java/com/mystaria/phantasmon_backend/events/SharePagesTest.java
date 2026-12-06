package com.mystaria.phantasmon_backend.events;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.sun.net.httpserver.HttpServer;

/** The downloads and league pages with and without a share configured. */
class SharePagesTest {

	@Test
	void noShareListsNothingAndLinksAnswerNotFound() {
		DownloadsPageController downloads = new DownloadsPageController("", "hash");

		assertThat(downloads.files().getBody()).isEmpty();
		assertThat(downloads.latest("core").getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
	}

	@Test
	void noShareServesTheLeagueFromTheJar() throws IOException {
		LeaguePageController league = new LeaguePageController("", "hash");

		assertThat(league.data().getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(league.data().getBody()).startsWith("{");
		assertThat(league.icon().getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
	}

	@Test
	void aShareRedirectsToItsNewestFile() throws IOException {
		HttpServer share = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		share.createContext("/api/public/share/hash", exchange -> {
			byte[] body = """
					{"items":[
					{"name":"phantasmon-client-1.0.1.jar","modified":"2026-01-01T00:00:00Z"},
					{"name":"phantasmon-client-1.0.2.jar","modified":"2026-01-02T00:00:00Z"},
					{"name":"phantasmon-events-0.9.0.jar","modified":"2026-01-04T00:00:00Z"},
					{"name":"phantasmon-1.0.2+events-0.9.1.jar","modified":"2026-01-03T00:00:00Z"},
					{"name":"cobblemon-battle-showtime-1.7.0.jar","modified":"2026-01-01T00:00:00Z"},
					{"name":"cobblemon-battle-showtime-resource-pack-1.0.3.zip","modified":"2026-01-05T00:00:00Z"}]}
					""".getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(200, body.length);
			try (OutputStream out = exchange.getResponseBody()) {
				out.write(body);
			}
		});
		share.start();
		try {
			String base = "http://127.0.0.1:" + share.getAddress().getPort();
			DownloadsPageController downloads = new DownloadsPageController(base, "hash");

			assertThat(downloads.latest("core").getHeaders().getLocation())
					.isEqualTo(URI.create(base + "/api/public/dl/hash/phantasmon-client-1.0.2.jar"));
			// "events" is the bundle (Events with Phantasmon inside), never a former Events jar alone.
			assertThat(downloads.latest("events").getHeaders().getLocation())
					.isEqualTo(URI.create(base + "/api/public/dl/hash/phantasmon-1.0.2%2Bevents-0.9.1.jar"));
			assertThat(downloads.files().getBody().get("events").version()).isEqualTo("1.0.2 + Events 0.9.1");
			// Showtime's pack starts like Showtime's jar: each stays its own kind.
			assertThat(downloads.files().getBody().get("showtime").name()).isEqualTo("cobblemon-battle-showtime-1.7.0.jar");
			assertThat(downloads.files().getBody().get("showtime-pack").version()).isEqualTo("1.0.3");
		} finally {
			share.stop(0);
		}
	}
}
