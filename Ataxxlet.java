import java.applet.*;
import java.awt.Image;
import java.awt.Graphics;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.Panel;
import java.awt.Canvas;
import java.awt.Container;
import java.awt.Event;
import java.util.StringTokenizer;
import java.awt.TextArea;
import java.awt.Button;


/** Ataxxlet, an applet to play a graphical game of Ataxx.
	Param dim specifies the dimensions of the (square) board, default = 11
	Param ssize specifies the width of the individual squares, default = 40
	Param interactive specifies if a human can play, yes or no.
	Param Player1Pos is a : separated of x,y coords for starting point for 
	  player1
	Param Player2Pos is similar and
	Param BlocksPos is too.
	Param Player1 is the class of player one.
	Param Player2 is the same, if a player is not specified it becomes
	  interactive.
*/
public class Ataxxlet extends Applet
{

	String pos_param_names[] = {"Player1Pos", "Player2Pos", "BlocksPos"};
	String player_param_names[] = {"Player1", "Player2"};
	Class playerClasses[] = new Class[player_param_names.length];

	AtaxxBoard board;
	AtaxxDisplay display;
	AtaxxInterface human = null;
	TextArea messageWindow;

	Thread controller = null;
	boolean paused = false;

	int ssize = 40;
	int dim = 11;
	
	ThreadGroup appletThreadGroup;

	public void init() {
		setLayout(null);

		// I have to keep track of the Applet's thread group so that
		// when a new thread is created in start() is will be in the
		// proper thread group, otherwise calls to Thread.suspend()
		// will result in Security exceptions.  This is nessesary
		// because threads (by default) inherit the current thread's
		// ThreadGroup, this is ok for init() and system generated
		// calls to start() but for calls to start() from action() 
		// (when you click on the reset button) the current thread 
		// (an AWT event thread) is not in the applet's ThreadGroup.
		// This is really (in my opinion) a bug in netscape but the
		// fix is sort of tricky.  What we need is for each applet to
		// have its own event thread, this would also fix the problem
		// that any applet can say "while(true);" in an event handler
		// and lock up the whole java system.
		appletThreadGroup = Thread.currentThread().getThreadGroup();

		String t = getParameter("dim");
		if(t != null)
			dim = Integer.valueOf(t).intValue();

		t = getParameter("ssize");
		if(t != null)
			ssize = Integer.valueOf(t).intValue();

		messageWindow = new TrailingTextArea("Welcome to Ataxxlet...\n", 40, 3);
		add(messageWindow);
		messageWindow.reshape(0, dim * ssize, dim * ssize, 100 - 25); 
		messageWindow.setEditable(false);

		Button resetButton = new Button("Restart");
		add(resetButton);
		resetButton.reshape((dim * ssize - 60) / 2, 
		  dim * ssize + 100 - 21, 60, 20);
		
		display = new AtaxxDisplay(dim, ssize);
		display.reshape(0, 0, dim * ssize, dim * ssize);

		boolean all_computer = true;
		for(int i = 0; i < player_param_names.length; i++) {
			t = getParameter(player_param_names[i]);
			if(t != null)
				try {
					playerClasses[i] = Class.forName(t);
				} catch(Exception e) {
					System.err.println(e);
				}
			if(playerClasses[i] == null)
				all_computer = false;
		  }

		if(!all_computer) {
			human = new AtaxxInterface(messageWindow, display, dim, ssize);
			human.reshape(0, 0, dim * ssize, dim * ssize);
			add(human );
			human.setLayout(null);
		  }

		((human != null) ? (Container)human : (Container)this).add(display);

		System.out.println(
		  "Ataxxlet, written by Paul Buchheit, ptb@po.cwru.edu");
	}

	
	void initBoard() {
		board = new AtaxxBoard(dim, 2);

		String list;

		for(int i = 1; i <= board.blockId; i++) 
			if((list = getParameter(pos_param_names[i - 1])) != null) {
				StringTokenizer t = new StringTokenizer(list, ":");
				while(t.hasMoreTokens()) {
					String coord = t.nextToken();

					int commapos = coord.indexOf(',');
					int x = Integer.valueOf(
					  coord.substring(0, commapos)).intValue();
					int y = Integer.valueOf(
					  coord.substring(commapos + 1)).intValue();

					board.setSpot(x, y, i);
				  }
			  }
	}


	public void start() {
		AtaxxPlayer players[] = new AtaxxPlayer[player_param_names.length];

		for(int i = 0; i < players.length; i++)
			if(playerClasses[i] != null)
				try {
					players[i] = (AtaxxPlayer)playerClasses[i].newInstance();
				} catch(Exception e) {
					System.err.println(e);
					players[i] = human;
				  }
			  else
				players[i] = human;

		initBoard();
		display.setBoard(board);

		controller = new GameControl(appletThreadGroup, 
		  messageWindow, display, board, players);
		controller.start();
	}


