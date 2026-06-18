package automata.browser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import automata.platform.cdp.CdpHttpClient;

public class DefaultBrowserLauncher implements BrowserLauncher {

    private static final Pattern EXEC_PATTERN = Pattern.compile("^Exec=(.+)$");
    private int lastDebugPort = -1;

    @Override
    public LaunchResult openDefaultWindowWithTabs(String[] urls) {
        lastDebugPort = -1;
        if (urls == null || urls.length == 0) {
            return new LaunchResult(false, "none", "No hay URLs para abrir.");
        }

        int activePort = CdpHttpClient.findActivePort();
        if (activePort > 0) {
            lastDebugPort = activePort;
            Optional<LaunchResult> attached = openWindowInExistingBrowser(urls);
            if (attached.isPresent()) {
                return attached.get();
            }
        }

        Optional<String> desktopId = readDefaultBrowserDesktopId();
        if (desktopId.isEmpty()) {
            return fallbackXdgOpen(urls, "No se pudo detectar el navegador por defecto.");
        }

        Optional<BrowserProfiles.Profile> profile = BrowserProfiles.profileForDesktopId(desktopId.get());
        if (profile.isPresent()) {
            Optional<LaunchResult> launched = launchWithProfile(profile.get(), urls);
            if (launched.isPresent()) {
                return launched.get();
            }
        }

        Optional<String> execFromDesktop = resolveExecFromDesktopFile(desktopId.get());
        if (execFromDesktop.isPresent()) {
            Optional<LaunchResult> launched = launchWithExecutable(execFromDesktop.get(), urls, desktopId.get());
            if (launched.isPresent()) {
                return launched.get();
            }
        }

        return fallbackXdgOpen(urls, "Navegador no reconocido: " + desktopId.get());
    }

    private Optional<LaunchResult> openWindowInExistingBrowser(String[] urls) {
        Optional<String> desktopId = readDefaultBrowserDesktopId();
        if (desktopId.isEmpty()) {
            return Optional.empty();
        }

        Optional<BrowserProfiles.Profile> profile = BrowserProfiles.profileForDesktopId(desktopId.get());
        if (profile.isPresent()) {
            for (String executable : profile.get().executables()) {
                if (!isExecutableAvailable(executable)) {
                    continue;
                }
                List<String> command = buildWindowOnlyCommand(executable, urls);
                if (launchBrowserProcess(command)) {
                    return Optional.of(new LaunchResult(
                            true,
                            profile.get().displayName(),
                            "Ventana nueva abierta en Chrome existente (CDP puerto " + lastDebugPort + ").",
                            lastDebugPort));
                }
            }
        }

        return Optional.empty();
    }

    private List<String> buildWindowOnlyCommand(String executable, String[] urls) {
        List<String> command = new ArrayList<>();
        command.add(executable);
        appendAutomataProfileFlags(command);
        command.add("--new-window");
        for (String url : urls) {
            command.add(url);
        }
        return command;
    }

    private Optional<LaunchResult> launchWithProfile(BrowserProfiles.Profile profile, String[] urls) {
        for (String executable : profile.executables()) {
            if (!isExecutableAvailable(executable)) {
                continue;
            }

            List<String> command = buildCommand(profile.launchKind(), executable, urls);
            if (launchBrowserProcess(command)) {
                return Optional.of(new LaunchResult(
                        true,
                        profile.displayName(),
                        "Ventana nueva abierta con " + urls.length + " pestañas.",
                        lastDebugPort));
            }
            System.err.println("[Automata] No se pudo lanzar: " + String.join(" ", command));
        }

        return Optional.empty();
    }

    private Optional<LaunchResult> launchWithExecutable(String executable, String[] urls, String desktopId) {
        String binary = sanitizeExecLine(executable);
        if (binary.isBlank()) {
            return Optional.empty();
        }

        BrowserProfiles.LaunchKind kind = guessLaunchKind(desktopId, binary);
        List<String> command = buildCommand(kind, binary, urls);
        if (launchBrowserProcess(command)) {
            return Optional.of(new LaunchResult(
                    true,
                    desktopId,
                    "Ventana nueva abierta con " + urls.length + " pestañas.",
                    lastDebugPort));
        }
        System.err.println("[Automata] No se pudo lanzar: " + String.join(" ", command));

        return Optional.empty();
    }

    private BrowserProfiles.LaunchKind guessLaunchKind(String desktopId, String binary) {
        String combined = (desktopId + " " + binary).toLowerCase(Locale.ROOT);
        if (combined.contains("firefox")) {
            return BrowserProfiles.LaunchKind.FIREFOX;
        }
        return BrowserProfiles.LaunchKind.CHROMIUM;
    }

