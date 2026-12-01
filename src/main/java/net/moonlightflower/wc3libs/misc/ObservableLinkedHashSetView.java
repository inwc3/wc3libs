package net.moonlightflower.wc3libs.misc;

import javax.annotation.Nonnull;
import java.util.Iterator;
import java.util.LinkedHashSet;
import java.util.SequencedSet;
import java.util.function.Predicate;

public class ObservableLinkedHashSetView<T, SubType extends T> extends LinkedHashSet<SubType> {
    private final ObservableLinkedHashSet<T> _parent;
    private final Predicate<T> _filter;

    public void onAdd(T val) {

    }

    @Override
    public boolean add(SubType val) {
        return _filter.test(val) && _parent.add(val);
    }

    @Override
    public void addFirst(SubType val) {
        if (!_filter.test(val)) throw new IllegalArgumentException("element does not match the view");
        _parent.addFirst(val);
    }

    @Override
    public void addLast(SubType val) {
        if (!_filter.test(val)) throw new IllegalArgumentException("element does not match the view");
        _parent.addLast(val);
    }

    public void onRemove(T val) {

    }

    @Override
    public boolean remove(Object val) {
        return contains(val) && _parent.remove(val);
    }

    @Override
    public SubType removeFirst() {
        SubType val = getFirst();
        _parent.remove(val);
        return val;
    }

    @Override
    public SubType removeLast() {
        SubType val = getLast();
        _parent.remove(val);
        return val;
    }

    @Override
    public Iterator<SubType> iterator() {
        return ObservableLinkedHashSet.onIteratorRemoval(super.iterator(), this::removeFromParent);
    }

    @Override
    public SequencedSet<SubType> reversed() {
        return ObservableLinkedHashSet.reversedView(this, super.reversed(), this::removeFromParent);
    }

    private void removeFromParent(SubType current) {
        _parent.remove(current);
        onRemove(current);
    }

    public void onClear() {

    }

    @Override
    public void clear() {
        for (Iterator<SubType> iterator = iterator(); iterator.hasNext(); ) {
            iterator.next();
            iterator.remove();
        }
        onClear();
    }

    public ObservableLinkedHashSetView(@Nonnull ObservableLinkedHashSet<T> parent, @Nonnull Predicate<T> filter) {
        _parent = parent;
        _filter = filter;

        for (T val : _parent) {
            if (filter.test(val)) super.add((SubType) val);
        }

        _parent._listeners.add(new ObservableLinkedHashSet.Listener<T>() {
            @Override
            public void onAdd(T val) {
                if (filter.test(val) && ObservableLinkedHashSetView.super.add((SubType) val)) {
                    ObservableLinkedHashSetView.this.onAdd(val);
                }
            }

            @Override
            public void onRemove(T val) {
                if (ObservableLinkedHashSetView.super.remove(val)) ObservableLinkedHashSetView.this.onRemove(val);
            }

            @Override
            public void onPlace(T val, boolean first) {
                if (!filter.test(val)) return;
                boolean added = !contains(val);
                if (first) {
                    ObservableLinkedHashSetView.super.addFirst((SubType) val);
                } else {
                    ObservableLinkedHashSetView.super.addLast((SubType) val);
                }
                if (added) ObservableLinkedHashSetView.this.onAdd(val);
            }

            @Override
            public void clear() {
                ObservableLinkedHashSetView.super.clear();
                onClear();
            }
        });
    }
}
