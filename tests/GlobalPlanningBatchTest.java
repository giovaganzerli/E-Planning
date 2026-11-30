package it.giovaganzerli.planning;

public class GlobalPlanningBatchTest {
    static void check(boolean value, String label) { if (!value) throw new AssertionError(label); }
    public static void main(String[] args) {
        GlobalPlanningBatch<String> week = new GlobalPlanningBatch<>(7);
        int[] arrival = { 6, 2, 0, 5, 1, 4, 3 };
        for (int i = 0; i < arrival.length; i++) {
            check(week.accept(arrival[i], "day-" + arrival[i]), "accept out-of-order response");
            check(week.complete() == (i == 6), "never publish partial week");
        }
        for (int i = 0; i < 7; i++) check(week.day(i).equals("day-" + i), "chronological output");
        check(!week.accept(0, "duplicate") && week.received() == 7, "ignore duplicate callbacks");
        GlobalPlanningBatch<String> old = new GlobalPlanningBatch<>(7);
        old.accept(0, "old"); old.fail();
        check(!old.accept(1, "late") && !old.complete(), "cancelled week cannot accept late response");
        GlobalPlanningBatch<String> next = new GlobalPlanningBatch<>(1);
        next.accept(0, "new");
        check(next.complete() && next.day(0).equals("new"), "new period independent from cancelled week");
        boolean rejected = false;
        try { old.day(0); } catch (IllegalStateException expected) { rejected = true; }
        check(rejected, "failed week cannot publish partial data");
        GlobalPlanningBatch<String> publication = new GlobalPlanningBatch<>(3);
        publication.accept(2, "unavailable");
        publication.accept(0, "published");
        check(!publication.complete(), "known unavailability does not skip other pending days");
        publication.accept(1, "published");
        check(publication.complete() && publication.day(2).equals("unavailable"), "unpublished dates do not fail published days");
        GlobalPlanningBatch<String> refreshed = new GlobalPlanningBatch<>(3);
        for (int i = 0; i < 3; i++) refreshed.accept(i, "published");
        check(refreshed.complete() && refreshed.day(2).equals("published"), "refresh can publish previously unavailable date");
        System.out.println("GlobalPlanningBatch: all tests passed");
    }
}