    private List<String> buildCommand(BrowserProfiles.LaunchKind kind, String executable, String[] urls) {
        List<String> command = new ArrayList<>();
        command.add(executable);

        if (kind == BrowserProfiles.LaunchKind.FIREFOX) {
            command.add("-new-window");
        } else {
            appendChromiumDebugFlags(command);
            command.add("--new-window");
        }

        for (String url : urls) {
            command.add(url);
        }

        return command;
    }

    private void appendChromiumDebugFlags(List<String> command) {
        lastDebugPort = CdpConfig.resolveFreeDebugPort();
        appendAutomataProfileFlags(command);
        command.add("--remote-debugging-port=" + lastDebugPort);
        command.add("--remote-allow-origins=*");
        command.add("--no-first-run");
        command.add("--no-default-browser-check");
    }

    private void appendAutomataProfileFlags(List<String> command) {
        try {
            CdpConfig.ensureProfileDir();
        } catch (IOException e) {
            System.err.println("[Automata] No se pudo preparar el perfil: " + e.getMessage());
        }
        Path userDataDir = CdpConfig.activeUserDataDir();
        command.add("--user-data-dir=" + userDataDir.toAbsolutePath());
        command.add("--profile-directory=" + CdpConfig.activeProfileDirectory());
    }

    private LaunchResult fallbackXdgOpen(String[] urls, String reason) {
        System.err.println("[Automata] Error: " + reason);
        System.err.println("[Automata] No se uso xdg-open porque en Wayland no permite monitorizar pestañas.");
        return new LaunchResult(false, "none", reason);
    }

    private Optional<String> readDefaultBrowserDesktopId() {
        try {
            Process process = new ProcessBuilder("xdg-settings", "get", "default-web-browser")
                    .redirectErrorStream(true)
                    .start();

            boolean finished = process.waitFor(5, TimeUnit.SECONDS);
            if (!finished || process.exitValue() != 0) {
                return Optional.empty();
            }

            String output;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                output = reader.readLine();
            }

            if (output == null || output.isBlank()) {
                return Optional.empty();
            }

            return Optional.of(output.trim());
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }

    private Optional<String> resolveExecFromDesktopFile(String desktopId) {
        List<Path> candidates = List.of(
                Path.of(System.getProperty("user.home"), ".local/share/applications", desktopId),
                Path.of("/usr/share/applications", desktopId),
                Path.of("/usr/local/share/applications", desktopId),
                Path.of("/var/lib/snapd/desktop/applications", desktopId)
        );

        for (Path candidate : candidates) {
            if (!Files.isRegularFile(candidate)) {
                continue;
            }

            try {
                for (String line : Files.readAllLines(candidate, StandardCharsets.UTF_8)) {
                    Matcher matcher = EXEC_PATTERN.matcher(line.trim());
                    if (matcher.matches()) {
                        return Optional.of(matcher.group(1));
                    }
                }
            } catch (IOException ignored) {
                // Try next candidate path.
            }
        }

        return Optional.empty();
    }

    private String sanitizeExecLine(String execLine) {
        String cleaned = execLine
                .replace("env ", "")
                .trim();

        if (cleaned.startsWith("\"")) {
            int end = cleaned.indexOf('"', 1);
            if (end > 0) {
                return cleaned.substring(1, end);
            }
        }

        String[] parts = cleaned.split("\\s+");
        if (parts.length == 0) {
            return "";
        }

        String first = parts[0];
        if (first.startsWith("\"") && first.endsWith("\"") && first.length() > 1) {
            return first.substring(1, first.length() - 1);
        }

        return first;
    }

    private boolean isExecutableAvailable(String executable) {
        if (executable.startsWith("/") && Files.isExecutable(Path.of(executable))) {
            return true;
        }

        for (String dir : System.getenv("PATH").split(":")) {
            Path candidate = Path.of(dir, executable);
            if (Files.isExecutable(candidate)) {
                return true;
            }
        }
        return false;
    }

    private boolean launchBrowserProcess(List<String> command) {
        try {
            System.out.println("[Automata] Lanzando: " + String.join(" ", command));
            Process process = new ProcessBuilder(command)
                    .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                    .start();

            Thread.sleep(500);

            if (process.isAlive()) {
                return true;
            }

            return process.exitValue() == 0;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException e) {
            System.err.println("[Automata] Error al lanzar navegador: " + e.getMessage());
            return false;
        }
    }

    private boolean runCommand(List<String> command) {
        try {
            ProcessBuilder builder = new ProcessBuilder(command)
                    .redirectErrorStream(true);
            Process process = builder.start();

            boolean finished = process.waitFor(15, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return false;
            }

            return process.exitValue() == 0;
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
