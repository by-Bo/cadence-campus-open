package com.campus.framework.storage;

import com.campus.common.api.ErrorCode;
import com.campus.common.exception.BizException;
import com.campus.common.util.Ids;
import com.campus.framework.security.AuthContext.Actor;
import com.campus.framework.security.PasswordHasher;
import com.campus.modules.system.mapper.SystemMapper;
import com.campus.modules.system.mapper.SystemMapper.AttachmentRow;
import com.campus.modules.system.service.AuditService;
import java.io.ByteArrayInputStream;
import java.util.List;
import com.campus.modules.repair.service.impl.RepairService;
import com.campus.modules.lostfound.service.impl.LostFoundService;
import com.campus.modules.leave.service.LeaveService;
import com.campus.framework.security.CampusDomainAccess;
import com.campus.modules.academic.service.AcademicReadService;
import java.util.Set;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Local development storage with metadata, checksums and per-request authorization. */
@Service
public class LocalStorageServiceImpl implements StorageService {
    private static final long MAX_BYTES = 20L * 1024 * 1024;
    private static final String COURSE_MATERIAL = "COURSE_MATERIAL";
    private static final Set<String> COURSE_MATERIAL_TYPES = Set.of("application/pdf", "text/plain", "text/markdown");
    private static final Set<String> PUBLICATION_IMAGE_TYPES = Set.of("image/jpeg", "image/png", "image/webp");

    private final SystemMapper mapper;
    private final AuditService audit;
    private final Path root;
    private final ObjectProvider<RepairService> repair;
    private final ObjectProvider<LostFoundService> lostfound;
    private final ObjectProvider<LeaveService> leave;
    private final ObjectProvider<AcademicReadService> academic;

