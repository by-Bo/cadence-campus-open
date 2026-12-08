package com.campus.framework.storage;

import com.campus.framework.security.AuthContext.Actor;
import java.io.InputStream;

/** Owner must validate attachment ownership and actor authorization per access. */
public interface StorageService {
    Attachment store(String bizType, String bizId, String filename, String mimeType,
                     long size, InputStream content, Actor actor);
    default java.util.List<Attachment> list(String bizType,String bizId,Actor actor){return java.util.List.of();}
    Attachment readMetadata(String fileId, Actor actor);
    InputStream open(String fileId, Actor actor);
    record Attachment(String fileId, String originalName, String mimeType, long size) {}
}
