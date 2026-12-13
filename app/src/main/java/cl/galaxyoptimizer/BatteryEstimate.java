
package cl.galaxyoptimizer;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.BatteryManager;
import android.os.Build;
import java.io.*;
import java.util.*;

final class BatteryEstimate {
    final SharedPreferences prefs;
    final Context context;
    BatteryEstimate(Context c){context=c; prefs=c.getSharedPreferences("battery_estimates",Context.MODE_PRIVATE);}
    static final class Sample {
        final double percent,mah; final boolean plugged; final long time;
        Sample(double p,double m,boolean charging,long t){percent=p;mah=m;plugged=charging;time=t;}
        boolean valid(){return percent>=0&&percent<=100&&mah>0&&mah<=30000;}
    }
    static double readMah(String name){
        try(BufferedReader r=new BufferedReader(new FileReader("/sys/class/power_supply/battery/"+name))){
            double v=Double.parseDouble(r.readLine().trim())/1000.0;
            return v>=300&&v<=30000?v:-1;
        }catch(Exception e){return -1;}
    }
    Sample sample(){
        Intent i=context.registerReceiver(null,new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        BatteryManager bm=(BatteryManager)context.getSystemService(Context.BATTERY_SERVICE);
        if(i==null||bm==null)return new Sample(-1,-1,false,System.currentTimeMillis());
        int level=i.getIntExtra(BatteryManager.EXTRA_LEVEL,-1),scale=i.getIntExtra(BatteryManager.EXTRA_SCALE,-1);
        long q=bm.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER);
        double mah=q>0&&q<=30000000L?q/1000.0:-1;
        return new Sample(scale>0&&level>=0?100.0*level/scale:-1,mah,i.getIntExtra(BatteryManager.EXTRA_PLUGGED,0)>0,System.currentTimeMillis());
    }
    double design(){
        int manual=prefs.getInt("design_override",0);if(manual>0)return manual;
        double driver=readMah("charge_full_design");if(driver>0)return driver;
        String model=Build.MODEL.toUpperCase(Locale.ROOT);
        if(model.startsWith("SM-J260")||model.startsWith("SM-G532"))return 2600;
        if(model.startsWith("SM-A115"))return 4000;
        if(model.startsWith("SM-A022"))return 5000;
        return -1;
    }
    String designSource(){
        if(prefs.getInt("design_override",0)>0)return "manual";
        if(readMah("charge_full_design")>0)return "driver";
        return design()>0?"model":"unknown";
    }
    static boolean plausible(double full,double design){return full>=200&&full<=30000&&(design<=0||(full/design>=0.15&&full/design<=1.3));}
    double direct(){
        double full=readMah("charge_full"),d=readMah("charge_full_design");
        return d>0&&plausible(full,d)?full:-1;
    }
    static double instant(Sample s,double design){
        if(!s.valid()||s.percent<50||s.percent>100)return -1;
        double full=s.mah*100/s.percent;return plausible(full,design)?full:-1;
    }
    static double session(Sample start,Sample end,double design){
        double delta=end.percent-start.percent;long ms=end.time-start.time;
        if(!start.valid()||!end.valid()||!start.plugged||!end.plugged||delta<20||ms<10*60*1000L||ms>24*60*60*1000L||end.mah<=start.mah)return -1;
        double full=(end.mah-start.mah)*100/delta;
        return plausible(full,design)?full:-1;
    }
    boolean hasStart(){return prefs.contains("start_time");}
    boolean begin(Sample s){
        if(!s.valid()||!s.plugged||s.percent>80)return false;
        prefs.edit().putString("start_percent",Double.toString(s.percent)).putString("start_mah",Double.toString(s.mah)).putLong("start_time",s.time).apply();return true;
    }
    Sample start(){
        try{return new Sample(Double.parseDouble(prefs.getString("start_percent","-1")),Double.parseDouble(prefs.getString("start_mah","-1")),true,prefs.getLong("start_time",0));}
        catch(Exception e){return new Sample(-1,-1,false,0);}
    }
    void cancel(){prefs.edit().remove("start_time").remove("start_percent").remove("start_mah").apply();}
    List<Double> history(){
        ArrayList<Double> out=new ArrayList<>();double d=design();
        for(String x:prefs.getString("history","").split(",")){try{double v=Double.parseDouble(x);if(plausible(v,d))out.add(v);}catch(Exception ignored){}}
        return out;
    }
    double finish(Sample end){
        if(!hasStart())return -1;
        double result=session(start(),end,design());
        if(result>0){List<Double> h=history();h.add(result);while(h.size()>12)h.remove(0);StringBuilder b=new StringBuilder();for(double v:h){if(b.length()>0)b.append(",");b.append(v);}prefs.edit().putString("history",b.toString()).apply();cancel();}
        return result;
    }
    static double median(List<Double> h){if(h.isEmpty())return -1;ArrayList<Double> s=new ArrayList<>(h);Collections.sort(s);int i=s.size()/2;return s.size()%2==0?(s.get(i-1)+s.get(i))/2:s.get(i);}
    void setDesign(int value){prefs.edit().putInt("design_override",value).apply();}
    void reset(){prefs.edit().remove("history").apply();cancel();}
}
