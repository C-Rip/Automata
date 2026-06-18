package automata.platform.cdp;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

public class CdpHttpClient {

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();
    private final int debugPort;

    public CdpHttpClient(int debugPort) {
        this.debugPort = debugPort;
    }

    public boolean isReady() {
        try {
            listPageTargets();
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException e) {
            return false;
        }
    }

    public List<CdpTarget> listPageTargets() throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create("http://127.0.0.1:" + debugPort + "/json/list"))
                .timeout(Duration.ofSeconds(2))
                .GET()
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("CDP respondio HTTP " + response.statusCode());
        }

        return CdpJsonParser.parseTargets(response.body());
    }

    public static int findActivePort() {
        for (int port = automata.browser.CdpConfig.DEFAULT_DEBUG_PORT;
             port <= automata.browser.CdpConfig.MAX_DEBUG_PORT;
             port++) {
            if (new CdpHttpClient(port).isReady()) {
                return port;
            }
        }
        return -1;
    }
}
