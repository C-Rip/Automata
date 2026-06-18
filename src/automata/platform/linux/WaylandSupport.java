package automata.platform.linux;

public final class WaylandSupport {

    private WaylandSupport() {
    }

    public static boolean isWayland() {
        String sessionType = System.getenv("XDG_SESSION_TYPE");
        return sessionType != null && sessionType.equalsIgnoreCase("wayland");
    }
}
