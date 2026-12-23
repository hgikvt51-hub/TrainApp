package ru.hgikvt.train;
import android.Manifest;
import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.speech.tts.TextToSpeech;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import java.util.*;

public class MainActivity extends Activity {
    // координаты станций: Крюково (Зеленоград-Крюково) и Подсолнечная
    static final double KRYUKOVO_LAT = 55.9897, KRYUKOVO_LON = 37.1969;
    static final double PODSOLN_LAT = 56.1917, PODSOLN_LON = 36.9919;
    static final double STATION_RADIUS_M = 2500; // если ближе к станции — считаем, что вы на ней

    private static final String[][] FWD = {
        {"6620","00:44","01:10","26","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Решетниково","везде"},
        {"6700","04:38","05:04","26","Обычная электричка","Зеленоград-Крюково — Тверь","везде"},
        {"6502","04:58","05:22","24","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Клин","везде"},
        {"7922","05:22","05:36","14","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","без остановок"},
        {"6702","05:28","05:50","22","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Тверь","кроме: Алабушево, Поваровка"},
        {"6504","06:13","06:47","34","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Клин","везде"},
        {"6602","06:31","06:54","23","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Конаково ГРЭС","кроме: Алабушево"},
        {"7902","06:49","07:08","19","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Клин","Алабушево, Поварово-1, Подсолнечная"},
        {"7924","07:36","07:54","18","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","Алабушево, Поварово-1, Подсолнечная"},
        {"6506","07:46","08:10","24","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Клин","везде"},
        {"6402","07:56","08:25","29","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Подсолнечная","везде"},
        {"7926","08:20","08:36","16","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","Поварово-1, Подсолнечная"},
        {"6604","08:26","08:51","25","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Конаково ГРЭС","везде"},
        {"6704","08:36","09:03","27","Обычная электричка","Москва (Ленинградский вокзал) — Подсолнечная","везде"},
        {"6508","08:46","09:10","24","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Клин","везде"},
        {"6706","08:56","09:16","20","Обычная электричка","Москва (Ленинградский вокзал) — Тверь","Поварово-1, Берёзки-Дачные, Подсолнечная"},
        {"7904","09:06","09:25","19","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Клин","Алабушево, Поварово-1, Подсолнечная"},
        {"7928","09:14","09:31","17","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","Алабушево, Подсолнечная"},
        {"6606","09:18","09:40","22","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Конаково ГРЭС","кроме: Алабушево, Поваровка"},
        {"6404","09:26","09:54","28","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Подсолнечная","кроме: Алабушево"},
        {"7930","10:09","10:26","17","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","Поварово-1, Подсолнечная"},
        {"7102","13:30","13:45","15","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Клин","Поварово-1, Подсолнечная"},
        {"7936","14:28","14:45","17","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","Алабушево, Подсолнечная"},
        {"6710","14:36","14:55","19","Обычная электричка","Москва (Ленинградский вокзал) — Тверь","Радищево, Поварово-1, Подсолнечная"},
        {"6610","14:46","15:11","25","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Конаково ГРЭС","везде"},
        {"6514","14:56","15:19","23","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Клин","кроме: Радищево"},
        {"6408","15:06","15:31","25","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Подсолнечная","кроме: Алабушево, Берёзки-Дачные"},
        {"7958","15:23","15:36","13","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","без остановок"},
        {"7122","15:29","15:42","13","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Клин","без остановок"},
        {"7938","16:22","16:35","13","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь",""},
        {"6712","16:26","16:43","17","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Тверь","Поварово-1, Подсолнечная"},
        {"6516","16:36","17:00","24","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Клин","везде"},
        {"6410","16:46","17:11","25","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Подсолнечная","кроме: Алабушево, Радищево"},
        {"7908","17:02","17:21","19","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Клин","Алабушево, Поварово-1, Подсолнечная"},
        {"7940","17:10","17:28","18","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","Алабушево, Подсолнечная"},
        {"6526","17:15","17:40","25","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Клин","везде"},
        {"6612","18:15","18:49","34","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Конаково ГРЭС","кроме: Алабушево, Радищево"},
        {"7954","18:22","18:35","13","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","без остановок"},
        {"7942","18:27","18:40","13","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","без остановок"},
        {"6714","18:30","18:54","24","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Тверь","везде"},
        {"6412","18:36","19:01","25","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Подсолнечная","кроме: Радищево, Берёзки-Дачные"},
        {"7910","18:42","19:06","24","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Клин","кроме: Радищево, Поваровка"},
        {"6716","18:48","19:11","23","Обычная электричка","Москва (Ленинградский вокзал) — Тверь","кроме: Радищево"},
        {"7914","19:00","19:17","17","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Конаково ГРЭС","Поварово-1, Подсолнечная"},
        {"7944","19:06","19:25","19","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","Алабушево, Поварово-1, Подсолнечная"},
        {"7960/7962","19:23","19:38","15","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Бологое-Московское","без остановок"},
        {"6518","19:26","19:51","25","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Клин","кроме: Радищево"},
        {"6414","19:36","20:28","52","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Подсолнечная","везде"},
        {"7946","20:21","20:38","17","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","Поварово-1, Подсолнечная"},
        {"6614","20:28","20:49","21","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Конаково ГРЭС","кроме: Радищево, Берёзки-Дачные"},
        {"7952","20:37","21:00","23","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Клин","кроме: Радищево"},
        {"6416","20:47","21:16","29","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Подсолнечная","везде"},
        {"7948","21:34","21:49","15","Ласточка «Экспресс»","Москва (Ленинградский вокзал) — Тверь","Поварово-1, Подсолнечная"},
        {"6718","21:46","22:11","25","Обычная электричка","Москва (Ленинградский вокзал) — Тверь","везде"},
        {"6522","21:54","22:20","26","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Клин","везде"},
        {"6616","22:04","22:30","26","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Конаково ГРЭС","везде"},
        {"6720","22:36","23:01","25","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Тверь","везде"},
        {"6618","22:55","23:21","26","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Конаково ГРЭС","везде"},
        {"6418","23:06","23:35","29","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Подсолнечная","везде"},
        {"6524","23:27","23:54","27","Ласточка «Комфорт»","Москва (Ленинградский вокзал) — Клин","везде"},
    };
    private static final String[][] REV = {
        {"6501","04:00","04:36","36","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","кроме: Алабушево"},
        {"6505","04:59","05:26","27","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","везде"},
        {"6507","05:30","05:56","26","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","везде"},
        {"6701","05:40","06:06","26","Обычная электричка","Тверь — Москва (Ленинградский вокзал)","везде"},
        {"6509","05:50","06:16","26","Ласточка «Комфорт»","Решетниково — Москва (Ленинградский вокзал)","везде"},
        {"6601","06:00","06:26","26","Ласточка «Комфорт»","Конаково ГРЭС — Москва (Ленинградский вокзал)","везде"},
        {"6511","06:09","06:36","27","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","везде"},
        {"6703","06:16","06:45","29","Ласточка «Комфорт»","Тверь — Москва (Ленинградский вокзал)","везде"},
        {"7901","06:39","06:55","16","Ласточка «Экспресс»","Клин — Москва (Ленинградский вокзал)","Поварово-1, Зеленоград-Крюково"},
        {"7921","06:45","07:00","15","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","без остановок"},
        {"6401","06:49","07:16","27","Ласточка «Комфорт»","Подсолнечная — Москва (Ленинградский вокзал)","2 платф.<br>кроме: Алабушево"},
        {"7951","07:08","07:39","31","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","кроме: Поваровка, Радищево"},
        {"6705","07:17","07:46","29","Обычная электричка","Тверь — Москва (Ленинградский вокзал)","везде"},
        {"6513","07:28","07:56","28","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","везде"},
        {"6603","07:34","08:16","42","Ласточка «Комфорт»","Конаково ГРЭС — Москва (Ленинградский вокзал)","везде"},
        {"7905","07:43","08:03","20","Ласточка «Экспресс»","Конаково ГРЭС — Москва (Ленинградский вокзал)","Поварово-1, Алабушево, Зеленоград-Крюково"},
        {"7923","07:49","08:08","19","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","Поварово-1, Алабушево, Зеленоград-Крюково"},
        {"6515","07:56","08:36","40","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","везде"},
        {"6517","08:24","08:46","22","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","кроме: Радищево, Алабушево"},
        {"6403","08:55","09:26","31","Ласточка «Комфорт»","Подсолнечная — Москва (Ленинградский вокзал)","2 платф.<br>кроме: Радищево, Алабушево"},
        {"7961/7963","09:07","09:31","24","Ласточка «Экспресс»","Бологое-Московское — Москва (Ленинградский вокзал)","Поварово-1, Алабушево, Зеленоград-Крюково"},
        {"7903","09:12","09:36","24","Ласточка «Экспресс»","Клин — Москва (Ленинградский вокзал)","кроме: Поваровка, Радищево"},
        {"7925","09:23","09:47","24","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","Поварово-1, Алабушево, Зеленоград-Крюково"},
        {"6519","09:30","09:56","26","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","кроме: Берёзки-Дачные"},
        {"6605","09:42","10:06","24","Ласточка «Комфорт»","Конаково ГРЭС — Москва (Ленинградский вокзал)","кроме: Радищево, Алабушево"},
        {"6707","09:56","10:17","21","Ласточка «Комфорт»","Тверь — Москва (Ленинградский вокзал)","кроме: Поваровка, Радищево"},
        {"6405","10:39","11:06","27","Ласточка «Комфорт»","Подсолнечная — Москва (Ленинградский вокзал)","2 платф.<br>везде"},
        {"7927","11:15","11:28","13","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","без остановок"},
        {"6607","11:31","11:56","25","Ласточка «Комфорт»","Конаково ГРЭС — Москва (Ленинградский вокзал)","везде"},
        {"6521","11:41","12:06","25","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","везде"},
        {"6709","11:51","12:16","25","Обычная электричка","Подсолнечная — Москва (Ленинградский вокзал)","2 платф.<br>кроме: Радищево"},
        {"7949","12:05","12:21","16","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","Поварово-1, Зеленоград-Крюково"},
        {"7101","12:52","13:11","19","Ласточка «Экспресс»","Клин — Москва (Ленинградский вокзал)","Поварово-1, Зеленоград-Крюково"},
        {"7931","13:01","13:18","17","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","Поварово-1, Зеленоград-Крюково"},
        {"6611","15:27","15:46","19","Ласточка «Комфорт»","Конаково ГРЭС — Москва (Ленинградский вокзал)","Поварово-1, Зеленоград-Крюково"},
        {"7103","15:34","15:58","24","Ласточка «Экспресс»","Клин — Москва (Ленинградский вокзал)","Поварово-1, Зеленоград-Крюково"},
        {"6713","15:43","16:06","23","Обычная электричка","Тверь — Москва (Ленинградский вокзал)","кроме: Радищево"},
        {"6409","15:53","16:16","23","Ласточка «Комфорт»","Подсолнечная — Москва (Ленинградский вокзал)","2 платф.<br>Поварово-1, Радищево, Зеленоград-Крюково"},
        {"7937","16:10","16:22","12","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)",""},
        {"7939","17:02","17:22","20","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","Поварово-1, Алабушево, Зеленоград-Крюково"},
        {"6529","17:20","17:46","26","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","кроме: Радищево"},
        {"6411","17:24","17:56","32","Ласточка «Комфорт»","Подсолнечная — Москва (Ленинградский вокзал)","2 платф.<br>везде"},
        {"7123","17:47","18:05","18","Ласточка «Экспресс»","Клин — Москва (Ленинградский вокзал)","Поварово-1, Алабушево, Зеленоград-Крюково"},
        {"6715","18:02","18:26","24","Обычная электричка","Тверь — Москва (Ленинградский вокзал)","кроме: Берёзки-Дачные, Радищево"},
        {"7957","18:17","18:55","38","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","Поварово-1, Зеленоград-Крюково"},
        {"7105","18:54","19:14","20","Ласточка «Экспресс»","Клин — Москва (Ленинградский вокзал)","Поварово-1, Зеленоград-Крюково"},
        {"6531","19:02","19:26","24","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","кроме: Радищево"},
        {"6413","19:13","19:36","23","Ласточка «Комфорт»","Подсолнечная — Москва (Ленинградский вокзал)","2 платф.<br>Поварово-1, Радищево, Зеленоград-Крюково"},
        {"7941","19:20","19:40","20","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","Поварово-1, Алабушево, Зеленоград-Крюково"},
        {"6533","19:29","19:56","27","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","кроме: Алабушево"},
        {"6613","19:38","20:06","28","Ласточка «Комфорт»","Конаково ГРЭС — Москва (Ленинградский вокзал)","везде"},
        {"6717","19:44","20:24","40","Ласточка «Комфорт»","Тверь — Москва (Ленинградский вокзал)","кроме: Радищево"},
        {"7943","19:52","20:10","18","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","Поварово-1, Алабушево, Зеленоград-Крюково"},
        {"6415","20:45","21:16","31","Ласточка «Комфорт»","Подсолнечная — Москва (Ленинградский вокзал)","2 платф.<br>везде"},
        {"6721","21:12","21:46","34","Обычная электричка","Тверь — Зеленоград-Крюково","кроме: Берёзки-Дачные"},
        {"7945","21:18","21:39","21","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","Поварово-1, Алабушево, Зеленоград-Крюково"},
        {"6535","21:25","22:06","41","Ласточка «Комфорт»","Клин — Москва (Ленинградский вокзал)","везде"},
        {"6615","21:52","22:16","24","Ласточка «Комфорт»","Конаково ГРЭС — Москва (Ленинградский вокзал)","кроме: Радищево"},
        {"7947","22:03","22:20","17","Ласточка «Экспресс»","Тверь — Москва (Ленинградский вокзал)","Поварово-1, Зеленоград-Крюково"},
        {"6417","22:50","23:16","26","Ласточка «Комфорт»","Подсолнечная — Москва (Ленинградский вокзал)","2 платф.<br>кроме: Берёзки-Дачные, Алабушево"},
        {"6723","23:09","23:41","32","Ласточка «Комфорт»","Тверь — Москва (Ленинградский вокзал)","кроме: Алабушево"},
        {"6617","23:25","23:47","22","Ласточка «Комфорт»","Конаково ГРЭС — Москва (Ленинградский вокзал)","кроме: Берёзки-Дачные, Поваровка"},
    };

