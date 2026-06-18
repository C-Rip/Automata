package automata.platform.cdp;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class CdpJsonParser {

    private static final Pattern TYPE_PATTERN = Pattern.compile("\"type\"\\s*:\\s*\"([^\"]+)\"");
    private static final Pattern TITLE_PATTERN = Pattern.compile("\"title\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");
    private static final Pattern URL_PATTERN = Pattern.compile("\"url\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");
    private static final Pattern WS_PATTERN =
            Pattern.compile("\"webSocketDebuggerUrl\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");
    private static final Pattern ID_PATTERN = Pattern.compile("\"id\"\\s*:\\s*\"((?:\\\\.|[^\"])*)\"");

    private CdpJsonParser() {
    }

    public static List<CdpTarget> parseTargets(String json) {
        List<CdpTarget> targets = new ArrayList<>();
        if (json == null || json.isBlank()) {
            return targets;
        }

        int depth = 0;
        int start = -1;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '{') {
                if (depth == 0) {
                    start = i;
                }
                depth++;
            } else if (c == '}') {
                depth--;
                if (depth == 0 && start >= 0) {
                    String block = json.substring(start, i + 1);
                    parseBlock(block).ifPresent(targets::add);
                    start = -1;
                }
            }
        }

        return targets;
    }

    private static java.util.Optional<CdpTarget> parseBlock(String block) {
        String type = extract(TYPE_PATTERN, block);
        if (!"page".equals(type)) {
            return java.util.Optional.empty();
        }

        String id = unescape(extract(ID_PATTERN, block));
        String title = unescape(extract(TITLE_PATTERN, block));
        String url = unescape(extract(URL_PATTERN, block));
        String webSocketUrl = unescape(extract(WS_PATTERN, block));

        if (webSocketUrl.isBlank()) {
            return java.util.Optional.empty();
        }

        return java.util.Optional.of(new CdpTarget(id, title, url, webSocketUrl));
    }

    private static String extract(Pattern pattern, String block) {
        Matcher matcher = pattern.matcher(block);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return "";
    }

    private static String unescape(String value) {
        return value
                .replace("\\\"", "\"")
                .replace("\\\\", "\\")
                .replace("\\/", "/");
    }
}
