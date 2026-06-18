package automata.monitor;

import automata.browser.ChromiumUserProfile;
import automata.core.Site;
import automata.core.TabContext;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import java.util.Optional;

public class TabMonitor {

    private static final long POLL_INTERVAL_MS = 500;
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private final TabReader tabReader;
    private final String detectionMode;
    private TabContext lastContext;

    public TabMonitor(TabReader tabReader, String detectionMode) {
        this.tabReader = tabReader;
        this.detectionMode = detectionMode;
    }

    public void printBanner(String browserName, String[] urls, int debugPort, ChromiumUserProfile profile) {
        System.out.println("=== Automata v1 - Monitor de pestañas ===");
        System.out.println("Navegador: " + browserName);
        System.out.println("Modo deteccion: " + detectionMode);
        if (debugPort > 0) {
            System.out.println("CDP puerto: " + debugPort);
            System.out.println("Perfil: " + profile.summaryLine());
            if (profile.dedicatedAutomataProfile()) {
                System.out.println("Nota: inicia sesion una vez por sitio en este perfil dedicado.");
            }
        }
        System.out.println("URLs abiertas:");
        for (String url : urls) {
            System.out.println("  - " + url);
        }
        System.out.println("Intervalo de poll: " + POLL_INTERVAL_MS + " ms");
        System.out.println("Presiona Ctrl+C para detener.");
        System.out.println("=========================================");
    }

    public void runForever() {
        Runtime.getRuntime().addShutdownHook(new Thread(() ->
                System.out.println("\n[Automata] Monitor detenido.")));

        while (!Thread.currentThread().isInterrupted()) {
            try {
                pollOnce();
                Thread.sleep(POLL_INTERVAL_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    private void pollOnce() {
        Optional<TabContext> contextOptional = tabReader.readActiveTab();
        if (contextOptional.isEmpty()) {
            return;
        }

        TabContext context = contextOptional.get();
        if (shouldLog(context)) {
            printContext(context);
            lastContext = context;
        }
    }

    private boolean shouldLog(TabContext context) {
        if (lastContext == null) {
            return true;
        }

        return lastContext.site() != context.site()
                || !Objects.equals(lastContext.windowTitle(), context.windowTitle())
                || !Objects.equals(lastContext.url(), context.url())
                || lastContext.browserWindow() != context.browserWindow();
    }

    private void printContext(TabContext context) {
        String time = TIME_FORMAT.format(context.detectedAt());
        String suffix = "";
        if (!context.browserWindow()) {
            suffix = " (non_browser)";
        } else if (context.site() == Site.UNKNOWN) {
            suffix = " (browser_unknown_site)";
        }

        if (context.url() != null && !context.url().isBlank()) {
            System.out.printf(
                    "[%s] ACTIVE | %-8s | url=%s | title=%s%s%n",
                    time,
                    context.site(),
                    context.url(),
                    blankIfEmpty(context.windowTitle()),
                    suffix
            );
            return;
        }

        System.out.printf(
                "[%s] ACTIVE | %-8s | class=%s | title=%s%s%n",
                time,
                context.site(),
                blankIfEmpty(context.windowClass()),
                blankIfEmpty(context.windowTitle()),
                suffix
        );
    }

    private String blankIfEmpty(String value) {
        return value == null || value.isBlank() ? "-" : value;
    }
}
