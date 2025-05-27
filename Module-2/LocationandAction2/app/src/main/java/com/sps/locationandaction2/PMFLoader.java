package com.sps.locationandaction2;

import android.content.Context;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.Map;

public class PMFLoader {

    // pmf.get(apName).get(cellName).get(rss) => probability
    public static Map<String, Map<String, Map<Integer, Float>>> loadAllPMFs(Context context) {

        Map<String, Map<String, Map<Integer, Float>>> pmf = new HashMap<>();

        File folder = context.getFilesDir();
        String[] files = folder.list();
        if (files != null) {
            for (String filename : files) {
                if (filename.endsWith(".csv")) {
                    String base = filename.replace(".csv", "");
                    String macPart = base.replace("histogram_", "");
                    String bssid = macPart.replace("_", ":");

                    Map<String, Map<Integer, Float>> apMap = loadSinglePMF(context, filename);
                    pmf.put(bssid, apMap);
                }
            }
            android.util.Log.d("PMFLoader", "✅ Loaded PMF successfully");
        }

        return pmf;
    }

    public static Map<String, Map<Integer, Float>> loadSinglePMF(Context context, String fileName) {
        Map<String, Map<Integer, Float>> apMap = new HashMap<>();

        try {
            File file = new File(context.getFilesDir(), fileName);  // load from smart phone
            BufferedReader reader = new BufferedReader(new FileReader(file));
            String line;

            while ((line = reader.readLine()) != null) {
                String[] parts = line.split(",");

                if (parts.length < 2) continue;

                String cell = parts[0].trim();
                Map<Integer, Float> rssProb = new HashMap<>();

                for (int i = 1; i < parts.length; i++) {
                    try {
                        float prob = Float.parseFloat(parts[i].trim());
                        rssProb.put(i - 1, prob);
                    } catch (NumberFormatException e) {
                        rssProb.put(i - 1, 0.0f);
                    }
                }

                apMap.put(cell, rssProb);
            }

            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        }

        return apMap;
    }
}
