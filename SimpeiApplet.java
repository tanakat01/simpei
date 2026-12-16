import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.io.*;
import java.net.*;

class Color{
    static final Color RED=new Color(0);
    static final Color EMPTY=new Color(1);
    static final Color BLUE=new Color(2);
    static final Color EDGE=new Color(3);
    int val;
    Color(int val){
	this.val=val;
    }
    static Color fromString(String s){
	if(s.equals("+")) return RED;
	else if(s.equals("-")) return BLUE;
	else return EMPTY;
    }
    Color alt(){
      //	assert(0<=this.val && this.val<=2);
	return new Color(2-val);
    }
    boolean equals(Color c){
	return val==c.val;
    }
    public String toString(){
	switch(val){
	case 0: return "+";
	case 1: return ".";
	case 2: return "-";
	default: return "#";
	}
    }
    String kStr(){
	switch(val){
	case 0: return "赤";
	case 2: return "青";
	}
	return "";
    }
}

class Pos2IndexTable{
    static int index[][]=new int[8][25];
    static int getIndex(int type,Position pos){
	return index[type][pos.val];
    }
    static int getIndex(Position pos){
	return index[0][pos.val];
    }
    static void rot90(int src[],int o1,int dst[],int o2,int size){
	for(int y=0;y<size;y++)
	    for(int x=0;x<size;x++)
		dst[y*size+x+o2]=src[x*size+(size-1-y)+o1];
    }
    static void rot90(int src[],int dst[]){
	rot90(src,Board.H_INDEX,dst,Board.H_INDEX,Board.H_SIZE);
	rot90(src,Board.L_INDEX,dst,Board.L_INDEX,Board.L_SIZE);
    }
    static void revVert(int src[],int o1,int dst[],int o2,int size){
	for(int y=0;y<size;y++)
	    for(int x=0;x<size;x++)
		dst[y*size+x+o2]=src[(size-1-y)*size+x+o1];
    }
    static void revVert(int src[],int dst[]){
	revVert(src,Board.H_INDEX,dst,Board.H_INDEX,Board.H_SIZE);
	revVert(src,Board.L_INDEX,dst,Board.L_INDEX,Board.L_SIZE);
    }
    
    static {
	int i=0;
	for(int y=0;y<Board.H_SIZE;y++)
	    for(int x=0;x<Board.H_SIZE;x++)
		index[0][i++]=y*Board.WIDTH+x+Board.H_START;
	//	assert(i==Board.L_INDEX);
	for(int y=0;y<Board.L_SIZE;y++)
	    for(int x=0;x<Board.L_SIZE;x++)
		index[0][i++]=y*Board.WIDTH+x+Board.L_START;
	//	assert(i==25);
	rot90(index[0],index[1]);
	rot90(index[1],index[2]);
	rot90(index[2],index[3]);
	revVert(index[3],index[4]);
	rot90(index[4],index[5]);
	rot90(index[5],index[6]);
	rot90(index[6],index[7]);
    }
}
class Position{
    int val;
    Position(int val){
	this.val=val;
    }
    int getIndex(){
	return Pos2IndexTable.getIndex(this);
    }
    int getIndex(int type){
	return Pos2IndexTable.getIndex(type,this);
    }
    public String toString(){
	return "Position(" + val + ")";
    }
}

class PackedBoard{
    static final PackedBoard INVALID=new PackedBoard(0);

    static int rnds[]={
	13544,
	232952,
	404590,
	340293,
	343180,
	61445,
	319893,
	439120,
	35675,
	247217,
	467116,
	345073,
	286692,
	179710,
	520709,
	254807,
	400285,
	38504,
	65493,
	57363,
	178083,
	384764,
	149309,
	311269,
	105882,
    };
    long val;
    PackedBoard(long direct){
	val=direct;
    }
    PackedBoard(int rot){
	val=rot;
    }
    boolean equals(PackedBoard packed){
	return val==packed.val;
    }
    void set(int i,Color c){
	val|=(long)(c.val)<<(i*2+3);
    }
    Color get(int i){
	return new Color((int)((val>>(i*2+3))&3));
    }
    static PackedBoard min(PackedBoard a,PackedBoard b){
	if(a.val<b.val) return a;
	else return b;
    }
    boolean isInvalid(){
	return val==0;
    }
    PackedBoard makeCanonical(){
	return new PackedBoard(val& ~7);
    }
    PackedBoard revColor(){
	Board b=new Board(this);
	return b.packRev();
    }
    public String toString(){
	return "Packed\n"+new Board(this).toString();
    }
    String dump(){
	return Long.toHexString(val);
    }
    int rotIndex(){
	return (int)(val&7l);
    }
    int hash(){
	int ret=0;
	for(int i=0;i<25;i++)
	    ret+=get(i).val*rnds[i];
	return ret&0x7ffff;
    }
}

