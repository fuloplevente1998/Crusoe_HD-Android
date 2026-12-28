package hu.crusoe.standalone;

import android.app.Activity;
import android.content.res.ColorStateList;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.graphics.Color;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;

public final class GameActivity extends Activity {
    private static final long SHORT_REST_MILLIS=10_000;
    public GameData data;
    public GameEngine engine;
    public GameView gameView;
    public boolean paused;
    public String versionLabel="alpha";
    GamePanels panels;
    private GamePanels.Panel shortRestPanel;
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
        privacy.addView(label(ads.enabled()?"A választható jutalmazott hirdetést a Google AdMob biztosítja. A Google hálózati és eszközadatokat kezelhet. A pihenés reklám nélkül is működik. A mentés a készüléken vagy a választott tárhelyen marad.":getString(R.string.privacy_text),16,Color.WHITE));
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
    private boolean checkGameOver(boolean alreadySaved){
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

    private void showVoyageSummary(){
        panels.dismissAll();
        currentCraft=null;
        LinearLayout content=list();
        content.addView(label("A hajó elkészült. Robinson elhagyhatja a szigetet.",17,GamePanels.IVORY));
        content.addView(label("Túlélt napok: "+engine.day,16,GamePanels.GOLD));
        if(engine.homestead.friday.helps())content.addView(label(engine.homestead.canoe.stays()?"Péntek a partról integet. A sziget az otthona, és mindig visszavár.":"Péntek is a fedélzeten van. Ketten indultok haza.",16,GamePanels.IVORY));
        content.addView(label("A folytatás külön mentésből indul; a klasszikus befejezett állás megmarad.",15,Color.LTGRAY));
        Button finish=sheetButton(content,"Befejezés",true);
        Button adventure=sheetButton(content,"Új kaland: A Csendes-zátony",false);
        Button stay=sheetButton(content,"A szigeten maradok",false);
        GamePanels.Panel summary=panel("Véget ért a kaland",content,false);
        finish.setOnClickListener(v->{summary.dismiss();returnToTitle();});
        adventure.setOnClickListener(v->{summary.dismiss();openContinuation();});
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
    TextView label(String text,int size,int color){TextView t=new TextView(this);t.setText(Texts.t(text));t.setTextSize(size);t.setTextColor(color);t.setTypeface(GamePanels.BODY);t.setPadding(0,dp(6),0,dp(6));return t;}

    void panelVisibilityChanged(boolean showing){
        paused=!foreground||showing;
        gameView.lastFrame=0;
        gameView.invalidate();
    }

    private GamePanels.Panel panel(String title,LinearLayout content,boolean bottom){
        engine.stop();
        gameView.resetInput();
        return panels.show(title,content,bottom,()->{});
    }

    private GamePanels.Panel detailPanel(String title,LinearLayout content,LinearLayout actions){
        engine.stop();
        gameView.resetInput();
        return panels.show(title,content,actions.getChildCount()==0?null:actions,true,()->{});
    }

    private LinearLayout detailActions(){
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
        ImageView image=new ImageView(this);image.setImageDrawable(gameView.itemArt.icon(id));
        image.setContentDescription(Texts.t(data.items[id].name));image.setTag("icon:"+id);
        image.setLayoutParams(new LinearLayout.LayoutParams(dp(size),dp(size)));return image;
    }
    private enum CardStyle { NORMAL, HIGHLIGHT, MISSING }

    private LinearLayout itemCard(int id,String subtitle,CardStyle style){
        boolean highlighted=style==CardStyle.HIGHLIGHT;
        LinearLayout card=new LinearLayout(this);card.setOrientation(LinearLayout.VERTICAL);card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(dp(4),dp(4),dp(4),dp(5));
        card.setBackground(new android.graphics.drawable.RippleDrawable(
            ColorStateList.valueOf(0x44edc37e),
            highlighted?panels.shaded(0xff886332,0xff393220,13,GamePanels.GOLD)
                :panels.shaded(0xff1d433f,0xff102f30,13,0xff45665b),null));
        card.addView(icon(id,40));
        TextView title=label(data.items[id].name,14,GamePanels.IVORY);
        title.setPadding(0,0,0,0);title.setGravity(Gravity.CENTER);card.addView(title);
        int tint=highlighted?GamePanels.GOLD:style==CardStyle.MISSING?0xffe6bc9a:0xffbddbc9;
        TextView status=label(subtitle,12,tint);
        status.setPadding(0,dp(1),0,0);status.setGravity(Gravity.CENTER);card.addView(status);
        card.setClickable(true);card.setFocusable(true);return card;
    }
    private void addCards(LinearLayout list,java.util.List<LinearLayout> cards,boolean compact){
        if(compact)list.setPadding(dp(6),list.getPaddingTop(),dp(6),list.getPaddingBottom());
        LinearLayout grid=new LinearLayout(this){
            private int columns;
            @Override protected void onMeasure(int widthSpec,int heightSpec){
                float scale=Math.max(1,getResources().getConfiguration().fontScale);
                int cell=dp((compact?78:94)*scale);
                int count=Math.max(2,Math.min(compact?6:4,MeasureSpec.getSize(widthSpec)/cell));
                if(columns!=count){
                    columns=count;
                    removeAllViews();
                    int gap=dp(compact?2:3);
                    for(int i=0;i<cards.size();i+=columns){
                        LinearLayout row=new LinearLayout(getContext());
                        row.setWeightSum(columns);
                        for(int n=i;n<Math.min(i+columns,cards.size());n++){
                            LinearLayout card=cards.get(n);
                            if(card.getParent()!=null)((ViewGroup)card.getParent()).removeView(card);
                            LayoutParams params=new LayoutParams(0,-1,1);
                            params.setMargins(gap,gap,gap,gap);
                            row.addView(card,params);
                        }
                        addView(row,new LayoutParams(-1,-2));
                    }
                }
                super.onMeasure(widthSpec,heightSpec);
            }
        };
        grid.setOrientation(LinearLayout.VERTICAL);
        // Keep cards accessible before the first layout pass.
        for(LinearLayout card:cards){
            if(compact)card.setPadding(dp(2),dp(3),dp(2),dp(4));
            grid.addView(card);
        }
        list.addView(grid,new LinearLayout.LayoutParams(-1,-2));
    }
    private void updateBagSummary(TextView summary){
        int kinds=0,total=0,worn=0;
        for(int id=0;id<engine.inventory.length;id++){
            boolean equipped=engine.isWorn(id);
            if(equipped)worn++;
            if(engine.inventory[id]>0||equipped)kinds++;
            total+=engine.inventory[id];
        }
        summary.setText(Texts.english ? kinds+" types  ·  "+total+" in bag  ·  "+worn+" worn"
            : kinds+" féle  ·  "+total+" db a táskában  ·  "+worn+" viselve");
    }

    public void inventory(){
        LinearLayout content=list();ArrayList<LinearLayout> cards=new ArrayList<>();
        TextView summary=label("",14,GamePanels.GOLD);
        summary.setTag("bag-summary");
        updateBagSummary(summary);
        content.addView(summary);
        for(int id=0;id<data.items.length;id++)if(engine.inventory[id]>0||engine.isWorn(id)){
            final int item=id;String status=engine.isWorn(id)?"Viselve":"× "+engine.inventory[id];
            LinearLayout card=itemCard(id,status,engine.isWorn(id)?CardStyle.HIGHLIGHT:CardStyle.NORMAL);card.setTag("inventory:"+id);
            if(engine.isWorn(id)){
                TextView badge=(TextView)card.getChildAt(2);
                badge.setBackground(panels.surface(GamePanels.GOLD,7,Color.TRANSPARENT));
                badge.setTextColor(0xff17342b);
                badge.setPadding(dp(6),0,dp(6),0);
            }
            card.setContentDescription(Texts.t(data.items[id].name+", "+status));
            card.setOnClickListener(v->itemDetails(item,card));
            if(engine.isWorn(id))cards.add(0,card);
            else cards.add(card);
        }
        if(cards.isEmpty()){content.addView(label("Még üres a tarisznyád.",20,Color.WHITE));content.addView(label("Sétálj egy tárgyhoz, majd koppints a Felvétel gombra. A kés a parton lévő láda mellett hever.",16,Color.LTGRAY));}
        else addCards(content,cards,true);
        panel("Tarisznya",content,true).onReveal=()->updateBagSummary(summary);
    }
    private void itemDetails(int id,LinearLayout card){
        LinearLayout content=list();
        LinearLayout actions=detailActions();
        LinearLayout overview=new LinearLayout(this);overview.setGravity(Gravity.CENTER_VERTICAL);
        overview.addView(icon(id,62));
        TextView count=label("Nálad: "+engine.inventory[id],17,GamePanels.GOLD);
        overview.addView(count);content.addView(overview);
        content.addView(label(data.items[id].description,16,Color.LTGRAY));
        if(engine.isClothing(id)){
            boolean worn=engine.isWorn(id);
            content.addView(label(engine.clothingProtection(id),16,Color.LTGRAY));
            if(worn)content.addView(label("Viselve",15,GamePanels.GOLD));
            sheetButton(actions,worn?"Leveszem":"Felveszem",true).setOnClickListener(v->{
                try {
                    if(engine.toggleClothing(id,()->saveCurrent(engine))){
                        panels.dismissAll();inventory();
                    }
                }catch(IOException e){message("A ruházat változását nem sikerült menteni.");}
            });
        }
        if(id==GameEngine.TENT_ITEM||GameEngine.isMovableCampItem(id)){
            sheetButton(actions,id==GameEngine.TENT_ITEM?"Felállítás":"Lerakás",true).setOnClickListener(v->choosePlace(id,false));
        }
        if(data.items[id].attributes[1]>=0){
            content.addView(label(engine.consumptionPreview(id),17,data.items[id].attributes[6]<0?0xffe5a18a:0xffb7d2a1));
            int tool=data.items[id].attributes[1];
            if(tool>0)content.addView(label(tool==GameEngine.CAMPFIRE_ITEM
                ?"Szükséges: "+data.items[tool].name+" a közelben · a tűz megmarad."
                :"Szükséges: "+data.items[tool].name+" · az eszköz megmarad.",15,Color.LTGRAY));
            if(data.items[id].attributes[6]<0)content.addView(label("Vigyázat: ez a tárgy életet vesz el!",17,0xffe5a18a));
            String need=engine.consumptionRequirement(id);
            if(!need.isEmpty())content.addView(label(need,15,0xffe5a18a));
            Button eat=sheetButton(actions,"Fogyasztás",true);eat.setEnabled(need.isEmpty());
            eat.setOnClickListener(v->{
                String result;
                try{
                    result=engine.eatAndSave(id,
                        ()->saveCurrent(engine));
                }catch(IOException e){
                    message("Az étkezést nem sikerült menteni. Próbáld újra.");
                    return;
                }
                engine.say(result);message(result);
                count.setText(Texts.t("Nálad: "+engine.inventory[id]));
                eat.setEnabled(engine.consumptionRequirement(id).isEmpty());
                ((TextView)card.getChildAt(2)).setText("× "+engine.inventory[id]);
                card.setContentDescription(Texts.t(data.items[id].name)+", × "+engine.inventory[id]);
                if(engine.inventory[id]==0)card.setVisibility(View.GONE);
                checkGameOver(true);
            });
        }
        detailPanel(data.items[id].name,content,actions);
    }
    /** Closes the panels and lets the player pick a tile around Robinson. */
    private void choosePlace(int item,boolean build){
        HutRoom room=engine.homestead.room;
        if(room.inside()){
            if(build){message("Ezt a szabadban építheted meg. Előbb lépj ki.");return;}
            int before=engine.inventory[item];
            try{room.place().bring(item,()->saveCurrent(engine));}
            catch(IOException e){engine.say("A műveletet nem sikerült menteni. Próbáld újra.");}
            if(engine.inventory[item]<before){panels.dismissAll();sound.play("put_down",1,0,1,0);}else message(engine.notice);
            gameView.invalidate();
            return;
        }
        gameView.placement=Placement.begin(this,item,build);
        if(gameView.placement!=null)panels.dismissAll();
        else message(build?"Nincs szabad építési hely a közelben.":"A lerakáshoz keress szabad, száraz helyet.");
    }
    void performWorldAction(GameView.WorldAction action){
        if(action.tool()==GameView.STRIKE){engine.combat.strike();return;}
        engine.stop();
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
            try{engine.exposure.lightTorch(()->saveCurrent(engine));sound.play("fire_light",1,0,1,0);}
            catch(IOException e){engine.say("A fáklyát nem sikerült menteni. Próbáld újra.");}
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
        choice("Pihenés a táborban",engine.campPreview(tile)+"\n\n"+recovery,
            "Hosszú pihenés",()->{
            if(engine.interactionTarget()!=tile||!engine.restTarget())return;
            if(quickSaves()&&!save()){message("A pihenést nem sikerült menteni. Próbáld újra.");return;}
            long end=System.currentTimeMillis()+engine.restMinutes(tile)*60_000L;
            String key=quickSaves()?restKey():"";
            if(quickSaves()&&(key.isEmpty()||!restState().edit().clear().putString("save",key).putInt("tile",tile)
                    .putLong("end",end).commit())){
                message("A pihenés időzítését nem sikerült menteni.");return;
            }
            new NightRest(tile,end).show();
        },()->{},"Rövid pihenés",()->startShortRest(tile));
    }

    /** Through the passage between two waters. */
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
                case Homestead.FEED,Homestead.CATCH,Homestead.MILK,Homestead.PEN,Homestead.GARDEN->HomesteadPanel.act(this,engine.storyAction());
                case Friday.LOOK,Friday.HEARTH,Friday.TALK,Friday.LIGHT->FridayPanel.open(this,engine.storyAction());
                case SeaLife.WATCH,SeaLife.READ,Canoe.LOOK,Canoe.BOAT,Hut.ENTER,Washed.TAKE->SeaPanel.open(this,engine.storyAction());
                case Discoveries.CAVE_ACTION->{if(!gameView.room.enterCave())FindPanel.search(this);}
                case Discoveries.STASH_ACTION,Discoveries.DIG_ACTION->FindPanel.search(this);
                case 8->sail(true);
                case 9->sail(false);
                case 10->{String result=engine.repairLighthouse(()->saveCurrent(engine));engine.say(result);message(result);}
                case 11->{String result=engine.signalRescueShip(()->saveCurrent(engine));engine.say(result);message(result);}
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
            content.addView(label(quickSaves()?"Robinson pihen. Az idő akkor is telik, ha bezárod a játékot."
                :"Ébredéskor a játék ment, és a pályán folytathatod a kalandot.",16,GamePanels.IVORY));
            if(quickSaves()&&ads.freeSkip()){
                skip=sheetButton(content,"Pihenés átugrása",true);
                skip.setOnClickListener(v->finishNow());
            }else if(ads.enabled()){
                skip=sheetButton(content,"Reklám megtekintése és ébredés",true);
                skip.setOnClickListener(v->requestAd());
            }
            wake=sheetButton(content,quickSaves()?"Felébredés jutalom nélkül":"Mentés és kilépés pihenés nélkül",false);
            panel=panels.show("Hosszú pihenés",content,false,this::clear);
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

    private void startShortRest(int tile){
        if(engine.interactionTarget()!=tile||!engine.restTarget())return;
        GameEngine resting=engine;
        LinearLayout content=list();
        TextView remaining=label("10 mp",18,GamePanels.IVORY);
        content.addView(remaining);
        Button cancel=sheetButton(content,"Mégsem",false);
        CountDownTimer timer=new CountDownTimer(SHORT_REST_MILLIS,1000){
            @Override public void onTick(long millisLeft){
                remaining.setText(((millisLeft+999)/1000)+(Texts.english?" s":" mp"));
            }

            @Override public void onFinish(){
                GamePanels.Panel rest=shortRestPanel;
                shortRestPanel=null;
                if(rest==null||!rest.isShowing())return;
                rest.dismiss();
                if(!foreground||engine!=resting)return;
                try {
                    if(resting.shortRest(tile,()->saveCurrent(resting))){
                        resting.say("Megpihentél. Élet: "+Math.round(resting.health)+".");
                        gameView.invalidate();
                    }
                }catch(IOException e){
                    message("A pihenést nem sikerült menteni. Próbáld újra.");
                }
            }
        };
        GamePanels.Panel rest=panels.show("Rövid pihenés",content,false,()->{
            timer.cancel();
            shortRestPanel=null;
        });
        shortRestPanel=rest;
        cancel.setOnClickListener(v->rest.cancel());
        timer.start();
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
            LinearLayout card=itemCard(id,"× "+engine.inventory[id],CardStyle.NORMAL);
            card.setTag("camp-food:"+id);
            card.setOnClickListener(v->campfireFoodDetails(tile,id,listing));
            cards.add(card);
        }
        if(cards.isEmpty()){
            listing.addView(label("Nincs nálad tűzön elkészíthető étel.",16,GamePanels.IVORY));
        }else addCards(listing,cards,false);
    }

    private void campfireFoodDetails(int tile,int id,LinearLayout listing){
        LinearLayout content=list();
        LinearLayout actions=detailActions();
        content.addView(icon(id,58));
        boolean harmful=data.items[id].attributes[6]<0;
        content.addView(label(engine.consumptionPreview(id),17,harmful?0xffe5a18a:0xffb7d2a1));
        if(harmful)content.addView(label("Vigyázat: ez a tárgy életet vesz el!",17,0xffe5a18a));
        content.addView(label("Ha elkészíted, a tarisznyádba kerül, és bárhol megeheted.",15,Color.LTGRAY));
        int most=Kitchen.most(engine,id);String verb=Kitchen.boiled(id)?"Megfőzöm":"Megsütöm";
        Button one=sheetButton(actions,verb,true),all=most>1?sheetButton(actions,verb+" mind (×"+most+")",false):null;
        one.setEnabled(most>0);
        Button eat=sheetButton(actions,"Elkészítés és fogyasztás",false);
        GamePanels.Panel detail=detailPanel(data.items[id].name,content,actions);
        one.setOnClickListener(v->cook(tile,id,1,detail,listing));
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
            LinearLayout card=itemCard(id,"× "+amount,CardStyle.NORMAL);
            card.setTag("camp-item:"+id);
            card.setOnClickListener(v->campItem(tile,id,take,()->showCampItems(tile,take,listing,pack,stored)));
            cards.add(card);
        }
        if(cards.isEmpty()){
            listing.addView(label(take?"A tároló üres.":"A tarisznya üres.",16,GamePanels.IVORY));
        }else addCards(listing,cards,false);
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

    public void crafting(){showCrafting(false,-1);}
    private GamePanels.Panel currentCraft;
    private void showCrafting(boolean readyOnly,int workshop){
        LinearLayout content=list();int readyCount=0;
        ArrayList<GameData.Recipe> recipes=new ArrayList<>();
        for(GameData.Recipe recipe:data.recipes){
            if(workshop>=0&&recipe.context!=workshop&&!recipe.usesTool(workshop))continue;
            recipes.add(recipe);
            if(engine.missing(recipe).isEmpty())readyCount++;
        }
        TextView readyLabel=label("Elkészíthető: "+readyCount+" / "+recipes.size(),16,GamePanels.GOLD);
        readyLabel.setGravity(Gravity.CENTER);
        content.addView(readyLabel);
        progressBar(content,"ready-progress",readyCount,recipes.size());
        Button toggle=sheetButton(content,readyOnly?"Összes recept":"Csak az elkészíthetők",false);
        if(workshop<0&&engine.inIsland())sheetButton(content,"Karám és veteményes",false).setOnClickListener(v->HomesteadPanel.plans(this));
        recipes.sort(Comparator.comparingInt(r->engine.missing(r).isEmpty()?0:1));
        ArrayList<LinearLayout> cards=new ArrayList<>();
        for(GameData.Recipe r:recipes){
            boolean ready=engine.missing(r).isEmpty();if(readyOnly&&!ready)continue;
            LinearLayout card=itemCard(r.item,ready?"Elkészíthető":"Hiányos",ready?CardStyle.HIGHLIGHT:CardStyle.MISSING);card.setTag("recipe:"+r.item);
            card.setContentDescription(Texts.t(data.items[r.item].name+", "+(ready?"elkészíthető":"hozzávalók hiányoznak")));
            card.setOnClickListener(v->recipeDetails(r,readyOnly,workshop));cards.add(card);
        }
        if(cards.isEmpty())content.addView(label("Még nincs elég alapanyagod vagy eszközöd. Az összes receptnél láthatod, mire van szükséged.",16,Color.WHITE));
        else addCards(content,cards,true);
        currentCraft=panel(workshop<0?"Készítés":data.items[workshop].name,content,true);
        toggle.setOnClickListener(v->{currentCraft.dismiss();showCrafting(!readyOnly,workshop);});
    }
    LinearLayout requirement(LinearLayout content,int id,int need,int have,String kind){
        LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(dp(4),dp(2),dp(4),dp(2));
        row.addView(icon(id,36));LinearLayout description=new LinearLayout(this);description.setOrientation(LinearLayout.VERTICAL);description.setPadding(dp(7),0,0,0);
        TextView name=label(data.items[id].name,15,GamePanels.IVORY);
        name.setPadding(0,0,0,0);description.addView(name);
        TextView quantity=label(kind+" · "+Math.max(0,have)+" / "+need,13,have>=need?0xffb7d2a1:0xffe5a18a);
        quantity.setPadding(0,0,0,0);description.addView(quantity);
        String hint=have<need?Hints.of(engine,id):"";
        if(!hint.isEmpty()){
            TextView where=label(hint,13,0xffc9d6c4);
            where.setPadding(0,0,0,0);where.setTag("hint:"+id);description.addView(where);
        }
        row.addView(description,new LinearLayout.LayoutParams(0,-2,1));content.addView(row);
        return row;
    }
    private void recipeDetails(GameData.Recipe recipe,boolean readyOnly,int workshop){
        LinearLayout content=list();
        LinearLayout actions=detailActions();
        String missing=engine.missing(recipe);
        boolean ready=missing.isEmpty();
        LinearLayout overview=new LinearLayout(this);
        overview.setGravity(Gravity.CENTER_VERTICAL);
        overview.addView(icon(recipe.item,52));
        TextView status=label(ready?"Elkészíthető":"Hiányzik · "+missing,14,ready?0xffb7d2a1:GamePanels.GOLD);
        status.setPadding(dp(8),dp(6),dp(8),dp(6));
        status.setBackground(panels.surface(0xff24453b,10,0xff6a6147));
        overview.addView(status,new LinearLayout.LayoutParams(0,-2,1));
        content.addView(overview);
        content.addView(label("Alapanyagok · felhasználódnak",18,0xffefcf94));
        int[] consumed=new int[data.items.length];for(int[] pair:recipe.ingredients)consumed[pair[0]]+=pair[1];
        for(int[] pair:recipe.ingredients){
            int item=pair[0],have=engine.inventory[item];
            LinearLayout row=requirement(content,item,pair[1],have,"Nálad / szükséges");
            if(have<pair[1])addRecipeMapButton(row,item,"ingredient-map:");
        }
        if(recipe.tools.length>0)content.addView(label("Eszközök · megmaradnak",18,0xffefcf94));
        for(int[] pair:recipe.tools){
            int tool=pair[0],have=engine.toolAmount(tool)-consumed[tool];
            LinearLayout row=requirement(content,tool,pair[1],have,"Elérhető / szükséges");
            if(have<pair[1])addRecipeMapButton(row,tool,"tool-map:");
        }
        if(recipe.context>=0){content.addView(label("Készítés helye",18,0xffefcf94));requirement(content,recipe.context,1,engine.contextAvailable(recipe.context)?1:0,"Elérhető / szükséges");}
        Button create=sheetButton(actions,"Elkészítés",true);create.setEnabled(ready);
        GamePanels.Panel detail=detailPanel(data.items[recipe.item].name,content,actions);
        create.setOnClickListener(v->{
            if(Placement.chooses(recipe.item)){choosePlace(recipe.item,true);return;}
            String result;
            try{
                result=engine.craftAndSave(recipe.item,
                    ()->saveCurrent(engine));
            }catch(IOException e){
                message("A készítést nem sikerült menteni. Próbáld újra.");
                return;
            }
            engine.say(result);
            if(recipe.item==GameEngine.PIRATE_SHIP&&engine.voyageCompleted()){
                showVoyageSummary();
                return;
            }
            message(result);
            detail.dismiss();
            if(currentCraft!=null)currentCraft.dismiss();
            showCrafting(readyOnly,workshop);
        });
    }
    /** Only if there is one on the map: the nearest is shown. */
    void addRecipeMapButton(LinearLayout row,int item,String tagPrefix){
        if(engine.campAmount(item)>0||engine.findObject(item)<0)return;
        Button show=panels.button("Térképen",false);
        row.addView(show,new LinearLayout.LayoutParams(-2,-2));
        show.setContentDescription(Texts.t(data.items[item].name+" a térképen"));
        show.setTag(tagPrefix+item);
        show.setOnClickListener(v->{
            int near=Hints.nearest(engine,item),tile=near>=0?near:engine.findObject(item);
            if(tile<0){message("A tárgy már nincs ezen a térképen.");return;}
            gameView.openMap(tile);
            panels.dismissAll();
        });
    }

    /** QA-only: quest chains ready to test from the journal. */
    void openQaQuestTest(){
        if(!qaBuild())return;
        try{
            message(engine.startQaQuests(()->saveCurrent(engine)));
        }catch(IOException e){
            message("A tesztállást nem sikerült menteni. A klasszikus mentésed változatlan.");
        }
        journal();
    }
    private void progressBar(LinearLayout parent,String tag,int value,int target){
        LinearLayout track=new LinearLayout(this);
        track.setTag(tag);
        track.setBackground(panels.surface(0xff345851,3,Color.TRANSPARENT));
        LinearLayout.LayoutParams bar=new LinearLayout.LayoutParams(-1,dp(5));
        bar.bottomMargin=dp(6);
        parent.addView(track,bar);
        int progress=Math.min(target,value);
        track.setWeightSum(target);
        if(progress>0){
            View fill=new View(this);
            fill.setBackground(panels.surface(progress==target?0xff91c8ad:GamePanels.GOLD,3,Color.TRANSPARENT));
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
        LinearLayout content=list();
        JourneyJournal.Entry entry=JourneyJournal.current(engine);
        LinearLayout guide=new LinearLayout(this);
        guide.setOrientation(LinearLayout.VERTICAL);
        guide.setPadding(dp(13),dp(8),dp(13),dp(10));
        guide.setBackground(panels.shaded(0xff244e45,0xff123532,16,0xff84906a));
        content.addView(guide);
        guide.addView(label(entry.title(),20,0xffefcf94));
        guide.addView(label(entry.guidance(),16,Color.WHITE));
        if(entry.recipe()!=null){
            String missing=engine.missing(entry.recipe());
            String status=missing.isEmpty()?"A recept feltételei teljesülnek.":"Még szükséges · "+missing;
            guide.addView(label(status,15,missing.isEmpty()?0xffb7d2a1:0xfff0c3a0));
        }
        boolean led=engine.trail.shown()&&(entry.waypoint()==null||engine.trail.goal()==entry.waypoint().tile());
        Button waypoint=led?sheetButton(guide,"Az út elrejtése",false)
            :entry.waypoint()==null?null:sheetButton(guide,entry.waypoint().label(),true);
        Button map=entry.showMap()?sheetButton(guide,"Térkép megnyitása",waypoint==null):null;
        Button recipes=entry.recipe()==null?null
            :sheetButton(guide,data.items[entry.recipe().item].name+" receptje",waypoint==null);
        if(engine.storyHas(GameEngine.STORY_COVE_LOG))
            content.addView(label("Hajónapló-lap · Az északi ormok mögött védett kikötő lapul. "
                +"A hajóról csak apálykor látni a jelet.",15,0xffb7d2a1));
        engine.quests.syncStory(engine.storyFlags());
        HintPanel.journal(this,content);SeaPanel.journal(this,content);HomesteadPanel.journal(this,content);
        TextView quests=label("Küldetések · "+engine.quests.completedCount()
            +"/"+QuestCatalog.DEFS.length,18,0xffefcf94);
        quests.setTag("quest-heading");
        content.addView(quests);
        progressBar(content,"quest-total",engine.quests.completedCount(),QuestCatalog.DEFS.length);
        for(int qi=0;qi<QuestCatalog.DEFS.length;qi++){
            if(!engine.quests.visible(qi)||!engine.quests.active(qi)&&!engine.quests.done(qi))continue;
            QuestCatalog.Def def=QuestCatalog.DEFS[qi];
            String title=Texts.english?def.titleEn():def.titleHu();
            String desc=Texts.english?def.descEn():def.descHu();
            String state=engine.quests.claimed(qi)?" · jutalom átvéve"
                :engine.quests.done(qi)?" · kész":" · "+engine.quests.progress(qi)+"/"+def.target();
            TextView questTitle=label(title+state,16,GamePanels.GOLD);
            questTitle.setTypeface(GamePanels.HEADING);
            content.addView(questTitle);
            progressBar(content,"quest-progress:"+qi,engine.quests.progress(qi),def.target());
            content.addView(label(desc,14,Color.LTGRAY));
            int questIndex=qi;
            if(engine.quests.canClaim(qi)){
                Button claim=sheetButton(content,"Jutalom átvétele: +"+def.rewardCount()
                    +" "+data.items[def.rewardItem()].name,false);
                claim.setOnClickListener(v->{
                    try{
                        String result=engine.claimQuestReward(questIndex,()->saveCurrent(engine));
                        engine.say(result);message(result);
                    }catch(IOException e){
                        message("A jutalmat nem sikerült menteni. Próbáld újra.");
                    }
                    journal();
                });
            }else if(def.markerItem()>=0&&engine.findObject(def.markerItem())>=0){
                Button marker=sheetButton(content,"Térképjelölő: "
                    +data.items[def.markerItem()].name,false);
                marker.setOnClickListener(v->{
                    int tile=engine.findObject(def.markerItem());
                    if(tile>=0){gameView.openMap(tile);panels.dismissAll();}
                });
            }
        }
        int dailyCount=engine.dailyTaskCount();
        if(dailyCount>0){
            content.addView(label("Napi feladatok · "+engine.day+". nap",18,0xffefcf94));
            for(int slot=0;slot<dailyCount;slot++){
                int taskSlot=slot;
                String line=engine.dailyTaskLabel(slot)+" · "
                    +engine.dailyTaskProgress(slot)+"/"+engine.dailyTaskTarget(slot)
                    +(engine.dailyTaskClaimed(slot)?" · jutalom átvéve":"");
                content.addView(label(line,15,GamePanels.IVORY));
                progressBar(content,"daily-progress:"+slot,engine.dailyTaskProgress(slot),engine.dailyTaskTarget(slot));
                if(!engine.dailyTaskClaimed(slot)
                        &&engine.dailyTaskProgress(slot)>=engine.dailyTaskTarget(slot)){
                    Button claim=sheetButton(content,"Jutalom átvétele: +1 Mangó",false);
                    claim.setOnClickListener(v->{
                        try{
                            String result=engine.claimDailyTask(taskSlot,()->saveCurrent(engine));
                            engine.say(result);message(result);
                        }catch(IOException e){
                            message("A jutalmat nem sikerült menteni. Próbáld újra.");
                        }
                        journal();
                    });
                }
            }
            content.addView(label("A napi feladatok opcionálisak; napváltáskor újak jönnek, "
                +"a be nem fejezett vagy át nem vett feladat lejár.",13,Color.LTGRAY));
        }
        FindPanel.journal(this,content);
        content.addView(label("Időjárás",18,0xffefcf94));
        content.addView(label("Most: "+engine.weatherName()
            +" · Következő: "+WeatherSystem.NAMES[engine.forecastWeather()],15,GamePanels.IVORY));
        String weatherWarning=WeatherSystem.warning(engine.forecastWeather());
        if(!weatherWarning.isEmpty())
            content.addView(label(weatherWarning,14,0xfff0c3a0));
        content.addView(label("Esőben átázol: tűznél gyorsan megszáradsz, sátorban, kunyhóban nem ázol. Vizesen hamarabb fáradsz, éjjel fázol is; a gyapjú és a szőrme melegít.",14,Color.LTGRAY));
        content.addView(label("Sötétben fény nélkül lassabban haladsz. Lámpás, fáklya vagy tábortűz világít, a tűz pedig távol tartja a jaguárt és az alligátort.",14,Color.LTGRAY));
        content.addView(label("Statisztika",18,0xffefcf94));
        content.addView(label("Túlélt napok: "+engine.day
            +" · Felfedezett helyszínek: "+engine.expansion.placesVisited()+"/4"
            +" · Felfedezés: "+engine.explorationPercent()+"%",15,GamePanels.IVORY));
        content.addView(label("Készített egyedi tárgyak: "+engine.expansion.uniqueCrafted()
            +" · Teljesített küldetések: "+engine.quests.completedCount()
            +" · Expedíciók: "+engine.expansion.expeditions,15,GamePanels.IVORY));
        content.addView(label("Megtett távolság: "
            +(engine.expansion.distanceHundredths/100)+" mező"
            +" · Gyűjtés: "+engine.expansion.pickups
            +" · Készítés: "+engine.expansion.crafts,15,GamePanels.IVORY));
        content.addView(label("Végjáték-célok",18,0xffefcf94));
        content.addView(label("Világítótorony: "
            +(engine.expansion.endgame(ExpansionState.END_LIGHTHOUSE)?"működik":"helyreállításra vár")
            +" · Mentőhajó: "
            +(engine.expansion.endgame(ExpansionState.END_RESCUE_SIGNAL)?"jelzést kapott":"még nincs jelzés"),15,GamePanels.IVORY));
        content.addView(label("Önellátó tábor: "
            +(engine.expansion.endgame(ExpansionState.END_SELF_SUFFICIENT)?"kész":"menedék, esővízgyűjtő, láda és szárítóállvány kell")
            +" · Kincs: "
            +(engine.expansion.endgame(ExpansionState.END_TREASURE)?"megtalálva":"a barlangban rejtőzik"),15,GamePanels.IVORY));
        if(!engine.expansion.endgame(ExpansionState.END_ENDLESS)){
            Button endless=sheetButton(content,"Végtelen túlélés indítása",false);
            endless.setOnClickListener(v->{
                try{
                    String result=engine.chooseEndless(()->saveCurrent(engine));
                    engine.say(result);message(result);
                }catch(IOException e){
                    message("A választást nem sikerült menteni. Próbáld újra.");
                }
                journal();
            });
        }else content.addView(label("Végtelen túlélés aktív; a mentésed megmarad.",15,0xffb7d2a1));
        if(!engine.seen.isEmpty())content.addView(label("A sziget feljegyzései",18,0xffefcf94));
        for(int i=0;i<data.events.length;i++)if(engine.seen.get(i)){
            content.addView(label(data.events[i].title,16,0xffefcf94));
            content.addView(label(data.events[i].text,14,Color.LTGRAY));
        }
        GamePanels.Panel journal=panel("Napló",content,true);
        if(waypoint!=null)waypoint.setOnClickListener(v->{
            if(led)engine.trail.hide();
            // Keep the journal open and say what is missing, instead of
            // closing silently on an unreachable waypoint.
            else if(!engine.trail.show(entry.waypoint().tile())){message(engine.notice);return;}
            journal.dismiss();
        });
        if(map!=null)map.setOnClickListener(v->{
            gameView.openMap(-1);
            journal.dismiss();
        });
        if(recipes!=null)recipes.setOnClickListener(v->{
            journal.dismiss();
            recipeDetails(entry.recipe(),false,-1);
        });
    }
    private Button sheetButton(LinearLayout content,String title,boolean primary){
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
        if(shortRestPanel!=null)shortRestPanel.cancel();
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
        if(shortRestPanel!=null)shortRestPanel.cancel();
        if(night!=null){night.clock.removeCallbacks(night.update);night=null;}
        if(gameView!=null){gameView.closeIsland();gameView.standby.drop();}
        if(saveSync!=null)saveSync.close();
        if(drive!=null)drive.close();
        if(sound!=null)sound.close();
        super.onDestroy();
    }
}
