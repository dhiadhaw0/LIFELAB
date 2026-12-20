package com.lifelab.storage.service;

public class ObjectNotFoundException extends RuntimeException {
    public ObjectNotFoundException(String key) {
        super("No stored object for key " + key);
    }
}
