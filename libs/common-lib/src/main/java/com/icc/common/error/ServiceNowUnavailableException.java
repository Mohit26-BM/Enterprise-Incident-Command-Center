package com.icc.common.error;

/** The record is in ServiceNow and ServiceNow did not answer, or refused the integration user (HTTP 503, the usual error format). */
public class ServiceNowUnavailableException extends ApiException {
    public ServiceNowUnavailableException(String message) {
        super(ErrorCode.SERVICE_UNAVAILABLE, message);
    }
}
