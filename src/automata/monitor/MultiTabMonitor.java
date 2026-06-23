package automata.monitor;

import automata.browser.ChromiumUserProfile;
import automata.core.Site;
import automata.core.TabContext;
import automata.core.TabEvent;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public class MultiTabMonitor {

    private static final long POLL_INTERVAL_MS = 500;
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm:ss").withZone(ZoneId.systemDefault());

    private final MultiTabReader tabReader;
    private final String detectionMode;
    private final Map<String, TabContext> lastByTargetId = new HashMap<>();
    private boolean firstPoll = true;

    public MultiTabMonitor(MultiTabReader tabReader, String detectionMode) {
        this.tabReader = tabReader;
        this.detectionMode = detectionMode;
    }

    public void printBanner(String browserName, String[] urls, int debugPort, ChromiumUserProfile profile) {
        System.out.println("=== Automata v2 - Monitor multi-pestana ===");
        System.out.println("Navegador: " + browserName);
        System.out.println("Modo deteccion: " + detectionMode);
        System.out.println("Filtro: solo sitios conocidos (WHATSAPP, DISCORD, YOUTUBE)");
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
        System.out.println("Eventos: OPEN, CLOSE, ACTIVE, BACKGROUND");
        System.out.println("Intervalo de poll: " + POLL_INTERVAL_MS + " ms");
        System.out.println("Presiona Ctrl+C para detener.");
        System.out.println("==========================================");
    }

    public void runForever() {
        Runtime.getRuntime().addShutdownHook(new Thread(() ->
                System.out.println("\n[Automata] Monitor v2 detenido.")));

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
        List<TabContext> currentTabs = tabReader.readAllTabs();
        Map<String, TabContext> currentById = new HashMap<>();
        for (TabContext tab : currentTabs) {
            if (tab.targetId() != null && !tab.targetId().isBlank()) {
                currentById.put(tab.targetId(), tab);
            }
        }

        if (firstPoll) {
            for (TabContext tab : currentById.values()) {
                TabEvent event = tab.focused() ? TabEvent.ACTIVE : TabEvent.OPEN;
                printContext(event, tab);
            }
            lastByTargetId.clear();
            lastByTargetId.putAll(currentById);
            firstPoll = false;
            return;
        }

        Set<String> currentIds = currentById.keySet();
        Set<String> lastIds = lastByTargetId.keySet();

        for (String targetId : new HashSet<>(lastIds)) {
            if (!currentIds.contains(targetId)) {
                printContext(TabEvent.CLOSE, lastByTargetId.get(targetId));
            }
        }

        for (Map.Entry<String, TabContext> entry : currentById.entrySet()) {
            String targetId = entry.getKey();
            TabContext current = entry.getValue();
            TabContext previous = lastByTargetId.get(targetId);

            if (previous == null) {
                printContext(TabEvent.OPEN, current);
                continue;
            }

            if (shouldLogChange(previous, current)) {
                TabEvent event = current.focused() ? TabEvent.ACTIVE : TabEvent.BACKGROUND;
                printContext(event, current);
            }
        }

        lastByTargetId.clear();
        lastByTargetId.putAll(currentById);
    }

    private boolean shouldLogChange(TabContext previous, TabContext current) {
        return previous.focused() != current.focused()
                || previous.site() != current.site()
                || !Objects.equals(previous.windowTitle(), current.windowTitle())
                || !Objects.equals(previous.url(), current.url());
    }

    private void printContext(TabEvent event, TabContext context) {
        String time = TIME_FORMAT.format(context.detectedAt());
        String suffix = "";
        if (!context.browserWindow()) {
            suffix = " (non_browser)";
        }

        if (context.url() != null && !context.url().isBlank()) {
            System.out.printf(
                    "[%s] %-10s | %-8s | url=%s | title=%s%s%n",
                    time,
                    event,
                    context.site(),
                    context.url(),
                    blankIfEmpty(context.windowTitle()),
                    suffix
            );
            return;
        }

        System.out.printf(
                "[%s] %-10s | %-8s | class=%s | title=%s%s%n",
                time,
                event,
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
