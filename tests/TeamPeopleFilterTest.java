package it.giovaganzerli.planning;

import java.util.HashSet;
import java.util.Set;

public class TeamPeopleFilterTest {
    static void check(boolean value, String label) { if (!value) throw new AssertionError(label); }
    public static void main(String[] args) {
        TeamPeopleFilter filter = new TeamPeopleFilter();
        Set<String> roster = Set.of("a", "b", "c");
        filter.scope("EPLANNING:user:team");
        check(filter.isAll() && filter.includes("a") && filter.includes("new"), "default all includes future roster additions");
        HashSet<String> draft = new HashSet<>(Set.of("a", "c"));
        filter.select(roster, draft); draft.clear();
        check(!filter.isAll() && filter.selectedCount() == 2 && filter.includes("a") && !filter.includes("b"), "multiple identifiers, defensive copy");
        filter.scope("EPLANNING:user:team");
        check(!filter.includes("b"), "same population preserves selection while navigating dates");
        filter.scope("EPLANNING:user:store");
        check(filter.isAll(), "changing population restores all");
        filter.select(roster, Set.of("b"));
        filter.scope("EFFIPLAN:user:team");
        check(filter.isAll(), "different portals never reuse collaborator identifiers");
        filter.select(roster, Set.of("b"));
        filter.scope("EFFIPLAN:another-user:team");
        check(filter.isAll(), "different accounts restore all");
        filter.select(roster, roster);
        check(filter.isAll(), "selecting full roster means all");
        boolean rejected = false;
        try { filter.select(roster, Set.of("unknown")); } catch (IllegalArgumentException expected) { rejected = true; }
        check(rejected && filter.isAll(), "unknown identity cannot enter filter");
        rejected = false;
        try { filter.select(roster, Set.of()); } catch (IllegalArgumentException expected) { rejected = true; }
        check(rejected, "empty apply rejected");
        System.out.println("TeamPeopleFilter: all tests passed");
    }
}
