package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.common.security.AuthContext;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.service.WechatMpService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tenant/wechat")
@RequiredArgsConstructor
public class TenantWechatController {

    private final WechatMpService wechatMpService;

    public record FanUpdateReq(String remark, String tags, Integer subscribed) {
    }

    public record SendReq(String openid, String content) {
    }

    @GetMapping("/fans")
    public R<PageResult<TenantWechatFan>> fans(@RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "20") int size,
                                               @RequestParam(required = false) String keyword,
                                               @RequestParam(required = false) Integer subscribed) {
        return R.ok(wechatMpService.fans(page, size, keyword, subscribed));
    }

    @PutMapping("/fans/{id}")
    @AuditLog("更新公众号粉丝")
    public R<TenantWechatFan> updateFan(@PathVariable Long id, @RequestBody FanUpdateReq req) {
        return R.ok(wechatMpService.updateFan(id, req.remark(), req.tags(), req.subscribed()));
    }

    @GetMapping("/tags")
    public R<List<TenantWechatTag>> tags() {
        return R.ok(wechatMpService.tags());
    }

    @PostMapping("/tags")
    @AuditLog("保存公众号标签")
    public R<TenantWechatTag> saveTag(@RequestBody TenantWechatTag tag) {
        return R.ok(wechatMpService.saveTag(tag));
    }

    @DeleteMapping("/tags/{id}")
    @AuditLog("删除公众号标签")
    public R<Void> deleteTag(@PathVariable Long id) {
        wechatMpService.deleteTag(id);
        return R.ok();
    }

    @GetMapping("/messages")
    public R<PageResult<TenantWechatMsg>> messages(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "20") int size,
                                                   @RequestParam(required = false) String openid,
                                                   @RequestParam(required = false) String direction) {
        return R.ok(wechatMpService.messages(page, size, openid, direction));
    }

    @PostMapping("/messages/send")
    @AuditLog("公众号发送客服消息")
    public R<TenantWechatMsg> send(@RequestBody SendReq req) {
        AuthContext.requireRole("ADMIN", "MANAGER");
        return R.ok(wechatMpService.sendMessage(req.openid(), req.content()));
    }

    @GetMapping("/templates")
    public R<PageResult<TenantWechatTemplate>> templates(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "20") int size) {
        return R.ok(wechatMpService.templates(page, size));
    }

    @PostMapping("/templates")
    @AuditLog("保存公众号模板消息")
    public R<TenantWechatTemplate> saveTemplate(@RequestBody TenantWechatTemplate template) {
        return R.ok(wechatMpService.saveTemplate(template));
    }

    @DeleteMapping("/templates/{id}")
    @AuditLog("删除公众号模板消息")
    public R<Void> deleteTemplate(@PathVariable Long id) {
        wechatMpService.deleteTemplate(id);
        return R.ok();
    }

    @GetMapping("/menus")
    public R<List<TenantWechatMenu>> menus() {
        return R.ok(wechatMpService.menus());
    }

    @PostMapping("/menus")
    @AuditLog("保存公众号菜单")
    public R<TenantWechatMenu> saveMenu(@RequestBody TenantWechatMenu menu) {
        return R.ok(wechatMpService.saveMenu(menu));
    }

    @DeleteMapping("/menus/{id}")
    @AuditLog("删除公众号菜单")
    public R<Void> deleteMenu(@PathVariable Long id) {
        wechatMpService.deleteMenu(id);
        return R.ok();
    }

    @PostMapping("/menus/publish")
    @AuditLog("发布公众号菜单")
    public R<Map<String, Object>> publishMenu() {
        return R.ok(wechatMpService.publishMenu());
    }

    @GetMapping("/autoreplies")
    public R<List<TenantWechatAutoreply>> autoreplies() {
        return R.ok(wechatMpService.autoreplies());
    }

    @PostMapping("/autoreplies")
    @AuditLog("保存自动回复")
    public R<TenantWechatAutoreply> saveAutoreply(@RequestBody TenantWechatAutoreply reply) {
        return R.ok(wechatMpService.saveAutoreply(reply));
    }

    @DeleteMapping("/autoreplies/{id}")
    @AuditLog("删除自动回复")
    public R<Void> deleteAutoreply(@PathVariable Long id) {
        wechatMpService.deleteAutoreply(id);
        return R.ok();
    }

    @GetMapping("/materials")
    public R<PageResult<TenantWechatMaterial>> materials(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "20") int size,
                                                         @RequestParam(required = false) String mediaType) {
        return R.ok(wechatMpService.materials(page, size, mediaType));
    }

    @PostMapping("/materials")
    @AuditLog("保存公众号素材")
    public R<TenantWechatMaterial> saveMaterial(@RequestBody TenantWechatMaterial material) {
        return R.ok(wechatMpService.saveMaterial(material));
    }

    @DeleteMapping("/materials/{id}")
    @AuditLog("删除公众号素材")
    public R<Void> deleteMaterial(@PathVariable Long id) {
        wechatMpService.deleteMaterial(id);
        return R.ok();
    }

    @GetMapping("/drafts")
    public R<PageResult<TenantWechatDraft>> drafts(@RequestParam(defaultValue = "1") int page,
                                                   @RequestParam(defaultValue = "20") int size,
                                                   @RequestParam(required = false) String status) {
        return R.ok(wechatMpService.drafts(page, size, status));
    }

    @PostMapping("/drafts")
    @AuditLog("保存公众号草稿")
    public R<TenantWechatDraft> saveDraft(@RequestBody TenantWechatDraft draft) {
        return R.ok(wechatMpService.saveDraft(draft));
    }

    @DeleteMapping("/drafts/{id}")
    @AuditLog("删除公众号草稿")
    public R<Void> deleteDraft(@PathVariable Long id) {
        wechatMpService.deleteDraft(id);
        return R.ok();
    }

    @PostMapping("/drafts/{id}/publish")
    @AuditLog("发表公众号图文")
    public R<TenantWechatPublish> publishDraft(@PathVariable Long id) {
        return R.ok(wechatMpService.publishDraft(id));
    }

    @GetMapping("/publishes")
    public R<PageResult<TenantWechatPublish>> publishes(@RequestParam(defaultValue = "1") int page,
                                                        @RequestParam(defaultValue = "20") int size) {
        return R.ok(wechatMpService.publishes(page, size));
    }

    @PostMapping("/publishes/{id}/retry")
    @AuditLog("重试公众号发表")
    public R<TenantWechatPublish> retryPublish(@PathVariable Long id) {
        return R.ok(wechatMpService.retryPublish(id));
    }

    @GetMapping("/stats")
    public R<Map<String, Object>> stats() {
        return R.ok(wechatMpService.stats());
    }
}
