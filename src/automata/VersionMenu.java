package automata;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

public final class VersionMenu {

    public enum VersionChoice {
        V1,
        V2,
        EXIT
    }

    private VersionMenu() {
    }

    public static Optional<VersionChoice> parseArgs(String[] args) {
        if (args == null || args.length == 0) {
            return Optional.empty();
        }

        for (String arg : args) {
            switch (arg) {
                case "--v1" -> {
                    return Optional.of(VersionChoice.V1);
                }
                case "--v2" -> {
                    return Optional.of(VersionChoice.V2);
                }
                case "--help", "-h" -> {
                    printHelp();
                    return Optional.of(VersionChoice.EXIT);
                }
                default -> {
                    System.err.println("[Automata] Argumento desconocido: " + arg);
                    printHelp();
                    return Optional.of(VersionChoice.EXIT);
                }
            }
        }

        return Optional.empty();
    }

    public static VersionChoice prompt() throws IOException {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

        while (true) {
            System.out.println();
            System.out.println("=== Automata ===");
            System.out.println("  1) v1 - Pestana activa (CDP, poll 500ms)");
            System.out.println("  2) v2 - Multi-pestana ACTIVE/BACKGROUND/OPEN/CLOSE (CDP)");
            System.out.println("  q) Salir");
            System.out.print("Elige version [1]: ");

            String line = reader.readLine();
            if (line == null || line.isBlank() || line.trim().equals("1")) {
                return VersionChoice.V1;
            }

            String choice = line.trim().toLowerCase();
            switch (choice) {
                case "2" -> {
                    return VersionChoice.V2;
                }
                case "q", "quit", "exit" -> {
                    return VersionChoice.EXIT;
                }
                default -> System.out.println("[Automata] Opcion invalida. Usa 1, 2 o q.");
            }
        }
    }

    private static void printHelp() {
        System.out.println("Uso: java -cp out automata.AutomataApp [--v1 | --v2 | --help]");
        System.out.println("  Sin argumentos: menu interactivo.");
        System.out.println("  --v1  Monitor de pestana activa (version original).");
        System.out.println("  --v2  Monitor multi-pestana con eventos OPEN/CLOSE/ACTIVE/BACKGROUND.");
    }
}
