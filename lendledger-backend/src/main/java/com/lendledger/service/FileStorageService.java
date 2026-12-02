package com.lendledger.service;

import org.springframework.web.multipart.MultipartFile;

/**
 * Stores uploaded files. Today: the local "uploads" folder (LocalFileStorageService).
 * Because the rest of the code only knows this interface, it could later be swapped
 * for cloud storage without changing any service.
 */
public interface FileStorageService {

    /**
     * Saves an image and returns its public URL path, e.g. "/uploads/items/3f2a....jpg".
     *
     * @param folder sub-folder such as "profiles" or "items"
     */
    String storeImage(MultipartFile file, String folder);

    /** Deletes a previously stored file. Does nothing if url is null or the file is missing. */
    void delete(String url);
}
