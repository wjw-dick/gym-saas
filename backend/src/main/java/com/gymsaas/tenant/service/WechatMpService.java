package com.gymsaas.tenant.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.gymsaas.common.api.BizException;
import com.gymsaas.common.api.ErrorCode;
import com.gymsaas.common.api.PageResult;
import com.gymsaas.common.tenant.TenantContext;
import com.gymsaas.tenant.entity.*;
import com.gymsaas.tenant.mapper.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class WechatMpService {

    private final TenantWechatFanMapper fanMapper;
    private final TenantWechatTagMapper tagMapper;
    private final TenantWechatMsgMapper msgMapper;
    private final TenantWechatTemplateMapper templateMapper;
    private final TenantWechatMenuMapper menuMapper;
    private final TenantWechatAutoreplyMapper autoreplyMapper;
    private final TenantWechatMaterialMapper materialMapper;
    private final TenantWechatDraftMapper draftMapper;
    private final TenantWechatPublishMapper publishMapper;

    // ---------------- 粉丝 ----------------
    public PageResult<TenantWechatFan> fans(int page, int size, String keyword, Integer subscribed) {
        return PageResult.of(fanMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantWechatFan>lambdaQuery()
                        .and(keyword != null && !keyword.isBlank(), w -> w
                                .like(TenantWechatFan::getNickname, keyword)
                                .or().like(TenantWechatFan::getOpenid, keyword))
                        .eq(subscribed != null, TenantWechatFan::getSubscribed, subscribed)
                        .orderByDesc(TenantWechatFan::getId)));
    }

    public TenantWechatFan updateFan(Long id, String remark, String tags, Integer subscribed) {
        TenantWechatFan fan = fanMapper.selectById(id);
        if (fan == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "粉丝不存在");
        }
        if (remark != null) fan.setRemark(remark);
        if (tags != null) fan.setTags(tags);
        if (subscribed != null) fan.setSubscribed(subscribed);
        fanMapper.updateById(fan);
        return fan;
    }

    // ---------------- 标签 ----------------
    public List<TenantWechatTag> tags() {
        return tagMapper.selectList(Wrappers.<TenantWechatTag>lambdaQuery().orderByDesc(TenantWechatTag::getId));
    }

    public TenantWechatTag saveTag(TenantWechatTag tag) {
        if (tag.getId() == null) {
            tag.setTenantId(TenantContext.require());
            tag.setTagId(System.currentTimeMillis());
            tag.setFanCount(0);
            tagMapper.insert(tag);
        } else {
            tagMapper.updateById(tag);
        }
        return tag;
    }

    public void deleteTag(Long id) {
        tagMapper.deleteById(id);
    }

    // ---------------- 消息 ----------------
    public PageResult<TenantWechatMsg> messages(int page, int size, String openid, String direction) {
        return PageResult.of(msgMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantWechatMsg>lambdaQuery()
                        .eq(openid != null && !openid.isBlank(), TenantWechatMsg::getOpenid, openid)
                        .eq(direction != null && !direction.isBlank(), TenantWechatMsg::getDirection, direction)
                        .orderByDesc(TenantWechatMsg::getId)));
    }

    @Transactional
    public TenantWechatMsg sendMessage(String openid, String content) {
        if (openid == null || openid.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请选择粉丝");
        }
        if (content == null || content.isBlank()) {
            throw new BizException(ErrorCode.PARAM_ERROR, "消息内容不能为空");
        }
        TenantWechatMsg msg = new TenantWechatMsg();
        msg.setTenantId(TenantContext.require());
        msg.setOpenid(openid);
        msg.setDirection("OUT");
        msg.setMsgType("text");
        msg.setContent(content);
        msg.setErrCode("0");
        msg.setErrMsg("演示环境：消息已落库，未调用微信客服接口");
        msgMapper.insert(msg);
        return msg;
    }

    // ---------------- 模板消息 ----------------
    public PageResult<TenantWechatTemplate> templates(int page, int size) {
        return PageResult.of(templateMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantWechatTemplate>lambdaQuery().orderByDesc(TenantWechatTemplate::getId)));
    }

    public TenantWechatTemplate saveTemplate(TenantWechatTemplate template) {
        if (template.getId() == null) {
            template.setTenantId(TenantContext.require());
            template.setStatus(template.getStatus() == null ? "ENABLED" : template.getStatus());
            templateMapper.insert(template);
        } else {
            templateMapper.updateById(template);
        }
        return template;
    }

    public void deleteTemplate(Long id) {
        templateMapper.deleteById(id);
    }

    // ---------------- 自定义菜单 ----------------
    public List<TenantWechatMenu> menus() {
        return menuMapper.selectList(Wrappers.<TenantWechatMenu>lambdaQuery()
                .orderByAsc(TenantWechatMenu::getSort).orderByAsc(TenantWechatMenu::getId));
    }

    public TenantWechatMenu saveMenu(TenantWechatMenu menu) {
        if (menu.getParentId() == null) menu.setParentId(0L);
        if (menu.getSort() == null) menu.setSort(0);
        if (menu.getId() == null) {
            menu.setTenantId(TenantContext.require());
            menu.setStatus("DRAFT");
            menuMapper.insert(menu);
        } else {
            menuMapper.updateById(menu);
        }
        return menu;
    }

    public void deleteMenu(Long id) {
        Long children = menuMapper.selectCount(
                Wrappers.<TenantWechatMenu>lambdaQuery().eq(TenantWechatMenu::getParentId, id));
        if (children > 0) {
            throw new BizException(ErrorCode.PARAM_ERROR, "请先删除子菜单");
        }
        menuMapper.deleteById(id);
    }

    @Transactional
    public Map<String, Object> publishMenu() {
        List<TenantWechatMenu> menus = menus();
        long parents = menus.stream().filter(m -> m.getParentId() == 0).count();
        if (parents == 0 || parents > 3) {
            throw new BizException(ErrorCode.PARAM_ERROR, "一级菜单需为 1-3 个");
        }
        for (TenantWechatMenu menu : menus) {
            menu.setStatus("PUBLISHED");
            menuMapper.updateById(menu);
        }
        return Map.of("published", menus.size(), "message", "演示环境：菜单结构已保存并标记发布");
    }

    // ---------------- 自动回复 ----------------
    public List<TenantWechatAutoreply> autoreplies() {
        return autoreplyMapper.selectList(Wrappers.<TenantWechatAutoreply>lambdaQuery()
                .orderByAsc(TenantWechatAutoreply::getId));
    }

    public TenantWechatAutoreply saveAutoreply(TenantWechatAutoreply reply) {
        if (reply.getId() == null) {
            reply.setTenantId(TenantContext.require());
            reply.setStatus(reply.getStatus() == null ? "ENABLED" : reply.getStatus());
            autoreplyMapper.insert(reply);
        } else {
            autoreplyMapper.updateById(reply);
        }
        return reply;
    }

    public void deleteAutoreply(Long id) {
        autoreplyMapper.deleteById(id);
    }

    // ---------------- 素材 ----------------
    public PageResult<TenantWechatMaterial> materials(int page, int size, String mediaType) {
        return PageResult.of(materialMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantWechatMaterial>lambdaQuery()
                        .eq(mediaType != null && !mediaType.isBlank(), TenantWechatMaterial::getMediaType, mediaType)
                        .orderByDesc(TenantWechatMaterial::getId)));
    }

    public TenantWechatMaterial saveMaterial(TenantWechatMaterial material) {
        material.setTenantId(TenantContext.require());
        if (material.getMediaType() == null) material.setMediaType("IMAGE");
        if (material.getSize() == null) material.setSize(0L);
        materialMapper.insert(material);
        return material;
    }

    public void deleteMaterial(Long id) {
        materialMapper.deleteById(id);
    }

    // ---------------- 草稿 / 发表 ----------------
    public PageResult<TenantWechatDraft> drafts(int page, int size, String status) {
        return PageResult.of(draftMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantWechatDraft>lambdaQuery()
                        .eq(status != null && !status.isBlank(), TenantWechatDraft::getStatus, status)
                        .orderByDesc(TenantWechatDraft::getId)));
    }

    public TenantWechatDraft saveDraft(TenantWechatDraft draft) {
        if (draft.getId() == null) {
            draft.setTenantId(TenantContext.require());
            draft.setStatus(draft.getStatus() == null ? "DRAFT" : draft.getStatus());
            draftMapper.insert(draft);
        } else {
            draftMapper.updateById(draft);
        }
        return draft;
    }

    public void deleteDraft(Long id) {
        draftMapper.deleteById(id);
    }

    @Transactional
    public TenantWechatPublish publishDraft(Long draftId) {
        TenantWechatDraft draft = draftMapper.selectById(draftId);
        if (draft == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "草稿不存在");
        }
        draft.setStatus("PUBLISHED");
        draftMapper.updateById(draft);
        TenantWechatPublish publish = new TenantWechatPublish();
        publish.setTenantId(TenantContext.require());
        publish.setDraftId(draftId);
        publish.setStatus("SUCCESS");
        publish.setPublishedAt(LocalDateTime.now());
        publishMapper.insert(publish);
        return publish;
    }

    public PageResult<TenantWechatPublish> publishes(int page, int size) {
        return PageResult.of(publishMapper.selectPage(new Page<>(page, size),
                Wrappers.<TenantWechatPublish>lambdaQuery().orderByDesc(TenantWechatPublish::getId)));
    }

    public TenantWechatPublish retryPublish(Long id) {
        TenantWechatPublish publish = publishMapper.selectById(id);
        if (publish == null) {
            throw new BizException(ErrorCode.NOT_FOUND, "发表记录不存在");
        }
        publish.setStatus("SUCCESS");
        publish.setFailReason(null);
        publish.setPublishedAt(LocalDateTime.now());
        publishMapper.updateById(publish);
        return publish;
    }

    // ---------------- 数据统计 ----------------
    public Map<String, Object> stats() {
        LocalDateTime start = LocalDate.now().minusDays(6).atStartOfDay();
        Long fansTotal = fanMapper.selectCount(Wrappers.lambdaQuery());
        Long subscribed = fanMapper.selectCount(Wrappers.<TenantWechatFan>lambdaQuery()
                .eq(TenantWechatFan::getSubscribed, 1));
        Long newFans = fanMapper.selectCount(Wrappers.<TenantWechatFan>lambdaQuery()
                .ge(TenantWechatFan::getSubscribedAt, start));
        Long messages = msgMapper.selectCount(Wrappers.lambdaQuery());
        Long drafts = draftMapper.selectCount(Wrappers.lambdaQuery());
        Long publishes = publishMapper.selectCount(Wrappers.lambdaQuery());

        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate date = LocalDate.now().minusDays(i);
            LocalDateTime dayStart = date.atStartOfDay();
            LocalDateTime dayEnd = dayStart.plusDays(1);
            Long inCount = msgMapper.selectCount(Wrappers.<TenantWechatMsg>lambdaQuery()
                    .eq(TenantWechatMsg::getDirection, "IN")
                    .ge(TenantWechatMsg::getCreatedAt, dayStart).lt(TenantWechatMsg::getCreatedAt, dayEnd));
            Long outCount = msgMapper.selectCount(Wrappers.<TenantWechatMsg>lambdaQuery()
                    .eq(TenantWechatMsg::getDirection, "OUT")
                    .ge(TenantWechatMsg::getCreatedAt, dayStart).lt(TenantWechatMsg::getCreatedAt, dayEnd));
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("date", date.toString().substring(5));
            row.put("in", inCount);
            row.put("out", outCount);
            trend.add(row);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("fansTotal", fansTotal);
        result.put("subscribed", subscribed);
        result.put("newFans", newFans);
        result.put("messages", messages);
        result.put("drafts", drafts);
        result.put("publishes", publishes);
        result.put("trend", trend);
        return result;
    }
}
