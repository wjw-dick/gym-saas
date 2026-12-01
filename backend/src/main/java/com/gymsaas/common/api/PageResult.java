package com.gymsaas.common.api;

import com.baomidou.mybatisplus.core.metadata.IPage;
import lombok.Data;

import java.util.List;

@Data
public class PageResult<T> {
    private long total;
    private List<T> records;

    public static <T> PageResult<T> of(IPage<T> page) {
        PageResult<T> result = new PageResult<>();
        result.total = page.getTotal();
        result.records = page.getRecords();
        return result;
    }

    public static <T> PageResult<T> of(long total, List<T> records) {
        PageResult<T> result = new PageResult<>();
        result.total = total;
        result.records = records;
        return result;
    }
}
