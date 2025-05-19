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
                if (prob == null) {
                    result.put(cell, 0f);
                } else {
                    result.put(cell, prob * priorMap.get(cell));
                }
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
        Map<String, Float> weightedVotes = new HashMap<>(); // (cell: weighted vote)

        for (Map.Entry<String, Map<String, Float>> entry : ap.entrySet()) {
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
                float prev = weightedVotes.getOrDefault(bestCell, 0f);
                weightedVotes.put(bestCell, prev + bestProb);
            }
        }

        // return the cell with the highest weighted votes
        String finalCell = null;
        float maxScore = -1f;
        for (Map.Entry<String, Float> entry : weightedVotes.entrySet()) {
            if (entry.getValue() > maxScore) {
                maxScore = entry.getValue();
                finalCell = entry.getKey();
            }
        }

        return finalCell;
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
