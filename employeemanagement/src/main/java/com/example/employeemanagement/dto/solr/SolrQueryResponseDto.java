package com.example.employeemanagement.dto.solr;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SolrQueryResponseDto {

    @JsonProperty("responseHeader")
    private SolrResponseHeader responseHeader;

    @JsonProperty("response")
    private SolrResponseBody response;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SolrResponseHeader {
        @JsonProperty("status")
        private int status;

        @JsonProperty("QTime")
        private int qTime;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SolrResponseBody {
        @JsonProperty("numFound")
        private int numFound;

        @JsonProperty("start")
        private int start;

        @JsonProperty("docs")
        private List<SolrUserDocDto> docs;
    }
}
