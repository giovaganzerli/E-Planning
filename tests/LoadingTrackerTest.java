package it.giovaganzerli.planning;

public class LoadingTrackerTest {
    static void check(boolean value, String label) { if (!value) throw new AssertionError(label); }
    public static void main(String[] args) {
        LoadingTracker state = new LoadingTracker();
        check(!state.active(), "idle initially");
        long first = state.begin(1000), second = state.begin(1500);
        check(state.active() && state.elapsedSeconds(4500) == 3, "elapsed from first pending request");
        state.finish(first);
        check(state.active(), "concurrent request keeps spinner active");
        state.finish(first);
        check(state.active(), "duplicate completion ignored");
        state.reset();
        long next = state.begin(5000);
        state.finish(second);
        check(state.active() && state.elapsedSeconds(6000) == 1, "late previous-screen callback cannot hide new load");
        state.finish(next);
        check(!state.active() && state.elapsedSeconds(9000) == 0, "last completion hides spinner");
        System.out.println("LoadingTracker: all tests passed");
    }
}
