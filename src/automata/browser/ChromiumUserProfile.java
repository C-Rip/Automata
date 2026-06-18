package automata.browser;

import java.nio.file.Path;

public record ChromiumUserProfile(
        Path userDataDir,
        String profileDirectory,
        String displayName,
        boolean dedicatedAutomataProfile) {

    public String summaryLine() {
        return displayName + "  [" + userDataDir.resolve(profileDirectory) + "]";
    }
}
