package automata.core;

import java.time.Instant;

public record TabContext(
        Site site,
        String windowTitle,
        String windowClass,
        String url,
        boolean browserWindow,
        Instant detectedAt
) {
    public TabContext(Site site, String windowTitle, String windowClass, boolean browserWindow, Instant detectedAt) {
        this(site, windowTitle, windowClass, "", browserWindow, detectedAt);
    }
}