    static final int BG = Color.rgb(10,14,20);
    static final int SURFACE = Color.rgb(22,30,42);
    static final int SURFACE2 = Color.rgb(30,41,57);
    static final int WHITE = Color.WHITE;
    static final int MUTED = Color.rgb(148,163,184);
    static final int GREEN = Color.rgb(52,211,153);
    static final int BLUE = Color.rgb(56,189,248);
    static final int AMBER = Color.rgb(251,191,36);

    boolean nearKryukovo = true; // true: Крюково -> Подсолнечная, false: обратно (определяется по геолокации)
    boolean manual = false;
    String[][] data() { return nearKryukovo ? FWD : REV; }
    String fromName() { return nearKryukovo ? "Зеленоград-Крюково" : "Подсолнечная"; }
    String toName() { return nearKryukovo ? "Подсолнечная" : "Зеленоград-Крюково"; }

    LinearLayout listBox;
    TextView heroMain, heroSub, locText, clockText, nextInfo;
    Button speakBtn;
    TextToSpeech tts;
    boolean ttsReady = false;
    Handler handler = new Handler(Looper.getMainLooper());
    SharedPreferences prefs;
    String lastSpoken = "";

    Runnable tick = new Runnable() {
        public void run() {
            render();
            handler.postDelayed(this, 20000);
        }
    };

