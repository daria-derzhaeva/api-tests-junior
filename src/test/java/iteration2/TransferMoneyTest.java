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
import static org.junit.jupiter.api.Assertions.assertEquals;

public class TransferMoneyTest extends BaseApiTest {

    @Test
    public void userCanTransferMoneyToAnotherAccount() {
        String senderAuthHeader = createUserAndLogin(generateUsername("ts"));
        String receiverAuthHeader = createUserAndLogin(generateUsername("tr"));

        int senderAccountId = createAccount(senderAuthHeader);
        int receiverAccountId = createAccount(receiverAuthHeader);

        deposit(senderAuthHeader, senderAccountId, 5000.0);

        double senderBalanceBeforeTransfer = getAccountBalance(senderAuthHeader, senderAccountId);
        double receiverBalanceBeforeTransfer = getAccountBalance(receiverAuthHeader, receiverAccountId);
        double transferAmount = 100.0;

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", senderAuthHeader)
                .body(String.format(Locale.US, """
                        {
                          "senderAccountId": %d,
                          "receiverAccountId": %d,
                          "amount": %.2f
                        }
                        """, senderAccountId, receiverAccountId, transferAmount))
                .post(BASE_URL + "/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_OK);

        double senderBalanceAfterTransfer = getAccountBalance(senderAuthHeader, senderAccountId);
        double receiverBalanceAfterTransfer = getAccountBalance(receiverAuthHeader, receiverAccountId);

        assertEquals(senderBalanceBeforeTransfer - transferAmount, senderBalanceAfterTransfer, 0.001);
        assertEquals(receiverBalanceBeforeTransfer + transferAmount, receiverBalanceAfterTransfer, 0.001);
    }

    @Test
    public void userCanTransferMaximumAllowedAmount() {
        String senderAuthHeader = createUserAndLogin(generateUsername("ts"));
        String receiverAuthHeader = createUserAndLogin(generateUsername("tr"));

        int senderAccountId = createAccount(senderAuthHeader);
        int receiverAccountId = createAccount(receiverAuthHeader);

        deposit(senderAuthHeader, senderAccountId, 5000.0);
        deposit(senderAuthHeader, senderAccountId, 5000.0);

        double senderBalanceBeforeTransfer = getAccountBalance(senderAuthHeader, senderAccountId);
        double receiverBalanceBeforeTransfer = getAccountBalance(receiverAuthHeader, receiverAccountId);
        double transferAmount = 10000.0;

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", senderAuthHeader)
                .body(String.format(Locale.US, """
                        {
                          "senderAccountId": %d,
                          "receiverAccountId": %d,
                          "amount": %.2f
                        }
                        """, senderAccountId, receiverAccountId, transferAmount))
                .post(BASE_URL + "/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_OK);

        double senderBalanceAfterTransfer = getAccountBalance(senderAuthHeader, senderAccountId);
        double receiverBalanceAfterTransfer = getAccountBalance(receiverAuthHeader, receiverAccountId);

        assertEquals(senderBalanceBeforeTransfer - transferAmount, senderBalanceAfterTransfer, 0.001);
        assertEquals(receiverBalanceBeforeTransfer + transferAmount, receiverBalanceAfterTransfer, 0.001);
    }

    @ParameterizedTest
    @ValueSource(doubles = {10000.01, -100.0, 0.0})
    public void userCannotTransferInvalidAmount(double amount) {
        String senderAuthHeader = createUserAndLogin(generateUsername("ts"));
        String receiverAuthHeader = createUserAndLogin(generateUsername("tr"));

        int senderAccountId = createAccount(senderAuthHeader);
        int receiverAccountId = createAccount(receiverAuthHeader);

        deposit(senderAuthHeader, senderAccountId, 5000.0);

        double senderBalanceBeforeTransfer = getAccountBalance(senderAuthHeader, senderAccountId);
        double receiverBalanceBeforeTransfer = getAccountBalance(receiverAuthHeader, receiverAccountId);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", senderAuthHeader)
                .body(String.format(Locale.US, """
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

        double senderBalanceAfterTransfer = getAccountBalance(senderAuthHeader, senderAccountId);
        double receiverBalanceAfterTransfer = getAccountBalance(receiverAuthHeader, receiverAccountId);

        assertEquals(senderBalanceBeforeTransfer, senderBalanceAfterTransfer, 0.001);
        assertEquals(receiverBalanceBeforeTransfer, receiverBalanceAfterTransfer, 0.001);
    }

    @Test
    public void userCannotTransferAmountGreaterThanSenderAccountBalance() {
        String senderAuthHeader = createUserAndLogin(generateUsername("ts"));
        String receiverAuthHeader = createUserAndLogin(generateUsername("tr"));

        int senderAccountId = createAccount(senderAuthHeader);
        int receiverAccountId = createAccount(receiverAuthHeader);

        deposit(senderAuthHeader, senderAccountId, 100.0);

        double senderBalanceBeforeTransfer = getAccountBalance(senderAuthHeader, senderAccountId);
        double receiverBalanceBeforeTransfer = getAccountBalance(receiverAuthHeader, receiverAccountId);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", senderAuthHeader)
                .body(String.format(Locale.US, """
                        {
                          "senderAccountId": %d,
                          "receiverAccountId": %d,
                          "amount": 1000.00
                        }
                        """, senderAccountId, receiverAccountId))
                .post(BASE_URL + "/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(HttpStatus.SC_BAD_REQUEST);

        double senderBalanceAfterTransfer = getAccountBalance(senderAuthHeader, senderAccountId);
        double receiverBalanceAfterTransfer = getAccountBalance(receiverAuthHeader, receiverAccountId);

        assertEquals(senderBalanceBeforeTransfer, senderBalanceAfterTransfer, 0.001);
        assertEquals(receiverBalanceBeforeTransfer, receiverBalanceAfterTransfer, 0.001);
    }

    @Test
    public void userCannotTransferFromNonExistingSenderAccount() {
        String userAuthHeader = createUserAndLogin(generateUsername("ts"));
        int receiverAccountId = createAccount(userAuthHeader);

        double receiverBalanceBeforeTransfer = getAccountBalance(userAuthHeader, receiverAccountId);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", userAuthHeader)
                .body(String.format(Locale.US, """
                        {
                          "senderAccountId": 999999,
                          "receiverAccountId": %d,
                          "amount": 100.00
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

        double receiverBalanceAfterTransfer = getAccountBalance(userAuthHeader, receiverAccountId);

        assertEquals(receiverBalanceBeforeTransfer, receiverBalanceAfterTransfer, 0.001);
    }

    @Test
    public void userCannotTransferToNonExistingReceiverAccount() {
        String userAuthHeader = createUserAndLogin(generateUsername("ts"));
        int senderAccountId = createAccount(userAuthHeader);

        deposit(userAuthHeader, senderAccountId, 500.0);

        double senderBalanceBeforeTransfer = getAccountBalance(userAuthHeader, senderAccountId);

        given()
                .contentType(ContentType.JSON)
                .accept(ContentType.JSON)
                .header("Authorization", userAuthHeader)
                .body(String.format(Locale.US, """
                        {
                          "senderAccountId": %d,
                          "receiverAccountId": 999999,
                          "amount": 100.00
                        }
                        """, senderAccountId))
                .post(BASE_URL + "/api/v1/accounts/transfer")
                .then()
                .assertThat()
                .statusCode(Matchers.anyOf(
                        Matchers.equalTo(HttpStatus.SC_BAD_REQUEST),
                        Matchers.equalTo(HttpStatus.SC_NOT_FOUND)
                ));

        double senderBalanceAfterTransfer = getAccountBalance(userAuthHeader, senderAccountId);

        assertEquals(senderBalanceBeforeTransfer, senderBalanceAfterTransfer, 0.001);
    }
}