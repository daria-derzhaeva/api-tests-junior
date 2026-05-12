package base;

import io.restassured.RestAssured;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import org.apache.http.HttpStatus;
import org.junit.jupiter.api.BeforeAll;

import java.util.List;
import java.util.Locale;

import static io.restassured.RestAssured.given;

public class BaseApiTest {

    protected static final String BASE_URL = "http://localhost:4111";
    protected static final String ADMIN_AUTH = "Basic YWRtaW46YWRtaW4=";
    protected static final String PASSWORD = "Dasha2000#";

    @BeforeAll
    public static void setupRestAssured() {
        RestAssured.filters(
                List.of(
                        new RequestLoggingFilter(),
                        new ResponseLoggingFilter()
                )
        );
    }

    protected String generateUsername(String prefix) {
        return prefix + System.currentTimeMillis() % 100000;
    }

    protected String createUserAndLogin(String username) {
        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", ADMIN_AUTH)
                .body(String.format("""
                    {
                      "username": "%s",
                      "password": "%s",
                      "role": "USER"
                    }
                    """, username, PASSWORD))
                .post(BASE_URL + "/api/v1/admin/users")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_CREATED);

        return given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .body(String.format("""
                    {
                      "username": "%s",
                      "password": "%s"
                    }
                    """, username, PASSWORD))
                .post(BASE_URL + "/api/v1/auth/login")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_OK)
                .extract()
                .header("Authorization");
    }

    protected int createAccount(String userAuthHeader) {
        return given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", userAuthHeader)
                .post(BASE_URL + "/api/v1/accounts")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_CREATED)
                .extract()
                .path("id");
    }

    protected void deposit(String userAuthHeader, int accountId, double amount) {
        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", userAuthHeader)
                .body(String.format(Locale.US, """
                    {
                      "id": %d,
                      "balance": %.2f
                    }
                    """, accountId, amount))
                .post(BASE_URL + "/api/v1/accounts/deposit")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_OK);
    }
}