class Board{
    static final int WIDTH=9;
    static final int HEIGHT=6;
    static final int SIZE=WIDTH*HEIGHT;
    static final int RIGHT=1;
    static final int LEFT=-RIGHT;
    static final int DOWN=WIDTH;
    static final int UP= -DOWN;
    static final int RIGHTDOWN=5;
    static final int H_START=RIGHT+DOWN;
    static final int H_SIZE=4;
    static final int H_INDEX=0;
    static final int L_START=H_START+RIGHTDOWN;
    static final int L_SIZE=3;
    static final int L_INDEX=16;
    Color board[]=new Color[SIZE];
    void init(){
	for(int i=0;i<SIZE;i++)
	    board[i]=Color.EDGE;
	for(int j=0;j<25;j++)
	    board[new Position(j).getIndex()]=Color.EMPTY;
    }
    int flip(int i,int offset){
	int i1;
	for(i1=i+offset;board[i1].equals(Color.BLUE);i1+=offset);
	if(!board[i1].equals(Color.RED)) return 0;
	int ret=0;
	for(i1=i+offset;board[i1].equals(Color.BLUE);i1+=offset){
	    board[i1]=Color.EMPTY;
	    ret++;
	}
	return ret;
    }
    Board(){
	init();
    }
    Board(Board b){
	init();
	for(int j=0;j<25;j++){
	    Position pos=new Position(j);
	    board[pos.getIndex()]=b.board[pos.getIndex()];
	}
    }
    Board(String s){
	String ss[]=s.split("\\s\\s*");
	//	assert(ss.length==25);
	int i=0;
	for(int y=0;y<3;y++){
	    for(int x=0;x<4;x++) board[new Position(y*4+x).getIndex()]=Color.fromString(ss[i++]);
	    for(int x=0;x<3;x++) board[new Position(16+y*3+x).getIndex()]=Color.fromString(ss[i++]);
	}
	for(int x=0;x<4;x++) board[new Position(3*4+x).getIndex()]=Color.fromString(ss[i++]);
    }
    void init(PackedBoard v){
	init();
	for(int j=0;j<25;j++){
	    board[new Position(j).getIndex(v.rotIndex())]=v.get(j);
	}
    }
    Board(PackedBoard v){
	init(v);
    }
    Color get(Position pos){
	return board[pos.getIndex()];
    }
    Color get(int type,Position pos){
	return board[pos.getIndex(type)];
    }
    void set(Position pos,Color c){
	board[pos.getIndex()]=c;
    }
    int nStones(){
	int ret=0;
	for(int i=0;i<25;i++){
	    if(!get(new Position(i)).equals(Color.EMPTY)) ret++;
	}
	return ret;
    }
    int nStones(Color c){
	int ret=0;
	for(int i=0;i<25;i++){
	    if(get(new Position(i)).equals(c)) ret++;
	}
	return ret;
    }
    void revColor(){
	for(int i=0;i<25;i++){
	    Position pos=new Position(i);
	    set(pos,get(pos).alt());
	}
    }
    int count(int i,int offset) 
    {
	int count=0;
	for(i+=offset;board[i].equals(Color.RED);i+=offset){
	    count++;
	}
	return count;
    }
    boolean canWinByDrop(int i) {
	if(!board[i].equals(Color.EMPTY)) return false;
	if(count(i,RIGHT)+count(i,-RIGHT)==2) return true;
	if(count(i,DOWN)+count(i,-DOWN)==2) return true;
	if(count(i,RIGHT+DOWN)+count(i,-RIGHT-DOWN)==2) return true;
	if(count(i,RIGHT-DOWN)+count(i,-RIGHT+DOWN)==2) return true;
	return false;
    }
    boolean canWinByMove(Position pos) {
	int i=pos.getIndex();
	if(board[i]!=Color.RED) return false;
	if(canWinByDrop(i-RIGHTDOWN)) return true;
	if(canWinByDrop(i-RIGHTDOWN+RIGHT)) return true;
	if(canWinByDrop(i-RIGHTDOWN+DOWN)) return true;
	if(canWinByDrop(i-RIGHTDOWN+RIGHT+DOWN)) return true;
	return false;
    }
    boolean canWinByDrop() {
      //	assert(nStones()<8);
	for(int k=0;k<25;k++){
	    int i=new Position(k).getIndex();
	    if(canWinByDrop(i)){
		return true;
	    }
	}
	return false;
    }
    boolean canWinByMove() {
      //	assert(nStones()==8);
	for(int k=0;k<25;k++)
	    if(canWinByMove(new Position(k))) return true;
	return false;
    }
    boolean canWin() {
	if(nStones()<8) return canWinByDrop();
	else return canWinByMove();
    }
    PackedBoard packRev(int i) {
	PackedBoard val=new PackedBoard(i);
	for(int j=0;j<25;j++)
	    val.set(j,get(i,new Position(j)).alt());
	return val;
    }
    PackedBoard packRev() {
	PackedBoard val=packRev(0);
	for(int i=1;i<8;i++){
	    val=PackedBoard.min(val,packRev(i));
	}
	return val;
    }
    void nextDrops(Vector ret,Board newBoard,int pos,int count){
	if(count==0){
	    ret.add(newBoard.packRev());
	}
	else if(pos<25){
	    int i=new Position(pos).getIndex();
	    if(board[i].equals(Color.EMPTY) && 
	       !newBoard.board[i].equals(Color.RED)){
		newBoard.board[i]=Color.BLUE;
		nextDrops(ret,newBoard,pos+1,count-1);
		newBoard.board[i]=Color.EMPTY;
	    }
	    nextDrops(ret,newBoard,pos+1,count);
	}
    }
    void nextDrops(Vector ret,int i){
	if(!board[i].equals(Color.EMPTY)) return;
	Board newBoard=new Board(this);
	newBoard.board[i]=Color.RED;
	int count=0;
	count+=newBoard.flip(i,RIGHT);
	count+=newBoard.flip(i,-RIGHT);
	count+=newBoard.flip(i,DOWN);
	count+=newBoard.flip(i,-DOWN);
	count+=newBoard.flip(i,RIGHT+DOWN);
	count+=newBoard.flip(i,-RIGHT-DOWN);
	count+=newBoard.flip(i,RIGHT-DOWN);
	count+=newBoard.flip(i,-RIGHT+DOWN);
	nextDrops(ret,newBoard,0,count);
    }
    void nextMoves(Vector nexts,int i){
	if(!board[i].equals(Color.RED)) return;
	board[i]=Color.EMPTY;
	nextDrops(nexts,i-RIGHTDOWN);
	nextDrops(nexts,i-RIGHTDOWN+RIGHT);
	nextDrops(nexts,i-RIGHTDOWN+DOWN);
	nextDrops(nexts,i-RIGHTDOWN+RIGHT+DOWN);
	board[i]=Color.RED;
    }
    void nextMoves(Vector nexts){
	for(int k=0;k<25;k++)
	    nextMoves(nexts,new Position(k).getIndex());
	if(nexts.size()==0){
	    nexts.add(packRev());
	}
    }
    void nextDrops(Vector nexts){
	for(int k=0;k<25;k++)
	    nextDrops(nexts,new Position(k).getIndex());
    }
    void nextStates(Vector nexts){
	if(nStones()<8) nextDrops(nexts);
	else nextMoves(nexts);
    }
    public String toString(){
	String ret="";
	for(int y=0;y<3;y++){
	    for(int x=0;x<4;x++) 
		ret+=board[new Position(y*4+x).getIndex()].toString()+" ";
	    ret+="\n ";
	    for(int x=0;x<3;x++) 
		ret+=board[new Position(16+y*3+x).getIndex()].toString()+" ";
	    ret+="\n";
	}
	for(int x=0;x<4;x++) 
	    ret+=board[new Position(3*4+x).getIndex()].toString()+" ";
	ret+="\n";
	return ret;
    }
}

