package iteration2;

import base.BaseApiTest;
import io.restassured.http.ContentType;
import org.apache.http.HttpStatus;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Locale;

import static io.restassured.RestAssured.given;

public class DepositMoneyTest extends BaseApiTest {

    @Test
    public void userCanDepositMoneyToOwnExistingAccount() {
        String username = generateUsername("du");
        String userAuthHeader = createUserAndLogin(username);
        int accountId = createAccount(userAuthHeader);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", userAuthHeader)
                .body(String.format(Locale.US, """
                    {
                      "id": %d,
                      "balance": 200.00
                    }
                    """, accountId))
                .post(BASE_URL + "/api/v1/accounts/deposit")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_OK)
                .body("id", Matchers.equalTo(accountId))
                .body("balance", Matchers.equalTo(200.0f));
    }

    @Test
    public void userCanDepositMaximumAllowedAmount() {
        String username = generateUsername("dm");
        String userAuthHeader = createUserAndLogin(username);
        int accountId = createAccount(userAuthHeader);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", userAuthHeader)
                .body(String.format(Locale.US, """
                    {
                      "id": %d,
                      "balance": 5000.00
                    }
                    """, accountId))
                .post(BASE_URL + "/api/v1/accounts/deposit")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_OK)
                .body("id", Matchers.equalTo(accountId))
                .body("balance", Matchers.equalTo(5000.0f));
    }

    @ParameterizedTest
    @ValueSource(doubles = {5001.0, -200.0, 0.0})
    public void userCannotDepositInvalidAmount(double amount) {
        String username = generateUsername("di");
        String userAuthHeader = createUserAndLogin(username);
        int accountId = createAccount(userAuthHeader);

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
                .statusCode(HttpStatus.SC_BAD_REQUEST);
    }

    @Test
    public void userCannotDepositMoneyToNonExistingAccount() {
        String username = generateUsername("dn");
        String userAuthHeader = createUserAndLogin(username);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", userAuthHeader)
                .body("""
                    {
                      "id": 999999,
                      "balance": 200.00
                    }
                    """)
                .post(BASE_URL + "/api/v1/accounts/deposit")
                .then()
                .assertThat()
                .statusCode(Matchers.anyOf(
                        Matchers.equalTo(HttpStatus.SC_BAD_REQUEST),
                        Matchers.equalTo(HttpStatus.SC_NOT_FOUND),
                        Matchers.equalTo(HttpStatus.SC_FORBIDDEN)
                ));
    }

    @Test
    public void userCannotDepositMoneyToAnotherUsersAccount() {
        String firstUserAuthHeader = createUserAndLogin(generateUsername("do"));
        String secondUserAuthHeader = createUserAndLogin(generateUsername("da"));

        int anotherUserAccountId = createAccount(secondUserAuthHeader);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", firstUserAuthHeader)
                .body(String.format(Locale.US, """
                    {
                      "id": %d,
                      "balance": 200.00
                    }
                    """, anotherUserAccountId))
                .post(BASE_URL + "/api/v1/accounts/deposit")
                .then()
                .assertThat()
                .statusCode(Matchers.anyOf(
                        Matchers.equalTo(HttpStatus.SC_BAD_REQUEST),
                        Matchers.equalTo(HttpStatus.SC_FORBIDDEN)
                ));
    }
}