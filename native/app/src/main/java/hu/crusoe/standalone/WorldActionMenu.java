package hu.crusoe.standalone;

import static hu.crusoe.standalone.GameView.*;

/** Contextual world actions and their hit targets. */
final class WorldActionMenu {
    private final GameView view;

    WorldActionMenu(GameView view){
        this.view=view;
    }

    /** What the action is about, or what a hunt still needs. */
    String targetName(WorldAction action){
        GameEngine e=view.activity.engine;
        int tile=action.target();
        if(action.tool()==ROOM)return view.room.name(tile);
        if(tile<0)return null;
        if(action.tool()==HarvestGame.BOW){
            String missing=e.harvestRequirement(action.tool(),tile);
            if(!missing.isEmpty())return Texts.t(missing);
        }
        if((action.tool()==INTERACT||action.tool()==FILL)&&view.placement==null&&e.waters.holds(tile))
            return Texts.t(view.activity.data.items[e.objectAt(tile)].name)+" · "+e.waters.level(tile);
        return Texts.t(action.tool()==HarvestGame.COCONUT?"Kókuszpálma":view.activity.data.items[view.placement!=null?view.placement.item:e.objectAt(tile)].name);
    }

    private boolean available(WorldAction a){
        GameEngine game=view.activity.engine;
        return switch(a.tool()){
            case INTERACT -> {
                int id=game.objectAt(a.target());
                int required=view.activity.data.items[id].attributes[0];
                boolean gather=a.label().equals("Felvétel")||a.label().equals("Favágás");
                yield game.near(a.target(),1.8f)&&(!gather||required<=0||game.inventory[required]>0);
            }
            // A tap on an unequipped hunt explains the requirement via startHarvest.
            case HarvestGame.BOW -> game.withinReach(a.target())||game.combat.armed()&&game.combat.inSight(a.target());
            case BAMBOO_TOOL_MAP -> game.near(a.target(),1.8f)&&game.findObject(GameEngine.MACHETE_ITEM)>=0;
            case RAFT -> game.raftRequirement(a.target()).isEmpty();
            case SEA_PASSAGE,PACK_TENT,CAMP_STORAGE,COOK,TORCH,STORY,PLACE,CANCEL_PLACE,STRIKE,ROOM,SWITCH,ISLANDS,CROSSING,REST,FILL,TALE -> true; // Already gated by the engine.
            default -> game.harvestRequirement(a.tool(),a.target()).isEmpty();
        };
    }

    void updateWorldActions(){
        GameEngine engine=view.activity.engine;
        view.worldActions.clear();
        if(view.placement!=null&&!view.placement.open())view.placement=null;
        if(view.placement!=null){view.placement.actions(view.worldActions);return;}
        collectWorldActions(engine);
        // His torch has a button as long as it lasts, only in a cave he cannot do without it.
        if(engine.exposure.hasTorch()&&!engine.isDead()&&!engine.finds.cave.inside()&&!engine.combat.drawing)
            view.worldActions.add(new WorldAction(SWITCH,-1,engine.exposure.burning()?"Eloltás":"Meggyújtás"));
        // Last, so that the others stay where they are when it comes and goes.
        if(view.screen==WORLD&&(engine.sit.sitting()||engine.sit.offered()))
            view.worldActions.add(new WorldAction(REST,-1,engine.sit.sitting()?"Felkelés":"Pihenés"));
        view.worldActions.removeIf(action->!available(action));
    }

