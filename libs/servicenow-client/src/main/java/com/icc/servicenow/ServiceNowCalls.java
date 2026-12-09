package com.icc.servicenow;

import com.icc.common.error.ApiException;
import com.icc.common.error.BadRequestException;
import com.icc.common.error.ConflictException;
import com.icc.common.error.NotFoundException;
import com.icc.common.error.ServiceNowUnavailableException;
import org.slf4j.Logger;

import java.util.function.Supplier;

/**
 * Runs a call to ServiceNow and turns its failure into the usual error of the services (one error format, D17):
 * a refused rule is 409, a missing record 404, a rejected value 400, and an instance that does not answer is 503.
 * The three services that use ServiceNow used to have a copy each.
 */
public final class ServiceNowCalls {

    private ServiceNowCalls() {
    }

    /** Runs the call; a ServiceNowException comes out as the usual error. */
    public static <T> T run(Supplier<T> call) {
        return run(call, null);
    }

    /** The same, and the refusal is written to the log first, so the reason can be found afterwards. */
    public static <T> T run(Supplier<T> call, Logger log) {
        try {
            return call.get();
        } catch (ServiceNowException e) {
            if (log != null) {
                // A refusal is an answer for the screen, not an error of ICC, but the reason is written down.
                log.warn("ServiceNow answered {} ({}): {}", e.status(), e.kind(), e.getMessage());
            }
            throw translate(e);
        }
    }

    public static ApiException translate(ServiceNowException e) {
        return switch (e.kind()) {
            case RULE_REFUSED -> new ConflictException(e.getMessage());
            case NOT_FOUND -> new NotFoundException(e.getMessage());
            case REJECTED_VALUE, BAD_REQUEST -> new BadRequestException(e.getMessage());
            case UNREACHABLE -> new ServiceNowUnavailableException("ServiceNow did not answer. Try again in a moment.");
            case UNAUTHORIZED, FORBIDDEN, SERVER_ERROR ->
                    new ServiceNowUnavailableException("ServiceNow could not do this now (" + e.kind() + "). " + e.getMessage());
        };
    }
}
