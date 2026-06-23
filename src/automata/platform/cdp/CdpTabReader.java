package automata.platform.cdp;

import automata.core.Site;
import automata.core.TabContext;
import automata.matching.SiteMatcher;
import automata.monitor.MultiTabReader;
import automata.monitor.TabReader;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CdpTabReader implements TabReader, MultiTabReader {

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
                    return Optional.of(toContext(target, false));
                }
            }

            return Optional.of(toContext(targets.get(0), false));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    @Override
    public List<TabContext> readAllTabs() {
        try {
            List<CdpTarget> targets = httpClient.listPageTargets();
            List<TabContext> result = new ArrayList<>();

            for (CdpTarget target : targets) {
                boolean focused = focusChecker.hasFocus(target);
                TabContext context = toContext(target, focused);
                if (context.site() != Site.UNKNOWN) {
                    result.add(context);
                }
            }

            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return List.of();
        } catch (IOException e) {
            return List.of();
        }
    }

    private TabContext toContext(CdpTarget target, boolean focused) {
        TabContext base = siteMatcher.match(target.url(), target.title(), "cdp");
        return new TabContext(
                base.site(),
                base.windowTitle(),
                base.windowClass(),
                base.url(),
                base.browserWindow(),
                base.detectedAt(),
                target.id(),
                focused
        );
    }
}
