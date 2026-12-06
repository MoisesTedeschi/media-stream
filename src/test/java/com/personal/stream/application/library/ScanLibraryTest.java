package com.personal.stream.application.library;

import com.personal.stream.domain.model.MediaItem;
import com.personal.stream.domain.model.MediaType;
import com.personal.stream.domain.port.LibraryScanner;
import com.personal.stream.domain.port.MediaRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScanLibraryTest {

    private LibraryScanner libraryScanner;
    private MediaRepository mediaRepository;
    private ScanLibrary scanLibrary;

    @BeforeEach
    void setUp() {
        libraryScanner = mock(LibraryScanner.class);
        mediaRepository = mock(MediaRepository.class);
        scanLibrary = new ScanLibrary(libraryScanner, mediaRepository);
    }

    @Test
    void insertsNewItems() {
        MediaItem item = new MediaItem(MediaType.FILM, "Film", "/f");
        when(libraryScanner.scan()).thenReturn(List.of(item));
        when(mediaRepository.findByPath("/f")).thenReturn(Optional.empty());

        int count = scanLibrary.run();

        assertEquals(1, count);
        verify(mediaRepository).save(item);
    }

    @Test
    void updatesExistingItemByPath() {
        MediaItem item = new MediaItem(MediaType.FILM, "Film", "/f");
        MediaItem existing = new MediaItem(MediaType.FILM, "Film", "/f");
        existing.setId(9L);
        when(libraryScanner.scan()).thenReturn(List.of(item));
        when(mediaRepository.findByPath("/f")).thenReturn(Optional.of(existing));

        scanLibrary.run();

        assertEquals(Long.valueOf(9L), item.getId());
        verify(mediaRepository).save(item);
    }

    @Test
    void emptyScanSavesNothing() {
        when(libraryScanner.scan()).thenReturn(List.of());

        assertEquals(0, scanLibrary.run());
        verify(mediaRepository, never()).save(any(MediaItem.class));
    }
}
