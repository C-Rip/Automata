package automata.browser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChromiumProfileDiscovery {

    private static final Set<String> SKIP_DIRECTORIES = Set.of(
            "System Profile",
            "Guest Profile",
            "Crash Reports",
            "ShaderCache",
            "GrShaderCache",
            "GPUCache",
            "Dictionaries",
            "NativeMessagingHosts",
            "component_crx_cache",
            "extensions_crx_cache"
    );

    private static final Pattern PROFILE_NAME_PATTERN = Pattern.compile(
            "\"name\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");

    private ChromiumProfileDiscovery() {
    }

    public static List<ChromiumUserProfile> discoverForDefaultBrowser() {
        List<ChromiumUserProfile> profiles = new ArrayList<>();

        Optional<Path> browserUserDataDir = readDefaultBrowserDesktopId()
                .flatMap(BrowserProfiles::userDataDirForDesktopId);

        browserUserDataDir.ifPresent(dir -> profiles.addAll(discoverInUserDataDir(dir)));

        ChromiumUserProfile automataProfile = automataDedicatedProfile();
        if (profiles.stream().noneMatch(p -> p.userDataDir().equals(automataProfile.userDataDir())
                && p.profileDirectory().equals(automataProfile.profileDirectory()))) {
            profiles.add(automataProfile);
        }

        return profiles;
    }

    public static ChromiumUserProfile automataDedicatedProfile() {
        return new ChromiumUserProfile(
                CdpConfig.automataChromeUserDataDir(),
                CdpConfig.CHROME_PROFILE_NAME,
                "Automata (perfil dedicado CDP)",
                true);
    }

    public static List<ChromiumUserProfile> discoverInUserDataDir(Path userDataDir) {
        List<ChromiumUserProfile> profiles = new ArrayList<>();
        if (userDataDir == null || !Files.isDirectory(userDataDir)) {
            return profiles;
        }

        Map<String, String> namesFromLocalState = readProfileNamesFromLocalState(userDataDir);

        try (var stream = Files.list(userDataDir)) {
            stream.filter(Files::isDirectory)
                    .map(path -> path.getFileName().toString())
                    .filter(dirName -> !SKIP_DIRECTORIES.contains(dirName))
                    .filter(dirName -> Files.isRegularFile(userDataDir.resolve(dirName).resolve("Preferences")))
                    .sorted(String::compareToIgnoreCase)
                    .forEach(dirName -> {
                        String displayName = namesFromLocalState.getOrDefault(dirName, dirName);
                        profiles.add(new ChromiumUserProfile(userDataDir, dirName, displayName, false));
                    });
        } catch (IOException e) {
            System.err.println("[Automata] No se pudieron listar perfiles en " + userDataDir + ": "
                    + e.getMessage());
        }

        return profiles;
    }

    private static Map<String, String> readProfileNamesFromLocalState(Path userDataDir) {
        Map<String, String> names = new LinkedHashMap<>();
        Path localState = userDataDir.resolve("Local State");
        if (!Files.isRegularFile(localState)) {
            return names;
        }

        try {
            String content = Files.readString(localState, StandardCharsets.UTF_8);
            int infoCacheStart = content.indexOf("\"info_cache\"");
            if (infoCacheStart < 0) {
                return names;
            }

            int braceStart = content.indexOf('{', infoCacheStart);
            if (braceStart < 0) {
                return names;
            }

            int depth = 0;
            int infoCacheEnd = -1;
            for (int i = braceStart; i < content.length(); i++) {
                char c = content.charAt(i);
                if (c == '{') {
                    depth++;
                } else if (c == '}') {
                    depth--;
                    if (depth == 0) {
                        infoCacheEnd = i;
                        break;
                    }
                }
            }

            if (infoCacheEnd <= braceStart) {
                return names;
            }

            String infoCacheBlock = content.substring(braceStart + 1, infoCacheEnd);
            parseInfoCacheEntries(infoCacheBlock, names);
        } catch (IOException e) {
            System.err.println("[Automata] No se pudo leer Local State: " + e.getMessage());
        }

        return names;
    }

    private static void parseInfoCacheEntries(String infoCacheBlock, Map<String, String> names) {
        int depth = 0;
        int entryStart = -1;
        String currentDir = null;

        for (int i = 0; i < infoCacheBlock.length(); i++) {
            char c = infoCacheBlock.charAt(i);

            if (c == '"' && depth == 0) {
                int keyEnd = infoCacheBlock.indexOf('"', i + 1);
                if (keyEnd > i) {
                    currentDir = unescapeJson(infoCacheBlock.substring(i + 1, keyEnd));
                    i = keyEnd;
                }
                continue;
            }

            if (c == '{') {
                if (depth == 0 && currentDir != null) {
                    entryStart = i;
                }
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && entryStart >= 0 && currentDir != null) {
                    String entry = infoCacheBlock.substring(entryStart, i + 1);
                    Matcher matcher = PROFILE_NAME_PATTERN.matcher(entry);
                    if (matcher.find()) {
                        names.put(currentDir, unescapeJson(matcher.group(1)));
                    }
                    currentDir = null;
                    entryStart = -1;
                }
            }
        }
    }

    private static String unescapeJson(String value) {
        return value
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\/", "/");
    }

    private static Optional<String> readDefaultBrowserDesktopId() {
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
}
