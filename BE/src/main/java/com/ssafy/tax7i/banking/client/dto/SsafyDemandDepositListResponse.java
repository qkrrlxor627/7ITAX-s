package com.ssafy.tax7i.banking.client.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

public record SsafyDemandDepositListResponse(
        @JsonProperty("Header") SsafyResponseHeader header,
        @JsonProperty("REC") List<DemandDepositProductRec> rec
) implements SsafyApiResponse {
    public record DemandDepositProductRec(
            @JsonProperty("accountTypeUniqueNo") String accountTypeUniqueNo,
            @JsonProperty("bankCode") String bankCode,
            @JsonProperty("bankName") String bankName,
            @JsonProperty("accountTypeCode") String accountTypeCode,
            @JsonProperty("accountTypeName") String accountTypeName,
            @JsonProperty("accountName") String accountName,
            @JsonProperty("accountDescription") String accountDescription,
            @JsonProperty("accountType") String accountType
    ) {
    }
}
