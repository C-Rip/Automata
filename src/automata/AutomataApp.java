package automata;

import java.util.List;

import automata.browser.BrowserLauncher;
import automata.browser.CdpConfig;
import automata.browser.ChromiumProfileDiscovery;
import automata.browser.ChromiumUserProfile;
import automata.browser.DefaultBrowserLauncher;
import automata.browser.ProfileSelector;
import automata.browser.SiteTabs;
import automata.matching.SiteMatcher;
import automata.monitor.TabMonitor;
import automata.monitor.TabReader;
import automata.platform.cdp.CdpHttpClient;
import automata.platform.cdp.CdpTabReader;

public class AutomataApp {

    private static final int CDP_READY_ATTEMPTS = 20;
    private static final int CDP_READY_DELAY_MS = 500;

    public static void main(String[] args) throws InterruptedException {
        String[] urls = SiteTabs.DEFAULT_V1;
        SiteMatcher siteMatcher = new SiteMatcher();

        List<ChromiumUserProfile> profiles = ChromiumProfileDiscovery.discoverForDefaultBrowser();
        ChromiumUserProfile selectedProfile = ProfileSelector.select(profiles);
        CdpConfig.setSelectedProfile(selectedProfile);

        BrowserLauncher launcher = new DefaultBrowserLauncher();
        BrowserLauncher.LaunchResult launchResult = launcher.openDefaultWindowWithTabs(urls);

        if (!launchResult.success()) {
            System.err.println("[Automata] Error al abrir el navegador: " + launchResult.message());
            System.exit(1);
        }

        System.out.println("[Automata] " + launchResult.message());
        if (!launchResult.hasDebugPort()) {
            System.err.println("[Automata] Error: el navegador se lanzo sin puerto CDP; no se puede monitorizar en Wayland.");
            System.exit(1);
        }

        System.out.println("[Automata] CDP activo en puerto " + launchResult.debugPort());
        if (!waitForCdp(launchResult.debugPort())) {
            System.err.println("[Automata] Error: CDP no respondio. Chrome 136+ no permite depuracion remota");
            System.err.println("[Automata] en el perfil habitual del navegador; prueba el perfil dedicado de Automata.");
            System.err.println("[Automata] Cierra ventanas del navegador abiertas por Automata y vuelve a ejecutar ./run.sh.");
            System.exit(1);
        }

        TabReader tabReader = new CdpTabReader(launchResult.debugPort(), siteMatcher);
        String detectionMode = "CDP (Chrome DevTools Protocol)";

        TabMonitor monitor = new TabMonitor(tabReader, detectionMode);
        monitor.printBanner(launchResult.browserName(), urls, launchResult.debugPort(), selectedProfile);
        monitor.runForever();
    }

    private static boolean waitForCdp(int debugPort) throws InterruptedException {
        CdpHttpClient client = new CdpHttpClient(debugPort);
        System.out.println("[Automata] Esperando conexion CDP...");

        for (int attempt = 1; attempt <= CDP_READY_ATTEMPTS; attempt++) {
            if (client.isReady()) {
                System.out.println("[Automata] CDP listo en intento " + attempt + ".");
                Thread.sleep(1000);
                return true;
            }
            Thread.sleep(CDP_READY_DELAY_MS);
        }

        return false;
    }
}
