package automata.platform.cdp;

public record CdpTarget(
        String id,
        String title,
        String url,
        String webSocketDebuggerUrl
) {
}
