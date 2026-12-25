package it.techfixpro.appuntamenti;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.app.AlarmManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.ArrayAdapter;
import android.widget.TextView;
import android.widget.Toast;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class MainActivity extends Activity {
    private static final int DEEP=Color.rgb(17,62,53), TEAL=Color.rgb(37,115,93);
    private static final int PAPER=Color.rgb(246,248,246), INK=Color.rgb(34,49,41);
    private static final int MUTED=Color.rgb(104,120,110), AMBER=Color.rgb(230,173,88);
    private static final Locale IT=Locale.ITALIAN;
    private final String[] beforeNames={"5 minuti prima","15 minuti prima","30 minuti prima","1 ora prima","1 giorno prima"};
    private final int[] beforeMins={5,15,30,60,1440};
    private final String[] ringtoneNames={"Campanellini dolci","Melodia allegra"};
    private YearMonth month=YearMonth.now();
    private LocalDate selected=LocalDate.now();
    private LinearLayout body;
    private MediaPlayer preview;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().setStatusBarColor(DEEP);
        getWindow().setNavigationBarColor(PAPER);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        ReminderReceiver.channels(this);
        askNotificationPermission();
        draw();
        if(getIntent().getStringExtra("appointmentId")!=null){
            AppointmentStore.Event e=AppointmentStore.find(this,getIntent().getStringExtra("appointmentId"));
            if(e!=null){selected=LocalDate.parse(e.date);month=YearMonth.from(selected);draw();details(e);}
        }
    }
    @Override protected void onResume(){super.onResume();if(body!=null)draw();}
    @Override protected void onDestroy(){if(preview!=null)preview.release();super.onDestroy();}
    private int dp(float n){return Math.round(getResources().getDisplayMetrics().density*n);}
    private GradientDrawable bg(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private TextView label(String t,int size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(t);v.setTextColor(color);v.setTextSize(size);
        if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        return v;
    }
    private LinearLayout vertical(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.VERTICAL);return v;}
    private LinearLayout horizontal(){LinearLayout v=new LinearLayout(this);v.setOrientation(LinearLayout.HORIZONTAL);v.setGravity(Gravity.CENTER_VERTICAL);return v;}
    private void pad(View v,int l,int t,int r,int b){v.setPadding(dp(l),dp(t),dp(r),dp(b));}
    private Button btn(String text,int color){
        Button b=new Button(this);b.setText(text);b.setAllCaps
            (false);b.setTextSize(15);
        b.setTextColor(Color.WHITE);b.setBackground(bg(color,13));
        b.setMinHeight(dp(48));return b;
    }
    private LinearLayout card(){
        LinearLayout c=vertical();c.setBackground(bg(Color.WHITE,18));pad(c,16,16,16,16);
        c.setElevation(dp(2));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(14);
        body.addView(c,lp);return c;
    }
    private void draw(){
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(PAPER);
        body=vertical();pad(body,16,0,16,26);scroll.addView(body);setContentView(scroll);
        LinearLayout header=vertical();header.setBackground(bg(DEEP,22));pad(header,20,23,20,20);
        LinearLayout.LayoutParams h=new LinearLayout.LayoutParams(-1,-2);h.topMargin=dp(12);h.bottomMargin=dp(16);body.addView(header,h);
        TextView eyebrow=label("IL TUO TEMPO, ORGANIZZATO",12,Color.rgb(187,218,204),true);header.addView(eyebrow);
        TextView title=label("I Miei Appuntamenti",26,Color.WHITE,true);title.setPadding(0,dp(9),0,dp(10));header.addView(title);
        TextView subtitle=label("Calendario e promemoria con suoneria",13,Color.rgb(223,238,230),false);header.addView(subtitle);
        Button add=btn("＋   Nuovo appuntamento",TEAL);
        LinearLayout.LayoutParams ap=new LinearLayout.LayoutParams(-1,dp(51));ap.topMargin=dp(18);header.addView(add,ap);
        add.setOnClickListener(v->editor(null));

        showPermissions();
        LinearLayout calendar=card();
        LinearLayout row=horizontal();
        Button prev=btn("‹",TEAL);Button next=btn("›",TEAL);
        LinearLayout.LayoutParams nav=new LinearLayout.LayoutParams(dp(47),dp(44));row.addView(prev,nav);
        TextView monthTitle=label(month.getMonth().getDisplayName(TextStyle.FULL,IT)+" "+month.getYear(),19,INK,true);
        monthTitle.setGravity(Gravity.CENTER);row.addView(monthTitle,new LinearLayout.LayoutParams(0,-2,1));row.addView(next,new LinearLayout.LayoutParams(dp(47),dp(44)));
        prev.setOnClickListener(v->{month=month.minusMonths(1);selected=month.atDay(1);draw();});
        next.setOnClickListener(v->{month=month.plusMonths(1);selected=month.atDay(1);draw();});
        calendar.addView(row);
        GridLayout grid=new GridLayout(this);grid.setColumnCount(7);grid.setRowCount(7);
        LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(-1,-2);gp.topMargin=dp(12);calendar.addView(grid,gp);
        String[] wd={"L","M","M","G","V","S","D"};
        int screenWidth=getResources().getDisplayMetrics().widthPixels;
        int cw=Math.max(dp(35),(screenWidth-dp(82))/7);
        for(int i=0;i<wd.length;i++){TextView v=label(wd[i],12,MUTED,true);v.setGravity(Gravity.CENTER);GridLayout.LayoutParams wh=new GridLayout.LayoutParams(GridLayout.spec(0),GridLayout.spec(i));wh.width=cw;wh.height=dp(31);grid.addView(v,wh);}
        int offset=month.atDay(1).getDayOfWeek().getValue()-1;
        int days=month.lengthOfMonth();
        int cells=((offset+days+6)/7)*7;
        List<AppointmentStore.Event> events=AppointmentStore.all(this);
        for(int i=0;i<cells;i++){
            int day=i-offset+1;
            TextView v=label("",15,INK,false);v.setGravity(Gravity.CENTER);
            GridLayout.LayoutParams cell=new GridLayout.LayoutParams(GridLayout.spec(1+i/7),GridLayout.spec(i%7));cell.width=cw;cell.height=dp(48);cell.setMargins(dp(1),dp(2),dp(1),dp(2));grid.addView(v,cell);
            if(day<1||day>days)continue;
            LocalDate date=month.atDay(day);
            int n=0;for(AppointmentStore.Event e:events)if(e.date.equals(date.toString()))n++;
            v.setText(String.valueOf(day)+(n>0?" •":""));
            if(date.equals(selected)){v.setTextColor(Color.WHITE);v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);v.setBackground(bg(TEAL,12));}
            else if(date.equals(LocalDate.now())){v.setTextColor(TEAL);v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);v.setBackground(bg(Color.rgb(226,241,232),12));}
            v.setOnClickListener(w->{selected=date;draw();});
        }
        LinearLayout agenda=card();
        String selectedText=selected.getDayOfWeek().getDisplayName(TextStyle.FULL,IT)+" "+selected.getDayOfMonth()+" "+selected.getMonth().getDisplayName(TextStyle.FULL,IT);
        TextView dayTitle=label("Appuntamenti · "+selectedText,17,INK,true);agenda.addView(dayTitle);
        List<AppointmentStore.Event> daily=new ArrayList<>();for(AppointmentStore.Event e:events)if(e.date.equals(selected.toString()))daily.add(e);
        if(daily.isEmpty()){
            TextView empty=label("Nessun appuntamento in questa giornata.",14,MUTED,false);pad(empty,0,19,0,19);agenda.addView(empty);
        }else{
            for(AppointmentStore.Event e:daily){
                LinearLayout item=horizontal();item.setBackground(bg(Color.rgb(243,248,245),12));pad(item,12,12,10,12);
                LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(-1,-2);ip.topMargin=dp(10);agenda.addView(item,ip);
                TextView time=label(e.time,16,TEAL,true);item.addView(time,new LinearLayout.LayoutParams(dp(58),-2));
                LinearLayout info=vertical();TextView name=label(e.title,15,INK,true);info.addView(name);
                TextView rem=label("Avviso "+beforeNames[indexOf(e.minutesBefore)].toLowerCase(IT),12,MUTED,false);info.addView(rem);
                item.addView(info,new LinearLayout.LayoutParams(0,-2,1));
                TextView arrow=label("›",28,TEAL,true);item.addView(arrow);
                item.setOnClickListener(v->details(e));
            }
        }
        Button newAt=btn("＋   Aggiungi a questo giorno",TEAL);LinearLayout.LayoutParams al=new LinearLayout.LayoutParams(-1,dp(48));al.topMargin=dp(15);agenda.addView(newAt,al);newAt.setOnClickListener(v->editor(null));
        LinearLayout foot=card();
        foot.addView(label("Come funzionano gli avvisi",16,INK,true));
        TextView tip=label("Riceverai una notifica con suoneria prima dell'appuntamento e un secondo avviso all'ora prevista. Lascia attive le notifiche e consenti all'app di funzionare in background.",13,MUTED,false);
        pad(tip,0,7,0,0);foot.addView(tip);
    }
    private int indexOf(int m){for(int i=0;i<beforeMins.length;i++)if(beforeMins[i]==m)return i;return 2;}
    private void showPermissions(){
        boolean noNotifications=Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED;
        AlarmManager mgr=(AlarmManager)getSystemService(ALARM_SERVICE);
        boolean noExact=Build.VERSION.SDK_INT>=31&&!mgr.canScheduleExactAlarms();
        if(!noNotifications&&!noExact)return;
        LinearLayout warn=card();
        warn.addView(label("⚠ Attiva i promemoria",17,INK,true));
        TextView detail=label("Per ricevere gli avvisi puntuali anche con il telefono bloccato, autorizza le notifiche e le sveglie dell'app.",13,MUTED,false);pad(detail,0,8,0,8);warn.addView(detail);
        if(noNotifications){Button b=btn("Consenti notifiche",TEAL);warn.addView(b);b.setOnClickListener(v->askNotificationPermission());}
        if(noExact){Button b=btn("Consenti sveglie e promemoria",TEAL);warn.addView(b);b.setOnClickListener(v->{try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM));}catch(Exception ex){Toast.makeText(this,"Apri Impostazioni > App > Accessi speciali > Sveglie e promemoria",Toast.LENGTH_LONG).show();}});}
    }
    private void askNotificationPermission(){
        if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},101);
    }
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] result){
        super.onRequestPermissionsResult(code,perms,result);draw();
    }
    private EditText field(String hint,String value,boolean multi){
        EditText ed=new EditText(this);ed.setText(value);ed.setHint(hint);ed.setTextSize(15);
        ed.setSingleLine(!multi);if(multi)ed.setMinLines(2);
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(10);ed.setLayoutParams(p);
        return ed;
    }
    private Spinner spinner(String[] values,int chosen){
        Spinner s=new Spinner(this);
        ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_dropdown_item,values);
        s.setAdapter(adapter);s.setSelection(chosen);
        return s;
    }
    private void editor(AppointmentStore.Event current){
        final LocalDate[] date={current==null?selected:LocalDate.parse(current.date)};
        final LocalTime[] time={current==null?LocalTime.now().plusHours(1).withMinute(0):LocalTime.parse(current.time)};
        LinearLayout view=vertical();pad(view,20,6,20,4);
        EditText name=field("Titolo (es. Visita medica)",current==null?"":current.title,false);view.addView(name);
        EditText notes=field("Luogo / note (facoltativo)",current==null?"":current.notes,true);view.addView(notes);
        Button dateButton=btn("",TEAL),timeButton=btn("",TEAL);
        dateButton.setText("📅   "+date[0].format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        timeButton.setText("◷   Ore "+time[0].toString());
        LinearLayout dr=horizontal();dr.addView(dateButton,new LinearLayout.LayoutParams(0,dp(49),1));
        LinearLayout.LayoutParams tr=new LinearLayout.LayoutParams(0,dp(49),1);tr.leftMargin=dp(9);dr.addView(timeButton,tr);view.addView(dr);
        dateButton.setOnClickListener(v->{DatePickerDialog picker=new DatePickerDialog(this,(d,y,m,day)->{date[0]=LocalDate.of(y,m+1,day);dateButton.setText("📅   "+date[0].format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));},date[0].getYear(),date[0].getMonthValue()-1,date[0].getDayOfMonth());picker.show();});
        timeButton.setOnClickListener(v->{TimePickerDialog picker=new TimePickerDialog(this,(d,h,m)->{time[0]=LocalTime.of(h,m);timeButton.setText("◷   Ore "+time[0].toString());},time[0].getHour(),time[0].getMinute(),true);picker.show();});
        TextView remindLabel=label("QUANDO AVVISARTI",12,MUTED,true);pad(remindLabel,0,17,0,3);view.addView(remindLabel);
        Spinner reminder=spinner(beforeNames,indexOf(current==null?30:current.minutesBefore));view.addView(reminder);
        TextView ringLabel=label("SUONERIA",12,MUTED,true);pad(ringLabel,0,14,0,3);view.addView(ringLabel);
        Spinner melody=spinner(ringtoneNames,current!=null&&"allegra".equals(current.ringtone)?1:0);view.addView(melody);
        Button listen=btn("♪   Ascolta suoneria",Color.rgb(99,112,103));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.topMargin=dp(10);view.addView(listen,lp);
        listen.setOnClickListener(v->play(melody.getSelectedItemPosition()==0?R.raw.melodia_dolce:R.raw.melodia_allegra));
        ScrollView scroll=new ScrollView(this);scroll.addView(view);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(current==null?"Nuovo appuntamento":"Modifica appuntamento")
                .setView(scroll).setNegativeButton("Annulla",(d,w)->{}).setPositiveButton("Salva",null).create();
        dialog.setOnShowListener(x->dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String title=name.getText().toString().trim();
            if(title.isEmpty()){name.setError("Inserisci un titolo");return;}
            if(title.length()>100){name.setError("Titolo troppo lungo");return;}
            AppointmentStore.Event e=current==null?new AppointmentStore.Event():current;
            e.id=current==null?UUID.randomUUID().toString():current.id;
            e.title=title;e.notes=notes.getText().toString().trim();e.date=date[0].toString();
            e.time=time[0].format(DateTimeFormatter.ofPattern("HH:mm"));
            e.minutesBefore=beforeMins[reminder.getSelectedItemPosition()];
            e.ringtone=melody.getSelectedItemPosition()==0?"dolce":"allegra";
            try{AppointmentStore.put(this,e);AlarmScheduler.schedule(this,e);selected=date[0];month=YearMonth.from(selected);draw();dialog.dismiss();Toast.makeText(this,"Appuntamento salvato e avvisi programmati",Toast.LENGTH_SHORT).show();}
            catch(Exception err){new AlertDialog.Builder(this).setMessage("Errore: "+err.getMessage()).setPositiveButton("OK",null).show();}
        }));
        dialog.show();
    }
    private void play(int res){
        if(preview!=null){preview.stop();preview.release();preview=null;}
        preview=MediaPlayer.create(this,res);
        if(preview!=null){preview.setOnCompletionListener(mp->{mp.release();preview=null;});preview.start();}
    }
    private void details(AppointmentStore.Event e){
        String msg="📅 "+e.date+"  ·  "+e.time+"\n\n"+e.notes+"\n\nAvviso "+beforeNames[indexOf(e.minutesBefore)].toLowerCase(IT);
        new AlertDialog.Builder(this).setTitle(e.title).setMessage(msg)
            .setNeutralButton("Elimina",(d,w)->new AlertDialog.Builder(this).setTitle("Eliminare appuntamento?")
                .setMessage(e.title).setNegativeButton("Annulla",null).setPositiveButton("Elimina",(a,b)->{
                    AlarmScheduler.cancel(this,e.id);AppointmentStore.delete(this,e.id);draw();
                }).show())
            .setPositiveButton("Modifica",(d,w)->editor(e))
            .setNegativeButton("Chiudi",null).show();
    }
}
