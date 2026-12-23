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
import android.speech.tts.TextToSpeech;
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
    static final double KLAT=55.97972, KLON=37.17361, PLAT=56.184285, PLON=36.971576;
    static final int BG=Color.rgb(10,14,20), SURFACE=Color.rgb(22,30,42), MUTED=Color.rgb(160,174,192), WHITE=Color.WHITE, GREEN=Color.rgb(52,211,153), BLUE=Color.rgb(103,190,248), AMBER=Color.rgb(251,191,36);
    final Handler handler=new Handler(Looper.getMainLooper());
    final ExecutorService executor=Executors.newSingleThreadExecutor();
    final TimeZone msk=TimeZone.getTimeZone("Europe/Moscow");
    final List<Train> trains=new ArrayList<>();
    LocationManager lm;
    LocationListener listener;
    TextToSpeech tts;
    boolean ttsReady=false, forward=true, manual=false, busy=false, alive=true, autoSpoken=false;
    long lastAttempt=0; int locationRequestId=0;
    int directionGeneration=0;
    long updatedAt=0;
    String locationStatus="Геолокация ещё не определена", networkStatus="Загрузка расписания…", lastAnnouncement="";
    TextView loc, route, status, hero, heroSub, stamp;
    LinearLayout list;
    Button autoBtn, swapBtn, speakBtn, refreshBtn;

    static class Train { String number, dep, arr, type, details; long departure; }
    int dp(float x){return (int)(x*getResources().getDisplayMetrics().density+0.5f);}
    GradientDrawable bg(int color,float radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    TextView text(String value,int size,int color,boolean bold){TextView t=new TextView(this);t.setText(value);t.setTextColor(color);t.setTextSize(size);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;}
    View space(int h){View v=new View(this);v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(h)));return v;}
    Button button(String s,int color){Button b=new Button(this);b.setAllCaps(false);b.setText(s);b.setTextColor(WHITE);b.setTextSize(14);b.setBackground(bg(color,14));b.setPadding(dp(10),dp(10),dp(10),dp(10));return b;}
    String from(){return forward?"Зеленоград-Крюково":"Подсолнечная";}
    String to(){return forward?"Подсолнечная":"Зеленоград-Крюково";}
    @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
      tts=new TextToSpeech(this,s->{ttsReady=s==TextToSpeech.SUCCESS;if(ttsReady)tts.setLanguage(new Locale("ru","RU"));});
      ScrollView sc=new ScrollView(this);sc.setBackgroundColor(BG);LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(18),dp(20),dp(18),dp(28));sc.addView(root);
      root.addView(text("ЭЛЕКТРИЧКИ",12,GREEN,true));root.addView(space(6));root.addView(text("Крюково ↔ Подсолнечная",25,WHITE,true));root.addView(space(6));root.addView(text("Поезда на ближайшие 60 минут",14,MUTED,false));root.addView(space(16));
      loc=text("📍 "+locationStatus,14,WHITE,false);loc.setPadding(dp(14),dp(14),dp(14),dp(14));loc.setBackground(bg(SURFACE,16));root.addView(loc);root.addView(space(10));
      autoBtn=button("📍  Определить станцию",SURFACE);autoBtn.setOnClickListener(v->{manual=false;requestLocation();});root.addView(autoBtn);root.addView(space(10));
      route=text("",17,WHITE,true);root.addView(route);root.addView(space(8));
      swapBtn=button("⇄  Изменить направление",Color.rgb(37,52,70));swapBtn.setOnClickListener(v->{manual=true;changeDirection(!forward);});root.addView(swapBtn);root.addView(space(16));
      LinearLayout box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(17),dp(16),dp(17),dp(16));box.setBackground(bg(Color.rgb(16,86,68),20));box.addView(text("БЛИЖАЙШАЯ",12,GREEN,true));box.addView(space(6));hero=text("Загрузка…",28,WHITE,true);box.addView(hero);heroSub=text("",14,WHITE,false);box.addView(heroSub);root.addView(box);root.addView(space(10));
      speakBtn=button("🔊  Произнести ближайшую",Color.rgb(32,110,161));speakBtn.setOnClickListener(v->speakNext());root.addView(speakBtn);root.addView(space(14));
      status=text("",14,MUTED,false);root.addView(status);root.addView(space(10));list=new LinearLayout(this);list.setOrientation(1);root.addView(list);root.addView(space(12));
      refreshBtn=button("↻  Обновить расписание",SURFACE);refreshBtn.setOnClickListener(v->refresh());root.addView(refreshBtn);root.addView(space(12));
      stamp=text("",12,MUTED,false);root.addView(stamp);root.addView(space(10));TextView link=text("Открыть расписание Tutu →",14,BLUE,true);link.setOnClickListener(v->startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url(forward,false)))));root.addView(link);
      root.addView(space(10));root.addView(text("Время московское. Учитывайте возможные задержки и сверяйтесь с табло. Тип состава может измениться.",12,MUTED,false));setContentView(sc);
      lm=(LocationManager)getSystemService(LOCATION_SERVICE);render();requestLocation();refresh();handler.postDelayed(tick,20000);
    }
    Runnable tick=new Runnable(){public void run(){if(!alive)return;render();if(!busy && System.currentTimeMillis()-lastAttempt>60000)refresh();handler.postDelayed(this,20000);}};
    String url(boolean f,boolean tomorrow){return "https://www.tutu.ru/rasp.php?st1="+(f?"80710&st2=81310":"81310&st2=80710")+(tomorrow?"&date=tomorrow":"");}
    void changeDirection(boolean f){if(forward==f){render();return;}forward=f;directionGeneration++;trains.clear();updatedAt=0;networkStatus="Загрузка расписания…";autoSpoken=false;render();refresh();}
    void requestLocation(){
      if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED && checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10);return;}
      locate();
    }
    @Override public void onRequestPermissionsResult(int code,String[] p,int[] grants){super.onRequestPermissionsResult(code,p,grants);if(code!=10)return;boolean ok=false;for(int g:grants) if(g==PackageManager.PERMISSION_GRANTED)ok=true;if(ok)locate();else{locationStatus="Нет разрешения. Выберите направление вручную.";render();}}
    void stopLocation(){try{if(lm!=null&&listener!=null)lm.removeUpdates(listener);}catch(Exception ignored){}listener=null;}
    void locate(){try{stopLocation();final int requestId=++locationRequestId;locationStatus="Определяем местоположение…";render();
      listener=new LocationListener(){public void onLocationChanged(Location l){if(l!=null && System.currentTimeMillis()-l.getTime()<=120000 && l.getAccuracy()<=2000){applyLocation(l);stopLocation();}} public void onStatusChanged(String p,int s,Bundle e){} public void onProviderEnabled(String p){} public void onProviderDisabled(String p){}};
      boolean requested=false;
      for(String provider:new String[]{LocationManager.NETWORK_PROVIDER,LocationManager.GPS_PROVIDER}){try{if(lm.isProviderEnabled(provider)){lm.requestLocationUpdates(provider,1000,0,listener);requested=true;}}catch(Exception ignored){}}
      if(!requested){locationStatus="Геолокация выключена. Выберите направление вручную.";render();return;}
      handler.postDelayed(()->{if(listener!=null && requestId==locationRequestId){stopLocation();locationStatus="Не удалось определить местоположение. Выберите направление вручную.";render();}},15000);
    }catch(Exception e){locationStatus="Геолокация недоступна. Выберите направление вручную.";render();}}
    void applyLocation(Location l){
      if(System.currentTimeMillis()-l.getTime()>120000 || l.getAccuracy()>2000){locationStatus="Нет точного местоположения. Выберите направление вручную.";render();return;}
      float[] k=new float[1],p=new float[1];Location.distanceBetween(l.getLatitude(),l.getLongitude(),KLAT,KLON,k);Location.distanceBetween(l.getLatitude(),l.getLongitude(),PLAT,PLON,p);
      if(k[0]<2000){locationStatus="Рядом с Зеленоградом-Крюково · "+Math.round(k[0])+" м";if(!manual)changeDirection(true);}
      else if(p[0]<2000){locationStatus="Рядом с Подсолнечной · "+Math.round(p[0])+" м";if(!manual)changeDirection(false);}
      else locationStatus="Вы не рядом со станциями. Выберите направление вручную.";
      render();
    }
    String download(String link) throws Exception {HttpURLConnection c=(HttpURLConnection)new URL(link).openConnection();c.setConnectTimeout(12000);c.setReadTimeout(15000);c.setRequestProperty("User-Agent","Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/120.0 Mobile Safari/537.36");c.setRequestProperty("Accept","text/html");try{int code=c.getResponseCode();if(code!=200)throw new Exception("HTTP "+code);try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){byte[] b=new byte[8192];int n;while((n=in.read(b))!=-1){if(out.size()+n>5000000)throw new Exception("Response too large");out.write(b,0,n);}return new String(out.toByteArray(),StandardCharsets.UTF_8);}}finally{c.disconnect();}}
    List<Train> parse(String html,boolean f) throws Exception {
      int script=html.indexOf("<script id=\"__NEXT_DATA__\"");if(script<0)throw new Exception("Расписание отсутствует в ответе");int begin=html.indexOf('>',script), end=html.indexOf("</script>",begin);if(begin<0||end<0)throw new Exception("Неверный ответ");
      JSONObject root=new JSONObject(html.substring(begin+1,end));JSONObject d=root.getJSONObject("props").getJSONObject("pageProps").getJSONObject("backendData").getJSONObject("serverSearchData").getJSONObject("dictionary");
      JSONObject segments=d.getJSONObject("common").getJSONObject("segments"), etrain=d.getJSONObject("etrain"), voyages=etrain.getJSONObject("voyages"), vehicles=etrain.getJSONObject("vehicles");
      SimpleDateFormat iso=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX",Locale.US);SimpleDateFormat hh=new SimpleDateFormat("HH:mm",new Locale("ru"));hh.setTimeZone(msk);List<Train> out=new ArrayList<>();
      Iterator<String> it=segments.keys();while(it.hasNext()){JSONObject x=segments.optJSONObject(it.next());if(x==null||!"etrain".equals(x.optString("type")))continue;
        int from=x.optInt("departureGeoPointId"),to=x.optInt("arrivalGeoPointId");if(from!=(f?2958875:2958768)||to!=(f?2958768:2958875))continue;
        JSONObject v=voyages.optJSONObject(x.optString("voyageNumber")), vehicle=vehicles.optJSONObject(x.optString("vehicleId"));if(v==null)continue;
        Date dep=iso.parse(x.getString("departureDateTime")),arr=iso.parse(x.getString("arrivalDateTime"));if(dep==null||arr==null)continue;
        Train t=new Train();t.number=v.optString("number","—");t.dep=hh.format(dep);t.arr=hh.format(arr);t.departure=dep.getTime();String code=vehicle==null?"":vehicle.optString("code");
        if("comfort".equals(code))t.type="Ласточка «Комфорт»";else if(code.toLowerCase(Locale.US).contains("swallow"))t.type="Ласточка «Экспресс»";else if(code.startsWith("simple"))t.type="Обычная электричка";else t.type="Тип не указан";
        t.details="В пути: "+x.optInt("duration",0)+" мин";out.add(t);
      }
      if(out.isEmpty())throw new Exception("Не удалось прочитать расписание");return out;
    }
    void refresh(){if(busy)return;busy=true;lastAttempt=System.currentTimeMillis();int gen=directionGeneration;boolean f=forward;networkStatus="Обновляем расписание…";render();
      executor.execute(()->{List<Train> out=new ArrayList<>();String error="";try{out.addAll(parse(download(url(f,false)),f));out.addAll(parse(download(url(f,true)),f));}catch(Exception e){error=e.getMessage()==null?"ошибка сети":e.getMessage();}
        final List<Train> got=out;final String err=error;handler.post(()->{busy=false;if(!alive)return;if(gen!=directionGeneration){refresh();return;}if(!err.isEmpty()){trains.clear();updatedAt=0;networkStatus="Не удалось обновить расписание. Проверьте интернет и попробуйте снова.";}else{Map<String,Train> unique=new HashMap<>();for(Train t:got)unique.put(t.number+"/"+t.departure,t);trains.clear();trains.addAll(unique.values());Collections.sort(trains,(a,b)->Long.compare(a.departure,b.departure));updatedAt=System.currentTimeMillis();networkStatus="Расписание обновлено";}render();});});
    }
    List<Train> next(){long now=System.currentTimeMillis();List<Train> x=new ArrayList<>();if(updatedAt==0||now-updatedAt>5*60*1000)return x;for(Train t:trains)if(t.departure>=now && t.departure<=now+60*60*1000)x.add(t);return x;}
    int minutes(Train t){return (int)Math.max(0,Math.ceil((t.departure-System.currentTimeMillis())/60000.0));}
    String waitText(int m){if(m==0)return "отправляется сейчас";int n=m%100;if(n>=11&&n<=14)return "через "+m+" минут";switch(m%10){case 1:return "через "+m+" минуту";case 2:case 3:case 4:return "через "+m+" минуты";default:return "через "+m+" минут";}}
    void render(){if(loc==null)return;loc.setText("📍  "+locationStatus+(manual?"\nНаправление выбрано вручную":""));route.setText(from()+"  →  "+to());status.setText(networkStatus);list.removeAllViews();List<Train> upcoming=next();
      if(updatedAt==0 || System.currentTimeMillis()-updatedAt>5*60*1000){hero.setText(busy?"Загрузка…":"Нет данных");heroSub.setText("Актуальное расписание не загружено");}
      else if(upcoming.isEmpty()){hero.setText("В ближайший час нет");heroSub.setText("По данным Tutu · направление: "+to());}
      else {Train n=upcoming.get(0);hero.setText(n.dep+"  ·  "+waitText(minutes(n)));heroSub.setText("№ "+n.number+" · "+n.type+"\nПрибытие в "+n.arr+" · "+n.details);
        for(Train t:upcoming){LinearLayout card=new LinearLayout(this);card.setOrientation(1);card.setPadding(dp(15),dp(13),dp(15),dp(13));card.setBackground(bg(SURFACE,16));card.addView(text(t.dep+"  ·  "+waitText(minutes(t)),20,WHITE,true));card.addView(space(5));card.addView(text(t.type+"  ·  № "+t.number,15,t.type.contains("Экспресс")?AMBER:GREEN,true));card.addView(text("Прибытие "+t.arr+"  ·  "+t.details,14,MUTED,false));card.setOnClickListener(v->speak(t));list.addView(card);list.addView(space(9));}}
      SimpleDateFormat time=new SimpleDateFormat("HH:mm:ss",new Locale("ru"));time.setTimeZone(msk);stamp.setText(updatedAt>0?"Источник: Tutu · обновлено "+time.format(new Date(updatedAt))+" МСК":"Источник: Tutu · загрузка требует интернет");
    }
    void speak(Train t){if(!ttsReady){Toast.makeText(this,"Голосовой движок ещё загружается",Toast.LENGTH_SHORT).show();return;}String msg="От станции "+from()+" до станции "+to()+". Поезд номер "+t.number+", "+t.type+", отправление в "+t.dep+", "+waitText(minutes(t))+". Прибытие в "+t.arr+".";tts.speak(msg,TextToSpeech.QUEUE_FLUSH,null,"train");}
    void speakNext(){List<Train> n=next();if(n.isEmpty()){Toast.makeText(this,updatedAt==0?"Нет актуального расписания":"На ближайший час поездов нет",Toast.LENGTH_SHORT).show();return;}speak(n.get(0));}
    @Override protected void onDestroy(){alive=false;handler.removeCallbacksAndMessages(null);stopLocation();executor.shutdownNow();if(tts!=null){tts.stop();tts.shutdown();}super.onDestroy();}
}
