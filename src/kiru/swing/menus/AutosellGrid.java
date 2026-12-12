package kiru.swing.menus;

import kiru.swing.ui.ListScroll;
import net.minecraft.world.inventory.Slot;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Browsing state for this container. A null state selects all sale rules. */
final class AutosellGrid {
    private record Place(ListScroll.Position scroll, Slot first, Slot focused) {}
    private final Map<AutosellRules.State,Place> unfiltered = new HashMap<>();
    private final Map<AutosellRules.State,Place> searchResults = new HashMap<>();
    private List<Slot> slots = List.of();
    private AutosellRules.State filter;
    private String query = "";
    private Slot focused;

    ListScroll.Position update(List<Slot> next, AutosellRules.State nextFilter, String nextQuery, ListScroll.Position position) {
        boolean queryChanged = !query.equals(nextQuery);
        boolean switching = queryChanged || filter != nextFilter;
        if (!switching && slots.equals(next)) return null;

        Slot first = slots.isEmpty() ? null : slots.get(Math.min(position.firstItem(), slots.size()-1));
        Place old = new Place(position, first, focused);
        Place destination = old;
        if (switching) {
            (query.isEmpty() ? unfiltered : searchResults).put(filter, old);
            if (queryChanged) searchResults.clear();
            destination = (nextQuery.isEmpty() ? unfiltered : searchResults).get(nextFilter);
        }
        filter = nextFilter;
        query = nextQuery;
        slots = next;
        focused = destination != null && destination.focused() != null && slots.contains(destination.focused()) ? destination.focused() : null;
        if (destination == null) return new ListScroll.Position(0, 0, false);
        int firstIndex = destination.first() == null ? -1 : slots.indexOf(destination.first());
        var saved = destination.scroll();
        if (!switching && !saved.atEnd() && (firstIndex < 0 || firstIndex == saved.firstItem())) return null;
        return new ListScroll.Position(firstIndex < 0 ? saved.firstItem() : firstIndex, saved.rowFraction(), saved.atEnd());
    }

    Slot focused() { return focused; }
    void focus(Slot slot) { focused = slot; }
    int focusedIndex() { return focused == null ? -1 : slots.indexOf(focused); }
    int size() { return slots.size(); }
    void choose(int index) { focused = slots.get(index); }
}
