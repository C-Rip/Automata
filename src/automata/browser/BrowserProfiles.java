package automata.browser;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

public final class BrowserProfiles {

    public enum LaunchKind {
        FIREFOX,
        CHROMIUM
    }

    public record Profile(String displayName, LaunchKind launchKind, String... executables) {
    }

    private static final Map<String, Profile> DESKTOP_PROFILES = Map.ofEntries(
            Map.entry("firefox.desktop", new Profile("Firefox", LaunchKind.FIREFOX, "firefox")),
            Map.entry("firefox-esr.desktop", new Profile("Firefox ESR", LaunchKind.FIREFOX, "firefox-esr", "firefox")),
            Map.entry("google-chrome.desktop", new Profile("Google Chrome", LaunchKind.CHROMIUM,
                    "google-chrome-stable", "google-chrome", "chrome", "/opt/google/chrome/google-chrome")),
            Map.entry("google-chrome-stable.desktop", new Profile("Google Chrome", LaunchKind.CHROMIUM,
                    "google-chrome-stable", "google-chrome", "chrome", "/opt/google/chrome/google-chrome")),
            Map.entry("chromium.desktop", new Profile("Chromium", LaunchKind.CHROMIUM, "chromium", "chromium-browser")),
            Map.entry("chromium-browser.desktop", new Profile("Chromium", LaunchKind.CHROMIUM, "chromium", "chromium-browser")),
            Map.entry("brave-browser.desktop", new Profile("Brave", LaunchKind.CHROMIUM, "brave-browser", "brave")),
            Map.entry("microsoft-edge.desktop", new Profile("Microsoft Edge", LaunchKind.CHROMIUM,
                    "microsoft-edge", "microsoft-edge-stable")),
            Map.entry("opera.desktop", new Profile("Opera", LaunchKind.CHROMIUM, "opera")),
            Map.entry("vivaldi.desktop", new Profile("Vivaldi", LaunchKind.CHROMIUM, "vivaldi", "vivaldi-stable"))
    );

    private static final Map<String, String> USER_DATA_RELATIVE_DIRS = Map.ofEntries(
            Map.entry("firefox.desktop", ""),
            Map.entry("firefox-esr.desktop", ""),
            Map.entry("google-chrome.desktop", ".config/google-chrome"),
            Map.entry("google-chrome-stable.desktop", ".config/google-chrome"),
            Map.entry("chromium.desktop", ".config/chromium"),
            Map.entry("chromium-browser.desktop", ".config/chromium"),
            Map.entry("brave-browser.desktop", ".config/BraveSoftware/Brave-Browser"),
            Map.entry("microsoft-edge.desktop", ".config/microsoft-edge"),
            Map.entry("opera.desktop", ".config/opera"),
            Map.entry("vivaldi.desktop", ".config/vivaldi")
    );

    private BrowserProfiles() {
    }

    public static Optional<Path> userDataDirForDesktopId(String desktopId) {
        if (desktopId == null || desktopId.isBlank()) {
            return Optional.empty();
        }

        String normalized = desktopId.trim();
        String relative = USER_DATA_RELATIVE_DIRS.get(normalized);
        if (relative == null) {
            String lower = normalized.toLowerCase(Locale.ROOT);
            for (Map.Entry<String, String> entry : USER_DATA_RELATIVE_DIRS.entrySet()) {
                if (lower.contains(entry.getKey().replace(".desktop", ""))) {
                    relative = entry.getValue();
                    break;
                }
            }
        }

        if (relative == null || relative.isBlank()) {
            return Optional.empty();
        }

        return Optional.of(Path.of(System.getProperty("user.home")).resolve(relative));
    }

    public static Optional<Profile> profileForDesktopId(String desktopId) {
        if (desktopId == null || desktopId.isBlank()) {
            return Optional.empty();
        }

        String normalized = desktopId.trim();
        Profile exact = DESKTOP_PROFILES.get(normalized);
        if (exact != null) {
            return Optional.of(exact);
        }

        String lower = normalized.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, Profile> entry : DESKTOP_PROFILES.entrySet()) {
            if (lower.contains(entry.getKey().replace(".desktop", ""))) {
                return Optional.of(entry.getValue());
            }
        }

        return Optional.empty();
    }
}
