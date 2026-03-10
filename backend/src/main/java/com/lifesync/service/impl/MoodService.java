package com.lifesync.service.impl;

import com.lifesync.dto.*;
import com.lifesync.model.*;
import com.lifesync.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class MoodService {

    private final MoodEntryRepository moodEntryRepository;

    @Transactional
    public MoodEntryResponse logMood(UUID userId, LogMoodRequest req) {
        MoodEntry entry = MoodEntry.builder()
                .userId(userId)
                .moodLevel(req.getMoodLevel())
                .journalNote(req.getJournalNote())
                .recordedAt(LocalDateTime.now())
                .build();
        return toResponse(moodEntryRepository.save(entry));
    }

    public java.util.Optional<MoodEntryResponse> getLatest(UUID userId) {
        return moodEntryRepository.findLatestByUserId(userId).map(this::toResponse);
    }

    public Page<MoodEntryResponse> getHistory(UUID userId, Pageable pageable) {
        return moodEntryRepository
                .findByUserIdOrderByRecordedAtDesc(userId, pageable)
                .map(this::toResponse);
    }

    private MoodEntryResponse toResponse(MoodEntry m) {
        return MoodEntryResponse.builder()
                .id(m.getId()).moodLevel(m.getMoodLevel())
                .journalNote(m.getJournalNote())
                .sentimentScore(m.getSentimentScore())
                .recordedAt(m.getRecordedAt())
                .build();
    }
}
