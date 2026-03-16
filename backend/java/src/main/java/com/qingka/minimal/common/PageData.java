package com.qingka.minimal.common;

import java.util.List;

public class PageData<T> {
    private List<T> list;
    private long total;
    private int page;
    private int size;

    public PageData() {
    }

    public PageData(List<T> list, long total, int page, int size) {
        this.list = list;
        this.total = total;
        this.page = page;
        this.size = size;
    }

    public static <T> PageData<T> of(List<T> list, long total, int page, int size) {
        return new PageData<>(list, total, page, size);
    }

    public List<T> getList() {
        return list;
    }

    public void setList(List<T> list) {
        this.list = list;
    }

    public long getTotal() {
        return total;
    }

    public void setTotal(long total) {
        this.total = total;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }
}
