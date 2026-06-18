package automata.platform.cdp;

import automata.core.TabContext;
import automata.matching.SiteMatcher;
import automata.monitor.TabReader;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

public class CdpTabReader implements TabReader {

    private final CdpHttpClient httpClient;
    private final CdpFocusChecker focusChecker;
    private final SiteMatcher siteMatcher;

    public CdpTabReader(int debugPort, SiteMatcher siteMatcher) {
        this.httpClient = new CdpHttpClient(debugPort);
        this.focusChecker = new CdpFocusChecker();
        this.siteMatcher = siteMatcher;
    }

    @Override
    public Optional<TabContext> readActiveTab() {
        try {
            List<CdpTarget> targets = httpClient.listPageTargets();
            if (targets.isEmpty()) {
                return Optional.empty();
            }

            for (CdpTarget target : targets) {
                if (focusChecker.hasFocus(target)) {
                    return Optional.of(toContext(target));
                }
            }

            return Optional.of(toContext(targets.get(0)));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private TabContext toContext(CdpTarget target) {
        return siteMatcher.match(target.url(), target.title(), "cdp");
    }
}
