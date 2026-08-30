package com.example.employeemanagement.dto.solr;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class SolrUserDocDto {

    @JsonProperty("id")
    private String id;

    @JsonProperty("copart_id")
    private String copartId;

    @JsonProperty("user_email")
    private String userEmail;

    @JsonProperty("user_first_name")
    private String userFirstName;

    @JsonProperty("user_middle_name")
    private String userMiddleName;

    @JsonProperty("user_last_name")
    private String userLastName;

    @JsonProperty("user_preferred_name")
    private String userPreferredName;

    @JsonProperty("user_name")
    private String userName;

    @JsonProperty("user_department_code")
    private String userDepartmentCode;

    @JsonProperty("user_department_name")
    private String userDepartmentName;

    @JsonProperty("user_department_category_code")
    private String userDepartmentCategoryCode;

    @JsonProperty("user_country_code")
    private String userCountryCode;

    @JsonProperty("user_type_code")
    private String userTypeCode;

    @JsonProperty("user_type_desc")
    private String userTypeDesc;

    @JsonProperty("user_title")
    private String userTitle;

    @JsonProperty("user_phone_number")
    private String userPhoneNumber;

    @JsonProperty("user_manager_email")
    private String userManagerEmail;

    @JsonProperty("user_manager_name")
    private String userManagerName;

    @JsonProperty("user_manager_copart_id")
    private String userManagerCopartId;

    @JsonProperty("hr_manager_employee_id")
    private String hrManagerEmployeeId;

    @JsonProperty("user_start_date_utc")
    private String userStartDateUtc;

    @JsonProperty("user_status")
    private String userStatus;

    @JsonProperty("user_account_name")
    private String userAccountName;
}
