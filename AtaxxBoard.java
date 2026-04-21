// AtaxxBoard.java
// Written By Paul Buchheit, ptb@po.cwru.edu

import java.awt.Rectangle;

/** An actual Ataxx Board, hold the information about the actual state of
	the board.  Also has many helpful funcions such as makeMove.
*/
public class AtaxxBoard 
{
	int board[][];
	int dim, nplayers;
	int blockId, openId = 0;

	AtaxxBoard(int dim, int nplayers) {
		this.dim = dim;
		blockId = nplayers + 1;
		this.nplayers = nplayers;

		board = new int[dim][dim];

		for(int i = 0; i < dim; i++)
			for(int j = 0; j < dim; j++)
				board[i][j] = 0;
	}

	AtaxxBoard(AtaxxBoard b) {
		dim = b.dim;
		nplayers = b.nplayers;
		blockId = b.blockId;

		board = new int[dim][dim];
		for(int i = 0; i < dim; i++)
			System.arraycopy(b.board[i], 0, board[i], 0, dim);
	}


	void setSpot(int x, int y, int val) {
		if(!onBoard(x, y))
			System.err.println("Error, point " + x + "," + y 
			  + " not on board.");
		  else
			board[x][y] = val;
	}


	int getSpot(int x, int y) {
		return(board[x][y]);
	}


	int[] scores() {
		int s[] = new int[nplayers];
	
		for(int i = 0; i < nplayers; i++)
			s[i] = 0;

		for(int x = 0; x < dim; x++) 
			for(int y = 0; y < dim; y++)
				if((board[x][y] > 0) && (board[x][y] < blockId))
					s[board[x][y] - 1] += 1;

		return(s);
	}


	String scoreString() {
		int s[] = scores();
		String t = "";

		for(int i = 0; i < s.length; i++)
			t += "Player " + (i + 1) + " = " + s[i] + "\n";

		return(t);
	}


	boolean onBoard(int x, int y) {
		return((x >= 0) && (y >= 0) && (x < dim) && (y < dim));
	}


	boolean isOpen(int x, int y) {
		return(onBoard(x, y) && (board[x][y] == 0));
	}


	boolean isEnemy(int player, int x, int y) {
		return((board[x][y] != player) && (board[x][y] != openId) 
		  && (board[x][y] != blockId));
	}


	boolean isLegalMove(Move m) {
		return(isLegalMove(m.player, m.fromX, m.fromY, m.toX, m.toY));
	}


	boolean isLegalMove(int fx, int fy, int tx, int ty) {
		return(isLegalMove(board[fx][fy], fx, fy, tx, ty));
	}


	boolean isLegalMove(int player, int fx, int fy, int tx, int ty) {
		if(!isOpen(tx, ty) || !onBoard(fx, fy) || (board[fx][fy] != player)) 
			return(false); 

		return((Math.abs(fx - tx) < 3) && (Math.abs(fy - ty) < 3));
	}


	/** The destination of m is adjacent to a wall */
	boolean goingToWall(Move m) {
		if((m.toX == 0) || (m.toY == 0) 
		  || (m.toX == dim - 1) || (m.toY == dim - 1))
			return(true);
		return(false);
	}


	boolean makeMove(Move m) {
		return(makeMove(m, null));
	}


	boolean makeMove(Move m, Rectangle r) {
		if(!isLegalMove(m))
			return(false);

		board[m.toX][m.toY] = m.player;
		if(r != null)
			r.reshape(m.toX, m.toY, 0, 0);

		if(m.distance() > 1) {
			board[m.fromX][m.fromY] = openId;
			if(r != null)
				r.add(m.fromX, m.fromY);
		  }


		for(int i = -1; i <= 1; i++)
			for(int j = -1; j <= 1; j++)
				if(onBoard(m.toX + i, m.toY + j) 
				  && isEnemy(m.player, m.toX + i, m.toY + j)) {
					board[m.toX + i][m.toY + j] = m.player;
					if(r != null)
						r.add(m.toX + i, m.toY + j);
				  }
		
		return(true);
	}


	/** advance m to the next move, not nessesarily a legal move */
	boolean advanceMove(Move m) {
		int i = m.toX - m.fromX, j = m.toY - m.fromY + 1;

		if(j > 2) {
			j = -2;
			i++;
			if(i > 2) {
				i = -2;
				do {  // Try to give good start, no guarantee though
					m.fromY++;
					if(m.fromY >= dim) {
						m.fromY = 0;
						m.fromX++;
						if(m.fromX >= dim)
							return(false);
					  }
				  } while(board[m.fromX][m.fromY] != m.player);
			  }
		  }
		m.toX = m.fromX + i;
		m.toY = m.fromY + j;
		return(true);
	}


	boolean possibleMoveExists(int player) {
		Move m = new Move(player);
		return(advanceLegalMove(m));
	}


	/** advance m to the next legal move */
	boolean advanceLegalMove(Move m) {
		while(advanceMove(m))
			if(isLegalMove(m))
				return(true);

		return(false);
	}

}
	

