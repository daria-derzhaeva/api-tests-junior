package iteration2;

import base.BaseApiTest;
import io.restassured.http.ContentType;
import org.apache.http.HttpStatus;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static io.restassured.RestAssured.given;

public class TransferMoneyTest extends BaseApiTest {

    @Test
    public void userCanTransferMoneyToAnotherAccount() {
        String senderAuthHeader = createUserAndLogin("ts" + System.currentTimeMillis() % 100000);
        String receiverAuthHeader = createUserAndLogin("tr" + System.currentTimeMillis() % 100000);

        int senderAccountId = createAccount(senderAuthHeader);
        int receiverAccountId = createAccount(receiverAuthHeader);

        deposit(senderAuthHeader, senderAccountId, 5000.0);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", senderAuthHeader)
                .body(String.format("""
                {
                  "senderAccountId": %d,
                  "receiverAccountId": %d,
                  "amount": 100.0
                }
                """, senderAccountId, receiverAccountId))
                .post(BASE_URL + "/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_OK);
    }

    @Test
    public void userCanTransferMaximumAllowedAmount() {
        String senderAuthHeader = createUserAndLogin("ts" + System.currentTimeMillis() % 100000);
        String receiverAuthHeader = createUserAndLogin("tr" + System.currentTimeMillis() % 100000);

        int senderAccountId = createAccount(senderAuthHeader);
        int receiverAccountId = createAccount(receiverAuthHeader);

        deposit(senderAuthHeader, senderAccountId, 5000.0);
        deposit(senderAuthHeader, senderAccountId, 5000.0);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", senderAuthHeader)
                .body(String.format("""
                {
                  "senderAccountId": %d,
                  "receiverAccountId": %d,
                  "amount": 10000.0
                }
                """, senderAccountId, receiverAccountId))
                .post(BASE_URL + "/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_OK);
    }

    @ParameterizedTest
    @ValueSource(doubles = {10001.0, -100.0, 0.0})
    public void userCannotTransferInvalidAmount(double amount) {
        String senderAuthHeader = createUserAndLogin("ts" + System.currentTimeMillis() % 100000);
        String receiverAuthHeader = createUserAndLogin("tr" + System.currentTimeMillis() % 100000);

        int senderAccountId = createAccount(senderAuthHeader);
        int receiverAccountId = createAccount(receiverAuthHeader);

        deposit(senderAuthHeader, senderAccountId, 5000.0);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", senderAuthHeader)
                .body(String.format("""
                    {
                      "senderAccountId": %d,
                      "receiverAccountId": %d,
                      "amount": %.2f
                    }
                    """, senderAccountId, receiverAccountId, amount))
                .post(BASE_URL + "/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_BAD_REQUEST);
    }

    @Test
    public void userCannotTransferAmountGreaterThanSenderAccountBalance() {
        String senderAuthHeader = createUserAndLogin("ts" + System.currentTimeMillis() % 100000);
        String receiverAuthHeader = createUserAndLogin("tr" + System.currentTimeMillis() % 100000);

        int senderAccountId = createAccount(senderAuthHeader);
        int receiverAccountId = createAccount(receiverAuthHeader);

        deposit(senderAuthHeader, senderAccountId, 100.0);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", senderAuthHeader)
                .body(String.format("""
                    {
                      "senderAccountId": %d,
                      "receiverAccountId": %d,
                      "amount": 1000.0
                    }
                    """, senderAccountId, receiverAccountId))
                .post(BASE_URL + "/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_BAD_REQUEST);
    }

    @Test
    public void userCannotTransferFromNonExistingSenderAccount() {
        String userAuthHeader = createUserAndLogin("ts" + System.currentTimeMillis() % 100000);
        int receiverAccountId = createAccount(userAuthHeader);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", userAuthHeader)
                .body(String.format("""
                    {
                      "senderAccountId": 999999,
                      "receiverAccountId": %d,
                      "amount": 100.0
                    }
                    """, receiverAccountId))
                .post(BASE_URL + "/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(Matchers.anyOf(
                        Matchers.equalTo(HttpStatus.SC_BAD_REQUEST),
                        Matchers.equalTo(HttpStatus.SC_NOT_FOUND),
                        Matchers.equalTo(HttpStatus.SC_FORBIDDEN)
                ));
    }

    @Test
    public void userCannotTransferToNonExistingReceiverAccount() {
        String userAuthHeader = createUserAndLogin("ts" + System.currentTimeMillis() % 100000);
        int senderAccountId = createAccount(userAuthHeader);

        deposit(userAuthHeader, senderAccountId, 500.0);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", userAuthHeader)
                .body(String.format("""
                    {
                      "senderAccountId": %d,
                      "receiverAccountId": 999999,
                      "amount": 100.0
                    }
                    """, senderAccountId))
                .post(BASE_URL + "/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(Matchers.anyOf(
                        Matchers.equalTo(HttpStatus.SC_BAD_REQUEST),
                        Matchers.equalTo(HttpStatus.SC_NOT_FOUND)
                ));
    }
}