    public LocalStorageServiceImpl(SystemMapper mapper, AuditService audit,
                                   @Value("${campus.storage.dir:${java.io.tmpdir}/campus-storage}") String directory, ObjectProvider<RepairService> repair, ObjectProvider<LostFoundService> lostfound, ObjectProvider<LeaveService> leave, ObjectProvider<AcademicReadService> academic) {
        this.mapper = mapper;
        this.audit = audit;
        this.repair=repair; this.lostfound=lostfound; this.leave=leave;
        this.academic = academic;
        this.root = Paths.get(directory).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException exception) {
            throw new IllegalStateException("无法创建附件存储目录", exception);
        }
    }

    @Override
    @Transactional
    public Attachment store(String bizType, String bizId, String filename, String mimeType,
                            long size, InputStream content, Actor actor) {
        CampusDomainAccess.authenticated(actor);
        if (isBlank(bizType) || isBlank(bizId) || isBlank(filename) || content == null) {
            throw new BizException(ErrorCode.PARAM_INVALID, "bizType、bizId 与文件必填");
        }
        bizType=bizType.trim().toUpperCase(java.util.Locale.ROOT);
        bizId=bizId.trim();
        if (domain(bizType)) {
            if (!businessAccess(bizType,bizId,actor,true)) throw new BizException(ErrorCode.AUTH_FORBIDDEN);
            String type = mimeType == null ? "" : mimeType;
            if (COURSE_MATERIAL.equals(bizType)) {
                if (!COURSE_MATERIAL_TYPES.contains(type)) {
                    throw new BizException(ErrorCode.PARAM_INVALID, "课件支持 PDF、TXT 和 Markdown 文件");
                }
            } else if (!PUBLICATION_IMAGE_TYPES.contains(type)) {
                throw new BizException(ErrorCode.PARAM_INVALID, "仅支持 JPG、PNG、WebP 图片");
            }
        } else actor.requirePermission("file:upload");
        if (size < 0 || size > MAX_BYTES) throw new BizException(ErrorCode.PARAM_INVALID, "文件过大");
        byte[] bytes;
        try {
            bytes = content.readNBytes((int)MAX_BYTES+1);
        } catch (IOException exception) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "读取文件失败");
        }
        if (bytes.length != size) throw new BizException(ErrorCode.PARAM_INVALID, "文件大小不一致");
        String storageKey = Ids.next();
        String safeName = Paths.get(filename.replace((char)92, (char)47)).getFileName().toString();
        if(safeName.length()>255||safeName.chars().anyMatch(Character::isISOControl))throw new BizException(ErrorCode.PARAM_INVALID,"文件名不合法");
        Path target = root.resolve(storageKey).normalize();
        if (!target.startsWith(root)) throw new BizException(ErrorCode.PARAM_INVALID, "非法文件名");
        try {
            Files.write(target, bytes, java.nio.file.StandardOpenOption.CREATE_NEW);
            if(TransactionSynchronizationManager.isSynchronizationActive()) TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization(){
                @Override public void afterCompletion(int status){if(status!=STATUS_COMMITTED)try{Files.deleteIfExists(target);}catch(IOException ignored){}}
            });
        } catch (IOException exception) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "保存文件失败");
        }
        String fileId = Ids.next();
        mapper.insertAttachment(new AttachmentRow(fileId, actor.accountId(), bizType.trim(),
                bizId.trim(), safeName, storageKey,
                isBlank(mimeType) ? "application/octet-stream" : mimeType,
                bytes.length, PasswordHasher.sha256(java.util.Base64.getEncoder().encodeToString(bytes)),
                "ACTIVE", System.currentTimeMillis()));
        audit.record(actor.accountId(), actor.role(), "system", "FILE_UPLOAD", bizId.trim(), "SUCCESS");
        return new Attachment(fileId, safeName, isBlank(mimeType) ? "application/octet-stream" : mimeType, bytes.length);
    }

    @Override
    public Attachment readMetadata(String fileId, Actor actor) {
        AttachmentRow row = authorized(fileId, actor);
        return new Attachment(row.id(), row.originalName(), row.mimeType(), row.sizeBytes());
    }

    @Override
    public InputStream open(String fileId, Actor actor) {
        AttachmentRow row = authorized(fileId, actor);
        Path path = root.resolve(row.storageKey()).normalize();
        if (!path.startsWith(root) || !Files.isRegularFile(path)) {
            throw new BizException(ErrorCode.BIZ_NOT_FOUND, "文件内容不存在");
        }
        try {
            return new ByteArrayInputStream(Files.readAllBytes(path));
        } catch (IOException exception) {
            throw new BizException(ErrorCode.SYS_INTERNAL, "读取文件失败");
        }
    }

    private AttachmentRow authorized(String fileId, Actor actor) {
        CampusDomainAccess.authenticated(actor);
        AttachmentRow row = mapper.selectAttachment(fileId);
        if (row == null || !"ACTIVE".equals(row.status())) throw new BizException(ErrorCode.BIZ_NOT_FOUND, "附件不存在");
        String type=row.bizType().toUpperCase(java.util.Locale.ROOT);
        boolean owner = row.ownerId().equals(actor.accountId());
        boolean admin = actor.permissions().contains("file:any")&&CampusDomainAccess.all(actor);
        boolean authorized=domain(type)?businessAccess(type,row.bizId(),actor,false):owner||admin;
        if("LEAVE".equals(type)&&!authorized&&leave.getIfAvailable()!=null){
            try{leave.getObject().adminView(actor,row.bizId());authorized=true;}catch(BizException ignored){}
        }
        if (!authorized) throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        return row;
    }
    private boolean domain(String type){return "REPAIR".equals(type)||"LOSTFOUND".equals(type)||COURSE_MATERIAL.equals(type);}
    private boolean businessAccess(String type,String id,Actor actor,boolean write){
        if("REPAIR".equals(type)&&repair.getIfAvailable()!=null)return write?repair.getObject().canAttach(id,actor):repair.getObject().canRead(id,actor);
        if("LOSTFOUND".equals(type)&&lostfound.getIfAvailable()!=null)return write?lostfound.getObject().canAttach(id,actor):lostfound.getObject().canRead(id,actor);
        if (COURSE_MATERIAL.equals(type)) {
            var service = academic.getIfAvailable();
            return service != null && service.canAccessCourseMaterials(id, actor, write);
        }
        return false;
    }
    @Override public List<Attachment> list(String bizType,String bizId,Actor actor){
        CampusDomainAccess.authenticated(actor);
        if (isBlank(bizType) || isBlank(bizId)) throw new BizException(ErrorCode.PARAM_INVALID);
        String type=bizType.strip().toUpperCase(java.util.Locale.ROOT);
        if(!domain(type)||!businessAccess(type,bizId,actor,false))throw new BizException(ErrorCode.AUTH_FORBIDDEN);
        return mapper.selectAttachments(type,bizId,null).stream().map(r->new Attachment(r.id(),r.originalName(),r.mimeType(),r.sizeBytes())).toList();
    }
    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
