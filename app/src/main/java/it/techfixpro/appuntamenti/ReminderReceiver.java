package it.techfixpro.appuntamenti;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.AudioAttributes;
import android.net.Uri;
import android.os.Build;

public class ReminderReceiver extends BroadcastReceiver {
    public static void channels(Context c){
        if(Build.VERSION.SDK_INT<26)return;
        NotificationManager mgr=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        create(c,mgr,"dolce","Campanellini dolci",R.raw.melodia_dolce);
        create(c,mgr,"allegra","Melodia allegra",R.raw.melodia_allegra);
    }
    private static void create(Context c,NotificationManager mgr,String code,String name,int res){
        String id="appointments_"+code+"_v1";
        NotificationChannel ch=new NotificationChannel(id,name,NotificationManager.IMPORTANCE_HIGH);
        ch.setDescription("Promemoria degli appuntamenti, con avviso a comparsa e suoneria");
        Uri uri=Uri.parse("android.resource://"+c.getPackageName()+"/"+res);
        ch.setSound(uri,new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
        ch.enableVibration(true);
        ch.setVibrationPattern(new long[]{0,250,120,350});
        mgr.createNotificationChannel(ch);
    }
    @Override public void onReceive(Context c,Intent intent){
        String id=intent.getStringExtra("id");String kind=intent.getStringExtra("kind");
        if(id==null||kind==null)return;
        AppointmentStore.Event e=AppointmentStore.find(c,id);
        if(e==null)return;
        long when=AlarmScheduler.at(e);
        if("before".equals(kind)&&System.currentTimeMillis()>=when+60_000)return;
        channels(c);
        NotificationManager mgr=(NotificationManager)c.getSystemService(Context.NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=PackageManager.PERMISSION_GRANTED)return;
        Intent open=new Intent(c,MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.putExtra("appointmentId",id);
        PendingIntent tapped=PendingIntent.getActivity(c,id.hashCode(),open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        String title="before".equals(kind)?"Tra "+friendly(e.minutesBefore)+": "+e.title:"È il momento: "+e.title;
        String details=e.date+" alle "+e.time+(e.notes.isEmpty()?"":" · "+e.notes);
        String channel="appointments_"+("allegra".equals(e.ringtone)?"allegra":"dolce")+"_v1";
        Notification n=new Notification.Builder(c,channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title).setContentText(details)
            .setStyle(new Notification.BigTextStyle().bigText(details))
            .setCategory(Notification.CATEGORY_REMINDER)
            .setPriority(Notification.PRIORITY_HIGH)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setAutoCancel(true).setContentIntent(tapped).build();
        mgr.notify((id+kind).hashCode(),n);
    }
    private static String friendly(int minutes){
        if(minutes==1440)return "1 giorno";
        if(minutes>=60)return (minutes/60)+" ora"+(minutes>60?"e":"");
        return minutes+" minuti";
    }
}
