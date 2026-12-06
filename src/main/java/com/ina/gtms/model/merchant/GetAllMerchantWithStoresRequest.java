package com.ina.gtms.model.merchant;

import com.ina.common.model.Request;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.validation.annotation.Validated;

import java.io.Serial;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Validated
public class GetAllMerchantWithStoresRequest extends Request {

    @Serial
    private static final long serialVersionUID = 1L;

    private Integer pageNumber;

    private Integer pageSize;

    @Builder.Default
    private String sortBy = "updatedTs";

    @Builder.Default
    private String sortDirection = "DESC";

    private Boolean isPaginationRequired;

    private String merchantId;
}
