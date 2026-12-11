package kiru.swing.hud;

import kiru.swing.stats.SessionBook;

final class SessionDropPager {
    private static final long DWELL = 6_000_000_000L;
    private SessionBook.Session session;
    private boolean cycling;
    private int page;
    private long started;

    int current(SessionBook.Session active, int pages, long now) {
        if (active != session || pages <= 1 || !cycling) {
            session = active;
            page = 0;
            started = now;
        } else if (page >= pages) {
            page = pages - 1;
            started = now;
        } else if (now - started >= DWELL) {
            page = (page + 1) % pages;
            started = now;
        }
        cycling = pages > 1;
        return page;
    }
}
