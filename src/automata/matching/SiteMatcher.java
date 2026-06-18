package automata.matching;

import automata.core.Site;
import automata.core.TabContext;

import java.time.Instant;
import java.util.Locale;
import java.util.Set;

public class SiteMatcher {

    private static final Set<String> BROWSER_CLASSES = Set.of(
            "firefox",
            "Firefox",
            "Navigator",
            "google-chrome",
            "Google-chrome",
            "Chromium",
            "chromium",
            "Brave-browser",
            "brave-browser",
            "Microsoft-edge",
            "microsoft-edge",
            "Chrome"
    );

    public TabContext match(String windowTitle, String windowClass) {
        return match("", windowTitle, windowClass);
    }

    public TabContext match(String url, String windowTitle, String windowClass) {
        String title = windowTitle == null ? "" : windowTitle;
        String wmClass = windowClass == null ? "" : windowClass;
        Site site = classify(url, title);
        boolean browserWindow = isBrowserWindow(wmClass) || site != Site.UNKNOWN || "cdp".equalsIgnoreCase(wmClass);

        return new TabContext(site, title, wmClass, url == null ? "" : url, browserWindow, Instant.now());
    }

    public Site classify(String url, String title) {
        Site fromUrl = classifyUrl(url);
        if (fromUrl != Site.UNKNOWN) {
            return fromUrl;
        }
        return classifyTitle(title);
    }

    public boolean isBrowserWindow(String windowClass) {
        if (windowClass == null || windowClass.isBlank()) {
            return false;
        }

        for (String browserClass : BROWSER_CLASSES) {
            if (windowClass.equalsIgnoreCase(browserClass)) {
                return true;
            }
        }

        String lower = windowClass.toLowerCase(Locale.ROOT);
        return lower.contains("chrome")
                || lower.contains("firefox")
                || lower.contains("chromium")
                || lower.contains("brave")
                || lower.contains("edge");
    }

    private Site classifyUrl(String url) {
        if (url == null || url.isBlank()) {
            return Site.UNKNOWN;
        }

        String lower = url.toLowerCase(Locale.ROOT);

        if (lower.contains("web.whatsapp.com") || lower.contains("whatsapp.com")) {
            return Site.WHATSAPP;
        }
        if (lower.contains("discord.com") || lower.contains("discordapp.com")) {
            return Site.DISCORD;
        }
        if (lower.contains("youtube.com") || lower.contains("youtu.be")) {
            return Site.YOUTUBE;
        }

        return Site.UNKNOWN;
    }

    private Site classifyTitle(String title) {
        String lower = title.toLowerCase(Locale.ROOT);

        if (lower.contains("whatsapp")) {
            return Site.WHATSAPP;
        }
        if (lower.contains("discord")) {
            return Site.DISCORD;
        }
        if (lower.contains("youtube")) {
            return Site.YOUTUBE;
        }

        return Site.UNKNOWN;
    }
}
