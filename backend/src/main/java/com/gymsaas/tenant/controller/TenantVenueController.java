package com.gymsaas.tenant.controller;

import com.gymsaas.common.api.R;
import com.gymsaas.common.audit.AuditLog;
import com.gymsaas.tenant.entity.TenantVenue;
import com.gymsaas.tenant.service.VenueService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/tenant/venues")
@RequiredArgsConstructor
public class TenantVenueController {

    private final VenueService venueService;

    public record BookReq(Long memberId, List<Long> slotIds) {
    }

    @GetMapping
    public R<List<TenantVenue>> venues() {
        return R.ok(venueService.venues());
    }

    @PostMapping
    @AuditLog("新增场地")
    public R<TenantVenue> create(@RequestBody TenantVenue venue) {
        return R.ok(venueService.saveVenue(venue));
    }

    @PutMapping("/{id}")
    @AuditLog("编辑场地")
    public R<TenantVenue> update(@PathVariable Long id, @RequestBody TenantVenue venue) {
        venue.setId(id);
        return R.ok(venueService.saveVenue(venue));
    }

    @GetMapping("/{id}/slots")
    public R<List<Map<String, Object>>> slots(@PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return R.ok(venueService.slots(id, date));
    }

    @PostMapping("/{id}/book")
    @AuditLog("前台场地预约")
    public R<Map<String, Object>> book(@PathVariable Long id, @RequestBody BookReq req) {
        return R.ok(venueService.book(req.memberId(), id, req.slotIds()));
    }

    @GetMapping("/stats")
    public R<Map<String, Object>> stats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return R.ok(venueService.usageStats(date));
    }
}
