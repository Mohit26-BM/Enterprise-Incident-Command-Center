package com.icc.servicenow;

import com.icc.common.error.ApiException;
import com.icc.common.error.ErrorCode;
import com.icc.common.error.NotFoundException;
import com.icc.servicenow.ServiceNowException.Kind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ServiceNowCallsTest {

    private static ServiceNowException failure(Kind kind) {
        return new ServiceNowException(kind, 500, "the reason", null);
    }

    @Test
    void anAnswerComesBackUnchanged() {
        assertThat(ServiceNowCalls.run(() -> "ok")).isEqualTo("ok");
    }

    @Test
    void aMissingRecordIsNotFound_withTheTextOfServiceNow() {
        assertThatThrownBy(() -> ServiceNowCalls.run(() -> { throw failure(Kind.NOT_FOUND); }))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("the reason");
    }

    @Test
    void aRefusedRuleIsAConflict() {
        assertThatThrownBy(() -> ServiceNowCalls.run(() -> { throw failure(Kind.RULE_REFUSED); }))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.CONFLICT))
                .hasMessage("the reason");
    }

    @Test
    void aRejectedValueAndABadRequestAreBadRequests() {
        for (Kind kind : new Kind[]{Kind.REJECTED_VALUE, Kind.BAD_REQUEST}) {
            assertThatThrownBy(() -> ServiceNowCalls.run(() -> { throw failure(kind); }))
                    .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.VALIDATION_FAILED));
        }
    }

    @Test
    void anInstanceThatDoesNotAnswerIsServiceUnavailable_withAFixedMessage() {
        assertThatThrownBy(() -> ServiceNowCalls.run(() -> { throw failure(Kind.UNREACHABLE); }))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SERVICE_UNAVAILABLE))
                .hasMessage("ServiceNow did not answer. Try again in a moment.");
    }

    @ParameterizedTest
    @EnumSource(value = Kind.class, names = {"UNAUTHORIZED", "FORBIDDEN", "SERVER_ERROR"})
    void aRefusalOfTheIntegrationUserOrAServerErrorIsServiceUnavailable_withTheKind(Kind kind) {
        assertThatThrownBy(() -> ServiceNowCalls.run(() -> { throw failure(kind); }))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getErrorCode()).isEqualTo(ErrorCode.SERVICE_UNAVAILABLE))
                .hasMessageContaining(kind.name())
                .hasMessageContaining("the reason");
    }
}