class PlayTable{
    PackedBoard packed;
    PackedBoard bestNext;
    int winOrLose;
    PlayTable(PackedBoard packed,PackedBoard bestNext,int winOrLose){
	this.packed=packed;
	this.bestNext=bestNext;
	this.winOrLose=winOrLose;
    }
    long getL(byte buf[],int offset){
	long ret=0;
	for(int i=0;i<8;i++)
	    ret+=(buf[offset+i]&0xff);
	return ret;
    }
    PlayTable(DataInputStream fd){
	try{
	    //	    System.err.println(pos);
	    long l1=fd.readLong();
	    long l2=fd.readLong();
	    int l3=fd.readByte();
	    this.packed=new PackedBoard(l1);
       	    this.bestNext=new PackedBoard(l2);
	    this.winOrLose=l3;
	    //	    System.out.println("l1="+Long.toHexString(l1)+",l2="+Long.toHexString(l2)+",l3="+l3);
	    //	    System.out.println(packed);
	    //	    System.out.println(bestNext);
	    //   System.out.println(l3);
	}
	catch(Exception e){
	    System.err.println(e);
	}

    }
}
class PlayTableFile
{
  static final int maxGroupSize=46;
  String urlName;
  PlayTableFile(String urlName){
    this.urlName=urlName;
    System.err.println("urlName="+urlName);
  }
  PlayTable find(PackedBoard packed){
    int hval=packed.hash();
    try{
      URL url=new URL(urlName);
      URLConnection con=url.openConnection();
      int offset=(hval*PlayTableFile.maxGroupSize)*(8+8+1);
      con.setRequestProperty("Range","bytes="+offset+"-");
      con.connect();
      DataInputStream dis = new DataInputStream(con.getInputStream());      
      for(int i=0;i<maxGroupSize;i++){
	PlayTable pt=new PlayTable(dis);
	if(pt.packed.equals(packed)) {
	  dis.close();
	  return pt;
	}
      }
      dis.close();
    }
    catch(Exception e){
      System.err.println(e);
      throw new RuntimeException("HTTP connection error");
    }
    return new PlayTable(PackedBoard.INVALID,PackedBoard.INVALID,0);
  }
}

