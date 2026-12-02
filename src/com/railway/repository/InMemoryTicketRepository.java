package com.railway.repository;

import com.railway.model.Ticket;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class InMemoryTicketRepository implements TicketRepository {
    private final Map<String, Ticket> tickets = new ConcurrentHashMap<>();

    @Override
    public void save(Ticket ticket) {
        tickets.put(ticket.getPnr(), ticket);
    }

    @Override
    public Optional<Ticket> findByPnr(String pnr) {
        if (pnr == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(tickets.get(pnr.trim().toUpperCase()));
    }

    @Override
    public List<Ticket> findAll() {
        List<Ticket> list = new ArrayList<>(tickets.values());
        list.sort(Comparator.comparing(Ticket::getBookedAtFormatted).reversed());
        return list;
    }
}
