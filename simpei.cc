#include <algorithm>
#include <vector>
#include <ext/hash_map>
#include <iostream>
#include <sstream>
#include <fstream>
#include <string>
using namespace std;
using __gnu_cxx::hash_map;

enum Color {
  RED=0,
  EMPTY=1,
  BLUE=2,
};

ostream& operator<<(ostream& os,Color const& color){
  if(color==RED) return os << '+';
  else if(color==BLUE) return os << '-';
  return os << '.';
}

istream& operator>>(istream& is,Color & color){
  string s;
  is >> s;
  if(s == "-") color=BLUE;
  else if(s == "+") color=RED;
  else color=EMPTY;
  return is;
}

typedef long long PackedState;
namespace __gnu_cxx
{
  template<> struct hash<PackedState>
  { size_t operator()(PackedState __x) const { return __x; } };
}

class Dir {
public:
  static const int dx[4];
  static const int dy[4];
};
const int Dir::dx[4]={1,1,0,-1};
const int Dir::dy[4]={0,1,1,1};

// 手番をREDとして見た局面
struct State {
  Color board[25];
  void init(PackedState val){
    for(int i=0;i<25;i++)
      board[i]=static_cast<Color>((val>>(i*2))&3);
  }
  State(Color b[25]){
    for(int i=0;i<25;i++)
      board[i]=b[i];
  }
  State(PackedState val){
    init(val);
  }
  State(){
    for(int i=0;i<25;i++)
      board[i]=EMPTY;
    // ルールを変更する．
    //    board[5]=BLUE;
  }
  State(const char *s);
  void rot90(int from,int n){
    int size=n*n;
    Color b[size];
    for(int j=0;j<n;j++)
      for(int i=0;i<n;i++)
	b[j*n+i]=board[from+i*n+(n-1-j)];
    for(int k=0;k<size;k++)
      board[from+k]=b[k];
  }
  void rot90(){
    rot90(0,4);
    rot90(16,3);
  }
  void rev(int from,int n){
    int size=n*n;
    Color b[size];
    for(int j=0;j<n;j++)
      for(int i=0;i<n;i++)
	b[j*n+i]=board[from+(n-1-j)*n+i];
    for(int k=0;k<size;k++)
      board[from+k]=b[k];
  }
  void rev(){
    rev(0,4);
    rev(16,3);
  }
  int nStones(){
    int count=0;
    for(int k=0;k<25;k++)
      if(board[k]!=EMPTY)count++;
    return count;
  }
  PackedState pack() const{
    PackedState val=0ll;
    for(int i=0;i<25;i++)
      val|= static_cast<PackedState>(board[i]) << (i*2);
    return val;
  }
  void revColor(){
    for(int k=0;k<25;k++)
      board[k]=static_cast<Color>(2-board[k]);
  }
  int countRed(int x, int y,int dx,int dy,int from, int n){
    int ret=0;
    x+=dx; y+=dy;
    while(0<=x && 0<=y && x<n && y<n){
      int k=from+y*n+x;
      if(board[k]!=RED) break;
      ret++;
      x+=dx; y+=dy;
    }
    return ret;
  }
  bool canWin(int k){
    if(board[k]!=EMPTY) return false;
    if(k<16){
      int x=k%4, y=k/4;
      for(int i=0;i<4;i++)
	if(countRed(x,y,Dir::dx[i],Dir::dy[i],0,4)+
	   countRed(x,y,-Dir::dx[i],-Dir::dy[i],0,4)==2)
	  return true;
    }
    else{
      int x=(k-16)%3, y=(k-16)/3;
      for(int i=0;i<4;i++)
	if(countRed(x,y,Dir::dx[i],Dir::dy[i],16,3)+countRed(x,y,-Dir::dx[i],-Dir::dy[i],16,3)==2)
	  return true;
    }
    return false;
  }
  bool canWinByMove(int k){
    board[k]=EMPTY;
    if(k<16){
      int x=k%4, y=k/4;
      if(x>0 && y>0 && canWin(16+(y-1)*3+(x-1))) goto returntrue;
      if(x<3 && y>0 && canWin(16+(y-1)*3+x)) goto returntrue;
      if(y<3 && x>0 && canWin(16+y*3+(x-1))) goto returntrue;
      if(y<3 && x<3 && canWin(16+y*3+x)) goto returntrue;
    }
    else{
      int x=(k-16)%3, y=(k-16)/3;
      if(canWin(y*4+x)) goto returntrue;
      if(canWin(y*4+x+1)) goto returntrue;
      if(canWin((y+1)*4+x)) goto returntrue;
      if(canWin((y+1)*4+x+1)) goto returntrue;
    }
    board[k]=RED; return false;
  returntrue:    
    board[k]=RED; return true;
  }
  bool canWin(){
    if(nStones()<8){
      for(int k=0;k<25;k++)
	if(board[k]==EMPTY && canWin(k)) return true;
    }
    else{
      for(int k=0;k<25;k++)
	if(board[k]==RED && canWinByMove(k)) return true;
    }
    return false;
  }
  PackedState normalize(){
    PackedState val=pack();
    rot90(); val=min(val,pack());
    rot90(); val=min(val,pack());
    rot90(); val=min(val,pack());
    rot90();
    rev(); val=min(val,pack());
    rot90(); val=min(val,pack());
    rot90(); val=min(val,pack());
    rot90(); val=min(val,pack());
    rot90(); rev();
    return val;
  }
  void nextWithDrops(vector<PackedState>& nexts,State &newState,int k,int count){
    if(count==0)
      nexts.push_back(newState.normalize());
    else if(k<25){
      if(board[k]==EMPTY && newState.board[k]!=BLUE){
	newState.board[k]=RED;
	nextWithDrops(nexts,newState,k+1,count-1);
	newState.board[k]=EMPTY;
      }
      nextWithDrops(nexts,newState,k+1,count);
    }
  }
  // BLUEで...
  int flip(int x0, int y0, int dx,int dy, int from,int n){
    int x=x0+dx, y=y0+dy;
    while(0<=x && 0<=y && x<n && y<n){
      int k=from+y*n+x;
      if(board[k]==BLUE){
	int count=0;
	x-=dx; y-=dy;
	while(x!=x0 || y!=y0){
	  int k=from+y*n+x;
	  board[k]=EMPTY;
	  count++;
	  x-=dx; y-=dy;
	}
	return count;
      }
      else if(board[k]==EMPTY) return 0;
      x+=dx; y+=dy;
    }
    return 0;
  }
  // kを
  int flip(int k,int dx, int dy){
    if(k<16) return flip(k%4,k/4,dx,dy,0,4);
    else return flip((k-16)%3,(k-16)/3,dx,dy,0,3);
  }
  // check removable stones
  void nextDrops(vector<PackedState>& nexts,int k){
    if(board[k]!=EMPTY) return;
    State newState(*this);
    newState.revColor();
    newState.board[k]=BLUE;
    int count=0;
    for(int i=0;i<4;i++){
      count+=newState.flip(k,Dir::dx[i],Dir::dy[i]);
      count+=newState.flip(k,-Dir::dx[i],-Dir::dy[i]);
    }
    nextWithDrops(nexts,newState,0,count);
  }
  void nextDrops(vector<PackedState>& nexts){
    for(int k=0;k<25;k++)
      if(board[k]==EMPTY) nextDrops(nexts,k);
  }
  void nextMoves(vector<PackedState>& nexts,int k){
    board[k]=EMPTY;
    if(k<16){
      int x=k%4, y=k/4;
      if(x>0 && y>0) nextDrops(nexts,16+(y-1)*3+(x-1));
      if(x<3 && y>0) nextDrops(nexts,16+(y-1)*3+x);
      if(y<3 && x>0) nextDrops(nexts,16+y*3+(x-1));
      if(y<3 && x<3) nextDrops(nexts,16+y*3+x);
    }
    else{
      int x=(k-16)%3, y=(k-16)/3;
      nextDrops(nexts,y*4+x);
      nextDrops(nexts,y*4+x+1);
      nextDrops(nexts,(y+1)*4+x);
      nextDrops(nexts,(y+1)*4+x+1);
    }
    board[k]=RED;
  }
  void nextMoves(vector<PackedState>& nexts){
    for(int k=0;k<25;k++)
      if(board[k]==RED) nextMoves(nexts,k);
  }
  void nextStates(vector<PackedState>& nexts){
    if(nStones()<8) return nextDrops(nexts);
    else return nextMoves(nexts);
  }
};
istream& operator>>(istream& is,State & state){
  for(int y=0;y<3;y++){
    for(int x=0;x<4;x++) is >> state.board[y*4+x];
    for(int x=0;x<3;x++) is >> state.board[16+y*3+x];
  }
  for(int x=0;x<4;x++) is >> state.board[3*4+x];
  return is;
}
State::State(const char *s){
  istringstream iss(s);
  iss >> *this;
}
ostream& operator<<(ostream& os,State const& state){
  for(int y=0;y<3;y++){
    for(int x=0;x<4;x++) os << state.board[y*4+x] << ' ';
    os << endl << ' ';
    for(int x=0;x<3;x++) os << state.board[16+y*3+x] << ' ';
    os << endl;
  }
  for(int x=0;x<4;x++) os << state.board[3*4+x] << ' ';
  return os << endl << ' ';
}


