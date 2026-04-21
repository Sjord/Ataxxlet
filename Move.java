// Move.java
// Written By Paul Buchheit, ptb@po.cwru.edu


/** A move, some player from one place to another.  */
public class Move
{
	public int player, fromX, fromY, toX, toY;

	Move(int p, int fx, int fy, int tx, int ty) {
		player = p;
		fromX = fx;
		fromY = fy;
		toX = tx;
		toY = ty;
	}

	Move(int p) {
		player = p;
		fromX = 0;
		fromY = 0;
		toX = -2;
		toY = -2;
	}

	Move(Move m) {
		player = m.player;
		fromX = m.fromX;
		fromY = m.fromY;
		toX = m.toX;
		toY = m.toY;
	}


	/** The distance between points, not a real distance, an Ataxx distance! */
	static int distance(int fx, int fy, int tx, int ty) {
		return(Math.max(Math.abs(fx - tx), Math.abs(fy - ty)));
	}

	/** The distance between points, not a real distance, an Ataxx distance! */
	int distance() {
		return(distance(fromX, fromY, toX, toY));
	}

	public String toString() {
		return("Player " + player + " moves from " + fromX + ", " + fromY +
		  " to " + toX + ", " + toY);
	}
}

