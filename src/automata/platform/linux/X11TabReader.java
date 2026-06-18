package automata.platform.linux;

import automata.core.TabContext;
import automata.matching.SiteMatcher;
import automata.monitor.TabReader;

import java.util.Optional;

public class X11TabReader implements TabReader {

    private final LinuxActiveWindowReader windowReader;
    private final SiteMatcher siteMatcher;

    public X11TabReader(LinuxActiveWindowReader windowReader, SiteMatcher siteMatcher) {
        this.windowReader = windowReader;
        this.siteMatcher = siteMatcher;
    }

    @Override
    public Optional<TabContext> readActiveTab() {
        Optional<LinuxActiveWindowReader.WindowInfo> windowInfo = windowReader.readActiveWindow();
        if (windowInfo.isEmpty()) {
            return Optional.empty();
        }

        return Optional.of(siteMatcher.match(
                windowInfo.get().title(),
                windowInfo.get().windowClass()
        ));
    }
}
