package com.ina.gtms.utils;

import com.ina.gtms.model.common.PaginationRequest;
import org.apache.commons.lang3.StringUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.Collections;
import java.util.List;

public final class PaginationUtil {

    private static final String DEFAULT_SORT_FIELD = "updatedTs";
    private static final int DEFAULT_PAGE_SIZE = 20;

    private PaginationUtil() {
    }

    public static Pageable getPageable(com.ina.common.model.Request request) {
        if (request instanceof PaginationRequest pr) {
            return getPageable(pr);
        }
        return PageRequest.of(0, DEFAULT_PAGE_SIZE, Sort.by(Sort.Direction.DESC, DEFAULT_SORT_FIELD));
    }

    public static Pageable getPageable(PaginationRequest request) {
        if (request == null) {
            return PageRequest.of(0, DEFAULT_PAGE_SIZE, Sort.by(Sort.Direction.DESC, DEFAULT_SORT_FIELD));
        }
        return getPageable(request.getPageNumber(), request.getPageSize(), request.getSortBy(), request.getSortDirection());
    }

    public static Pageable getPageable(String pageNumber, String pageSize, String sortBy, String sortDirection) {
        Integer page = null;
        if (StringUtils.isNotBlank(pageNumber)) {
            try {
                page = Integer.parseInt(pageNumber.trim());
            } catch (NumberFormatException ignored) {
                page = 0;
            }
        }
        Integer size = null;
        if (StringUtils.isNotBlank(pageSize)) {
            try {
                size = Integer.parseInt(pageSize.trim());
            } catch (NumberFormatException ignored) {
                size = DEFAULT_PAGE_SIZE;
            }
        }
        return getPageable(page, size, sortBy, sortDirection);
    }

    public static Pageable getPageable(Integer pageNumber, Integer pageSize, String sortBy, String sortDirection) {
        int page = (pageNumber != null && pageNumber >= 0) ? pageNumber : 0;
        int size = (pageSize != null && pageSize > 0) ? Math.min(pageSize, 100) : DEFAULT_PAGE_SIZE;
        String sortProp = StringUtils.isNotBlank(sortBy) ? sortBy : DEFAULT_SORT_FIELD;
        Sort.Direction direction = "ASC".equalsIgnoreCase(sortDirection) ? Sort.Direction.ASC : Sort.Direction.DESC;
        return PageRequest.of(page, size, Sort.by(direction, sortProp));
    }

    public static <T> Page<T> paginateList(List<T> list, Pageable pageable) {
        Pageable effectivePageable = pageable != null ? pageable : PageRequest.of(0, DEFAULT_PAGE_SIZE);
        if (list == null || list.isEmpty()) {
            return new PageImpl<>(Collections.emptyList(), effectivePageable, 0);
        }
        int pageSize = effectivePageable.getPageSize();
        int pageNumber = effectivePageable.getPageNumber();
        int fromIndex = pageNumber * pageSize;
        if (fromIndex >= list.size()) {
            return new PageImpl<>(Collections.emptyList(), effectivePageable, list.size());
        }
        int toIndex = Math.min(fromIndex + pageSize, list.size());
        return new PageImpl<>(list.subList(fromIndex, toIndex), effectivePageable, list.size());
    }
}