    int dp(float v){ return (int)(v*getResources().getDisplayMetrics().density+0.5f); }
    GradientDrawable shape(int color, float r){ GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(r)); return d; }
    GradientDrawable shapeStroke(int color, float r, int stroke){ GradientDrawable d=shape(color,r); d.setStroke(dp(1), stroke); return d; }

    TextView tv(String s,int sp,int color,boolean bold){
        TextView t=new TextView(this); t.setText(s); t.setTextSize(sp); t.setTextColor(color);
        t.setTypeface(Typeface.create(Typeface.DEFAULT, bold?Typeface.BOLD:Typeface.NORMAL));
        return t;
    }

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        prefs = getSharedPreferences("train", MODE_PRIVATE);
        manual = prefs.getBoolean("manual", false);
        nearKryukovo = prefs.getBoolean("dir_kryukovo", true);
        tts = new TextToSpeech(this, status -> { ttsReady = (status==TextToSpeech.SUCCESS); if(ttsReady) tts.setLanguage(Locale.getDefault()); });

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(18), dp(18), dp(24));
        scroll.addView(root);

        TextView title = tv("🚆  Электрички", 26, WHITE, true);
        root.addView(title);
        TextView sub = tv("Крюково ⇄ Подсолнечная · ближайший час", 14, MUTED, false);
        root.addView(sub);
        root.addView(sp(10));

        // блок местоположения
        LinearLayout locCard = new LinearLayout(this);
        locCard.setOrientation(LinearLayout.VERTICAL);
        locCard.setPadding(dp(16),dp(14),dp(16),dp(14));
        locCard.setBackground(shapeStroke(SURFACE,18,Color.rgb(51,65,85)));
        locText = tv("📍 Местоположение…", 15, WHITE, true);
        locCard.addView(locText);
        clockText = tv("", 13, MUTED, false);
        locCard.addView(clockText);
        root.addView(locCard);
        root.addView(sp(12));

        // переключатель направления
        LinearLayout dirRow = new LinearLayout(this);
        dirRow.setOrientation(LinearLayout.HORIZONTAL);
        Button bFwd = dirBtn("Крюково → Подсолнечная");
        Button bRev = dirBtn("Подсолнечная → Крюково");
        bFwd.setOnClickListener(v->{ manual=true; nearKryukovo=true; saveDir(); render(); });
        bRev.setOnClickListener(v->{ manual=true; nearKryukovo=false; saveDir(); render(); });
        dirRow.addView(bFwd, new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout.LayoutParams spm=new LinearLayout.LayoutParams(dp(8),1); dirRow.addView(new View(this), spm);
        dirRow.addView(bRev, new LinearLayout.LayoutParams(0,-2,1));
        root.addView(dirRow);
        root.addView(sp(6));
        TextView hint = tv("Направление само выбирается по геолокации. Кнопки — если геолокация недоступна.", 12, MUTED, false);
        root.addView(hint);
        root.addView(sp(14));

        // главный блок — ближайшая
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(dp(18),dp(16),dp(18),dp(16));
        hero.setBackground(shape(GREEN,20));
        TextView heroLabel = tv("Ближайшая электричка", 13, Color.rgb(6,60,40), true);
        hero.addView(heroLabel);
        heroMain = tv("—", 30, Color.rgb(6,40,28), true);
        hero.addView(heroMain);
        heroSub = tv("", 15, Color.rgb(10,70,48), false);
        hero.addView(heroSub);
        root.addView(hero);
        root.addView(sp(12));

        speakBtn = new Button(this);
        speakBtn.setText("🔊  Произнести вслух");
        speakBtn.setTextSize(16); speakBtn.setTextColor(WHITE);
        speakBtn.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        speakBtn.setBackground(shape(BLUE,16));
        speakBtn.setPadding(dp(12),dp(12),dp(12),dp(12));
        speakBtn.setOnClickListener(v->speakNext(true));
        root.addView(speakBtn);
        root.addView(sp(8));

        nextInfo = tv("Ближайшие поезда на следующий час — ниже. Нажатие на карточку — произнести её вслух.", 13, MUTED, false);
        root.addView(nextInfo);
        root.addView(sp(12));

        listBox = new LinearLayout(this);
        listBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(listBox);
        root.addView(sp(16));

        TextView foot = tv("Расписание: среда, 23 декабря 2026 (МТППК, по данным Яндекс Расписаний / Tutu). В выходные и при изменениях сверяйтесь с табло станции.", 12, MUTED, false);
        root.addView(foot);
        root.addView(sp(10));
        TextView link = tv("Открыть живое расписание →", 14, BLUE, true);
        link.setOnClickListener(v->{
            String url = nearKryukovo
                ? "https://rasp.yandex.ru/suburban/kryukovo-train-station--podsolnechnaya/today"
                : "https://rasp.yandex.ru/suburban/podsolnechnaya--kryukovo-train-station/today";
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        });
        root.addView(link);

        setContentView(scroll);
        render();
        requestAndLocate();
        handler.postDelayed(tick, 20000);
    }

    void saveDir(){ prefs.edit().putBoolean("manual", manual).putBoolean("dir_kryukovo", nearKryukovo).apply(); }

    Button dirBtn(String s){
        Button b=new Button(this); b.setText(s); b.setTextSize(13); b.setTextColor(WHITE);
        b.setBackground(shapeStroke(SURFACE2,14,Color.rgb(71,85,105)));
        b.setPadding(dp(8),dp(10),dp(8),dp(10));
        return b;
    }
    View sp(int h){ View v=new View(this); v.setLayoutParams(new LinearLayout.LayoutParams(1,dp(h))); return v; }

    // ---------- геолокация ----------
    void requestAndLocate(){
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED
            || checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)==PackageManager.PERMISSION_GRANTED) {
            locate();
        } else {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION}, 1);
        }
    }
    @Override public void onRequestPermissionsResult(int code, String[] perms, int[] grants){
        super.onRequestPermissionsResult(code, perms, grants);
        if (grants.length>0 && grants[0]==PackageManager.PERMISSION_GRANTED) locate();
        else { locText.setText("📍 Нет разрешения на геолокацию — направление задаётся кнопками"); render(); }
    }
    void locate(){
        try {
            LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
            if (lm==null || !lm.isProviderEnabled(LocationManager.GPS_PROVIDER) && !lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                locText.setText("📍 Геолокация выключена — включите её или выберите направление кнопками");
                return;
            }
            Location best=null;
            for (String p : new String[]{LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER}) {
                Location l=null;
                try { l=lm.getLastKnownLocation(p); } catch(Exception ignored){}
                if (l!=null && (best==null || l.getTime()>best.getTime())) best=l;
            }
            if (best==null) {
                locText.setText("📍 Определяю местоположение…");
                // подписка на одно обновление
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, 0, 0, loc -> {
                    applyLocation(loc);
                    try{ lm.removeUpdates(null); }catch(Exception ignored){}
                });
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 0, 0, loc -> applyLocation(loc));
                new Handler(Looper.getMainLooper()).postDelayed(()->{ if(locText.getText().toString().contains("Определяю")) locText.setText("📍 Не удалось определить — выберите направление кнопками"); }, 8000);
            } else applyLocation(best);
        } catch(Exception e){ locText.setText("📍 Геолокация недоступна — направление задаётся кнопками"); }
    }
    void applyLocation(Location loc){
        if (loc==null) return;
        double dK = dist(loc.getLatitude(), loc.getLongitude(), KRYUKOVO_LAT, KRYUKOVO_LON);
        double dP = dist(loc.getLatitude(), loc.getLongitude(), PODSOLN_LAT, PODSOLN_LON);
        String station;
        if (dK <= STATION_RADIUS_M) { station="Зеленоград-Крюково"; if(!manual) nearKryukovo=true; }
        else if (dP <= STATION_RADIUS_M) { station="Подсолнечная"; if(!manual) nearKryukovo=false; }
        else station = (dK < dP) ? "ближе к Крюково" : "ближе к Подсолнечной";
        // если не на станции, направление не навязываем: остаётся ручное/сохранённое
        locText.setText(String.format(Locale.getDefault(), "📍 Вы: %s (%.1f км до Крюково, %.1f км до Подсолнечной)", station, dK/1000.0, dP/1000.0));
        saveDir();
        render();
    }
    static double dist(double lat1,double lon1,double lat2,double lon2){
        double R=6371000, dLat=Math.toRadians(lat2-lat1), dLon=Math.toRadians(lon2-lon1);
        double a=Math.sin(dLat/2)*Math.sin(dLat/2)+Math.cos(Math.toRadians(lat1))*Math.cos(Math.toRadians(lat2))*Math.sin(dLon/2)*Math.sin(dLon/2);
        return 2*R*Math.asin(Math.sqrt(a));
    }

    // ---------- расписание ----------
    static int mins(String hhmm){ String[] p=hhmm.split(":"); return Integer.parseInt(p[0])*60+Integer.parseInt(p[1]); }
    static String typeShort(String typ){
        if (typ.contains("Экспресс")) return "Экспресс";
        if (typ.contains("Комфорт")) return "Ласточка «Комфорт»";
        return "Обычная";
    }
    static String typeExplain(String typ){
        if (typ.contains("Экспресс")) return "Ласточка «Экспресс» — быстрый поезд с небольшим числом остановок";
        if (typ.contains("Комфорт")) return "Ласточка «Комфорт» — поезд с местами для сидения, кондиционером";
        return "Обычная электричка — пассажирский поезд со всеми остановками";
    }
    static class Train { String num,dep,arr,typ,route,stops; int dur,inMin; String depLabel; }
    List<Train> upcoming(){
        Calendar now=Calendar.getInstance();
        int nowMin=now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE);
        List<Train> out=new ArrayList<>();
        String[][] d=data();
        for (String[] r: d){
            int dm=mins(r[1]);
            int diff=dm-nowMin;
            int shownDiff=diff;
            String label="";
            if (diff < -5) continue; // ушедшие не показываем (даём 5 мин запаса?)
            if (diff < 0) { shownDiff=0; label="уже отправляется"; }
            Train t=new Train(); t.num=r[0]; t.dep=r[1]; t.arr=r[2]; t.dur=Integer.parseInt(r[3]); t.typ=r[4]; t.route=r[5]; t.stops=r[6]; t.inMin=shownDiff; t.depLabel=label;
            out.add(t);
        }
        Collections.sort(out,(a,b2)->Integer.compare(mins(a.dep),mins(b2.dep)));
        mySort(out, nowMin);
        return out;
    }
    void mySort(List<Train> list,int nowMin){
        // сортировка по времени до отправления с переходом через полночь
        Collections.sort(list,(a,b2)->{
            int da=(mins(a.dep)-nowMin+1440)%1440, db=(mins(b2.dep)-nowMin+1440)%1440;
            return Integer.compare(da,db);
        });
    }
    String inText(int m){
        if (m<=0) return "отправляется сейчас";
        if (m==1) return "через 1 минуту";
        if (m<5) return "через "+m+" минуты";
        if (m<21) return "через "+m+" минут";
        int last=m%10, last100=m%100;
        if (last==1 && last100!=11) return "через "+m+" минуту";
        if (last>=2 && last<=4 && (last100<12||last100>14)) return "через "+m+" минуты";
        return "через "+m+" минут";
    }
    String stopsText(Train t){
        if (t.stops==null||t.stops.isEmpty()) return "";
        String s=t.stops.replace("<br>"," ").trim();
        if (s.equals("везде")) return "остановки: все";
        if (s.equals("без остановок")) return "без остановок до "+toName();
        return "остановки: "+s;
    }

    void render(){
        Calendar now=Calendar.getInstance();
        clockText.setText(String.format(Locale.getDefault(),"Сейчас %02d:%02d · %s → %s", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), fromName(), toName()));
        List<Train> up=upcoming();
        // ближайшая
        if (up.isEmpty()){
            heroMain.setText("Нет поездов");
            heroSub.setText("сегодня больше рейсов нет");
        } else {
            Train n=up.get(0);
            heroMain.setText(String.format(Locale.getDefault(),"%s · %s", n.dep, inText(n.inMin)));
            heroSub.setText(String.format(Locale.getDefault(),"№ %s  %s · прибытие %s · %d мин в пути", n.num, n.typ, n.arr, n.dur));
        }
        // список на ближайший час + следующий после часа (для контекста)
        listBox.removeAllViews();
        if (up.isEmpty()){
            TextView none=tv("На сегодня рейсов Крюково ⇄ Подсолнечная больше нет.",15,MUTED,false);
            listBox.addView(none);
            return;
        }
        boolean anyInHour=false;
        for (Train t: up){
            boolean inHour = t.inMin<=60;
            if (inHour) anyInHour=true;
            listBox.addView(card(t, inHour));
            listBox.addView(sp(10));
        }
        if (!anyInHour){
            TextView note=tv("В ближайший час поездов нет — ближайший показан первым выше.",14,AMBER,true);
            listBox.addView(note);
        }
    }

    View card(Train t, boolean inHour){
        LinearLayout c=new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16),dp(12),dp(16),dp(12));
        c.setBackground(shapeStroke(inHour?SURFACE2:SURFACE,16, inHour?GREEN:Color.rgb(51,65,85)));
        c.setClickable(true);
        c.setOnClickListener(v->speakTrain(t));

        LinearLayout top=new LinearLayout(this); top.setOrientation(LinearLayout.HORIZONTAL); top.setGravity(Gravity.CENTER_VERTICAL);
        TextView time=tv(t.dep,22,WHITE,true);
        top.addView(time);
        TextView badge=tv("  "+typeShort(t.typ)+"  ",13, Color.BLACK, true);
        int badgeBg = t.typ.contains("Экспресс") ? AMBER : (t.typ.contains("Комфорт") ? BLUE : Color.rgb(226,232,240));
        // фон плашки через padding+shape на отдельном TextView
        badge.setBackground(shape(badgeBg,10));
        badge.setPadding(dp(8),dp(3),dp(8),dp(3));
        LinearLayout.LayoutParams bl=new LinearLayout.LayoutParams(-2,-2); bl.leftMargin=dp(10);
        top.addView(badge, bl);
        TextView when=tv(" · "+inText(t.inMin),14, inHour?GREEN:MUTED,true);
        top.addView(when);
        c.addView(top);

        TextView line1=tv(String.format(Locale.getDefault(),"№ %s · %s → %s · прибытие %s (%d мин)", t.num, fromName(), toName(), t.arr, t.dur),14,MUTED,false);
        c.addView(line1);
        TextView line2=tv(t.typ+" · "+t.route,14,WHITE,false);
        c.addView(line2);
        if (!stopsText(t).isEmpty()){
            TextView line3=tv(stopsText(t),13,MUTED,false);
            c.addView(line3);
        }
        if (inHour){
            TextView hh=tv("в ближайший час",12,GREEN,true);
            c.addView(hh);
        }
        return c;
    }

    // ---------- озвучка ----------
    String phrase(Train t){
        return String.format(Locale.getDefault(),
            "Ближайшая электричка от %s до %s — номер %s, отправление в %s, %s. Тип поезда: %s. Прибытие в %s, время в пути %d минут. %s.",
            fromName(), toName(), t.num, t.dep, inText(t.inMin), typeExplain(t.typ), t.arr, t.dur, stopsText(t));
    }
    void speakTrain(Train t){
        if (!ttsReady){ Toast.makeText(this,"Голос пока не готов, подождите секунду",Toast.LENGTH_SHORT).show(); return; }
        tts.speak(phrase(t), TextToSpeech.QUEUE_FLUSH, null, "train"+t.num+t.dep);
    }
    void speakNext(boolean force){
        List<Train> up=upcoming();
        if (up.isEmpty()){ Toast.makeText(this,"Нет ближайших поездов",Toast.LENGTH_SHORT).show(); return; }
        Train n=up.get(0);
        String p=phrase(n);
        if (!force && p.equals(lastSpoken)) return;
        lastSpoken=p;
        speakTrain(n);
    }

    @Override protected void onDestroy(){
        handler.removeCallbacks(tick);
        if (tts!=null){ tts.stop(); tts.shutdown(); }
        super.onDestroy();
    }
}
