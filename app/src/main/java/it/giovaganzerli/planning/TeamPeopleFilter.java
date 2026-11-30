package it.giovaganzerli.planning;

import java.util.HashSet;
import java.util.Set;

/** Presentation-only selection, scoped to portal/account/population, never a membership change. */
final class TeamPeopleFilter {
    private String scope = "";
    private Set<String> selected;
    void scope(String value) { if (!scope.equals(value)) { scope = value; all(); } }
    void all() { selected = null; }
    boolean isAll() { return selected == null; }
    boolean includes(String id) { return selected == null || selected.contains(id); }
    int selectedCount() { return selected == null ? 0 : selected.size(); }
    void select(Set<String> available, Set<String> requested) {
        if (requested.isEmpty() || !available.containsAll(requested)) throw new IllegalArgumentException("Selezione non valida");
        selected = requested.equals(available) ? null : new HashSet<>(requested);
    }
}
