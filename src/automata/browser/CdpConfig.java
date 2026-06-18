package automata.browser;

import java.io.IOException;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;

public final class CdpConfig {

    public static final int DEFAULT_DEBUG_PORT = 9222;
    public static final int MAX_DEBUG_PORT = 9232;
    public static final String CHROME_PROFILE_NAME = "Default";

    private static ChromiumUserProfile selectedProfile;

    private CdpConfig() {
    }

    public static void setSelectedProfile(ChromiumUserProfile profile) {
        selectedProfile = profile;
    }

    public static ChromiumUserProfile selectedProfile() {
        if (selectedProfile != null) {
            return selectedProfile;
        }
        return ChromiumProfileDiscovery.automataDedicatedProfile();
    }

    public static Path activeUserDataDir() {
        return selectedProfile().userDataDir();
    }

    public static String activeProfileDirectory() {
        return selectedProfile().profileDirectory();
    }

    /** Perfil dedicado; Chrome 136+ bloquea CDP en ~/.config/google-chrome. */
    public static Path automataChromeUserDataDir() {
        return Path.of(System.getProperty("user.home"), ".local", "share", "automata", "chrome-profile");
    }

    public static void ensureProfileDir() throws IOException {
        ChromiumUserProfile profile = selectedProfile();
        if (profile.dedicatedAutomataProfile()) {
            Files.createDirectories(automataChromeUserDataDir());
        }
    }

    public static int resolveFreeDebugPort() {
        for (int port = DEFAULT_DEBUG_PORT; port <= MAX_DEBUG_PORT; port++) {
            if (isPortFree(port)) {
                return port;
            }
        }
        return DEFAULT_DEBUG_PORT;
    }

    public static boolean automataChromeProfileExists() {
        return Files.isDirectory(automataChromeUserDataDir());
    }

    private static boolean isPortFree(int port) {
        try (ServerSocket socket = new ServerSocket(port)) {
            socket.setReuseAddress(true);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