class SimpeiCanvas extends Canvas{
    Board board;
    SimpeiControl control;
    int pitch;
    SimpeiCanvas(SimpeiControl control){
	super();
	this.board=null;
	this.control=control;
	addMouseListener(control);
	setSize(400,400);
    }
    void setBoard(Board board){
	this.board=board;
	repaint();
    }
    Point upperPoint(int x,int y){
	return new Point((x+1)*pitch*2,(y+1)*pitch*2);
    }
    Point lowerPoint(int x,int y){
	return new Point((x+1)*pitch*2+pitch,(y+1)*pitch*2+pitch);
    }
    void drawLine(Graphics g,int x0,int y0,int x1,int y1){
	Point p0=upperPoint(x0,y0),p1=upperPoint(x1,y1);
	g.drawLine(p0.x,p0.y,p1.x,p1.y);
    }
    Color getColor(int k){
      //	assert(0<=k && k<25);
	if(board==null) return Color.EMPTY;
	return board.get(new Position(k));
    }
    void drawUpper(Graphics g,int gx, int gy,Color c){
	Point p=upperPoint(gx,gy);
	if(c.equals(Color.EMPTY)){
	    g.setColor(java.awt.Color.GRAY);
	    g.fillOval(p.x-pitch/6,p.y-pitch/6,pitch/3,pitch/3);
	}
	else{
	    java.awt.Color color=java.awt.Color.BLUE;
	    if(c.equals(Color.RED)) color=java.awt.Color.RED;
	    g.setColor(color);
	    g.fillOval(p.x-pitch/2,p.y-pitch/2,pitch,pitch);
	}
    }
    void drawLower(Graphics g,int gx, int gy,Color c){
	Point p=lowerPoint(gx,gy);
	if(c.equals(Color.EMPTY)){
	    g.setColor(java.awt.Color.GRAY);
	    g.fillOval(p.x-pitch/6,p.y-pitch/6,pitch/3,pitch/3);
	}
	else{
	    java.awt.Color color=java.awt.Color.BLUE;
	    if(c.equals(Color.RED)) color=java.awt.Color.RED;
	    g.setColor(color);
	    g.fillOval(p.x-pitch/2,p.y-pitch/2,pitch,pitch);
	}
    }
    void calcPitch(){
	Dimension size=getSize();
	pitch=(int)Math.min(size.getWidth(),size.getHeight())/10;
    }
    int nearest(int x, int y){
	calcPitch();
	int min_k= -1;
	int k=0;
	Point p=new Point(x,y);
	double minDist=pitch;
	for(int j=0;j<4;j++)
	    for(int i=0;i<4;i++,k++){
		double dist=upperPoint(i,j).distance(p);
		if(dist<minDist){
		    min_k=k;
		    minDist=dist;
		}
	    }
	for(int j=0;j<3;j++)
	    for(int i=0;i<3;i++,k++){
		double dist=lowerPoint(i,j).distance(p);
		if(dist<minDist){
		    min_k=k;
		    minDist=dist;
		}
	    }
	return min_k;
    }
    public void paint(Graphics g){
	calcPitch();
	g.setColor(java.awt.Color.WHITE);
	Dimension size=getSize();
	g.fillRect(0,0,(int)size.getWidth(),(int)size.getHeight());
	g.setColor(java.awt.Color.GRAY);
	for(int i=0;i<4;i++){
	    drawLine(g,i,0,i,3);
	    drawLine(g,0,i,3,i);
	}
	for(int i=0;i<3;i++)
	    for(int j=0;j<3;j++){
		drawLine(g,i,j,i+1,j+1);
		drawLine(g,i+1,j,i,j+1);
	    }
	for(int y=0;y<3;y++){
	    for(int x=0;x<4;x++) 
		drawUpper(g,x,y,getColor(y*4+x));
	    for(int x=0;x<3;x++) 
		drawLower(g,x,y,getColor(16+y*3+x));
	}
	for(int x=0;x<4;x++) 
	    drawUpper(g,x,3,getColor(3*4+x));
    }
}

