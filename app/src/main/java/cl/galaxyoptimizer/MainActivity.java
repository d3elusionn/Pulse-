package cl.galaxyoptimizer;

import android.app.Activity;
import android.app.ActivityManager;
import android.app.AppOpsManager;
import android.app.usage.StorageStatsManager;
import android.app.usage.StorageStats;
import android.os.Handler;
import android.os.Looper;
import android.os.Process;
import android.os.storage.StorageManager;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.graphics.Color;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraMetadata;
import android.hardware.camera2.params.StreamConfigurationMap;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.provider.DocumentsContract;
import android.provider.Settings;
import android.view.View;
import android.widget.*;
import java.io.File;
import java.util.*;

public final class MainActivity extends Activity {
    private int BG, PANEL, INK, MUTED, ACCENT, BUTTON;
    private String profile="equilibrio", theme="oscuro";
    private void palette(){
        boolean light="claro".equals(theme);
        BG=light?0xfff4f6fa:0xff111820; PANEL=light?0xffffffff:0xff1d2733;
        INK=light?0xff152238:0xffedf4ff; MUTED=light?0xff526070:0xffabb8c8;
        ACCENT=OptimizerWidget.accent(this,light); BUTTON=blendColor(PANEL,ACCENT,light?14:16);
        getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);
        int flags=light?View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR:0;
        if(light&&Build.VERSION.SDK_INT>=26)flags|=View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }
    private void save(){getPreferences(MODE_PRIVATE).edit().putString("profile",profile).putString("theme",theme).apply();}
    private ActivityManager.MemoryInfo memory(){ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();am.getMemoryInfo(m);return m;}
    private String model(){
        String m=Build.MODEL.toUpperCase(Locale.ROOT);
        if(m.contains("J260")||m.contains("J2 CORE"))return "Galaxy J2 Core";
        if(m.contains("G532")||m.contains("J2 PRIME"))return "Galaxy J2 Prime";
        if(m.contains("A022")||m.endsWith("A02"))return "Galaxy A02";
        if(m.contains("A115")||m.endsWith("A11"))return "Galaxy A11";
        return Build.MANUFACTURER+" "+Build.MODEL;
    }
    private String advice(ActivityManager.MemoryInfo m,long free,long total){
        if(free<Math.max(500*MB,total/10))return tr("Prioridad: liberar almacenamiento sin borrar datos importantes.","Priority: free storage without deleting important data.");
        if(m.lowMemory||m.totalMem<1600*MB)return tr("Prioridad: reducir aplicaciones pesadas y preferir versiones ligeras.","Priority: reduce heavy apps and prefer lightweight alternatives.");
        if("autonomia".equals(profile))return tr("Prioridad: brillo moderado y ahorro de batería cuando sea necesario.","Priority: moderate brightness and battery saver when needed.");
        if("rendimiento".equals(profile))return tr("Prioridad: animaciones más cortas y espacio de almacenamiento libre.","Priority: shorter animations and free storage.");
        return tr("Prioridad: mantener espacio libre y revisar aplicaciones que no uses.","Priority: keep free space and review unused apps.");
    }

    private SortedSet<Float> displayRates(android.view.Display display,boolean sameResolution){
        SortedSet<Float> rates=new TreeSet<>();
        android.view.Display.Mode active=display.getMode();
        for(android.view.Display.Mode mode:display.getSupportedModes()){
            if(sameResolution&&(mode.getPhysicalWidth()!=active.getPhysicalWidth()||mode.getPhysicalHeight()!=active.getPhysicalHeight()))continue;
            float rate=mode.getRefreshRate();
            if(rate>0&&!Float.isInfinite(rate))rates.add(Math.round(rate*100f)/100f);
        }
        return rates;
    }
    private String formatRefresh(float rate){
        if(rate<=0||Float.isNaN(rate)||Float.isInfinite(rate))return tr("No disponible","Unavailable");
        java.text.NumberFormat format=java.text.NumberFormat.getNumberInstance(Locale.getDefault());
        format.setMaximumFractionDigits(2);format.setMinimumFractionDigits(0);
        return format.format(rate)+" Hz";
    }
    private String formatRefreshRates(SortedSet<Float> rates){
        if(rates.isEmpty())return tr("No disponible","Unavailable");
        StringBuilder out=new StringBuilder();
        for(float rate:rates){if(out.length()>0)out.append(" · ");out.append(formatRefresh(rate));}
        return out.toString();
    }

    private String profileName(){return "custom".equals(profile)?tr("Personalizado","Custom"):"gaming".equals(profile)?tr("Juegos","Gaming"):"autonomia".equals(profile)?tr("Autonomía","Battery life"):"rendimiento".equals(profile)?tr("Rendimiento","Performance"):tr("Equilibrio","Balanced");}




    private String profileTitle(String id,String label){
        return id.equals(profile)?label+tr(" · Seleccionado"," · Selected"):label;
    }
    private void profileStatus(boolean shortcut){
        LinearLayout p=card();
        text(p,tr("Perfil actual","Current profile"),13,MUTED,true);
        text(p,profileName(),25,ACCENT,true);
        android.content.SharedPreferences prefs=getPreferences(MODE_PRIVATE);
        long applied=prefs.getLong("profile_last_run",0);
        if(applied>0)text(p,tr("Último intento de aplicación: ","Last application attempt: ")+android.text.format.DateFormat.getDateFormat(this).format(new Date(applied))+" · "+android.text.format.DateFormat.getTimeFormat(this).format(new Date(applied)),12,MUTED,false);
        else text(p,tr("Selección guardada · sin registro de aplicación","Saved selection · no application record"),12,MUTED,false);
        space(p,10);
        text(p,tr("Ajustes actuales del sistema","Current system settings"),14,INK,true);
        try{
            int mode=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS_MODE,-1);
            int brightness=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,-1);
            int timeout=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_OFF_TIMEOUT,-1);
            String brightnessLabel=mode==Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC?tr("Automático","Automatic"):brightness>=0?Math.round(Math.min(255,brightness)*100f/255)+"%":tr("No disponible","Unavailable");
            text(p,tr("Brillo: ","Brightness: ")+brightnessLabel,13,MUTED,false);
            text(p,tr("Apagado de pantalla: ","Screen timeout: ")+(timeout>=0?(timeout/1000)+" s":tr("No disponible","Unavailable")),13,MUTED,false);
        }catch(Exception e){text(p,tr("Lecturas de pantalla no disponibles","Display readings unavailable"),13,MUTED,false);}
        try{text(p,tr("Sincronización: ","Auto-sync: ")+(android.content.ContentResolver.getMasterSyncAutomatically()?tr("Activada","On"):tr("Desactivada","Off")),13,MUTED,false);}catch(Exception ignored){}
        android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);
        if(pm!=null)text(p,tr("Ahorro de batería de Android: ","Android battery saver: ")+(pm.isPowerSaveMode()?tr("Activado","On"):tr("Desactivado","Off")),13,MUTED,false);
        space(p,8);
        text(p,tr("El perfil indica tu última selección. Los ajustes reales pueden cambiar fuera de Pulse; no implica un aumento de rendimiento.","The profile shows your last selection. Actual settings may change outside Pulse; it does not imply a performance boost."),12,MUTED,false);
        if(shortcut)button(p,tr("Cambiar perfil","Change profile"),()->profiles());
        else if("profiles".equals(screen))button(p,tr("Actualizar estado","Refresh status"),()->profiles());
    }

    private String pendingProfile;
    private boolean pendingSync;
    private void storeProfile(){getPreferences(MODE_PRIVATE).edit().putString("profile",profile).putLong("profile_last_run",System.currentTimeMillis()).apply();}
    private void profiles(){
        base("profiles",tr("Perfiles","Profiles"),tr("Selecciona un perfil y comprueba qué cambios aplica.","Choose a profile and see what actually changes."));
        profileStatus(false);
        final CheckBox display=new CheckBox(this);display.setText(tr("Aplicar ajustes de pantalla (requiere permiso)","Apply display settings (permission required)"));display.setChecked(true);display.setTextColor(INK);display.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));body.addView(display);
        final CheckBox sync=new CheckBox(this);sync.setText(tr("Autonomía: pausar sincronización automática (puede retrasar correo y contactos)","Battery life: pause auto-sync (may delay email and contacts)"));sync.setTextColor(INK);sync.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));body.addView(sync);space(body,10);
        LinearLayout p=card();text(p,profileTitle("rendimiento",tr("Rendimiento","Performance")),20,"rendimiento".equals(profile)?ACCENT:INK,true);
        text(p,tr("Solicita liberar RAM, limpia caché propia y, si autorizas, ajusta el tiempo de pantalla a 60 s. Restaura la sincronización pausada por Autonomía.","Requests RAM cleanup, clears own cache and, if authorized, sets a 60 s screen timeout. Restores sync paused by Battery life."),14,MUTED,false);
        primary(p,tr("Aplicar rendimiento","Apply performance"),()->beginProfile("rendimiento",display.isChecked(),false));
        actionTile(p,"display",tr("Animaciones","Animations"),tr("Ajustes manuales de Android","Manual Android settings"),()->open(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,Settings.ACTION_SETTINGS));
        p=card();text(p,profileTitle("equilibrio",tr("Equilibrio","Balanced")),20,"equilibrio".equals(profile)?ACCENT:INK,true);
        text(p,tr("Restaura los ajustes de pantalla y sincronización que modificó el optimizador.","Restores display and sync settings changed by the optimizer."),14,MUTED,false);
        primary(p,tr("Aplicar equilibrio","Apply balanced"),()->beginProfile("equilibrio",true,false));
        p=card();text(p,profileTitle("autonomia",tr("Autonomía","Battery life")),20,"autonomia".equals(profile)?ACCENT:INK,true);
        text(p,tr("Brillo máximo 35%, pantalla hasta 30 s y sincronización opcional. No cambia CPU ni activa el ahorro de Android sin intervención.","Brightness at most 35%, screen timeout at most 30 s and optional sync pause. Does not change CPU clocks or enable Android battery saver automatically."),14,MUTED,false);
        primary(p,tr("Aplicar autonomía","Apply battery life"),()->beginProfile("autonomia",display.isChecked(),sync.isChecked()));
        actionTile(p,"battery",tr("Ahorro de batería","Battery saver"),tr("Ajustes del sistema","System settings"),()->open(Settings.ACTION_BATTERY_SAVER_SETTINGS,Settings.ACTION_SETTINGS));
        p=card();text(p,profileTitle("gaming",tr("Juegos","Gaming")),20,"gaming".equals(profile)?ACCENT:INK,true);
        text(p,tr("Tiempo de pantalla de 5 min y restauración de la sincronización pausada. Solicita limpieza de RAM solo en versiones compatibles. No aumenta FPS ni frecuencia de CPU.","Five-minute screen timeout and restoration of paused sync. Requests RAM cleanup only on supported Android versions. Does not increase FPS or CPU clocks."),14,MUTED,false);
        primary(p,tr("Aplicar juegos","Apply gaming"),()->beginProfile("gaming",display.isChecked(),false));
        actionTile(p,"preferences",profileTitle("custom",tr("Personalizar perfil","Custom profile")),tr("Brillo, tiempo de pantalla y sincronización","Brightness, timeout and sync"),()->customProfile());
        actionTile(p,"system",tr("Centro de restauración","Restore center"),tr("Ajustes originales guardados","Saved original settings"),()->restoreCenter());
        if(AdvancedClient.supported())actionTile(p,"preferences",tr("Modo avanzado","Advanced mode"),advancedState(),()->advancedScreen());
        text(body,tr("Modo normal · Acciones permitidas por Android","Standard mode · Android-permitted actions"),13,MUTED,true);
        showTips("profiles");showFact("profiles");
    }
    private void beginProfile(String id,boolean display,boolean sync){
        boolean need=display&&(!"equilibrio".equals(id)||getPreferences(MODE_PRIVATE).contains("original_brightness"));
        if(need&&!Settings.System.canWrite(this)){
            new AlertDialog.Builder(this).setTitle(tr("Permiso de ajustes","Settings permission")).setMessage(tr("Autoriza modificar ajustes de Android. Al volver, se aplicará el perfil seleccionado. Si no autorizas, se ejecutarán solo las acciones permitidas.","Allow modifying Android settings. The selected profile will run on return. If denied, only permitted actions will run.")).setNegativeButton(tr("Sin permiso","Without permission"),(d,w)->executeProfile(id,false,sync)).setPositiveButton(tr("Autorizar","Allow"),(d,w)->{
                pendingProfile=id;pendingSync=sync;try{startActivityForResult(new Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS,Uri.parse("package:"+getPackageName())),303);}catch(Exception e){pendingProfile=null;executeProfile(id,false,sync);}
            }).show();return;
        }
        executeProfile(id,display,sync);
    }
    private String displayActions(String id,boolean requested){
        android.content.SharedPreferences prefs=getPreferences(MODE_PRIVATE);boolean restore="equilibrio".equals(id);
        if(restore&&!prefs.contains("original_brightness"))return tr("Pantalla: sin ajustes previos que restaurar","Display: nothing to restore");
        if(!requested||!Settings.System.canWrite(this))return tr("Pantalla: sin cambios (sin autorización o desactivado)","Display: unchanged (not authorized or disabled)");
        try{
            int old=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,128),mode=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS_MODE,0),timeout=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_OFF_TIMEOUT,30000);
            if(!restore&&!prefs.contains("original_brightness"))prefs.edit().putInt("original_brightness",old).putInt("original_brightness_mode",mode).putInt("original_timeout",timeout).apply();
            int target=restore?prefs.getInt("original_brightness",old):"custom".equals(id)?Math.round(prefs.getInt("custom_brightness",50)*255/100f):"autonomia".equals(id)?Math.min(old,89):prefs.getInt("original_brightness",old);
            int targetMode=restore||"rendimiento".equals(id)||"gaming".equals(id)?prefs.getInt("original_brightness_mode",mode):0;
            int targetTimeout=restore?prefs.getInt("original_timeout",timeout):"custom".equals(id)?prefs.getInt("custom_timeout",60)*1000:"gaming".equals(id)?300000:"autonomia".equals(id)?Math.min(timeout,30000):60000;
            Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS_MODE,0);
            Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,target);
            Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS_MODE,targetMode);
            Settings.System.putInt(getContentResolver(),Settings.System.SCREEN_OFF_TIMEOUT,targetTimeout);
            int actual=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS,-1),actualMode=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_BRIGHTNESS_MODE,-1),actualTimeout=Settings.System.getInt(getContentResolver(),Settings.System.SCREEN_OFF_TIMEOUT,-1);
            boolean ok=actualTimeout==targetTimeout&&actualMode==targetMode&&(targetMode==1||actual==target);
            if(restore&&ok)prefs.edit().remove("original_brightness").remove("original_brightness_mode").remove("original_timeout").apply();
            return (ok?tr("Pantalla: verificado","Display: verified"):tr("Pantalla: cambio parcial o rechazado","Display: partial or rejected"))+"\n"+tr("Brillo: ","Brightness: ")+(actualMode==1?tr("automático","automatic"):Math.round(actual*100f/255)+"%")+" · "+tr("Tiempo: ","Timeout: ")+(actualTimeout/1000)+" s";
        }catch(Exception e){return tr("Pantalla: Android rechazó los cambios","Display: Android rejected changes");}
    }
    private String syncActions(String id,boolean requested){
        android.content.SharedPreferences prefs=getPreferences(MODE_PRIVATE);
        try{
            if(("autonomia".equals(id)||"custom".equals(id))&&requested){
                if(!prefs.contains("original_sync"))prefs.edit().putBoolean("original_sync",android.content.ContentResolver.getMasterSyncAutomatically()).apply();
                android.content.ContentResolver.setMasterSyncAutomatically(false);
                return android.content.ContentResolver.getMasterSyncAutomatically()?tr("Sincronización: no se pudo pausar","Sync: could not pause"):tr("Sincronización automática: pausada","Auto-sync: paused");
            }
            if(prefs.contains("original_sync")&&(!"autonomia".equals(id)||!requested)){
                boolean old=prefs.getBoolean("original_sync",true);android.content.ContentResolver.setMasterSyncAutomatically(old);
                if(android.content.ContentResolver.getMasterSyncAutomatically()==old){prefs.edit().remove("original_sync").apply();return tr("Sincronización: restaurada","Sync: restored");}
                return tr("Sincronización: no se pudo restaurar","Sync: could not restore");
            }
        }catch(Exception e){return tr("Sincronización: acceso no disponible","Sync: access unavailable");}
        return tr("Sincronización: sin cambios","Sync: unchanged");
    }
    private void executeProfile(String id,boolean display,boolean sync){
        String displayResult=displayActions(id,display),syncResult=syncActions(id,sync);
        profile=id;storeProfile();
        base("profileResult",profileName(),tr("Resultado de las acciones","Action results"));
        profileStatus(true);
        LinearLayout settings=card();text(settings,displayResult,15,INK,true);space(settings,8);text(settings,syncResult,14,MUTED,false);
        if(!"rendimiento".equals(id)&&!"gaming".equals(id)){button(body,tr("Volver a perfiles","Back to profiles"),()->goBack());return;}
        final long before=availableRam();final int gen=generation;final TextView waiting=text(body,tr("Ejecutando limpieza…","Running cleanup…"),15,ACCENT,true);
        new Thread(()->{int requests=0;long removed=0;try{requests=OptimizerWidget.requestCleanup(this);}catch(Exception ignored){}
            File[] entries=getCacheDir().listFiles();if(entries!=null)for(File entry:entries){try{removed+=clearOwnCacheFile(entry,getCacheDir());}catch(Exception ignored){}}
            try{Thread.sleep(1000);}catch(InterruptedException e){Thread.currentThread().interrupt();}
            final long deleted=removed,after=availableRam();final int sent=requests;
            runOnUiThread(()->{if(gen!=generation||isFinishing())return;waiting.setVisibility(View.GONE);LinearLayout p=card();text(p,tr("RAM disponible: ","Available RAM: ")+bytes(before)+" → "+bytes(after),17,INK,true);text(p,tr("Variación: ","Change: ")+delta(before,after),21,ACCENT,true);text(p,tr("Solicitudes: ","Requests: ")+sent,14,INK,false);text(p,tr("Caché propia eliminada: ","Own cache deleted: ")+bytes(deleted),14,INK,false);text(p,Build.VERSION.SDK_INT>=34?tr("Android restringe el cierre de otras apps.","Android restricts closing other apps."):tr("Android decide qué procesos cierra. No se garantiza mejorar la velocidad.","Android decides which processes close. No speed gain is guaranteed."),13,MUTED,false);button(body,tr("Volver a perfiles","Back to profiles"),()->goBack());OptimizerWidget.refresh(this);});
        }).start();
    }
    private long clearOwnCacheFile(File entry,File root)throws java.io.IOException{
        if(!entry.getCanonicalPath().startsWith(root.getCanonicalPath()+File.separator))return 0;
        if(entry.isDirectory()){long n=0;File[] children=entry.listFiles();if(children!=null)for(File child:children)n+=clearOwnCacheFile(child,root);entry.delete();return n;}
        long n=entry.length();return entry.delete()?n:0;
    }
    private void preferences(){
        base("preferences",tr("Ajustes","Settings"),tr("Personaliza tu experiencia","Customize your experience"));
        LinearLayout p=card();text(p,tr("Apariencia","Appearance"),18,INK,true);
        actionTile(p,"display",tr("Tema oscuro","Dark theme")+("oscuro".equals(theme)?tr(" · Activo"," · Active"):""),tr("Interfaz oscura","Dark interface"),()->{theme="oscuro";save();palette();preferences();});
        actionTile(p,"display",tr("Tema claro","Light theme")+("claro".equals(theme)?tr(" · Activo"," · Active"):""),tr("Interfaz clara","Light interface"),()->{theme="claro";save();palette();preferences();});
        actionTile(p,"preferences",tr("Color de acento","Accent color"),tr("Personaliza los elementos destacados","Customize highlights"),()->colorSettings());
        actionTile(p,"preferences",tr("Modo ligero","Lite mode"),liteMode()?tr("Activado","On"):tr("Desactivado","Off"),()->liteSettings());
        actionTile(p,"system",tr("Idioma","Language"),tr("Español, English o sistema","Spanish, English or system"),()->languageSettings());
        p=card();text(p,tr("Herramientas","Tools"),18,INK,true);
        actionTile(p,"specs",tr("Widget de inicio","Home screen widget"),tr("Configura el acceso directo","Configure the shortcut"),()->widgetSettings());
        actionTile(p,"maintenance",tr("Perfiles de optimización","Optimization profiles"),profileName(),()->profiles());
        if(AdvancedClient.supported())actionTile(p,"preferences",tr("Modo avanzado","Advanced mode"),advancedState(),()->advancedScreen());
        actionTile(p,"system",tr("Guía de optimización","Optimization guide"),tr("Recomendaciones y ajustes","Recommendations and settings"),()->guide());
        actionTile(p,"system",tr("Acerca de Pulse","About Pulse"),tr("Privacidad y versión","Privacy and version"),()->aboutPulse());
        text(body,"Pulse "+editionName()+" · v1.0 RC 9",13,MUTED,true);
        text(body,tr("Desarrollada con ChatGPT (GPT-6.2).","Developed with ChatGPT (GPT-6.2)."),12,MUTED,false);showFact("preferences");
    }
    private LinearLayout body;
    private String screen="home";
    private volatile int generation=0;
    private Uri selectedTree;
    private boolean cleanupScan=false;
    private final HashSet<String> selectedDocs=new HashSet<>();
    private static final int PICK_FOLDER=100;
    private static final long MB=1024L*1024;
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle b){super.onCreate(b);language=getPreferences(MODE_PRIVATE).getString("language","system");profile=getPreferences(MODE_PRIVATE).getString("profile","equilibrio");theme=getPreferences(MODE_PRIVATE).getString("theme","oscuro");palette();if(!routeWidget(getIntent()))home();}
    @Override protected void onResume(){super.onResume();activeActivity=true;if("home".equals(screen))home();else if("monitor".equals(screen))liveMonitor();else if("charging".equals(screen))chargingMonitor();OptimizerWidget.refresh(this);}
    @Override protected void onPause(){activeActivity=false;stopMonitor();stopTone();super.onPause();}
    @Override protected void onDestroy(){stopMonitor();stopTone();generation++;super.onDestroy();}
    @Override public void onBackPressed(){goBack();}
    private GradientDrawable bg(int color,int radius){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;}


    private final ArrayDeque<Runnable> backStack=new ArrayDeque<>();
    private boolean returning=false;
    private String lastDetail="cpu";
    private Uri lastScan;
    private boolean lastScanMode;
    private Runnable currentRoute(){
        switch(screen){
            case "home":return ()->home();
            case "monitor":return ()->liveMonitor();
            case "smart":return ()->smartOptimize();
            case "protected":return ()->protectedAppsScreen();
            case "restore":return ()->restoreCenter();
            case "advanced":return ()->advancedScreen();
            case "debloat":return ()->debloatScreen();
            case "resolution":return ()->resolutionScreen();
            case "optReport":return ()->optimizationReport();
            case "perf_background":return ()->performanceApps("background");
            case "perf_art":return ()->performanceApps("art");
            case "perf_fps":return ()->performanceApps("fps");
            case "perf_launch":return ()->performanceApps("launch");
            case "animations":return ()->animationScreen();
            case "advancedApps":return ()->advancedApps(false);
            case "advancedGames":return ()->advancedApps(true);
            case "advancedRestore":return ()->advancedRestoreScreen();
            case "benchmark":return ()->cpuBenchmarkScreen();
            case "charging":return ()->chargingMonitor();
            case "lite":return ()->liteSettings();
            case "diagnostics":return ()->diagnostics();
            case "screenTest":return ()->screenTest();
            case "touchTest":return ()->touchTest();
            case "sensors":return ()->sensors();
            case "customProfile":return ()->customProfile();
            case "about":return ()->aboutPulse();
            case "maintenance":return ()->maintenance();
            case "clean":return ()->clean();
            case "ram":return ()->ram();
            case "apps":return ()->apps();
            case "appCache":return ()->cacheReport();
            case "preferences":return ()->preferences();
            case "colors":return ()->colorSettings();
            case "language":return ()->languageSettings();
            case "widget":return ()->widgetSettings();
            case "profiles":return ()->profiles();
            case "guide":return ()->guide();
            case "specs":return ()->specs();
            case "spec_detail":{final String key=lastDetail;return ()->specDetail(key);}
            case "files":{final Uri uri=lastScan;final boolean mode=lastScanMode;return ()->{cleanupScan=mode;if(uri!=null)scan(uri);else clean();};}
            default:return null;
        }
    }
    private void goBack(){
        if(backStack.isEmpty()){if("home".equals(screen)){super.onBackPressed();return;}returning=true;try{home();}finally{returning=false;}return;}
        Runnable route=backStack.removeLast();returning=true;try{route.run();}finally{returning=false;}
    }
    private void tabGo(Runnable action){backStack.clear();returning=true;try{action.run();}finally{returning=false;}}

    private boolean mainPage(String page){return "home".equals(page)||"maintenance".equals(page)||"specs".equals(page)||"preferences".equals(page);}
    private GradientDrawable surface(int color,int radius){
        GradientDrawable d=bg(color,radius);d.setStroke(dp(1),blendColor(color,INK,8));return d;
    }
    private android.graphics.drawable.Drawable touchSurface(int color,int radius){
        return new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(blendColor(color,INK,22)),surface(color,radius),null);
    }

    private final Random educationRandom=new Random();
    private final Map<String,String> lastFact=new HashMap<>();
    private String[] usefulTips(String key){
        switch(key){
            case "maintenance":return new String[]{tr("Elimina solo archivos que reconozcas y que ya no necesites.","Delete only files you recognize and no longer need."),tr("Revisa el almacenamiento antes de instalar aplicaciones grandes.","Check available storage before installing large apps."),tr("No necesitas liberar RAM constantemente si el teléfono funciona bien.","You do not need to constantly free RAM when your phone works well.")};
            case "ram":return new String[]{tr("Cierra únicamente aplicaciones que no estés utilizando.","Close only apps you are not using."),tr("Evita seleccionar mensajería, navegación, música y descargas activas.","Avoid selecting messaging, navigation, music and active downloads."),tr("Compara la memoria disponible antes y después; un aumento temporal no garantiza mayor velocidad.","Compare available memory before and after; a temporary increase does not guarantee higher speed.")};
            case "clean":return new String[]{tr("Revisa la carpeta Descargas: puede contener instaladores y archivos duplicados.","Review Downloads: it may contain old installers and duplicate files."),tr("Haz una copia de seguridad antes de borrar archivos importantes.","Back up important files before deleting them."),tr("Borrar caché y borrar datos no son lo mismo. Borrar datos puede eliminar sesiones y preferencias.","Clearing cache and clearing data are different. Clearing data can remove sessions and preferences.")};
            case "battery":return new String[]{tr("Evita el calor excesivo y cargar el teléfono bajo el sol directo.","Avoid excessive heat and charging in direct sunlight."),tr("No necesitas descargar al 0 % para medir la salud de la batería.","You do not need to discharge to 0% to measure battery health."),tr("Si la batería se hincha, deja de usar y cargar el equipo y busca servicio técnico.","If the battery swells, stop using and charging the device and seek service."),tr("Un porcentaje de salud estimado no sustituye un diagnóstico técnico.","An estimated health percentage does not replace a professional diagnosis.")};
            case "profiles":return new String[]{tr("Utiliza Equilibrio para restaurar los ajustes que modificaste con otros perfiles.","Use Balanced to restore settings changed by other profiles."),tr("Activa la pausa de sincronización solo si puedes prescindir de actualizaciones automáticas temporalmente.","Pause sync only if you can temporarily do without automatic updates."),tr("Reducir el brillo y el tiempo de pantalla puede ahorrar energía; no acelera el procesador.","Reducing brightness and screen timeout can save energy; it does not speed up the processor.")};
            case "widget":return new String[]{tr("Configura una lista de apps si quieres limitar la limpieza del widget.","Configure an app list if you want to limit widget cleanup."),tr("Si cambias el tamaño, mantén pulsado el widget; el launcher decide las dimensiones disponibles.","Long-press the widget to resize it; the launcher determines available dimensions."),tr("Las lecturas son instantáneas. Usa el botón de actualizar cuando necesites datos recientes.","Readings are snapshots. Use refresh when you need current data.")};
            default:return new String[0];
        }
    }
    private String[] funFacts(String key){
        switch(key){
            case "home":return new String[]{tr("Android puede reutilizar RAM en caché cuando otra aplicación necesita memoria.","Android can reclaim cached RAM when another app needs memory."),tr("El almacenamiento interno conserva archivos incluso cuando apagas el teléfono.","Internal storage retains files even after the phone is turned off."),tr("Los mAh miden carga eléctrica, no el porcentaje de batería restante.","mAh measures electrical charge, not remaining battery percentage."),tr("El nombre comercial de un teléfono puede variar del código que Android reporta.","A phone's marketing name can differ from the code Android reports.")};
            case "cpu":return new String[]{tr("SoC significa System on a Chip: integra varios componentes, como CPU y GPU, en un chip.","SoC means System on a Chip: it integrates several components, such as the CPU and GPU, into one chip."),tr("La frecuencia de un procesador suele variar según la carga de trabajo y los límites térmicos.","Processor frequency often varies with workload and thermal limits."),tr("Un GHz equivale a mil millones de ciclos por segundo.","One GHz equals one billion cycles per second."),tr("Un procesador de 64 bits puede ejecutar un sistema Android de 32 bits si el fabricante lo configura así.","A 64-bit processor can run a 32-bit Android system if the manufacturer configures it that way."),tr("La GPU también ayuda a dibujar la interfaz, no solo los videojuegos.","The GPU also helps render the interface, not just games."),tr("Más núcleos no siempre significan más rendimiento: también importan la arquitectura y el trabajo que se realiza.","More cores do not always mean higher performance: architecture and workload matter."),tr("El estrangulamiento térmico reduce la velocidad para controlar la temperatura.","Thermal throttling reduces speed to control temperature.")};
            case "ram":return new String[]{tr("La RAM es volátil: pierde su contenido cuando deja de recibir energía.","RAM is volatile: it loses its contents without power."),tr("Android mantiene procesos en caché para que algunas apps se abran más rápido.","Android caches processes so some apps can reopen faster."),tr("zRAM utiliza memoria comprimida para ayudar a gestionar la presión de memoria.","zRAM uses compressed memory to help manage memory pressure."),tr("La RAM utilizable puede ser menor que la anunciada debido a reservas del sistema y del hardware.","Usable RAM can be less than the advertised amount due to system and hardware reservations."),tr("La memoria disponible incluye memoria que Android puede recuperar cuando la necesita.","Available memory includes memory Android can reclaim when needed."),tr("La RAM y el almacenamiento son componentes distintos, aunque ambos se expresen en GB.","RAM and storage are different components, even though both are measured in GB.")};
            case "storage":return new String[]{tr("Un GB decimal equivale a 1.000 millones de bytes; un GiB equivale a 1.073.741.824 bytes.","A decimal GB equals one billion bytes; a GiB equals 1,073,741,824 bytes."),tr("La capacidad de almacenamiento anunciada incluye espacio que puede estar reservado al sistema.","Advertised storage capacity includes space that may be reserved for the system."),tr("El tamaño de un APK no incluye necesariamente los datos y archivos que crea la aplicación al usarla.","An APK's size does not necessarily include the data and files an app creates during use."),tr("Desinstalar una aplicación suele recuperar más espacio que eliminar solo su caché.","Uninstalling an app usually recovers more space than clearing only its cache."),tr("El almacenamiento flash no necesita piezas mecánicas móviles para guardar datos.","Flash storage needs no moving mechanical parts to store data."),tr("La memoria disponible de la partición de datos puede diferir del espacio total anunciado.","Free space in the data partition may differ from advertised total storage.")};
            case "display":return new String[]{tr("60 Hz significa que la pantalla puede actualizar su imagen 60 veces por segundo.","60 Hz means the display can refresh its image 60 times per second."),tr("La resolución y la frecuencia de actualización son características diferentes.","Resolution and refresh rate are different characteristics."),tr("Android utiliza unidades independientes de densidad (dp) para mantener tamaños de interfaz comparables entre pantallas.","Android uses density-independent units (dp) to keep interface sizes comparable across displays."),tr("Una pantalla de mayor resolución no garantiza automáticamente una mejor reproducción de colores.","A higher-resolution display does not automatically guarantee better color reproduction."),tr("En una pantalla OLED cada píxel emite su propia luz; en una LCD suele haber retroiluminación.","On an OLED display each pixel emits its own light; an LCD usually has a backlight."),tr("Los píxeles por pulgada dependen tanto de la resolución como del tamaño físico de la pantalla.","Pixels per inch depend on both resolution and physical screen size.")};
            case "system":return new String[]{tr("Android utiliza el kernel Linux como base de su sistema operativo.","Android uses the Linux kernel as the foundation of its operating system."),tr("El nivel de API identifica la versión de las interfaces de programación de Android.","The API level identifies the version of Android's programming interfaces."),tr("El parche de seguridad y la versión de Android son datos distintos.","The security patch and Android version are separate pieces of information."),tr("Android aísla aplicaciones mediante un entorno de seguridad que limita el acceso a los datos de otras apps.","Android isolates apps using a security sandbox that limits access to other apps' data."),tr("Una actualización de seguridad puede corregir fallos sin cambiar la versión principal de Android.","A security update can fix vulnerabilities without changing the major Android version."),tr("Dos teléfonos con la misma versión de Android pueden tener funciones diferentes debido al fabricante.","Two phones on the same Android version can have different features due to the manufacturer.")};
            case "battery":return new String[]{tr("Un ciclo de batería equivale aproximadamente a consumir una capacidad completa acumulada, no necesariamente en una sola carga.","A battery cycle is roughly one full capacity of accumulated usage, not necessarily in one charging session."),tr("La salud de batería y el nivel de carga actual no son el mismo porcentaje.","Battery health and current charge level are not the same percentage."),tr("La capacidad útil de una batería de litio puede variar con la temperatura y el envejecimiento.","Usable lithium battery capacity can vary with temperature and aging."),tr("El voltaje de una batería cambia durante la carga y descarga.","Battery voltage changes during charging and discharging."),tr("Los Wh expresan energía, mientras que los mAh expresan carga eléctrica.","Wh measures energy, while mAh measures electrical charge."),tr("La carga suele reducir su velocidad al acercarse al nivel máximo.","Charging often slows as the battery approaches full charge.")};
            case "camera":return new String[]{tr("Un megapíxel equivale a un millón de píxeles.","One megapixel equals one million pixels."),tr("Más megapíxeles no garantizan mejores fotos: la óptica, el sensor y el procesamiento también importan.","More megapixels do not guarantee better photos: optics, sensor and processing matter too."),tr("Una apertura f/1.8 es relativamente mayor que f/2.4.","An f/1.8 aperture is relatively wider than f/2.4."),tr("El zoom digital recorta o amplía la imagen; no es igual al zoom óptico.","Digital zoom crops or enlarges an image; it is not the same as optical zoom."),tr("La estabilización óptica puede compensar pequeños movimientos de la cámara.","Optical stabilization can compensate for small camera movements."),tr("La cámara ultra gran angular permite abarcar una escena más amplia.","An ultra-wide camera captures a wider scene.")};
            case "maintenance":return new String[]{tr("Android puede recuperar memoria en caché sin intervención del usuario.","Android can reclaim cached memory without user intervention."),tr("Borrar archivos libera almacenamiento, no necesariamente RAM.","Deleting files frees storage, not necessarily RAM."),tr("La caché puede reconstruirse cuando vuelves a usar una aplicación.","Cache can be rebuilt when you use an app again.")};
            case "clean":return new String[]{tr("Una copia de un instalador APK puede ocupar espacio aunque la aplicación ya esté instalada.","An APK installer copy can take up space even when the app is installed."),tr("Los archivos de una tarjeta SD pueden estar en una partición distinta a la memoria interna.","SD card files may reside on a different partition from internal storage."),tr("Eliminar caché no equivale a eliminar los archivos personales de una aplicación.","Clearing cache is not the same as deleting an app's personal files.")};
            case "profiles":return new String[]{tr("El ahorro de batería de Android puede limitar la actividad en segundo plano.","Android battery saver can limit background activity."),tr("La sincronización automática mantiene actualizados ciertos datos de cuentas y aplicaciones.","Auto-sync keeps certain account and app data up to date."),tr("La pantalla puede ser una parte importante del consumo energético del teléfono.","The display can account for a substantial share of a phone's energy use.")};
            case "widget":return new String[]{tr("Android decide cuándo ejecutar muchas actualizaciones periódicas de los widgets.","Android decides when to execute many periodic widget updates."),tr("Un widget usa una interfaz que el launcher puede mostrar sin abrir la actividad principal.","A widget uses an interface that the launcher can display without opening the main activity."),tr("El tamaño disponible de un widget depende de la cuadrícula del launcher.","Available widget size depends on the launcher's grid.")};
            case "preferences":return new String[]{tr("Los colores de acento cambian la apariencia, no la potencia del dispositivo.","Accent colors change appearance, not device power."),tr("El tema oscuro puede reducir el consumo de una pantalla OLED, dependiendo del contenido.","Dark mode can reduce OLED display power consumption depending on content."),tr("El idioma de una aplicación puede ser independiente del idioma del sistema.","An app's language can be independent of the system language.")};
            case "apps":return new String[]{tr("Un APK contiene recursos y código de una aplicación, pero no necesariamente todos sus datos posteriores.","An APK contains app resources and code, but not necessarily all subsequent app data."),tr("Android verifica las firmas de aplicaciones para comprobar la identidad de sus actualizaciones.","Android verifies app signatures to check the identity of updates."),tr("Las aplicaciones instaladas pueden crear archivos temporales durante el uso.","Installed apps can create temporary files during use.")};
            case "specs":return new String[]{tr("El nombre del modelo, la versión de Android y el hardware describen aspectos diferentes del mismo teléfono.","Model name, Android version and hardware describe different aspects of the same phone."),tr("Algunas características de hardware no están disponibles para aplicaciones de terceros.","Some hardware characteristics are unavailable to third-party apps.")};
            default:return new String[0];
        }
    }
    private LinearLayout educationCard(String heading,String glyph){
        LinearLayout p=card();LinearLayout header=new LinearLayout(this);header.setOrientation(LinearLayout.HORIZONTAL);header.setGravity(android.view.Gravity.CENTER_VERTICAL);p.addView(header,new LinearLayout.LayoutParams(-1,-2));
        header.addView(new Glyph(glyph,ACCENT),new LinearLayout.LayoutParams(dp(22),dp(22)));
        TextView title=text(header,heading,15,ACCENT,true);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);lp.leftMargin=dp(8);title.setLayoutParams(lp);space(p,8);return p;
    }
    private void showTips(String key){
        String[] entries=usefulTips(key);if(entries.length==0)return;
        LinearLayout p=educationCard(tr("Consejos útiles","Useful tips"),"preferences");
        for(int i=0;i<entries.length;i++){
            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);p.addView(row,new LinearLayout.LayoutParams(-1,-2));
            TextView bullet=text(row,"•",14,ACCENT,true);bullet.setLayoutParams(new LinearLayout.LayoutParams(dp(16),-2));
            TextView label=text(row,entries[i],13,INK,false);label.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
            if(i<entries.length-1)space(p,7);
        }
    }

    private String deviceFactName(){
        String maker=Build.MANUFACTURER==null?"":Build.MANUFACTURER;
        String raw=Build.MODEL;
        if(raw==null||raw.trim().isEmpty()||Build.UNKNOWN.equalsIgnoreCase(raw))return tr("tu dispositivo","your device");
        if(maker.isEmpty()||Build.UNKNOWN.equalsIgnoreCase(maker)||raw.toLowerCase(Locale.ROOT).startsWith(maker.toLowerCase(Locale.ROOT)))return raw;
        return maker+" "+raw;
    }
    private List<String> deviceFacts(String key){
        ArrayList<String> facts=new ArrayList<>();
        String name=deviceFactName();
        try{
            switch(key){
                case "home":case "specs":


                    facts.add(name+tr(" utiliza Android "," runs Android ")+Build.VERSION.RELEASE+tr(". La versión instalada puede ser distinta de la original de fábrica.",". The installed version may differ from the original factory version."));
                    break;
                case "cpu":
                    int cores=Runtime.getRuntime().availableProcessors();
                    if(cores>0)facts.add(name+tr(" permite a esta app utilizar hasta "," exposes up to ")+cores+tr(" núcleos disponibles en esta lectura; no todos tienen por qué trabajar al mismo tiempo."," available cores to this app in this reading; they do not all have to work at the same time."));
                    String raw=rawSoc();
                    if(raw!=null&&!raw.trim().isEmpty()&&!Build.UNKNOWN.equalsIgnoreCase(raw)){
                        String identified=socName();if(!identified.equals(tr("Nombre comercial no disponible","Commercial name unavailable")))facts.add(tr("El procesador o familia identificada de tu equipo es ","The identified processor or family on your device is ")+identified+tr(". Su identificador reportado es ",". Its reported identifier is ")+raw+".");else facts.add(tr("El identificador de hardware que Android reporta en ","The hardware identifier Android reports on ")+name+tr(" es "," is ")+raw+tr(". Puede ser un código técnico y no el nombre comercial del procesador.",". It may be a technical code rather than the processor marketing name."));
                    }
                    if(Build.SUPPORTED_ABIS!=null&&Build.SUPPORTED_ABIS.length>0)facts.add(name+tr(" reporta "," reports ")+Build.SUPPORTED_ABIS[0]+tr(" como ABI preferida de Android. La ABI indica el tipo de código nativo que puede ejecutar el sistema."," as its preferred Android ABI. The ABI describes the type of native code the system can run."));
                    break;
                case "ram":case "maintenance":{
                    ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);
                    ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();if(am!=null)am.getMemoryInfo(m);
                    if(m.totalMem>0)facts.add(name+tr(" tiene "," has ")+bytes(m.totalMem)+tr(" de RAM accesible para el sistema. La cantidad anunciada puede ser mayor por reservas de hardware."," of RAM accessible to the system. The advertised amount may be higher because of hardware reservations."));
                    if(am!=null&&am.isLowRamDevice())facts.add(tr("Android clasifica este ","Android classifies this ")+name+tr(" como dispositivo de RAM limitada. Las aplicaciones pueden adaptar su consumo a esta clasificación."," as a low-RAM device. Apps can adapt memory use to this classification."));
                    break;
                }
                case "storage":case "clean":{
                    StatFs fs=new StatFs(Environment.getDataDirectory().getPath());
                    if(fs.getTotalBytes()>0)facts.add(tr("La partición de datos de ","The data partition on ")+name+tr(" tiene "," has ")+bytes(fs.getTotalBytes())+tr(". No equivale necesariamente al almacenamiento comercial total del teléfono.",". This does not necessarily equal the phone's advertised total storage."));
                    if(Environment.isExternalStorageEmulated())facts.add(tr("En este equipo, Android presenta el almacenamiento compartido principal como almacenamiento emulado; no significa que haya una tarjeta SD física.","On this device Android presents primary shared storage as emulated storage; this does not mean a physical SD card is installed."));
                    break;
                }
                case "battery":{


                    BatteryEstimate e=new BatteryEstimate(this);double design=e.design();
                    if(design>0&&"driver".equals(e.designSource()))facts.add(tr("El controlador de batería de ","The battery driver on ")+name+tr(" reporta una capacidad de diseño de "," reports a design capacity of ")+String.format(Locale.getDefault(),"%.0f mAh",design)+tr(". Es la referencia original, no la carga restante.",". This is the design reference, not remaining charge."));
                    Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                    if(b!=null){int voltage=b.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1);if(voltage>0)facts.add(tr("El voltaje actual de la batería de ","The current battery voltage on ")+name+tr(" es "," is ")+String.format(Locale.getDefault(),"%.2f V",voltage/1000.0)+tr(". Varía con la carga y el uso.",". It varies with charge and use."));}
                    break;
                }
                case "display":{


                    android.view.Display.Mode mode=getWindowManager().getDefaultDisplay().getMode();
                    if(mode.getPhysicalWidth()>0&&mode.getPhysicalHeight()>0){
                        double pixels=(double)mode.getPhysicalWidth()*mode.getPhysicalHeight()/1000000.0;
                        facts.add(tr("La resolución del modo activo de ","The active display mode on ")+name+tr(" contiene aproximadamente "," contains about ")+String.format(Locale.getDefault(),"%.2f",pixels)+tr(" millones de píxeles por imagen."," million pixels per image."));
                    }
                    if(mode.getPhysicalWidth()>0&&mode.getPhysicalHeight()>0){
                        double ratio=(double)Math.max(mode.getPhysicalWidth(),mode.getPhysicalHeight())/Math.min(mode.getPhysicalWidth(),mode.getPhysicalHeight());
                        facts.add(tr("La proporción del modo activo de pantalla de ","The active display mode aspect ratio on ")+name+tr(" es aproximadamente "," is approximately ")+String.format(Locale.getDefault(),"%.2f:1",ratio)+tr(". Influye en cómo se distribuye el contenido.",". It affects how content is laid out."));
                    }
                    if(mode.getRefreshRate()>0)facts.add(name+tr(" informa "," reports ")+String.format(Locale.getDefault(),"%.1f Hz",mode.getRefreshRate())+tr(" en el modo activo de pantalla. No es lo mismo que los FPS de un juego."," in its active display mode. This is not the same as a game's FPS."));
                    SortedSet<Float> rates=displayRates(getWindowManager().getDefaultDisplay(),false);
                    if(rates.size()>1)facts.add(name+tr(" informa varios modos de actualización: "," reports multiple refresh rates: ")+formatRefreshRates(rates)+tr(". Android puede cambiar de frecuencia según el contenido y los ajustes.",". Android may change refresh rate depending on content and settings."));
                    break;
                }
                case "camera":{
                    facts.addAll(detectedCameraFacts);

                    PackageManager pm=getPackageManager();
                    if(pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FRONT))facts.add(name+tr(" anuncia una cámara frontal mediante Android. Su resolución real de salida depende de los modos que exponga el controlador."," advertises a front camera through Android. Actual output resolution depends on the modes exposed by the driver."));
                    if(pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH))facts.add(name+tr(" anuncia compatibilidad con flash. El flash y la estabilización de imagen son funciones independientes."," advertises flash support. Flash and image stabilization are independent functions."));
                    break;
                }
                case "system":
                    facts.add(name+tr(" utiliza Android "," runs Android ")+Build.VERSION.RELEASE+" (API "+Build.VERSION.SDK_INT+")"+tr(". El nivel de API determina qué interfaces están disponibles para las apps.",". The API level determines which interfaces are available to apps."));
                    if(Build.VERSION.SECURITY_PATCH!=null&&!Build.VERSION.SECURITY_PATCH.isEmpty())facts.add(tr("El parche de seguridad reportado por ","The security patch reported by ")+name+tr(" es "," is ")+Build.VERSION.SECURITY_PATCH+tr(". No necesariamente coincide con la fecha de la última actualización de la app.",". It need not match the app's last update date."));
                    break;
                case "profiles":case "widget":
                    if(Build.VERSION.SDK_INT>=34)facts.add(tr("La versión de Android de ","The Android version on ")+name+tr(" restringe el cierre de procesos de otras apps; por eso el optimizador abre la gestión de RAM."," restricts closing other apps' processes, so the optimizer opens RAM management."));
                    else facts.add(tr("La versión de Android de ","The Android version on ")+name+tr(" permite solicitar el cierre de procesos secundarios, pero el sistema decide el resultado."," allows background process cleanup requests, but the system decides the outcome."));
                    break;
                default:break;
            }
        }catch(Exception ignored){}
        return facts;
    }
    private final List<String> detectedCameraFacts=new ArrayList<>();

    private void showFact(String key){
        if(liteMode())return;
        ArrayList<String> local=new ArrayList<>(new LinkedHashSet<>(deviceFacts(key)));
        ArrayList<String> general=new ArrayList<>(Arrays.asList(funFacts(key)));
        String last=lastFact.get(key);
        local.remove(last);general.remove(last);
        boolean useLocal=!local.isEmpty();
        List<String> pool=useLocal?local:general;
        if(pool.isEmpty())return;
        String selected=pool.get(educationRandom.nextInt(pool.size()));
        lastFact.put(key,selected);
        LinearLayout p=educationCard(tr("¿Sabías que…?","Did you know?"),"system");
        if(useLocal){text(p,tr("Detectado en tu dispositivo","Detected on your device")+" · "+deviceFactName(),12,MUTED,true);space(p,5);}
        text(p,selected,13,INK,false);
    }

    private void base(String page,String title,String subtitle){
        stopMonitor();
        if(!returning&&!screen.equals(page)){Runnable previous=currentRoute();if(previous!=null){if(backStack.size()>=20)backStack.removeFirst();backStack.addLast(previous);}}generation++;screen=page;
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);root.setFitsSystemWindows(true);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.setVerticalScrollBarEnabled(false);
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1f));
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);body.setPadding(dp(16),dp(18),dp(16),dp(18));scroll.addView(body,new ScrollView.LayoutParams(-1,-2));
        if(!mainPage(page)){TextView back=text(body,tr("‹  Volver","‹  Back"),15,ACCENT,true);back.setMinHeight(dp(44));back.setGravity(android.view.Gravity.CENTER_VERTICAL);back.setOnClickListener(v->goBack());back.setFocusable(true);}
        TextView heading=text(body,title,28,INK,true);heading.setLetterSpacing(-0.025f);
        text(body,subtitle,13,MUTED,false);space(body,18);
        if(mainPage(page))nav(root);
        setContentView(root);
    }
    private TextView text(LinearLayout target,String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setLineSpacing(dp(2),1f);t.setTypeface(Typeface.create(bold?"sans-serif-medium":"sans-serif",Typeface.NORMAL));target.addView(t,new LinearLayout.LayoutParams(-1,-2));return t;
    }
    private void space(LinearLayout p,int n){View v=new View(this);p.addView(v,new LinearLayout.LayoutParams(1,dp(n)));}
    private LinearLayout card(){LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(dp(16),dp(16),dp(16),dp(16));p.setBackground(surface(PANEL,22));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=sectionGap(body,12);body.addView(p,lp);space(body,12);return p;}
    private int sectionGap(LinearLayout parent,int amount){if(parent.getChildCount()==0)return 0;View previous=parent.getChildAt(parent.getChildCount()-1);if(previous.getClass()==View.class&&previous.getLayoutParams()!=null&&previous.getLayoutParams().height>0)return Math.max(0,dp(amount)-previous.getLayoutParams().height);return dp(amount);}
    private void styledButton(LinearLayout target,String name,Runnable run,boolean primary){
        Button b=new Button(this);b.setText(name);b.setAllCaps(false);b.setTextSize(14);b.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));b.setTextColor(primary?(Color.red(ACCENT)*299+Color.green(ACCENT)*587+Color.blue(ACCENT)*114>145000?0xff111820:Color.WHITE):ACCENT);
        b.setGravity(android.view.Gravity.CENTER);b.setPadding(dp(14),dp(8),dp(14),dp(8));b.setMinimumHeight(0);b.setMinHeight(dp(48));b.setStateListAnimator(null);
        b.setBackground(liteMode()?surface(primary?ACCENT:blendColor(PANEL,ACCENT,12),16):touchSurface(primary?ACCENT:blendColor(PANEL,ACCENT,12),16));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=sectionGap(target,12);target.addView(b,lp);b.setOnClickListener(v->run.run());
    }
    private void button(LinearLayout target,String name,Runnable run){styledButton(target,name,run,false);}
    private void primary(LinearLayout target,String name,Runnable run){styledButton(target,name,run,true);}
    private void meter(String name,String detail,int percent,String note){LinearLayout p=card();text(p,name,15,MUTED,true);text(p,detail,25,INK,true);space(p,8);ProgressBar bar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));bar.setMax(100);bar.setProgress(Math.max(0,Math.min(100,percent)));p.addView(bar,new LinearLayout.LayoutParams(-1,dp(8)));space(p,6);text(p,note,13,MUTED,false);}
    private final class Glyph extends View{
        private final String key;private final int color;
        Glyph(String k,int c){super(MainActivity.this);key=k;color=c;setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);}
        @Override protected void onDraw(android.graphics.Canvas canvas){
            super.onDraw(canvas);float scale=Math.max(0,Math.min(getWidth()-getPaddingLeft()-getPaddingRight(),getHeight()-getPaddingTop()-getPaddingBottom()))/24f;canvas.save();canvas.translate((getWidth()-24*scale)/2f,(getHeight()-24*scale)/2f);canvas.scale(scale,scale);
            android.graphics.Paint p=new android.graphics.Paint(3);p.setColor(color);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(1.5f);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            android.graphics.Path a=new android.graphics.Path();
            switch(key){
                case "home":a.moveTo(3,11);a.lineTo(12,3);a.lineTo(21,11);a.moveTo(5,10);a.lineTo(5,20);a.lineTo(10,20);a.lineTo(10,14);a.lineTo(14,14);a.lineTo(14,20);a.lineTo(19,20);a.lineTo(19,10);break;
                case "maintenance":a.moveTo(4,16);a.lineTo(11,9);a.lineTo(15,13);a.lineTo(8,20);a.close();a.moveTo(14,3);a.lineTo(14,7);a.moveTo(12,5);a.lineTo(16,5);a.moveTo(20,8);a.lineTo(20,12);a.moveTo(18,10);a.lineTo(22,10);break;
                case "specs":case "display":canvas.drawRoundRect(6,2,18,22,3,3,p);canvas.drawLine(10,18,14,18,p);break;
                case "preferences":case "system":canvas.drawCircle(12,12,3,p);canvas.drawCircle(12,12,8,p);for(int j=0;j<4;j++){double rad=j*Math.PI/2;canvas.drawLine(12+(float)Math.cos(rad)*8,12+(float)Math.sin(rad)*8,12+(float)Math.cos(rad)*10.5f,12+(float)Math.sin(rad)*10.5f,p);}break;
                case "cpu":case "ram":canvas.drawRoundRect(5,5,19,19,3,3,p);for(int j=8;j<=16;j+=8){canvas.drawLine(j,2,j,5,p);canvas.drawLine(j,19,j,22,p);canvas.drawLine(2,j,5,j,p);canvas.drawLine(19,j,22,j,p);}break;
                case "camera":canvas.drawRoundRect(3,6,21,19,3,3,p);canvas.drawCircle(12,12.5f,4,p);canvas.drawLine(9,3,15,3,p);canvas.drawLine(10,3,8,6,p);canvas.drawLine(14,3,16,6,p);break;
                case "storage":canvas.drawRoundRect(3,5,21,19,3,3,p);canvas.drawLine(3,14,21,14,p);canvas.drawCircle(17,16.5f,0.7f,p);break;
                case "battery":canvas.drawRoundRect(5,6,19,19,3,3,p);canvas.drawLine(10,3,14,3,p);canvas.drawLine(9,12,15,12,p);break;
                default:canvas.drawCircle(12,12,8,p);
            }canvas.drawPath(a,p);canvas.restore();
        }
    }
    private final class RamRing extends View{
        private final int value;
        RamRing(int p){super(MainActivity.this);value=p;setContentDescription(p+tr("% de RAM en uso","% RAM in use"));}
        @Override protected void onDraw(android.graphics.Canvas c){
            super.onDraw(c);float w=getWidth(),h=getHeight(),r=Math.min(w,h)*0.39f,x=w/2,y=h/2;
            android.graphics.Paint p=new android.graphics.Paint(3);p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeWidth(dp(7));p.setStrokeCap(android.graphics.Paint.Cap.ROUND);p.setColor(blendColor(PANEL,INK,13));c.drawCircle(x,y,r,p);
            p.setColor(ACCENT);if(value>0)c.drawArc(x-r,y-r,x+r,y+r,-90,360f*value/100f,false,p);
            p.setStyle(android.graphics.Paint.Style.FILL);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));p.setTextAlign(android.graphics.Paint.Align.CENTER);p.setTextSize(dp(21));c.drawText(value+"%",x,y+dp(7),p);
        }
    }
    private void navTab(LinearLayout row,String label,String key,Runnable action){
        boolean active=key.equals(screen);int color=active?ACCENT:MUTED;
        LinearLayout tab=new LinearLayout(this);tab.setOrientation(LinearLayout.VERTICAL);tab.setGravity(android.view.Gravity.CENTER);tab.setPadding(dp(2),dp(5),dp(2),dp(5));tab.setBackground(touchSurface(active?blendColor(PANEL,ACCENT,15):PANEL,18));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(62),1);p.setMargins(dp(2),0,dp(2),0);row.addView(tab,p);
        tab.addView(new Glyph(key,color),new LinearLayout.LayoutParams(dp(23),dp(23)));
        TextView t=text(tab,label,11,color,active);t.setGravity(android.view.Gravity.CENTER);t.setMaxLines(1);tab.setContentDescription(label);tab.setFocusable(true);tab.setOnClickListener(v->tabGo(action));
    }
    private void nav(LinearLayout root){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setPadding(dp(8),dp(6),dp(8),dp(6));row.setBackgroundColor(PANEL);root.addView(row,new LinearLayout.LayoutParams(-1,-2));
        navTab(row,tr("Inicio","Home"),"home",()->home());navTab(row,tr("Herramientas","Tools"),"maintenance",()->maintenance());navTab(row,tr("Equipo","Device"),"specs",()->specs());navTab(row,tr("Ajustes","Settings"),"preferences",()->preferences());
    }
    private LinearLayout summaryTile(LinearLayout row,String title,String value,String note,String key,boolean last){
        LinearLayout tile=new LinearLayout(this);tile.setOrientation(LinearLayout.VERTICAL);tile.setPadding(dp(13),dp(13),dp(13),dp(13));tile.setMinimumHeight(dp(148));tile.setBackground(touchSurface(PANEL,20));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-1,1f);if(!last)lp.rightMargin=dp(10);row.addView(tile,lp);
        LinearLayout header=new LinearLayout(this);header.setGravity(android.view.Gravity.CENTER_VERTICAL);tile.addView(header,new LinearLayout.LayoutParams(-1,-2));
        Glyph glyph=new Glyph(key,ACCENT);glyph.setBackground(bg(blendColor(PANEL,ACCENT,14),12));glyph.setPadding(dp(4),dp(4),dp(4),dp(4));header.addView(glyph,new LinearLayout.LayoutParams(dp(32),dp(32)));
        TextView arrow=text(header,"›",22,MUTED,false);arrow.setGravity(android.view.Gravity.END);arrow.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1f));
        space(tile,9);text(tile,title,13,MUTED,true);space(tile,3);text(tile,value,18,INK,true);space(tile,4);text(tile,note,12,MUTED,false);
        tile.setContentDescription(title+", "+value+", "+note+", "+tr("Ver detalles","View details"));tile.setFocusable(true);tile.setClickable(true);tile.setOnClickListener(v->specDetail(key));return tile;
    }
    private void actionTile(LinearLayout target,String key,String title,String subtitle,Runnable run){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(android.view.Gravity.CENTER_VERTICAL);row.setPadding(dp(12),dp(12),dp(12),dp(12));row.setBackground(touchSurface(blendColor(PANEL,BG,15),15));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(7);target.addView(row,lp);
        Glyph g=new Glyph(key,ACCENT);row.addView(g,new LinearLayout.LayoutParams(dp(26),dp(26)));
        LinearLayout labels=new LinearLayout(this);labels.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams ll=new LinearLayout.LayoutParams(0,-2,1f);ll.leftMargin=dp(12);ll.rightMargin=dp(6);row.addView(labels,ll);text(labels,title,15,INK,true);text(labels,subtitle,12,MUTED,false);
        TextView arrow=text(row,"›",22,MUTED,false);arrow.setLayoutParams(new LinearLayout.LayoutParams(dp(16),-2));row.setMinimumHeight(dp(60));row.setContentDescription(title+", "+subtitle);row.setFocusable(true);row.setOnClickListener(v->run.run());
    }
    private String bytes(long x){if(x<0)return tr("Desconocido","Unknown");if(x>=1000000000L)return String.format(Locale.getDefault(),"%.2f GB",x/1000000000.0);if(x>=1000000L)return String.format(Locale.getDefault(),"%.0f MB",x/1000000.0);return String.format(Locale.getDefault(),"%.0f KB",x/1000.0);}
    private int pct(long a,long b){return b<=0?0:(int)Math.min(100,Math.max(0,Math.round(100.0*a/b)));}


    private int blendColor(int base,int accent,int amount){
        return Color.rgb((Color.red(base)*(100-amount)+Color.red(accent)*amount)/100,(Color.green(base)*(100-amount)+Color.green(accent)*amount)/100,(Color.blue(base)*(100-amount)+Color.blue(accent)*amount)/100);
    }
    private void colorSettings(){
        base("colors",tr("Color de acento","Accent color"),tr("Elige el color de los botones, indicadores y widget. Se guarda en este dispositivo.","Choose the color of buttons, indicators and widget. Saved on this device."));
        String[] names={tr("Original","Default"),tr("Azul","Blue"),tr("Verde","Green"),tr("Rojo","Red"),tr("Morado","Purple"),tr("Rosa","Pink"),tr("Naranja","Orange"),tr("Amarillo","Yellow"),tr("Gris","Gray")};
        String active=OptimizerWidget.colorKey(this);
        for(int i=0;i<OptimizerWidget.COLORS.length;i++){
            final String key=OptimizerWidget.COLORS[i];
            final int shade=OptimizerWidget.previewAccent(key,"claro".equals(theme));
            LinearLayout p=card();LinearLayout line=new LinearLayout(this);line.setOrientation(LinearLayout.HORIZONTAL);line.setGravity(android.view.Gravity.CENTER_VERTICAL);
            p.addView(line,new LinearLayout.LayoutParams(-1,-2));
            View swatch=new View(this);swatch.setBackground(bg(shade,18));line.addView(swatch,new LinearLayout.LayoutParams(dp(36),dp(36)));
            TextView label=text(line,names[i]+(active.equals(key)?tr(" · Activo"," · Active"):""),16,INK,true);
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1f);lp.leftMargin=dp(12);label.setLayoutParams(lp);
            p.setClickable(true);p.setFocusable(true);p.setContentDescription(names[i]+(active.equals(key)?tr(" · Activo"," · Active"):""));
            p.setOnClickListener(v->{getPreferences(MODE_PRIVATE).edit().putString("accent",key).apply();palette();OptimizerWidget.refresh(this);colorSettings();});
        }
    }

    private String language="system";
    private boolean english(){
        if("en".equals(language))return true;
        if("es".equals(language))return false;
        return !"es".equals(Locale.getDefault().getLanguage());
    }
    private String tr(String es,String en){return english()?en:es;}
    private void languageSettings(){
        base("language",tr("Idioma","Language"),tr("Selecciona el idioma de la aplicación.","Choose the application language."));
        String[] codes={"system","es","en"};
        String[] names={tr("Idioma del sistema","System language"),"Español","English"};
        for(int i=0;i<codes.length;i++){final String code=codes[i];button(body,names[i]+(language.equals(code)?tr(" · Activo"," · Active"):""),()->{
            language=code;getPreferences(MODE_PRIVATE).edit().putString("language",code).apply();OptimizerWidget.refresh(this);languageSettings();
        });}
    }
    private String known(String value){return value==null||value.trim().isEmpty()||"unknown".equalsIgnoreCase(value)?tr("No disponible","Unavailable"):value;}
    private void detail(LinearLayout p,String label,String value){text(p,label,12,MUTED,false);text(p,known(value),16,INK,true);space(p,10);View rule=new View(this);rule.setBackgroundColor(blendColor(PANEL,INK,10));p.addView(rule,new LinearLayout.LayoutParams(-1,dp(1)));space(p,10);}
    private long sysLong(String path){
        try(java.io.BufferedReader reader=new java.io.BufferedReader(new java.io.FileReader(path))){return Long.parseLong(reader.readLine().trim());}catch(Exception e){return -1;}
    }
    private String cpuFrequencies(){
        File[] cores=new File("/sys/devices/system/cpu").listFiles();
        if(cores==null)return tr("No disponible","Unavailable");
        TreeMap<Long,Integer> groups=new TreeMap<>(Collections.reverseOrder());
        int cpuCount=0,readable=0;
        for(File core:cores){if(!core.getName().matches("cpu[0-9]+"))continue;cpuCount++;long max=sysLong(new File(core,"cpufreq/cpuinfo_max_freq").getPath());if(max>0){readable++;Integer n=groups.get(max);groups.put(max,n==null?1:n+1);}}
        if(groups.isEmpty())return tr("No disponible","Unavailable");
        StringBuilder out=new StringBuilder();for(Map.Entry<Long,Integer> e:groups.entrySet()){if(out.length()>0)out.append("\n");out.append(String.format(Locale.US,"%d × %.2f GHz",e.getValue(),e.getKey()/1000000.0));}
        if(readable<cpuCount)out.append("\n").append(tr("Lectura parcial","Partial reading"));
        return out.toString();
    }
    private String[] gpuDetails(){
        android.opengl.EGLDisplay display=android.opengl.EGL14.EGL_NO_DISPLAY;
        android.opengl.EGLContext context=android.opengl.EGL14.EGL_NO_CONTEXT;
        android.opengl.EGLSurface surface=android.opengl.EGL14.EGL_NO_SURFACE;
        try{
            display=android.opengl.EGL14.eglGetDisplay(android.opengl.EGL14.EGL_DEFAULT_DISPLAY);
            if(display==android.opengl.EGL14.EGL_NO_DISPLAY||!android.opengl.EGL14.eglInitialize(display,new int[1],0,new int[1],0))return new String[]{null,null};
            int[] attrs={android.opengl.EGL14.EGL_RENDERABLE_TYPE,android.opengl.EGL14.EGL_OPENGL_ES2_BIT,android.opengl.EGL14.EGL_SURFACE_TYPE,android.opengl.EGL14.EGL_PBUFFER_BIT,android.opengl.EGL14.EGL_NONE};
            android.opengl.EGLConfig[] configs=new android.opengl.EGLConfig[1];int[] count=new int[1];
            if(!android.opengl.EGL14.eglChooseConfig(display,attrs,0,configs,0,1,count,0)||count[0]==0)return new String[]{null,null};
            context=android.opengl.EGL14.eglCreateContext(display,configs[0],android.opengl.EGL14.EGL_NO_CONTEXT,new int[]{android.opengl.EGL14.EGL_CONTEXT_CLIENT_VERSION,2,android.opengl.EGL14.EGL_NONE},0);
            surface=android.opengl.EGL14.eglCreatePbufferSurface(display,configs[0],new int[]{android.opengl.EGL14.EGL_WIDTH,1,android.opengl.EGL14.EGL_HEIGHT,1,android.opengl.EGL14.EGL_NONE},0);
            if(context==android.opengl.EGL14.EGL_NO_CONTEXT||surface==android.opengl.EGL14.EGL_NO_SURFACE||!android.opengl.EGL14.eglMakeCurrent(display,surface,surface,context))return new String[]{null,null};
            return new String[]{android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_RENDERER),android.opengl.GLES20.glGetString(android.opengl.GLES20.GL_VERSION)};
        }catch(Exception e){return new String[]{null,null};}
        finally{if(display!=android.opengl.EGL14.EGL_NO_DISPLAY){android.opengl.EGL14.eglMakeCurrent(display,android.opengl.EGL14.EGL_NO_SURFACE,android.opengl.EGL14.EGL_NO_SURFACE,android.opengl.EGL14.EGL_NO_CONTEXT);if(surface!=android.opengl.EGL14.EGL_NO_SURFACE)android.opengl.EGL14.eglDestroySurface(display,surface);if(context!=android.opengl.EGL14.EGL_NO_CONTEXT)android.opengl.EGL14.eglDestroyContext(display,context);android.opengl.EGL14.eglTerminate(display);}android.opengl.EGL14.eglReleaseThread();}
    }

    private LinearLayout tileRow(){LinearLayout r=new LinearLayout(this);r.setOrientation(LinearLayout.HORIZONTAL);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=sectionGap(body,12);body.addView(r,lp);space(body,12);return r;}
    private String socSummary(){return socName();}
    private void specs(){
        base("specs",tr("Mi dispositivo","My device"),tr("Toca un recuadro para consultar toda la información de esa categoría.","Tap a card for complete information about that category."));
        ActivityManager mgr=(ActivityManager)getSystemService(ACTIVITY_SERVICE);ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();mgr.getMemoryInfo(m);
        StatFs disk=new StatFs(Environment.getDataDirectory().getPath());long used=Math.max(0,m.totalMem-m.availMem),dused=disk.getTotalBytes()-disk.getAvailableBytes();
        Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int level=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_SCALE,-1),temp=b==null?Integer.MIN_VALUE:b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
        android.view.Display.Mode mode=getWindowManager().getDefaultDisplay().getMode();
        LinearLayout r=tileRow();summaryTile(r,"CPU / GPU",socSummary(),Runtime.getRuntime().availableProcessors()+tr(" núcleos disponibles"," available cores"),"cpu",false);
        summaryTile(r,"RAM",bytes(used)+" / "+bytes(m.totalMem),pct(used,m.totalMem)+tr("% en uso","% in use"),"ram",true);
        r=tileRow();summaryTile(r,tr("Almacenamiento","Storage"),bytes(dused)+" / "+bytes(disk.getTotalBytes()),bytes(disk.getAvailableBytes())+tr(" libres"," free"),"storage",false);
        summaryTile(r,tr("Batería","Battery"),level>=0&&scale>0?pct(level,scale)+"%":tr("No disponible","Unavailable"),temp==Integer.MIN_VALUE?tr("Temperatura no disponible","Temperature unavailable"):String.format(Locale.US,"%.1f °C",temp/10.0),"battery",true);
        SortedSet<Float> rates=displayRates(getWindowManager().getDefaultDisplay(),false);
        r=tileRow();summaryTile(r,tr("Pantalla","Display"),rates.isEmpty()?formatRefresh(mode.getRefreshRate()):tr("Hasta ","Up to ")+formatRefresh(rates.last()),mode.getPhysicalWidth()+" × "+mode.getPhysicalHeight()+" px","display",false);
        summaryTile(r,tr("Sistema","System"),"Android "+Build.VERSION.RELEASE,Build.MANUFACTURER+" "+Build.MODEL,"system",true);
        LinearLayout cameras=card();actionTile(cameras,"camera",tr("Cámaras","Cameras"),tr("Frontal y traseras · especificaciones","Front and rear · specifications"),()->specDetail("camera"));
        button(body,tr("Actualizar información","Refresh information"),()->specs());showFact("specs");
    }

    private void selectionTools(LinearLayout parent,List<CheckBox> boxes){
        LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
        for(int i=0;i<2;i++){final boolean all=i==0;Button b=new Button(this);b.setAllCaps(false);b.setText(all?tr("Seleccionar todo","Select all"):tr("Deseleccionar todo","Clear all"));b.setTextSize(12);b.setTextColor(ACCENT);b.setBackground(touchSurface(blendColor(PANEL,ACCENT,12),12));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(48),1);lp.setMargins(dp(2),dp(4),dp(2),dp(4));row.addView(b,lp);b.setOnClickListener(v->{for(CheckBox cb:boxes)if(cb.isEnabled())cb.setChecked(all);});}
    }

    private void widgetSettings(){
        base("widget",tr("Widget de inicio","Home screen widget"),tr("Mantén pulsada una zona vacía de tu pantalla de inicio, abre Widgets y añade el optimizador.","Long-press an empty area on your home screen, open Widgets and add the optimizer."));
        text(body,tr("La RAM se actualiza al tocar ↻ y aproximadamente cada 30 minutos, según Android.","RAM updates when tapping ↻ and approximately every 30 minutes, subject to Android."),14,MUTED,false);
        button(body,tr("Actualizar widget","Refresh widget"),()->{OptimizerWidget.refresh(this);toast(tr("Widget actualizado.","Widget refreshed."));});
        if(Build.VERSION.SDK_INT>=34){text(body,tr("En Android 14 o superior el botón abre la gestión de RAM. Android impide cerrar procesos de otras aplicaciones desde el widget.","On Android 14 or later the button opens RAM management. Android prevents closing other apps' processes from the widget."),14,INK,true);showTips("widget");showFact("widget");return;}
        text(body,tr("Sin selección guardada, el botón utiliza apps de usuario elegibles automáticamente. Puedes limitarlo a una lista propia. Evita cerrar apps de mensajería, música, descargas o trabajo activo; el filtro automático no es perfecto.","Without a saved selection, the button targets eligible user apps automatically. You can restrict it to your own list. Avoid messaging, music, downloads or active work apps; automatic filtering is not perfect."),14,MUTED,false);
        final HashSet<String> chosen=new HashSet<>(OptimizerWidget.selected(this));
        button(body,tr("Guardar selección para el widget","Save selection for widget"),()->{
            new AlertDialog.Builder(this).setTitle(tr("¿Guardar selección?","Save selection?")).setMessage(tr("Al pulsar el botón del widget, se solicitará a Android cerrar los procesos en segundo plano de las apps guardadas. Puedes cambiar o borrar la selección aquí.","Pressing the widget button will ask Android to close background processes of the saved apps. You can change or clear your selection here.")).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Guardar","Save"),(d,w)->{OptimizerWidget.save(this,chosen);toast(tr("Selección guardada.","Selection saved."));home();}).show();
        });
        button(body,tr("Usar selección automática","Use automatic selection"),()->{OptimizerWidget.save(this,Collections.emptySet());widgetSettings();});
        try{PackageManager pm=getPackageManager();List<ApplicationInfo> apps=userApps();Set<String> protectedSet=OptimizerWidget.protectedApps(this);for(Iterator<ApplicationInfo> it=apps.iterator();it.hasNext();)if(protectedSet.contains(it.next().packageName))it.remove();if(apps.isEmpty())text(body,tr("No hay aplicaciones seleccionables.","No selectable apps."),14,MUTED,false);
            final ArrayList<CheckBox> boxes=new ArrayList<>();selectionTools(body,boxes);for(ApplicationInfo a:apps){CheckBox cb=new CheckBox(this);boxes.add(cb);cb.setText(a.loadLabel(pm));cb.setTextColor(INK);cb.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));cb.setPadding(dp(4),dp(6),dp(4),dp(6));cb.setChecked(chosen.contains(a.packageName));body.addView(cb);cb.setOnCheckedChangeListener((v,checked)->{if(checked)chosen.add(a.packageName);else chosen.remove(a.packageName);});}
        }catch(Exception e){text(body,tr("No fue posible consultar las aplicaciones.","Could not query apps."),14,MUTED,false);}
        button(body,tr("Aplicaciones protegidas","Protected apps"),()->protectedAppsScreen());
        showTips("widget");showFact("widget");
    }
    private boolean routeWidget(Intent i){
        String entry=i==null?null:i.getStringExtra(OptimizerWidget.ENTRY);if(entry==null)return false;
        i.removeExtra(OptimizerWidget.ENTRY);
        if("widget".equals(entry))widgetSettings();else if("ram".equals(entry))ram();else if("spec_ram".equals(entry))specDetail("ram");else if("spec_battery".equals(entry))specDetail("battery");else if("spec_storage".equals(entry))specDetail("storage");else return false;
        return true;
    }
    @Override protected void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(!routeWidget(i))home();}

    private String batteryHealth(int health){
        switch(health){
            case BatteryManager.BATTERY_HEALTH_GOOD:return tr("Bueno","Good");
            case BatteryManager.BATTERY_HEALTH_OVERHEAT:return tr("Sobrecalentamiento","Overheating");
            case BatteryManager.BATTERY_HEALTH_DEAD:return tr("Batería agotada o dañada","Dead or damaged");
            case BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE:return tr("Sobretensión","Overvoltage");
            case BatteryManager.BATTERY_HEALTH_UNSPECIFIED_FAILURE:return tr("Fallo detectado","Failure reported");
            case BatteryManager.BATTERY_HEALTH_COLD:return tr("Temperatura baja","Cold");
            default:return tr("No disponible","Unavailable");
        }
    }

    private void batteryWear(LinearLayout panel){
        BatteryEstimate est=new BatteryEstimate(this);BatteryEstimate.Sample sample=est.sample();
        double design=est.design(),direct=est.direct();List<Double> history=est.history();
        double full=direct>0?direct:!history.isEmpty()?BatteryEstimate.median(history):BatteryEstimate.instant(sample,design);
        String method=direct>0?tr("Capacidad del controlador","Driver-reported capacity"):!history.isEmpty()?tr("Mediana de sesiones de carga","Median of charging sessions"):tr("Lectura de carga actual","Current charge reading");
        String confidence=direct>0?tr("Lectura directa del controlador","Direct driver reading"):history.size()>=3?tr("Varias sesiones (no calibrado)","Multiple sessions (not calibrated)"):tr("Baja · estimación preliminar","Low · preliminary estimate");
        space(panel,12);text(panel,tr("Salud de batería","Battery health"),21,ACCENT,true);
        if(full>0&&design>0&&BatteryEstimate.plausible(full,design)){
            text(panel,String.format(Locale.getDefault(),"%.0f%%",full/design*100),36,ACCENT,true);
            text(panel,tr("Capacidad máxima respecto a la original","Maximum capacity relative to original"),13,MUTED,false);
            detail(panel,tr("Método","Method"),method);detail(panel,tr("Confianza","Confidence"),confidence);
            if(full>design)text(panel,tr("Puede superar 100% por tolerancias o imprecisión de las lecturas.","May exceed 100% due to tolerances or reading uncertainty."),12,MUTED,false);
        }else{
            text(panel,tr("Aún no disponible","Not available yet"),22,INK,true);
            text(panel,tr("Se necesita la capacidad original y una lectura válida de carga o del controlador.","Original capacity and a valid charge or driver reading are required."),13,MUTED,false);
        }
        String source=est.designSource();
        detail(panel,tr("Capacidad original","Original capacity"),design>0?String.format(Locale.getDefault(),"%.0f mAh",design)+" · "+("manual".equals(source)?tr("manual","manual"):"driver".equals(source)?tr("controlador","driver"):tr("típica del modelo","typical model")):null);
        detail(panel,tr("Capacidad máxima estimada","Estimated maximum capacity"),full>0?String.format(Locale.getDefault(),"%.0f mAh",full):null);
        detail(panel,tr("Carga restante medida","Measured remaining charge"),sample.valid()?String.format(Locale.getDefault(),"%.0f mAh",sample.mah):null);
        detail(panel,tr("Sesiones válidas guardadas","Saved valid sessions"),String.valueOf(history.size()));
        button(panel,tr("Editar capacidad original","Edit original capacity"),()->{
            EditText input=new EditText(this);input.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);input.setHint("mAh");if(design>0)input.setText(String.valueOf(Math.round(design)));
            AlertDialog dialog=new AlertDialog.Builder(this).setTitle(tr("Capacidad original (mAh)","Original capacity (mAh)")).setMessage(tr("Usa la capacidad indicada por el fabricante de tu batería.","Use the capacity stated by your battery manufacturer.")).setView(input).setNegativeButton(tr("Cancelar","Cancel"),null).setNeutralButton(tr("Automática","Automatic"),(d,w)->{est.setDesign(0);specDetail("battery");}).setPositiveButton(tr("Guardar","Save"),null).create();
            dialog.setOnShowListener(d->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{try{int value=Integer.parseInt(input.getText().toString());if(value<300||value>30000)throw new NumberFormatException();est.setDesign(value);dialog.dismiss();specDetail("battery");}catch(Exception e){input.setError(tr("Introduce entre 300 y 30000 mAh","Enter 300–30000 mAh"));}}));dialog.show();
        });
        space(panel,12);text(panel,tr("Medición por sesiones","Session measurement"),18,INK,true);
        LinearLayout instructions=new LinearLayout(this);instructions.setOrientation(LinearLayout.VERTICAL);instructions.setPadding(dp(12),dp(12),dp(12),dp(12));instructions.setBackground(surface(blendColor(PANEL,ACCENT,7),16));panel.addView(instructions,new LinearLayout.LayoutParams(-1,-2));
        text(instructions,tr("Cómo medir la salud","How to measure health"),16,INK,true);space(instructions,8);
        String[] steps={
            tr("Comprueba la capacidad original de tu batería en mAh. Corrígela si no coincide.","Check your battery's original capacity in mAh. Edit it if incorrect."),
            tr("Conecta el cargador con un nivel de carga de 80% o menos.","Connect the charger at a charge level of 80% or below."),
            tr("Pulsa Iniciar medición. Puedes salir de la aplicación.","Tap Start measurement. You may leave the app."),
            tr("Carga al menos 20 puntos porcentuales (por ejemplo, de 35% a 55%) durante un mínimo de 10 minutos. No desconectes el cargador.","Charge at least 20 percentage points (for example, 35% to 55%) over at least 10 minutes. Keep the charger connected."),
            tr("Regresa a este apartado, actualiza la lectura y pulsa Finalizar medición. Confirma que la carga no se interrumpió.","Return here, refresh the reading and tap Finish measurement. Confirm uninterrupted charging."),
            tr("Repite en otras cargas normales. La mediana de las sesiones ayuda a reducir la variabilidad.","Repeat during other normal charging sessions. The session median helps reduce variability.")
        };
        for(int n=0;n<steps.length;n++){text(instructions,(n+1)+". "+steps[n],13,INK,false);space(instructions,7);}
        text(instructions,tr("No es necesario descargar al 0% ni cargar al 100%. No se recopilan datos en segundo plano.","No need to discharge to 0% or charge to 100%. No background data collection."),12,MUTED,false);
        space(panel,10);
        if(!sample.valid())text(panel,tr("Contador de carga: no disponible. Las sesiones requieren este sensor.","Charge counter: unavailable. Sessions require this sensor."),14,INK,true);
        else text(panel,tr("Contador de carga: disponible","Charge counter: available"),14,ACCENT,true);
        text(panel,sample.plugged?tr("Cargador conectado","Charger connected"):tr("Cargador desconectado","Charger disconnected"),13,MUTED,false);
        button(panel,tr("Actualizar lectura","Refresh reading"),()->specDetail("battery"));
        if(est.hasStart()){
            BatteryEstimate.Sample start=est.start();
            double gained=Math.max(0,sample.percent-start.percent);
            long elapsed=Math.max(0,(sample.time-start.time)/60000L);
            boolean ready=sample.valid()&&sample.plugged&&gained>=20&&elapsed>=10&&sample.time-start.time<=86400000L&&BatteryEstimate.session(start,sample,design)>0;
            text(panel,String.format(Locale.getDefault(),tr("Inicio: %.0f%% · Actual: %.0f%%","Start: %.0f%% · Current: %.0f%%"),start.percent,sample.percent),15,ACCENT,true);
            text(panel,String.format(Locale.getDefault(),tr("Carga ganada: %.0f / 20 puntos","Charge gained: %.0f / 20 points"),gained),13,INK,false);
            ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(20);progress.setProgress((int)Math.min(20,gained));progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));panel.addView(progress,new LinearLayout.LayoutParams(-1,dp(8)));
            text(panel,tr("Tiempo transcurrido: ","Elapsed time: ")+elapsed+tr(" min · mínimo 10 min"," min · minimum 10 min"),13,MUTED,false);
            String status;
            if(sample.time-start.time>86400000L||sample.time<start.time)status=tr("Sesión vencida o reloj modificado. Cancela e inicia otra.","Session expired or clock changed. Cancel and start again.");
            else if(!sample.plugged)status=tr("Cargador desconectado. Si interrumpiste la carga, cancela y vuelve a empezar.","Charger disconnected. If charging was interrupted, cancel and restart.");
            else if(!sample.valid())status=tr("No hay una lectura válida del contador.","No valid charge-counter reading.");
            else if(gained<20||elapsed<10)status=tr("Todavía faltan puntos de carga o tiempo.","More charge or time is needed.");
            else if(!ready)status=tr("La lectura no es consistente. Cancela e intenta en otra sesión.","The reading is inconsistent. Cancel and try another session.");
            else status=tr("Lista para finalizar. Mantén conectado el cargador.","Ready to finish. Keep the charger connected.");
            text(panel,status,14,ready?ACCENT:INK,true);
            primary(panel,tr("Finalizar medición","Finish measurement"),()->new AlertDialog.Builder(this).setTitle(tr("¿Carga sin interrupciones?","Uninterrupted charging?")).setMessage(tr("Confirma que no desconectaste el cargador desde el inicio.","Confirm the charger stayed connected since the start.")).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Confirmar","Confirm"),(d,w)->{double result=est.finish(est.sample());if(result>0){toast(tr("Medición guardada.","Measurement saved."));specDetail("battery");}else toast(tr("Medición no válida: revisa la carga, el tiempo y los datos disponibles.","Invalid reading: check charge increase, elapsed time and available data."));}).show());
            button(panel,tr("Cancelar medición","Cancel measurement"),()->{est.cancel();specDetail("battery");});
        }else primary(panel,tr("Iniciar medición","Start measurement"),()->{if(est.begin(est.sample()))specDetail("battery");else toast(tr("Conecta el cargador con carga de 80% o menos y contador de carga disponible.","Connect the charger at 80% or below with a supported charge counter."));});
        if(!history.isEmpty())button(panel,tr("Borrar historial de mediciones","Clear measurement history"),()->new AlertDialog.Builder(this).setTitle(tr("¿Borrar mediciones?","Clear measurements?")).setMessage(tr("Se eliminarán las sesiones guardadas, no los datos del teléfono.","Only saved sessions will be removed, not phone data.")).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Borrar","Clear"),(d,w)->{est.reset();specDetail("battery");}).show());
        text(panel,tr("La cifra es orientativa y depende del sensor; no equivale a una medición calibrada de fábrica.","The result is approximate and depends on the sensor; it is not a calibrated factory measurement."),12,MUTED,false);
    }


    private String cameraNumbers(float[] values,String suffix){
        if(values==null||values.length==0)return null;
        StringBuilder out=new StringBuilder();
        for(float v:values){if(!Float.isNaN(v)&&v>0){if(out.length()>0)out.append(" / ");out.append(String.format(Locale.getDefault(),"%.1f",v)).append(suffix);}}
        return out.length()>0?out.toString():null;
    }
    private android.util.Size maxImage(android.util.Size[] values){
        android.util.Size best=null;
        if(values!=null)for(android.util.Size s:values)if(s!=null&&(best==null||(long)s.getWidth()*s.getHeight()>(long)best.getWidth()*best.getHeight()))best=s;
        return best;
    }
    private String resolution(android.util.Size s,boolean mp){
        if(s==null)return null;
        return s.getWidth()+" × "+s.getHeight()+(mp?String.format(Locale.getDefault()," · %.1f MP",(double)s.getWidth()*s.getHeight()/1000000.0):" px");
    }
    private String cameraFacing(Integer facing){
        if(facing==null)return tr("Orientación desconocida","Unknown facing");
        if(facing==android.hardware.camera2.CameraCharacteristics.LENS_FACING_FRONT)return tr("Frontal","Front");
        if(facing==android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK)return tr("Trasera","Rear");
        return tr("Externa u otra","External or other");
    }

    private boolean cameraHas(int[] values,int wanted){if(values!=null)for(int value:values)if(value==wanted)return true;return false;}
    private String cameraSupport(int[] values,int wanted){return values==null?null:cameraHas(values,wanted)?tr("Sí","Yes"):tr("No reportado","Not reported");}
    private String cameraFps(android.util.Range<Integer>[] ranges){
        if(ranges==null||ranges.length==0)return null;
        TreeSet<String> labels=new TreeSet<>();
        for(android.util.Range<Integer> r:ranges)if(r!=null)labels.add(r.getLower().equals(r.getUpper())?r.getUpper()+" FPS":r.getLower()+"–"+r.getUpper()+" FPS");
        return android.text.TextUtils.join(" · ",labels);
    }
    private String cameraExposure(long ns){
        double seconds=ns/1000000000.0;
        return seconds>=1?String.format(Locale.getDefault(),"%.2f s",seconds):seconds>0?String.format(Locale.getDefault(),"1/%.0f s",1/seconds):"—";
    }
    private android.util.Size cameraHighJpeg(StreamConfigurationMap map){
        if(map==null)return null;
        try{return maxImage(map.getHighResolutionOutputSizes(android.graphics.ImageFormat.JPEG));}catch(Exception e){return null;}
    }
    private android.util.Size cameraLarger(android.util.Size a,android.util.Size b){
        return a==null?b:b==null?a:(long)a.getWidth()*a.getHeight()>=(long)b.getWidth()*b.getHeight()?a:b;
    }
    private String cameraVideoModes(StreamConfigurationMap map){
        if(map==null)return null;
        try{
            android.util.Size[] sizes=map.getOutputSizes(android.media.MediaRecorder.class);
            if(sizes==null)return null;
            ArrayList<android.util.Size> sorted=new ArrayList<>(Arrays.asList(sizes));
            Collections.sort(sorted,(a,b)->Long.compare((long)b.getWidth()*b.getHeight(),(long)a.getWidth()*a.getHeight()));
            ArrayList<String> out=new ArrayList<>();
            for(android.util.Size z:sorted){
                if(z==null)continue;
                String label=resolution(z,false);
                try{long duration=map.getOutputMinFrameDuration(android.media.MediaRecorder.class,z);if(duration>0)label+=" · "+String.format(Locale.getDefault(),"~%.0f FPS",1000000000.0/duration);}catch(Exception ignored){}
                if(!out.contains(label))out.add(label);
                if(out.size()>=8)break;
            }
            return out.isEmpty()?null:android.text.TextUtils.join("\n",out);
        }catch(Exception e){return null;}
    }
    private String cameraSlowMotion(StreamConfigurationMap map){
        if(map==null)return null;
        try{ArrayList<String> out=new ArrayList<>();for(android.util.Size z:map.getHighSpeedVideoSizes()){String fps=cameraFps(map.getHighSpeedVideoFpsRangesFor(z));if(fps!=null)out.add(resolution(z,false)+" · "+fps);}return out.isEmpty()?null:android.text.TextUtils.join("\n",out);}catch(Exception e){return null;}
    }
    private String[] cameraExtra(CameraCharacteristics c,StreamConfigurationMap map){
        String[] extra=new String[13];
        try{
            android.util.Size high=cameraHighJpeg(map);
            if(Build.VERSION.SDK_INT>=31){
                android.util.Size sensor=c.get(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE_MAXIMUM_RESOLUTION);
                extra[0]=resolution(sensor,true);
                StreamConfigurationMap maximum=c.get(CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP_MAXIMUM_RESOLUTION);
                if(maximum!=null){high=cameraLarger(high,maxImage(maximum.getOutputSizes(android.graphics.ImageFormat.JPEG)));high=cameraLarger(high,cameraHighJpeg(maximum));}
            }
            extra[1]=resolution(high,true);
        }catch(Exception ignored){}
        android.util.SizeF physical=c.get(CameraCharacteristics.SENSOR_INFO_PHYSICAL_SIZE);
        if(physical!=null)extra[2]=String.format(Locale.getDefault(),"%.2f × %.2f mm",physical.getWidth(),physical.getHeight());
        extra[3]=cameraSupport(c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION),CameraMetadata.LENS_OPTICAL_STABILIZATION_MODE_ON);
        extra[4]=cameraSupport(c.get(CameraCharacteristics.CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES),CameraMetadata.CONTROL_VIDEO_STABILIZATION_MODE_ON);
        android.util.Range<Integer> iso=c.get(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE);if(iso!=null)extra[5]=iso.getLower()+"–"+iso.getUpper()+" ISO";
        android.util.Range<Long> exposure=c.get(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE);if(exposure!=null)extra[6]=cameraExposure(exposure.getLower())+" – "+cameraExposure(exposure.getUpper());
        Float zoom=c.get(CameraCharacteristics.SCALER_AVAILABLE_MAX_DIGITAL_ZOOM);if(zoom!=null&&zoom>0)extra[7]=String.format(Locale.getDefault(),"%.1f×",zoom);
        if(Build.VERSION.SDK_INT>=30){android.util.Range<Float> ratios=c.get(CameraCharacteristics.CONTROL_ZOOM_RATIO_RANGE);if(ratios!=null)extra[8]=String.format(Locale.getDefault(),"%.1f× – %.1f×",ratios.getLower(),ratios.getUpper());}
        extra[9]=cameraSupport(c.get(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES),CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_RAW);
        extra[10]=cameraFps(c.get(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES));
        extra[11]=cameraVideoModes(map);extra[12]=cameraSlowMotion(map);
        return extra;
    }

    private void cameraDetails(){
        detectedCameraFacts.clear();
        final LinearLayout panel=card();text(panel,tr("Cámaras detectadas","Detected cameras"),20,INK,true);
        final TextView loading=text(panel,tr("Consultando metadatos…","Reading metadata…"),14,MUTED,false);
        final int gen=generation;
        new Thread(()->{
            final ArrayList<String[]> rows=new ArrayList<>();
            try{
                android.hardware.camera2.CameraManager mgr=(android.hardware.camera2.CameraManager)getSystemService(CAMERA_SERVICE);
                if(mgr!=null){
                    LinkedHashSet<String> ids=new LinkedHashSet<>(Arrays.asList(mgr.getCameraIdList()));
                    Set<String> publicIds=new HashSet<>(ids);
                    if(Build.VERSION.SDK_INT>=29){for(String id:new ArrayList<>(ids))try{ids.addAll(mgr.getCameraCharacteristics(id).getPhysicalCameraIds());}catch(Exception ignored){}}
                    for(String id:ids){
                        try{
                            android.hardware.camera2.CameraCharacteristics c=mgr.getCameraCharacteristics(id);
                            Integer facing=c.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING);
                            android.util.Size pixels=c.get(android.hardware.camera2.CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE);
                            android.hardware.camera2.params.StreamConfigurationMap map=c.get(android.hardware.camera2.CameraCharacteristics.SCALER_STREAM_CONFIGURATION_MAP);
                            android.util.Size jpeg=map==null?null:maxImage(map.getOutputSizes(android.graphics.ImageFormat.JPEG));
                            android.util.Size video=map==null?null:maxImage(map.getOutputSizes(android.media.MediaRecorder.class));
                            Boolean flash=c.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE);
                            Float minFocus=c.get(android.hardware.camera2.CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE);
                            int[] modes=c.get(android.hardware.camera2.CameraCharacteristics.CONTROL_AF_AVAILABLE_MODES);
                            boolean af=false;if(modes!=null)for(int mode:modes)if(mode!=android.hardware.camera2.CameraMetadata.CONTROL_AF_MODE_OFF&&mode!=android.hardware.camera2.CameraMetadata.CONTROL_AF_MODE_EDOF)af=true;
                            String focus=modes==null?null:af?tr("Enfoque automático disponible","Autofocus available"):minFocus!=null&&minFocus==0f?tr("Enfoque fijo","Fixed focus"):tr("No se reporta enfoque automático","Autofocus not reported");
                            String kind=publicIds.contains(id)?tr("ID visible","Visible ID"):tr("ID físico asociado","Associated physical ID");
                            if(Build.VERSION.SDK_INT>=28&&!c.getPhysicalCameraIds().isEmpty())kind=tr("Cámara lógica (puede agrupar lentes)","Logical camera (may group lenses)");
                            String[] basic={cameraFacing(facing),id,kind,resolution(pixels,true),resolution(jpeg,true),cameraNumbers(c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_APERTURES),""),cameraNumbers(c.get(CameraCharacteristics.LENS_INFO_AVAILABLE_FOCAL_LENGTHS)," mm"),flash==null?null:flash?tr("Sí","Yes"):tr("No","No"),focus,resolution(video,false)};
                            String[] full=Arrays.copyOf(basic,23);
                            try{System.arraycopy(cameraExtra(c,map),0,full,10,13);}catch(Exception ignored){}
                            rows.add(full);
                        }catch(Exception e){rows.add(new String[]{tr("Cámara","Camera"),id,tr("Metadatos no disponibles","Metadata unavailable"),null,null,null,null,null,null,null});}
                    }
                }
            }catch(Exception ignored){}
            runOnUiThread(()->{
                if(gen!=generation||isFinishing())return;
                loading.setVisibility(View.GONE);
                if(rows.isEmpty()){text(panel,tr("No se pudieron consultar las cámaras en este dispositivo.","Could not query cameras on this device."),14,MUTED,false);showFact("camera");return;}
                Collections.sort(rows,(a,b)->{int c=a[0].compareTo(b[0]);return c!=0?c:a[1].compareTo(b[1]);});
                for(String[] r:rows){
                    String cameraName=tr("La cámara ","The ")+r[0]+tr(" (ID "," camera (ID ")+r[1]+")";
                    if(r[4]!=null)detectedCameraFacts.add(cameraName+tr(" de tu equipo reporta una salida JPEG de hasta "," on your device reports JPEG output up to ")+r[4]+tr(". No equivale necesariamente a su resolución publicitada.",". This need not equal its advertised resolution."));
                    if(r[5]!=null)detectedCameraFacts.add(cameraName+tr(" reporta una apertura de "," reports an aperture of ")+r[5]+tr(". Un número f menor representa una apertura relativa mayor.",". A smaller f-number means a larger relative aperture."));
                    if(r[9]!=null)detectedCameraFacts.add(cameraName+tr(" reporta un tamaño de salida de video de hasta "," reports video output size up to ")+r[9]+tr(". Esto no garantiza una velocidad de grabación concreta.",". This does not guarantee a particular recording frame rate."));
                    LinearLayout p=new LinearLayout(this);p.setOrientation(LinearLayout.VERTICAL);p.setPadding(dp(12),dp(12),dp(12),dp(12));p.setBackground(surface(blendColor(PANEL,BG,15),16));panel.addView(p,new LinearLayout.LayoutParams(-1,-2));space(panel,10);
                    text(p,r[0]+" · ID "+r[1],18,ACCENT,true);text(p,r[2],12,MUTED,false);space(p,10);
                    detail(p,tr("Matriz del sensor en modo normal","Sensor array in normal mode"),r[3]);
                    detail(p,tr("JPEG máximo en modo normal","Maximum normal-mode JPEG"),r[4]);
                    if(r.length>10){detail(p,tr("Sensor en modo de máxima resolución","Maximum-resolution sensor array"),r[10]);detail(p,tr("JPEG de alta resolución","High-resolution JPEG"),r[11]);}
                    detail(p,tr("Apertura (número f)","Aperture (f-number)"),r[5]);
                    detail(p,tr("Distancia focal real","Actual focal length"),r[6]);
                    detail(p,tr("Flash","Flash"),r[7]);
                    detail(p,tr("Enfoque","Focus"),r[8]);
                    detail(p,tr("Tamaño de salida de video máximo","Maximum video stream size"),r[9]);
                    if(r.length>10){
                        space(p,8);text(p,tr("Óptica y controles","Optics and controls"),16,ACCENT,true);
                        detail(p,tr("Tamaño físico del sensor","Physical sensor size"),r[12]);
                        detail(p,tr("Estabilización óptica (OIS)","Optical stabilization (OIS)"),r[13]);
                        detail(p,tr("Estabilización electrónica (EIS)","Electronic stabilization (EIS)"),r[14]);
                        detail(p,tr("Sensibilidad ISO","ISO sensitivity"),r[15]);
                        detail(p,tr("Tiempo de exposición","Exposure time"),r[16]);
                        detail(p,tr("Zoom digital máximo","Maximum digital zoom"),r[17]);
                        if(r[18]!=null)detail(p,tr("Rango de zoom","Zoom ratio range"),r[18]);
                        detail(p,tr("Captura RAW","RAW capture"),r[19]);
                        space(p,8);text(p,tr("Video y fotogramas","Video and frame rates"),16,ACCENT,true);
                        detail(p,tr("Rangos FPS de exposición automática","Auto-exposure FPS ranges"),r[20]);
                        detail(p,tr("Salidas de video (hasta 8 tamaños; FPS teóricos)","Video streams (up to 8 sizes; theoretical FPS)"),r[21]);
                        detail(p,tr("Modos de alta velocidad reportados","Reported high-speed modes"),r[22]);
                    }
                }
                text(panel,tr("Android puede ocultar lentes y modos de alta resolución. El agrupamiento de píxeles puede reducir los MP del modo normal respecto a la ficha comercial. Los FPS teóricos y tamaños de salida no garantizan grabación real. No se abre la cámara ni se toman fotografías.","Android may hide lenses and high-resolution modes. Pixel binning may reduce normal-mode MP compared with marketed specifications. Theoretical FPS and stream sizes do not guarantee recording. No camera is opened and no photos are taken."),12,MUTED,false);
                showFact("camera");
            });
        }).start();
    }

    private void specDetail(String key){
        String title="cpu".equals(key)?"CPU / GPU":"ram".equals(key)?"RAM":"storage".equals(key)?tr("Almacenamiento","Storage"):"battery".equals(key)?tr("Batería","Battery"):"display".equals(key)?tr("Pantalla","Display"):"camera".equals(key)?tr("Cámaras","Cameras"):tr("Sistema","System");
        base("spec_detail",title,tr("Información detallada del dispositivo.","Detailed device information."));
        lastDetail=key;
        switch(key){
            case "system": {
        LinearLayout system=card();text(system,tr("Sistema","System"),21,ACCENT,true);
        detail(system,tr("Fabricante y modelo","Manufacturer and model"),Build.MANUFACTURER+" "+Build.MODEL);
        detail(system,"Android",Build.VERSION.RELEASE+" · API "+Build.VERSION.SDK_INT);
        detail(system,tr("Parche de seguridad","Security patch"),Build.VERSION.SECURITY_PATCH);
        detail(system,tr("Compilación","Build"),Build.DISPLAY);
                break;
            }
            case "cpu": {
        LinearLayout cpu=card();text(cpu,"CPU / GPU",21,ACCENT,true);
        String soc=null;
        if(Build.VERSION.SDK_INT>=31&&!Build.UNKNOWN.equalsIgnoreCase(Build.SOC_MODEL))soc=Build.SOC_MODEL;
        detail(cpu,tr("Procesador","Processor"),socName());detail(cpu,tr("Código del chip","Chip identifier"),rawSoc());
        if(Build.VERSION.SDK_INT>=31)detail(cpu,tr("Fabricante del chip","Chip manufacturer"),Build.SOC_MANUFACTURER);
        if(rawSoc()!=null&&!rawSoc().equalsIgnoreCase(Build.HARDWARE))detail(cpu,tr("Identificador de hardware","Hardware identifier"),Build.HARDWARE);
        detail(cpu,tr("Núcleos disponibles para la app","Cores available to app"),String.valueOf(Runtime.getRuntime().availableProcessors()));
        detail(cpu,tr("ABI del sistema Android","Android system ABIs"),android.text.TextUtils.join(", ",Build.SUPPORTED_ABIS));
        ActivityManager mgr=(ActivityManager)getSystemService(ACTIVITY_SERVICE);
        detail(cpu,tr("OpenGL ES compatible (sistema)","Supported OpenGL ES (system)"),mgr.getDeviceConfigurationInfo().getGlEsVersion());
        final int gen=generation;
        final TextView extra=text(cpu,tr("Consultando frecuencias y GPU…","Reading frequencies and GPU…"),14,MUTED,false);
        new Thread(()->{String frequencies=cpuFrequencies();String[] gpu=gpuDetails();runOnUiThread(()->{if(gen!=generation||isFinishing())return;extra.setText("");extra.setVisibility(View.GONE);detail(cpu,tr("Frecuencias máximas por grupo","Maximum frequencies by group"),frequencies);detail(cpu,tr("Renderizador GPU","GPU renderer"),gpu[0]);detail(cpu,tr("Versión del controlador OpenGL","OpenGL driver version"),gpu[1]);});}).start();
                break;
            }
            case "ram": {
        ActivityManager mgr=(ActivityManager)getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();mgr.getMemoryInfo(m);
        LinearLayout ram=card();text(ram,"RAM",21,ACCENT,true);detail(ram,tr("Total utilizable por Android","Total usable by Android"),bytes(m.totalMem));detail(ram,tr("En uso estimado","Estimated in use"),bytes(Math.max(0,m.totalMem-m.availMem)));detail(ram,tr("Disponible","Available"),bytes(m.availMem));
                break;
            }
            case "storage": {
        StatFs disk=new StatFs(Environment.getDataDirectory().getPath());LinearLayout storage=card();text(storage,tr("Almacenamiento interno","Internal storage"),21,ACCENT,true);detail(storage,tr("Partición de datos","Data partition"),bytes(disk.getTotalBytes()));detail(storage,tr("Ocupado o reservado","Used or reserved"),bytes(disk.getTotalBytes()-disk.getAvailableBytes()));detail(storage,tr("Libre","Free"),bytes(disk.getAvailableBytes()));
                break;
            }
            case "battery": {
        LinearLayout battery=card();text(battery,tr("Batería","Battery"),21,ACCENT,true);
        Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if(b!=null){detail(battery,tr("Estado de salud reportado","Reported battery health"),batteryHealth(b.getIntExtra(BatteryManager.EXTRA_HEALTH,BatteryManager.BATTERY_HEALTH_UNKNOWN)));int level=b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b.getIntExtra(BatteryManager.EXTRA_SCALE,-1),temp=b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE),volts=b.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1);detail(battery,tr("Carga","Charge"),level>=0&&scale>0?pct(level,scale)+" %":null);detail(battery,tr("Temperatura","Temperature"),temp==Integer.MIN_VALUE?null:String.format(Locale.US,"%.1f °C",temp/10.0));detail(battery,tr("Voltaje","Voltage"),volts>0?String.format(Locale.US,"%.2f V",volts/1000.0):null);
            if(Build.VERSION.SDK_INT>=34){int cycles=b.getIntExtra(BatteryManager.EXTRA_CYCLE_COUNT,-1);detail(battery,tr("Ciclos reportados","Reported cycles"),cycles>=0?String.valueOf(cycles):null);}
        }
        batteryWear(battery);
        BatteryManager bm=(BatteryManager)getSystemService(BATTERY_SERVICE);
        int current=bm==null?Integer.MIN_VALUE:bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW);
        detail(battery,tr("Corriente instantánea (+ carga / − descarga)","Instant current (+ charging / − discharging)"),current==Integer.MIN_VALUE?null:String.format(Locale.US,"%.0f mA",current/1000.0));
                break;
            }
            case "camera": {cameraDetails();break;}
            case "display": {
        LinearLayout display=card();text(display,tr("Pantalla","Display"),21,ACCENT,true);
        android.view.Display d=getWindowManager().getDefaultDisplay();
        android.view.Display.Mode mode=d.getMode();
        detail(display,tr("Resolución del modo activo","Active mode resolution"),mode.getPhysicalWidth()+" × "+mode.getPhysicalHeight()+" px");
        detail(display,tr("Frecuencia actual","Current refresh rate"),formatRefresh(d.getRefreshRate()));
        SortedSet<Float> allRates=displayRates(d,false),activeRates=displayRates(d,true);
        detail(display,tr("Frecuencias compatibles","Supported refresh rates"),formatRefreshRates(allRates));
        detail(display,tr("Frecuencia máxima detectada","Maximum detected refresh rate"),allRates.isEmpty()?tr("No disponible","Unavailable"):formatRefresh(allRates.last()));
        if(!allRates.equals(activeRates))detail(display,tr("Frecuencias a la resolución actual","Rates at current resolution"),formatRefreshRates(activeRates));
        detail(display,tr("Densidad lógica","Logical density"),getResources().getDisplayMetrics().densityDpi+" dpi");
        text(display,tr("Modos informados por Android. Algunas frecuencias adaptativas del panel pueden no estar expuestas a las aplicaciones.","Modes reported by Android. Some adaptive panel refresh rates may not be exposed to apps."),13,MUTED,false);
                break;
            }
            default: specs();return;
        }
        if("ram".equals(key))button(body,tr("Liberar RAM","Free RAM"),()->ram());
        if("storage".equals(key))button(body,tr("Liberar espacio","Free storage"),()->clean());
        if("battery".equals(key))button(body,tr("Ajustes de batería","Battery settings"),()->open(Settings.ACTION_BATTERY_SAVER_SETTINGS,Settings.ACTION_SETTINGS));
        button(body,tr("Actualizar información","Refresh information"),()->specDetail(key));
        if("battery".equals(key))showTips("battery");
        if(!"camera".equals(key))showFact(key);
    }



    private final Handler monitorHandler=new Handler(Looper.getMainLooper());
    private Runnable monitorTick;
    private boolean activeActivity=false;
    private final ArrayList<Float> ramHistory=new ArrayList<>();
    private final ArrayList<Float> tempHistory=new ArrayList<>();
    private void stopMonitor(){if(monitorTick!=null){monitorHandler.removeCallbacks(monitorTick);monitorTick=null;}}
    private void recordPoint(ArrayList<Float> list,float value){list.add(value);if(list.size()>60)list.remove(0);}
    private final class Trend extends View{
        final ArrayList<Float> points;final float max;final int lineColor;
        Trend(ArrayList<Float> p,float m,int c){super(MainActivity.this);points=p;max=m;lineColor=c;}
        @Override protected void onDraw(android.graphics.Canvas c){
            super.onDraw(c);float left=dp(6),right=getWidth()-dp(6),top=dp(8),bottom=getHeight()-dp(8);
            android.graphics.Paint p=new android.graphics.Paint(3);p.setColor(blendColor(PANEL,INK,12));p.setStrokeWidth(dp(1));
            for(int i=0;i<=4;i++){float y=top+(bottom-top)*i/4f;c.drawLine(left,y,right,y,p);}
            p.setColor(lineColor);p.setStrokeWidth(dp(2));p.setStyle(android.graphics.Paint.Style.STROKE);p.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            android.graphics.Path path=new android.graphics.Path();boolean started=false;
            for(int i=0;i<points.size();i++){float val=points.get(i);if(Float.isNaN(val)){started=false;continue;}float x=left+(right-left)*i/59f,y=bottom-(bottom-top)*Math.max(0,Math.min(1,val/max));if(started)path.lineTo(x,y);else{path.moveTo(x,y);started=true;}}
            c.drawPath(path,p);
        }
    }
    private void liveMonitor(){
        base("monitor",tr("Monitor en vivo","Live monitor"),tr("Lecturas mientras esta pantalla está visible.","Readings while this screen is visible."));
        LinearLayout p=card();text(p,"RAM",17,MUTED,true);TextView ram=text(p,"—",27,ACCENT,true);
        Trend ramChart=new Trend(ramHistory,100,ACCENT);if(!liteMode())p.addView(ramChart,new LinearLayout.LayoutParams(-1,dp(95)));
        if(!liteMode())text(p,tr("Historial de hasta 60 muestras · escala 0–100%","Up to 60 samples · 0–100% scale"),12,MUTED,false);
        p=card();text(p,tr("Batería","Battery"),17,MUTED,true);TextView battery=text(p,"—",25,INK,true);
        TextView temperature=text(p,"—",16,INK,false);Trend tempChart=new Trend(tempHistory,60,0xffefa66b);if(!liteMode())p.addView(tempChart,new LinearLayout.LayoutParams(-1,dp(95)));
        if(!liteMode())text(p,tr("Temperatura de batería · escala 0–60 °C (gráfico)","Battery temperature · 0–60 °C chart scale"),12,MUTED,false);
        TextView charging=text(p,"—",14,MUTED,false);
        p=card();text(p,tr("Almacenamiento libre","Free storage"),16,MUTED,true);TextView disk=text(p,"—",22,INK,true);
        text(body,liteMode()?tr("Modo ligero: actualización cada 5 segundos, sin gráficos.","Lite mode: updates every 5 seconds, no charts."):tr("Se actualiza cada 2 segundos. Las muestras se conservan solo en memoria durante la sesión. No mide temperatura de CPU.","Updates every 2 seconds. Samples stay in memory during the session only. Does not measure CPU temperature."),13,MUTED,false);
        if(!liteMode())button(body,tr("Borrar gráfico","Clear graph"),()->{ramHistory.clear();tempHistory.clear();ramChart.invalidate();tempChart.invalidate();});
        final int gen=generation;
        monitorTick=new Runnable(){public void run(){
            if(gen!=generation||!activeActivity||isFinishing())return;
            ActivityManager.MemoryInfo m=memory();int used=pct(Math.max(0,m.totalMem-m.availMem),m.totalMem);
            ram.setText(used+"% · "+bytes(m.availMem)+tr(" libres"," free"));if(!liteMode()){recordPoint(ramHistory,used);ramChart.invalidate();}
            Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int lv=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_SCALE,-1),temp=b==null?Integer.MIN_VALUE:b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
            battery.setText(lv>=0&&scale>0?pct(lv,scale)+"%":"—");float t=temp==Integer.MIN_VALUE?Float.NaN:temp/10f;if(!liteMode()){recordPoint(tempHistory,t);tempChart.invalidate();}
            temperature.setText(Float.isNaN(t)?tr("Temperatura no disponible","Temperature unavailable"):String.format(Locale.getDefault(),"%.1f °C",t));
            charging.setText(b!=null&&b.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)>0?tr("Cargador conectado","Charger connected"):tr("Sin cargador","Unplugged"));
            disk.setText(bytes(availableDisk()));monitorHandler.postDelayed(this,liteMode()?5000:2000);
        }};
        if(activeActivity)monitorTick.run();
    }
    private void diagnostics(){
        base("diagnostics",tr("Diagnóstico","Diagnostics"),tr("Pruebas manuales y lecturas del hardware.","Manual tests and hardware readings."));
        LinearLayout p=card();actionTile(p,"display",tr("Colores de pantalla","Screen colors"),tr("Detecta visualmente píxeles defectuosos","Visually check for defective pixels"),()->screenTest());
        actionTile(p,"display",tr("Pantalla táctil","Touch screen"),tr("Dibuja para comprobar las zonas táctiles","Draw to check touch areas"),()->touchTest());
        actionTile(p,"system",tr("Sonido","Sound"),tr("Tono breve de prueba · volumen actual","Short test tone · current volume"),()->testSound());
        actionTile(p,"system",tr("Respuesta háptica","Haptic feedback"),tr("Prueba manual de respuesta táctil","Manual feedback test"),()->{boolean result=body.performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);toast(result?tr("Solicitud háptica enviada","Haptic request sent"):tr("Respuesta háptica no disponible o desactivada","Haptic feedback unavailable or disabled"));});
        actionTile(p,"system",tr("Sensores","Sensors"),tr("Inventario reportado por Android","Inventory reported by Android"),()->sensors());
        text(body,tr("Los tests requieren tu observación. Pulse no puede certificar que un componente esté en perfecto estado.","Tests require your observation. Pulse cannot certify that a component is in perfect condition."),13,MUTED,false);
    }
    private void screenTest(){
        base("screenTest",tr("Prueba de colores","Color test"),tr("Busca puntos, manchas o líneas anormales.","Look for unusual dots, spots or lines."));
        final int[] colors={Color.RED,Color.GREEN,Color.BLUE,Color.WHITE,Color.BLACK};
        final String[] names={tr("Rojo","Red"),tr("Verde","Green"),tr("Azul","Blue"),tr("Blanco","White"),tr("Negro","Black")};final int[] index={0};
        TextView sample=new TextView(this);sample.setGravity(android.view.Gravity.CENTER);sample.setTextColor(Color.WHITE);sample.setText(names[0]);sample.setBackgroundColor(colors[0]);body.addView(sample,new LinearLayout.LayoutParams(-1,dp(330)));
        Runnable next=()->{index[0]=(index[0]+1)%colors.length;sample.setBackgroundColor(colors[index[0]]);sample.setTextColor(index[0]==3||index[0]==1?Color.BLACK:Color.WHITE);sample.setText(names[index[0]]);};
        sample.setOnClickListener(v->next.run());button(body,tr("Siguiente color","Next color"),next);
        text(body,tr("Esta prueba muestra un área de color, no cubre las barras del sistema.","This test displays a colored area, not the system bars."),12,MUTED,false);
    }
    private final class TouchGrid extends View{
        final boolean[][] seen=new boolean[8][5];int count=0;TextView status;
        TouchGrid(TextView s){super(MainActivity.this);status=s;setContentDescription(tr("Cuadrícula táctil","Touch grid"));}
        @Override protected void onDraw(android.graphics.Canvas c){super.onDraw(c);android.graphics.Paint p=new android.graphics.Paint(3);float w=getWidth()/5f,h=getHeight()/8f;for(int r=0;r<8;r++)for(int col=0;col<5;col++){p.setColor(seen[r][col]?ACCENT:blendColor(PANEL,INK,12));c.drawRect(col*w+dp(2),r*h+dp(2),(col+1)*w-dp(2),(r+1)*h-dp(2),p);}}
        @Override public boolean onTouchEvent(android.view.MotionEvent e){if(e.getActionMasked()==android.view.MotionEvent.ACTION_CANCEL)return true;
            getParent().requestDisallowInterceptTouchEvent(true);for(int i=0;i<e.getPointerCount();i++){int col=(int)(e.getX(i)*5/Math.max(1,getWidth())),r=(int)(e.getY(i)*8/Math.max(1,getHeight()));if(r>=0&&r<8&&col>=0&&col<5&&!seen[r][col]){seen[r][col]=true;count++;}}status.setText(count+"/40 "+tr("zonas tocadas","areas touched"));invalidate();if(e.getActionMasked()==android.view.MotionEvent.ACTION_UP){getParent().requestDisallowInterceptTouchEvent(false);performClick();}return true;}
        @Override public boolean performClick(){super.performClick();return true;}
    }
    private void touchTest(){
        base("touchTest",tr("Prueba táctil","Touch test"),tr("Desliza por toda la cuadrícula.","Swipe across the grid."));
        TextView status=text(body,"0/40 "+tr("zonas tocadas","areas touched"),18,ACCENT,true);
        TouchGrid grid=new TouchGrid(status);body.addView(grid,new LinearLayout.LayoutParams(-1,dp(360)));button(body,tr("Reiniciar prueba","Reset test"),()->touchTest());
        text(body,tr("Una zona sin marcar puede deberse a que no se tocó; no confirma una avería.","An unmarked area may simply not have been touched; it does not confirm a fault."),13,MUTED,false);
    }
    private android.media.ToneGenerator testTone;
    private void stopTone(){if(testTone!=null){try{testTone.release();}catch(Exception ignored){}testTone=null;}}
    private void testSound(){try{stopTone();testTone=new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC,35);testTone.startTone(android.media.ToneGenerator.TONE_PROP_BEEP,450);monitorHandler.postDelayed(()->stopTone(),650);}catch(Exception e){stopTone();toast(tr("No se pudo reproducir el tono","Could not play tone"));}}
    private void sensors(){
        base("sensors",tr("Sensores","Sensors"),tr("Sensores que Android expone a Pulse.","Sensors exposed to Pulse by Android."));
        android.hardware.SensorManager manager=(android.hardware.SensorManager)getSystemService(SENSOR_SERVICE);if(manager==null)return;
        List<android.hardware.Sensor> sensors=manager.getSensorList(android.hardware.Sensor.TYPE_ALL);text(body,sensors.size()+tr(" sensores reportados"," reported sensors"),16,ACCENT,true);
        for(android.hardware.Sensor sensor:sensors){LinearLayout p=card();text(p,sensor.getName(),16,INK,true);text(p,sensor.getVendor()+" · "+sensor.getStringType(),12,MUTED,false);}
        text(body,tr("La presencia en esta lista no confirma que el sensor funcione correctamente.","Being listed does not confirm that the sensor works correctly."),12,MUTED,false);
    }
    private void customProfile(){
        base("customProfile",tr("Perfil personalizado","Custom profile"),tr("Elige ajustes concretos y comprueba el resultado.","Choose specific settings and verify the result."));
        profileStatus(false);
        android.content.SharedPreferences prefs=getPreferences(MODE_PRIVATE);
        LinearLayout p=card();TextView brightness=text(p,tr("Brillo: ","Brightness: ")+prefs.getInt("custom_brightness",50)+"%",17,INK,true);
        SeekBar slider=new SeekBar(this);slider.setMax(90);slider.setProgress(prefs.getInt("custom_brightness",50)-10);p.addView(slider,new LinearLayout.LayoutParams(-1,-2));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int v,boolean u){brightness.setText(tr("Brillo: ","Brightness: ")+(v+10)+"%");}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
        text(p,tr("Apagado de pantalla","Screen timeout"),16,INK,true);
        final int[] seconds={15,30,60,120,300};String[] choices={"15 s","30 s","60 s","2 min","5 min"};
        Spinner timeout=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);timeout.setAdapter(adapter);p.addView(timeout,new LinearLayout.LayoutParams(-1,dp(48)));
        int prior=prefs.getInt("custom_timeout",60);for(int i=0;i<seconds.length;i++)if(seconds[i]==prior)timeout.setSelection(i);
        CheckBox sync=new CheckBox(this);sync.setText(tr("Pausar sincronización (puede retrasar actualizaciones)","Pause sync (may delay updates)"));sync.setTextColor(INK);sync.setChecked(prefs.getBoolean("custom_sync",false));p.addView(sync);
        primary(p,tr("Guardar y aplicar","Save and apply"),()->{prefs.edit().putInt("custom_brightness",slider.getProgress()+10).putInt("custom_timeout",seconds[timeout.getSelectedItemPosition()]).putBoolean("custom_sync",sync.isChecked()).apply();beginProfile("custom",true,sync.isChecked());});
        text(body,tr("Equilibrio restaura los valores guardados antes del primer cambio. El brillo personalizado desactiva el ajuste automático hasta restaurarlo.","Balanced restores settings saved before the first change. Custom brightness disables automatic brightness until restored."),13,MUTED,false);
    }
    private String editionName(){return AdvancedClient.supported()?"Advanced":"Standard";}
    private void aboutPulse(){
        base("about",tr("Acerca de Pulse","About Pulse"),"Pulse "+editionName()+" · v1.0 RC 9");
        LinearLayout p=card();text(p,tr("Diagnóstico y mantenimiento de Android","Android diagnostics and maintenance"),19,INK,true);
        text(p,AdvancedClient.supported()?tr("Antes Galaxy Optimizer. Advanced: Android 7 o superior; Shizuku opcional.","Formerly Galaxy Optimizer. Advanced: Android 7 or later; optional Shizuku."):tr("Antes Galaxy Optimizer. Standard: Android 6 o superior; sin Shizuku.","Formerly Galaxy Optimizer. Standard: Android 6 or later; no Shizuku."),14,MUTED,false);
        text(p,tr("Desarrollada con ChatGPT (GPT-6.2 by OpenAI).","Developed with ChatGPT (GPT-6.2 by OpenAI)."),13,MUTED,false);
        p=card();text(p,tr("Privacidad","Privacy"),17,INK,true);
        text(p,tr("Pulse no solicita acceso a internet. Las preferencias y mediciones se almacenan localmente. Los archivos elegidos se consultan con autorización; solo se borran tras confirmar. Los permisos de uso y ajustes son opcionales. No se toman fotografías.","Pulse does not request internet access. Preferences and measurements are stored locally. Selected files are accessed with authorization; deletion requires confirmation. Usage and settings permissions are optional. No photos are taken."),14,MUTED,false);
        p=card();text(p,tr("Estado de desarrollo","Development status"),17,INK,true);
        text(p,tr("Release Candidate: requiere pruebas físicas y firma permanente antes de considerarse estable.","Release Candidate: physical testing and permanent signing are required before stable release."),14,MUTED,false);
    }


    private boolean liteMode(){return getPreferences(MODE_PRIVATE).getBoolean("lite_mode",false);}
    private void liteSettings(){
        base("lite",tr("Modo ligero","Lite mode"),tr("Reduce el trabajo visual de Pulse, sin quitar herramientas.","Reduce Pulse's visual workload without removing tools."));
        LinearLayout p=card();
        CheckBox enabled=new CheckBox(this);enabled.setText(tr("Activar modo ligero","Enable Lite mode"));enabled.setTextColor(INK);enabled.setChecked(liteMode());p.addView(enabled);
        text(p,tr("Monitor cada 5 segundos, sin dibujar gráficos en vivo ni datos curiosos. Las funciones de mantenimiento, perfiles y batería siguen disponibles.","Monitor every 5 seconds, without live chart drawing or fun facts. Maintenance, profiles and battery tools remain available."),14,MUTED,false);
        enabled.setOnCheckedChangeListener((v,checked)->getPreferences(MODE_PRIVATE).edit().putBoolean("lite_mode",checked).apply());
        text(body,tr("Pulse no añade servicios permanentes en segundo plano en ninguno de los modos.","Pulse adds no permanent background services in either mode."),13,MUTED,false);
    }
    private String thermalLabel(int status){
        switch(status){
            case 0:return tr("Sin limitación reportada","No throttling reported");
            case 1:return tr("Leve","Light");
            case 2:return tr("Moderada","Moderate");
            case 3:return tr("Severa","Severe");
            case 4:return tr("Crítica","Critical");
            case 5:return tr("Emergencia","Emergency");
            case 6:return tr("Apagado térmico","Thermal shutdown");
            default:return tr("No disponible","Unavailable");
        }
    }
    private int thermalStatus(){
        if(Build.VERSION.SDK_INT>=29){try{android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);if(pm!=null)return pm.getCurrentThermalStatus();}catch(Exception ignored){}}
        return -1;
    }
    private void smartOptimize(){
        base("smart",tr("Optimización inteligente","Smart Optimize"),tr("Diagnóstico local según las lecturas actuales. No cambia ajustes automáticamente.","Local diagnosis based on current readings. No automatic settings changes."));
        ActivityManager.MemoryInfo mem=memory();StatFs disk=new StatFs(Environment.getDataDirectory().getPath());
        long free=disk.getAvailableBytes(),total=disk.getTotalBytes();boolean lowDisk=total>0&&free<total/10;
        LinearLayout p=card();text(p,tr("Memoria","Memory"),18,INK,true);
        text(p,bytes(mem.availMem)+tr(" disponibles"," available"),22,ACCENT,true);
        text(p,mem.lowMemory?tr("Android informa presión de memoria. Revisa las apps que no utilizas.","Android reports low memory. Review apps you are not using."):tr("Android no informa presión de memoria. No es necesario cerrar procesos por rutina.","Android does not report low memory. Routine process cleanup is unnecessary."),14,MUTED,false);
        if(mem.lowMemory)button(p,tr("Revisar RAM","Review RAM"),()->ram());
        p=card();text(p,tr("Almacenamiento","Storage"),18,INK,true);text(p,bytes(free)+tr(" libres"," free")+" · "+pct(free,total)+"%",22,ACCENT,true);
        text(p,lowDisk?tr("Queda menos del 10% en la partición de datos. Revisa archivos y aplicaciones grandes.","Less than 10% remains in the data partition. Review large files and apps."):tr("No se detecta poco espacio según el umbral orientativo del 10%. No se han analizado tus archivos.","No low-space indication using the advisory 10% threshold. Your files have not been scanned."),14,MUTED,false);
        button(p,tr("Revisar archivos","Review files"),()->clean());
        Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int temp=b==null?Integer.MIN_VALUE:b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
        int level=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
        p=card();text(p,tr("Batería y temperatura","Battery and temperature"),18,INK,true);
        text(p,(level>=0&&scale>0?pct(level,scale)+"%":"—")+" · "+(temp==Integer.MIN_VALUE?"—":String.format(Locale.getDefault(),"%.1f °C",temp/10.0)),22,ACCENT,true);
        int thermal=thermalStatus();text(p,tr("Estado térmico de Android: ","Android thermal status: ")+thermalLabel(thermal),14,INK,false);
        if(thermal>=2||temp>=420)text(p,tr("Considera reducir la carga de trabajo y dejar enfriar el equipo. La temperatura mostrada es de la batería, no de CPU.","Consider reducing workload and allowing the device to cool. The displayed temperature is battery temperature, not CPU."),14,MUTED,false);
        else text(p,tr("Las lecturas son instantáneas y no certifican la salud de los componentes.","Readings are snapshots and do not certify component health."),14,MUTED,false);
        button(p,tr("Monitor de carga","Charging monitor"),()->chargingMonitor());
        p=card();text(p,tr("Configuración de energía","Power settings"),18,INK,true);
        android.os.PowerManager pm=(android.os.PowerManager)getSystemService(POWER_SERVICE);
        if(pm!=null)text(p,tr("Ahorro de batería: ","Battery saver: ")+(pm.isPowerSaveMode()?tr("Activado","On"):tr("Desactivado","Off")),14,INK,false);
        if(level>=0&&scale>0&&pct(level,scale)<=20&&pm!=null&&!pm.isPowerSaveMode())text(p,tr("Carga baja: puedes activar el ahorro de batería si lo necesitas.","Low charge: you can enable battery saver if needed."),14,MUTED,false);
        button(p,tr("Ajustes de batería","Battery settings"),()->open(Settings.ACTION_BATTERY_SAVER_SETTINGS,Settings.ACTION_SETTINGS));
        button(body,tr("Actualizar diagnóstico","Refresh diagnosis"),()->smartOptimize());
    }
    private void protectedAppsScreen(){
        base("protected",tr("Aplicaciones protegidas","Protected apps"),tr("Pulse excluye estas aplicaciones de sus propias solicitudes de cierre, incluso en perfiles y widgets.","Pulse excludes these apps from its own cleanup requests, including profiles and widgets."));
        Set<String> chosen=new HashSet<>(OptimizerWidget.protectedApps(this));PackageManager pm=getPackageManager();
        LinearLayout p=card();TextView count=text(p,chosen.size()+tr(" protegidas"," protected"),20,ACCENT,true);
        text(p,tr("Los cambios se guardan al marcar o desmarcar. Las apps del sistema se excluyen de la limpieza de forma independiente. Esto no impide que Android cierre procesos por su cuenta.","Changes are saved when checked or unchecked. System apps are separately excluded from cleanup. This does not prevent Android from closing processes on its own."),13,MUTED,false);
        List<ApplicationInfo> all=userApps();
        if(all.isEmpty())text(body,tr("No hay aplicaciones visibles para seleccionar.","No visible apps to select."),14,MUTED,false);
        for(ApplicationInfo a:all){CheckBox cb=new CheckBox(this);cb.setText(a.loadLabel(pm)+"\n"+a.packageName);cb.setTextColor(INK);cb.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));cb.setPadding(dp(4),dp(6),dp(4),dp(6));cb.setChecked(chosen.contains(a.packageName));body.addView(cb);
            cb.setOnCheckedChangeListener((v,checked)->{if(checked)chosen.add(a.packageName);else chosen.remove(a.packageName);OptimizerWidget.saveProtected(this,chosen);count.setText(chosen.size()+tr(" protegidas"," protected"));});
        }
    }
    private void restoreCenter(){
        base("restore",tr("Centro de restauración","Restore center"),tr("Recupera los ajustes que Pulse guardó antes de modificarlos.","Recover the settings Pulse saved before changing them."));
        android.content.SharedPreferences prefs=getPreferences(MODE_PRIVATE);
        boolean display=prefs.contains("original_brightness"),sync=prefs.contains("original_sync");
        LinearLayout p=card();text(p,tr("Copia de ajustes anteriores","Saved prior settings"),18,INK,true);
        if(display){
            int mode=prefs.getInt("original_brightness_mode",0);text(p,tr("Brillo: ","Brightness: ")+(mode==1?tr("Automático","Automatic"):Math.round(prefs.getInt("original_brightness",128)*100f/255)+"%"),15,INK,false);
            text(p,tr("Apagado de pantalla: ","Screen timeout: ")+prefs.getInt("original_timeout",30000)/1000+" s",15,INK,false);
        }else text(p,tr("Pantalla: sin copia guardada","Display: no saved settings"),14,MUTED,false);
        text(p,tr("Sincronización: ","Auto-sync: ")+(sync?(prefs.getBoolean("original_sync",true)?tr("Activada","On"):tr("Desactivada","Off")):tr("Sin copia guardada","No saved setting")),14,MUTED,false);
        if(display||sync)primary(p,tr("Restaurar ajustes guardados","Restore saved settings"),()->new AlertDialog.Builder(this).setTitle(tr("¿Restaurar ajustes?","Restore settings?")).setMessage(tr("Se volverá a Equilibrio y se intentarán restaurar los valores guardados, incluidos los que hayas cambiado manualmente después. No se restauran archivos ni procesos cerrados.","Balanced will be selected and saved settings will be restored where possible, including settings you may have manually changed since. Files and closed processes are not restored.")).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Restaurar","Restore"),(d,w)->beginProfile("equilibrio",true,false)).show());
        else text(p,tr("No hay cambios guardados que restaurar.","No saved changes to restore."),14,MUTED,false);
        if(AdvancedClient.supported())button(body,tr("Restauración avanzada","Advanced restore"),()->advancedRestoreScreen());
        else if(!advancedPrefs().getAll().isEmpty())text(body,tr("Hay respaldos de Advanced. Instala Advanced con la misma firma para restaurarlos; no borres los datos de Pulse.","Advanced backups exist. Install Advanced with the same signing key to restore them; do not clear Pulse data."),14,INK,true);
        button(body,tr("Actualizar estado","Refresh status"),()->restoreCenter());
    }
    private void chargingMonitor(){
        base("charging",tr("Monitor de carga","Charging monitor"),tr("Lecturas de batería mientras esta pantalla está visible.","Battery readings while this screen is visible."));
        LinearLayout p=card();TextView level=text(p,"—",27,ACCENT,true);TextView state=text(p,"—",14,MUTED,false);
        p=card();text(p,tr("Corriente neta de batería","Net battery current"),16,INK,true);TextView current=text(p,"—",24,ACCENT,true);TextView average=text(p,"—",14,MUTED,false);
        p=card();text(p,tr("Voltaje y potencia estimada","Voltage and estimated power"),16,INK,true);TextView voltage=text(p,"—",20,INK,true);TextView watts=text(p,"—",24,ACCENT,true);
        p=card();text(p,tr("Temperatura y estado térmico","Temperature and thermal status"),16,INK,true);TextView temp=text(p,"—",20,INK,true);TextView thermal=text(p,"—",14,MUTED,false);
        text(body,tr("La corriente positiva entra en la batería; la negativa sale. La potencia neta estimada (V × A) no es la potencia del cargador. Algunos sensores no están disponibles o reportan valores imprecisos.","Positive current enters the battery; negative current leaves it. Estimated net battery power (V × A) is not charger power. Some sensors are unavailable or inaccurate."),13,MUTED,false);
        final int gen=generation;
        monitorTick=new Runnable(){public void run(){
            if(gen!=generation||!activeActivity||isFinishing())return;
            Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));BatteryManager bm=(BatteryManager)getSystemService(BATTERY_SERVICE);
            int lv=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_SCALE,-1),mv=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_VOLTAGE,-1),t=b==null?Integer.MIN_VALUE:b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
            long ua=bm==null?Long.MIN_VALUE:bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW),avg=bm==null?Long.MIN_VALUE:bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE);
            boolean valid=ua>=-20000000L&&ua<=20000000L,avgValid=avg>=-20000000L&&avg<=20000000L;
            level.setText(lv>=0&&scale>0?pct(lv,scale)+"%":"—");state.setText(b!=null&&b.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)>0?tr("Cargador conectado","Charger connected"):tr("Sin cargador","Unplugged"));
            current.setText(valid?String.format(Locale.getDefault(),"%+.0f mA",ua/1000.0):tr("No disponible","Unavailable"));
            average.setText(tr("Promedio: ","Average: ")+(avgValid?String.format(Locale.getDefault(),"%+.0f mA",avg/1000.0):"—"));
            voltage.setText(mv>0?String.format(Locale.getDefault(),"%.2f V",mv/1000.0):"—");watts.setText(valid&&mv>0?String.format(Locale.getDefault(),"%+.2f W",ua*mv/1000000000.0):"—");
            temp.setText(t!=Integer.MIN_VALUE?String.format(Locale.getDefault(),"%.1f °C",t/10.0):"—");thermal.setText(thermalLabel(thermalStatus()));monitorHandler.postDelayed(this,liteMode()?5000:2000);
        }};
        if(activeActivity)monitorTick.run();
    }


    private static final String[] ANIMATION_KEYS={"window_animation_scale","transition_animation_scale","animator_duration_scale"};
    private boolean advancedBusy=false,benchmarkBusy=false;
    private android.content.SharedPreferences advancedPrefs(){return getSharedPreferences("advanced_restore",MODE_PRIVATE);}
    private boolean advancedOwner(){return android.os.Process.myUid()/100000==0;}
    private String advancedState(){
        if(!AdvancedClient.supported())return "Standard";
        if(!advancedOwner())return tr("Solo usuario principal","Primary user only");
        if(!AdvancedClient.available())return tr("Shizuku v13+ no conectado","Shizuku v13+ not connected");
        return AdvancedClient.granted()?tr("Conectado y autorizado","Connected and authorized"):tr("Conectado · falta autorización","Connected · authorization required");
    }

    private static final String[] OPTIONAL_PRELOADS={"com.samsung.android.app.tips","com.samsung.android.voc","com.samsung.android.samsungmembers","com.facebook.katana","com.netflix.mediaclient","com.microsoft.office.officehubrow","com.microsoft.skydrive","com.spotify.music"};
    private android.content.SharedPreferences performancePrefs(){return getSharedPreferences("performance_reports",MODE_PRIVATE);}
    private void saveOriginal(String key,String old)throws Exception{
        android.content.SharedPreferences prefs=advancedPrefs();
        if(!prefs.contains(key)&&!prefs.edit().putString(key,old).commit())throw new IllegalStateException("Backup not saved");
    }
    private String verifiedResult(String expected,String actual){
        return tr("Valor leído: ","Readback: ")+actual+"\n"+(expected.equals(actual)?tr("Cambio verificado","Change verified"):tr("Cambio no verificado; respaldo conservado","Change not verified; backup retained"));
    }
    private void confirmPerformance(String title,String explanation,Runnable action){
        new AlertDialog.Builder(this).setTitle(title).setMessage(explanation).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Continuar","Continue"),(d,w)->action.run()).show();
    }
    private void debloatScreen(){
        base("debloat",tr("Debloater reversible","Reversible debloater"),tr("Solo una lista conservadora de apps preinstaladas opcionales. No desinstala paquetes ni borra datos.","Only a conservative list of optional preinstalled apps. Does not uninstall packages or erase data."));
        PackageManager pm=getPackageManager();int count=0;
        for(String pkg:OPTIONAL_PRELOADS){
            try{
                ApplicationInfo a=pm.getApplicationInfo(pkg,PackageManager.MATCH_DISABLED_COMPONENTS);
                if((a.flags&ApplicationInfo.FLAG_SYSTEM)==0||OptimizerWidget.isProtected(this,pkg))continue;
                count++;
                LinearLayout p=card();String name=a.loadLabel(pm).toString();text(p,name,18,INK,true);text(p,pkg,12,MUTED,false);
                button(p,tr("Consultar estado","Check state"),()->advancedTask(service->AdvancedClient.checked(service,"preloadRead",pkg,""),()->debloatScreen()));
                button(p,tr("Desactivar","Disable"),()->confirmPerformance(name,tr("La app y sus funciones dejarán de estar disponibles. No se elimina información. Restaura desde el centro avanzado. No desactives apps que utilices.","The app and its features will become unavailable. No data is erased. Restore via Advanced restore. Do not disable apps you use."),()->advancedTask(service->{
                    if(OptimizerWidget.isProtected(this,pkg))throw new SecurityException("Protected app");
                    String old=AdvancedClient.checked(service,"preloadRead",pkg,"");
                    if(!Arrays.asList("0","1").contains(old))throw new IllegalStateException("Not enabled or unsupported original state: "+old);
                    saveOriginal("preload:"+pkg,old);
                    return verifiedResult("3",AdvancedClient.checked(service,"preloadWrite",pkg,"3"));
                },()->debloatScreen())));
            }catch(PackageManager.NameNotFoundException ignored){}
        }
        if(count==0)text(body,tr("No se detectaron preinstaladas opcionales compatibles y visibles.","No compatible visible optional preloads detected."),14,MUTED,false);
        button(body,tr("Restaurar ajustes","Restore settings"),()->advancedRestoreScreen());
    }
    private void performanceApps(String tool){
        boolean bg=tool.equals("background"),art=tool.equals("art"),fps=tool.equals("fps");
        base("perf_"+tool,bg?"Background Control":art?"ART Optimizer":fps?"FPS Monitor":tr("Prueba de apertura","Launch test"),
            bg?tr("Restricción explícita por aplicación. Puede retrasar notificaciones.","Explicit per-app restriction. May delay notifications."):art?tr("Compilación speed-profile según los perfiles disponibles. No garantiza acelerar la app.","Speed-profile compilation using available profiles. No guaranteed speed gain."):fps?tr("Muestreo de fotogramas presentados por una superficie del juego; no frecuencia de pantalla.","Sampling frames presented by a game surface; not display refresh rate."):tr("Apertura en frío: se detiene y abre la app seleccionada.","Cold launch: force-stop and launch selected app."));
        if(bg&&Build.VERSION.SDK_INT<28){text(body,tr("Requiere Android 9 o superior.","Requires Android 9 or later."),14,MUTED,false);return;}
        if(art&&Build.VERSION.SDK_INT<26){text(body,tr("Requiere Android 8 o superior.","Requires Android 8 or later."),14,MUTED,false);return;}
        if(fps){
            LinearLayout floating=card();
            text(floating,tr("Contador flotante","Floating counter"),18,INK,true);
            text(floating,tr("FPS estimados de la superficie elegida, actualizados aproximadamente cada segundo. Arrastra el contador para moverlo y pulsa × para cerrarlo. Se detiene al apagar la pantalla o después de 30 min.","Estimated FPS for the selected surface, updated about once a second. Drag to move; tap × to close. Stops on screen off or after 30 min."),14,MUTED,false);
            button(floating,tr("Permitir ventana flotante","Allow overlay"),()->{
                try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}catch(Exception e){toast(tr("Abre el permiso de superposición en Ajustes","Open overlay permission in Settings"));}
            });
            button(floating,tr("Detener contador","Stop counter"),()->{FpsOverlay.stop(this);toast(tr("Deteniendo contador","Stopping counter"));});
            text(body,tr("Muestra de 15 s tras 5 s de preparación. Se abre la app elegida; úsala durante la prueba y vuelve a Pulse. No es una superposición flotante. Si Android oculta las superficies o no hay una superficie inequívoca, no se mostrará un FPS inventado.","15 s sample after 5 s preparation. The selected app opens; use it during the test and return to Pulse. Not a floating overlay. If Android hides surfaces or there is no unambiguous surface, no invented FPS is shown."),14,MUTED,false);
            String last=performancePrefs().getString("fps_last","");
            if(!last.isEmpty()){LinearLayout p=card();text(p,tr("Última muestra","Last sample"),16,INK,true);text(p,last,14,INK,false);}
        }
        if(art)text(body,tr("Puede tardar y consumir batería/espacio. No se fuerza recompilación ni se borran perfiles; no existe restauración exacta del estado de compilación. Evita hacerlo con el teléfono caliente.","May take time, battery and storage. No forced recompilation or profile deletion; exact compilation state cannot be restored. Avoid when hot."),14,MUTED,false);
        PackageManager pm=getPackageManager();int count=0;
        for(ApplicationInfo a:userApps()){
            if(!safeStopTarget(a))continue;
            final String pkg=a.packageName,name=a.loadLabel(pm).toString();
            Intent launch=pm.getLaunchIntentForPackage(pkg);
            if((fps||!bg&&!art)&&(launch==null||launch.getComponent()==null))continue;
            final String component=launch==null||launch.getComponent()==null?"":launch.getComponent().flattenToShortString();
            count++;
            LinearLayout p=card();text(p,name,17,INK,true);text(p,pkg,12,MUTED,false);
            if(bg){
                button(p,tr("Consultar restricción","Check restriction"),()->advancedTask(service->AdvancedClient.checked(service,"backgroundRead",pkg,""),()->performanceApps(tool)));
                button(p,tr("Restringir en segundo plano","Restrict background"),()->confirmPerformance(name,tr("Puede retrasar notificaciones y tareas. No se aplica a todas las apps. Guarda el modo original antes del cambio.","May delay notifications and tasks. Not applied to all apps. Saves original mode before changing."),()->advancedTask(service->{
                    if(!safeStopTarget(a))throw new SecurityException("Protected app");
                    String old=AdvancedClient.checked(service,"backgroundRead",pkg,"");saveOriginal("background:"+pkg,old);
                    return verifiedResult("ignore",AdvancedClient.checked(service,"backgroundWrite",pkg,"ignore"));
                },()->performanceApps(tool))));
            }else if(art){
                button(p,tr("Compilar con perfil","Compile with profile"),()->confirmPerformance(name,tr("Optimización ART selectiva, sin garantía de mejora. Puede tardar hasta 90 s; no es un ajuste reversible exacto.","Selective ART optimization, no guaranteed gain. May take up to 90 s; not an exactly reversible setting."),()->{
                    if(thermalStatus()>=2||benchmarkTemperature()>=42){toast(tr("Dispositivo caliente","Device is warm"));return;}
                    advancedTask(service->AdvancedClient.checked(service,"compile",pkg,"")+"\n"+tr("Comando completado; no confirma mejora ni existencia de perfil.","Command completed; does not prove a gain or profile availability."),()->performanceApps(tool));
                }));
            }else if(fps){
                button(p,tr("Activar contador flotante","Enable floating counter"),()->{
                    if(advancedBusy||FpsOverlay.running()){toast(tr("Detén primero la operación o contador activo","Stop the active operation or counter first"));return;}
                    if(!advancedOwner()||!AdvancedClient.granted()){toast(tr("Conecta y autoriza Shizuku primero","Connect and authorize Shizuku first"));return;}
                    if(!Settings.canDrawOverlays(this)){toast(tr("Autoriza la ventana flotante y vuelve a intentarlo","Allow the overlay and try again"));return;}
                    if(!FpsOverlay.start(this,pkg)){toast(tr("No se pudo activar el contador","Could not start counter"));return;}
                    try{startActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(android.content.ComponentName.unflattenFromString(component)));}catch(Exception e){FpsOverlay.stop(this);toast(tr("No se pudo abrir la app","Could not launch app"));}
                });
                button(p,tr("Medir FPS (15 s)","Measure FPS (15 s)"),()->confirmPerformance(name,tr("La medición abre esta app. Usa la misma escena antes y después de optimizar. Vuelve a Pulse después de unos 20 segundos.","The measurement opens this app. Use the same scene before and after optimization. Return to Pulse after about 20 seconds."),()->captureFps(pkg,name,component)));
            }else{
                String saved=performancePrefs().getString("launch:"+pkg,"");
                if(!saved.isEmpty())text(p,tr("Mediciones anteriores: ","Previous measurements: ")+saved+" ms",13,MUTED,false);
                button(p,tr("Medir apertura en frío","Measure cold launch"),()->confirmPerformance(name,tr("Se detendrá y abrirá esta app. Termina tareas pendientes. Mide la actividad inicial de Android, no cuándo termina de cargar todo su contenido.","This app will be stopped and opened. Finish pending work. Measures Android initial activity, not full content loading."),()->advancedTask(service->{
                    if(!safeStopTarget(a))throw new SecurityException("Protected app");
                    String out=AdvancedClient.checked(service,"launch",pkg,component);
                    java.util.regex.Matcher m=java.util.regex.Pattern.compile("(?m)^TotalTime:\\s*(\\d+)\\s*$").matcher(out);
                    if(!out.contains("Status: ok")||!m.find())return tr("Medición no disponible: ","Measurement unavailable: ")+out;
                    String ms=m.group(1),old=performancePrefs().getString("launch:"+pkg,"");
                    String history=old.isEmpty()?ms:old+" → "+ms;
                    String[] parts=history.split(" → ");if(parts.length>3)history=parts[parts.length-3]+" → "+parts[parts.length-2]+" → "+parts[parts.length-1];
                    performancePrefs().edit().putString("launch:"+pkg,history).commit();
                    return name+"\n"+tr("TotalTime: ","TotalTime: ")+ms+" ms\n"+history+" ms";
                },()->performanceApps(tool))));
            }
        }
        if(count==0)text(body,tr("No hay apps elegibles visibles.","No visible eligible apps."),14,MUTED,false);
        if(bg)button(body,tr("Restaurar restricciones","Restore restrictions"),()->advancedRestoreScreen());
    }
    private void captureFps(String pkg,String name,String component){
        advancedTask(service->{
            String result;
            try{
                Intent launch=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setComponent(android.content.ComponentName.unflattenFromString(component)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                runOnUiThread(()->{try{startActivity(launch);}catch(Exception ignored){}});
                Thread.sleep(5000);
                String layers=AdvancedClient.checked(service,"layers",pkg,"");
                ArrayList<String> candidates=new ArrayList<>(),surfaces=new ArrayList<>();
                for(String layer:layers.split("\\r?\\n"))if(!layer.isEmpty()){candidates.add(layer);if(layer.contains("SurfaceView"))surfaces.add(layer);}
                // Prefer exactly one game SurfaceView; do not combine different surfaces.
                List<String> options=surfaces.isEmpty()?candidates:surfaces;
                if(options.size()!=1)throw new IllegalStateException("No unique measurable surface ("+options.size()+")");
                String layer=options.get(0);
                java.util.TreeSet<Long> seen=new java.util.TreeSet<>();
                long start=System.nanoTime(),end=start+15000000000L,previous=0;boolean gap=false;
                while(System.nanoTime()<end){
                    String output=AdvancedClient.checked(service,"frames",pkg,layer);
                    java.util.TreeSet<Long> sample=new java.util.TreeSet<>();
                    for(String line:output.split("\\r?\\n"))try{long t=Long.parseLong(line.trim());if(t>0&&t<Long.MAX_VALUE)sample.add(t);}catch(NumberFormatException ignored){}
                    if(!sample.isEmpty()){
                        if(previous>0&&sample.first()>previous)gap=true;
                        previous=sample.last();
                        for(long t:sample)if(t>=start&&t<=end)seen.add(t);
                    }
                    if(System.nanoTime()<end)Thread.sleep(750);
                }
                String finalFrames=AdvancedClient.checked(service,"frames",pkg,layer);
                java.util.TreeSet<Long> tail=new java.util.TreeSet<>();
                for(String line:finalFrames.split("\\r?\\n"))try{long t=Long.parseLong(line.trim());if(t>0&&t<Long.MAX_VALUE)tail.add(t);}catch(NumberFormatException ignored){}
                if(!tail.isEmpty()){if(previous>0&&tail.first()>previous)gap=true;for(long t:tail)if(t>=start&&t<=end)seen.add(t);}
                if(gap||seen.size()<2)throw new IllegalStateException("Incomplete or unavailable presentation timestamps");
                double fps=seen.size()/15.0;
                long maxInterval=0,last=0;for(long t:seen){if(last>0)maxInterval=Math.max(maxInterval,t-last);last=t;}
                result=name+"\n"+String.format(Locale.getDefault(),"%.1f FPS · %d frames / 15 s",fps,seen.size())+"\n"+tr("Mayor intervalo entre fotogramas: ","Largest frame interval: ")+String.format(Locale.getDefault(),"%.1f ms",maxInterval/1000000.0)+"\n"+tr("Estimación de una superficie presentada; no FPS internos del motor.","Estimate of one presented surface; not internal engine FPS.");
            }catch(Exception e){result=name+"\n"+tr("FPS no disponibles: ","FPS unavailable: ")+e.getMessage();}
            performancePrefs().edit().putString("fps_last",result).commit();return result;
        },()->performanceApps("fps"));
    }
    private void resolutionScreen(){
        base("resolution","Resolution Control",tr("Resolución lógica del sistema, no resolución física. Puede afectar la interfaz. No modifica densidad.","Logical system resolution, not physical resolution. May affect UI. Does not change density."));
        text(body,tr("Prueba conservadora al 85% de la resolución actual (aprox. 28% menos píxeles). Algunas apps no reducen su resolución interna. Puede requerir volver a abrirlas. Restaura desde Pulse si la interfaz cambia.","Conservative test at 85% of current dimensions (about 28% fewer pixels). Some apps do not lower internal resolution. Reopening may be needed. Restore in Pulse if the UI changes."),14,MUTED,false);
        button(body,tr("Consultar resolución","Check resolution"),()->advancedTask(service->AdvancedClient.checked(service,"sizeRead","",""),()->resolutionScreen()));
        button(body,tr("Probar resolución reducida","Try reduced resolution"),()->confirmPerformance("85%",tr("Se guarda la resolución original antes de aplicar. No se baja de 480 px en ningún eje. Si tienes una resolución personalizada, restaura primero. La mejora de FPS no está garantizada.","Original resolution is saved first. Neither dimension goes below 480 px. Restore first if you have a custom resolution. Higher FPS is not guaranteed."),()->advancedTask(service->{
            String[] state=AdvancedClient.checked(service,"sizeRead","","").split(";");
            if(state.length!=2||!state[1].equals("reset"))throw new IllegalStateException("Restore existing override first");
            String[] dims=state[0].split("x");int w=Integer.parseInt(dims[0]),h=Integer.parseInt(dims[1]);
            int nw=(int)Math.round(w*.85/2)*2,nh=(int)Math.round(h*.85/2)*2;
            if(nw<480||nh<480)throw new IllegalStateException("Display too small");
            saveOriginal("size:display","reset");
            String target=nw+"x"+nh;
            String out=AdvancedClient.checked(service,"sizeWrite","",target);
            return verifiedResult(target,out.split(";")[1]);
        },()->resolutionScreen())));
        button(body,tr("Restaurar resolución","Restore resolution"),()->advancedRestoreScreen());
    }
    private void optimizationReport(){
        base("optReport","Optimization Report",tr("Últimas operaciones y respaldos guardados. No equivale a una puntuación de rendimiento.","Last operations and saved backups. Not a performance score."));
        String last=performancePrefs().getString("operations","");
        text(body,last.isEmpty()?tr("Aún no hay resultados registrados.","No results recorded yet."):last,14,INK,false);
        button(body,tr("Restauración avanzada","Advanced restore"),()->advancedRestoreScreen());
    }

    private void advancedScreen(){
        if(!AdvancedClient.supported()){maintenance();return;}
        base("advanced",tr("Modo avanzado","Advanced mode"),tr("Cambios explícitos, verificables y reversibles cuando sea posible.","Explicit, verifiable changes, reversible where possible."));
        LinearLayout p=card();text(p,"Shizuku",20,INK,true);text(p,advancedState(),16,ACCENT,true);
        text(p,tr("Opcional. Instala y activa Shizuku v13 o posterior. En Android 11+ puede iniciarse mediante depuración inalámbrica sin root. No se ejecuta ninguna optimización al autorizar.","Optional. Install and start Shizuku v13 or later. On Android 11+ wireless debugging can start it without root. Authorization alone performs no optimization."),14,MUTED,false);
        button(p,tr("Abrir Shizuku","Open Shizuku"),()->{
            try{Intent i=getPackageManager().getLaunchIntentForPackage("moe.shizuku.privileged.api");if(i==null)throw new IllegalStateException();startActivity(i);}
            catch(Exception e){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://shizuku.rikka.app/download/")));}catch(Exception ignored){toast(tr("Shizuku no disponible","Shizuku unavailable"));}}
        });
        if(advancedOwner()&&AdvancedClient.available()&&!AdvancedClient.granted())primary(p,tr("Autorizar Pulse","Authorize Pulse"),()->{try{AdvancedClient.requestPermission(706);}catch(Exception e){toast(tr("No se pudo solicitar autorización","Could not request authorization"));}});
        button(p,tr("Actualizar conexión","Refresh connection"),()->advancedScreen());
        p=card();text(p,tr("Ajustes avanzados","Advanced settings"),18,INK,true);
        actionTile(p,"display",tr("Animaciones del sistema","System animations"),tr("Transiciones más rápidas; no aumenta la potencia de CPU","Faster transitions; does not increase CPU power"),()->animationScreen());
        actionTile(p,"ram",tr("Detener aplicaciones","Force-stop apps"),tr("Detén una app de usuario seleccionada","Stop a selected user app"),()->advancedApps(false));
        actionTile(p,"preferences",tr("Game Mode nativo","Native Game Mode"),tr("Selecciona un juego compatible","Select a supported game"),()->advancedApps(true));
        actionTile(p,"preferences","Debloater",tr("Desactivar preinstaladas opcionales","Disable optional preloads"),()->debloatScreen());
        actionTile(p,"ram","Background Control",tr("Restringir apps seleccionadas","Restrict selected apps"),()->performanceApps("background"));
        actionTile(p,"cpu","ART Optimizer",tr("Compilación selectiva","Selective compilation"),()->performanceApps("art"));
        actionTile(p,"display","Resolution Control",tr("Resolución lógica reversible","Reversible logical resolution"),()->resolutionScreen());
        actionTile(p,"display","FPS Monitor",tr("Medición de fotogramas de una superficie","Surface frame measurement"),()->performanceApps("fps"));
        actionTile(p,"cpu",tr("Prueba de apertura","Launch test"),tr("Tiempo de apertura en frío","Cold launch time"),()->performanceApps("launch"));
        actionTile(p,"system","Optimization Report",tr("Resultados reales de operaciones","Actual operation results"),()->optimizationReport());
        actionTile(p,"system",tr("Restauración avanzada","Advanced restore"),advancedPrefs().getAll().size()+tr(" valores originales guardados"," saved original values"),()->advancedRestoreScreen());
        p=card();actionTile(p,"cpu",tr("Prueba de CPU","CPU benchmark"),tr("Medición local de SHA-256 antes y después","Local SHA-256 before and after"),()->cpuBenchmarkScreen());
        text(body,tr("No se modifica el kernel, la protección térmica ni los datos de otras apps. Algunos fabricantes limitan los comandos de ADB. El servicio de Pulse se inicia solo para cada operación.","No kernel, thermal protection or other apps' data changes. Some manufacturers restrict ADB commands. Pulse starts its service only for each operation."),13,MUTED,false);
    }
    private void advancedTask(AdvancedClient.Work work,Runnable refresh){
        if(FpsOverlay.running()){toast(tr("Detén primero el contador flotante","Stop the floating FPS counter first"));return;}
        if(advancedBusy){toast(tr("Hay una operación en curso","An operation is running"));return;}
        if(!AdvancedClient.supported()||!advancedOwner()||!AdvancedClient.granted()){toast(tr("Conecta y autoriza Shizuku primero","Connect and authorize Shizuku first"));return;}
        advancedBusy=true;final int gen=generation;
        final TextView message=text(body,tr("Ejecutando y comprobando…","Running and checking…"),15,ACCENT,true);
        new Thread(()->{String result;try{result=AdvancedClient.session(getApplicationContext(),work);}catch(Exception e){result=tr("No completado: ","Not completed: ")+e.getMessage();}
            final String outcome=result;
            String history=performancePrefs().getString("operations","");
            history=java.text.DateFormat.getDateTimeInstance().format(new java.util.Date())+"\n"+outcome+"\n\n"+history;
            performancePrefs().edit().putString("operations",history.substring(0,Math.min(history.length(),12000))).commit();
            runOnUiThread(()->{advancedBusy=false;if(isFinishing()||isDestroyed())return;if(gen!=generation){toast(tr("Operación terminada. Revisa el estado y las copias guardadas.","Operation ended. Check status and saved backups."));return;}message.setText(outcome);button(body,tr("Actualizar estado","Refresh status"),refresh);});
        }).start();
    }
    private boolean sameAnimation(String a,String b){
        if(a.equals(b))return true;
        try{return Math.abs(Float.parseFloat(a)-Float.parseFloat(b))<0.0001f;}catch(Exception e){return false;}
    }
    private void animationScreen(){
        base("animations",tr("Animaciones del sistema","System animations"),tr("Reduce la duración de las transiciones, no los tiempos de cálculo.","Reduce transition durations, not computation times."));
        LinearLayout p=card();
        for(String key:ANIMATION_KEYS)detail(p,key,Settings.Global.getString(getContentResolver(),key));
        text(p,tr("0,5× hace más cortas las animaciones; 0× las desactiva. Pulse guarda los valores originales antes de modificarlos.","0.5× shortens animations; 0× disables them. Pulse saves original values before changes."),14,MUTED,false);
        for(String scale:new String[]{"0.5","0","1"})button(p,scale+"×",()->new AlertDialog.Builder(this).setTitle(tr("Cambiar animaciones","Change animations")).setMessage(tr("Se ajustarán las tres escalas del sistema a ","All three system animation scales will be set to ")+scale+"×.").setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Aplicar","Apply"),(d,w)->advancedTask(service->{
            android.content.SharedPreferences prefs=advancedPrefs();
            android.content.SharedPreferences.Editor edit=prefs.edit();
            for(String key:ANIMATION_KEYS){String old=AdvancedClient.checked(service,"readAnimation",key,"");if(!old.matches("null|[0-9]{1,2}(?:\\.[0-9]{1,6})?"))throw new IllegalStateException("Unexpected original setting");if(!prefs.contains("anim:"+key))edit.putString("anim:"+key,old);}
            if(!edit.commit())throw new IllegalStateException("Backup not saved");
            StringBuilder result=new StringBuilder();
            for(String key:ANIMATION_KEYS){String actual=AdvancedClient.checked(service,"writeAnimation",key,scale);result.append(key).append(": ").append(actual).append(sameAnimation(scale,actual)?" ✓":" — "+tr("no verificado","not verified")).append("\n");}
            return result.toString();
        },()->animationScreen())).show());
        button(p,tr("Restaurar valores originales","Restore original values"),()->advancedRestoreScreen());
    }
    private boolean safeStopTarget(ApplicationInfo a){
        String pkg=a.packageName,lower=pkg.toLowerCase(Locale.ROOT);
        if(pkg.equals("moe.shizuku.privileged.api")||OptimizerWidget.isProtected(this,pkg))return false;
        String ime=Settings.Secure.getString(getContentResolver(),Settings.Secure.DEFAULT_INPUT_METHOD);
        android.content.pm.ResolveInfo home=getPackageManager().resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY);
        if(ime!=null&&ime.startsWith(pkg+"/"))return false;
        if(home!=null&&home.activityInfo!=null&&pkg.equals(home.activityInfo.packageName))return false;
        for(String word:new String[]{"whatsapp","telegram","signal","messaging","clock","alarm","launcher","keyboard","vpn","shizuku"})if(lower.contains(word))return false;
        return true;
    }
    private void advancedApps(boolean game){
        base(game?"advancedGames":"advancedApps",game?tr("Game Mode nativo","Native Game Mode"):tr("Detener aplicaciones","Force-stop apps"),game?tr("Solo juegos clasificados por Android. Requiere compatibilidad del fabricante.","Only Android-classified games. Requires manufacturer support."):tr("Solo apps de usuario. Se pueden interrumpir tareas y notificaciones hasta volver a abrirlas.","User apps only. Tasks and notifications may be interrupted until reopened."));
        if(game&&Build.VERSION.SDK_INT<31){text(body,tr("Game Mode requiere Android 12 o posterior y soporte del fabricante.","Game Mode requires Android 12 or later and manufacturer support."),14,MUTED,false);return;}
        PackageManager pm=getPackageManager();List<ApplicationInfo> list=userApps();int count=0;
        for(ApplicationInfo a:list){
            if(game){if(Build.VERSION.SDK_INT<26||a.category!=ApplicationInfo.CATEGORY_GAME)continue;}
            else if(!safeStopTarget(a))continue;
            String name=a.loadLabel(pm).toString();String pkg=a.packageName;count++;
            LinearLayout p=card();text(p,name,17,INK,true);text(p,pkg,12,MUTED,false);
            if(game){
                button(p,tr("Consultar modos","Check modes"),()->advancedTask(service->AdvancedClient.checked(service,"gameRead",pkg,""),()->advancedApps(true)));
                for(String mode:new String[]{"performance","battery","standard"})button(p,mode.equals("performance")?tr("Rendimiento","Performance"):mode.equals("battery")?tr("Autonomía","Battery"):tr("Estándar","Standard"),()->new AlertDialog.Builder(this).setTitle(name).setMessage(tr("Cambiar el modo nativo a ","Change native game mode to ")+mode+tr(". Puede requerir reiniciar el juego; no garantiza más FPS.",". May require restarting the game; higher FPS is not guaranteed.")).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Aplicar","Apply"),(d,w)->advancedTask(service->{
                    String before=AdvancedClient.checked(service,"gameRead",pkg,"");String old=parseGameMode(before);
                    if(old==null||!gameModeAvailable(before,mode))throw new IllegalStateException("Mode not available or original mode cannot be restored: "+before);
                    android.content.SharedPreferences prefs=advancedPrefs();
                    if(!prefs.contains("game:"+pkg)&&!prefs.edit().putString("game:"+pkg,old).commit())throw new IllegalStateException("Backup not saved");
                    String after=AdvancedClient.checked(service,"gameWrite",pkg,mode);
                    return after+"\n"+(mode.equals(parseGameMode(after))?tr("Modo verificado","Mode verified"):tr("Cambio no verificado","Change not verified"));
                },()->advancedApps(true))).show());
            }else button(p,tr("Detener aplicación","Force-stop app"),()->new AlertDialog.Builder(this).setTitle(name).setMessage(tr("Cierra primero cualquier tarea importante. Detener esta app puede interrumpir descargas, audio y notificaciones; vuelve a abrirla para usarla. No borra sus datos.","Finish important work first. Force-stopping this app can interrupt downloads, audio and notifications; reopen it to use it. No app data is deleted.")).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Detener","Stop"),(d,w)->{
                if(!safeStopTarget(a)){toast(tr("Aplicación protegida","Protected app"));return;}
                advancedTask(service->{
                    if(OptimizerWidget.isProtected(this,pkg))throw new SecurityException("Protected app");
                    return AdvancedClient.checked(service,"stop",pkg,"")+"\n"+tr("No se ha medido una mejora de rendimiento.","No performance improvement has been measured.");
                },()->advancedApps(false));
            }).show());
        }
        if(count==0)text(body,tr("No hay aplicaciones elegibles visibles.","No visible eligible apps."),14,MUTED,false);
    }
    private String parseGameMode(String output){
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("current mode:\\s*(standard|performance|battery|1|2|3)\\s*,",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(output);
        if(!m.find())return null;String value=m.group(1).toLowerCase(Locale.ROOT);return value.equals("1")?"standard":value.equals("2")?"performance":value.equals("3")?"battery":value;
    }
    private boolean gameModeAvailable(String output,String mode){
        java.util.regex.Matcher m=java.util.regex.Pattern.compile("available game modes:\\s*\\[([^\\]]*)\\]",java.util.regex.Pattern.CASE_INSENSITIVE).matcher(output);
        if(!m.find())return false;
        for(String token:m.group(1).split(",")){String v=token.trim().toLowerCase(Locale.ROOT);if(v.equals(mode)||v.equals(mode.equals("standard")?"1":mode.equals("performance")?"2":"3"))return true;}return false;
    }
    private void advancedRestoreScreen(){
        if(!AdvancedClient.supported()){restoreCenter();return;}
        base("advancedRestore",tr("Restauración avanzada","Advanced restore"),tr("Restaura valores guardados antes de aplicar cambios. Se requiere Shizuku.","Restore values saved before changes. Shizuku required."));
        Map<String,?> values=advancedPrefs().getAll();
        if(values.isEmpty())text(body,tr("No hay copias avanzadas guardadas.","No advanced backups saved."),14,MUTED,false);
        for(Map.Entry<String,?> entry:values.entrySet()){
            final String key=entry.getKey(),value=String.valueOf(entry.getValue());
            if(!key.startsWith("anim:")&&!key.startsWith("game:")&&!key.startsWith("preload:")&&!key.startsWith("background:")&&!key.startsWith("size:"))continue;
            LinearLayout p=card();text(p,key,16,INK,true);text(p,tr("Original: ","Original: ")+value,14,MUTED,false);
            button(p,tr("Restaurar","Restore"),()->new AlertDialog.Builder(this).setTitle(tr("Restaurar ajuste","Restore setting")).setMessage(tr("Esto puede sobrescribir cambios manuales posteriores.","This may overwrite later manual changes.")).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Restaurar","Restore"),(d,w)->advancedTask(service->{
                String kind=key.substring(0,key.indexOf(':')),target=key.substring(key.indexOf(':')+1);
                String action=kind.equals("anim")?"writeAnimation":kind.equals("game")?"gameWrite":kind.equals("preload")?"preloadWrite":kind.equals("background")?"backgroundWrite":"sizeWrite";
                String after=AdvancedClient.checked(service,action,target,value);
                boolean ok=kind.equals("anim")?sameAnimation(value,after):kind.equals("game")?value.equals(parseGameMode(after)):kind.equals("size")?after.endsWith(";"+value):value.equals(after);
                if(ok&&!advancedPrefs().edit().remove(key).commit())throw new IllegalStateException("Restored but backup not cleared");
                return after+"\n"+(ok?tr("Restauración verificada","Restore verified"):tr("No verificado; copia conservada","Not verified; backup retained"));
            },()->advancedRestoreScreen())).show());
        }
        text(body,tr("Restaura antes de desinstalar Pulse. Las copias se perderán al borrar sus datos. Las apps detenidas se reactivan al abrirlas; no se restaura un proceso cerrado.","Restore before uninstalling Pulse. Backups are lost if app data is cleared. Reopen stopped apps to use them again; a stopped process cannot be restored."),13,MUTED,false);
    }
    private void cpuBenchmarkScreen(){
        base("benchmark",tr("Prueba de CPU","CPU benchmark"),tr("Prueba breve de SHA-256 en un hilo; no es una puntuación general del dispositivo.","Short single-thread SHA-256 test; not an overall device score."));
        android.content.SharedPreferences prefs=getPreferences(MODE_PRIVATE);
        LinearLayout p=card();detail(p,tr("Referencia anterior","Saved baseline"),prefs.contains("hash_baseline")?String.format(Locale.getDefault(),"%.1f MB/s",prefs.getFloat("hash_baseline",0)):"—");
        if(prefs.contains("hash_temp"))detail(p,tr("Temperatura de batería en referencia","Baseline battery temperature"),String.format(Locale.getDefault(),"%.1f °C",prefs.getFloat("hash_temp",0)));
        text(p,tr("Ejecuta tres rondas de 32 MB y usa la mediana. Compara en condiciones similares, sin cargar el teléfono ni tener otras tareas activas. El resultado mide esta carga de trabajo, no los FPS.","Runs three 32 MB rounds and uses the median. Compare under similar conditions, unplugged and without other active tasks. Measures this workload, not FPS."),14,MUTED,false);
        button(p,tr("Medir referencia","Measure baseline"),()->runHashBenchmark(true));
        button(p,tr("Comparar con referencia","Compare with baseline"),()->runHashBenchmark(false));
    }
    private float benchmarkTemperature(){
        Intent b=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        int temp=b==null?Integer.MIN_VALUE:b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
        return temp==Integer.MIN_VALUE?Float.NaN:temp/10f;
    }
    private void runHashBenchmark(boolean baseline){
        if(benchmarkBusy){toast(tr("Prueba en curso","Test running"));return;}
        android.content.SharedPreferences prefs=getPreferences(MODE_PRIVATE);
        if(!baseline&&!prefs.contains("hash_baseline")){toast(tr("Mide primero una referencia","Measure a baseline first"));return;}
        if(thermalStatus()>=2||benchmarkTemperature()>=42){toast(tr("Espera a que se enfríe el dispositivo","Allow device to cool first"));return;}
        benchmarkBusy=true;final int gen=generation;final float temp=benchmarkTemperature();
        final TextView result=text(body,tr("Midiendo…","Measuring…"),15,ACCENT,true);
        new Thread(()->{
            String output;
            try{
                java.security.MessageDigest sha=java.security.MessageDigest.getInstance("SHA-256");byte[] data=new byte[1024*1024];
                new java.util.Random(42).nextBytes(data);sha.update(data);sha.digest();
                double[] rates=new double[3];
                for(int round=0;round<3;round++){
                    if(thermalStatus()>=2||benchmarkTemperature()>=42)throw new IllegalStateException("Thermal limit");
                    long start=System.nanoTime();for(int n=0;n<32;n++){sha.update(data);sha.digest();}
                    rates[round]=32*1048576.0/1000000.0/((System.nanoTime()-start)/1e9);
                }
                Arrays.sort(rates);float rate=(float)rates[1];
                if(baseline){android.content.SharedPreferences.Editor edit=prefs.edit().putFloat("hash_baseline",rate);if(!Float.isNaN(temp))edit.putFloat("hash_temp",temp);else edit.remove("hash_temp");edit.apply();}
                output=String.format(Locale.getDefault(),"%.1f MB/s",rate);
                if(!baseline){float old=prefs.getFloat("hash_baseline",0);if(old>0)output+="\n"+String.format(Locale.getDefault(),"%+.1f%%",100*(rate/old-1))+tr(" respecto a referencia (variación observada)"," vs baseline (observed variation)");}
                if(!Float.isNaN(temp))output+="\n"+tr("Temperatura inicial de batería: ","Initial battery temperature: ")+String.format(Locale.getDefault(),"%.1f °C",temp);
                if(!baseline&&prefs.contains("hash_temp")&&!Float.isNaN(temp)&&Math.abs(prefs.getFloat("hash_temp",temp)-temp)>2)output+="\n"+tr("Temperaturas distintas: comparación limitada.","Different temperatures: comparison limited.");
            }catch(Exception e){output=tr("Prueba interrumpida: ","Test interrupted: ")+e.getMessage();}
            final String shown=output;runOnUiThread(()->{benchmarkBusy=false;if(gen==generation&&!isFinishing()&&!isDestroyed())result.setText(shown);});
        }).start();
    }

    private void maintenance(){
        base("maintenance",tr("Herramientas","Tools"),tr("Diagnóstico y mantenimiento","Diagnostics and maintenance"));
        profileStatus(true);
        if(AdvancedClient.supported()){LinearLayout advanced=card();actionTile(advanced,"preferences",tr("Modo avanzado","Advanced mode"),advancedState(),()->advancedScreen());}
        LinearLayout smart=card();actionTile(smart,"maintenance","Smart Optimize",tr("Diagnóstico y recomendaciones","Diagnosis and recommendations"),()->smartOptimize());
        actionTile(smart,"preferences",tr("Aplicaciones protegidas","Protected apps"),tr("Excluir de las solicitudes de limpieza","Exclude from cleanup requests"),()->protectedAppsScreen());
        actionTile(smart,"system",tr("Centro de restauración","Restore center"),tr("Recupera ajustes previos","Recover previous settings"),()->restoreCenter());
        LinearLayout lab=card();text(lab,tr("Laboratorio","Device lab"),18,INK,true);actionTile(lab,"ram",tr("Monitor en vivo","Live monitor"),tr("RAM, batería y temperatura","RAM, battery and temperature"),()->liveMonitor());actionTile(lab,"display",tr("Diagnóstico","Diagnostics"),tr("Pruebas de hardware","Hardware tests"),()->diagnostics());actionTile(lab,"battery","Battery Lab",tr("Salud y sesiones de carga","Health and charging sessions"),()->specDetail("battery"));actionTile(lab,"battery",tr("Monitor de carga","Charging monitor"),tr("Corriente, voltaje y temperatura","Current, voltage and temperature"),()->chargingMonitor());
        actionTile(lab,"cpu",tr("Prueba de CPU","CPU benchmark"),tr("Comparación de rendimiento local","Local performance comparison"),()->cpuBenchmarkScreen());
        LinearLayout p=card();text(p,tr("Memoria","Memory"),18,INK,true);
        primary(p,tr("Liberar RAM ahora","Free RAM now"),()->quickRam());actionTile(p,"ram",tr("Elegir aplicaciones","Choose apps"),tr("Selecciona qué procesos cerrar","Select which processes to close"),()->ram());
        p=card();text(p,tr("Almacenamiento","Storage"),18,INK,true);
        actionTile(p,"storage",tr("Liberar espacio","Free storage"),tr("Archivos grandes y temporales","Large and temporary files"),()->clean());
        actionTile(p,"maintenance",tr("Analizar caché","Analyze cache"),tr("Revisa el espacio por aplicación","Review storage by app"),()->cacheReport());
        actionTile(p,"specs",tr("Administrar aplicaciones","Manage apps"),tr("Tamaño y ajustes de apps","App sizes and settings"),()->apps());
        showTips("maintenance");showFact("maintenance");
    }
    private void quickRam(){
        if(Build.VERSION.SDK_INT>=34){ram();return;}
        base("ramResult",tr("Liberar RAM","Free RAM"),tr("Solicitando cierre de procesos secundarios. No es un cierre forzado.","Requesting background process cleanup, not force-stopping apps."));
        long before=availableRam();final int gen=generation;
        text(body,tr("RAM disponible antes: ","Available RAM before: ")+bytes(before),17,INK,true);
        new Thread(()->{int requests=OptimizerWidget.requestCleanup(this);try{Thread.sleep(1000);}catch(InterruptedException e){Thread.currentThread().interrupt();}long after=availableRam();runOnUiThread(()->{if(gen!=generation||isFinishing())return;LinearLayout p=card();text(p,tr("RAM disponible después","Available RAM after"),15,MUTED,false);text(p,bytes(after),28,ACCENT,true);text(p,tr("Variación: ","Change: ")+delta(before,after),16,INK,true);text(p,requests+tr(" solicitudes enviadas"," requests sent"),14,MUTED,false);text(p,tr("Android decide qué procesos cierra. La variación puede ser nula o negativa.","Android decides which processes are closed. The change may be zero or negative."),13,MUTED,false);button(body,tr("Volver","Back"),()->goBack());OptimizerWidget.refresh(this);});}).start();
    }

    private String rawSoc(){
        if(Build.VERSION.SDK_INT>=31&&Build.SOC_MODEL!=null&&!Build.SOC_MODEL.trim().isEmpty()&&!Build.UNKNOWN.equalsIgnoreCase(Build.SOC_MODEL))return Build.SOC_MODEL;
        return Build.HARDWARE;
    }
    private String normalizeChip(String value){return value==null?"":value.toUpperCase(Locale.ROOT).trim().replaceAll("[^A-Z0-9]","");}
    private String chipAlias(String value){
        String c=normalizeChip(value);
        switch(c){
            case "SDM450":case "SNAPDRAGON450":return "Qualcomm Snapdragon 450";
            case "SDM660":return "Qualcomm Snapdragon 660";
            case "SDM670":return "Qualcomm Snapdragon 670";
            case "SDM710":return "Qualcomm Snapdragon 710";
            case "SDM845":return "Qualcomm Snapdragon 845";
            case "SM7150":return "Qualcomm Snapdragon 730 / 730G / 732G";
            case "SM7150AC":return "Qualcomm Snapdragon 732G";
            case "SM8150":return "Qualcomm Snapdragon 855 / 855+ / 860";
            case "SM8250":return "Qualcomm Snapdragon 865 / 865+ / 870";
            case "SM8250AB":return "Qualcomm Snapdragon 865+";
            case "SM8250AC":return "Qualcomm Snapdragon 870";
            case "SM8350":return "Qualcomm Snapdragon 888 / 888+";
            case "SM8350AC":return "Qualcomm Snapdragon 888+";
            case "SM8450":return "Qualcomm Snapdragon 8 Gen 1";
            case "SM8550":case "SM8550AB":case "SM8550AC":return "Qualcomm Snapdragon 8 Gen 2";
            case "SM8650":case "SM8650AB":case "SM8650AC":return "Qualcomm Snapdragon 8 Gen 3";
            case "SM6375":return "Qualcomm Snapdragon 695 / 6s Gen 3";
            case "MT6878":return "MediaTek Dimensity 7300 / 7400 family";
            case "MT6878VZA":case "MT6878VAZA":return "MediaTek Dimensity 7300 family";
            case "MT6878VTZA":return "MediaTek Dimensity 7400 family";
            case "MT6789":return "MediaTek Helio G99 / G100 family";
            case "MT6769":return "MediaTek Helio G70 / G80 / G85 / related family";
            case "MT6833":return "MediaTek Dimensity 700 / 810 / 6020 family";
            case "MT6893":return "MediaTek Dimensity 1200 / 1300 family";
            case "MT6737T":return "MediaTek MT6737T";
            case "EXYNOS7570":case "S5E7570":case "UNIVERSAL7570":return "Samsung Exynos 7570";
            case "GS101":case "S5P9845":case "WHITECHAPEL":return "Google Tensor";
            case "GS201":case "S5P9855":case "CLOUDRIPPER":return "Google Tensor G2";
            case "GS301":case "S5P9865":case "ZUMA":return "Google Tensor G3";
            case "GS401":case "S5P9875":case "ZUMAPRO":return "Google Tensor G4";
            default:return null;
        }
    }
    private boolean commercialChip(String value){
        if(value==null)return false;
        String c=normalizeChip(value);
        return c.matches(".*(?:SNAPDRAGON|DIMENSITY|HELIO|EXYNOS|KIRIN|TENSOR)[A-Z0-9]*[0-9].*")||c.equals("GOOGLETENSOR")||c.equals("TENSOR");
    }
    private String socName(){
        String raw=rawSoc(),code=normalizeChip(raw),hardware=normalizeChip(Build.HARDWARE),model=normalizeChip(Build.MODEL),maker=normalizeChip(Build.MANUFACTURER);
        // Resolve shared chip codes with independently verified device model, never frequency alone.
        if(maker.equals("MOTOROLA")&&(model.equals("MOTOG86POWER5G")||model.equals("MOTOG86POWER")||model.equals("MOTOG865G")||model.equals("MOTOG86"))&&(code.startsWith("MT6878")||hardware.startsWith("MT6878")))return "MediaTek Dimensity 7300";
        if(maker.equals("SAMSUNG")&&model.startsWith("SMA115")&&(code.equals("MSM8953")||code.equals("QCOM")||code.equals("SDM450")))return "Qualcomm Snapdragon 450";
        if(maker.equals("SAMSUNG")&&model.startsWith("SMJ260")&&(code.equals("UNIVERSAL7570")||code.equals("EXYNOS7570")||code.equals("S5E7570")))return "Samsung Exynos 7570";
        if(commercialChip(raw))return raw.trim();
        String alias=chipAlias(raw);if(alias==null)alias=chipAlias(Build.HARDWARE);
        if(alias!=null)return alias.replace(" family",tr(" (familia)"," family"));
        return tr("Nombre comercial no disponible","Commercial name unavailable");
    }

    private void home(){
        base("home","Pulse",editionName()+" · "+tr("Tu dispositivo, de un vistazo.","Your device at a glance."));
        profileStatus(true);
        ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();am.getMemoryInfo(m);
        StatFs fs=new StatFs(Environment.getDataDirectory().getPath());long used=Math.max(0,m.totalMem-m.availMem);
        LinearLayout p=card();text(p,model(),19,INK,true);text(p,"Android "+Build.VERSION.RELEASE,13,MUTED,false);
        space(p,12);
        LinearLayout metrics=new LinearLayout(this);metrics.setOrientation(LinearLayout.HORIZONTAL);metrics.setGravity(android.view.Gravity.CENTER_VERTICAL);p.addView(metrics,new LinearLayout.LayoutParams(-1,-2));
        RamRing ring=new RamRing(pct(used,m.totalMem));metrics.addView(ring,new LinearLayout.LayoutParams(dp(92),dp(92)));
        LinearLayout values=new LinearLayout(this);values.setOrientation(LinearLayout.VERTICAL);LinearLayout.LayoutParams vp=new LinearLayout.LayoutParams(0,-2,1f);vp.leftMargin=dp(10);metrics.addView(values,vp);
        text(values,tr("RAM en uso","RAM in use"),13,MUTED,false);text(values,bytes(used),27,INK,true);text(values,tr("de ","of ")+bytes(m.totalMem),13,MUTED,false);text(values,bytes(m.availMem)+tr(" disponibles"," available"),13,ACCENT,true);
        primary(p,Build.VERSION.SDK_INT>=34?tr("Gestionar RAM","Manage RAM"):tr("Liberar RAM ahora","Free RAM now"),()->quickRam());
        LinearLayout row=tileRow();summaryTile(row,tr("Almacenamiento","Storage"),bytes(fs.getAvailableBytes()),tr("Espacio libre","Free space"),"storage",false);
        Intent battery=registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));int level=battery==null?-1:battery.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=battery==null?-1:battery.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
        summaryTile(row,tr("Batería","Battery"),level>=0&&scale>0?pct(level,scale)+"%":"—",tr("Carga actual","Current charge"),"battery",true);

        LinearLayout shortcuts=card();text(shortcuts,tr("Accesos rápidos","Quick actions"),16,INK,true);
        actionTile(shortcuts,"maintenance","Smart Optimize",tr("Analiza el estado de tu equipo","Analyze your device"),()->smartOptimize());
        actionTile(shortcuts,"ram",tr("Monitor en vivo","Live monitor"),tr("Lecturas y gráficos en vivo","Live readings and charts"),()->liveMonitor());
        actionTile(shortcuts,"display",tr("Diagnóstico","Diagnostics"),tr("Pruebas de pantalla y sensores","Screen and sensor tests"),()->diagnostics());
        actionTile(shortcuts,"maintenance",tr("Herramientas de limpieza","Cleaning tools"),tr("RAM, archivos y caché","RAM, files and cache"),()->maintenance());
        actionTile(shortcuts,"specs",tr("Actualizar diagnóstico","Refresh diagnostics"),tr("Consultar los valores actuales","Read current values"),()->home());
        text(body,tr("Lecturas instantáneas. Android puede recuperar memoria en caché.","Snapshot readings. Android can reclaim cached memory."),12,MUTED,false);
        showFact("home");
    }

    private long availableRam(){
        ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo info=new ActivityManager.MemoryInfo();am.getMemoryInfo(info);return info.availMem;
    }
    private long availableDisk(){return new StatFs(Environment.getDataDirectory().getPath()).getAvailableBytes();}
    private String delta(long before,long after){return (after>=before?"+":"−")+bytes(Math.abs(after-before));}
    private List<ApplicationInfo> userApps(){
        ArrayList<ApplicationInfo> out=new ArrayList<>();PackageManager pm=getPackageManager();
        for(ApplicationInfo a:pm.getInstalledApplications(0)){
            if((a.flags&ApplicationInfo.FLAG_SYSTEM)!=0||(a.flags&ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)!=0||a.packageName.equals(getPackageName()))continue;
            if(pm.getLaunchIntentForPackage(a.packageName)!=null)out.add(a);
        }
        Collections.sort(out,(a,b)->a.loadLabel(pm).toString().compareToIgnoreCase(b.loadLabel(pm).toString()));return out;
    }
    private void appSettings(String pkg){try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+pkg)));}catch(Exception e){toast(tr("No se pudieron abrir los ajustes.","Could not open settings."));}}
    private void ram(){
        base("ram",tr("Liberar RAM","Free RAM"),tr("Selecciona aplicaciones que no estés usando. No se cierran aplicaciones del sistema.","Select apps you are not using. System apps are excluded."));
        LinearLayout p=card();text(p,bytes(availableRam())+tr(" disponibles ahora"," available now"),23,ACCENT,true);
        text(p,tr("Android administra la memoria automáticamente. Cerrar procesos puede retrasar notificaciones, interrumpir tareas o aumentar el consumo si se reinician. No selecciones apps de mensajería, música, descargas o trabajo activo.","Android manages memory automatically. Closing processes may delay notifications, interrupt tasks or increase power use if they restart. Do not select messaging, music, downloads or active work apps."),14,MUTED,false);
        if(Build.VERSION.SDK_INT>=34){text(body,tr("Android 14 o superior impide cerrar procesos de otras apps desde aquí. Puedes revisar el consumo desde los ajustes del sistema, o detener manualmente una app que no estés utilizando.","Android 14 or later prevents closing other apps' processes here. Review power usage in system settings or manually stop an app you are not using."),14,INK,true);button(body,tr("Administrar aplicaciones","Manage apps"),()->apps());button(body,tr("Ajustes de batería","Battery settings"),()->open(Settings.ACTION_BATTERY_SAVER_SETTINGS,Settings.ACTION_SETTINGS));showTips("ram");showFact("ram");return;}
        final ArrayList<ApplicationInfo> chosen=new ArrayList<>();final TextView status=text(body,tr("0 aplicaciones seleccionadas","0 apps selected"),14,ACCENT,true);
        button(body,tr("Liberar RAM de las seleccionadas","Free RAM from selected apps"),()->{
            if(chosen.isEmpty()){toast(tr("Selecciona al menos una aplicación.","Select at least one app."));return;}
            final ArrayList<ApplicationInfo> targets=new ArrayList<>(chosen);
            new AlertDialog.Builder(this).setTitle(tr("¿Cerrar procesos en segundo plano?","Close background processes?")).setMessage(tr("Se solicitará a Android cerrar procesos en segundo plano de ","Android will be asked to close background processes for ")+targets.size()+tr(" aplicaciones. No se garantiza que haya procesos activos ni que se libere RAM."," apps. Active processes or freed RAM are not guaranteed.")).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Continuar","Continue"),(d,w)->runRam(targets)).show();
        });
        try{PackageManager pm=getPackageManager();List<ApplicationInfo> apps=userApps();Set<String> protectedSet=OptimizerWidget.protectedApps(this);for(Iterator<ApplicationInfo> it=apps.iterator();it.hasNext();)if(protectedSet.contains(it.next().packageName))it.remove();if(apps.isEmpty())text(body,tr("No se encontraron aplicaciones seleccionables.","No selectable apps found."),14,MUTED,false);
            final ArrayList<CheckBox> boxes=new ArrayList<>();selectionTools(body,boxes);for(ApplicationInfo a:apps){CheckBox cb=new CheckBox(this);boxes.add(cb);cb.setText(a.loadLabel(pm));cb.setTextColor(INK);cb.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));cb.setPadding(dp(4),dp(6),dp(4),dp(6));body.addView(cb);cb.setOnCheckedChangeListener((v,checked)->{if(checked)chosen.add(a);else chosen.remove(a);status.setText(chosen.size()+tr(" aplicaciones seleccionadas"," apps selected"));});}
        }catch(Exception e){text(body,tr("No fue posible consultar las aplicaciones.","Could not query apps."),14,MUTED,false);}
        button(body,tr("Aplicaciones protegidas","Protected apps"),()->protectedAppsScreen());
        showTips("ram");showFact("ram");
    }
    private void runRam(List<ApplicationInfo> apps){
        base("ramResult",tr("Resultado de RAM","RAM result"),tr("Midiendo memoria disponible antes y después.","Measuring available memory before and after."));
        long before=availableRam();int sent=0;
        ActivityManager am=(ActivityManager)getSystemService(ACTIVITY_SERVICE);
        for(ApplicationInfo a:apps){if(OptimizerWidget.isProtected(this,a.packageName))continue;try{am.killBackgroundProcesses(a.packageName);sent++;}catch(Exception ignored){}}
        final int requests=sent,gen=generation;
        text(body,tr("Solicitudes enviadas: ","Requests sent: ")+requests,15,INK,true);
        text(body,tr("Antes: ","Before: ")+bytes(before),18,INK,false);
        new Handler(Looper.getMainLooper()).postDelayed(()->{if(gen!=generation||isFinishing())return;long after=availableRam();LinearLayout p=card();text(p,tr("Después: ","After: ")+bytes(after),22,ACCENT,true);text(p,tr("Variación observada: ","Observed change: ")+delta(before,after),18,INK,true);text(p,tr("La variación es una medición del sistema, no una cantidad atribuible con certeza a esta acción. Las aplicaciones pueden reiniciarse.","This is an observed system measurement, not a change that can be attributed solely to this action. Apps may restart."),13,MUTED,false);button(body,tr("Volver","Back"),()->goBack());OptimizerWidget.refresh(this);},1600);
    }
    private void clean(){
        base("clean",tr("Liberar espacio","Free storage"),tr("Revisa archivos y caché antes de borrar. No se eliminan fotos ni datos automáticamente.","Review files and cache before deleting. Photos and data are never deleted automatically."));
        LinearLayout p=card();text(p,bytes(availableDisk())+tr(" libres"," free"),23,ACCENT,true);
        button(p,tr("Buscar APK antiguos y temporales","Find old APKs and temporary files"),()->{cleanupScan=true;pick();});
        button(p,tr("Buscar archivos pesados","Find large files"),()->{cleanupScan=false;pick();});
        button(p,tr("Ver caché por aplicación","View cache by app"),()->cacheReport());
        button(p,tr("Abrir almacenamiento del sistema","Open system storage"),()->open("android.os.storage.action.MANAGE_STORAGE",Settings.ACTION_INTERNAL_STORAGE_SETTINGS));
        button(p,tr("Limpiar caché de Pulse","Clear Pulse cache"),()->new AlertDialog.Builder(this).setTitle(tr("Limpiar caché propia","Clear own cache")).setMessage(tr("Solo se borrarán archivos temporales del optimizador, no los de otras aplicaciones.","Only the optimizer's temporary files will be deleted, not other apps' files.")).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Limpiar","Clean"),(d,w)->clearOwn()).show());
        text(body,tr("Para limpiar la caché de otras apps, utiliza su pantalla de almacenamiento en Ajustes. No pulses Borrar datos si quieres conservar sus archivos y sesiones.","To clear other apps' cache, open their storage screen in Settings. Do not choose Clear data if you want to keep files and sessions."),14,MUTED,false);
        showTips("clean");showFact("clean");
    }
    private long clearCacheDirectory(File root,File file)throws java.io.IOException{
        if(file==null||!file.exists())return 0;
        String rootPath=root.getCanonicalPath(),path=file.getCanonicalPath();
        if(!path.startsWith(rootPath+File.separator))return 0;
        if(file.isDirectory()){long n=0;File[] children=file.listFiles();if(children!=null)for(File c:children)n+=clearCacheDirectory(root,c);file.delete();return n;}
        long n=file.length();return file.delete()?n:0;
    }
    private void clearOwn(){
        base("cacheResult",tr("Caché propia","Own cache"),tr("Limpieza de archivos temporales del optimizador.","Cleaning the optimizer's temporary files."));
        long before=availableDisk(),removed=0;
        File[] roots={getCacheDir(),getExternalCacheDir()};
        for(File root:roots){if(root==null)continue;File[] files=root.listFiles();if(files!=null)for(File file:files){try{removed+=clearCacheDirectory(root,file);}catch(Exception ignored){}}}
        text(body,tr("Archivos eliminados: ","Deleted file size: ")+bytes(removed),22,ACCENT,true);text(body,tr("Espacio libre antes: ","Free space before: ")+bytes(before),15,INK,false);text(body,tr("Espacio libre después: ","Free space after: ")+bytes(availableDisk()),15,INK,false);button(body,tr("Volver","Back"),()->goBack());
    }
    private boolean hasUsageAccess(){
        try{AppOpsManager ops=(AppOpsManager)getSystemService(APP_OPS_SERVICE);return ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,Process.myUid(),getPackageName())==AppOpsManager.MODE_ALLOWED;}catch(Exception e){return false;}
    }
    private static final class CacheRow{String name,pkg;long cache;CacheRow(String n,String p,long c){name=n;pkg=p;cache=c;}}
    private void cacheReport(){
        if(Build.VERSION.SDK_INT<26){base("appCache",tr("Caché de aplicaciones","App cache"),tr("Android 6 y 7 no ofrecen la API pública para consultar la caché individual de otras apps.","Android 6 and 7 do not provide a public API for individual app cache sizes."));text(body,tr("Puedes liberar espacio entrando a los ajustes de cada aplicación y eligiendo Almacenamiento → Borrar caché. No borres datos si quieres conservar sesiones y archivos.","Free space by opening each app's settings and choosing Storage → Clear cache. Do not clear data if you want to keep sessions and files."),14,MUTED,false);button(body,tr("Ver aplicaciones","View apps"),()->apps());button(body,tr("Abrir almacenamiento del sistema","Open system storage"),()->open(Settings.ACTION_INTERNAL_STORAGE_SETTINGS,Settings.ACTION_SETTINGS));return;}
        cacheReportModern();
    }
    @android.annotation.TargetApi(26)
    private void cacheReportModern(){
        base("appCache",tr("Caché de aplicaciones","App cache"),tr("Consulta local de tamaños. Android no permite borrar directamente la caché de otras apps.","Local size analysis. Android does not allow directly clearing other apps' cache."));
        if(!hasUsageAccess()){
            text(body,tr("Para medir la caché de otras aplicaciones, Android requiere acceso de uso. Es opcional; no se envía información a internet.","Android requires usage access to measure other apps' cache. This is optional; no data is sent online."),15,MUTED,false);
            button(body,tr("Conceder acceso de uso","Grant usage access"),()->open(Settings.ACTION_USAGE_ACCESS_SETTINGS,Settings.ACTION_SETTINGS));button(body,tr("Actualizar análisis","Refresh analysis"),()->cacheReport());button(body,tr("Abrir lista de aplicaciones sin permiso","Open app list without permission"),()->apps());return;
        }
        text(body,tr("Analizando aplicaciones visibles…","Analyzing visible apps…"),14,MUTED,false);final int gen=generation;
        new Thread(()->{ArrayList<CacheRow> rows=new ArrayList<>();int failures=0;
            try{StorageStatsManager sm=(StorageStatsManager)getSystemService(STORAGE_STATS_SERVICE);PackageManager pm=getPackageManager();
                for(ApplicationInfo a:pm.getInstalledApplications(0)){if(gen!=generation)return;if(a.packageName.equals(getPackageName()))continue;try{StorageStats stat=sm.queryStatsForPackage(a.storageUuid==null?StorageManager.UUID_DEFAULT:a.storageUuid,a.packageName,Process.myUserHandle());rows.add(new CacheRow(a.loadLabel(pm).toString(),a.packageName,stat.getCacheBytes()));}catch(Exception e){failures++;}}
            }catch(Exception e){failures++;}
            Collections.sort(rows,(a,b)->Long.compare(b.cache,a.cache));final int failed=failures;
            runOnUiThread(()->{if(gen!=generation||isFinishing())return;body.removeViewAt(body.getChildCount()-1);
                text(body,tr("Ordenadas por caché. Toca una app y entra a Almacenamiento → Borrar caché.","Sorted by cache size. Tap an app and choose Storage → Clear cache."),14,MUTED,false);
                if(failed>0)text(body,tr("No se pudo medir la caché de ","Could not measure cache for ")+failed+tr(" aplicaciones."," apps."),13,MUTED,false);
                if(rows.isEmpty())text(body,tr("No hay mediciones disponibles.","No measurements available."),14,MUTED,false);
                for(CacheRow row:rows)button(body,row.name+tr(" · caché "," · cache ")+bytes(row.cache),()->appSettings(row.pkg));
                button(body,tr("Actualizar análisis","Refresh analysis"),()->cacheReport());
            });
        }).start();
    }
    private boolean isCleanupCandidate(String name){
        if(name==null)return false;String n=name.toLowerCase(Locale.ROOT);
        return n.endsWith(".apk")||n.endsWith(".tmp")||n.endsWith(".temp");
    }
    private void bulkDelete(Uri tree,List<Doc> docs){
        final ArrayList<Doc> targets=new ArrayList<>();long estimate=0;
        for(Doc d:docs)if(selectedDocs.contains(d.id)&&(d.flags&DocumentsContract.Document.FLAG_SUPPORTS_DELETE)!=0){targets.add(d);estimate+=d.size;}
        if(targets.isEmpty()){toast(tr("Selecciona archivos que se puedan eliminar.","Select deletable files."));return;}
        StringBuilder names=new StringBuilder();for(int i=0;i<Math.min(8,targets.size());i++)names.append("\n• ").append(targets.get(i).name);if(targets.size()>8)names.append(tr("\n… y ","\n… and ")).append(targets.size()-8).append(tr(" más"," more"));
        new AlertDialog.Builder(this).setTitle(tr("¿Eliminar ","Delete ")+targets.size()+tr(" archivos?"," files?")).setMessage(tr("Tamaño estimado: ","Estimated size: ")+bytes(estimate)+tr(". La eliminación puede ser irreversible. Revisa que no necesites los archivos.",". Deletion may be irreversible. Make sure you do not need these files.")+names).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Eliminar","Delete"),(d,w)->{
            base("deleteResult",tr("Resultado de limpieza","Cleanup result"),tr("Eliminando solo los archivos que seleccionaste…","Deleting only the selected files…"));final int gen=generation;final long before=availableDisk();
            new Thread(()->{long removed=0;int count=0,failed=0;
                for(Doc doc:targets){try{if(DocumentsContract.deleteDocument(getContentResolver(),DocumentsContract.buildDocumentUriUsingTree(tree,doc.id))){count++;removed+=doc.size;}else failed++;}catch(Exception e){failed++;}}
                final long sum=removed;final int ok=count,errors=failed;final long after=availableDisk();
                runOnUiThread(()->{if(gen!=generation||isFinishing())return;LinearLayout p=card();text(p,ok+tr(" archivos eliminados"," files deleted"),22,ACCENT,true);text(p,tr("Tamaño de archivos: ","File size: ")+bytes(sum),16,INK,true);text(p,tr("Espacio interno antes: ","Internal free space before: ")+bytes(before)+tr("\nDespués: ","\nAfter: ")+bytes(after)+tr("\nVariación: ","\nChange: ")+delta(before,after),14,MUTED,false);if(errors>0)text(p,errors+tr(" archivos no se pudieron eliminar."," files could not be deleted."),14,INK,false);text(p,tr("Si la carpeta está en una tarjeta SD, su espacio no se refleja en la memoria interna.","If the folder is on an SD card, its space is not reflected in internal storage."),13,MUTED,false);button(body,tr("Volver a analizar","Scan again"),()->scan(tree));button(body,tr("Inicio","Home"),()->home());});
            }).start();
        }).show();
    }


    private void guide(){base("guide",tr("Optimización segura","Safe optimization"),tr("Perfil ","Profile ")+profileName()+" · "+model()+tr(". Cada cambio es opcional.",". Each change is optional."));
        StatFs fs=new StatFs(Environment.getDataDirectory().getPath());LinearLayout summary=card();text(summary,advice(memory(),fs.getAvailableBytes(),fs.getTotalBytes()),17,ACCENT,true);if("autonomia".equals(profile))button(summary,tr("Abrir ahorro de batería","Open battery saver"),()->open(Settings.ACTION_BATTERY_SAVER_SETTINGS,Settings.ACTION_SETTINGS));if("rendimiento".equals(profile))button(summary,tr("Ajustar animaciones","Adjust animations"),()->open(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,Settings.ACTION_DEVICE_INFO_SETTINGS));
        LinearLayout a=card();text(a,tr("1 · Liberar almacenamiento","1 · Free storage"),19,INK,true);text(a,tr("Deja espacio libre eliminando archivos innecesarios. En las aplicaciones, elige Borrar caché, no Borrar datos si quieres conservar tu información.","Free space by removing unnecessary files. In app settings, choose Clear cache rather than Clear data to keep your information."),14,MUTED,false);button(a,tr("Abrir administrador de almacenamiento","Open storage manager"),()->open("android.os.storage.action.MANAGE_STORAGE",Settings.ACTION_INTERNAL_STORAGE_SETTINGS));button(a,tr("Buscar archivos grandes","Find large files"),()->{cleanupScan=false;pick();});
        LinearLayout b=card();text(b,tr("2 · Reducir carga de aplicaciones","2 · Reduce app load"),19,INK,true);text(b,tr("Desinstala aplicaciones que no utilizas. En los ajustes de cada app, revisa las opciones de batería o desactivación si están disponibles. Evita cerrar todos los procesos repetidamente.","Uninstall unused apps. Review battery and disable options in app settings when available. Avoid repeatedly closing all processes."),14,MUTED,false);button(b,tr("Ver aplicaciones instaladas","View installed apps"),()->apps());
        LinearLayout c=card();text(c,tr("3 · Animaciones y pantalla","3 · Animations and display"),19,INK,true);text(c,tr("Para una interfaz más ágil, en Opciones de desarrollador cambia las tres escalas de animación a 0,5x o desactívalas. Si no aparecen, activa el menú tocando siete veces Número de compilación en Información de software. No cambies otros ajustes.","For a snappier interface, set the three animation scales to 0.5x or off in Developer options. If hidden, tap Build number seven times in Software information. Do not change other settings."),14,MUTED,false);button(c,tr("Opciones de desarrollador","Developer options"),()->open(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,Settings.ACTION_DEVICE_INFO_SETTINGS));button(c,tr("Ajustes de pantalla","Display settings"),()->open(Settings.ACTION_DISPLAY_SETTINGS,Settings.ACTION_SETTINGS));
        LinearLayout d=card();text(d,tr("4 · Batería","4 · Battery"),19,INK,true);text(d,tr("Reduce brillo y limita la actividad innecesaria. El ahorro de batería puede reducir el rendimiento y retrasar notificaciones: úsalo cuando necesites autonomía.","Reduce brightness and unnecessary activity. Battery saver may reduce performance and delay notifications: use it when battery life matters."),14,MUTED,false);button(d,tr("Abrir ahorro de batería","Open battery saver"),()->open(Settings.ACTION_BATTERY_SAVER_SETTINGS,Settings.ACTION_SETTINGS));
    }
    private void open(String action,String fallback){try{startActivity(new Intent(action));}catch(Exception e){try{startActivity(new Intent(fallback));}catch(Exception x){toast(tr("Este ajuste no está disponible en tu versión de Android.","This setting is unavailable on your Android version."));}}}
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private static final class AppRow{String name,pkg;long size;AppRow(String n,String p,long s){name=n;pkg=p;size=s;}}
    private void apps(){base("apps",tr("Aplicaciones","Apps"),tr("Aplicaciones visibles, ordenadas por tamaño del APK. No incluye datos ni caché. Toca una para abrir sus ajustes.","Visible apps sorted by APK size, excluding data and cache. Tap one to open settings."));text(body,tr("Cargando…","Loading…"),14,MUTED,false);final int gen=generation;
        new Thread(()->{List<AppRow> rows=new ArrayList<>();PackageManager pm=getPackageManager();try{for(ApplicationInfo app:pm.getInstalledApplications(0)){if((app.flags&ApplicationInfo.FLAG_SYSTEM)!=0&&(app.flags&ApplicationInfo.FLAG_UPDATED_SYSTEM_APP)==0)continue;if(app.packageName.equals(getPackageName()))continue;long s=app.sourceDir==null?0:new File(app.sourceDir).length();if(app.splitSourceDirs!=null)for(String path:app.splitSourceDirs)s+=new File(path).length();rows.add(new AppRow(app.loadLabel(pm).toString(),app.packageName,s));}Collections.sort(rows,(a,b)->Long.compare(b.size,a.size));}catch(Exception ignored){}
            runOnUiThread(()->{if(gen!=generation||isFinishing())return;body.removeViewAt(body.getChildCount()-1);text(body,rows.size()+tr(" aplicaciones de usuario o actualizadas visibles"," visible user or updated apps"),13,MUTED,false);for(AppRow app:rows){button(body,app.name+" · "+bytes(app.size),()->{try{startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+app.pkg)));}catch(Exception e){toast(tr("No se pudieron abrir los ajustes.","Could not open settings."));}});}showFact("apps");});
        }).start();}
    private void pick(){try{startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_WRITE_URI_PERMISSION),PICK_FOLDER);}catch(Exception e){toast(tr("No se encontró el selector de carpetas de Android.","Android folder picker not found."));}}
    @Override protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(request==303){String id=pendingProfile;boolean sync=pendingSync;pendingProfile=null;if(id!=null)executeProfile(id,Settings.System.canWrite(this),sync);return;}if(request==PICK_FOLDER&&result==RESULT_OK&&data!=null&&data.getData()!=null){selectedTree=data.getData();scan(selectedTree);}}
    private static final class Doc{String id,name;long size;int flags;Doc(String i,String n,long s,int f){id=i;name=n;size=s;flags=f;}}
    private void scan(Uri tree){base("files",cleanupScan?tr("APK y temporales","APKs and temporary files"):tr("Archivos grandes","Large files"),tr("Solo se revisa la carpeta que seleccionaste. Ningún archivo está marcado inicialmente.","Only the selected folder is scanned. No files are initially selected."));lastScan=tree;lastScanMode=cleanupScan;selectedDocs.clear();final boolean candidates=cleanupScan;text(body,candidates?tr("Buscando APK y posibles temporales…","Finding APKs and possible temporary files…"):tr("Analizando archivos de 5 MB o más…","Scanning files of 5 MB or larger…"),14,MUTED,false);final int gen=generation;
        new Thread(()->{ArrayList<Doc> found=new ArrayList<>();ArrayDeque<String> pending=new ArrayDeque<>();HashSet<String> seen=new HashSet<>();int visited=0;boolean partial=false;try{pending.add(DocumentsContract.getTreeDocumentId(tree));while(!pending.isEmpty()&&visited<3000){if(gen!=generation)return;String parent=pending.removeFirst();if(!seen.add(parent))continue;Uri children=DocumentsContract.buildChildDocumentsUriUsingTree(tree,parent);String[] columns={DocumentsContract.Document.COLUMN_DOCUMENT_ID,DocumentsContract.Document.COLUMN_DISPLAY_NAME,DocumentsContract.Document.COLUMN_MIME_TYPE,DocumentsContract.Document.COLUMN_SIZE,DocumentsContract.Document.COLUMN_FLAGS};try(Cursor cursor=getContentResolver().query(children,columns,null,null,null)){if(cursor==null){partial=true;continue;}while(cursor.moveToNext()){if(gen!=generation)return;if(visited>=3000){partial=true;break;}visited++;String id=cursor.getString(0),name=cursor.getString(1),mime=cursor.getString(2);if(id==null)continue;if(DocumentsContract.Document.MIME_TYPE_DIR.equals(mime)){pending.addLast(id);continue;}long size=cursor.isNull(3)?-1:cursor.getLong(3);if(size>=0&&(candidates?isCleanupCandidate(name):size>=5*MB))found.add(new Doc(id,name==null?tr("Archivo","File"):name,size,cursor.getInt(4)));}}catch(Exception ex){partial=true;}}if(!pending.isEmpty())partial=true;}catch(Exception e){partial=true;}Collections.sort(found,(a,b)->Long.compare(b.size,a.size));final boolean incomplete=partial;final int count=visited;runOnUiThread(()->{if(gen!=generation||isFinishing())return;body.removeViewAt(body.getChildCount()-1);text(body,count+tr(" elementos revisados · "," items scanned · ")+found.size()+tr(" coincidencias"," matches"),14,INK,true);if(incomplete)text(body,tr("Revisión parcial: límite de 3000 elementos o acceso restringido.","Partial scan: 3,000-item limit or restricted access."),13,MUTED,false);if(found.isEmpty())text(body,tr("No se encontraron archivos que coincidan.","No matching files found."),14,MUTED,false);if(found.size()>100)text(body,tr("Se muestran los 100 archivos más grandes.","Showing the 100 largest files."),13,MUTED,false);if(candidates)text(body,tr("Los instaladores APK pueden ser respaldos útiles. Los temporales pueden estar en uso. Revisa antes de eliminar.","APK installers may be useful backups. Temporary files may be in use. Review before deleting."),14,MUTED,false);final TextView selected=text(body,tr("0 seleccionados","0 selected"),14,ACCENT,true);button(body,tr("Eliminar seleccionados","Delete selected"),()->bulkDelete(tree,found));final ArrayList<CheckBox> boxes=new ArrayList<>();selectionTools(body,boxes);for(int i=0;i<Math.min(100,found.size());i++){Doc doc=found.get(i);CheckBox cb=new CheckBox(this);boxes.add(cb);cb.setText(doc.name+" · "+bytes(doc.size));cb.setTextColor(INK);cb.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENT));cb.setEnabled((doc.flags&DocumentsContract.Document.FLAG_SUPPORTS_DELETE)!=0);body.addView(cb);cb.setOnCheckedChangeListener((v,checked)->{if(checked)selectedDocs.add(doc.id);else selectedDocs.remove(doc.id);long sum=0;for(Doc item:found)if(selectedDocs.contains(item.id))sum+=item.size;selected.setText(selectedDocs.size()+tr(" seleccionados · "," selected · ")+bytes(sum));});button(body,tr("Revisar archivo","Review file"),()->document(tree,doc));}button(body,tr("Elegir otra carpeta","Choose another folder"),()->pick());});}).start();}
    private void document(Uri tree,Doc doc){Uri uri=DocumentsContract.buildDocumentUriUsingTree(tree,doc.id);AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle(doc.name).setMessage(tr("Tamaño: ","Size: ")+bytes(doc.size)+tr("\nPuedes abrirlo para comprobar su contenido antes de eliminarlo.","\nOpen the file to check its contents before deleting.")).setNegativeButton(tr("Cancelar","Cancel"),null).setNeutralButton(tr("Abrir","Open"),(d,w)->{try{String type=getContentResolver().getType(uri);Intent i=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,type==null?"*/*":type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);startActivity(i);}catch(Exception e){toast(tr("No se pudo abrir el archivo.","Could not open the file."));}});if((doc.flags&DocumentsContract.Document.FLAG_SUPPORTS_DELETE)!=0)b.setPositiveButton(tr("Eliminar…","Delete…"),(d,w)->new AlertDialog.Builder(this).setTitle(tr("¿Eliminar definitivamente?","Delete permanently?")).setMessage(doc.name+tr("\nLa eliminación puede ser irreversible.","\nDeletion may be irreversible.")).setNegativeButton(tr("Cancelar","Cancel"),null).setPositiveButton(tr("Eliminar","Delete"),(a,c)->{try{if(DocumentsContract.deleteDocument(getContentResolver(),uri)){toast(tr("Archivo eliminado.","File deleted."));scan(tree);}else toast(tr("No se pudo eliminar.","Could not delete."));}catch(Exception e){toast(tr("No hay permiso para eliminar el archivo.","Permission to delete the file was denied."));}}).show());b.show();}
}
