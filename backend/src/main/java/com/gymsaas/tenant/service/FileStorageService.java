package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.platform.entity.PlatformTenant;
import com.gymsaas.platform.mapper.PlatformTenantMapper;
import com.gymsaas.tenant.entity.TenantFile;
import com.gymsaas.tenant.mapper.TenantFileMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileStorageService {

    private static final List<String> ALLOWED_EXTENSIONS = List.of(
            "jpg", "jpeg", "png", "webp", "gif", "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "mp4", "txt");

    private final TenantFileMapper fileMapper;
    private final PlatformTenantMapper platformTenantMapper;

    @Value("${gym.storage.local-path:./.runtime/uploads}")
    private String localPath;

    @Transactional
    public Map<String, Object> upload(MultipartFile file, String bizType) {
        if (file == null || file.isEmpty()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请选择要上传的文件");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BizException(ErrorCode.PARAM_ERROR, "不支持的文件类型：" + ext);
        }
        if (file.getSize() > 50 * 1024 * 1024L) {
            throw new BizException(ErrorCode.PARAM_ERROR, "文件大小不能超过 50MB");
        }
        Long tenantId = TenantContext.require();
        PlatformTenant tenant = platformTenantMapper.selectById(tenantId);
        if (tenant != null) {
            BigDecimal usedGb = tenant.getStorageUsed() == null ? BigDecimal.ZERO : tenant.getStorageUsed();
            BigDecimal fileGb = BigDecimal.valueOf(file.getSize())
                    .divide(BigDecimal.valueOf(1024L * 1024 * 1024), 4, java.math.RoundingMode.HALF_UP);
            if (usedGb.add(fileGb).compareTo(BigDecimal.valueOf(tenant.getStorageQuota())) > 0) {
                throw new BizException(ErrorCode.QUOTA_EXCEEDED, "存储空间已超限，请清理附件或升级套餐");
            }
            tenant.setStorageUsed(usedGb.add(fileGb));
            platformTenantMapper.updateById(tenant);
        }
        String month = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMM"));
        String biz = bizType == null || bizType.isBlank() ? "common" : bizType.replaceAll("[^a-zA-Z0-9_-]", "");
        String relative = "tenants/" + tenantId + "/" + biz + "/" + month + "/"
                + UUID.randomUUID().toString().replace("-", "") + "." + ext;
        Path target = Paths.get(localPath).toAbsolutePath().resolve(relative);
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException e) {
            throw new BizException(ErrorCode.SYSTEM_ERROR, "文件保存失败");
        }
        TenantFile record = new TenantFile();
        record.setTenantId(tenantId);
        record.setBizType(biz.toUpperCase());
        record.setFileName(original);
        record.setFileUrl("/api/files/" + relative);
        record.setFileSize(file.getSize());
        record.setMimeType(file.getContentType());
        fileMapper.insert(record);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", record.getId());
        result.put("name", original);
        result.put("url", record.getFileUrl());
        result.put("size", file.getSize());
        result.put("mimeType", file.getContentType());
        return result;
    }
}