	public void stop() {
		if(controller != null) {
			controller.stop();
			controller = null; 
		  }
		board = null;
	}

	
	/** Handles the Restart button */
	public boolean action(Event ev, Object arg) {
		if(ev.target instanceof Button) {
			stop();
			messageWindow.setText("Game Restarted...\n");
			start();
			return(true);
		  }

		return(false);
	}

	// This will only get called if the game is non-interactive
	public boolean mouseDown(Event evt, int x, int y) {
		if(controller != null)
			if(paused) {
				paused = false;
				controller.resume();
			  }
			  else {
				paused = true;
				controller.suspend();
			  }
		return(true);
	}
} 


class TrailingTextArea extends TextArea
{
	TrailingTextArea(String text, int rows, int cols) {
		super(text);
//		super(text, rows, cols);
	}

	public void appendText(String str) {
		super.appendText(str);
		int len = getText().length();
		if(len > 0)		// put it at the end of the last line, before cr
			len--;
		select(len, len);
	}
}


class AtaxxInterface extends Panel implements AtaxxPlayer
{
	AtaxxDisplay display;
	int dim, ssize;

	AtaxxBoard board = null;
	TextArea messageWindow;
	int myid;
	int startx, starty;
	boolean dragging = false;

	Thread controller;
	Move move;

	AtaxxInterface(TextArea mw, AtaxxDisplay display, int dim, int ssize) {
		messageWindow = mw;
		this.display = display;
		this.dim = dim;
		this.ssize = ssize;
	}

	public boolean mouseDown(Event evt, int x, int y) {
		if((board != null) && (board.getSpot(x / ssize, y / ssize) == myid)) {
			startx = x;  starty = y;
			display.grabSpot(x, y);
			dragging = true;
		  }
		  else
			messageWindow.appendText("Wrong blob!\n");

		return(true);
	}

	public boolean mouseDrag(Event evt, int x, int y) {
		if(!dragging)
			return(true);

		display.moveSpot(x, y);
		return(true);
	}


	public boolean mouseUp(Event evt, int x, int y) {
		if(!dragging)
			return(true);
		dragging = false;

		int fx = startx / ssize, fy = starty / ssize;
		int tx = x / ssize, ty = y / ssize;

		if((board != null) && board.isLegalMove(myid, fx, fy, tx, ty)) {
			move = new Move(myid, fx, fy, tx, ty);
			controller.resume();
			board = null;
		  }
		  else {
			display.forgetSpot();
			messageWindow.appendText("Illegal move.\n");
		  }
			
		return(true);
	}


	public Move makeMove(AtaxxBoard b, int id) {
		controller = Thread.currentThread();
		myid = id;
		board = b;

		messageWindow.appendText("Your turn player " + id + ".\n");
		move = null;

		while(move == null)		// aarg
			controller.suspend();

		controller = null;

		Move tmove = move;
		move = null;
		return(tmove);
	}
}


class AtaxxDisplay extends Canvas
{
	Image squares[] = {null, null, null, null};	// Clear, Player 1, 2, Block
	Image boardImage;
	Color colors[] = {Color.red, Color.blue, Color.green};
	AtaxxBoard board = null;

	int dim, ssize;
	int spotSize;

	boolean haveSpot = false;
	int spotx, spoty; 	// real coords, like 122, 37
	int spotnx, spotny;		// spot coords, like 3, 3
	boolean jumping = false;
	Color goodSpotColor, badSpotColor;


	AtaxxDisplay(int d, int s) {
		dim = d;
		ssize = s;
		spotSize = ssize - 2;
	}


	void setBoard(AtaxxBoard b) {
		board = b;
		refresh(0, 0, dim, dim);
	}


	void grabSpot(int x, int y) {
		spotx = x; 
		spoty = y;
		spotnx = x / ssize;
		spotny = y / ssize;
		jumping = false;

		goodSpotColor = new Color(
		  colors[board.getSpot(spotnx, spotny) - 1].getRGB() | 0x1f1f1f);
		badSpotColor = colors[board.getSpot(spotnx, spotny) - 1].darker();

		haveSpot = true;
		refreshCoords(x - spotSize / 2, y - spotSize / 2, spotSize, spotSize);
	}


	void moveSpot(int x, int y) {
		if(!haveSpot)
			return;

		int lastx = spotx, lasty = spoty;
		spotx = x;
		spoty = y;

		int d = spotSize / 2;
		int px = Math.min(lastx, x) - d; 
		int py = Math.min(lasty, y) - d; 
		int w = Math.max(lastx, x) - px + d; 
		int h = Math.max(lasty, y) - py + d;
		refreshCoords(px, py, w, h);

		boolean newjump = 
		  Move.distance(spotnx, spotny, x / ssize, y / ssize) > 1;
		if(newjump != jumping) {
			jumping = newjump;
			refresh(spotnx, spotny, 1, 1);
		  }
	}