struct StateTable{
  vector<PackedState> allState;
  vector<char> winOrLose;
  vector<vector<int> > allNexts;
  int s2i(hash_map<PackedState,int>& s2iMap,PackedState const& s){
    hash_map<PackedState,int>::iterator it=s2iMap.find(s);
    if(it!=s2iMap.end())
      return it->second;
    int index=allState.size();
    allState.push_back(s);
    winOrLose.push_back(0); // unknown
    allNexts.push_back(vector<int>());
    s2iMap[s]=index;
    return index;
  }
  void make(){
    hash_map<PackedState,int> s2iMap;
    State initialState;
    s2i(s2iMap,initialState.normalize());
    int lastSize=0;
    for(size_t i=0;i<allState.size();i++){
      State state(allState[i]);
      if(lastSize!=state.nStones()){
	cerr << lastSize << " -> " << state.nStones() << " @ " << i << endl;
	lastSize=state.nStones();
      }
#if 0
      if((i%10000)==0){
	cerr << i << " : " << state.nStones() << endl;
      }
      if(state.canWin()){
	if((i%1000)==0)
	  cerr << state << endl;
	winOrLose[i]=1; // win
	continue;
      }
#endif
      vector<PackedState> nexts;
      state.nextStates(nexts);
      for(size_t j=0;j<nexts.size();j++){
	int index=s2i(s2iMap,nexts[j]);
	allNexts[i].push_back(index);
      }
    }
    cerr << "allState=" << allState.size() << endl;
    // 
    for(int nmoves=1;;nmoves++){
      int changed=0;
      if((nmoves%2)==1){ // どうやっても負けのパターン
	for(size_t i=0; i< winOrLose.size(); i++){
	  if(winOrLose[i]!=0) continue;
	  for(size_t j=0;j<allNexts[i].size();j++)
	    if(winOrLose[allNexts[i][j]]!=1) goto trynext;
	  winOrLose[i]= -1;
	  changed++;
	trynext:;
	}
      }
      else{
	for(size_t i=0; i< winOrLose.size(); i++){
	  if(winOrLose[i]!=0) continue;
	  for(size_t j=0;j<allNexts[i].size();j++)
	    if(winOrLose[allNexts[i][j]]==-1){
	      winOrLose[i]= 1;
	      changed++;
	      break;
	    }
	}
      }
      cerr << "nmoves=" << nmoves << ",changed=" << changed << endl;
      if(changed==0)break;
    }
  }
  void showState(ostream& os,int index){
    State state(allState[index]);
    os << "-----------------" << endl;
    os << state << endl;
    os << static_cast<int>(winOrLose[index]) << endl;
  }
  void putC(ostream &ofs,char val){
    ofs.put(val);
  }
  void putI(ostream &ofs,int val){
    putC(ofs,static_cast<char>((val>>24)&0xff));
    putC(ofs,static_cast<char>((val>>16)&0xff));
    putC(ofs,static_cast<char>((val>>8)&0xff));
    putC(ofs,static_cast<char>(val&0xff));
  }
  void putLL(ostream &ofs,long long val){
    putI(ofs,static_cast<int>((val>>32ll)&0xffffffffll));
    putI(ofs,static_cast<int>(val&0xffffffffll));
  }
  char getC(istream & is){
    char val;
    is.get(val);
    return val;
  }
  int getI(istream& is){
    int val=((getC(is)&0xff)<<24);
    val|=(getC(is)&0xff)<<16;
    val|=(getC(is)&0xff)<<8;
    val|=getC(is)&0xff;
    return val;
  }
  long long getLL(istream& is){
    long long val=(getI(is)&0xffffffffll)<<32ll;
    val|=(getI(is)&0xffffffffll);
    return val;
  }
  void save(char * filename){
    ofstream ofs(filename);
    putLL(ofs,allState.size());
    for(size_t i=0;i<allState.size();i++)
      putLL(ofs,allState[i]);
    for(size_t i=0;i<winOrLose.size();i++)
      putC(ofs,winOrLose[i]);
    for(size_t i=0;i<allNexts.size();i++){
      putI(ofs,static_cast<int>(allNexts[i].size()));
      for(size_t j=0;j<allNexts[i].size();j++)
	putI(ofs,allNexts[i][j]);
    }
  }
  void load(char * filename){
    ifstream ifs(filename);
    size_t size=static_cast<size_t>(getLL(ifs));
    cerr << "size=" << size << endl;
    allState.resize(size);
    winOrLose.resize(size);
    allNexts.resize(size);
    for(size_t i=0;i<size;i++)
      allState[i]=getLL(ifs);
    cerr << "done allState=" << size << endl;
    for(size_t i=0;i<size;i++)
      winOrLose[i]=getC(ifs);
    cerr << "done winOrLose=" << size << endl;
    size_t maxsize=0;
    for(size_t i=0;i<size;i++){
      size_t size1=static_cast<size_t>(getI(ifs));
      allNexts[i].resize(size1);
      for(size_t j=0;j<size1;j++)
	allNexts[i][j]=getI(ifs);
      if(size1>maxsize){
	cerr << size1 << endl;
	showState(cerr,i);
	maxsize=size1;
      }
    }
  }
};

int main(int ac,char **ag)
{
  StateTable stateTable;
#if 1
  stateTable.make();
  stateTable.save("simpei.dat");
#else
  stateTable.load("simpei.dat");
#endif
  for(int i=0;i<100;i++)
    stateTable.showState(cout,i);
}

