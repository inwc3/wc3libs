package net.moonlightflower.wc3libs.misc;

import java.util.AbstractSet;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.SequencedSet;
import java.util.Set;
import java.util.function.Consumer;

public class ObservableLinkedHashSet<T> extends LinkedHashSet<T> {
    public interface Listener<T> {
        void onAdd(T val);
        void onRemove(T val);
        void clear();
        default void onPlace(T val, boolean first) {
            onAdd(val);
        }
    }

    protected final Set<Listener<T>> _listeners = new LinkedHashSet<>();

    public void onAdd(T val) {

    }

    @Override
    public boolean add(T val) {
        boolean ret = super.add(val);

        if (ret) {
            onAdd(val);
            for (Listener<T> listener : _listeners) listener.onAdd(val);
        }

        return ret;
    }

    public void onRemove(T val) {

    }

    @Override
    public void addFirst(T val) {
        boolean added = !contains(val);
        super.addFirst(val);
        if (added) onAdd(val);
        for (Listener<T> listener : _listeners) listener.onPlace(val, true);
    }

    @Override
    public void addLast(T val) {
        boolean added = !contains(val);
        super.addLast(val);
        if (added) onAdd(val);
        for (Listener<T> listener : _listeners) listener.onPlace(val, false);
    }

    @Override
    public boolean remove(Object val) {
        if (!super.remove(val)) return false;
        notifyRemoval((T) val);
        return true;
    }

    private void notifyRemoval(T val) {
        onRemove(val);
        for (Listener<T> listener : _listeners) listener.onRemove(val);
    }

    @Override
    public T removeFirst() {
        T val = super.removeFirst();
        notifyRemoval(val);
        return val;
    }

    @Override
    public T removeLast() {
        T val = super.removeLast();
        notifyRemoval(val);
        return val;
    }

    @Override
    public Iterator<T> iterator() {
        return onIteratorRemoval(super.iterator(), this::notifyRemoval);
    }

    @Override
    public SequencedSet<T> reversed() {
        return reversedView(this, super.reversed(), this::notifyRemoval);
    }

    static <E> Iterator<E> onIteratorRemoval(Iterator<E> iterator, Consumer<E> onRemove) {
        return new Iterator<>() {
            private E current;

            @Override
            public boolean hasNext() {
                return iterator.hasNext();
            }

            @Override
            public E next() {
                current = iterator.next();
                return current;
            }

            @Override
            public void remove() {
                iterator.remove();
                onRemove.accept(current);
            }
        };
    }

    static <E> SequencedSet<E> reversedView(LinkedHashSet<E> owner, SequencedSet<E> backing,
                                           Consumer<E> onRemove) {
        class ReverseView extends AbstractSet<E> implements SequencedSet<E> {
            @Override public int size() { return owner.size(); }
            @Override public boolean contains(Object val) { return owner.contains(val); }
            @Override public boolean add(E val) { return owner.add(val); }
            @Override public boolean remove(Object val) { return owner.remove(val); }
            @Override public void clear() { owner.clear(); }
            @Override public void addFirst(E val) { owner.addLast(val); }
            @Override public void addLast(E val) { owner.addFirst(val); }
            @Override public E getFirst() { return owner.getLast(); }
            @Override public E getLast() { return owner.getFirst(); }
            @Override public E removeFirst() { return owner.removeLast(); }
            @Override public E removeLast() { return owner.removeFirst(); }
            @Override public SequencedSet<E> reversed() { return owner; }
            @Override public Iterator<E> iterator() { return onIteratorRemoval(backing.iterator(), onRemove); }
        }
        return new ReverseView();
    }

    public void onClear() {
        for (Listener<T> listener : _listeners) listener.clear();
    }

    @Override
    public void clear() {
        super.clear();

        onClear();
    }
}
