package hu.crusoe.standalone;

import android.graphics.Color;
import android.view.*;
import android.widget.*;

import java.io.IOException;

/** The journey journal, quest progress, rewards and waypoints. */
final class JournalPanel {
    private final GameActivity activity;

    JournalPanel(GameActivity activity){
        this.activity=activity;
    }

    /** QA-only: quest chains ready to test from the journal. */
    void openQaQuestTest(){
        if(!activity.qaBuild())return;
        try{
            activity.message(activity.engine.startQaQuests(()->activity.saveCurrent(activity.engine)));
        }catch(IOException e){
            activity.message("A tesztállást nem sikerült menteni. A klasszikus mentésed változatlan.");
        }
        journal();
    }

    void journal(){
        LinearLayout content=activity.list();
        JourneyJournal.Entry entry=JourneyJournal.current(activity.engine);
        LinearLayout guide=new LinearLayout(activity);
        guide.setOrientation(LinearLayout.VERTICAL);
        guide.setPadding(activity.dp(13),activity.dp(8),activity.dp(13),activity.dp(10));
        guide.setBackground(Paper.slip(activity.getResources().getDisplayMetrics().density,Paper.CARD,Paper.TAN,16));
        content.addView(guide);
        guide.addView(activity.label(entry.title(),20,0xffefcf94));
        guide.addView(activity.label(entry.guidance(),16,Color.WHITE));
        IslandPanel.journal(activity,content);
        if(entry.recipe()!=null){
            String missing=activity.engine.missing(entry.recipe());
            String status=missing.isEmpty()?"A recept feltételei teljesülnek.":"Még szükséges · "+missing;
            guide.addView(activity.label(status,15,missing.isEmpty()?0xffb7d2a1:0xfff0c3a0));
        }
        boolean led=activity.engine.trail.shown()&&(entry.waypoint()==null||activity.engine.trail.goal()==entry.waypoint().tile());
        Button waypoint=led?activity.sheetButton(guide,"Az út elrejtése",false)
            :entry.waypoint()==null?null:activity.sheetButton(guide,entry.waypoint().label(),true);
        Button map=entry.showMap()?activity.sheetButton(guide,"Térkép megnyitása",waypoint==null):null;
        Button recipes=entry.recipe()==null?null
            :activity.sheetButton(guide,activity.data.items[entry.recipe().item].name+" receptje",waypoint==null);
        if(activity.engine.storyHas(GameEngine.STORY_COVE_LOG))
            content.addView(activity.label("Hajónapló-lap · Az északi ormok mögött védett kikötő lapul. "
                +"A hajóról csak apálykor látni a jelet.",15,0xffb7d2a1));
        activity.engine.quests.syncStory(activity.engine.storyFlags());
        HintPanel.journal(activity,content);SeaPanel.journal(activity,content);HomesteadPanel.journal(activity,content);
        TextView quests=activity.label("Küldetések · "+activity.engine.quests.completedCount()
            +"/"+QuestCatalog.DEFS.length,18,0xffefcf94);
        quests.setTag("quest-heading");
        content.addView(quests);
        activity.progressBar(content,"quest-total",activity.engine.quests.completedCount(),QuestCatalog.DEFS.length);
        for(int qi=0;qi<QuestCatalog.DEFS.length;qi++){
            if(!activity.engine.quests.visible(qi)||!activity.engine.quests.active(qi)&&!activity.engine.quests.done(qi))continue;
            QuestCatalog.Def def=QuestCatalog.DEFS[qi];
            String title=Texts.english?def.titleEn():def.titleHu();
            String desc=Texts.english?def.descEn():def.descHu();
            String state=activity.engine.quests.claimed(qi)?" · jutalom átvéve"
                :activity.engine.quests.done(qi)?" · kész":" · "+activity.engine.quests.progress(qi)+"/"+def.target();
            TextView questTitle=activity.label(title+state,16,GamePanels.GOLD);
            questTitle.setTypeface(GamePanels.HEADING);
            content.addView(questTitle);
            activity.progressBar(content,"quest-progress:"+qi,activity.engine.quests.progress(qi),def.target());
            content.addView(activity.label(desc,14,Color.LTGRAY));
            int questIndex=qi;
            if(activity.engine.quests.canClaim(qi)){
                Button claim=activity.sheetButton(content,"Jutalom átvétele: +"+def.rewardCount()
                    +" "+activity.data.items[def.rewardItem()].name,false);
                claim.setOnClickListener(v->{
                    try{
                        String result=activity.engine.claimQuestReward(questIndex,()->activity.saveCurrent(activity.engine));
                        activity.engine.say(result);activity.message(result);
                    }catch(IOException e){
                        activity.message("A jutalmat nem sikerült menteni. Próbáld újra.");
                    }
                    journal();
                });
            }else if(def.markerItem()>=0&&activity.engine.findObject(def.markerItem())>=0){
                Button marker=activity.sheetButton(content,"Térképjelölő: "
                    +activity.data.items[def.markerItem()].name,false);
                marker.setOnClickListener(v->{
                    int tile=activity.engine.findObject(def.markerItem());
                    if(tile>=0){activity.gameView.openMap(tile);activity.panels.dismissAll();}
                });
            }
        }
        int dailyCount=activity.engine.dailyTaskCount();
        if(dailyCount>0){
            content.addView(activity.label("Napi feladatok · "+activity.engine.day+". nap",18,0xffefcf94));
            for(int slot=0;slot<dailyCount;slot++){
                int taskSlot=slot;
                String line=activity.engine.dailyTaskLabel(slot)+" · "
                    +activity.engine.dailyTaskProgress(slot)+"/"+activity.engine.dailyTaskTarget(slot)
                    +(activity.engine.dailyTaskClaimed(slot)?" · jutalom átvéve":"");
                content.addView(activity.label(line,15,GamePanels.IVORY));
                activity.progressBar(content,"daily-progress:"+slot,activity.engine.dailyTaskProgress(slot),activity.engine.dailyTaskTarget(slot));
                if(!activity.engine.dailyTaskClaimed(slot)
                        &&activity.engine.dailyTaskProgress(slot)>=activity.engine.dailyTaskTarget(slot)){
                    Button claim=activity.sheetButton(content,"Jutalom átvétele: +1 Mangó",false);
                    claim.setOnClickListener(v->{
                        try{
                            String result=activity.engine.claimDailyTask(taskSlot,()->activity.saveCurrent(activity.engine));
                            activity.engine.say(result);activity.message(result);
                        }catch(IOException e){
                            activity.message("A jutalmat nem sikerült menteni. Próbáld újra.");
                        }
                        journal();
                    });
                }
            }
            content.addView(activity.label("A napi feladatok opcionálisak; napváltáskor újak jönnek, "
                +"a be nem fejezett vagy át nem vett feladat lejár.",13,Color.LTGRAY));
        }
        FindPanel.journal(activity,content);
        content.addView(activity.label("Időjárás",18,0xffefcf94));
        content.addView(activity.label("Most: "+activity.engine.weatherName()
            +" · Következő: "+WeatherSystem.NAMES[activity.engine.forecastWeather()],15,GamePanels.IVORY));
        String tomorrow=Instruments.tomorrow(activity.engine);
        if(!tomorrow.isEmpty()){
            TextView sky=activity.label(tomorrow,15,GamePanels.IVORY);
            sky.setTag("sextant");content.addView(sky);
        }
        String weatherWarning=WeatherSystem.warning(activity.engine.forecastWeather());
        if(!weatherWarning.isEmpty())
            content.addView(activity.label(weatherWarning,14,0xfff0c3a0));
        content.addView(activity.label("Esőben átázol: tűznél gyorsan megszáradsz, sátorban, kunyhóban nem ázol. Vizesen hamarabb fáradsz, éjjel fázol is; a gyapjú és a szőrme melegít.",14,Color.LTGRAY));
        content.addView(activity.label("Sötétben fény nélkül lassabban haladsz. Lámpás, fáklya vagy tábortűz világít, a tűz pedig távol tartja a jaguárt és az alligátort.",14,Color.LTGRAY));
        content.addView(activity.label("Statisztika",18,0xffefcf94));
        content.addView(activity.label("Túlélt napok: "+activity.engine.day
            +" · Felfedezett helyszínek: "+activity.engine.expansion.placesVisited()+"/4"
            +" · Felfedezés: "+activity.engine.explorationPercent()+"%",15,GamePanels.IVORY));
        content.addView(activity.label("Készített egyedi tárgyak: "+activity.engine.expansion.uniqueCrafted()
            +" · Teljesített küldetések: "+activity.engine.quests.completedCount()
            +" · Expedíciók: "+activity.engine.expansion.expeditions,15,GamePanels.IVORY));
        content.addView(activity.label("Megtett távolság: "
            +(activity.engine.expansion.distanceHundredths/100)+" mező"
            +" · Gyűjtés: "+activity.engine.expansion.pickups
            +" · Készítés: "+activity.engine.expansion.crafts,15,GamePanels.IVORY));
        content.addView(activity.label("Végjáték-célok",18,0xffefcf94));
        content.addView(activity.label("Világítótorony: "
            +(activity.engine.expansion.endgame(ExpansionState.END_LIGHTHOUSE)?"működik":"helyreállításra vár")
            +" · Mentőhajó: "
            +(activity.engine.expansion.endgame(ExpansionState.END_RESCUE_SIGNAL)?"jelzést kapott":"még nincs jelzés"),15,GamePanels.IVORY));
        content.addView(activity.label("Önellátó tábor: "
            +(activity.engine.expansion.endgame(ExpansionState.END_SELF_SUFFICIENT)?"kész":"menedék, esővízgyűjtő, láda és szárítóállvány kell")
            +" · Kincs: "
            +(activity.engine.expansion.endgame(ExpansionState.END_TREASURE)?"megtalálva":"a barlangban rejtőzik"),15,GamePanels.IVORY));
        if(!activity.engine.expansion.endgame(ExpansionState.END_ENDLESS)){
            Button endless=activity.sheetButton(content,"Végtelen túlélés indítása",false);
            endless.setOnClickListener(v->{
                try{
                    String result=activity.engine.chooseEndless(()->activity.saveCurrent(activity.engine));
                    activity.engine.say(result);activity.message(result);
                }catch(IOException e){
                    activity.message("A választást nem sikerült menteni. Próbáld újra.");
                }
                journal();
            });
        }else content.addView(activity.label("Végtelen túlélés aktív; a mentésed megmarad.",15,0xffb7d2a1));
        if(!activity.engine.seen.isEmpty())content.addView(activity.label("A sziget feljegyzései",18,0xffefcf94));
        for(int i=0;i<activity.data.events.length;i++)if(activity.engine.seen.get(i)){
            content.addView(activity.label(activity.data.events[i].title,16,0xffefcf94));
            content.addView(activity.label(activity.data.events[i].text,14,Color.LTGRAY));
        }
        GamePanels.Panel journal=activity.panel("Napló",content,true);
        if(waypoint!=null)waypoint.setOnClickListener(v->{
            if(led)activity.engine.trail.hide();
            // Keep the journal open and say what is missing, instead of
            // closing silently on an unreachable waypoint.
            else if(!activity.engine.trail.show(entry.waypoint().tile())){activity.message(activity.engine.notice);return;}
            journal.dismiss();
        });
        if(map!=null)map.setOnClickListener(v->{
            activity.gameView.openMap(-1);
            journal.dismiss();
        });
        if(recipes!=null)recipes.setOnClickListener(v->{
            journal.dismiss();
            activity.recipeDetails(entry.recipe(),false,-1);
        });
    }
}
