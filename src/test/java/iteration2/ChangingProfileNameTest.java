package iteration2;

import base.BaseApiTest;
import io.restassured.http.ContentType;
import org.apache.http.HttpStatus;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

public class ChangingProfileNameTest extends BaseApiTest {

    @Test
    public void userCanChangeProfileNameToValidName() {
        String userAuthHeader = createUserAndLogin(generateUsername("pn"));
        String expectedName = "Darya Der";

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", userAuthHeader)
                .body(String.format("""
                        {
                          "name": "%s"
                        }
                        """, expectedName))
                .put(BASE_URL + "/api/v1/customer/profile")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_OK)
                .body("message", Matchers.equalTo("Profile updated successfully"))
                .body("customer.name", Matchers.equalTo(expectedName));

        String actualName = getProfileName(userAuthHeader);

        assertEquals(expectedName, actualName);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "Darya",
            "Darya Darya Darya",
            "Darya D1",
            "Darya $arya",
            "DaryaDarya"
    })
    public void userCannotChangeProfileNameToInvalidName(String name) {
        String userAuthHeader = createUserAndLogin(generateUsername("pi"));
        String nameBeforeUpdate = getProfileName(userAuthHeader);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", userAuthHeader)
                .body(String.format("""
                        {
                          "name": "%s"
                        }
                        """, name))
                .put(BASE_URL + "/api/v1/customer/profile")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_BAD_REQUEST)
                .body(Matchers.equalTo("Name must contain two words with letters only"));

        String nameAfterUpdate = getProfileName(userAuthHeader);

        assertEquals(nameBeforeUpdate, nameAfterUpdate);
    }
}