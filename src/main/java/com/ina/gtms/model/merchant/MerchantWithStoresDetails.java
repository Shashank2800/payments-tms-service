package com.ina.gtms.model.merchant;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.ina.gtms.entity.MerchantDetails;
import com.ina.gtms.entity.StoreDetails;
import com.ina.gtms.enums.StatusType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serial;
import java.io.Serializable;
import java.sql.Timestamp;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class MerchantWithStoresDetails implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private UUID id;
    private String name;
    private String contactName;
    private String email;
    private String phone;
    private StatusType status;
    private String merchantGivenId;
    private Integer maxDeviceCount;
    private Integer currentDeviceCount;
    private Integer maxRkiCount;
    private Integer currentRkiCount;
    private String userId;
    private Timestamp createdTs;
    private Timestamp updatedTs;
    private String createdBy;
    private String updatedBy;
    private Boolean isOtpRequired;

    private Integer totalStores;

    @JsonProperty("stores")
    @JsonAlias({"storeList", "storesList"})
    private List<StoreDetails> stores;

    public static MerchantWithStoresDetails from(MerchantDetails merchant, List<StoreDetails> stores) {
        if (merchant == null) {
            return null;
        }
        List<StoreDetails> sortedStores = (stores == null || stores.isEmpty())
                ? Collections.emptyList()
                : stores.stream()
                        .sorted(Comparator.comparing(
                                StoreDetails::getUpdatedTs,
                                Comparator.nullsLast(Comparator.naturalOrder())
                        ).reversed())
                        .toList();

        return MerchantWithStoresDetails.builder()
                .id(merchant.getId())
                .name(merchant.getName())
                .contactName(merchant.getContactName())
                .email(merchant.getEmail())
                .phone(merchant.getPhone())
                .status(merchant.getStatus())
                .merchantGivenId(merchant.getMerchantGivenId())
                .maxDeviceCount(merchant.getMaxDeviceCount())
                .currentDeviceCount(merchant.getCurrentDeviceCount())
                .maxRkiCount(merchant.getMaxRkiCount())
                .currentRkiCount(merchant.getCurrentRkiCount())
                .userId(merchant.getUserId())
                .createdTs(merchant.getCreatedTs())
                .updatedTs(merchant.getUpdatedTs())
                .createdBy(merchant.getCreatedBy())
                .updatedBy(merchant.getUpdatedBy())
                .isOtpRequired(merchant.getIsOtpRequired())
                .totalStores(sortedStores.size())
                .stores(sortedStores)
                .build();
    }
}
