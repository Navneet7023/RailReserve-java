package com.railway.repository;

import com.railway.model.Ticket;

import java.util.List;
import java.util.Optional;

public interface TicketRepository {
    void save(Ticket ticket);

    Optional<Ticket> findByPnr(String pnr);

    List<Ticket> findAll();
}
