package uphf.astro.modele;

import java.util.Comparator;

public record Position(int x, int y) implements Comparable<Position> {
	private static final Comparator<Position> ORDRE =
			Comparator.comparingInt(Position::x).thenComparingInt(Position::y);

	public int getX() {
		return x;
	}

	public int getY() {
		return y;
	}

	@Override
	public int compareTo(Position autre) {
		return ORDRE.compare(this, autre);
	}

	@Override
	public String toString() {
		return "(" + x + ", " + y + ")";
	}
}
