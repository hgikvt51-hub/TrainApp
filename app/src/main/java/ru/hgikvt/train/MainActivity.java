package ru.hgikvt.train;

import android.Manifest;
import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    // Зеленоград-Крюково и Подсолнечная
    static final double KLAT=55.97972, KLON=37.17361, PLAT=56.184285, PLON=36.971576;
    static final int BG=Color.rgb(8,11,16);
    static final int CARD=Color.rgb(19,25,34);
    static final int CARD2=Color.rgb(26,34,46);
    static final int STROKE=Color.rgb(52,68,86);
    static final int WHITE=Color.WHITE;
    static final int MUTED=Color.rgb(165,178,196);
    static final int FAINT=Color.rgb(110,125,145);
    static final int TEAL=Color.rgb(45,212,191);
    static final int GREEN=Color.rgb(74,222,128);
    static final int BLUE=Color.rgb(96,165,250);
    static final int AMBER=Color.rgb(251,191,36);
    static final int RED=Color.rgb(248,113,113);

    final Handler handler=new Handler(Looper.getMainLooper());
    final ExecutorService executor=Executors.newSingleThreadExecutor();
    final TimeZone msk=TimeZone.getTimeZone("Europe/Moscow");
    final List<Train> trains=new ArrayList<>();
    LocationManager lm; LocationListener listener;
    boolean forward=true, manual=false, busy=false, alive=true;
    int directionGeneration=0;
    long updatedAt=0, lastAttempt=0;
    int locationRequestId=0;
    String locationStatus="Геолокация ещё не определена", networkStatus="Загрузка расписания…";

    TextView locText, heroTime, heroWait, heroMeta, heroRoute, statusText, stampText;
    LinearLayout listBox;
    Button btnFwd, btnRev;
    View heroCard;

    static class Train{String number,dep,arr,type;long departure;int duration;}

    int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+0.5f);}
    GradientDrawable fill(int c,float r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
    GradientDrawable strokeFill(int c,float r,int s){GradientDrawable d=fill(c,r);d.setStroke(dp(1),s);return d;}
    GradientDrawable grad(int a,int b,float r){GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(dp(r));return d;}
    TextView tv(String s,int sp,int c,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(sp);t.setTextColor(c);t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));t.setLetterSpacing(bold&&sp<=13?0.08f:0f);return t;}
    View sp(int h){View v=new View(this);v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(h)));return v;}
    View line(int h,int color){View v=new View(this);v.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(h)));v.setBackgroundColor(color);return v;}

    TextView pill(String s,int bg,int fg){
        TextView t=tv(s,11,fg,true);t.setPadding(dp(9),dp(4),dp(9),dp(4));t.setBackground(fill(bg,999));return t;
    }
    String from(){return forward?"Крюково":"Подсолнечная";}
    String fromFull(){return forward?"Зеленоград-Крюково":"Подсолнечная";}
    String to(){return forward?"Подсолнечная":"Крюково";}

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(BG); getWindow().setNavigationBarColor(BG);

        ScrollView scroll=new ScrollView(this); scroll.setBackgroundColor(BG); scroll.setFillViewport(true);
        LinearLayout root=new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(20),dp(22),dp(20),dp(28)); scroll.addView(root);

        // Header
        LinearLayout head=new LinearLayout(this); head.setOrientation(LinearLayout.HORIZONTAL); head.setGravity(Gravity.CENTER_VERTICAL);
        TextView logo=tv("🚆",22,WHITE,true); logo.setGravity(Gravity.CENTER); logo.setBackground(grad(Color.rgb(13,84,74),Color.rgb(14,54,78),14)); logo.setPadding(dp(10),dp(8),dp(10),dp(8));
        head.addView(logo);
        LinearLayout ht=new LinearLayout(this); ht.setOrientation(LinearLayout.VERTICAL); LinearLayout.LayoutParams htp=new LinearLayout.LayoutParams(0,-2,1); htp.leftMargin=dp(12); ht.setLayoutParams(htp);
        ht.addView(tv("ЭЛЕКТРИЧКИ",11,TEAL,true));
        ht.addView(tv("Крюково ↔ Подсолнечная",20,WHITE,true));
        head.addView(ht);
        TextView live=pill("● LIVE",Color.rgb(11,50,42),GREEN); head.addView(live);
        root.addView(head); root.addView(sp(16));

        // Location card
        LinearLayout locCard=new LinearLayout(this); locCard.setOrientation(LinearLayout.HORIZONTAL); locCard.setGravity(Gravity.CENTER_VERTICAL);
        locCard.setPadding(dp(14),dp(12),dp(14),dp(12)); locCard.setBackground(strokeFill(CARD,18,STROKE));
        TextView pin=tv("◎",20,TEAL,true); pin.setGravity(Gravity.CENTER); pin.setBackground(fill(Color.rgb(13,42,40),999)); pin.setPadding(dp(9),dp(6),dp(9),dp(6));
        locCard.addView(pin);
        LinearLayout locTexts=new LinearLayout(this); locTexts.setOrientation(LinearLayout.VERTICAL); LinearLayout.LayoutParams ltp=new LinearLayout.LayoutParams(0,-2,1); ltp.leftMargin=dp(12); locTexts.setLayoutParams(ltp);
        locText=tv("📍 "+locationStatus,13,WHITE,true); locTexts.addView(locText);
        locTexts.addView(tv("Станция определится автоматически",11,FAINT,false));
        locCard.addView(locTexts);
        TextView geoBtn=tv("Обновить",12,TEAL,true); geoBtn.setPadding(dp(10),dp(8),dp(10),dp(8)); geoBtn.setBackground(fill(CARD2,12)); geoBtn.setClickable(true);
        geoBtn.setOnClickListener(v->{manual=false;requestLocation();});
        locCard.addView(geoBtn);
        root.addView(locCard); root.addView(sp(14));

        // Segmented direction
        LinearLayout seg=new LinearLayout(this); seg.setOrientation(LinearLayout.HORIZONTAL); seg.setPadding(dp(4),dp(4),dp(4),dp(4)); seg.setBackground(strokeFill(Color.rgb(13,19,27),16,STROKE));
        btnFwd=segBtn("Крюково → Подсолнечная"); btnRev=segBtn("Подсолнечная → Крюково");
        btnFwd.setOnClickListener(v->{manual=true;changeDirection(true);});
        btnRev.setOnClickListener(v->{manual=true;changeDirection(false);});
        seg.addView(btnFwd,new LinearLayout.LayoutParams(0,-2,1));
        seg.addView(btnRev,new LinearLayout.LayoutParams(0,-2,1));
        root.addView(seg); root.addView(sp(16));

        // Hero
        heroCard=new LinearLayout(this); ((LinearLayout)heroCard).setOrientation(LinearLayout.VERTICAL);
        heroCard.setPadding(dp(20),dp(18),dp(20),dp(18));
        heroCard.setBackground(grad(Color.rgb(10,46,43),Color.rgb(13,28,48),24));
        LinearLayout heroTop=new LinearLayout(this); heroTop.setOrientation(LinearLayout.HORIZONTAL); heroTop.setGravity(Gravity.CENTER_VERTICAL);
        heroTop.addView(tv("БЛИЖАЙШАЯ ЭЛЕКТРИЧКА",11,TEAL,true));
        LinearLayout.LayoutParams wsp=new LinearLayout.LayoutParams(0,1,1); heroTop.addView(new View(this),wsp);
        View waitPillWrap=new View(this); // placeholder replaced below by real pill holder
        heroWait=tv("…",12,Color.rgb(6,26,22),true); heroWait.setPadding(dp(10),dp(5),dp(10),dp(5)); heroWait.setBackground(fill(GREEN,999));
        heroTop.addView(heroWait);
        ((LinearLayout)heroCard).addView(heroTop);
        ((LinearLayout)heroCard).addView(sp(8));
        heroTime=tv("--:--",52,WHITE,true); ((LinearLayout)heroCard).addView(heroTime);
        heroMeta=tv("Загрузка расписания…",15,Color.rgb(190,214,228),false); ((LinearLayout)heroCard).addView(heroMeta);
        ((LinearLayout)heroCard).addView(sp(14));
        // route timeline
        LinearLayout routeRow=new LinearLayout(this); routeRow.setOrientation(LinearLayout.HORIZONTAL); routeRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView dot1=tv("●",14,TEAL,true); routeRow.addView(dot1);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1); lp.leftMargin=dp(6); lp.rightMargin=dp(6);
        View track=new View(this); track.setLayoutParams(lp); track.setBackgroundColor(Color.rgb(45,80,82)); track.setMinimumHeight(dp(2));
        // fixed-height track via container
        LinearLayout trackWrap=new LinearLayout(this); trackWrap.setLayoutParams(lp); trackWrap.setGravity(Gravity.CENTER_VERTICAL);
        View tline=new View(this); tline.setLayoutParams(new LinearLayout.LayoutParams(-1,dp(2))); tline.setBackgroundColor(Color.rgb(45,110,105)); trackWrap.addView(tline);
        routeRow.addView(trackWrap);
        TextView dot2=tv("○",14,MUTED,true); routeRow.addView(dot2);
        ((LinearLayout)heroCard).addView(routeRow);
        heroRoute=tv("",12,MUTED,false); heroRoute.setPadding(0,dp(6),0,0); ((LinearLayout)heroCard).addView(heroRoute);
        root.addView(heroCard); root.addView(sp(18));

        // Section title
        LinearLayout sec=new LinearLayout(this); sec.setOrientation(LinearLayout.HORIZONTAL); sec.setGravity(Gravity.CENTER_VERTICAL);
        sec.addView(tv("В ближайший час",17,WHITE,true));
        LinearLayout.LayoutParams ssp=new LinearLayout.LayoutParams(0,1,1); sec.addView(new View(this),ssp);
        statusText=tv("",11,FAINT,false); sec.addView(statusText);
        root.addView(sec); root.addView(sp(10));

        listBox=new LinearLayout(this); listBox.setOrientation(LinearLayout.VERTICAL); root.addView(listBox); root.addView(sp(14));

        Button refresh=new Button(this); refresh.setAllCaps(false); refresh.setText("↻  Обновить расписание"); refresh.setTextSize(14); refresh.setTypeface(Typeface.DEFAULT,Typeface.BOLD); refresh.setTextColor(WHITE);
        refresh.setBackground(strokeFill(CARD2,16,STROKE)); refresh.setPadding(dp(12),dp(12),dp(12),dp(12));
        refresh.setOnClickListener(v->refresh());
        root.addView(refresh); root.addView(sp(14));

        stampText=tv("",11,FAINT,false); root.addView(stampText); root.addView(sp(8));
        TextView link=tv("Открыть расписание на Tutu  →",13,BLUE,true); link.setClickable(true);
        link.setOnClickListener(v->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url(forward,false)))));
        root.addView(link); root.addView(sp(8));
        root.addView(tv("Время московское. Возможны задержки — сверяйтесь с табло на станции.",11,FAINT,false));

        setContentView(scroll);
        lm=(LocationManager)getSystemService(LOCATION_SERVICE);
        render(); requestLocation(); refresh();
        handler.postDelayed(tick,20000);
    }

    Button segBtn(String s){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextSize(12);b.setTypeface(Typeface.DEFAULT,Typeface.BOLD);b.setPadding(dp(8),dp(10),dp(8),dp(10));b.setBackground(fill(Color.TRANSPARENT,12));return b;}
    void styleSeg(){
        btnFwd.setTextColor(forward?Color.rgb(6,26,22):MUTED); btnFwd.setBackground(fill(forward?TEAL:Color.TRANSPARENT,12));
        btnRev.setTextColor(!forward?Color.rgb(6,26,22):MUTED); btnRev.setBackground(fill(!forward?TEAL:Color.TRANSPARENT,12));
    }

    Runnable tick=new Runnable(){public void run(){if(!alive)return;render();if(!busy&&System.currentTimeMillis()-lastAttempt>60000)refresh();handler.postDelayed(this,20000);}};

    String url(boolean f,boolean tomorrow){return "https://www.tutu.ru/rasp.php?st1="+(f?"80710&st2=81310":"81310&st2=80710")+(tomorrow?"&date=tomorrow":"");}
    void changeDirection(boolean f){if(forward==f){render();return;}forward=f;directionGeneration++;trains.clear();updatedAt=0;networkStatus="Загрузка расписания…";render();refresh();}

    void requestLocation(){
        if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10);return;}
        locate();
    }
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] grants){super.onRequestPermissionsResult(code,p,grants);if(code!=10)return;boolean ok=false;for(int g:grants)if(g==PackageManager.PERMISSION_GRANTED)ok=true;if(ok)locate();else{locationStatus="Нет доступа к геолокации";render();}}
    void stopLocation(){try{if(lm!=null&&listener!=null)lm.removeUpdates(listener);}catch(Exception ignored){}listener=null;}
    void locate(){
        try{
            stopLocation(); final int req=++locationRequestId; locationStatus="Определяем местоположение…"; render();
            listener=new LocationListener(){
                public void onLocationChanged(Location l){if(l!=null&&System.currentTimeMillis()-l.getTime()<=120000&&l.getAccuracy()<=2000){applyLocation(l);stopLocation();}}
                public void onStatusChanged(String p,int s,Bundle e){}
                public void onProviderEnabled(String p){}
                public void onProviderDisabled(String p){}
            };
            boolean requested=false;
            for(String provider:new String[]{LocationManager.NETWORK_PROVIDER,LocationManager.GPS_PROVIDER}){
                try{if(lm.isProviderEnabled(provider)){lm.requestLocationUpdates(provider,1000,0,listener);requested=true;}}catch(Exception ignored){}
            }
            if(!requested){locationStatus="Геолокация выключена в системе";render();return;}
            handler.postDelayed(()->{if(listener!=null&&req==locationRequestId){stopLocation();locationStatus="Не удалось определить — выберите направление";render();}},15000);
        }catch(Exception e){locationStatus="Геолокация недоступна";render();}
    }
    void applyLocation(Location l){
        if(System.currentTimeMillis()-l.getTime()>120000||l.getAccuracy()>2000){locationStatus="Нет точного местоположения";render();return;}
        float[] k=new float[1],p=new float[1];
        Location.distanceBetween(l.getLatitude(),l.getLongitude(),KLAT,KLON,k);
        Location.distanceBetween(l.getLatitude(),l.getLongitude(),PLAT,PLON,p);
        if(k[0]<2000){locationStatus="Вы у станции Зеленоград-Крюково · "+Math.round(k[0])+" м";if(!manual)changeDirection(true);}
        else if(p[0]<2000){locationStatus="Вы у станции Подсолнечная · "+Math.round(p[0])+" м";if(!manual)changeDirection(false);}
        else locationStatus="Не рядом со станцией — направление вручную";
        render();
    }

    String download(String link) throws Exception{
        HttpURLConnection c=(HttpURLConnection)new URL(link).openConnection();
        c.setConnectTimeout(12000); c.setReadTimeout(15000);
        c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36");
        c.setRequestProperty("Accept","text/html");
        try{
            int code=c.getResponseCode(); if(code!=200)throw new Exception("HTTP "+code);
            try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
                byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>5000000)throw new Exception("Слишком большой ответ");out.write(b,0,n);}
                return new String(out.toByteArray(),StandardCharsets.UTF_8);
            }
        }finally{c.disconnect();}
    }
    List<Train> parse(String html,boolean f) throws Exception{
        int script=html.indexOf("<script id=\"__NEXT_DATA__\""); if(script<0)throw new Exception("Нет данных расписания");
        int begin=html.indexOf('>',script),end=html.indexOf("</script>",begin); if(begin<0||end<0)throw new Exception("Неверный ответ");
        JSONObject root=new JSONObject(html.substring(begin+1,end));
        JSONObject d=root.getJSONObject("props").getJSONObject("pageProps").getJSONObject("backendData").getJSONObject("serverSearchData").getJSONObject("dictionary");
        JSONObject segments=d.getJSONObject("common").getJSONObject("segments");
        JSONObject etrain=d.getJSONObject("etrain"), voyages=etrain.getJSONObject("voyages"), vehicles=etrain.getJSONObject("vehicles");
        SimpleDateFormat iso=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",Locale.US);
        SimpleDateFormat hh=new SimpleDateFormat("HH:mm",new Locale("ru")); hh.setTimeZone(msk);
        List<Train> out=new ArrayList<>();
        Iterator<String> it=segments.keys();
        while(it.hasNext()){
            JSONObject x=segments.optJSONObject(it.next()); if(x==null||!"etrain".equals(x.optString("type")))continue;
            int from=x.optInt("departureGeoPointId"),to=x.optInt("arrivalGeoPointId");
            if(from!=(f?2958875:2958768)||to!=(f?2958768:2958875))continue;
            JSONObject v=voyages.optJSONObject(x.optString("voyageNumber")), vehicle=vehicles.optJSONObject(x.optString("vehicleId")); if(v==null)continue;
            Date dep=iso.parse(x.getString("departureDateTime")),arr=iso.parse(x.getString("arrivalDateTime")); if(dep==null||arr==null)continue;
            Train t=new Train(); t.number=v.optString("number","—"); t.dep=hh.format(dep); t.arr=hh.format(arr); t.departure=dep.getTime(); t.duration=x.optInt("duration",0);
            String code=vehicle==null?"":vehicle.optString("code");
            if("comfort".equals(code))t.type="Ласточка «Комфорт»";
            else if(code.toLowerCase(Locale.US).contains("swallow")||code.toLowerCase(Locale.US).contains("express"))t.type="Ласточка «Экспресс»";
            else if(code.startsWith("simple"))t.type="Обычная электричка";
            else t.type="Электричка";
            out.add(t);
        }
        if(out.isEmpty())throw new Exception("Не удалось прочитать расписание");
        return out;
    }
    void refresh(){
        if(busy)return; busy=true; lastAttempt=System.currentTimeMillis(); int gen=directionGeneration; boolean f=forward;
        networkStatus="Обновляем…"; render();
        executor.execute(()->{
            List<Train> out=new ArrayList<>(); String error="";
            try{out.addAll(parse(download(url(f,false)),f)); out.addAll(parse(download(url(f,true)),f));}
            catch(Exception e){error=e.getMessage()==null?"Ошибка сети":e.getMessage();}
            final List<Train> got=out; final String err=error;
            handler.post(()->{
                busy=false; if(!alive)return;
                if(gen!=directionGeneration){refresh();return;}
                if(!err.isEmpty()){trains.clear();updatedAt=0;networkStatus="Нет сети или ошибка Tutu";}
                else{
                    Map<String,Train> uniq=new HashMap<>(); for(Train t:got)uniq.put(t.number+"/"+t.departure,t);
                    trains.clear(); trains.addAll(uniq.values()); Collections.sort(trains,(a,b2)->Long.compare(a.departure,b2.departure));
                    updatedAt=System.currentTimeMillis(); networkStatus="обновлено";
                }
                render();
            });
        });
    }
    List<Train> nextHour(){
        long now=System.currentTimeMillis(); List<Train> x=new ArrayList<>();
        if(updatedAt==0||now-updatedAt>5*60*1000)return x;
        for(Train t:trains)if(t.departure>=now&&t.departure<=now+60*60*1000)x.add(t);
        return x;
    }
    int minutes(Train t){return (int)Math.max(0,Math.ceil((t.departure-System.currentTimeMillis())/60000.0));}
    String waitText(int m){
        if(m==0)return "сейчас";
        int n=m%100; if(n>=11&&n<=14)return "через "+m+" мин";
        switch(m%10){case 1:return "через "+m+" мин";case 2:case 3:case 4:return "через "+m+" мин";default:return "через "+m+" мин";}
    }
    int typeColor(Train t){return t.type.contains("Экспресс")?AMBER:(t.type.contains("Комфорт")?BLUE:Color.rgb(203,213,225));}
    int typeBg(Train t){return t.type.contains("Экспресс")?Color.rgb(51,38,8):(t.type.contains("Комфорт")?Color.rgb(14,34,58):Color.rgb(34,42,54));}

    void render(){
        if(locText==null)return;
        styleSeg();
        locText.setText(locationStatus+(manual?" · вручную":""));
        heroRoute.setText(fromFull()+"  ●━━━━━━━━━━○  "+(forward?"Подсолнечная":"Зеленоград-Крюково"));
        listBox.removeAllViews();
        List<Train> up=nextHour();
        boolean stale=updatedAt==0||System.currentTimeMillis()-updatedAt>5*60*1000;
        if(stale){
            heroTime.setText(busy?"…":"Нет данных"); heroWait.setText(busy?"загрузка":"ошибка");
            heroMeta.setText(busy?"Загружаем актуальное расписание с Tutu…":"Нет актуального расписания. Проверьте интернет и нажмите «Обновить».");
            statusText.setText(networkStatus);
            emptyCard(busy?"Загружаем ближайшие поезда…":"Расписание не загрузилось. Нужен интернет — попробуйте ещё раз кнопкой ниже.");
        } else if(up.isEmpty()){
            heroTime.setText("—:—"); heroWait.setText("в час нет");
            heroMeta.setText("В ближайший час поездов "+from()+" → "+to()+" нет.");
            statusText.setText("пусто");
            emptyCard("Следующие поезда появятся здесь, когда войдут в окно ближайшего часа.");
        } else {
            Train n=up.get(0);
            heroTime.setText(n.dep);
            heroWait.setText(waitText(minutes(n)));
            heroMeta.setText("№ "+n.number+" · "+n.type+"\nПрибытие "+n.arr+" · в пути "+n.duration+" мин");
            statusText.setText(up.size()+" в ближайший час");
            for(Train t:up) listBox.addView(trainCard(t));
        }
        SimpleDateFormat time=new SimpleDateFormat("HH:mm",new Locale("ru")); time.setTimeZone(msk);
        stampText.setText(updatedAt>0?("Tutu · обновлено в "+time.format(new Date(updatedAt))+" МСК · автообновление каждые 20 сек"):"Tutu · требуется интернет для загрузки");
    }
    void emptyCard(String s){
        TextView t=tv(s,14,MUTED,false); t.setPadding(dp(16),dp(16),dp(16),dp(16)); t.setBackground(strokeFill(CARD,16,STROKE)); listBox.addView(t);
    }
    View trainCard(Train t){
        LinearLayout c=new LinearLayout(this); c.setOrientation(LinearLayout.HORIZONTAL); c.setGravity(Gravity.CENTER_VERTICAL);
        c.setPadding(dp(16),dp(14),dp(16),dp(14)); c.setBackground(strokeFill(CARD,18,STROKE));
        LinearLayout left=new LinearLayout(this); left.setOrientation(LinearLayout.VERTICAL); left.setLayoutParams(new LinearLayout.LayoutParams(dp(76),-2));
        left.addView(tv(t.dep,22,WHITE,true));
        left.addView(tv(waitText(minutes(t)),12,minutes(t)<=10?GREEN:MUTED,true));
        c.addView(left);
        View div=new View(this); div.setLayoutParams(new LinearLayout.LayoutParams(dp(1),dp(44))); div.setBackgroundColor(STROKE); c.addView(div);
        LinearLayout right=new LinearLayout(this); right.setOrientation(LinearLayout.VERTICAL); LinearLayout.LayoutParams rp=new LinearLayout.LayoutParams(0,-2,1); rp.leftMargin=dp(14); right.setLayoutParams(rp);
        LinearLayout r1=new LinearLayout(this); r1.setOrientation(LinearLayout.HORIZONTAL); r1.setGravity(Gravity.CENTER_VERTICAL);
        TextView num=tv("№ "+t.number,16,WHITE,true); r1.addView(num);
        TextView badge=pill(t.type,typeBg(t),typeColor(t)); LinearLayout.LayoutParams bp=new LinearLayout.LayoutParams(-2,-2); bp.leftMargin=dp(8); badge.setLayoutParams(bp); r1.addView(badge);
        right.addView(r1);
        right.addView(tv("Прибытие "+t.arr+" · "+from()+" → "+to()+" · "+t.duration+" мин",12,MUTED,false));
        c.addView(right);
        LinearLayout.LayoutParams wrap=new LinearLayout.LayoutParams(-1,-2); wrap.bottomMargin=dp(10); c.setLayoutParams(wrap);
        return c;
    }
    @Override protected void onDestroy(){alive=false;handler.removeCallbacksAndMessages(null);stopLocation();executor.shutdownNow();super.onDestroy();}
}
