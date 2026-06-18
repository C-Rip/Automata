package automata.platform.cdp;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CdpFocusChecker {

    private static final Pattern FOCUS_VALUE_PATTERN =
            Pattern.compile("\"value\"\\s*:\\s*(true|false)");

    private final HttpClient httpClient = HttpClient.newHttpClient();

    public boolean hasFocus(CdpTarget target) {
        AtomicReference<Boolean> focused = new AtomicReference<>(false);
        CompletableFuture<Void> done = new CompletableFuture<>();

        WebSocket.Listener listener = new WebSocket.Listener() {
            private final StringBuilder buffer = new StringBuilder();

            @Override
            public void onOpen(WebSocket webSocket) {
                webSocket.request(1);
                String message = """
                        {"id":1,"method":"Runtime.evaluate","params":{"expression":"document.hasFocus()","returnByValue":true}}
                        """;
                webSocket.sendText(message.trim(), true);
            }

            @Override
            public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                buffer.append(data);
                if (last) {
                    Boolean value = parseFocusValue(buffer.toString());
                    if (value != null) {
                        focused.set(value);
                        done.complete(null);
                    }
                    webSocket.sendClose(WebSocket.NORMAL_CLOSURE, "done");
                }
                webSocket.request(1);
                return null;
            }

            @Override
            public void onError(WebSocket webSocket, Throwable error) {
                done.complete(null);
            }
        };

        try {
            WebSocket webSocket = httpClient.newWebSocketBuilder()
                    .connectTimeout(Duration.ofSeconds(2))
                    .buildAsync(URI.create(target.webSocketDebuggerUrl()), listener)
                    .join();

            done.get(2, TimeUnit.SECONDS);
            webSocket.abort();
        } catch (Exception ignored) {
            return false;
        }

        return Boolean.TRUE.equals(focused.get());
    }

    private Boolean parseFocusValue(String json) {
        Matcher matcher = FOCUS_VALUE_PATTERN.matcher(json);
        if (matcher.find()) {
            return Boolean.parseBoolean(matcher.group(1));
        }
        return null;
    }
}
