package com.railway.repository;

import com.railway.model.Train;

import java.util.List;
import java.util.Optional;

public interface TrainRepository {
    void save(Train train);

    Optional<Train> findByNumber(String trainNumber);

    List<Train> findAll();

    List<Train> search(String source, String destination);
}
