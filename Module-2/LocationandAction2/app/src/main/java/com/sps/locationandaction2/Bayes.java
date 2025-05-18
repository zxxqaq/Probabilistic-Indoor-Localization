package com.sps.locationandaction2;

import java.util.HashMap;
import java.util.Map;

public class Bayes {
    public Map<String, Float> priorMap() {
        Map<String, Float> cellMap = new HashMap<>();
        for (int i = 1; i <= 10; i++) {
            cellMap.put("cell" + i, 1.0f / 10);
        }
        return cellMap;
    }

    public Map<String, Float> caculatePosterior(Map<String, Map<String, Map<Integer, Float>>> pmf, Map<String, Integer> scanResultMap, Map<String, Float> proiorMap) {
        Map<String, Float> posteriorMap = new HashMap<>();

        for (String cell : proiorMap.keySet()) { // Iterate over each cell
            float sumProb = 0f;
            int count = 0;
            float prob = 0f;

            for (Map.Entry<String, Integer> entry : scanResultMap.entrySet()) {
                String bssid = entry.getKey();
                int rssi = entry.getValue();

                Map<String, Map<Integer, Float>> ap = pmf.get(bssid);
                if (ap == null) {
                    continue; // only focus on selected feature APs
                }

                Map<Integer, Float> cellProb = ap.get(cell);
                if (cellProb == null) {
                    prob = 0f;
                }else {
                    prob = cellProb.get(rssi);
                }

                sumProb += prob;
                count++;
            }
            float avgProb = (count > 0) ? sumProb / count : 0f;
            posteriorMap.put(cell, avgProb * proiorMap.get(cell));
        }

        // Normalize the posterior probabilities
        float totalProb = 0f;
        for (float value : posteriorMap.values()) {
            totalProb += value;
        }
        if (totalProb > 0) {
            for (String cell : posteriorMap.keySet()) {
                float normalizedProb = posteriorMap.get(cell) / totalProb;
                posteriorMap.put(cell, normalizedProb);
            }
        }

        return posteriorMap;

    }

    public String getMostProbableCell(Map<String, Float> posteriorMap) {
        String mostProbableCell = null;
        float maxProb = -1f;

        for (Map.Entry<String, Float> entry : posteriorMap.entrySet()) {
            if (entry.getValue() > maxProb) {
                maxProb = entry.getValue();
                mostProbableCell = entry.getKey();
            }
        }

        return mostProbableCell;
    }
}
