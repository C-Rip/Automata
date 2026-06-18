package automata.browser;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class ProfileSelector {

    private ProfileSelector() {
    }

    public static ChromiumUserProfile select(List<ChromiumUserProfile> profiles) {
        if (profiles.isEmpty()) {
            System.out.println("[Automata] No se encontraron perfiles; usando perfil dedicado de Automata.");
            return ChromiumProfileDiscovery.automataDedicatedProfile();
        }

        if (profiles.size() == 1) {
            ChromiumUserProfile only = profiles.get(0);
            System.out.println("[Automata] Perfil unico detectado: " + only.summaryLine());
            return only;
        }

        System.out.println();
        System.out.println("=== Perfiles de navegador detectados ===");
        for (int i = 0; i < profiles.size(); i++) {
            ChromiumUserProfile profile = profiles.get(i);
            String note = profile.dedicatedAutomataProfile()
                    ? " (recomendado para CDP)"
                    : "";
            System.out.printf("  %d) %s%s%n", i + 1, profile.summaryLine(), note);
        }
        System.out.println("========================================");
        System.out.print("Selecciona perfil [1-" + profiles.size() + "] (Enter = 1): ");

        int choice = readChoice(profiles.size());
        ChromiumUserProfile selected = profiles.get(choice - 1);

        if (!selected.dedicatedAutomataProfile()) {
            System.out.println("[Automata] Aviso: Chrome 136+ puede bloquear CDP en perfiles habituales.");
            System.out.println("[Automata] Si CDP falla, elige el perfil dedicado de Automata.");
        }

        System.out.println("[Automata] Perfil seleccionado: " + selected.summaryLine());
        return selected;
    }

    private static int readChoice(int max) {
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(System.in, StandardCharsets.UTF_8))) {
            String line = reader.readLine();
            if (line == null || line.isBlank()) {
                return 1;
            }

            int value = Integer.parseInt(line.trim());
            if (value >= 1 && value <= max) {
                return value;
            }

            System.err.println("[Automata] Seleccion invalida; usando perfil 1.");
            return 1;
        } catch (IOException | NumberFormatException e) {
            System.err.println("[Automata] Entrada invalida; usando perfil 1.");
            return 1;
        }
    }
}
