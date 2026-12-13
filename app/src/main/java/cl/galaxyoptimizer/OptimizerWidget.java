package cl.galaxyoptimizer;

import android.app.ActivityManager;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.widget.RemoteViews;
import java.util.*;

public final class OptimizerWidget extends AppWidgetProvider {
    private static final String REFRESH="cl.galaxyoptimizer.widget.REFRESH";
    private static final String CLEAN="cl.galaxyoptimizer.widget.CLEAN";
    static final String ENTRY="optimizer_entry";
    private static final boolean UNIVERSAL=true;

    static final String[] COLORS={"default","blue","green","red","purple","pink","orange","yellow","gray"};
    private static final int[] DARK={0,0xff8ab4ff,0xff78ddc1,0xffff777f,0xffbd9aff,0xfff49bc8,0xffffad76,0xfff3d56b,0xffc4ccd6};
    private static final int[] LIGHT={0,0xff174f9c,0xff126b50,0xffb02738,0xff633bb0,0xffa42f70,0xffa34c15,0xff796000,0xff465466};
    static String colorKey(Context c){return c.getSharedPreferences("MainActivity",Context.MODE_PRIVATE).getString("accent","default");}
    static int accent(Context c,boolean light){
        return previewAccent(colorKey(c),light);
    }
    static int previewAccent(String key,boolean light){
        for(int i=1;i<COLORS.length;i++)if(COLORS[i].equals(key))return light?LIGHT[i]:DARK[i];
        return UNIVERSAL?(light?0xff174f9c:0xff8ab4ff):(light?0xff126b50:0xff78ddc1);
    }

    static Set<String> selected(Context c){
        return new HashSet<>(c.getSharedPreferences("widget",Context.MODE_PRIVATE).getStringSet("packages",Collections.emptySet()));
    }
    static void save(Context c,Set<String> set){
        c.getSharedPreferences("widget",Context.MODE_PRIVATE).edit().putStringSet("packages",new HashSet<>(set)).apply();refresh(c);
    }
    private static boolean english(Context c){
        String l=c.getSharedPreferences("MainActivity",Context.MODE_PRIVATE).getString("language","system");
        return "en".equals(l)||("system".equals(l)&&!"es".equals(Locale.getDefault().getLanguage()));
    }
    private static String tr(Context c,String es,String en){return english(c)?en:es;}


    static Set<String> protectedApps(Context c){
        return new HashSet<>(c.getSharedPreferences("protection",Context.MODE_PRIVATE).getStringSet("packages",Collections.emptySet()));
    }
    static void saveProtected(Context c,Set<String> set){
        c.getSharedPreferences("protection",Context.MODE_PRIVATE).edit().putStringSet("packages",new HashSet<>(set)).apply();
    }
    static boolean isProtected(Context c,String pkg){return protectedApps(c).contains(pkg);}

