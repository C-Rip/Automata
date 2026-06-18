package automata.browser;

public interface BrowserLauncher {
    LaunchResult openDefaultWindowWithTabs(String[] urls);

    record LaunchResult(boolean success, String browserName, String message, int debugPort) {
        public LaunchResult(boolean success, String browserName, String message) {
            this(success, browserName, message, -1);
        }

        public boolean hasDebugPort() {
            return debugPort > 0;
        }
    }
}
