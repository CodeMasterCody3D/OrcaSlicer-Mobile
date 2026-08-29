package ru.ytkab0bp.slicebeam.utils;

import android.content.SharedPreferences;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.util.ArrayList;
import java.util.List;

public class PrinterFleetManager {
    private static final String PREF_KEY = "printer_fleet";
    private static final Gson gson = new Gson();

    public static class Printer {
        public String id;
        public String ipOrUrl;
        public String name;
        public String nozzleSize;
        public String loadedFilamentType;
        public String loadedFilamentColor;

        public Printer(String id, String ipOrUrl, String name, String nozzleSize, String loadedFilamentType, String loadedFilamentColor) {
            this.id = id;
            this.ipOrUrl = ipOrUrl;
            this.name = name;
            this.nozzleSize = nozzleSize;
            this.loadedFilamentType = loadedFilamentType;
            this.loadedFilamentColor = loadedFilamentColor;
        }
    }

    public static List<Printer> getPrinters() {
        SharedPreferences prefs = Prefs.getPrefs();
        String json = prefs.getString(PREF_KEY, "[]");
        return gson.fromJson(json, new TypeToken<List<Printer>>(){}.getType());
    }

    public static void savePrinters(List<Printer> printers) {
        SharedPreferences.Editor editor = Prefs.getPrefs().edit();
        editor.putString(PREF_KEY, gson.toJson(printers));
        editor.apply();
    }

    public static void addPrinter(Printer printer) {
        List<Printer> printers = getPrinters();
        printers.add(printer);
        savePrinters(printers);
    }

    public static void removePrinter(String id) {
        List<Printer> printers = getPrinters();
        for (int i = 0; i < printers.size(); i++) {
            if (printers.get(i).id.equals(id)) {
                printers.remove(i);
                break;
            }
        }
        savePrinters(printers);
    }
}
