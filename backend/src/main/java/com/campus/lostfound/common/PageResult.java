package com.campus.lostfound.common;

import java.time.LocalDateTime;

public final class PageResult<T> {
    private long total;
    private long page;
    private long size;
    private java.util.List<T> records;

    public PageResult() {
    }

    public PageResult(long total, long page, long size, java.util.List<T> records) {
        this.total = total;
        this.page = page;
        this.size = size;
        this.records = records;
    }

    public long getTotal() {
        return total;
    }

    public long getPage() {
        return page;
    }

    public long getSize() {
        return size;
    }

    public java.util.List<T> getRecords() {
        return records;
    }

    public static <T> PageResult<T> of(com.baomidou.mybatisplus.extension.plugins.pagination.Page<T> p) {
        return new PageResult<>(p.getTotal(), p.getCurrent(), p.getSize(), p.getRecords());
    }

    public static LocalDateTime now() {
        return LocalDateTime.now();
    }
}
