package hu.crusoe.standalone;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public final class GameActivity extends Activity {
    final InventoryPanels inventoryPanels=new InventoryPanels(this);
    private final JournalPanel journalPanel=new JournalPanel(this);
    public GameData data;
    public GameEngine engine;
    public GameView gameView;
    public boolean paused;
    public String versionLabel="alpha";
    GamePanels panels;
    private boolean foreground=true;
    boolean foreground(){return foreground;}
    private File saveFile;
    private File checkpointFile;
    // The reef continuation lives in its own save pair, so starting it
    // never overwrites the classic completed save.
    private boolean continuationMode,unsavedNewAdventure;
    boolean inContinuation(){return continuationMode;}
    // QA test entry exists only in the separate .qatest package; the
    // release/Fresh package name never matches, so no trace shows there.
    static boolean isQaPackage(String packageName){
        return packageName!=null&&packageName.endsWith(".qatest");
    }
    static String qaPackageForTest;
    boolean qaBuild(){
        return isQaPackage(qaPackageForTest!=null?qaPackageForTest:getPackageName());
    }
    /** The speed measurement is there in every test app, the test shortcuts only in .qatest. */
    boolean measures(){return PerfReport.offered(qaPackageForTest!=null?qaPackageForTest:getPackageName());}
    final PerfReport perfReport=new PerfReport(this);
    final SpotTour spotTour=new SpotTour(this);
    boolean quickSaves(){return (getApplicationInfo().flags&android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE)!=0
        &&(!qaBuild()||settings==null||!settings.getBoolean("qaSleepOnly",false));}
    private File recoveryBase(){
        return continuationMode?new File(getFilesDir(),SaveBackup.CONTINUATION):saveFile;
    }
    void saveCurrent(GameEngine target)throws IOException {
        if(quickSaves())writeSleepSave(target);
    }
    private void writeSleepSave(GameEngine target)throws IOException {
        if(target.visit)return;
        if(continuationMode){
            SaveBackup.saveContinuation(getFilesDir(),target);
        }else{
            useSaveDirectory(SaveBackup.saveGame(getFilesDir(),target));
        }
    }
    private void completeSleepSave(GameEngine target)throws IOException {
        if(target.visit)return;
        writeSleepSave(target);
        if(unsavedNewAdventure){RecoveryJournal.discardPreviousContinuation(getFilesDir());unsavedNewAdventure=false;}
        RecoveryJournal.clear(getFilesDir(),continuationMode);
        if(!continuationMode)DriveBackupJob.schedule(this,false);
    }
    private SharedPreferences settings;
    private SaveSync saveSync;
    private DrivePanel drive;
    DrivePanel drive(){return drive;}
    SoundBoard sound;

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        try{versionLabel=getPackageManager().getPackageInfo(getPackageName(),0).versionName;}
        catch(android.content.pm.PackageManager.NameNotFoundException ignored){}
        try {data=new GameData(getAssets().open("world.pack"));}
        catch(IOException e){throw new IllegalStateException("A játék adatai nem tölthetők be",e);}
        try{useSaveDirectory(SaveBackup.activeDirectory(getFilesDir()));}
        catch(IOException e){throw new IllegalStateException("A mentés helye nem tölthető be",e);}
        settings=getSharedPreferences("game-settings",MODE_PRIVATE);
        Texts.english=!settings.getString("language","en").equals("hu");
        Texts.registerItems(data);
        saveSync=new SaveSync(this,settings);
        drive=new DrivePanel(this);
        sound=new SoundBoard(this,settings);
        engine=new GameEngine(data);gameView=new GameView(this);
        panels=new GamePanels(this,gameView);setContentView(panels);
        FullScreen.enter(this);
        gameView.standby.prepare();
    }
    void useSaveDirectory(File directory){
        saveFile=new File(directory,SaveBackup.PRIMARY);
        checkpointFile=new File(directory,SaveBackup.CHECKPOINT);
    }

    SaveBackup.Snapshot localBackup()throws IOException {
        return SaveBackup.readRecoverableLocal(getFilesDir(),data);
    }

    void feedback(){
        if(settings.getBoolean("vibration",true)){
            gameView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
        }
        sound.tap();
    }

    private CameraSettings cameraSettings;
    CameraSettings cameraSettings(){
        if(cameraSettings==null)cameraSettings=new CameraSettings(this,settings);
        return cameraSettings;
    }

    boolean autoCamera(){return cameraSettings().autoCamera();}
    /** Left thumb walks, right thumb looks; off brings back the classic controls. */
    boolean twoHanded(){return cameraSettings().twoHanded();}
    /** High or Ultra did not start this time. His choice stays, and the next start tries it again. */
    boolean easedGraphics;
    GraphicsSettings graphics(){return new GraphicsSettings(this,settings);}

    int cameraSensitivity(){return cameraSettings().sensitivity();}

    int settingsTab;
    /** Opens the tab used last, so saving and Drive steps return to where they began. In a game this is the pause. */
    void settings(){new SettingsPanel(this,settings).show(settingsTab,saveSync,drive);}
    void settings(int tab){settingsTab=tab;settings();}

    void setLanguage(boolean english){
        boolean open=panels.top()!=null;
        Texts.english=english;
        settings.edit().putString("language",english?"en":"hu").apply();
        panels.dismissAll();
        if(open)settings();
        gameView.invalidate();
    }

    void privacy(){
        LinearLayout privacy=list();
        privacy.addView(label(ads.enabled()?"A választható jutalmazott hirdetést a Google AdMob biztosítja. A Google hálózati és eszközadatokat kezelhet. Az alvás reklám nélkül is működik. A mentés a készüléken vagy a választott tárhelyen marad.":getString(R.string.privacy_text),16,Color.WHITE));
        if(ads.enabled())settingButton(privacy,"Hirdetési adatvédelem",()->ads.privacy(this));
        panel("Adatvédelem",privacy,false);
    }

    void wearOutRod(){
        engine.inventory[HarvestGame.ROD]=Math.max(1,engine.inventory[HarvestGame.ROD]);
        engine.inventory[90]=Math.max(3,engine.inventory[90]);
        engine.expansion.rodCatches=SurvivalRules.CATCHES_PER_ROD-1;
        panels.dismissAll();message("A horgászbot a következő sikeres fogás után eltörik.");
    }

    /** Changes whenever "Folytatás" would open something else. */
    String saveKey(){
        return saveFile.getPath()+saveFile.lastModified()+":"+saveFile.length()+RecoveryJournal.exists(getFilesDir(),false);
    }
    SaveSummary saveSummary(){return SaveSummary.read(data,getFilesDir(),saveFile,!quickSaves());}

    /** The adventure that goes on from the title screen, for the 3D view made ready behind it. */
    GameEngine upcoming(){
        GameEngine saved=gameView.screen==GameView.TITLE&&hasSave()?SaveSummary.load(data,getFilesDir(),saveFile,!quickSaves()):null;
        return saved==null?engine:saved;
    }

    void settingButton(LinearLayout content,String title,Runnable action){
        sheetButton(content,title,false).setOnClickListener(v->action.run());
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==DrivePanel.CONSENT){drive.result(resultCode,data);return;}
        if(requestCode==PhotoMode.CREATE){gameView.photo.result(resultCode,data);return;}
        if(requestCode!=SaveSync.OPEN_BACKUP&&requestCode!=SaveSync.CREATE_BACKUP)return;
        if(resultCode==RESULT_OK&&data!=null&&data.getData()!=null)saveSync.acceptDocument(data);
        else settings();
    }
    public boolean hasSave(){
        if(saveFile.isFile()||hasCheckpoint()||RecoveryJournal.exists(getFilesDir(),false))return true;
        // A damaged pointer or active pair must not hide the previous
        // pair still stored in the other slot.
        File root=getFilesDir();
        for(String directory:new String[]{"save-slot-0","save-slot-1",""}){
            File dir=directory.isEmpty()?root:new File(root,directory);
            if(new File(dir,SaveBackup.PRIMARY).isFile()
                    ||new File(dir,SaveBackup.CHECKPOINT).isFile())return true;
        }
        return false;
    }
    public boolean hasCheckpoint(){return checkpointFile.isFile();}
    public void start(boolean resume){
        continuationMode=false;
        try {
            useSaveDirectory(SaveBackup.recoverPendingHarvest(getFilesDir(),data));
        } catch(IOException e) {
            message("A függő minijáték-eredmény helyreállítása nem sikerült. Ellenőrizd a tárhelyet, majd próbáld újra.");
            return;
        }
        GameEngine next=new GameEngine(data);
        if(resume){
            try{
                if(quickSaves()||!RecoveryJournal.load(getFilesDir(),false,saveFile,next))next.load(saveFile);
            }catch(IOException e){
                if(checkpointLoadable()){
                    confirm("Mentés helyreállítása",
                        "A fő mentés nem tölthető be. Visszaállítod az utolsó élő mentést? Ez lecseréli a fő mentést.",
                        "Visszaállítás",this::restoreCheckpoint);
                }else{
                    SaveBackup.Snapshot fallback=
                        SaveBackup.fallbackSnapshot(getFilesDir(),data);
                    if(fallback!=null){
                        confirm("Mentés helyreállítása",
                            "A jelenlegi mentés nem tölthető be, de egy korábbi érvényes mentés megvan. Visszaállítod? Ez lecseréli a jelenlegi mentést.",
                            "Visszaállítás",()->restoreFallback(fallback));
                    }else{
                        message("A fő mentés nem tölthető be. Új kalandot indíthatsz.");
                    }
                }
                return;
            }
        }else if(!settings.getBoolean("firstDayDone",false))next.firstDay.begin();
        if(!resume&&quickSaves()){
            try{
                SaveBackup.deleteContinuation(getFilesDir());
                writeSleepSave(next);
            }catch(IOException e){
                message("Az új kaland mentése nem sikerült. Ellenőrizd a szabad tárhelyet.");
                return;
            }
        }
        if(night!=null){night.clock.removeCallbacks(night.update);night=null;}
        unsavedNewAdventure=!quickSaves()&&!resume;
        if(!resume){restState().edit().clear().apply();if(quickSaves())RecoveryJournal.clear(getFilesDir(),false);}
        panels.dismissAll();
        engine=next;gameView.screen=GameView.WORLD;gameView.centerCamera();paused=!foreground;
        gameView.resetInput();
        if(!checkGameOver()&&resume){
            if(engine.voyageCompleted())showVoyageSummary();
            else if(!restoreNight())save();
        }
        gameView.restoreView();
        gameView.invalidate();
    }
    public boolean save(){
        if(!quickSaves()||gameView.screen==GameView.TITLE)return true;
        try{
            saveCurrent(engine);
            DriveBackupJob.schedule(this,false);
            return true;
        }catch(IOException e){
            engine.say("A mentés nem sikerült. Ellenőrizd a szabad tárhelyet.");
            return false;
        }
    }
    final DaySave daySave=new DaySave(this);
    final Visit visit=new Visit(this);
    /** At dawn and on leaving the game. The dead have a record of their own. */
    boolean keep(){
        if(quickSaves())return save();
        if(gameView.screen==GameView.TITLE||engine.isDead())return true;
        try{completeSleepSave(engine);return true;}
        catch(IOException e){
            engine.say("A mentés nem sikerült. Ellenőrizd a szabad tárhelyet.");
            return false;
        }
    }
    public boolean checkGameOver(){
        return checkGameOver(false);
    }
    boolean checkGameOver(boolean alreadySaved){
        if(!engine.isDead()||engine.visit)return false;
        if(gameView.screen==GameView.DEAD)return true;
        engine.stop();engine.harvest=null;gameView.resetInput();
        panels.dismissAll();
        gameView.screen=GameView.DEAD;gameView.lastFrame=0;
        if(quickSaves()){if(!alreadySaved)save();}
        else try{RecoveryJournal.write(getFilesDir(),continuationMode,recoveryBase(),engine.encodeSave());}
        catch(IOException e){message("A mentés nem sikerült. Ellenőrizd a szabad tárhelyet.");}
        gameView.invalidate();
        return true;
    }

    String settleHarvest() throws IOException {
        HarvestGame game=engine.harvest;
        int item=game.won?game.reward:-1;
        int before=item<0?0:engine.inventory[item];
        String result=engine.finishHarvestAndSave(!quickSaves()||continuationMode
            ?()->saveCurrent(engine)
            :()->useSaveDirectory(SaveBackup.saveHarvestResult(getFilesDir(),engine)));
        if(item>=0)rewards.earned(engine,item,engine.inventory[item]-before,2);
        engine.say(result);
        checkGameOver(true);
        return result;
    }
    /** The animal the arrow brought down goes into the backpack and into the save at once. */
    void settleHunt(){
        int item=engine.objectAt(engine.combat.downed),before=item<0?0:engine.inventory[item];
        try{
            String result=engine.combat.settle(()->saveCurrent(engine));
            if(item>=0)rewards.earned(engine,item,engine.inventory[item]-before,2);
            if(!result.isEmpty())engine.say(result);
        }catch(IOException e){engine.say("A zsákmányt nem sikerült menteni. Ellenőrizd a tárhelyet, majd lőj újra.");}
    }
    private boolean checkpointLoadable(){
        if(!hasCheckpoint())return false;
        GameEngine probe=new GameEngine(data);
        try{
            probe.load(checkpointFile);
            return !probe.isDead();
        }catch(IOException e){
            return false;
        }
    }
    private void restoreFallback(SaveBackup.Snapshot fallback){
        try{
            useSaveDirectory(SaveBackup.restore(getFilesDir(),fallback,data));
        }catch(IOException e){
            message("A korábbi mentés visszaállítása nem sikerült. A jelenlegi mentésedet nem módosítottam.");
            return;
        }
        start(true);
    }
    void recoverAfterDeath(boolean keepBackpack){
        if(!engine.isDead())return;
        try{
            byte[] result=engine.respawn(keepBackpack);
            GameEngine next=new GameEngine(data);
            next.load(result);
            if(quickSaves())writeSleepSave(next);else RecoveryJournal.write(getFilesDir(),continuationMode,recoveryBase(),result);
            engine=next;
        }catch(IOException e){message("A mentés nem sikerült. Ellenőrizd a szabad tárhelyet.");return;}
        panels.dismissAll();gameView.screen=GameView.WORLD;
        gameView.centerCamera();gameView.resetInput();paused=!foreground;gameView.invalidate();
    }

    void chooseDeathRecovery(){
        if(!ads.enabled()){recoverAfterDeath(false);return;}
        GameEngine dead=engine;
        choice("Újrakezdés a táborban","Reklám nélkül elveszíted a tarisznya tartalmát.",
            "Visszatérés",()->recoverAfterDeath(false),()->{},
            "Tarisznya megmentése reklámmal",()->rewards.request(
                ()->engine==dead&&dead.isDead(),()->recoverAfterDeath(true)));
    }

    public void restoreCheckpoint(){
        GameEngine next=new GameEngine(data);
        try{
            next.load(continuationMode?new File(getFilesDir(),SaveBackup.CONTINUATION_CHECKPOINT):checkpointFile);
            if(next.isDead())throw new IOException("Checkpoint is not alive");
            if(continuationMode){
                SaveBackup.saveContinuation(getFilesDir(),next);
            }else{
                useSaveDirectory(SaveBackup.saveGame(getFilesDir(),next));
            }
        }catch(IOException e){message("Az utolsó élő mentés nem tölthető be. A jelenlegi mentésedet nem módosítottam.");return;}
        engine=next;engine.say("Az utolsó élő mentést visszatöltöttem.");gameView.screen=GameView.WORLD;
        gameView.centerCamera();gameView.resetInput();gameView.restoreView();paused=!foreground||panels.top()!=null;gameView.invalidate();
        if(engine.voyageCompleted())showVoyageSummary();
    }
    public void confirmNewGame(){
        confirm("Új kaland","Újrakezded? Ez felülírja a mentett kalandot és az utolsó élő mentést is.",
            "Új kaland",()->start(false));
    }
    public void returnToTitle(){
        visit.leave();
        if(!keep()){message(engine.notice);return;}
        gameView.closeIsland();gameView.resetInput();gameView.screen=GameView.TITLE;gameView.invalidate();
    }
    public void message(String text){panels.showNotice(text);}

    void showVoyageSummary(){
        panels.dismissAll();
        inventoryPanels.clearCrafting();
        LinearLayout content=list();
        content.addView(label("A hajó elkészült. Robinson elhagyhatja a szigetet.",17,GamePanels.IVORY));
        content.addView(label("Túlélt napok: "+engine.day,16,GamePanels.GOLD));
        if(engine.homestead.friday.helps())content.addView(label(engine.homestead.canoe.stays()?"Péntek a partról integet. A sziget az otthona, és mindig visszavár.":"Péntek is a fedélzeten van. Ketten indultok haza.",16,GamePanels.IVORY));
        if(!continuationMode)content.addView(label("A folytatás külön mentésből indul; a klasszikus befejezett állás megmarad.",15,Color.LTGRAY));
        Button finish=sheetButton(content,"Befejezés",true);
        Button adventure=sheetButton(content,continuationMode?"Hajózás a Csendes-zátonyra":"Új kaland: A Csendes-zátony",false);
        Button stay=sheetButton(content,"A szigeten maradok",false);
        GamePanels.Panel summary=panel("Véget ért a kaland",content,false);
        finish.setOnClickListener(v->{summary.dismiss();returnToTitle();});
        adventure.setOnClickListener(v->{summary.dismiss();if(continuationMode)sail();else openContinuation();});
        stay.setOnClickListener(v->summary.dismiss());
    }

    /** Opens the existing reef continuation, or starts it once. */
    void openContinuation(){
        if(continuationMode)return;
        if(unsavedNewAdventure&&!keep()){message(engine.notice);return;}
        GameEngine next=new GameEngine(data);
        try{
            SaveBackup.Snapshot continuation=SaveBackup.readContinuation(getFilesDir(),data);
            if(!quickSaves()&&RecoveryJournal.load(getFilesDir(),true,
                    new File(getFilesDir(),SaveBackup.CONTINUATION),next)){
                // Continue the local death transaction.
            }else if(continuation!=null){
                // readContinuation already salvages a damaged primary from
                // the living checkpoint; a dead primary with a living
                // checkpoint resumes from the checkpoint, as on the island.
                next.load(continuation.primary());
                if(quickSaves()&&next.isDead()&&continuation.checkpoint()!=null){
                    GameEngine living=new GameEngine(data);
                    living.load(continuation.checkpoint());
                    if(!living.isDead())next=living;
                }
            }else{
                next.load(engine.encodeSave());
                continuationMode=true;
                GameEngine fresh=next;
                try{
                    fresh.startReefAdventure(()->saveCurrent(fresh));
                }catch(IOException e){
                    continuationMode=false;
                    throw e;
                }
            }
        }catch(IOException e){
            continuationMode=false;
            message("A folytatást nem sikerült megnyitni. A klasszikus mentésed változatlan.");
            return;
        }
        continuationMode=true;
        if(night!=null){night.clock.removeCallbacks(night.update);night=null;}
        panels.dismissAll();
        engine=next;gameView.screen=GameView.WORLD;gameView.centerCamera();
        paused=!foreground;gameView.resetInput();
        if(!checkGameOver())save();
        gameView.invalidate();
    }

    /**
     * QA-only shortcut (.qatest package): opens the existing reef
     * continuation, or creates it once at the harbor, finale start.
     * The classic save is saved first and never overwritten by this.
     */
    void openQaReefTest(){
        if(!qaBuild()||continuationMode)return;
        if(gameView.screen!=GameView.TITLE&&!save()){message(engine.notice);return;}
        if(SaveBackup.hasContinuation(getFilesDir())){openContinuation();return;}
        GameEngine next=new GameEngine(data);
        continuationMode=true;
        try{
            next.startQaReefAdventure(()->saveCurrent(next));
        }catch(IOException e){
            continuationMode=false;
            message("A tesztfolytatást nem sikerült megnyitni. A klasszikus mentésed változatlan.");
            return;
        }
        if(night!=null){night.clock.removeCallbacks(night.update);night=null;}
        panels.dismissAll();
        engine=next;gameView.screen=GameView.WORLD;gameView.centerCamera();
        paused=!foreground;gameView.resetInput();
        gameView.invalidate();
    }
    /** QA-only: reef continuation with the answering light already seen. */
    void openQaGlowingPathTest(){
        if(!qaBuild())return;
        if(!continuationMode)openQaReefTest();
        if(!continuationMode)return;
        try{
            message(engine.startQaGlowingPath(()->saveCurrent(engine)));
        }catch(IOException e){
            message("A tesztállást nem sikerült menteni. A klasszikus mentésed változatlan.");
        }
        gameView.invalidate();
    }
    /** QA-only: Fog Island with supplies, in the QA package's own save. */
    void openQaFogTest(){
        if(!qaBuild())return;
        try{
            message(engine.startQaFogIsland(()->saveCurrent(engine)));
        }catch(IOException e){
            message("A tesztállást nem sikerült menteni. A klasszikus mentésed változatlan.");
        }
        gameView.screen=GameView.WORLD;gameView.centerCamera();gameView.invalidate();
    }
    /** QA-only: storm weather and lighthouse parts ready. */
    void openQaWeatherTest(){
        if(!qaBuild())return;
        try{
            message(engine.startQaWeatherEndgame(()->saveCurrent(engine)));
        }catch(IOException e){
            message("A tesztállást nem sikerült menteni. A klasszikus mentésed változatlan.");
        }
        journal();
    }

    int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
    LinearLayout list(){LinearLayout list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);list.setPadding(dp(14),dp(4),dp(14),dp(14));return list;}
    TextView label(String text,int size,int color){TextView t=new TextView(this);t.setText(Texts.t(text));t.setTextSize(size);t.setTextColor(Paper.ink(color));t.setTypeface(GamePanels.BODY);t.setPadding(0,dp(6),0,dp(6));return t;}

    void panelVisibilityChanged(boolean showing){
        paused=!foreground||showing;
        gameView.lastFrame=0;
        gameView.invalidate();
    }

    GamePanels.Panel panel(String title,LinearLayout content,boolean bottom){
        engine.stop();
        gameView.resetInput();
        return panels.show(title,content,bottom,()->{});
    }

    GamePanels.Panel detailPanel(String title,LinearLayout content,LinearLayout actions){
        engine.stop();
        gameView.resetInput();
        return panels.show(title,content,actions.getChildCount()==0?null:actions,true,()->{});
    }

    LinearLayout detailActions(){
        LinearLayout actions=list();
        actions.setPadding(dp(14),0,dp(14),dp(10));
        return actions;
    }

    private void confirm(String title,String message,String action,Runnable accepted){
        choice(title,message,action,accepted,()->{},null,null);
    }

    void choice(String title,String message,String action,Runnable accepted,Runnable cancelled,
                String alternative,Runnable alternativeAction){
        LinearLayout content=list();
        content.addView(label(message,16,GamePanels.IVORY));
        Button accept=sheetButton(content,action,true);
        Button other=alternative==null?null:sheetButton(content,alternative,false);
        Button cancel=sheetButton(content,"Mégsem",false);
        engine.stop();
        gameView.resetInput();
        GamePanels.Panel choice=panels.show(title,content,false,cancelled);
        accept.setOnClickListener(v->{choice.dismiss();accepted.run();});
        if(other!=null)other.setOnClickListener(v->{choice.dismiss();alternativeAction.run();});
        cancel.setOnClickListener(v->choice.cancel());
    }

    GamePanels.Panel progress(String message){
        LinearLayout content=list();
        content.addView(label(message,16,GamePanels.IVORY));
        engine.stop();
        gameView.resetInput();
        return panels.show("Mentésszinkron",content,false,null);
    }

    private ImageView icon(int id,int size){
        return inventoryPanels.icon(id, size);
    }
    public void inventory(){
        inventoryPanels.inventory();
    }
    void performWorldAction(GameView.WorldAction action){
        if(action.tool()==GameView.STRIKE){engine.combat.strike();return;}
        if(action.tool()==GameView.REST){
            if(engine.sit.sitting())engine.sit.cancel();else sitDown();
            gameView.invalidate();return;
        }
        engine.stop();
        gameView.runner.stop();
        gameView.releaseAction(action);
        if(action.tool()==GameView.PLACE||action.tool()==GameView.CANCEL_PLACE){
            Placement placement=gameView.placement;
            if(placement!=null&&(action.tool()==GameView.CANCEL_PLACE||placement.confirm(action.target())))gameView.placement=null;
            gameView.invalidate();
            return;
        }
        if(action.tool()==GameView.ROOM){gameView.room.act(action.target());return;}
        if(action.tool()==GameView.CAMP_STORAGE){
            if(engine.canOpenCampStorage(action.target()))campStorage(action.target());
            return;
        }
        if(action.tool()==GameView.COOK){
            if(engine.canCookAt(action.target()))campCooking(action.target());
            return;
        }
        if(action.tool()==GameView.TORCH){
            lightTorch();
            return;
        }
        if(action.tool()==GameView.TALE){CampPanel.story(this);return;}
        if(action.tool()==GameView.FILL){
            try{engine.say(engine.waters.fill(action.target(),()->saveCurrent(engine)));sound.play("fish_bite",1,0,1,0);}
            catch(IOException e){engine.say("A műveletet nem sikerült menteni. Próbáld újra.");}
            gameView.invalidate();
            return;
        }
        if(action.tool()==GameView.SWITCH){
            engine.exposure.switchTorch();
            sound.play(engine.exposure.burning()?"fire_light":"step_sand",.7f,0,1,0);
            gameView.invalidate();
            return;
        }
        if(action.tool()==GameView.SEA_PASSAGE){cross();return;}
        if(action.tool()==GameView.RAFT){board(action.target());return;}
        if(action.tool()==GameView.ISLANDS){IslandPanel.open(this);return;}
        if(action.tool()==GameView.CROSSING){sail();return;}
        if(action.tool()==GameView.STORY){
            performStoryAction();
            return;
        }
        if(action.tool()==GameView.PACK_TENT){
            try{
                if(engine.canPackCampItem(action.target())){
                    String name=data.items[engine.objectAt(action.target())].name;
                    if(engine.packCampItem(action.target(),()->saveCurrent(engine))){
                        sound.play("pick_wood",1,0,.9f,0);
                        engine.say("Felvetted: "+name+". A tarisznyából lerakhatod máshol.");
                    }
                }else if(engine.packTent(action.target(),()->saveCurrent(engine))){
                    sound.play("pick_leaves",1,0,.9f,0);
                    engine.say("A sátor a tarisznyában van.");
                }
            }catch(IOException e){engine.say("A felvételt nem sikerült menteni. Próbáld újra.");}
            gameView.invalidate();
            return;
        }
        if(action.tool()==GameView.BAMBOO_TOOL_MAP){
            int tool=engine.findObject(GameEngine.MACHETE_ITEM);
            if(tool>=0)gameView.openMap(tool);
            else message("A bambuszhoz bozótvágó kell. A sziget déli részén keresd.");
            return;
        }
        if(action.tool()!=GameView.INTERACT){
            String error=engine.startHarvest(action.tool(),action.target(),System.nanoTime());
            if(!error.isEmpty()){message(error);return;}
            if(!save()){
                engine.rollbackHarvestStart();
                message(engine.notice);
                gameView.invalidate();
                return;
            }
            gameView.screen=GameView.HARVEST;
            gameView.lastFrame=0;
            gameView.invalidate();
            return;
        }
        if(engine.interactionTarget()!=action.target())return;
        int item=engine.objectAt(action.target());
        if(item==GameEngine.PIRATE_SHIP&&engine.near(action.target(),1.8f)){
            showVoyageSummary();
            return;
        }
        if((item==18||item==84)&&engine.near(action.target(),1.8f)){
            crafting();
            return;
        }
        if(GameEngine.isWorkshop(item)&&engine.near(action.target(),1.8f)){
            showCrafting(false,item);
            return;
        }
        if(!engine.restTarget()){
            interact();
            return;
        }
        int tile=action.target();
        String recovery=engine.shortRestPreview();
        choice("Alvás vagy pihenés",engine.campPreview(tile)+"\n\n"+recovery,
            "Alvás",()->{
            if(engine.interactionTarget()!=tile||!engine.restTarget())return;
            if(quickSaves()&&!save()){message("Az alvást nem sikerült menteni. Próbáld újra.");return;}
            long end=System.currentTimeMillis()+engine.restMinutes(tile)*60_000L;
            String key=quickSaves()?restKey():"";
            if(quickSaves()&&(key.isEmpty()||!restState().edit().clear().putString("save",key).putInt("tile",tile)
                    .putLong("end",end).commit())){
                message("Az alvás időzítését nem sikerült menteni.");return;
            }
            new NightRest(tile,end).show();
        },()->{},"Pihenés",()->{if(engine.interactionTarget()==tile&&engine.restTarget())sitDown();});
    }

    /** Through the passage between two waters. */
    void sail(){
        gameView.room.crossing.go(()->{
            try{engine.say(IslandCrossing.sail(engine,()->saveCurrent(engine)));}
            catch(IOException e){engine.say("Az átkelést nem sikerült menteni. Próbáld újra.");}
            gameView.centerCamera();gameView.invalidate();
        },null);
    }
    void cross(){
        gameView.room.crossing.go(()->{
            try{engine.say(engine.crossSeaPassage(()->saveCurrent(engine)));}
            catch(IOException e){engine.say("Az átkelést nem sikerült menteni. Próbáld újra.");}
            gameView.centerCamera();gameView.invalidate();
        },null);
    }
    /** Onto the raft, or ashore from it. */
    void board(int raft){
        boolean wasAfloat=engine.afloat();
        try{
            engine.say(engine.useRaft(raft,()->saveCurrent(engine)));
            if(engine.afloat()!=wasAfloat)gameView.centerCamera();
        }catch(IOException e){
            engine.say("A tutaj állapotát nem sikerült menteni. Próbáld újra.");
        }
        gameView.invalidate();
    }
    /** To the Fog Island or back from it. */
    private void sail(boolean out){
        if(out)try{
            // With nothing kept yet: whether he can leave at all.
            message(engine.sailToFogIsland(()->{throw new IOException("asked only");}));
            return;
        }catch(IOException ready){}
        String[] told={""};
        gameView.room.crossing.go(()->{
            try{told[0]=out?engine.sailToFogIsland(()->saveCurrent(engine)):engine.returnFromFogIsland(()->saveCurrent(engine));}
            catch(IOException e){told[0]="A műveletet nem sikerült menteni. Próbáld újra.";}
            engine.say(told[0]);gameView.centerCamera();
        },()->message(told[0]));
    }

    private void performStoryAction(){
        try{
            switch(engine.storyAction()){
                case 1->{
                    String result=engine.lightSignalFire(()->saveCurrent(engine));
                    engine.say(result);
                    if(engine.storyHas(GameEngine.STORY_ANSWER_SEEN))
                        message("A túloldalról fény válaszolt.");
                    else message(result);
                }
                case 2->engine.say(engine.openReefShortcut(()->saveCurrent(engine)));
                case 4->{
                    String result=engine.readCoveLog(()->saveCurrent(engine));
                    engine.say(result);message(result);
                }
                case 5,6,7->{String result=engine.observeGlowingPath(()->saveCurrent(engine));engine.say(result);message(result);}
                case Homestead.FEED,Homestead.CATCH,Homestead.MILK,Homestead.PEN,Homestead.GARDEN,Homestead.CHEESE->HomesteadPanel.act(this,engine.storyAction());
                case Friday.LOOK,Friday.HEARTH,Friday.TALK,Friday.LIGHT->FridayPanel.open(this,engine.storyAction());
                case SeaLife.WATCH,SeaLife.READ,Canoe.LOOK,Canoe.BOAT,Hut.ENTER,Washed.TAKE->SeaPanel.open(this,engine.storyAction());
                case Discoveries.CAVE_ACTION->{if(!gameView.room.enterCave()){if(engine.finds.newAtCave())FindPanel.search(this);else NovaPanel.lake(this);}}
                case Discoveries.STASH_ACTION,Discoveries.DIG_ACTION->FindPanel.search(this);
                case 8->sail(true);
                case 9->sail(false);
                case 10->{String result=engine.repairLighthouse(()->saveCurrent(engine));engine.say(result);message(result);}
                case 11->{String result=engine.signalRescueShip(()->saveCurrent(engine));engine.say(result);message(result);}
                case 13->{String result=engine.tendLighthouse(()->saveCurrent(engine));engine.say(result);message(result);}
                case 14->{String result=engine.gatherPool(()->saveCurrent(engine));engine.say(result);message(result);}
                case NovaDeeds.HIVE,NovaDeeds.STARS,NovaDeeds.BRIDGE->NovaPanel.act(this,engine.storyAction());
                case 12->{String result=engine.drinkSpring(()->saveCurrent(engine));engine.say(result);message(result);}
                case 3->choice("Döntés a kikötőben",
                    "A jelzésre fény válaszolt. Hazatérsz, vagy maradsz még a szigeten?",
                    "Hazatérek",()->finaleChoice(true),()->{},
                    "Maradok még a szigeten",()->finaleChoice(false));
                default->{}
            }
        }catch(IOException e){
            engine.say("A műveletet nem sikerült menteni. Próbáld újra.");
        }
        gameView.invalidate();
    }
    private void finaleChoice(boolean home){
        try{
            String result=engine.chooseFinale(home,()->saveCurrent(engine));
            engine.say(result);
            if(home)message(result);
        }catch(IOException e){
            engine.say("A döntést nem sikerült menteni. Próbáld újra.");
        }
        gameView.invalidate();
    }

    RestAds ads=new RestAds();
    private final RewardOffers rewards=new RewardOffers(this);
    boolean inForeground(){return foreground;}
    private NightRest night;
    private SharedPreferences restState(){return getSharedPreferences("night-rest",MODE_PRIVATE);}
    private String restKey(){
        try{
            byte[] digest=java.security.MessageDigest.getInstance("SHA-256")
                .digest(java.nio.file.Files.readAllBytes(saveFile.toPath()));
            return android.util.Base64.encodeToString(digest,android.util.Base64.NO_WRAP);
        }catch(IOException|java.security.NoSuchAlgorithmException e){return "";}
    }
    private boolean restoreNight(){
        SharedPreferences state=restState();
        int tile=state.getInt("tile",-1);
        if(tile<0)return false;
        if(!quickSaves()||!engine.canRestAt(tile)||!state.getString("save","missing").equals(restKey())){
            state.edit().clear().apply();return false;
        }
        new NightRest(tile,state.getLong("end",0)).show();
        return true;
    }

    final class NightRest {
        final int tile;
        final GameEngine sleeper=engine;
        long end;
        GamePanels.Panel panel;
        TextView clock;
        Button skip,wake;
        boolean busy;
        final Runnable update=this::tick;
        NightRest(int tile,long deadline){
            this.tile=tile;
            // Keep the wall clock only for cold starts. During play, include deep sleep
            // and ignore changes to the device clock.
            long remaining=Math.max(0,Math.min(engine.restMinutes(tile)*60_000L,deadline-System.currentTimeMillis()));
            end=android.os.SystemClock.elapsedRealtime()+remaining;
        }
        boolean active(){return night==this&&engine==sleeper&&panel.isShowing()&&!isDestroyed();}
        void show(){
            night=this;
            LinearLayout content=list();
            clock=label("",30,GamePanels.GOLD);
            clock.setGravity(Gravity.CENTER);
            LinearLayout status=new LinearLayout(GameActivity.this);
            status.setGravity(Gravity.CENTER);
            status.addView(icon(sleeper.objectAt(tile),68));
            clock.setPadding(dp(18),0,0,0);
            status.addView(clock);
            content.addView(status);
            content.addView(label(quickSaves()?"Robinson alszik. Az idő akkor is telik, ha bezárod a játékot."
                :"Ébredéskor a játék ment, és a pályán folytathatod a kalandot.",16,GamePanels.IVORY));
            if(quickSaves()&&ads.freeSkip()){
                skip=sheetButton(content,"Alvás átugrása",true);
                skip.setOnClickListener(v->finishNow());
            }else if(ads.enabled()){
                skip=sheetButton(content,"Reklám megtekintése és ébredés",true);
                skip.setOnClickListener(v->requestAd());
            }
            wake=sheetButton(content,quickSaves()?"Felébredés jutalom nélkül":"Mentés és kilépés alvás nélkül",false);
            panel=panels.show("Alvás",content,false,this::clear);
            wake.setOnClickListener(v->{if(quickSaves())panel.cancel();else finish(false);});
            tick();
        }
        void clear(){
            clock.removeCallbacks(update);
            night=null;
            restState().edit().clear().commit();
        }
        void requestAd(){
            if(!active()||busy||!foreground)return;
            busy=true;
            skip.setEnabled(false);
            skip.setText(Texts.t("Reklám betöltése…"));
            ads.request(GameActivity.this,()->active()&&foreground&&android.os.SystemClock.elapsedRealtime()<end,
                this::earned,()->{
                    if(!active())return;
                    busy=false;
                    skip.setEnabled(true);
                    skip.setText(Texts.t("Reklám megtekintése és ébredés"));
                    tick();
                });
        }
        void finishNow(){
            if(!active()||end==0)return;
            end=0;
            restState().edit().putLong("end",0).commit();
            tick();
        }
        void earned(){if(busy)finishNow();}
        void tick(){
            clock.removeCallbacks(update);
            if(!active()||!foreground)return;
            long left=end-android.os.SystemClock.elapsedRealtime();
            if(left>0){
                long seconds=(left+999)/1000;
                clock.setText(String.format(Locale.ROOT,"%02d:%02d",seconds/60,seconds%60));
                clock.postDelayed(update,Math.min(1000,left));
                return;
            }
            finish(true);
        }
        void finish(boolean rested){
            if(!active()||!foreground)return;
            try{
                if(rested)sleeper.say(sleeper.longRest(tile,()->completeSleepSave(sleeper)));
                else completeSleepSave(sleeper);
                clear();panel.dismiss();
                if(!rested){returnToTitle();return;}
                message(sleeper.notice);gameView.invalidate();
            }catch(IOException e){
                clock.setText(Texts.t("Mentési hiba"));
                if(skip!=null)skip.setVisibility(View.GONE);
                wake.setText(Texts.t("Mentés újra"));
                wake.setOnClickListener(v->finish(rested));
            }
        }
    }

    /** The short rest (SitRest): no panel, he is seen sitting and the game goes on around him. */
    private void sitDown(){
        gameView.runner.stop();
        if(engine.sit.start())engine.say("Crusoe leül pihenni. Ha elindulsz, felkel.");
    }
    void rested(){
        GameEngine resting=engine;
        int tile=resting.interactionTarget();
        try {
            if(!resting.restTarget()||!resting.shortRest(tile,()->saveCurrent(resting)))resting.sit.recover();
            resting.say("Kipihented magad. Erő: "+Math.round(resting.energy)+", élet: "+Math.round(resting.health)+".");
        }catch(IOException e){
            message("A pihenést nem sikerült menteni. Próbáld újra.");
        }
    }

    private void campStorage(int tile){
        LinearLayout content=list();
        LinearLayout tabs=new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        Button pack=panels.button("Tarisznya",true);
        Button stored=panels.button("Elrakva",false);
        for(Button tab:new Button[]{pack,stored})tabs.addView(tab,new LinearLayout.LayoutParams(0,-2,1));
        content.addView(tabs);
        LinearLayout listing=new LinearLayout(this);
        listing.setOrientation(LinearLayout.VERTICAL);
        content.addView(listing);
        pack.setOnClickListener(v->showCampItems(tile,false,listing,pack,stored));
        stored.setOnClickListener(v->showCampItems(tile,true,listing,pack,stored));
        showCampItems(tile,false,listing,pack,stored);
        panel("Tábori tároló",content,true);
    }

    private void campCooking(int tile){
        LinearLayout listing=list();
        showCampfireFood(tile,listing);
        panel("Főzés a tűznél",listing,true);
    }

    private void showCampfireFood(int tile,LinearLayout listing){
        listing.removeAllViews();
        ArrayList<LinearLayout> cards=new ArrayList<>();
        for(int item=0;item<data.items.length;item++){
            if(engine.inventory[item]<=0||!engine.isCampfireFood(item))continue;
            int id=item;
            LinearLayout card=inventoryPanels.itemCard(id,"× "+engine.inventory[id],InventoryPanels.CardStyle.NORMAL);
            card.setTag("camp-food:"+id);
            card.setOnClickListener(v->campfireFoodDetails(tile,id,listing));
            cards.add(card);
        }
        if(cards.isEmpty()){
            listing.addView(label("Nincs nálad tűzön elkészíthető étel.",16,GamePanels.IVORY));
        }else inventoryPanels.addCards(listing,cards,false);
        NovaPanel.experiment(this,tile,listing,()->showCampfireFood(tile,listing));
    }

    private void campfireFoodDetails(int tile,int id,LinearLayout listing){
        LinearLayout content=list();
        LinearLayout actions=detailActions();
        content.addView(icon(id,58));
        boolean harmful=data.items[id].attributes[6]<0;
        content.addView(label(engine.consumptionPreview(id),17,harmful?0xffe5a18a:0xffb7d2a1));
        if(harmful)content.addView(label("Vigyázat: ez a tárgy életet vesz el!",17,0xffe5a18a));
        String help=Meals.help(engine,id);
        if(!help.isEmpty())content.addView(label(help,15,GamePanels.GOLD));
        content.addView(label("Ha elkészíted, a tarisznyádba kerül, és bárhol megeheted.",15,Color.LTGRAY));
        int most=Kitchen.most(engine,id);String verb=Kitchen.boiled(id)?"Megfőzöm":"Megsütöm";
        Button one=sheetButton(actions,verb,true),all=most>1?sheetButton(actions,verb+" mind (×"+most+")",false):null;
        one.setEnabled(most>0);
        int[] amount={1};
        LinearLayout raw=requirement(content,id,1,engine.inventory[id],"Nálad / szükséges");
        content.addView(Amounts.row(this,most,n->{
            amount[0]=n;Amounts.label(one,verb,n);
            InventoryPanels.need(raw,id,n,engine.inventory[id],"Nálad / szükséges");
        }),1);
        Button eat=sheetButton(actions,"Elkészítés és fogyasztás",false);
        GamePanels.Panel detail=detailPanel(data.items[id].name,content,actions);
        one.setOnClickListener(v->cook(tile,id,amount[0],detail,listing));
        if(all!=null)all.setOnClickListener(v->cook(tile,id,most,detail,listing));
        eat.setOnClickListener(v->{
            try{
                String result=engine.cookAndEat(tile,id,
                    ()->saveCurrent(engine));
                if(checkGameOver(true))return;
                engine.say(result);
                detail.dismiss();
                showCampfireFood(tile,listing);
                message(result);
            }catch(IOException e){
                message("Az étkezést nem sikerült menteni. Próbáld újra.");
            }
        });
    }

    void lightTorch(){
        try{engine.exposure.lightTorch(()->saveCurrent(engine));sound.play("fire_light",1,0,1,0);}
        catch(IOException e){engine.say("A fáklyát nem sikerült menteni. Próbáld újra.");}
        gameView.invalidate();
    }
    private void cook(int tile,int id,int amount,GamePanels.Panel detail,LinearLayout listing){
        try{
            String result=Kitchen.cook(engine,tile,id,amount,()->saveCurrent(engine));
            engine.say(result);
            detail.dismiss();
            showCampfireFood(tile,listing);
            message(result);
        }catch(IOException e){message("A műveletet nem sikerült menteni. Próbáld újra.");}
    }

    private void showCampItems(int tile,boolean take,LinearLayout listing,Button pack,Button stored){
        pack.setEnabled(take);stored.setEnabled(!take);
        listing.removeAllViews();
        ArrayList<LinearLayout> cards=new ArrayList<>();
        for(int item=0;item<data.items.length;item++){
            int amount=take?engine.campAmount(item):engine.inventory[item];
            if(amount==0)continue;
            int id=item;
            LinearLayout card=inventoryPanels.itemCard(id,"× "+amount,InventoryPanels.CardStyle.NORMAL);
            card.setTag("camp-item:"+id);
            card.setOnClickListener(v->campItem(tile,id,take,()->showCampItems(tile,take,listing,pack,stored)));
            cards.add(card);
        }
        if(cards.isEmpty()){
            listing.addView(label(take?"A tároló üres.":"A tarisznya üres.",16,GamePanels.IVORY));
        }else inventoryPanels.addCards(listing,cards,false);
    }

    private void campItem(int tile,int item,boolean take,Runnable refresh){
        LinearLayout content=list();
        LinearLayout actions=detailActions();
        content.addView(icon(item,58));
        TextView amounts=label("",15,GamePanels.IVORY);
        content.addView(amounts);
        Button one=sheetButton(actions,take?"Kiveszek egyet":"Elrakok egyet",true);
        String allLabel=take?"Mindent kiveszek":"Mindent elrakok";
        Button bulk=sheetButton(actions,allLabel,false);
        Runnable sync=()->{
            int limit=engine.campTransferLimit(tile,item,take);
            amounts.setText(Texts.t("Tarisznya · "+engine.inventory[item]+"    Tároló · "+engine.campAmount(item)));
            one.setEnabled(limit>0);
            int source=take?engine.campAmount(item):engine.inventory[item];
            String quantityLabel=(take?"Kiveszek × ":"Elrakok × ")+limit;
            bulk.setText(Texts.t(limit>1&&limit<source?quantityLabel:allLabel));
            bulk.setEnabled(limit>1);
        };
        one.setOnClickListener(v->moveCampItems(tile,item,1,take,refresh,sync));
        bulk.setOnClickListener(v->moveCampItems(tile,item,
            engine.campTransferLimit(tile,item,take),take,refresh,sync));
        sync.run();
        detailPanel(data.items[item].name,content,actions);
    }

    private void moveCampItems(int tile,int item,int count,boolean take,Runnable refresh,Runnable sync){
        try {
            if(engine.transferCampItems(tile,item,count,take,()->saveCurrent(engine))){
                refresh.run();
                sync.run();
            }
        }catch(IOException e){
            message("A tárolást nem sikerült menteni. Próbáld újra.");
        }
    }

    private void interact(){
        int tile=engine.interactionTarget();
        int source=tile<0?-1:engine.objectAt(tile);
        int bonus=source==ExpansionCatalog.FISH_TRAP?40:source;
        boolean mayReward=ads.enabled()&&bonus>=0&&(source==ExpansionCatalog.FISH_TRAP
            ||ResourceRespawn.isRecurringResource(source+1));
        int before=mayReward?engine.inventory[bonus]:0;
        String result;
        try{
            result=engine.interact(
                ()->saveCurrent(engine));
        }catch(IOException e){
            message("A műveletet nem sikerült menteni. Próbáld újra.");
            gameView.invalidate();
            return;
        }
        if(mayReward)rewards.earned(engine,bonus,engine.inventory[bonus]-before,1);
        engine.say(result);
        message(result);
        checkGameOver(true);
        gameView.invalidate();
    }

    public void crafting(){
        inventoryPanels.crafting();
    }
    private void showCrafting(boolean readyOnly,int workshop){
        inventoryPanels.showCrafting(readyOnly, workshop);
    }
    LinearLayout requirement(LinearLayout content,int id,int need,int have,String kind){
        return inventoryPanels.requirement(content, id, need, have, kind);
    }
    void recipeDetails(GameData.Recipe recipe,boolean readyOnly,int workshop){
        inventoryPanels.recipeDetails(recipe, readyOnly, workshop);
    }
    void addRecipeMapButton(LinearLayout row,int item,String tagPrefix){
        inventoryPanels.addRecipeMapButton(row, item, tagPrefix);
    }
    void openQaQuestTest(){
        journalPanel.openQaQuestTest();
    }
    void progressBar(LinearLayout parent,String tag,int value,int target){
        LinearLayout track=new LinearLayout(this);
        track.setTag(tag);
        track.setBackground(panels.surface(Paper.DULL,3,Paper.TAN));
        LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(-1,dp(5));
        bar.bottomMargin=dp(6);
        parent.addView(track,bar);
        int progress=Math.min(target,value);
        track.setWeightSum(target);
        if(progress>0){
            View fill=new View(this);
            fill.setBackground(panels.surface(progress==target?Paper.GOOD:Paper.RUST,3,Color.TRANSPARENT));
            track.addView(fill,new LinearLayout.LayoutParams(0,-1,progress));
        }
    }
    /** This device has been through the guided first day; a new adventure starts without it. */
    void firstDayDone(){settings.edit().putBoolean("firstDayDone",true).apply();}
    void leaveFirstDay(){
        confirm("Első napi útmutató","Kihagyod az útmutatót? A következő célt a Naplóban mindig megtalálod.","Kihagyom",()->{
            engine.firstDay.skip();firstDayDone();save();gameView.invalidate();
        });
    }
    public void journal(){
        journalPanel.journal();
    }
    Button sheetButton(LinearLayout content,String title,boolean primary){
        Button button=panels.button(title,primary);
        LinearLayout.LayoutParams position=new LinearLayout.LayoutParams(-1,-2);
        position.topMargin=dp(6);
        content.addView(button,position);
        return button;
    }
    /** The pause is the settings page itself, with the actions of a running game on it. */
    public void pauseMenu(){settings();}
    void saveNow(){if(save())engine.say("A kalandot elmentettem.");}
    boolean bonusAvailable(){return rewards.available();}
    void openBonus(){rewards.open(()->saveCurrent(engine));}
    void leaveToTitle(){
        returnToTitle();
    }
    /**
     * PC billentyűzet (Google Play Games on PC): az Esc a vissza gomb, a WASD és a
     * nyilak az érintőkar, a Shift a futás, az Enter/Space a fő műveletgomb.
     * Szövegmezőben a betűk a mezőé maradnak.
     */
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        int code=event.getKeyCode();
        if(code==KeyEvent.KEYCODE_ESCAPE){
            if(event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()==0)onBackPressed();
            return true;
        }
        if(!(getCurrentFocus() instanceof EditText)){
            if(gameView.pcKeys.event(code,event.getAction()))return true;
            if(event.getAction()==KeyEvent.ACTION_DOWN&&event.getRepeatCount()==0
                    &&(code==KeyEvent.KEYCODE_ENTER||code==KeyEvent.KEYCODE_SPACE)
                    &&gameView.keyMainAction())return true;
        }
        return super.dispatchKeyEvent(event);
    }
    @Override public void onBackPressed(){
        GamePanels.Panel active=panels.top();
        if(active!=null){active.cancel();return;}
        if(gameView.photo.on)gameView.photo.close();
        else if(gameView.screen==GameView.DEAD)returnToTitle();
        else if(gameView.screen==GameView.HARVEST)gameView.closeHarvest();
        else if(gameView.screen==GameView.MAP)gameView.closeMap();
        else if(gameView.screen==GameView.WORLD&&gameView.placement!=null)gameView.placement=null;
        else if(gameView.screen==GameView.WORLD&&engine.homestead.room.held()>=0)engine.homestead.room.letGo();
        else if(gameView.screen==GameView.WORLD)pauseMenu();
        else super.onBackPressed();
    }
    @Override protected void onPause(){super.onPause();foreground=false;paused=true;sound.pause();gameView.rest();gameView.resetInput();
        if(night!=null)night.clock.removeCallbacks(night.update);
        if(quickSaves()){if(night==null&&!gameView.saveFinishedHarvestOnPause())save();}
        else{gameView.saveFinishedHarvestOnPause();if(gameView.screen!=GameView.TITLE&&!engine.isDead()&&keep())daySave.saved();}}
    @Override protected void onResume(){super.onResume();foreground=true;sound.resume();if(night!=null)night.tick();paused=panels!=null&&panels.top()!=null;if(gameView!=null){gameView.lastFrame=0;gameView.invalidate();}}
    @Override public void onWindowFocusChanged(boolean focused){super.onWindowFocusChanged(focused);if(focused)FullScreen.enter(this);}
    @Override public void onTrimMemory(int level){
        super.onTrimMemory(level);
        if(level>=TRIM_MEMORY_BACKGROUND||level==TRIM_MEMORY_RUNNING_CRITICAL)if(gameView!=null)gameView.standby.drop();
    }
    @Override protected void onDestroy(){
        if(night!=null){night.clock.removeCallbacks(night.update);night=null;}
        if(gameView!=null){gameView.closeIsland();gameView.standby.drop();}
        if(saveSync!=null)saveSync.close();
        if(drive!=null)drive.close();
        if(sound!=null)sound.close();
        super.onDestroy();
    }
}
