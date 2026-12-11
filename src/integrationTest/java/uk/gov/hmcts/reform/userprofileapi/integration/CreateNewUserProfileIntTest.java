package uk.gov.hmcts.reform.userprofileapi.integration;

import com.fasterxml.jackson.core.JsonProcessingException;
import net.serenitybdd.annotations.WithTag;
import net.serenitybdd.annotations.WithTags;
import net.serenitybdd.junit5.SerenityJUnit5Extension;
import org.assertj.core.api.Assertions;
import org.assertj.core.util.Lists;
import org.json.JSONObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MvcResult;
import uk.gov.hmcts.reform.userprofileapi.controller.advice.ErrorResponse;
import uk.gov.hmcts.reform.userprofileapi.controller.response.UserProfileCreationResponse;
import uk.gov.hmcts.reform.userprofileapi.resource.UserProfileCreationData;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.HttpStatus.BAD_REQUEST;
import static org.springframework.http.HttpStatus.CREATED;
import static org.springframework.http.HttpStatus.NOT_FOUND;
import static org.springframework.http.MediaType.APPLICATION_JSON_VALUE;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;
import static uk.gov.hmcts.reform.userprofileapi.helper.CreateUserProfileTestDataBuilder.buildCreateUserProfileData;
import static uk.gov.hmcts.reform.userprofileapi.integration.wiremock.IdamWireMockStubs.stubUserRegistration;

@ExtendWith(SerenityJUnit5Extension.class)
@WithTags({@WithTag("testType:Integration")})
class CreateNewUserProfileIntTest extends AuthorizationEnabledIntegrationTest {

    @BeforeEach
    public void setUp() throws JsonProcessingException {
        this.mockMvc = webAppContextSetup(webApplicationContext).build();
        stubUserRegistration(HttpStatus.CREATED.value(), true);
    }


    @Test
    void should_return_201_and_create_user_profile_resource() throws Exception {

        UserProfileCreationData data = buildCreateUserProfileData();

        UserProfileCreationResponse createdResource =
                userProfileRequestHandlerTest.sendPost(
                        mockMvc,
                        APP_BASE_PATH,
                        data,
                        CREATED,
                        UserProfileCreationResponse.class
                );

        verifyUserProfileCreation(createdResource, CREATED, data);
    }


    @Test
    void should_return_400_and_not_create_user_profile_when_empty_body() throws Exception {

        MvcResult result =
                userProfileRequestHandlerTest.sendPost(
                        mockMvc,
                        APP_BASE_PATH,
                        "{}",
                        BAD_REQUEST
                );

        assertThat(result.getResponse().getContentAsString()).isNotEmpty();
    }


    @Test
    void should_return_400_when_any_mandatory_field_missing() throws Exception {

        List<String> mandatoryFieldList =
                Lists.newArrayList(
                        "email",
                        "firstName",
                        "lastName",
                        "roles"
                );

        new JSONObject(
                objectMapper.writeValueAsString(
                        buildCreateUserProfileData()
                )
        );


        mandatoryFieldList.forEach(s -> {

            try {

                JSONObject jsonObject =
                        new JSONObject(objectMapper.writeValueAsString(buildCreateUserProfileData()));

                jsonObject.remove(s);

                mockMvc.perform(post(APP_BASE_PATH)
                                .content(jsonObject.toString())
                                .contentType(APPLICATION_JSON_VALUE))
                        .andExpect(status().is(HttpStatus.BAD_REQUEST.value()))
                        .andReturn();

            } catch (Exception e) {
                Assertions.fail("could not run test correctly", e);
            }

        });

    }

    @Test
    void should_return_400_when_fields_are_blank_or_having_only_whitespaces() throws Exception {

        List<String> mandatoryFieldList =
                Lists.newArrayList(
                        "email",
                        "firstName",
                        "lastName",
                        "userCategory",
                        "userType"
                );

        new JSONObject(
                objectMapper.writeValueAsString(
                        buildCreateUserProfileData()
                )
        );

        mandatoryFieldList.forEach(s -> {

            try {

                JSONObject jsonObject =
                        new JSONObject(objectMapper.writeValueAsString(buildCreateUserProfileData()));

                jsonObject.put(s, "");

                mockMvc.perform(post(APP_BASE_PATH)
                                .content(jsonObject.toString())
                                .contentType(APPLICATION_JSON_VALUE))
                        .andExpect(status().is(HttpStatus.BAD_REQUEST.value()))
                        .andReturn();

                jsonObject.put(s, " ");

                mockMvc.perform(post(APP_BASE_PATH)
                                .content(jsonObject.toString())
                                .contentType(APPLICATION_JSON_VALUE))
                        .andExpect(status().is(HttpStatus.BAD_REQUEST.value()))
                        .andReturn();

            } catch (Exception e) {
                Assertions.fail("could not run test correctly", e);
            }

        });

    }

    @Test
    void should_return_201_and_create_user_profile_resource_with_allowed_email() throws Exception {

        UserProfileCreationData data = buildCreateUserProfileData();
        data.setEmail("test@test.com");

        UserProfileCreationResponse createdResource =
                userProfileRequestHandlerTest.sendPost(
                        mockMvc,
                        APP_BASE_PATH,
                        data,
                        CREATED,
                        UserProfileCreationResponse.class
                );

        verifyUserProfileCreation(createdResource, CREATED, data);
    }

    @Test
    void should_return_201_and_create_user_profile_resource_with_allowed_email_and_be_case_insensitive()
            throws Exception {

        UserProfileCreationData data = buildCreateUserProfileData();
        data.setEmail("TeSt@tEsT.com");

        UserProfileCreationResponse createdResource =
                userProfileRequestHandlerTest.sendPost(
                        mockMvc,
                        APP_BASE_PATH,
                        data,
                        CREATED,
                        UserProfileCreationResponse.class
                );

        verifyUserProfileCreation(createdResource, CREATED, data);
    }

    @Test
    void should_return_404_when_create_user_profile_with_invalid_roles_passed() throws Exception {
        UserProfileCreationData data = buildCreateUserProfileData();
        data.setRoles(List.of("puicasemanager"));

        stubUserRegistration(NOT_FOUND.value(), true);

        ErrorResponse errorResponse =
                userProfileRequestHandlerTest.sendPost(mockMvc, APP_BASE_PATH, data, NOT_FOUND, ErrorResponse.class);

        assertThat(errorResponse.getErrorMessage()).isEqualTo("16 Resource not found");
    }

    @ParameterizedTest
    @ValueSource(strings = {"a.adisongmail.com", "a.adison@gmailcom"})
    void should_return_400_and_create_user_profile_resource_with_invalid_email(String emailId) throws Exception {

        UserProfileCreationData data = buildCreateUserProfileData();
        data.setEmail(emailId);


        userProfileRequestHandlerTest.sendPost(
                mockMvc,
                APP_BASE_PATH,
                data,
                BAD_REQUEST,
                UserProfileCreationResponse.class
        );

    }

}
