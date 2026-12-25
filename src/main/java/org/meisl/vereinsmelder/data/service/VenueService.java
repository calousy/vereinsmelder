package org.meisl.vereinsmelder.data.service;

import java.util.List;
import org.meisl.vereinsmelder.data.entity.Venue;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
public class VenueService {

    private final VenueRepository repository;

    public VenueService(VenueRepository repository) {
        this.repository = repository;
    }

    public List<Venue> list() {
        return repository.findAll(Sort.by("name"));
    }

    public Venue save(Venue venue) {
        return repository.save(venue);
    }
}
