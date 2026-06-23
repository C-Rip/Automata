package automata.v2;

import automata.LaunchCoordinator;
import automata.LaunchSession;
import automata.matching.SiteMatcher;
import automata.monitor.MultiTabMonitor;
import automata.monitor.MultiTabReader;
import automata.platform.cdp.CdpTabReader;

public final class AutomataV2Runner {

    private AutomataV2Runner() {
    }

    public static void run() throws InterruptedException {
        LaunchSession session = LaunchCoordinator.launchAndWaitForCdp();
        SiteMatcher siteMatcher = new SiteMatcher();

        MultiTabReader tabReader = new CdpTabReader(session.debugPort(), siteMatcher);
        String detectionMode = "CDP multi-pestana (Chrome DevTools Protocol)";

        MultiTabMonitor monitor = new MultiTabMonitor(tabReader, detectionMode);
        monitor.printBanner(
                session.browserName(),
                session.urls(),
                session.debugPort(),
                session.selectedProfile());
        monitor.runForever();
    }
}
