package kiru.swing.appearance;

import com.google.common.collect.ImmutableList;
import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.RandomAccess;

/** Reusable item layer. A baked model's immutable faces can stay shared until the first edit. */
public final class SharedGeometry<T> extends AbstractList<T> implements RandomAccess {
    public static final int MIN_FACES = 128;
    /** Metadata belongs to the baked model, never to the reusable per-frame layer. */
    public static class Model<T> {
        private final ImmutableList<T> faces;
        public Model(ImmutableList<T> faces) { this.faces = faces; }
        public final ImmutableList<T> faces() { return faces; }
    }

    private List<T> faces = List.of();
    private ArrayList<T> edited;
    private Model<T> model;

    public void prepare(Model<T> next) {
        if (faces.isEmpty()) model = next;
    }

    /** Only expose cached properties when the entire list is still the exact baked source. */
    public Model<T> model() {
        return model != null && model.faces == faces ? model : null;
    }

    @Override public int size() { return faces.size(); }
    @Override public T get(int index) { return faces.get(index); }

    private ArrayList<T> writable() {
        model = null;
        if (faces != edited) {
            if (edited == null) edited = new ArrayList<>();
            edited.addAll(faces);
            faces = edited;
        }
        return edited;
    }

    @Override public boolean addAll(Collection<? extends T> other) {
        if (other.isEmpty()) return false;
        if (faces.isEmpty() && model != null && other == model.faces) {
            faces = model.faces;
        } else if (faces.isEmpty() && other instanceof ImmutableList<?> && other.size() >= MIN_FACES) {
            model = null;
            faces = ImmutableList.copyOf(other);
        } else {
            writable().addAll(other);
        }
        modCount++;
        return true;
    }

    @Override public T set(int index, T value) { return writable().set(index, value); }
    @Override public void add(int index, T value) { writable().add(index, value); modCount++; }
    @Override public T remove(int index) { T previous = writable().remove(index); modCount++; return previous; }
    @Override public void clear() {
        if (edited != null) edited.clear();
        model = null;
        faces = List.of();
        modCount++;
    }
}