    static Set<String> quickTargets(Context c){
        Set<String> protectedSet=protectedApps(c);
        Set<String> saved=selected(c);
        Set<String> out=new LinkedHashSet<>();PackageManager pm=c.getPackageManager();
        String ime=android.provider.Settings.Secure.getString(c.getContentResolver(),android.provider.Settings.Secure.DEFAULT_INPUT_METHOD);
        android.content.pm.ResolveInfo home=pm.resolveActivity(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME),PackageManager.MATCH_DEFAULT_ONLY);
        String launcher=home==null||home.activityInfo==null?"":home.activityInfo.packageName;
        for(ApplicationInfo a:pm.getInstalledApplications(0)){
            String pkg=a.packageName,lower=pkg.toLowerCase(Locale.ROOT);
            if(protectedSet.contains(pkg)||pkg.equals(c.getPackageName())||pkg.equals(launcher)||(ime!=null&&ime.startsWith(pkg+"/"))||(a.flags&(ApplicationInfo.FLAG_SYSTEM|ApplicationInfo.FLAG_UPDATED_SYSTEM_APP))!=0||pm.getLaunchIntentForPackage(pkg)==null)continue;
            if(!saved.isEmpty()&&!saved.contains(pkg))continue;
            if(saved.isEmpty()&&(lower.contains("whatsapp")||lower.contains("messaging")||lower.contains("telegram")||lower.contains("signal")||lower.contains("spotify")||lower.contains("music")||lower.contains("phone")||lower.contains("clock")||lower.contains("alarm")||lower.contains("keyboard")||lower.contains("launcher")||lower.contains("download")||lower.contains("navigation")||lower.contains("vpn")||lower.contains("discord")||lower.contains("mail")))continue;
            out.add(pkg);
        }
        return out;
    }
    static int requestCleanup(Context c){
        if(Build.VERSION.SDK_INT>=34)return 0;
        ActivityManager am=(ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE);int count=0;
        long start=android.os.SystemClock.elapsedRealtime();
        for(String pkg:quickTargets(c)){
            if(android.os.SystemClock.elapsedRealtime()-start>3000)break;
            if(isProtected(c,pkg))continue;
            try{am.killBackgroundProcesses(pkg);count++;}catch(Exception ignored){}
        }
        return count;
    }
    private static String result(Context c){return c.getSharedPreferences("widget",Context.MODE_PRIVATE).getString("last_result","");}

    private static String size(long b){
        if(b>=1000000000L)return String.format(Locale.getDefault(),"%.1f GB",b/1000000000.0);
        return String.format(Locale.getDefault(),"%.0f MB",b/1000000.0);
    }
    private static int pct(long used,long total){return total<=0?0:(int)Math.max(0,Math.min(100,Math.round(100.0*used/total)));}
    private static long available(Context c){
        ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();((ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(m);return m.availMem;
    }
    private static PendingIntent activity(Context c,String entry,int code){
        Intent i=new Intent(c,MainActivity.class).putExtra(ENTRY,entry).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        return PendingIntent.getActivity(c,code,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    private static PendingIntent broadcast(Context c,String action,int code){
        return PendingIntent.getBroadcast(c,code,new Intent(c,OptimizerWidget.class).setAction(action),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static void refresh(Context c){
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        int[] ids=m.getAppWidgetIds(new ComponentName(c,OptimizerWidget.class));
        for(int id:ids)render(c,m,id);
    }
    private static void render(Context c,AppWidgetManager manager,int id){
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.optimizer_widget);
        ActivityManager.MemoryInfo m=new ActivityManager.MemoryInfo();((ActivityManager)c.getSystemService(Context.ACTIVITY_SERVICE)).getMemoryInfo(m);
        long used=Math.max(0,m.totalMem-m.availMem);int p=pct(used,m.totalMem);
        v.setTextViewText(R.id.widget_ram,size(used)+" · "+p+"%");
        v.setProgressBar(R.id.widget_progress,100,p,false);
        int accent=accent(c,false);

        v.setTextColor(R.id.widget_settings,accent);
        v.setTextColor(R.id.widget_refresh,accent);

        v.setTextColor(R.id.widget_action,accent);
        
        v.setTextViewText(R.id.widget_refresh,"↻");
        v.setContentDescription(R.id.widget_refresh,tr(c,"Actualizar","Refresh"));
        v.setTextViewText(R.id.widget_settings,"⚙");v.setContentDescription(R.id.widget_settings,tr(c,"Configurar","Configure"));v.setContentDescription(R.id.widget_ram,tr(c,"RAM utilizada","RAM used")+" "+size(used)+" · "+p+"%");
        v.setTextViewText(R.id.widget_action,Build.VERSION.SDK_INT>=34?tr(c,"Gestionar RAM","Manage RAM"):tr(c,"Liberar RAM","Free RAM"));
        v.setOnClickPendingIntent(R.id.widget_refresh,broadcast(c,REFRESH,1));
        v.setOnClickPendingIntent(R.id.widget_settings,activity(c,"widget",2));
        v.setOnClickPendingIntent(R.id.widget_ram,activity(c,"spec_ram",3));
        boolean quick=Build.VERSION.SDK_INT<34;
        v.setOnClickPendingIntent(R.id.widget_action,quick?broadcast(c,CLEAN,4):activity(c,"ram",5));
        android.os.Bundle opts=manager.getAppWidgetOptions(id);
        int height=opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,160);
        boolean expanded=height>=175;
        v.setViewVisibility(R.id.widget_extra,UNIVERSAL?android.view.View.VISIBLE:android.view.View.GONE);
        if(UNIVERSAL){
            Intent b=c.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int level=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=b==null?-1:b.getIntExtra(BatteryManager.EXTRA_SCALE,-1),temp=b==null?Integer.MIN_VALUE:b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE,Integer.MIN_VALUE);
            v.setTextViewText(R.id.widget_battery,(level>=0&&scale>0?pct(level,scale)+"%":"—"));
            v.setTextViewText(R.id.widget_temp,(temp==Integer.MIN_VALUE?"—":String.format(Locale.getDefault(),"%.1f °C",temp/10.0)));
            StatFs disk=new StatFs(Environment.getDataDirectory().getPath());long dused=disk.getTotalBytes()-disk.getAvailableBytes();
            v.setTextViewText(R.id.widget_storage,size(dused)+" · "+pct(dused,disk.getTotalBytes())+"%");
            v.setViewVisibility(R.id.widget_temp,expanded?android.view.View.VISIBLE:android.view.View.GONE);
            v.setViewVisibility(R.id.widget_storage,expanded?android.view.View.VISIBLE:android.view.View.GONE);
            v.setContentDescription(R.id.widget_battery,tr(c,"Batería","Battery")+" "+(level>=0&&scale>0?pct(level,scale)+"%":"—"));
            v.setContentDescription(R.id.widget_temp,tr(c,"Temperatura","Temperature")+" "+(temp==Integer.MIN_VALUE?"—":String.format(Locale.getDefault(),"%.1f °C",temp/10.0)));
            v.setContentDescription(R.id.widget_storage,tr(c,"Almacenamiento ocupado","Used storage")+" "+size(dused));
            v.setOnClickPendingIntent(R.id.widget_battery,activity(c,"spec_battery",6));
            v.setOnClickPendingIntent(R.id.widget_temp,activity(c,"spec_battery",6));
            v.setOnClickPendingIntent(R.id.widget_storage,activity(c,"spec_storage",7));
        }else{
            v.setViewVisibility(R.id.widget_extra,android.view.View.GONE);
        }
        v.setTextViewText(R.id.widget_time,result(c));v.setViewVisibility(R.id.widget_time,android.view.View.GONE);v.setContentDescription(R.id.widget_action,tr(c,"Liberar RAM","Free RAM")+(result(c).isEmpty()?"":": "+result(c)));
        manager.updateAppWidget(id,v);
    }
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids){for(int id:ids)render(c,m,id);}
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle options){render(c,m,id);}
    @Override public void onReceive(Context c,Intent i){
        String action=i.getAction();
        if(REFRESH.equals(action)){c.getSharedPreferences("widget",Context.MODE_PRIVATE).edit().remove("last_result").apply();refresh(c);return;}
        if(CLEAN.equals(action)){
            if(Build.VERSION.SDK_INT>=34){refresh(c);return;}

            final PendingResult pending=goAsync();
            Context app=c.getApplicationContext();
            new Thread(()->{
                try{
                    long before=available(app);int requests=requestCleanup(app);
                    Thread.sleep(1000);
                    long after=available(app);
                    String message=tr(app,"RAM libre: ","Free RAM: ")+size(before)+" → "+size(after)+" · "+requests+" "+tr(app,"solicitudes","requests");
                    app.getSharedPreferences("widget",Context.MODE_PRIVATE).edit().putString("last_result",message).apply();
                    refresh(app);
                }catch(Exception e){app.getSharedPreferences("widget",Context.MODE_PRIVATE).edit().putString("last_result",tr(app,"No se pudo completar","Could not complete")).apply();refresh(app);}finally{pending.finish();}
            }).start();return;
        }
        super.onReceive(c,i);
    }
}
