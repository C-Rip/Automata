package automata.monitor;

import automata.core.TabContext;

import java.util.Optional;

public interface TabReader {
    Optional<TabContext> readActiveTab();
}
