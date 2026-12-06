package com.ina.gtms.model.common;

import com.ina.common.model.Request;
import jakarta.validation.constraints.Pattern;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@NoArgsConstructor
@Validated
public class PaginationRequest extends Request {

    @Serial
    private static final long serialVersionUID = 9182736451234567890L;

    @Pattern(regexp = "^$|^[0-9]+$", message = "Page number must be a valid non-negative integer.")
    private String pageNumber = "0";

    @Pattern(regexp = "^$|^[1-9][0-9]*$", message = "Page size must be a valid positive integer.")
    private String pageSize = "20";

    private String sortBy = "updatedTs";

    @Pattern(regexp = "^$|^(?i)(asc|desc)$", message = "Sort direction must be either 'ASC' or 'DESC'.")
    private String sortDirection = "DESC";

    public void setPageNumber(String pageNumber) {
        this.pageNumber = pageNumber;
    }

    public void setPageNumber(Integer pageNumber) {
        this.pageNumber = pageNumber != null ? String.valueOf(pageNumber) : null;
    }

    public void setPageSize(String pageSize) {
        this.pageSize = pageSize;
    }

    public void setPageSize(Integer pageSize) {
        this.pageSize = pageSize != null ? String.valueOf(pageSize) : null;
    }

    public PaginationRequest(String pageNumber, String pageSize, String sortBy, String sortDirection) {
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
        this.sortBy = sortBy;
        this.sortDirection = sortDirection;
    }

    public PaginationRequest(Integer pageNumber, Integer pageSize, String sortBy, String sortDirection) {
        this.pageNumber = pageNumber != null ? String.valueOf(pageNumber) : null;
        this.pageSize = pageSize != null ? String.valueOf(pageSize) : null;
        this.sortBy = sortBy;
        this.sortDirection = sortDirection;
    }
}
