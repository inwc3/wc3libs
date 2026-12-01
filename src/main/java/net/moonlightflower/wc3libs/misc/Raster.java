package net.moonlightflower.wc3libs.misc;

import net.moonlightflower.wc3libs.dataTypes.app.Bounds;
import net.moonlightflower.wc3libs.dataTypes.app.Coords2DF;
import net.moonlightflower.wc3libs.dataTypes.app.Coords2DI;

import javax.annotation.Nonnull;
import java.util.function.BinaryOperator;

public abstract class Raster<T> implements Boundable {
	private Bounds _bounds;

	@Nonnull
	public Bounds getBounds() {
		return _bounds;
	}

	@Nonnull
	@Override
	public Coords2DF getCenter() {
		return _bounds.getCenter();
	}

	@Override
	public float getCenterX() {
		return getCenter().getX().toFloat();
	}

	@Override
	public float getCenterY() {
		return getCenter().getY().toFloat();
	}

	@Nonnull
    @Override
	public Size getSize() {
		return _bounds.getSize();
	}

	@Override
	public int getWidth() {
		return getSize().getWidth();
	}

	@Override
	public int getHeight() {
		return getSize().getHeight();
	}
	
	protected T _cells[];
	
	public abstract void setSize(int cellsCount);
	
	public void setSize(int cellsCount, boolean retainContents) {		
		T[] previous = _cells;
		setSize(cellsCount);
		if (retainContents && previous != null) {
			System.arraycopy(previous, 0, _cells, 0, java.lang.Math.min(previous.length, cellsCount));
		}
	}
	
	public void setBounds(@Nonnull Bounds val, boolean retainContents, boolean retainContentsByPos) {
		T[] previous = _cells;
		Bounds previousBounds = _bounds;
		boolean preservePositions = retainContents && retainContentsByPos;
		setSize(val.getSize().getArea(), retainContents && !preservePositions);
		_bounds = val;

		if (preservePositions && previous != null) {
			forEachOverlappingRow(previousBounds, (destination, source, width) ->
				System.arraycopy(previous, source, _cells, destination, width));
		}
	}
	
	public void setBoundsByWorld(@Nonnull Bounds val, boolean retainContents, boolean retainContentsByPos) {
		val = val.scale(1D / getCellSize());
		
		setBounds(val, retainContents, retainContentsByPos);
	}

	public int getIndexByXY(int x, int y) {
		return (y * getWidth() + x);
	}

	public int size() {
		return _cells.length;
	}
	
	public T get(int index) {
		return _cells[index];
	}
	
	private int coordsToIndex(@Nonnull Coords2DI pos) {
		return (pos.getY() * getWidth() + pos.getX());
	}
	
	public T get(@Nonnull Coords2DI pos) {
		return get(coordsToIndex(pos));
	}
	
	public void set(int index, T val) {
		_cells[index] = val;
	}
	
	public void set(@Nonnull Coords2DI pos, T val) {
		set(coordsToIndex(pos), val);
	}

	@Nonnull
	public Coords2DI worldToLocalCoords(@Nonnull Coords2DF pos) {
		int x = (int) java.lang.Math.floor((pos.getX().toFloat() - gridOriginX(_bounds)) / getCellSize());
		int y = (int) java.lang.Math.floor((pos.getY().toFloat() - gridOriginY(_bounds)) / getCellSize());

		return new Coords2DI(x, y);
	}

	protected boolean usesLowerLeftOrigin() {
		return false;
	}

	private double gridOriginX(Bounds bounds) {
		double x = bounds.getCenter().getX().toFloat();
		return usesLowerLeftOrigin() ? x : x - bounds.getSize().getWidth() * (getCellSize() / 2.0);
	}

	private double gridOriginY(Bounds bounds) {
		double y = bounds.getCenter().getY().toFloat();
		return usesLowerLeftOrigin() ? y : y - bounds.getSize().getHeight() * (getCellSize() / 2.0);
	}
	
	public T getByPos(@Nonnull Coords2DF pos) {
		return get(worldToLocalCoords(pos));
	}
	
	public void setByPos(@Nonnull Coords2DF pos, T val) {
		set(worldToLocalCoords(pos), val);
	}
	
	public void clear() {
		for (int i = 0; i < size(); i++) {
			_cells[i] = null;
		}
	}
	
	public abstract T mergeCellVal(T oldVal, T other);
	
	public void mergeCell(int index, @Nonnull T otherCell) {
		set(index, mergeCellVal(get(index), otherCell));
	}

	public void mergeCells(@Nonnull Raster<T> other) {
		System.arraycopy(other._cells, 0, _cells, 0, other.size());
	}
	
	public void mergeCellsByPos(@Nonnull Raster<T> other, boolean... extra) {
		mergeOverlap(other, this::mergeCellVal);
	}

	protected void mergeOverlap(@Nonnull Raster<T> other, @Nonnull BinaryOperator<T> merge) {
		forEachOverlappingRow(other.getBounds(), (destination, source, width) -> {
			for (int x = 0; x < width; x++) {
				int index = destination + x;
				set(index, merge.apply(get(index), other.get(source + x)));
			}
		});
	}

	@FunctionalInterface
	private interface OverlappingRow {
		void accept(int destination, int source, int width);
	}

	private void forEachOverlappingRow(@Nonnull Bounds source, @Nonnull OverlappingRow row) {
		Size sourceSize = source.getSize();
		long offsetX = java.lang.Math.round((gridOriginX(source) - gridOriginX(_bounds)) / getCellSize());
		long offsetY = java.lang.Math.round((gridOriginY(source) - gridOriginY(_bounds)) / getCellSize());
		if (offsetX <= -sourceSize.getWidth() || offsetX >= getWidth()
			|| offsetY <= -sourceSize.getHeight() || offsetY >= getHeight()) return;
		int startX = (int) java.lang.Math.max(0, offsetX);
		int endX = (int) java.lang.Math.min(getWidth(), offsetX + sourceSize.getWidth());
		if (startX >= endX) return;

		int startY = (int) java.lang.Math.max(0, offsetY);
		int endY = (int) java.lang.Math.min(getHeight(), offsetY + sourceSize.getHeight());
		for (int y = startY; y < endY; y++) {
			row.accept(getIndexByXY(startX, y), (y - (int) offsetY) * sourceSize.getWidth() + startX - (int) offsetX,
				endX - startX);
		}
	}
	
	@Override
	public abstract Raster<T> clone();
	public abstract int getCellSize();
	
	protected Raster(@Nonnull Bounds bounds) {
		_bounds = bounds;
	}
}
