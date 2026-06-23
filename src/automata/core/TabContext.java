package automata.core;

import java.time.Instant;

public record TabContext(
        Site site,
        String windowTitle,
        String windowClass,
        String url,
        boolean browserWindow,
        Instant detectedAt,
        String targetId,
        boolean focused
) {
    public TabContext(Site site, String windowTitle, String windowClass, String url, boolean browserWindow, Instant detectedAt) {
        this(site, windowTitle, windowClass, url, browserWindow, detectedAt, "", false);
    }

    public TabContext(Site site, String windowTitle, String windowClass, boolean browserWindow, Instant detectedAt) {
        this(site, windowTitle, windowClass, "", browserWindow, detectedAt, "", false);
    }
}
