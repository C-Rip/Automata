package automata.v1;

import automata.LaunchCoordinator;
import automata.LaunchSession;
import automata.matching.SiteMatcher;
import automata.monitor.TabMonitor;
import automata.monitor.TabReader;
import automata.platform.cdp.CdpTabReader;

public final class AutomataV1Runner {

    private AutomataV1Runner() {
    }

    public static void run() throws InterruptedException {
        LaunchSession session = LaunchCoordinator.launchAndWaitForCdp();
        SiteMatcher siteMatcher = new SiteMatcher();

        TabReader tabReader = new CdpTabReader(session.debugPort(), siteMatcher);
        String detectionMode = "CDP (Chrome DevTools Protocol)";

        TabMonitor monitor = new TabMonitor(tabReader, detectionMode);
        monitor.printBanner(
                session.browserName(),
                session.urls(),
                session.debugPort(),
                session.selectedProfile());
        monitor.runForever();
    }
}