    private void collectWorldActions(GameEngine engine){
        if(view.room.inside()){view.room.actions(view.worldActions);return;}
        if(engine.afloat()){
            if(engine.atSeaPassage())view.worldActions.add(new WorldAction(SEA_PASSAGE,-1,"Átkelés"));
            if(engine.landingTile()>=0)view.worldActions.add(new WorldAction(RAFT,-1,"Kikötés"));
            return;
        }
        if(engine.combat.drawing){view.worldActions.add(new WorldAction(HarvestGame.BOW,engine.combat.target,"Vadászat"));return;}
        int foe=engine.combat.inReach();
        if(foe>=0)view.worldActions.add(new WorldAction(STRIKE,foe,"Ütés"));
        int target=engine.interactionTarget();
        int palm=engine.nearestPalm();
        boolean selectedPalm=palm>=0&&palm==engine.selected;
        if(selectedPalm)view.worldActions.add(new WorldAction(HarvestGame.COCONUT,engine.selected,"Kókusz"));
        if(target>=0&&(!selectedPalm||engine.selected==target)){
            int item=engine.objectAt(target);
            int tool=view.activity.data.items[item].attributes[2];
            if(item==GameEngine.RAFT_ITEM||item==ExpansionCatalog.SAIL_RAFT)view.worldActions.add(new WorldAction(RAFT,target,"Felszállás"));
            else if(item==ExpansionCatalog.BIG_CHEST){
                if(engine.canOpenCampStorage(target))view.worldActions.add(new WorldAction(CAMP_STORAGE,target,"Tároló"));
            }
            else if(item==GameEngine.SHARK_ITEM)view.worldActions.add(new WorldAction(INTERACT,target,"Megnézés"));
            else if(tool==HarvestGame.BOW)view.worldActions.add(new WorldAction(tool,target,"Vadászat"));
            else if(item==GameEngine.BAMBOO_ITEM){
                boolean canCut=engine.inventory[GameEngine.MACHETE_ITEM]>0;
                view.worldActions.add(new WorldAction(canCut?INTERACT:BAMBOO_TOOL_MAP,target,
                    canCut?"Levágás":"Bozótvágó"));
            }
            else{
                String label=CampActions.label(engine,target,tool);
                if(label!=null)view.worldActions.add(new WorldAction(INTERACT,target,label));
                if(label==null||label.equals("Felvétel")||label.equals("Favágás")){
                    int animal=engine.nearestAnimal();
                    if(animal>=0)view.worldActions.add(new WorldAction(HarvestGame.BOW,animal,"Vadászat"));
                }
            }
        }
        if(engine.nearWater(5))view.worldActions.add(new WorldAction(HarvestGame.ROD,-1,engine.fishingSpotQuality()==2?"Horgászat ★":"Horgászat"));
        if(engine.nearWater(4))view.worldActions.add(new WorldAction(HarvestGame.NET,-1,"Hálózás"));
        if(!selectedPalm&&engine.near(palm,1.8f))view.worldActions.add(new WorldAction(HarvestGame.COCONUT,palm,"Kókusz"));
        if(!selectedPalm&&engine.waters.canFill(target))view.worldActions.add(new WorldAction(FILL,target,"Tömlő megtöltése"));
        if(!selectedPalm&&engine.canPackTent(target))view.worldActions.add(new WorldAction(PACK_TENT,target,"Sátor bontása"));
        if(!selectedPalm&&engine.canPackCampItem(target))view.worldActions.add(new WorldAction(PACK_TENT,target,"Felvétel"));
        if((!selectedPalm||engine.selected==target)&&engine.canOpenCampStorage(target)
                &&engine.objectAt(target)!=ExpansionCatalog.BIG_CHEST){
            view.worldActions.add(new WorldAction(CAMP_STORAGE,target,"Tároló"));
        }
        int fire=selectedPalm?-1:CampActions.fire(engine,target);
        if(fire>=0)view.worldActions.add(new WorldAction(COOK,fire,"Főzés"));
        if(engine.exposure.canLightTorch())view.worldActions.add(new WorldAction(TORCH,-1,"Fáklya"));
        if(engine.life.storyTime())view.worldActions.add(new WorldAction(TALE,-1,"Mese"));
        if(IslandCrossing.here(engine))view.worldActions.add(new WorldAction(CROSSING,-1,TextsIsland.sailLabel(engine.inReef())));
        if(IslandPanel.available(engine))view.worldActions.add(new WorldAction(ISLANDS,-1,TextsIsland.islands()));
        if(engine.storyAction()>0)
            view.worldActions.add(new WorldAction(STORY,-1,view.room.atCave()?"Belépés":engine.storyActionLabel()));
        // What a throw or a cast still reaches comes after everything beside him.
        farther(HarvestGame.ROD,-1,engine.fishingSpotQuality()==2?"Horgászat ★":"Horgászat");
        farther(HarvestGame.NET,-1,"Hálózás");
        farther(HarvestGame.COCONUT,palm,"Kókusz");
        int prey=engine.combat.armed()?engine.combat.prey():-1;
        if(prey>=0){
            view.worldActions.removeIf(action->action.tool()==HarvestGame.BOW);
            view.worldActions.add(new WorldAction(HarvestGame.BOW,prey,"Vadászat"));
        }
    }

    private void farther(int tool,int target,String label){
        for(WorldAction action:view.worldActions)if(action.tool()==tool)return;
        view.worldActions.add(new WorldAction(tool,target,label));
    }

    float actionWidth(){return view.worldActions.size()>1?170:192;}
    float actionLeft(int index){
        return view.wide()-127-actionWidth()-(index%2)*(actionWidth()+ACTION_GAP);
    }
    float actionTop(int index){
        return view.high()-(view.landscape()?98:200)-(index/2)*(ACTION_HEIGHT+ACTION_GAP);
    }

    /** The walk goes on while something is picked up; everything else lets go of the stick. */
    void releaseAction(WorldAction action){
        if(view.activity.twoHanded()&&action.tool()==INTERACT&&action.label().equals("Felvétel"))view.thumbs.release();
        else view.resetInput();
    }

    WorldAction worldActionAt(float x,float y){
        updateWorldActions();
        for(int i=0;i<view.worldActions.size();i++){
            float left=actionLeft(i),top=actionTop(i);
            if(x>=left&&x<=left+actionWidth()&&y>=top&&y<=top+ACTION_HEIGHT)return view.worldActions.get(i);
        }
        return null;
    }
}
