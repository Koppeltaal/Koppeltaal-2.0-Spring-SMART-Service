package nl.koppeltaal.spring.boot.starter.smartservice.service.fhir;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import nl.koppeltaal.spring.boot.starter.smartservice.configuration.SmartServiceConfiguration;
import nl.koppeltaal.spring.boot.starter.smartservice.response.Oauth2TokenResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class SmartClientCredentialServiceTest {

	private HttpServer server;
	private SmartClientCredentialService client;

	@BeforeEach
	void setUp() throws IOException {
		server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
		var capabilities = mock(FhirCapabilitiesService.class);
		when(capabilities.getTokenUrl()).thenReturn("http://127.0.0.1:" + server.getAddress().getPort() + "/token");
		client = new SmartClientCredentialService(mock(SmartServiceConfiguration.class), null, capabilities, null) {
			@Override
			public String getSmartServiceClientAssertion(String endpoint) {
				return "test-assertion";
			}
		};
	}

	private void respond(int status, String body) {
		server.createContext("/token", exchange -> {
			byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(status, bytes.length);
			try (var stream = exchange.getResponseBody()) {
				stream.write(bytes);
			}
		});
		server.start();
	}

	@AfterEach
	void stop() {
		server.stop(0);
	}

	@Test
	void redactsAccessTokenWhenRenderingTheResponse() {
		var response = new Oauth2TokenResponse();
		response.setAccessToken("fixture-token");
		assertThat(response.toString()).doesNotContain("fixture-token");
	}

	@Test
	void returnsTheTokenWithoutLoggingIt(CapturedOutput output) throws IOException {
		respond(200, "{\"access_token\":\"fixture-token\"}");
		assertThat(client.getAccessToken()).isEqualTo("fixture-token");
		assertThat(output.getAll()).doesNotContain("fixture-token");
	}

	@ParameterizedTest
	@ValueSource(strings = {"null", "{}", "{\"access_token\":\" \"}"})
	void refusesResponsesWithoutAnAccessToken(String body) {
		respond(200, body);
		assertThatThrownBy(client::getAccessToken).isInstanceOf(IOException.class);
	}

	@ParameterizedTest
	@ValueSource(ints = {200, 401, 500})
	void keepsUnusableResponseBodiesOutOfLogsAndExceptions(int status, CapturedOutput output) {
		respond(status, "sensitive-fixture-response");
		assertThatThrownBy(client::getAccessToken)
			.isInstanceOf(IOException.class)
			.hasMessageNotContaining("sensitive-fixture-response")
			.hasNoCause();
		assertThat(output.getAll()).doesNotContain("sensitive-fixture-response");
	}
}
