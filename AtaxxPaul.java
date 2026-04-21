
public class AtaxxPaul extends Object implements AtaxxPlayer
{
	float goAwayCoef = 0.2f, goNearCoef = 0.2f;

	public AtaxxPaul() { }
	public AtaxxPaul(float away, float near) {
		goAwayCoef = away;
		goNearCoef = near;
	  }

	float good(AtaxxBoard b, Move m) {
		float selfGoNear = 0, selfGoAway = 0, enemyGoNear = 0, score;

		for(int x = -1; x < 2; x++)
			for(int y = -1; y < 2; y++)
				if((x != 0) || (y != 0)) {
					if(b.onBoard(m.toX + x, m.toY + y)) {
						if(b.getSpot(m.toX + x, m.toY + y) == m.player) 
							selfGoNear += 1;
						if(b.isEnemy(m.player, m.toX + x, m.toY + y))
							enemyGoNear += 1;
					  }
					if(b.onBoard(m.fromX + x, m.fromY + y) 
					  && b.getSpot(m.fromX + x, m.fromY + y) == m.player)
						selfGoAway += 1;
				  }

		score = enemyGoNear + goNearCoef * selfGoNear;
		if(m.distance() > 1)
			score -= selfGoAway * goAwayCoef;
		  else
			score += 1;

		if(b.goingToWall(m))
			score += 0.05;

		return(score);
	  }


	public Move makeMove(AtaxxBoard b, int id) {
		Move best = null, m = new Move(id);
		float score, bestscore = -42;

		while(b.advanceLegalMove(m)) {
			score = good(b, m);
			if(score > bestscore) {
				best = new Move(m);
				bestscore = score;
			  }
		  }

		if(best == null)
			System.out.println("Uhoh..");

		return(best);
	  }
}


		
						
		
