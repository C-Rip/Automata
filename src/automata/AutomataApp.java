package automata;

import java.util.Optional;

import automata.v1.AutomataV1Runner;
import automata.v2.AutomataV2Runner;

public class AutomataApp {

    public static void main(String[] args) throws Exception {
        Optional<VersionMenu.VersionChoice> argChoice = VersionMenu.parseArgs(args);
        VersionMenu.VersionChoice choice = argChoice.orElseGet(() -> {
            try {
                return VersionMenu.prompt();
            } catch (Exception e) {
                System.err.println("[Automata] Error leyendo entrada: " + e.getMessage());
                return VersionMenu.VersionChoice.EXIT;
            }
        });

        switch (choice) {
            case V1 -> AutomataV1Runner.run();
            case V2 -> AutomataV2Runner.run();
            case EXIT -> {
                // Salida limpia desde menu o --help.
            }
        }
    }
}
