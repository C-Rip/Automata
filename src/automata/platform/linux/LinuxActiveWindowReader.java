package automata.platform.linux;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LinuxActiveWindowReader {

    private static final Pattern WM_CLASS_PATTERN =
            Pattern.compile("WM_CLASS\\(STRING\\)\\s*=\\s*\"([^\"]*)\"(?:,\\s*\"([^\"]*)\")?");

    public record WindowInfo(String title, String windowClass) {
    }

    public Optional<WindowInfo> readActiveWindow() {
        Optional<String> windowId = runCommand("xdotool", "getactivewindow");
        if (windowId.isEmpty()) {
            return Optional.empty();
        }

        String id = windowId.get();
        Optional<String> title = runCommand("xdotool", "getwindowname", id);
        Optional<String> windowClass = readWindowClass(id);

        if (title.isEmpty() && windowClass.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(new WindowInfo(
                title.orElse(""),
                windowClass.orElse("")
        ));
    }

    private Optional<String> readWindowClass(String windowId) {
        Optional<String> fromXprop = readWmClassViaXprop(windowId);
        if (fromXprop.isPresent()) {
            return fromXprop;
        }

        return runCommand("xdotool", "getwindowclassname", windowId);
    }

    private Optional<String> readWmClassViaXprop(String windowId) {
        if (!isCommandAvailable("xprop")) {
            return Optional.empty();
        }

        Optional<String> output = runCommand("xprop", "-id", windowId, "WM_CLASS");
        if (output.isEmpty()) {
            return Optional.empty();
        }

        Matcher matcher = WM_CLASS_PATTERN.matcher(output.get());
        if (!matcher.find()) {
            return Optional.empty();
        }

        String instance = matcher.group(2);
        if (instance != null && !instance.isBlank()) {
            return Optional.of(instance);
        }

        String className = matcher.group(1);
        if (className != null && !className.isBlank()) {
            return Optional.of(className);
        }

        return Optional.empty();
    }

    private boolean isCommandAvailable(String command) {
        for (String dir : System.getenv("PATH").split(":")) {
            if (java.nio.file.Files.isExecutable(java.nio.file.Path.of(dir, command))) {
                return true;
            }
        }
        return false;
    }

    private Optional<String> runCommand(String... command) {
        try {
            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .start();

            boolean finished = process.waitFor(3, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return Optional.empty();
            }

            String output;
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                output = reader.readLine();
            }

            if (process.exitValue() != 0 || output == null) {
                return Optional.empty();
            }

            String trimmed = output.trim();
            if (trimmed.isEmpty() || trimmed.toLowerCase().contains("not found")) {
                return Optional.empty();
            }

            return Optional.of(trimmed);
        } catch (IOException | InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
    }
}
