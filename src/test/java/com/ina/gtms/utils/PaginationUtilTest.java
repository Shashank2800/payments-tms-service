package com.ina.gtms.utils;

import com.ina.gtms.model.common.PaginationRequest;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PaginationUtilTest {

    @Test
    void testGetPageableWithNullRequest() {
        Pageable pageable = PaginationUtil.getPageable((PaginationRequest) null);
        assertNotNull(pageable);
        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("updatedTs").getDirection());
    }

    @Test
    void testGetPageableWithDefaultPaginationRequest() {
        PaginationRequest request = new PaginationRequest();
        Pageable pageable = PaginationUtil.getPageable(request);
        assertNotNull(pageable);
        assertEquals(0, pageable.getPageNumber());
        assertEquals(20, pageable.getPageSize());
        assertEquals(Sort.Direction.DESC, pageable.getSort().getOrderFor("updatedTs").getDirection());
    }

    @Test
    void testGetPageableWithCustomValues() {
        PaginationRequest request = new PaginationRequest(2, 50, "createdTs", "ASC");
        Pageable pageable = PaginationUtil.getPageable(request);
        assertNotNull(pageable);
        assertEquals(2, pageable.getPageNumber());
        assertEquals(50, pageable.getPageSize());
        assertEquals(Sort.Direction.ASC, pageable.getSort().getOrderFor("createdTs").getDirection());
    }

    @Test
    void testGetPageableWithStringConstructor() {
        PaginationRequest request = new PaginationRequest("3", "30", "id", "ASC");
        Pageable pageable = PaginationUtil.getPageable(request);
        assertNotNull(pageable);
        assertEquals(3, pageable.getPageNumber());
        assertEquals(30, pageable.getPageSize());
        assertEquals(Sort.Direction.ASC, pageable.getSort().getOrderFor("id").getDirection());
    }

    @Test
    void testGetPageableWithStringOverloadAndEdgeCases() {
        Pageable p1 = PaginationUtil.getPageable("1", "15", "serialNumber", "ASC");
        assertNotNull(p1);
        assertEquals(1, p1.getPageNumber());
        assertEquals(15, p1.getPageSize());

        Pageable p2 = PaginationUtil.getPageable((String) null, (String) null, null, null);
        assertNotNull(p2);
        assertEquals(0, p2.getPageNumber());
        assertEquals(20, p2.getPageSize());

        Pageable p3 = PaginationUtil.getPageable("", "   ", "", "");
        assertNotNull(p3);
        assertEquals(0, p3.getPageNumber());
        assertEquals(20, p3.getPageSize());

        Pageable p4 = PaginationUtil.getPageable("invalid", "invalid", null, null);
        assertNotNull(p4);
        assertEquals(0, p4.getPageNumber());
        assertEquals(20, p4.getPageSize());
    }

    @Test
    void testGetPageableWithPageSizeExceedingMaxCap() {
        PaginationRequest request = new PaginationRequest(0, 500, "serialNumber", "DESC");
        Pageable pageable = PaginationUtil.getPageable(request);
        assertNotNull(pageable);
        assertEquals(100, pageable.getPageSize());
    }

    @Test
    void testPaginateListWithNullOrEmptyList() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<String> nullResult = PaginationUtil.paginateList(null, pageable);
        assertNotNull(nullResult);
        assertTrue(nullResult.getContent().isEmpty());
        assertEquals(0, nullResult.getTotalElements());

        Page<String> emptyResult = PaginationUtil.paginateList(List.of(), pageable);
        assertNotNull(emptyResult);
        assertTrue(emptyResult.getContent().isEmpty());
        assertEquals(0, emptyResult.getTotalElements());
    }

    @Test
    void testPaginateListFirstPage() {
        List<String> items = List.of("A", "B", "C", "D", "E");
        Pageable pageable = PageRequest.of(0, 2);
        Page<String> page = PaginationUtil.paginateList(items, pageable);

        assertNotNull(page);
        assertEquals(2, page.getContent().size());
        assertEquals(List.of("A", "B"), page.getContent());
        assertEquals(5, page.getTotalElements());
        assertEquals(3, page.getTotalPages());
        assertTrue(page.isFirst());
        assertFalse(page.isLast());
        assertTrue(page.hasNext());
        assertFalse(page.hasPrevious());
    }

    @Test
    void testPaginateListMiddlePage() {
        List<String> items = List.of("A", "B", "C", "D", "E");
        Pageable pageable = PageRequest.of(1, 2);
        Page<String> page = PaginationUtil.paginateList(items, pageable);

        assertNotNull(page);
        assertEquals(2, page.getContent().size());
        assertEquals(List.of("C", "D"), page.getContent());
        assertEquals(5, page.getTotalElements());
        assertEquals(3, page.getTotalPages());
        assertFalse(page.isFirst());
        assertFalse(page.isLast());
        assertTrue(page.hasNext());
        assertTrue(page.hasPrevious());
    }

    @Test
    void testPaginateListLastPage() {
        List<String> items = List.of("A", "B", "C", "D", "E");
        Pageable pageable = PageRequest.of(2, 2);
        Page<String> page = PaginationUtil.paginateList(items, pageable);

        assertNotNull(page);
        assertEquals(1, page.getContent().size());
        assertEquals(List.of("E"), page.getContent());
        assertEquals(5, page.getTotalElements());
        assertEquals(3, page.getTotalPages());
        assertFalse(page.isFirst());
        assertTrue(page.isLast());
        assertFalse(page.hasNext());
        assertTrue(page.hasPrevious());
    }

    @Test
    void testPaginateListPageOutOfBounds() {
        List<String> items = List.of("A", "B", "C");
        Pageable pageable = PageRequest.of(5, 2);
        Page<String> page = PaginationUtil.paginateList(items, pageable);

        assertNotNull(page);
        assertTrue(page.getContent().isEmpty());
        assertEquals(3, page.getTotalElements());
    }

    @Test
    void testGetPageableWithBaseRequestAndPaginateListNullPageable() {
        com.ina.common.model.Request baseRequest = new com.ina.common.model.Request();
        Pageable defaultPageable = PaginationUtil.getPageable(baseRequest);
        assertEquals(0, defaultPageable.getPageNumber());
        assertEquals(20, defaultPageable.getPageSize());
        assertEquals(Sort.Direction.DESC, defaultPageable.getSort().getOrderFor("updatedTs").getDirection());

        PaginationRequest paginationRequest = new PaginationRequest(1, 10, "name", "ASC");
        Pageable customPageable = PaginationUtil.getPageable((com.ina.common.model.Request) paginationRequest);
        assertEquals(1, customPageable.getPageNumber());
        assertEquals(10, customPageable.getPageSize());
        assertEquals(Sort.Direction.ASC, customPageable.getSort().getOrderFor("name").getDirection());

        Page<String> emptyWithNullPageable = PaginationUtil.paginateList(null, null);
        assertTrue(emptyWithNullPageable.getContent().isEmpty());
        assertEquals(20, emptyWithNullPageable.getSize());

        Page<String> listWithNullPageable = PaginationUtil.paginateList(List.of("A", "B"), null);
        assertEquals(2, listWithNullPageable.getContent().size());
        assertEquals(20, listWithNullPageable.getSize());

        Pageable negativeAndZero = PaginationUtil.getPageable(-1, 0, "  ", "DESC");
        assertEquals(0, negativeAndZero.getPageNumber());
        assertEquals(20, negativeAndZero.getPageSize());
        assertEquals(Sort.Direction.DESC, negativeAndZero.getSort().getOrderFor("updatedTs").getDirection());
    }
}