class SimpeiControl implements ActionListener, MouseListener, ItemListener{
    Vector boards;
    Vector colors;
    int nmoves;
    SimpeiPanel panel;
    SimpeiCanvas canvas;
    TextArea area;
    boolean editMode;
    PlayTableFile file;
    SimpeiControl(Board board,PlayTableFile file){
	boards=new Vector();
	boards.add(board);
	colors=new Vector();
	colors.add(Color.RED);
	nmoves=0;
	editMode=true;
	this.file=file;
    }
    void setPanel(SimpeiPanel panel){
	this.panel=panel;
	panel.setColor(color());
    }
    void setCanvas(SimpeiCanvas canvas){
	this.canvas=canvas;
	canvas.setBoard(board());
    }
    void setArea(TextArea area){
	this.area=area;
    }
    void addMessage(String s){
	area.setText(area.getText()+s+"\n");
    }
    void bb(){
	nmoves=0;
	canvas.setBoard(board());
	panel.setColor(color());
    }
    void b(){
	if(nmoves>0) nmoves--;
	canvas.setBoard(board());
	panel.setColor(color());
    }
    void f(){
	if(nmoves+1<boards.size()) nmoves++;
	canvas.setBoard(board());
	panel.setColor(color());
    }
    void ff(){
	nmoves=boards.size()-1;
	canvas.setBoard(board());
	panel.setColor(color());
    }
    PackedBoard findNext(Board thinkBoard,PackedBoard bestNext){
	//	System.err.println("findNext"+bestNext);
	Vector nexts=new Vector();
	thinkBoard.nextStates(nexts);
	for(int i=0;i<nexts.size();i++){
	    //	    System.err.println("nexts.get("+i+")="+nexts.get(i));
	    if(bestNext.makeCanonical().equals(((PackedBoard)(nexts.get(i))).makeCanonical())){
		return (PackedBoard)(nexts.get(i));
	    }
	}
	return PackedBoard.INVALID;
    }
    void clearRecord(){
	boards.clear();
	boards.add(new Board());
	colors.clear();
	colors.add(Color.RED);
	nmoves=0;
	canvas.setBoard(board());
	panel.setColor(color());
	area.setText("");
    }
    Color color(){
	return (Color)(colors.get(nmoves));
    }
    void setColor(Color c){
	colors.set(nmoves,c);
    }
    public void actionPerformed(ActionEvent e){
	//	System.err.println("actionPerformed"+e);
	if(e.getActionCommand().equals("Clear")){
	    clearRecord();
	}
	else if(e.getActionCommand().equals("Think")){
	    if(Math.abs(board().nStones(Color.RED)-
			board().nStones(Color.BLUE))>1){
		addMessage("駒の数が違っています");
		return;
	    }
	    else if(board().nStones(Color.BLUE)-board().nStones(Color.RED)==1 &&
		    color().equals(Color.BLUE)){
		addMessage("手番を赤にセットします");
		setColor(Color.RED);
		panel.setColor(color());
	    }
	    else if(board().nStones(Color.RED)-board().nStones(Color.BLUE)==1 &&
		    color().equals(Color.RED)){
		addMessage("手番を青にセットします");
		setColor(Color.BLUE);
		panel.setColor(color());
	    }
	    Board thinkBoard=new Board(board());
	    if(color().equals(Color.BLUE))
		thinkBoard.revColor();
	    PackedBoard packed=thinkBoard.packRev().revColor();
	    PlayTable pt=file.find(packed.makeCanonical());
	    //	    System.err.println("packed="+packed);
	    //	    System.err.println("pt.packed="+pt.packed);
	    //	    System.err.println("pt.bestNext="+pt.bestNext);
	    if(pt.winOrLose==100){
		addMessage(color().kStr()+"の勝ち");
	    }
	    else if(pt.bestNext.isInvalid()){
		addMessage(color().kStr()+"の投了");
	    }
	    else{
		if(pt.winOrLose>0){
		    addMessage(color().kStr()+"の勝ち(後"+(100-pt.winOrLose)+")手");
		}
		else if(pt.winOrLose<0){
		    addMessage(color().kStr()+"の負け(後"+(pt.winOrLose+100)+")手");
		}
		else{
		    addMessage("引き分け");
		}
		PackedBoard next=findNext(thinkBoard,pt.bestNext);
		if(next.isInvalid()){
		    throw new RuntimeException("Some error detected");
		}
		while(nmoves+1<boards.size()){
		    boards.remove(boards.size()-1);
		    colors.remove(colors.size()-1);
		}
		Board newNext=new Board(next);
		if(color().equals(Color.RED))
		    newNext.revColor();
		boards.add(newNext);
		colors.add(color().alt());
		nmoves++;
		canvas.setBoard(newNext);
		panel.setColor(color());
	    }
	}
	else if(e.getActionCommand().equals("<<")){
	    bb();
	}
	else if(e.getActionCommand().equals("<")){
	    b();
	}
	else if(e.getActionCommand().equals(">")){
	    f();
	}
	else if(e.getActionCommand().equals(">>")){
	    ff();
	}

    }
    public void itemStateChanged(ItemEvent e){
	Object item=e.getItem();
	if(item.equals("Red"))
	    setColor(Color.RED);
	else if(item.equals("Blue"))
	    setColor(Color.BLUE);
	else if(item.equals("Edit"))
	    editMode=true;
	else if(item.equals("Play"))
	    editMode=false;
	//	System.out.println("itemStateChanged"+e.paramString());
    }
    Board board(){ return (Board)(boards.get(nmoves));}
    public void mouseClicked(MouseEvent e) {
	//	System.out.println("mouseClicked"+e.getX()+","+e.getY());
    }
    public void mouseEntered(MouseEvent e) {
	//	System.out.println("mouseEntered"+e.getX()+","+e.getY());
    }
    public void mouseExited(MouseEvent e) {
	//	System.out.println("mouseExited"+e.getX()+","+e.getY());
    }
    public void mousePressed(MouseEvent e) {
	//	System.out.println("mousePressed"+e.getX()+","+e.getY());
    }
    public void mouseReleased(MouseEvent e) {
	int k=canvas.nearest(e.getX(),e.getY());
	//	System.err.println("nearest is "+k);
	if(0<=k && k<25){
	    Position pos=new Position(k);
	    if(editMode){
		//		System.out.println(color);
		if(board().get(pos).equals(Color.EMPTY) &&
		   board().nStones(color())<4){
		    board().set(pos,color());
		}
		else{
		    setColor(board().get(pos));
		    panel.setColor(color());
		    board().set(pos,Color.EMPTY);
		}
		canvas.repaint();
	    }
	}
	//	System.out.println("mouseReleased"+e.getX()+","+e.getY());
    }
}

