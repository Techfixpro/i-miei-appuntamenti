package it.techfixpro.appuntamenti;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class AppointmentStore {
    private static final String PREFS = "appointment_data";
    private static final String KEY = "events";

    public static class Event {
        public String id, title, notes, date, time, ringtone;
        public int minutesBefore;
        public JSONObject toJson() throws JSONException {
            JSONObject v = new JSONObject();
            v.put("id", id); v.put("title", title); v.put("notes", notes);
            v.put("date", date); v.put("time", time); v.put("ringtone", ringtone);
            v.put("minutesBefore", minutesBefore);
            return v;
        }
        public static Event fromJson(JSONObject v) {
            Event e = new Event();
            e.id = v.optString("id"); e.title = v.optString("title");
            e.notes = v.optString("notes"); e.date = v.optString("date");
            e.time = v.optString("time"); e.ringtone = v.optString("ringtone", "dolce");
            e.minutesBefore = v.optInt("minutesBefore", 30);
            return e;
        }
    }

    public static List<Event> all(Context c) {
        List<Event> out = new ArrayList<>();
        SharedPreferences p = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        try {
            JSONArray arr = new JSONArray(p.getString(KEY, "[]"));
            for(int i=0;i<arr.length();i++)out.add(Event.fromJson(arr.getJSONObject(i)));
        } catch(Exception ignored){}
        out.sort(Comparator.comparing((Event e)->e.date).thenComparing(e->e.time));
        return out;
    }
    private static void write(Context c, List<Event> list){
        JSONArray arr = new JSONArray();
        try { for(Event e:list)arr.put(e.toJson()); }
        catch(JSONException ex){throw new IllegalStateException("Errore di salvataggio",ex);}
        if(!c.getSharedPreferences(PREFS,Context.MODE_PRIVATE).edit().putString(KEY,arr.toString()).commit())
            throw new IllegalStateException("Impossibile salvare i dati sul telefono");
    }
    public static void put(Context c, Event value) {
        List<Event> list=all(c);
        list.removeIf(x->x.id.equals(value.id)); list.add(value);write(c,list);
    }
    public static void delete(Context c,String id){
        List<Event> list=all(c);list.removeIf(x->x.id.equals(id));write(c,list);
    }
    public static Event find(Context c,String id){
        for(Event e:all(c))if(e.id.equals(id))return e;
        return null;
    }
    private AppointmentStore(){}
}
