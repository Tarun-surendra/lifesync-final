package com.lifesync.scoring;

import com.lifesync.repository.MoodEntryRepository;

// Thin adapter so code importing com.lifesync.scoring.MoodScoringEngine
// still compiles after the refactor that moved the implementation.
public class MoodScoringEngine extends com.lifesync.service.scoring.MoodScoringEngine {
    public MoodScoringEngine(MoodEntryRepository repo) {
        super(repo);
    }
}
