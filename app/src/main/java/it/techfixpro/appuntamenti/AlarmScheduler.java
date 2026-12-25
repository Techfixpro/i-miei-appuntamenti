package it.techfixpro.appuntamenti;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import java.time.LocalDateTime;
import java.time.ZoneId;

public final class AlarmScheduler {
    public static long at(AppointmentStore.Event e){
        try{return LocalDateTime.parse(e.date+"T"+e.time).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();}
        catch(Exception ex){return 0;}
    }
    private static PendingIntent pi(Context c,String id,String kind){
        Intent i=new Intent(c,ReminderReceiver.class);
        i.setAction("it.techfixpro.appuntamenti.REMIND."+kind+"."+id);
        i.putExtra("id",id);i.putExtra("kind",kind);
        return PendingIntent.getBroadcast(c,(id+kind).hashCode(),i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    private static void scheduleAt(Context c,String id,String kind,long t){
        if(t<=System.currentTimeMillis())return;
        AlarmManager a=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        try{
            if(Build.VERSION.SDK_INT<31||a.canScheduleExactAlarms())a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,pi(c,id,kind));
            else a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,pi(c,id,kind));
        }catch(SecurityException ex){a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,t,pi(c,id,kind));}
    }
    public static void schedule(Context c,AppointmentStore.Event e){
        cancel(c,e.id);
        long when=at(e);
        if(when==0)return;
        scheduleAt(c,e.id,"before",when-e.minutesBefore*60_000L);
        scheduleAt(c,e.id,"now",when);
    }
    public static void cancel(Context c,String id){
        AlarmManager a=(AlarmManager)c.getSystemService(Context.ALARM_SERVICE);
        for(String kind:new String[]{"before","now"})a.cancel(pi(c,id,kind));
    }
    public static void rescheduleAll(Context c){for(AppointmentStore.Event e:AppointmentStore.all(c))schedule(c,e);}
    private AlarmScheduler(){}
}
