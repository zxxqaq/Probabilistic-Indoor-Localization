package com.sps.locationandaction2;

import android.content.Context;
import android.util.Log;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Bayes {
    private Set<String> boostedBssids = new HashSet<>();

    public void setBoostedBssids(Set<String> bssids) {
        this.boostedBssids = bssids;
    }
    public static Set<String> loadBoostedBssids(Context context) {
        Set<String> boostedBssids = new HashSet<>();
        try {
            InputStream is = context.getAssets().open("bssid.txt");
            BufferedReader reader = new BufferedReader(new InputStreamReader(is));
            String line;
            while ((line = reader.readLine()) != null) {
                boostedBssids.add(line.trim().toLowerCase());
            }
            reader.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
        return boostedBssids;
    }
    public Map<String, Float> priorMap() {
        Map<String, Float> cellMap = new HashMap<>();
        for (int i = 1; i <= 10; i++) {
            cellMap.put("cell" + i, 1.0f / 10);
        }
        return cellMap;
    }

    public Map<String, Integer> voteMap() {
        Map<String, Integer> voteMap = new HashMap<>();
        for (int i = 1; i <= 10; i++) {
            voteMap.put("cell" + i, 0);
        }
        return voteMap;
    }

    public Map<String, Float> getPosterior(Map<String, Map<Integer, Float>> ap, int rssi, Map<String, Float> priorMap) {
        Map<String, Float> result = new HashMap<>();

        for (String cell: priorMap.keySet()){
            Map<Integer, Float> cellRow = ap.get(cell);
            if (cellRow == null){
                result.put(cell, 0f); // no cell in this AP
            }else {
                Float prob = cellRow.get(rssi);
                if (prob == null || prob == 0f) {
                    boolean found = false;
                    for (int offset = 1; offset <= 5; offset++) {
                        Float forward = cellRow.get(rssi + offset);
                        if (forward != null && forward > 0f) {
                            prob = forward;
                            found = true;
                            break;
                        }
                        Float backward = cellRow.get(rssi - offset);
                        if (backward != null && backward > 0f) {
                            prob = backward;
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        result.put(cell, 0f);
                        continue;
                    }
                }
                result.put(cell, prob * priorMap.get(cell));
            }
        }

        // Normalize the result
        float totalProb = 0f;
        for (float value : result.values()) {
            totalProb += value;
        }
        if (totalProb > 0) {
            for (String cell : result.keySet()) {
                float normalizedProb = result.get(cell) / totalProb;
                result.put(cell, normalizedProb);
            }
        }

        return result;
    }


    public String voteForCells(Map<String, Map<String, Float>> ap) {
        Map<String, Integer> voteMap = voteMap();
        // 特殊 BSSID：只在 cell3 中出现的(cell 1,2,3)
        Set<String> cell3Bssids = new HashSet<>(Arrays.asList(
                "1c:28:af:62:64:40", "1c:28:af:62:64:41", "1c:28:af:62:64:42",
                "1c:28:af:65:ba:41", "1c:28:af:65:ba:42", "1c:28:af:65:ba:51", "1c:28:af:65:ba:52",
                "1c:28:af:65:ec:21", "d0:4d:c6:f2:50:80", "d0:4d:c6:f2:fc:81",
                "d0:4d:c6:f2:fc:90", "d0:4d:c6:f2:fc:91", "d0:4d:c6:f2:fc:92"
        ));

        // 特殊 BSSID：只在 cell9 中出现的(cell 1,9)
        Set<String> cell9Bssids = new HashSet<>(Arrays.asList(
                "1c:28:af:62:64:40", "1c:28:af:62:64:41", "1c:28:af:62:64:42",
                "1c:28:af:62:64:50", "1c:28:af:62:64:51", "1c:28:af:62:64:52",
                "1c:28:af:65:ba:40", "1c:28:af:65:ba:41", "1c:28:af:65:ba:42",
                "1c:28:af:65:ba:50", "1c:28:af:65:ba:51", "1c:28:af:65:ba:52",
                "1c:28:af:65:ec:21", "1c:28:af:65:ec:22",
                "1c:28:af:65:fd:c0", "1c:28:af:65:fd:c1", "1c:28:af:65:fd:c2",
                "1c:28:af:65:fd:d0", "1c:28:af:65:fd:d1", "1c:28:af:65:fd:d2",
                "d0:4d:c6:f2:50:80", "d0:4d:c6:f2:50:81", "d0:4d:c6:f2:50:82",
                "d0:4d:c6:f2:50:90", "d0:4d:c6:f2:50:91", "d0:4d:c6:f2:50:92",
                "d0:4d:c6:f2:fc:81", "d0:4d:c6:f2:fc:90", "d0:4d:c6:f2:fc:91", "d0:4d:c6:f2:fc:92"
        ));


        for (Map.Entry<String, Map<String, Float>> entry : ap.entrySet()) {
            String bssid = entry.getKey();
//            Log.d("Bayes", "BSSID: " + bssid);
            Map<String, Float> cellProbs = entry.getValue();

            String bestCell = null;
            float bestProb = -1f;

            for (Map.Entry<String, Float> cellEntry : cellProbs.entrySet()) {
                String cell = cellEntry.getKey();
                float prob = cellEntry.getValue();

                if (prob > bestProb) {
                    bestProb = prob;
                    bestCell = cell;
                }
            }
            if (bestCell != null) {
                int weight = 1;
                if ("cell3".equals(bestCell) && this.boostedBssids.contains(bssid)) {
                    weight = 2;
                }
                if ("cell3".equals(bestCell) && cell3Bssids.contains(bssid)) {
                    weight = 3;
                }
                if ("cell9".equals(bestCell) && cell9Bssids.contains(bssid)) {
                    weight = 2;
                }
                int currentVote = voteMap.getOrDefault(bestCell, 0);
                voteMap.put(bestCell, currentVote + weight);
            }
        }

        Log.d("Bayes", "Vote Map: " + voteMap.toString());

        // return the cell with the most votes
        String finalCell = null;
        int maxVotes = -1;
        List<String> tiedCells = new ArrayList<>(); // if maxVote is equal, add to this list

        for (Map.Entry<String, Integer> entry : voteMap.entrySet()) {
            String cell = entry.getKey();
            int votes = entry.getValue();

            if (votes > maxVotes) {
                maxVotes = votes;
                tiedCells.clear();
                tiedCells.add(cell);
            } else if (votes == maxVotes) {
                tiedCells.add(cell);
            }
        }

        if (tiedCells.size() > 1){
            Log.d("Bayes", "Tied cells: " + tiedCells.toString());
            return "none"; // return none if there is a tie
        }else {
            return tiedCells.get(0);
        }
    }


    public String selectCell(Map<String, Map<String, Map<Integer, Float>>> pmf, Map<String, Integer> scanResultMap, Map<String, Float> proiorMap) {
        Map<String, Integer> filteredScanResultMap = filterScanResult(scanResultMap, pmf); // get intersection of scanResultMap and pmf
        Map<String, Map<String, Float>> ap = new HashMap<>(); // (ap1: cell prob table, ap2: cell prob table)

        for (Map.Entry<String, Integer> entry : filteredScanResultMap.entrySet()) {
            String bssid = entry.getKey();
            int rssi = entry.getValue();
            // intermediate result: posterior table for each AP
            ap.put(bssid, getPosterior(pmf.get(bssid), rssi, proiorMap));
        }
        return voteForCells(ap);
    }

    public Map<String, Integer> filterScanResult(Map<String, Integer> scanResultMap, Map<String, Map<String, Map<Integer, Float>>> pmf) {
        Map<String, Integer> filteredScanResultMap = new HashMap<>();
        for (Map.Entry<String, Integer> entry : scanResultMap.entrySet()) {
            String bssid = entry.getKey();
            int rssi = entry.getValue();

            Map<String, Map<Integer, Float>> ap = pmf.get(bssid);
            if (ap != null) {
                filteredScanResultMap.put(bssid, rssi);
            }
        }

        return filteredScanResultMap;
    }
}
