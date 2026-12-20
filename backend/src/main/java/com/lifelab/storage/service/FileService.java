package com.lifelab.storage.service;

import com.lifelab.common.exception.InvalidFileException;
import com.lifelab.common.exception.PayloadTooLargeException;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.common.exception.UnsupportedFileTypeException;
import com.lifelab.common.util.UuidV7;
import com.lifelab.config.StorageProperties;
import com.lifelab.storage.dto.FileResponse;
import com.lifelab.storage.model.FilePurpose;
import com.lifelab.storage.model.FileVisibility;
import com.lifelab.storage.entity.StoredFile;
import com.lifelab.storage.mapper.FileMapper;
import com.lifelab.storage.repository.StoredFileRepository;
import java.io.IOException;
import java.io.InputStream;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * The storage module's public API. Every operation is scoped by the caller's id: a file can only be
 * attached to, listed for or deleted by its owner, and is readable by others only when PUBLIC.
 * Other modules MUST obtain file ids through {@link #requireOwned} before linking them to content.
 */
@Slf4j
@Service
public class FileService {

    /** Metadata plus an open stream; the caller must close the stream. */
    public record FileContent(String contentType, long sizeBytes, boolean isPublic, InputStream stream) {
    }

    private final FileStorage storage;
    private final StoredFileRepository repository;
    private final ImageProcessor images;
    private final FileMapper mapper;
    private final StorageProperties.Limits limits;
    private final Clock clock;

    public FileService(
            FileStorage storage,
            StoredFileRepository repository,
            ImageProcessor images,
            FileMapper mapper,
            StorageProperties props,
            Clock clock) {
        this.storage = storage;
        this.repository = repository;
        this.images = images;
        this.mapper = mapper;
        this.limits = props.limits();
        this.clock = clock;
    }

    /** Validates, processes and stores an upload on behalf of {@code ownerId}. */
    public FileResponse upload(UUID ownerId, MultipartFile upload, FilePurpose purpose, FileVisibility visibility) {
        if (upload == null || upload.isEmpty()) {
            throw new InvalidFileException("No file was uploaded");
        }
        long maxBytes = purpose == FilePurpose.AVATAR ? limits.maxAvatarBytes() : limits.maxFileBytes();
        if (upload.getSize() > maxBytes) {
            throw new PayloadTooLargeException("The file is too large (maximum " + maxBytes / (1024 * 1024) + " MB)");
        }
        byte[] raw = read(upload);

        byte[] content;
        String contentType;
        String extension;
        Integer width = null;
        Integer height = null;

        if (purpose == FilePurpose.ATTACHMENT && ImageProcessor.isPdf(raw)) {
            content = raw;
            contentType = "application/pdf";
            extension = "pdf";
        } else if (ImageProcessor.isJpeg(raw) || ImageProcessor.isPng(raw)) {
            var processed = images.process(raw,
                    purpose == FilePurpose.AVATAR ? ImageProcessor.Mode.SQUARE : ImageProcessor.Mode.FIT);
            content = processed.bytes();
            contentType = processed.contentType();
            extension = processed.extension();
            width = processed.width();
            height = processed.height();
        } else {
            throw new UnsupportedFileTypeException(purpose == FilePurpose.ATTACHMENT
                    ? "Only JPEG, PNG and PDF files are supported"
                    : "Only JPEG and PNG images are supported");
        }

        UUID id = UuidV7.generate();
        String key = StorageKeys.generate(purpose, id, extension);
        storage.put(key, content, contentType);
        try {
            StoredFile saved = repository.save(new StoredFile(id, ownerId, key, sanitize(upload.getOriginalFilename()),
                    contentType, content.length, width, height, purpose, visibility, Instant.now(clock)));
            return mapper.toResponse(saved);
        } catch (RuntimeException e) {
            deleteBlobQuietly(key); // never leave a blob without its metadata row
            throw e;
        }
    }

    /** Ownership guard for other modules: throws 404 unless {@code fileId} belongs to {@code ownerId}. */
    public StoredFile requireOwned(UUID ownerId, UUID fileId) {
        return repository.findByIdAndOwnerId(fileId, ownerId).orElseThrow(() -> ResourceNotFoundException.of("File"));
    }

    /** Like {@link #requireOwned} but also checks what the file was uploaded for (a cover is not an avatar). */
    public void requireOwnedWithPurpose(UUID ownerId, UUID fileId, FilePurpose purpose) {
        if (requireOwned(ownerId, fileId).getPurpose() != purpose) {
            throw new com.lifelab.common.exception.BadRequestException(
                    com.lifelab.common.exception.ErrorCode.INVALID_FILE, "That file cannot be used here");
        }
    }

    /**
     * Opens a file for reading. A missing file and a file the viewer may not see are indistinguishable (404).
     *
     * @param viewerId the authenticated caller, or {@code null} for anonymous requests
     */
    public FileContent open(UUID fileId, UUID viewerId) {
        StoredFile file = repository.findById(fileId)
                .filter(f -> f.getVisibility() == FileVisibility.PUBLIC || f.getOwnerId().equals(viewerId))
                .orElseThrow(() -> ResourceNotFoundException.of("File"));
        try {
            return new FileContent(file.getContentType(), file.getSizeBytes(),
                    file.getVisibility() == FileVisibility.PUBLIC, storage.open(file.getStorageKey()));
        } catch (ObjectNotFoundException e) {
            log.error("File {} has metadata but no stored object", fileId);
            throw ResourceNotFoundException.of("File");
        }
    }

    public void setVisibility(UUID ownerId, UUID fileId, FileVisibility visibility) {
        requireOwned(ownerId, fileId).setVisibility(visibility);
        repository.flush();
    }

    /** Owner-only delete of metadata and bytes. */
    public void delete(UUID ownerId, UUID fileId) {
        StoredFile file = requireOwned(ownerId, fileId);
        repository.delete(file);
        repository.flush();
        deleteBlobQuietly(file.getStorageKey());
    }

    /**
     * Account deletion step 1: remember the object keys of everything the user owns. The metadata rows
     * disappear with the user (ON DELETE CASCADE), so the keys must be captured first.
     */
    public List<String> storageKeysOwnedBy(UUID ownerId) {
        return repository.findAllByOwnerId(ownerId).stream().map(StoredFile::getStorageKey).toList();
    }

    /** Account deletion step 2 (after the user row is gone): remove the bytes. Best effort, errors are logged. */
    public void deleteBlobs(List<String> storageKeys) {
        storageKeys.forEach(this::deleteBlobQuietly);
    }

    private void deleteBlobQuietly(String key) {
        try {
            storage.delete(key);
        } catch (RuntimeException e) {
            // An orphaned blob is a leak, not a failure the user can act on; make it visible to operators.
            log.error("Could not delete stored object {}: {}", key, e.getMessage());
        }
    }

    private static byte[] read(MultipartFile upload) {
        try {
            return upload.getBytes();
        } catch (IOException e) {
            throw new InvalidFileException("The file could not be read");
        }
    }

    /** Keeps only a harmless display name: no path components, control characters or excessive length. */
    static String sanitize(String name) {
        if (name == null) {
            return null;
        }
        String base = name.replace('\\', '/');
        base = base.substring(base.lastIndexOf('/') + 1).replaceAll("\\p{Cntrl}", "").trim();
        if (base.isEmpty()) {
            return null;
        }
        return base.length() > 120 ? base.substring(0, 120) : base;
    }
}
