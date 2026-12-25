package hu.crusoe.standalone;

/**
 * The open water a rod or a net is used on, seen from where he stands
 * (fromX, fromY). The minigame counts in shares of `r`, so a narrow channel is
 * no harder than the open sea, and the pictures lie on the real water.
 */
record Pool(float x,float y,float r,float fromX,float fromY) {
    static final float LEAST=.7f, MOST=2.1f;

    static Pool find(GameEngine game,int code){
        float bestX=game.x,bestY=game.y,best=-9,radius=LEAST;
        double facing=game.playerFacing()*Math.PI/4;
        for(int ring=3;ring<=8;ring++)for(int turn=0;turn<24;turn++){
            double angle=turn*Math.PI/12;
            float away=ring*.5f,px=game.x+(float)Math.cos(angle)*away,py=game.y+(float)Math.sin(angle)*away;
            if(depth(game,(int)Math.floor(px),(int)Math.floor(py))<code)continue;
            float clear=clearance(game,px,py);
            float r=Math.max(LEAST,Math.min(MOST,Math.min(clear,away-.35f)));
            float score=Math.min(clear,MOST)-Math.abs(away-r-.9f)*.4f+(float)Math.cos(angle-facing)*.35f;
            if(score>best){best=score;bestX=px;bestY=py;radius=r;}
        }
        return new Pool(bestX,bestY,radius,game.x,game.y);
    }
    /** 4 shallow, 5 and 6 deeper water, 0 land or something that stands in it. */
    private static int depth(GameEngine game,int x,int y){
        if(x<0||y<0||x>=game.mapSize()||y>=game.mapSize())return 0;
        int ground=game.mapTile(GameData.TERRAIN,x,y);
        if(ground!=4&&!game.waterTile(x,y))return 0;
        return game.objectAt(y*180+x)>=0||game.mapTile(GameData.DECOR,x,y)>0||game.mapTile(GameData.ROCKS,x,y)>0?0
            :ground;
    }
    private static float clearance(GameEngine game,float px,float py){
        float clear=MOST;
        for(int y=(int)Math.floor(py-MOST);y<=(int)Math.floor(py+MOST);y++)
            for(int x=(int)Math.floor(px-MOST);x<=(int)Math.floor(px+MOST);x++){
                if(depth(game,x,y)>=4)continue;
                float dx=Math.max(0,Math.max(x-px,px-x-1)),dy=Math.max(0,Math.max(y-py,py-y-1));
                clear=Math.min(clear,(float)Math.hypot(dx,dy));
            }
        return clear;
    }

    float worldX(float u){return x+u*r;}
    float worldY(float v){return y+v*r;}
    /** The way from him to the middle of the water. */
    float aheadX(){float d=length();return d==0?1:(x-fromX)/d;}
    float aheadY(){float d=length();return d==0?0:(y-fromY)/d;}
    private float length(){return (float)Math.hypot(x-fromX,y-fromY);}
}
