package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.R;
import com.gymsaas.tenant.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/tenant/files")
@RequiredArgsConstructor
public class TenantFileController {

    private final FileStorageService fileStorageService;

    @PostMapping
    public R<Map<String, Object>> upload(@RequestParam("file") MultipartFile file,
                                         @RequestParam(required = false) String bizType) {
        return R.ok(fileStorageService.upload(file, bizType));
    }
}
