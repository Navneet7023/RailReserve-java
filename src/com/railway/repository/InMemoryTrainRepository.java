package com.railway.repository;

import com.railway.model.Train;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryTrainRepository implements TrainRepository {
    private final Map<String, Train> trains = new ConcurrentHashMap<>();

    @Override
    public void save(Train train) {
        trains.put(train.getTrainNumber(), train);
    }

    @Override
    public Optional<Train> findByNumber(String trainNumber) {
        if (trainNumber == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(trains.get(trainNumber.trim()));
    }

    @Override
    public List<Train> findAll() {
        return new ArrayList<>(trains.values());
    }

    @Override
    public List<Train> search(String source, String destination) {
        String src = source == null ? "" : source.trim().toLowerCase();
        String dst = destination == null ? "" : destination.trim().toLowerCase();
        List<Train> results = new ArrayList<>();
        for (Train train : trains.values()) {
            boolean matchSource = src.isEmpty() || train.getSource().toLowerCase().contains(src);
            boolean matchDest = dst.isEmpty() || train.getDestination().toLowerCase().contains(dst);
            if (matchSource && matchDest) {
                results.add(train);
            }
        }
        return results;
    }
}