	void forgetSpot() {
		if(!haveSpot)
			return;

		haveSpot = false;
		if(jumping) 
			refresh(spotnx, spotny, 1, 1);

		int d = spotSize / 2;
		refreshCoords(spotx - d, spoty - d, spotSize, spotSize);
	}


	void initImages() {
		boardImage = createImage(size().width, size().height);

		for(int i = 0; i < squares.length; i++)
			squares[i] = createImage(ssize, ssize);

		Graphics g = squares[0].getGraphics();
		g.setColor(getBackground());

		g.fill3DRect(0, 0, ssize, ssize, true);

		int space = 3;
		int smallSize = ssize - 2 * space;
		g.setColor(getBackground().darker());
		g.drawArc(space, space, smallSize, smallSize, 45, 180);

		g.setColor(getBackground().brighter());
		g.drawArc(space, space, smallSize, smallSize, 225, 180);

		space = 4;
		smallSize = ssize - 2 * space;
		for(int i = 1; i < 3; i++) {
			g = squares[i].getGraphics();
			g.drawImage(squares[0], 0, 0, this);
			g.setColor(colors[i - 1]);
			g.fillArc(space, space, smallSize, smallSize, 0, 360);
		  }

		g = squares[3].getGraphics();
		g.setColor(getBackground());
		g.fill3DRect(0, 0, ssize, ssize, true);
		g.setColor(colors[2]);
		g.fill3DRect(space, space, smallSize, smallSize, true);
	}


	void updateImage(int bx, int by, int bwidth, int bheight) {
		if(boardImage == null)
			return;

		Graphics g = boardImage.getGraphics();

		int lx = Math.max(bx, 0), ly = Math.max(by, 0);
		int hx = Math.min(bx + bwidth, dim);
		int hy = Math.min(by + bheight, dim);

		for(int i = lx; i < hx; i++)
			for(int j = ly; j < hy; j++)
				g.drawImage(squares[board.getSpot(i, j)], 
				  i * ssize, j * ssize, this);

		if(haveSpot) {
			if(jumping)
				g.drawImage(squares[0], spotnx * ssize, spotny * ssize, this);

			if(board.isLegalMove(spotnx, spotny, spotx / ssize, spoty / ssize))
				g.setColor(goodSpotColor);
			  else
				g.setColor(badSpotColor);

			g.fillArc(spotx - spotSize / 2, spoty - spotSize / 2, 
			  spotSize, spotSize, 0, 360);
		  }
	}


	void refreshCoords(int x, int y, int width, int height) {
		updateImage(x / ssize, y / ssize, 
		  (x % ssize + width + ssize - 1) / ssize, 
		  (y % ssize + height + ssize - 1) / ssize);
		repaint(x, y, width, height);
	}


	void refresh(int bx, int by, int bwidth, int bheight) {
		updateImage(bx, by, bwidth, bheight);
		repaint(bx * ssize, by * ssize, bwidth * ssize, bheight * ssize);
	}
		

	void upDate(Rectangle r) {
		if(haveSpot) {
			haveSpot = false;
			r.add((spotx + ssize / 2) / ssize, (spoty + ssize / 2) / ssize);
			r.add((spotx - ssize / 2) / ssize, (spoty - ssize / 2) / ssize);
		  }

		refresh(r.x, r.y, r.width + 1, r.height + 1);
	}


	public void update(Graphics g) {
		paint(g);
	}


	public void paint(Graphics g) {
		if(board == null) 
			return;

		if(squares[0] == null) {
			initImages();
			updateImage(0, 0, dim, dim);
		  }

		g.drawImage(boardImage, 0, 0, this);
	}
}


class GameControl extends Thread
{
	AtaxxPlayer players[];
	AtaxxDisplay display;
	AtaxxBoard board;
	TextArea messageWindow;

	GameControl(ThreadGroup appletThreadGroup, 
	  TextArea mw, AtaxxDisplay d, AtaxxBoard b, AtaxxPlayer p[]) {
		super(appletThreadGroup, "Ataxx Game Controller");
		messageWindow = mw;
		display = d;
		players = p;
		board = b;
	}
		

	public void run() {
		setPriority(NORM_PRIORITY - 1);
		boolean moveMade;
		Move m;
		Rectangle changeArea = new Rectangle();

		do {
			moveMade = false;

			for(int i = 0; i < players.length; i++) {
				try {
					sleep(150);
				} catch(InterruptedException e) { }

				if(board.possibleMoveExists(i + 1)) {
					m = players[i].makeMove(board, i + 1);
					moveMade = true;
					if(!board.makeMove(m, changeArea))
						System.out.println("Player " + (i + 1) + 
						  "attempted an illegal move.");
					messageWindow.appendText(m + "\n");
					display.upDate(changeArea);
				  }
			  }
		  } while(moveMade);

		messageWindow.appendText(board.scoreString());
		stop();
	}
}