class SimpeiPanel extends java.awt.Panel{
    Button clearButton;
    Button thinkButton;
    Button bbButton;
    Button bButton;
    Button fButton;
    Button ffButton;
    Checkbox editBox,playBox,redBox,blueBox;
    SimpeiControl control;
    SimpeiPanel(SimpeiControl control){
	super();
	this.control=control;
	clearButton=new Button("Clear");
	add(clearButton);
	clearButton.addActionListener(control);
	thinkButton=new Button("Think");
	add(thinkButton);
	thinkButton.addActionListener(control);
	//
	bbButton=new Button("<<"); 
	add(bbButton); 
	bbButton.addActionListener(control);
	//
	bButton=new Button("<"); 
	add(bButton); 
	bButton.addActionListener(control);
	//
	fButton=new Button(">"); 
	add(fButton); 
	fButton.addActionListener(control);
	//
	ffButton=new Button(">>"); 
	add(ffButton); 
	ffButton.addActionListener(control);

	//CheckboxGroup cbg1 = new CheckboxGroup();
	//	add(editBox=new Checkbox("Edit", cbg1, true));
	//	add(playBox=new Checkbox("Play", cbg1, false));
	//	editBox.addItemListener(control);
	//	playBox.addItemListener(control);
	CheckboxGroup cbg2 = new CheckboxGroup();
	add(redBox=new Checkbox("Red", cbg2, true));
	add(blueBox=new Checkbox("Blue", cbg2, false));
	redBox.addItemListener(control);
	blueBox.addItemListener(control);
	control.setPanel(this);
    }
    void setColor(Color c){
	if(c.equals(Color.RED)){
	    redBox.setState(true);
	    blueBox.setState(false);
	}
	else{
	    redBox.setState(false);
	    blueBox.setState(true);
	}
    }
}

public class SimpeiApplet extends java.applet.Applet{
    public void init(){
	PlayTableFile file=new PlayTableFile(getCodeBase().toExternalForm()+"/playtable.dat");
	Board board=new Board(". . . .\n"+
			      " . . .\n"+
			      ". + . .\n"+
			      " . . .\n"+
			      ". . . .\n"+
			      " . . .\n"+
			      ". . . .\n");
	setLayout(new BorderLayout());
	SimpeiControl control=new SimpeiControl(board,file);
	SimpeiPanel panel=new SimpeiPanel(control);
	add(panel,BorderLayout.NORTH);
	Panel downPanel=new Panel();
	downPanel.setLayout(new BorderLayout());
	SimpeiCanvas canvas=new SimpeiCanvas(control);
	downPanel.add(canvas,BorderLayout.WEST);
	control.setCanvas(canvas);
	TextArea area=new TextArea("",10,20);
	area.setEditable(false);
	downPanel.add(area,BorderLayout.EAST);
	control.setArea(area);
	add(downPanel,BorderLayout.SOUTH);
	//	setSize(650,500);
	//	setVisible(true);
    }
}
