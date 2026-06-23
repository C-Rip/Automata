package automata;

import automata.browser.ChromiumUserProfile;

public record LaunchSession(
        String browserName,
        String[] urls,
        int debugPort,
        ChromiumUserProfile selectedProfile
) {
}
