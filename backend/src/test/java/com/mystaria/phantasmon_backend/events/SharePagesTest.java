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
					{"name":"phantasmon-client-1.0.2.jar","modified":"2026-01-02T00:00:00Z"}]}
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
		} finally {
			share.stop(0);
		}
	}
}
