package it.giovaganzerli.planning;

/** A week is publishable only after every day has arrived, in any order. */
final class GlobalPlanningBatch<T> {
    private final Object[] days;
    private int received;
    private boolean failed;
    GlobalPlanningBatch(int count) {
        if (count < 1 || count > 7) throw new IllegalArgumentException("Intervallo non valido");
        days = new Object[count];
    }
    synchronized boolean accept(int index, T value) {
        if (failed || days[index] != null) return false;
        if (value == null) throw new IllegalArgumentException("Giorno non disponibile");
        days[index] = value; received++; return true;
    }
    synchronized void fail() { failed = true; }
    synchronized boolean complete() { return !failed && received == days.length; }
    synchronized int received() { return received; }
    @SuppressWarnings("unchecked")
    synchronized T day(int index) {
        if (!complete()) throw new IllegalStateException("Planning incompleto");
        return (T) days[index];
    }
}
