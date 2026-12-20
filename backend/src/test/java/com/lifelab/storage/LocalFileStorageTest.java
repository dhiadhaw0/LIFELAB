package com.lifelab.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.lifelab.config.StorageProperties;
import com.lifelab.storage.model.FilePurpose;
import com.lifelab.storage.service.LocalFileStorage;
import com.lifelab.storage.service.ObjectNotFoundException;
import com.lifelab.storage.service.StorageKeys;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LocalFileStorageTest {

    @TempDir
    Path dir;

    private LocalFileStorage storage() {
        return new LocalFileStorage(new StorageProperties(
                StorageProperties.Type.LOCAL, new StorageProperties.Local(dir.toString()),
                new StorageProperties.S3(null, "auto", null, null, null, true),
                new StorageProperties.Limits(1, 1, 1, 64, 64)));
    }

    private static String newKey() {
        return StorageKeys.generate(FilePurpose.POST_COVER, UUID.randomUUID(), "png");
    }

    @Test
    void storesReadsAndDeletes() throws Exception {
        var storage = storage();
        String key = newKey();
        storage.put(key, "hello".getBytes(), "image/png");

        try (var in = storage.open(key)) {
            assertThat(new String(in.readAllBytes())).isEqualTo("hello");
        }
        storage.delete(key);
        assertThatThrownBy(() -> storage.open(key)).isInstanceOf(ObjectNotFoundException.class);
        storage.delete(key); // idempotent
    }

    @Test
    void overwritesAtomicallyAndLeavesNoTempFiles() throws Exception {
        var storage = storage();
        String key = newKey();
        storage.put(key, "one".getBytes(), "image/png");
        storage.put(key, "two".getBytes(), "image/png");
        try (var in = storage.open(key)) {
            assertThat(new String(in.readAllBytes())).isEqualTo("two");
        }
        try (var files = Files.walk(dir)) {
            assertThat(files.filter(p -> p.getFileName().toString().endsWith(".tmp"))).isEmpty();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "../../etc/passwd",
            "avatar/../../secret.png",
            "/etc/passwd",
            "C:\\Windows\\win.ini",
            "avatar/not-a-uuid.png",
            "avatar/00000000-0000-0000-0000-000000000000.png/../../x",
            "",
    })
    void refusesAnythingThatIsNotAGeneratedKey(String key) {
        var storage = storage();
        assertThatThrownBy(() -> storage.put(key, new byte[1], "image/png")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.open(key)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> storage.delete(key)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void keysAreServerGeneratedAndNeverContainUserInput() {
        UUID id = UUID.randomUUID();
        String key = StorageKeys.generate(FilePurpose.AVATAR, id, "jpg");
        assertThat(key).isEqualTo("avatar/" + id + ".jpg");
        assertThat(StorageKeys.requireValid(key)).isEqualTo(key);
    }
}
